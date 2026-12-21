package com.madinasolution.core.network

import kotlinx.serialization.Serializable
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.POST
import java.util.UUID

@Serializable
data class OrderCustomerRequest(
    val name: String,
    val email: String,
    val phone: String,
    val whatsapp: String? = null,
)

@Serializable
data class OrderAddressRequest(
    val recipientName: String,
    val phone: String,
    val address: String,
    val city: String,
    val province: String,
    val district: String? = null,
    val postalCode: String? = null,
)

@Serializable
data class OrderItemRequest(
    val productId: String? = null,
    val serviceId: String? = null,
    val quantity: Int,
    val selectedOptions: Map<String, String> = emptyMap(),
    val notes: String? = null,
)

@Serializable
data class CreateOrderRequest(
    val customer: OrderCustomerRequest,
    val address: OrderAddressRequest? = null,
    val addressId: String? = null,
    val deliveryMethod: String,
    val paymentMethodId: String,
    val shippingMethodId: String? = null,
    val items: List<OrderItemRequest>,
    val notes: String? = null,
    val couponCode: String? = null,
)

@Serializable
data class CreatedOrder(
    val id: String,
    val orderNumber: String,
    val status: String,
    /** Decimal string from the server. Keep out of Double for calculations. */
    val total: String,
    /** Decimal string from the server. Keep out of Double for calculations. */
    val shippingCost: String,
    val createdAt: String,
)

@Serializable
data class OrderCreationResponse(
    val success: Boolean,
    val order: CreatedOrder? = null,
    val paymentMethod: CheckoutPaymentMethod? = null,
    val error: AuthApiError? = null,
)

interface OrdersApi {
    /**
     * The caller must reuse the same key after an ambiguous network failure.
     * Generate a new key only after receiving a definitive response or starting
     * a distinct checkout attempt.
     */
    @POST("api/orders")
    suspend fun createOrder(
        @Header("Idempotency-Key") idempotencyKey: String,
        @Body request: CreateOrderRequest,
    ): Response<OrderCreationResponse>
}

fun newOrderIdempotencyKey(): String = UUID.randomUUID().toString()
