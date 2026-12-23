package com.madinasolution.android.checkout

import com.madinasolution.core.network.AuthApiResponse
import com.madinasolution.core.network.LoginRequest
import com.madinasolution.core.network.RegisterRequest
import com.madinasolution.core.network.CheckoutOptionsResponse
import com.madinasolution.core.network.CheckoutQuoteItemRequest
import com.madinasolution.core.network.CheckoutQuoteRequest
import com.madinasolution.core.network.CheckoutQuoteResponse
import com.madinasolution.core.network.OrderCreationResponse
import com.madinasolution.core.network.CreateOrderRequest
import com.madinasolution.core.network.OrderAddressRequest
import com.madinasolution.core.network.OrderCustomerRequest
import com.madinasolution.core.network.OrderItemRequest
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CheckoutOptionsContractTest {
    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun decodesActivePaymentAndShippingOptions() {
        val response = json.decodeFromString<CheckoutOptionsResponse>("""
            {
              "success": true,
              "currency": "IDR",
              "paymentMethods": [
                {
                  "id": "payment-1",
                  "type": "bank_transfer",
                  "name": "Transfer Bank",
                  "bankName": "Bank Contoh",
                  "accountNumber": "1234567890",
                  "accountHolder": "Madina Solution",
                  "logo": null,
                  "instructions": "Gunakan nomor pesanan sebagai berita transfer."
                }
              ],
              "shippingMethods": [
                {
                  "id": "shipping-1",
                  "name": "Reguler",
                  "courier": "Kurir",
                  "cost": "15000.00",
                  "estimatedDaysMin": 2,
                  "estimatedDaysMax": 4
                }
              ]
            }
        """.trimIndent())

        assertTrue(response.success)
        assertEquals("IDR", response.currency)
        assertEquals("Transfer Bank", response.paymentMethods.single().name)
        assertEquals("1234567890", response.paymentMethods.single().accountNumber)
        assertEquals("15000.00", response.shippingMethods.single().cost)
        assertEquals(2, response.shippingMethods.single().estimatedDaysMin)
        assertEquals(4, response.shippingMethods.single().estimatedDaysMax)
    }

    @Test
    fun quoteRequestSupportsProductsServicesShippingAndCoupon() {
        val request = CheckoutQuoteRequest(
            deliveryMethod = "delivery",
            shippingMethodId = "shipping-1",
            items = listOf(
                CheckoutQuoteItemRequest(productId = "product-1", quantity = 2),
                CheckoutQuoteItemRequest(serviceId = "service-1", quantity = 1, selectedOptions = mapOf("size" to "A4")),
            ),
            couponCode = "HEMAT10",
        )
        val encoded = json.encodeToString(request)

        assertTrue(encoded.contains("\"productId\":\"product-1\""))
        assertTrue(encoded.contains("\"serviceId\":\"service-1\""))
        assertTrue(encoded.contains("\"shippingMethodId\":\"shipping-1\""))
        assertTrue(encoded.contains("\"couponCode\":\"HEMAT10\""))
    }

    @Test
    fun quoteResponseKeepsAllMoneyAsDecimalStringsAndMarksPriceUnlocked() {
        val response = json.decodeFromString<CheckoutQuoteResponse>("""
            {
              "success": true,
              "currency": "IDR",
              "priceAuthority": "server",
              "isPriceLocked": false,
              "items": [
                {
                  "productId": "product-1",
                  "serviceId": null,
                  "kind": "product",
                  "name": "Banner",
                  "quantity": 2,
                  "unit": "pcs",
                  "unitPrice": "12500.50",
                  "subtotal": "25001.00",
                  "fulfillmentType": "physical"
                }
              ],
              "subtotal": "25001.00",
              "discount": "2500.10",
              "shippingCost": "15000.00",
              "total": "37500.90",
              "coupon": { "code": "HEMAT10", "discount": "2500.10" },
              "shippingMethod": {
                "id": "shipping-1",
                "name": "Reguler",
                "courier": "Kurir",
                "cost": "15000.00",
                "estimatedDaysMin": 2,
                "estimatedDaysMax": 4
              }
            }
        """.trimIndent())

        assertEquals("server", response.priceAuthority)
        assertEquals(false, response.isPriceLocked)
        assertEquals("25001.00", response.subtotal)
        assertEquals("2500.10", response.discount)
        assertEquals("15000.00", response.shippingCost)
        assertEquals("37500.90", response.total)
        assertEquals("HEMAT10", response.coupon?.code)
        assertEquals("12500.50", response.items.single().unitPrice)
    }

    @Test
    fun orderResponsePreservesDecimalMoneyStrings() {
        val response = json.decodeFromString<OrderCreationResponse>("""
            {
              "success": true,
              "order": {
                "id": "order-1",
                "orderNumber": "MS-2026-000001",
                "status": "pending",
                "total": "12500.50",
                "shippingCost": "1500.00",
                "createdAt": "2026-12-21T10:00:00.000Z"
              },
              "paymentMethod": null
            }
        """.trimIndent())

        assertEquals("12500.50", response.order?.total)
        assertEquals("1500.00", response.order?.shippingCost)
    }

    @Test
    fun orderResponseIncludesManualBankTransferInstructions() {
        val response = json.decodeFromString<OrderCreationResponse>("""
            {
              "success": true,
              "order": {
                "id": "order-1",
                "orderNumber": "MS-2026-000002",
                "status": "pending",
                "total": "25000.00",
                "shippingCost": "0.00",
                "createdAt": "2026-12-21T10:00:00.000Z"
              },
              "paymentMethod": {
                "id": "payment-1",
                "type": "bank_transfer",
                "name": "Transfer Bank",
                "bankName": "Bank Contoh",
                "accountNumber": "1234567890",
                "accountHolder": "Madina Solution",
                "instructions": "Cantumkan nomor pesanan pada berita transfer."
              }
            }
        """.trimIndent())

        assertEquals("bank_transfer", response.paymentMethod?.type)
        assertEquals("Bank Contoh", response.paymentMethod?.bankName)
        assertEquals("1234567890", response.paymentMethod?.accountNumber)
        assertEquals("Madina Solution", response.paymentMethod?.accountHolder)
        assertEquals(
            "Cantumkan nomor pesanan pada berita transfer.",
            response.paymentMethod?.instructions,
        )
    }

    @Test
    fun pickupOrderDoesNotRequireAddress() {
        val request = CreateOrderRequest(
            customer = OrderCustomerRequest("Customer Test", "customer@example.test", "081234567890"),
            deliveryMethod = "pickup",
            paymentMethodId = "payment-1",
            items = listOf(OrderItemRequest(productId = "product-1", quantity = 1)),
        )

        assertEquals(null, request.address)
        assertEquals("pickup", request.deliveryMethod)
        assertEquals("payment-1", request.paymentMethodId)
    }

    @Test
    fun orderResponseIncludesManualBankTransferInstructions() {
        val response = json.decodeFromString<OrderCreationResponse>("""
            {
              "success": true,
              "order": {
                "id": "order-1",
                "orderNumber": "MS-2026-000002",
                "status": "pending",
                "total": "25000.00",
                "shippingCost": "0.00",
                "createdAt": "2026-12-21T10:00:00.000Z"
              },
              "paymentMethod": {
                "id": "payment-1",
                "type": "bank_transfer",
                "name": "Transfer Bank",
                "bankName": "Bank Contoh",
                "accountNumber": "1234567890",
                "accountHolder": "Madina Solution",
                "instructions": "Cantumkan nomor pesanan pada berita transfer."
              }
            }
        """.trimIndent())

        assertEquals("bank_transfer", response.paymentMethod?.type)
        assertEquals("Bank Contoh", response.paymentMethod?.bankName)
        assertEquals("1234567890", response.paymentMethod?.accountNumber)
        assertEquals("Madina Solution", response.paymentMethod?.accountHolder)
        assertEquals(
            "Cantumkan nomor pesanan pada berita transfer.",
            response.paymentMethod?.instructions,
        )
    }

    @Test
    fun pickupOrderDoesNotRequireAddress() {
        val request = CreateOrderRequest(
            customer = OrderCustomerRequest("Customer Test", "customer@example.test", "081234567890"),
            deliveryMethod = "pickup",
            paymentMethodId = "payment-1",
            items = listOf(OrderItemRequest(productId = "product-1", quantity = 1)),
        )

        assertEquals(null, request.address)
        assertEquals("pickup", request.deliveryMethod)
        assertEquals("payment-1", request.paymentMethodId)
    }

    @Test
    fun orderRequestSerializesProductServiceAndCouponFields() {
        val request = CreateOrderRequest(
            customer = OrderCustomerRequest("Customer Test", "customer@example.test", "081234567890"),
            address = OrderAddressRequest("Customer Test", "081234567890", "Jalan Uji 1", "Temanggung", "Jawa Tengah"),
            deliveryMethod = "delivery",
            paymentMethodId = "payment-1",
            shippingMethodId = "shipping-1",
            items = listOf(
                OrderItemRequest(productId = "product-1", quantity = 2),
                OrderItemRequest(serviceId = "service-1", quantity = 1, selectedOptions = mapOf("size" to "A4")),
            ),
            couponCode = "HEMAT10",
        )
        val encoded = json.encodeToString(request)

        assertTrue(encoded.contains("\"productId\":\"product-1\""))
        assertTrue(encoded.contains("\"serviceId\":\"service-1\""))
        assertTrue(encoded.contains("\"couponCode\":\"HEMAT10\""))
    }

    @Test
    fun loginAndRegistrationRequestsSerializeExpectedFields() {
        val loginJson = json.encodeToString(LoginRequest("customer@example.test", "correct-horse"))
        val registerJson = json.encodeToString(RegisterRequest("Customer Test", "customer@example.test", "081234567890", "correct-horse"))

        assertTrue(loginJson.contains("\"email\":\"customer@example.test\""))
        assertTrue(loginJson.contains("\"password\":\"correct-horse\""))
        assertTrue(registerJson.contains("\"name\":\"Customer Test\""))
        assertTrue(registerJson.contains("\"phone\":\"081234567890\""))
    }

    @Test
    fun currentUserResponseAllowsUnauthenticatedNullUser() {
        val response = json.decodeFromString<AuthApiResponse>("""
            { "success": true, "user": null }
        """.trimIndent())

        assertTrue(response.success)
        assertEquals(null, response.user)
    }

    @Test
    fun missingOptionalFieldsHaveSafeDefaults() {
        val response = json.decodeFromString<CheckoutOptionsResponse>("""
            {
              "success": true,
              "paymentMethods": [],
              "shippingMethods": []
            }
        """.trimIndent())

        assertEquals("IDR", response.currency)
        assertTrue(response.paymentMethods.isEmpty())
        assertTrue(response.shippingMethods.isEmpty())
    }
}
