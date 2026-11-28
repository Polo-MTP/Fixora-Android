package com.fixora.app.feature.reports.ui

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fixora.app.core.network.ApiError
import com.fixora.app.core.network.ApiResult
import com.fixora.app.feature.reports.data.ReportsRepository
import com.fixora.app.feature.reports.domain.ReportDetail
import com.fixora.app.feature.reports.domain.ReportRules
import com.fixora.app.feature.reports.domain.ReportSummary
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ReportsListUiState(
    val isLoading: Boolean = true,
    val loadError: ApiError? = null,
    val items: List<ReportSummary> = emptyList(),
    val page: Int = 0,
    val totalPages: Int = 0,
    val isLoadingMore: Boolean = false,
) {
    val canLoadMore: Boolean get() = page in 1 until totalPages
}

/** Mis reportes (ANDROID-30): los que levantó la cuenta, del más reciente al más antiguo. */
@HiltViewModel
class ReportsListViewModel @Inject constructor(
    private val repository: ReportsRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow(ReportsListUiState())
    val uiState: StateFlow<ReportsListUiState> = _uiState.asStateFlow()

    private var loadJob: Job? = null

    init {
        load(showLoading = true)
    }

    fun retry() = load(showLoading = true)

    /** Al volver: Soporte pudo responder o cambiar el estado. */
    fun refresh() = load(showLoading = false)

    private fun load(showLoading: Boolean) {
        if (showLoading) _uiState.update { it.copy(isLoading = true, loadError = null) }
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            when (val result = repository.list(page = 1)) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(isLoading = false, loadError = null, items = result.data.items, page = result.data.page, totalPages = result.data.totalPages)
                }
                is ApiResult.Failure -> _uiState.update {
                    if (!showLoading && it.page > 0) it.copy(isLoading = false) else it.copy(isLoading = false, loadError = result.error)
                }
            }
        }
    }

    fun loadMore() {
        val state = _uiState.value
        if (!state.canLoadMore || state.isLoadingMore || state.isLoading) return
        _uiState.update { it.copy(isLoadingMore = true) }
        viewModelScope.launch {
            when (val result = repository.list(page = state.page + 1)) {
                is ApiResult.Success -> _uiState.update {
                    val known = it.items.map(ReportSummary::id).toSet()
                    it.copy(
                        isLoadingMore = false,
                        items = it.items + result.data.items.filterNot { item -> item.id in known },
                        page = result.data.page,
                        totalPages = result.data.totalPages,
                    )
                }
                is ApiResult.Failure -> _uiState.update { it.copy(isLoadingMore = false) }
            }
        }
    }
}

data class ReportDetailUiState(
    val isLoading: Boolean = true,
    val report: ReportDetail? = null,
    val loadError: ApiError? = null,
    val comment: String = "",
    val isSending: Boolean = false,
    val sendError: ApiError? = null,
)

/** Detalle de un reporte (ANDROID-30): su bitácora con las respuestas de Soporte y para comentar. */
@HiltViewModel
class ReportDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: ReportsRepository,
) : ViewModel() {

    private val reportId: String = checkNotNull(savedStateHandle["reportId"])

    private val _uiState = MutableStateFlow(ReportDetailUiState())
    val uiState: StateFlow<ReportDetailUiState> = _uiState.asStateFlow()

    init {
        load(showLoading = true)
    }

    fun retry() = load(showLoading = true)

    fun refresh() = load(showLoading = false)

    private fun load(showLoading: Boolean) {
        if (showLoading) _uiState.update { it.copy(isLoading = true, loadError = null) }
        viewModelScope.launch {
            when (val result = repository.detail(reportId)) {
                is ApiResult.Success -> _uiState.update { it.copy(isLoading = false, loadError = null, report = result.data) }
                is ApiResult.Failure -> _uiState.update {
                    if (it.report != null) it.copy(isLoading = false) else it.copy(isLoading = false, loadError = result.error)
                }
            }
        }
    }

    fun onCommentChange(text: String) = _uiState.update { it.copy(comment = text.take(ReportRules.MAX_COMMENT), sendError = null) }

    fun sendComment() {
        val state = _uiState.value
        val body = state.comment.trim()
        if (body.isEmpty() || state.isSending || state.report?.canComment != true) return
        _uiState.update { it.copy(isSending = true, sendError = null) }
        viewModelScope.launch {
            when (val result = repository.comment(reportId, body)) {
                is ApiResult.Success -> _uiState.update { current ->
                    current.copy(
                        isSending = false,
                        comment = "",
                        report = current.report?.let { it.copy(events = it.events + result.data) },
                    )
                }
                is ApiResult.Failure -> {
                    _uiState.update { it.copy(isSending = false, sendError = result.error) }
                    // 409: Soporte cerró el caso mientras tanto; se recarga para mostrarlo cerrado.
                    val error = result.error
                    if (error is ApiError.Http && error.status == 409) load(showLoading = false)
                }
            }
        }
    }
}
