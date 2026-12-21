package com.madinasolution.android.cart

import com.madinasolution.core.network.CheckoutApi
import com.madinasolution.core.network.CheckoutOptionsResponse
import com.madinasolution.core.network.CheckoutQuoteItemRequest
import com.madinasolution.core.network.CheckoutQuoteRequest
import com.madinasolution.core.network.CheckoutQuoteResponse
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class CartRepository @Inject constructor(
    private val checkoutApi: CheckoutApi,
    private val encryptedCartStore: EncryptedCartStore,
) {
    suspend fun loadCart(): List<CartItemDraft> = withContext(Dispatchers.IO) {
        encryptedCartStore.load()
    }

    suspend fun saveCart(items: List<CartItemDraft>) = withContext(Dispatchers.IO) {
        encryptedCartStore.save(items)
    }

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
