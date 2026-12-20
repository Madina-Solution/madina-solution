package com.madinasolution.android.catalog

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.madinasolution.core.network.CatalogDetailResponse
import com.madinasolution.core.network.CatalogItem
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface CatalogState {
    data object Loading : CatalogState
    data class Ready(
        val items: List<CatalogItem>,
        val supportWhatsApp: String,
        val page: Int,
        val hasMore: Boolean,
        val loadingMore: Boolean = false,
    ) : CatalogState
    data class Failed(val message: String) : CatalogState
}

sealed interface CatalogDetailState {
    data object Loading : CatalogDetailState
    data class Ready(val response: CatalogDetailResponse) : CatalogDetailState
    data object Failed : CatalogDetailState
}

@HiltViewModel
class CatalogViewModel @Inject constructor(private val repository: CatalogRepository) : ViewModel() {
    private val _state = MutableStateFlow<CatalogState>(CatalogState.Loading)
    val state = _state.asStateFlow()
    private val _query = MutableStateFlow("")
    val query = _query.asStateFlow()
    private val _kind = MutableStateFlow("all")
    val kind = _kind.asStateFlow()
    private val _detail = MutableStateFlow<CatalogDetailState?>(null)
    val detail = _detail.asStateFlow()
    private var detailJob: Job? = null
    private var searchJob: Job? = null
    private var loadJob: Job? = null

    init { refresh() }

    fun search(value: String) {
        _query.value = value
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            delay(250)
            refresh()
        }
    }

    fun selectKind(value: String) {
        searchJob?.cancel()
        _kind.value = value
        refresh()
    }

    fun refresh() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _state.value = CatalogState.Loading
            _state.value = try {
                repository.load(_query.value.trim(), _kind.value).let { response ->
                    CatalogState.Ready(response.items, response.supportWhatsApp, response.page, response.hasMore)
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                CatalogState.Failed("Kami belum dapat memuat katalog. Periksa koneksi lalu coba lagi.")
            }
        }
    }

    fun loadMore() {
        val current = _state.value as? CatalogState.Ready ?: return
        if (!current.hasMore || current.loadingMore) return
        _state.value = current.copy(loadingMore = true)
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _state.value = try {
                val next = repository.load(_query.value.trim(), _kind.value, current.page + 1)
                current.copy(
                    items = (current.items + next.items).distinctBy { "${it.kind}:${it.id}" },
                    supportWhatsApp = next.supportWhatsApp.ifBlank { current.supportWhatsApp },
                    page = next.page,
                    hasMore = next.hasMore,
                    loadingMore = false,
                )
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                current.copy(loadingMore = false)
            }
        }
    }

    fun loadDetail(item: CatalogItem) {
        detailJob?.cancel()
        _detail.value = CatalogDetailState.Loading
        detailJob = viewModelScope.launch {
            _detail.value = try {
                CatalogDetailState.Ready(repository.loadDetail(item))
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                CatalogDetailState.Failed
            }
        }
    }

    fun clearDetail() {
        detailJob?.cancel()
        _detail.value = null
    }
}
