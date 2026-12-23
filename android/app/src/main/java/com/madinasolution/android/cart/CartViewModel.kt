package com.madinasolution.android.cart

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.madinasolution.core.network.CheckoutOptionsResponse
import com.madinasolution.core.network.CheckoutQuoteResponse
import com.madinasolution.core.network.CreateOrderRequest
import com.madinasolution.core.network.CreatedOrder
import com.madinasolution.core.network.OrderAddressRequest
import com.madinasolution.core.network.OrderCustomerRequest
import com.madinasolution.core.network.OrderItemRequest
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

data class CartUiState(
    val items: List<CartItemDraft> = emptyList(),
    val checkoutOptions: CheckoutOptionsResponse? = null,
    val deliveryMethod: String = "pickup",
    val shippingMethodId: String? = null,
    val paymentMethodId: String? = null,
    val couponInput: String = "",
    val appliedCouponCode: String? = null,
    val quote: CheckoutQuoteResponse? = null,
    val isLoading: Boolean = true,
    val isQuoting: Boolean = false,
    val isSubmitting: Boolean = false,
    val orderResult: CreatedOrder? = null,
    val orderPaymentMethod: com.madinasolution.core.network.CheckoutPaymentMethod? = null,
    val pendingOrderRequest: CreateOrderRequest? = null,
    val hasPendingOrderAttempt: Boolean = false,
    val error: String? = null,
    val optionsError: String? = null,
)

@HiltViewModel
class CartViewModel @Inject constructor(
    private val repository: CartRepository,
    private val json: Json,
) : ViewModel() {
    private val _state = MutableStateFlow(CartUiState())
    val state = _state.asStateFlow()
    private var quoteJob: Job? = null
    private var cartInteractedBeforeRestore = false
    private val cartPersistenceMutex = Mutex()
    private var cartPersistenceRevision = 0L

    init {
        restoreAndLoadOptions()
    }

    private fun restoreAndLoadOptions() {
        viewModelScope.launch {
            var persistenceError: String? = null
            val restored = try {
                repository.loadCart()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                persistenceError = "Keranjang tersimpan tidak dapat dibaca. Perubahan baru tetap dapat dilakukan di sesi ini."
                emptyList()
            }
            val pendingAttempt = try {
                repository.loadPendingOrderAttempt()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                persistenceError = persistenceError
                    ?: "Detail checkout tersimpan tidak dapat dibaca. Periksa kembali data sebelum membuat pesanan baru."
                null
            }
            val current = _state.value
            val pendingRequest = pendingAttempt?.request
            _state.value = current.copy(
                items = if (cartInteractedBeforeRestore) current.items else restored,
                deliveryMethod = pendingRequest?.deliveryMethod ?: current.deliveryMethod,
                shippingMethodId = pendingRequest?.shippingMethodId ?: current.shippingMethodId,
                paymentMethodId = pendingRequest?.paymentMethodId ?: current.paymentMethodId,
                couponInput = pendingRequest?.couponCode.orEmpty(),
                appliedCouponCode = pendingRequest?.couponCode,
                pendingOrderRequest = pendingRequest,
                isLoading = false,
                hasPendingOrderAttempt = pendingAttempt != null,
                error = persistenceError,
            )

            try {
                val options = repository.loadCheckoutOptions()
                val selected = _state.value
                _state.value = selected.copy(
                    checkoutOptions = options,
                    shippingMethodId = selected.shippingMethodId
                        ?: options.shippingMethods.firstOrNull()?.id,
                    paymentMethodId = selected.paymentMethodId
                        ?: options.paymentMethods.firstOrNull { it.type == "bank_transfer" }?.id,
                    optionsError = null,
                )
                if (!selected.hasPendingOrderAttempt) refreshQuote()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                _state.value = _state.value.copy(
                    optionsError = error.message ?: "Opsi checkout belum dapat dimuat.",
                )
            }
        }
    }

    fun addItem(item: CartItemDraft) {
        if (_state.value.isSubmitting || _state.value.hasPendingOrderAttempt) return
        val current = _state.value.items
        if (current.size >= MAX_CART_LINES) {
            _state.value = _state.value.copy(error = "Keranjang dibatasi maksimal $MAX_CART_LINES item.")
            return
        }
        val updated = current + item.copy(lineId = item.lineId.ifBlank { UUID.randomUUID().toString() })
        updateItems(updated)
    }

    fun updateQuantity(lineId: String, quantity: Int) {
        if (_state.value.isSubmitting || _state.value.hasPendingOrderAttempt) return
        val item = _state.value.items.firstOrNull { it.lineId == lineId } ?: return
        if (quantity < item.minOrder || quantity > MAX_QUANTITY) return
        updateItems(_state.value.items.map { if (it.lineId == lineId) it.copy(quantity = quantity) else it })
    }

    fun removeItem(lineId: String) {
        if (_state.value.isSubmitting || _state.value.hasPendingOrderAttempt) return
        updateItems(_state.value.items.filterNot { it.lineId == lineId })
    }

    fun clearCart() {
        if (_state.value.isSubmitting || _state.value.hasPendingOrderAttempt) return
        updateItems(emptyList())
    }

    fun setDeliveryMethod(value: String) {
        if (_state.value.isSubmitting || _state.value.hasPendingOrderAttempt || (value != "pickup" && value != "delivery")) return
        _state.value = _state.value.copy(
            deliveryMethod = value,
            error = null,
        )
        refreshQuote()
    }

    fun setShippingMethod(id: String) {
        if (_state.value.isSubmitting || _state.value.hasPendingOrderAttempt) return
        if (_state.value.checkoutOptions?.shippingMethods?.none { it.id == id } != false) return
        _state.value = _state.value.copy(shippingMethodId = id, error = null)
        refreshQuote()
    }

    fun setPaymentMethod(id: String) {
        if (_state.value.isSubmitting || _state.value.hasPendingOrderAttempt) return
        val selected = _state.value.checkoutOptions?.paymentMethods?.firstOrNull { it.id == id } ?: return
        // Native gateway initiation does not yet have a server-side payment
        // idempotency contract. Bank transfer is created in the order
        // transaction; do not advertise an unsafe gateway retry path yet.
        if (selected.type != "bank_transfer") return
        _state.value = _state.value.copy(paymentMethodId = id, error = null)
    }

    fun updateCouponInput(value: String) {
        if (_state.value.isSubmitting || _state.value.hasPendingOrderAttempt) return
        _state.value = _state.value.copy(couponInput = value.take(50))
    }

    fun applyCoupon() {
        if (_state.value.isSubmitting || _state.value.hasPendingOrderAttempt) return
        val code = _state.value.couponInput.trim().uppercase()
        _state.value = _state.value.copy(appliedCouponCode = code.ifBlank { null }, error = null)
        refreshQuote()
    }

    fun removeCoupon() {
        if (_state.value.isSubmitting || _state.value.hasPendingOrderAttempt) return
        _state.value = _state.value.copy(appliedCouponCode = null, couponInput = "", error = null)
        refreshQuote()
    }

    fun retryOptions() {
        if (_state.value.isSubmitting || _state.value.hasPendingOrderAttempt) return
        viewModelScope.launch {
            try {
                val options = repository.loadCheckoutOptions()
                _state.value = _state.value.copy(
                    checkoutOptions = options,
                    shippingMethodId = _state.value.shippingMethodId ?: options.shippingMethods.firstOrNull()?.id,
                    paymentMethodId = _state.value.paymentMethodId ?: options.paymentMethods.firstOrNull { it.type == "bank_transfer" }?.id,
                    optionsError = null,
                )
                refreshQuote()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                _state.value = _state.value.copy(optionsError = error.message ?: "Opsi checkout belum dapat dimuat.")
            }
        }
    }

    private fun updateItems(items: List<CartItemDraft>) {
        if (_state.value.isSubmitting || _state.value.hasPendingOrderAttempt) return
        cartInteractedBeforeRestore = true
        val revision = ++cartPersistenceRevision
        _state.value = _state.value.copy(items = items, error = null)
        viewModelScope.launch {
            try {
                cartPersistenceMutex.withLock {
                    if (revision == cartPersistenceRevision) repository.saveCart(items)
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                _state.value = _state.value.copy(
                    error = "Keranjang hanya tersimpan sementara pada sesi ini. Periksa ruang penyimpanan perangkat.",
                )
            }
        }
        refreshQuote()
    }

    private fun refreshQuote() {
        quoteJob?.cancel()
        val snapshot = _state.value
        if (snapshot.items.isEmpty()) {
            _state.value = snapshot.copy(quote = null, isQuoting = false, error = null)
            return
        }
        if (snapshot.deliveryMethod == "delivery" && snapshot.shippingMethodId == null) {
            _state.value = snapshot.copy(
                quote = null,
                isQuoting = false,
                error = "Pilih metode pengiriman terlebih dahulu.",
            )
            return
        }

        quoteJob = viewModelScope.launch {
            delay(250)
            _state.value = _state.value.copy(isQuoting = true, error = null)
            try {
                val quote = repository.quote(
                    items = snapshot.items,
                    deliveryMethod = snapshot.deliveryMethod,
                    shippingMethodId = if (snapshot.deliveryMethod == "delivery") snapshot.shippingMethodId else null,
                    couponCode = snapshot.appliedCouponCode,
                )
                // Do not overwrite a more recent cart edit with an older response.
                if (_state.value.items == snapshot.items &&
                    _state.value.deliveryMethod == snapshot.deliveryMethod &&
                    _state.value.shippingMethodId == snapshot.shippingMethodId &&
                    _state.value.appliedCouponCode == snapshot.appliedCouponCode
                ) {
                    _state.value = _state.value.copy(quote = quote, isQuoting = false, error = null)
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                if (_state.value.items == snapshot.items) {
                    _state.value = _state.value.copy(
                        quote = null,
                        isQuoting = false,
                        error = error.message ?: "Harga belum dapat dihitung.",
                    )
                }
            }
        }
    }

    fun submitOrder(
        customer: OrderCustomerRequest,
        address: OrderAddressRequest?,
        notes: String,
    ) {
        val snapshot = _state.value
        if (snapshot.isSubmitting) return
        if (snapshot.items.isEmpty() && !snapshot.hasPendingOrderAttempt) {
            _state.value = snapshot.copy(error = "Keranjang masih kosong.")
            return
        }

        if (!snapshot.hasPendingOrderAttempt) {
            if (snapshot.paymentMethodId.isNullOrBlank()) {
                _state.value = snapshot.copy(error = "Pilih metode pembayaran transfer bank terlebih dahulu.")
                return
            }
            val selectedPaymentMethod = snapshot.checkoutOptions?.paymentMethods
                ?.firstOrNull { it.id == snapshot.paymentMethodId }
            if (selectedPaymentMethod?.type != "bank_transfer") {
                _state.value = snapshot.copy(error = "Metode pembayaran ini belum didukung pada checkout Android.")
                return
            }
            if (snapshot.deliveryMethod == "delivery" &&
                (snapshot.shippingMethodId.isNullOrBlank() || address == null)
            ) {
                _state.value = snapshot.copy(error = "Lengkapi alamat dan metode pengiriman.")
                return
            }
            if (snapshot.isQuoting || snapshot.quote == null) {
                _state.value = snapshot.copy(error = "Tunggu sampai harga berhasil dihitung dari server.")
                return
            }
        }

        _state.value = snapshot.copy(isSubmitting = true, error = null)
        viewModelScope.launch {
            var persistedAttempt = snapshot.hasPendingOrderAttempt
            try {
                val requestedPayload = CreateOrderRequest(
                    customer = customer,
                    address = if (snapshot.deliveryMethod == "delivery") address else null,
                    deliveryMethod = snapshot.deliveryMethod,
                    paymentMethodId = snapshot.paymentMethodId
                        ?: snapshot.checkoutOptions?.paymentMethods?.firstOrNull { it.type == "bank_transfer" }?.id.orEmpty(),
                    shippingMethodId = if (snapshot.deliveryMethod == "delivery") snapshot.shippingMethodId else null,
                    items = snapshot.items.map { item ->
                        OrderItemRequest(
                            productId = item.productId,
                            serviceId = item.serviceId,
                            quantity = item.quantity,
                            selectedOptions = item.selectedOptions,
                            notes = item.notes.ifBlank { null },
                        )
                    },
                    notes = notes.trim().takeIf(String::isNotBlank),
                    couponCode = snapshot.appliedCouponCode,
                )

                // Persist the exact request and key before network I/O. An
                // ambiguous failure or process death must replay this payload,
                // not rebuild it from potentially empty/re-edited form fields.
                val submitRevision = cartPersistenceRevision
                cartPersistenceMutex.withLock {
                    if (submitRevision == cartPersistenceRevision) {
                        repository.persistCartForSubmission(snapshot.items)
                    }
                    cartPersistenceRevision += 1
                }
                val attempt = repository.getOrCreateOrderAttempt(requestedPayload)
                persistedAttempt = true
                _state.value = _state.value.copy(
                    hasPendingOrderAttempt = true,
                    pendingOrderRequest = attempt.request,
                )

                val response = repository.createOrder(attempt.idempotencyKey, attempt.request)
                if (!response.isSuccessful) {
                    val payload = response.errorBody()?.string().orEmpty()
                    val message = runCatching {
                        json.decodeFromString<com.madinasolution.core.network.OrderCreationResponse>(payload).error?.message
                    }.getOrNull()
                    // A definitive 4xx means the request was rejected. A 5xx
                    // or transport failure is ambiguous and keeps the exact
                    // encrypted attempt for a safe replay.
                    if (response.code() in 400..499) {
                        repository.clearOrderKey()
                        persistedAttempt = false
                    }
                    throw CartException(message ?: "Pesanan belum dapat dibuat (HTTP ${response.code()}).")
                }

                val body = response.body()
                val order = body?.order
                if (body?.success != true || order == null) {
                    throw CartException(body?.error?.message ?: "Server belum mengembalikan nomor pesanan.")
                }

                repository.clearCart()
                _state.value = _state.value.copy(
                    items = emptyList(),
                    quote = null,
                    isSubmitting = false,
                    orderResult = order,
                    orderPaymentMethod = body.paymentMethod,
                    hasPendingOrderAttempt = false,
                    pendingOrderRequest = null,
                    error = null,
                )
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                _state.value = _state.value.copy(
                    isSubmitting = false,
                    hasPendingOrderAttempt = persistedAttempt,
                    pendingOrderRequest = if (persistedAttempt) _state.value.pendingOrderRequest else null,
                    error = error.message ?: "Pesanan belum dapat dikirim. Aplikasi akan mempertahankan data untuk percobaan ulang yang sama.",
                )
            }
        }
    }

    fun dismissOrderResult() {
        _state.value = _state.value.copy(orderResult = null, orderPaymentMethod = null, pendingOrderRequest = null, hasPendingOrderAttempt = false, error = null)
    }

    private companion object {
        const val MAX_CART_LINES = 50
        const val MAX_QUANTITY = 1_000_000
    }
}
