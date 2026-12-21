package com.madinasolution.core.network

import kotlinx.serialization.Serializable
import retrofit2.http.GET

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

interface CheckoutApi {
    @GET("api/v1/checkout/options")
    suspend fun getCheckoutOptions(): CheckoutOptionsResponse
}
