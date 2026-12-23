package com.madinasolution.android.cart

import com.madinasolution.core.network.CheckoutApi
import com.madinasolution.core.network.CheckoutOptionsResponse
import com.madinasolution.core.network.CheckoutQuoteItemRequest
import com.madinasolution.core.network.CheckoutQuoteRequest
import com.madinasolution.core.network.CheckoutQuoteResponse
import com.madinasolution.core.network.CreateOrderRequest
import com.madinasolution.core.network.OrderCreationResponse
import com.madinasolution.core.network.OrdersApi
import java.util.UUID
import retrofit2.Response
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class PersistedOrderAttempt(
    val idempotencyKey: String,
    val request: CreateOrderRequest,
    val reused: Boolean,
)

class CartRepository @Inject constructor(
    private val checkoutApi: CheckoutApi,
    private val ordersApi: OrdersApi,
    private val encryptedCartStore: EncryptedCartStore,
) {
    suspend fun loadCart(): List<CartItemDraft> = withContext(Dispatchers.IO) {
        encryptedCartStore.load()
    }

    suspend fun saveCart(items: List<CartItemDraft>) = withContext(Dispatchers.IO) {
        encryptedCartStore.save(items)
        // Any cart-line edit changes the order payload; an earlier key must
        // not be reused with a different basket after an ambiguous failure.
        encryptedCartStore.clearOrderKey()
    }

    /**
     * Persists the exact payload before submit without invalidating a key
     * retained from an ambiguous earlier network attempt.
     */
    suspend fun persistCartForSubmission(items: List<CartItemDraft>) = withContext(Dispatchers.IO) {
        encryptedCartStore.save(items)
    }

    suspend fun loadPendingOrderAttempt(): PersistedOrderAttempt? = withContext(Dispatchers.IO) {
        val key = encryptedCartStore.loadOrderKey()
        val request = encryptedCartStore.loadOrderRequest()
        if (key == null || request == null) {
            encryptedCartStore.clearOrderKey()
            null
        } else {
            PersistedOrderAttempt(key, request, reused = true)
        }
    }

    suspend fun getOrCreateOrderAttempt(request: CreateOrderRequest): PersistedOrderAttempt =
        withContext(Dispatchers.IO) {
            val existingKey = encryptedCartStore.loadOrderKey()
            val existingRequest = encryptedCartStore.loadOrderRequest()
            if (existingKey != null && existingRequest != null) {
                return@withContext PersistedOrderAttempt(existingKey, existingRequest, reused = true)
            }

            encryptedCartStore.clearOrderKey()
            val newKey = UUID.randomUUID().toString()
            try {
                encryptedCartStore.saveOrderKey(newKey)
                encryptedCartStore.saveOrderRequest(request)
            } catch (error: Exception) {
                encryptedCartStore.clearOrderKey()
                throw error
            }
            PersistedOrderAttempt(newKey, request, reused = false)
        }

    suspend fun clearOrderKey() = withContext(Dispatchers.IO) {
        encryptedCartStore.clearOrderKey()
    }

    suspend fun clearCart() = withContext(Dispatchers.IO) {
        encryptedCartStore.clear()
        encryptedCartStore.clearOrderKey()
    }

    suspend fun createOrder(
        idempotencyKey: String,
        request: CreateOrderRequest,
    ): Response<OrderCreationResponse> = ordersApi.createOrder(idempotencyKey, request)

    suspend fun loadCheckoutOptions(): CheckoutOptionsResponse =
        checkoutApi.getCheckoutOptions()

    suspend fun quote(
        items: List<CartItemDraft>,
        deliveryMethod: String,
        shippingMethodId: String?,
        couponCode: String?,
    ): CheckoutQuoteResponse {
        val response = checkoutApi.getCheckoutQuote(
            CheckoutQuoteRequest(
                deliveryMethod = deliveryMethod,
                shippingMethodId = shippingMethodId,
                items = items.map { item ->
                    CheckoutQuoteItemRequest(
                        productId = item.productId,
                        serviceId = item.serviceId,
                        quantity = item.quantity,
                        selectedOptions = item.selectedOptions,
                        notes = item.notes.ifBlank { null },
                    )
                },
                couponCode = couponCode?.trim()?.takeIf(String::isNotBlank),
            ),
        )
        if (!response.isSuccessful) {
            val errorCode = response.code()
            throw CartException(
                when (errorCode) {
                    401 -> "Silakan masuk untuk melanjutkan konfigurasi file atau akun."
                    429 -> "Terlalu banyak permintaan. Coba lagi sebentar."
                    else -> "Harga sementara belum dapat dihitung. Periksa pilihan lalu coba lagi."
                },
            )
        }
        return response.body()?.takeIf { it.success }
            ?: throw CartException("Server belum mengembalikan hasil perhitungan harga.")
    }
}

class CartException(message: String) : Exception(message)
