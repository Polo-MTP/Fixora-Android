package com.fixora.app.feature.history.ui

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fixora.app.core.network.ApiError
import com.fixora.app.core.network.ApiResult
import com.fixora.app.feature.history.data.HistoryRepository
import com.fixora.app.feature.history.domain.HistoryDetail
import com.fixora.app.feature.history.domain.HistoryFilter
import com.fixora.app.feature.history.domain.HistoryItem
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class HistoryListUiState(
    val filter: HistoryFilter = HistoryFilter.All,
    val isLoading: Boolean = true,
    val loadError: ApiError? = null,
    val items: List<HistoryItem> = emptyList(),
    val page: Int = 0,
    val totalPages: Int = 0,
    val isLoadingMore: Boolean = false,
    val loadMoreError: ApiError? = null,
) {
    val canLoadMore: Boolean get() = page in 1 until totalPages
}

/** Historial de servicios del cliente (ANDROID-37): del más reciente al más antiguo, con filtro. */
@HiltViewModel
class HistoryListViewModel @Inject constructor(
    private val repository: HistoryRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(HistoryListUiState())
    val uiState: StateFlow<HistoryListUiState> = _uiState.asStateFlow()

    private var loadJob: Job? = null

    init {
        load(showLoading = true)
    }

    fun retry() = load(showLoading = true)

    /** Al volver a la pestaña: pudo terminar un servicio o llegar una reseña. */
    fun refresh() = load(showLoading = false)

    fun selectFilter(filter: HistoryFilter) {
        if (filter == _uiState.value.filter) return
        _uiState.update { it.copy(filter = filter) }
        load(showLoading = true)
    }

    private fun load(showLoading: Boolean) {
        val filter = _uiState.value.filter
        if (showLoading) _uiState.update { it.copy(isLoading = true, loadError = null, loadMoreError = null) }
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            when (val result = repository.list(filter, page = 1)) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(isLoading = false, loadError = null, items = result.data.items, page = result.data.page, totalPages = result.data.totalPages)
                }
                is ApiResult.Failure -> _uiState.update {
                    if (!showLoading && it.page > 0) it.copy(isLoading = false) else it.copy(isLoading = false, items = emptyList(), page = 0, loadError = result.error)
                }
            }
        }
    }

    fun loadMore() {
        val state = _uiState.value
        if (!state.canLoadMore || state.isLoadingMore || state.isLoading) return
        _uiState.update { it.copy(isLoadingMore = true, loadMoreError = null) }
        viewModelScope.launch {
            when (val result = repository.list(state.filter, page = state.page + 1)) {
                is ApiResult.Success -> _uiState.update {
                    if (it.filter != state.filter) {
                        it.copy(isLoadingMore = false)
                    } else {
                        val known = it.items.map(HistoryItem::id).toSet()
                        it.copy(
                            isLoadingMore = false,
                            items = it.items + result.data.items.filterNot { item -> item.id in known },
                            page = result.data.page,
                            totalPages = result.data.totalPages,
                        )
                    }
                }
                is ApiResult.Failure -> _uiState.update { it.copy(isLoadingMore = false, loadMoreError = result.error) }
            }
        }
    }
}

data class HistoryDetailUiState(
    val isLoading: Boolean = true,
    val detail: HistoryDetail? = null,
    val error: ApiError? = null,
)

/** Detalle de un servicio del historial con su desglose (ANDROID-37). */
@HiltViewModel
class HistoryDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: HistoryRepository,
) : ViewModel() {

    private val requestId: String = checkNotNull(savedStateHandle["requestId"])

    private val _uiState = MutableStateFlow(HistoryDetailUiState())
    val uiState: StateFlow<HistoryDetailUiState> = _uiState.asStateFlow()

    init {
        load(showLoading = true)
    }

    fun retry() = load(showLoading = true)

    /** Al volver de calificar o del chat. */
    fun refresh() = load(showLoading = false)

    private fun load(showLoading: Boolean) {
        if (showLoading) _uiState.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            when (val result = repository.detail(requestId)) {
                is ApiResult.Success -> _uiState.value = HistoryDetailUiState(isLoading = false, detail = result.data)
                is ApiResult.Failure -> _uiState.update {
                    if (it.detail != null) it.copy(isLoading = false) else it.copy(isLoading = false, error = result.error)
                }
            }
        }
    }
}
