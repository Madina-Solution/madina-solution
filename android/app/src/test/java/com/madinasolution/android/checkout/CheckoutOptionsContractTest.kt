package com.madinasolution.android.checkout

import com.madinasolution.core.network.CheckoutOptionsResponse
import kotlinx.serialization.decodeFromString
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
