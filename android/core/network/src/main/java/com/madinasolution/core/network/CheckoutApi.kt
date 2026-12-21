package com.madinasolution.core.network

import kotlinx.serialization.Serializable
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST

@Serializable
data class CheckoutOptionsResponse(
    val success: Boolean,
    val currency: String = "IDR",
    val paymentMethods: List<CheckoutPaymentMethod> = emptyList(),
    val shippingMethods: List<CheckoutShippingMethod> = emptyList(),
)

@Serializable
data class CheckoutPaymentMethod(
    val id: String,
    val type: String,
    val name: String,
    val bankName: String? = null,
    val accountNumber: String? = null,
    val accountHolder: String? = null,
    val logo: String? = null,
    val instructions: String? = null,
)

@Serializable
data class CheckoutShippingMethod(
    val id: String,
    val name: String,
    val courier: String? = null,
    /** Decimal string from PostgreSQL; do not parse into Double for payable totals. */
    val cost: String,
    val estimatedDaysMin: Int? = null,
    val estimatedDaysMax: Int? = null,
)

@Serializable
data class CheckoutQuoteItemRequest(
    val productId: String? = null,
    val serviceId: String? = null,
    val quantity: Int,
    val selectedOptions: Map<String, String> = emptyMap(),
    val notes: String? = null,
)

@Serializable
data class CheckoutQuoteRequest(
    val deliveryMethod: String,
    val shippingMethodId: String? = null,
    val items: List<CheckoutQuoteItemRequest>,
    val couponCode: String? = null,
)

@Serializable
data class CheckoutQuotedItem(
    val productId: String? = null,
    val serviceId: String? = null,
    val kind: String,
    val name: String,
    val quantity: Int,
    val unit: String,
    val unitPrice: String,
    val subtotal: String,
    val fulfillmentType: String,
)

@Serializable
data class CheckoutQuoteCoupon(
    val code: String,
    val discount: String,
)

@Serializable
data class CheckoutQuoteShipping(
    val id: String,
    val name: String,
    val courier: String? = null,
    val cost: String,
    val estimatedDaysMin: Int? = null,
    val estimatedDaysMax: Int? = null,
)

@Serializable
data class CheckoutQuoteResponse(
    val success: Boolean,
    val currency: String = "IDR",
    val priceAuthority: String,
    val isPriceLocked: Boolean = false,
    val items: List<CheckoutQuotedItem> = emptyList(),
    val subtotal: String,
    val discount: String,
    val shippingCost: String,
    val total: String,
    val coupon: CheckoutQuoteCoupon? = null,
    val shippingMethod: CheckoutQuoteShipping? = null,
)

interface CheckoutApi {
    @GET("api/v1/checkout/options")
    suspend fun getCheckoutOptions(): CheckoutOptionsResponse

    @POST("api/v1/checkout/quote")
    suspend fun getCheckoutQuote(@Body request: CheckoutQuoteRequest): Response<CheckoutQuoteResponse>
}
