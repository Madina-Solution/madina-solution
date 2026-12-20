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
}
