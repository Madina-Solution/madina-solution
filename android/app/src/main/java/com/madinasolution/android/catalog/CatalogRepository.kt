package com.madinasolution.android.catalog

import com.madinasolution.core.network.CatalogApi
import com.madinasolution.core.network.CatalogDetailResponse
import com.madinasolution.core.network.CatalogResponse
import com.madinasolution.core.network.CatalogItem
import javax.inject.Inject

class CatalogRepository @Inject constructor(private val api: CatalogApi) {
    suspend fun load(query: String, kind: String, page: Int = 1): CatalogResponse =
        api.getCatalog(query = query.ifBlank { null }, kind = kind, page = page, pageSize = 12)

    suspend fun loadDetail(item: CatalogItem): CatalogDetailResponse =
        api.getDetail(kind = item.kind, slug = item.slug)
}
