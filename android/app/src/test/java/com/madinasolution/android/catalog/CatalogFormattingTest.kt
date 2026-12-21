package com.madinasolution.android.catalog

import com.madinasolution.core.network.CatalogDetailResponse
import com.madinasolution.core.network.CatalogItem
import com.madinasolution.core.network.CatalogResponse
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CatalogFormattingTest {
    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun catalogItemDefaultsAreSafeForMissingOptionalApiFields() {
        val item = CatalogItem(id = "id", kind = "product", name = "Cetak", slug = "cetak")
        assertNull(item.price)
        assertNull(item.description)
        assertFalse(item.featured)
    }

    @Test
    fun catalogListContractDecodesActiveCatalogItem() {
        val response = json.decodeFromString<CatalogResponse>("""
            {
              "success": true,
              "items": [{
                "id": "3c9341df-ffb1-4d7d-8b4f-ff87f09b3481",
                "kind": "product",
                "name": "Cetak label",
                "slug": "cetak-label",
                "description": "Label untuk kemasan",
                "imageUrl": null,
                "price": 25000,
                "unit": "pcs",
                "minOrder": 10,
                "featured": true
              }],
              "page": 1,
              "pageSize": 12,
              "hasMore": false,
              "supportWhatsApp": "6281393005035"
            }
        """.trimIndent())
        assertTrue(response.success)
        assertEquals("Cetak label", response.items.single().name)
        assertEquals(25000.0, response.items.single().price!!, 0.0)
        assertEquals("6281393005035", response.supportWhatsApp)
    }

    @Test
    fun productDetailContractDecodesOptionalConfiguration() {
        val response = json.decodeFromString<CatalogDetailResponse>("""
            {
              "success": true,
              "type": "product",
              "supportWhatsApp": "6281393005035",
              "item": {
                "id": "id",
                "name": "Cetak label",
                "slug": "cetak-label",
                "fulfillmentType": "physical",
                "price": 25000,
                "specifications": { "Material": "Vinyl" },
                "options": [{
                  "id": "finish",
                  "name": "Finishing",
                  "key": "finish",
                  "type": "select",
                  "required": true,
                  "values": [{ "label": "Glossy", "value": "glossy", "priceModifier": 5000 }]
                }]
              }
            }
        """.trimIndent())
        assertEquals("product", response.type)
        assertEquals("Vinyl", response.item.specifications?.get("Material"))
        assertEquals("Glossy", response.item.options?.single()?.values?.single()?.label)
        assertNull(response.item.description)
    }


    @Test
    fun productDetailContractDecodesDatabaseDecimalRatingAsString() {
        val response = json.decodeFromString<CatalogDetailResponse>("""
            {
              "success": true,
              "type": "product",
              "item": {
                "id": "product-id",
                "name": "Kartu nama",
                "slug": "kartu-nama",
                "rating": "4.8",
                "reviewCount": 17,
                "price": 12500
              }
            }
        """.trimIndent())

        assertEquals("4.8", response.item.rating)
        assertEquals(17, response.item.reviewCount)
        assertEquals(12500.0, response.item.price!!, 0.0)
    }

    @Test
    fun serviceDetailContractDecodesFeaturesDeliverablesAndProcessSteps() {
        val response = json.decodeFromString<CatalogDetailResponse>("""
            {
              "success": true,
              "type": "service",
              "supportWhatsApp": "6281234567890",
              "item": {
                "id": "service-id",
                "name": "Desain identitas merek",
                "slug": "desain-identitas-merek",
                "description": "Layanan identitas visual untuk usaha.",
                "shortDescription": "Identitas visual usaha.",
                "imageUrl": "https://example.test/brand.jpg",
                "images": ["https://example.test/brand-1.jpg"],
                "price": 85000,
                "features": ["Riset singkat", "Konsep visual"],
                "deliverables": ["Logo utama", "Panduan warna"],
                "processSteps": [
                  { "title": "Brief", "description": "Mengumpulkan kebutuhan." },
                  { "title": "Konsep", "description": "Menyusun arah visual." }
                ],
                "estimatedDays": 5,
                "options": [
                  {
                    "id": "package",
                    "name": "Paket",
                    "key": "package",
                    "type": "select",
                    "required": true,
                    "values": [
                      { "label": "Dasar", "value": "basic", "priceModifier": 0 },
                      { "label": "Lengkap", "value": "full", "priceModifier": 50000 }
                    ]
                  }
                ]
              }
            }
        """.trimIndent())

        assertEquals("service", response.type)
        assertEquals("Identitas visual usaha.", response.item.shortDescription)
        assertEquals(listOf("Riset singkat", "Konsep visual"), response.item.features)
        assertEquals(listOf("Logo utama", "Panduan warna"), response.item.deliverables)
        assertEquals("Brief", response.item.processSteps?.first()?.title)
        assertEquals(2, response.item.processSteps?.size)
        assertEquals(50000.0, response.item.options?.single()?.values?.last()?.priceModifier!!, 0.0)
        assertEquals("6281234567890", response.supportWhatsApp)
    }

}
