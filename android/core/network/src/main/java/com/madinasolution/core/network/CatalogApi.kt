package com.madinasolution.core.network

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

@Serializable
data class CatalogResponse(
    val success: Boolean,
    val items: List<CatalogItem> = emptyList(),
    val page: Int = 1,
    val pageSize: Int = 20,
    val hasMore: Boolean = false,
    val supportWhatsApp: String = "",
)

@Serializable
data class CatalogItem(
    val id: String,
    val kind: String,
    val name: String,
    val slug: String,
    val description: String? = null,
    @SerialName("imageUrl") val imageUrl: String? = null,
    val price: Double? = null,
    val unit: String? = null,
    val minOrder: Int? = null,
    val featured: Boolean = false,
)

@Serializable
data class CatalogDetailResponse(
    val success: Boolean,
    val type: String,
    val item: CatalogDetail,
    val supportWhatsApp: String = "",
)

@Serializable
data class CatalogDetail(
    val id: String,
    val fulfillmentType: String = "physical",
    val name: String,
    val slug: String,
    val description: String? = null,
    val shortDescription: String? = null,
    @SerialName("imageUrl") val imageUrl: String? = null,
    val images: List<String>? = null,
    val price: Double? = null,
    val unit: String? = null,
    val minOrder: Int? = null,
    val specifications: Map<String, String>? = null,
    val options: List<CatalogOption>? = null,
    val productionDays: Int? = null,
    val estimatedDays: Int? = null,
    val rating: String? = null,
    val reviewCount: Int? = null,
    val features: List<String>? = null,
    val deliverables: List<String>? = null,
    val processSteps: List<CatalogProcessStep>? = null,
    val featured: Boolean = false,
)

@Serializable
data class CatalogOption(
    val id: String = "",
    val name: String = "",
    val key: String = "",
    val type: String = "text",
    val required: Boolean = false,
    val defaultValue: String? = null,
    val placeholder: String? = null,
    val helpText: String? = null,
    val displayOrder: Int? = null,
    val validation: CatalogOptionValidation? = null,
    val values: List<CatalogOptionValue>? = null,
)

@Serializable
data class CatalogOptionValidation(
    val min: Double? = null,
    val max: Double? = null,
    val minLength: Int? = null,
    val maxLength: Int? = null,
    val pattern: String? = null,
)

@Serializable
data class CatalogOptionValue(
    val label: String = "",
    val value: String = "",
    val priceModifier: Double? = null,
    val description: String? = null,
)

@Serializable
data class CatalogProcessStep(val title: String = "", val description: String = "")

interface CatalogApi {
    @GET("api/v1/catalog/{kind}/{slug}")
    suspend fun getDetail(@Path("kind") kind: String, @Path("slug") slug: String): CatalogDetailResponse

    @GET("api/v1/catalog")
    suspend fun getCatalog(
        @Query("q") query: String? = null,
        @Query("kind") kind: String = "all",
        @Query("page") page: Int = 1,
        @Query("pageSize") pageSize: Int = 20,
    ): CatalogResponse
}
