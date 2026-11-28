package com.fixora.app.feature.income.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fixora.app.core.network.ApiError
import com.fixora.app.core.network.ApiResult
import com.fixora.app.core.session.SessionRepository
import com.fixora.app.feature.income.data.IncomeRepository
import com.fixora.app.feature.income.domain.IncomeBranch
import com.fixora.app.feature.income.domain.IncomeEntry
import com.fixora.app.feature.income.domain.IncomeFilters
import com.fixora.app.feature.income.domain.IncomePeriod
import com.fixora.app.feature.income.domain.IncomeRules
import com.fixora.app.feature.income.domain.IncomeTotals
import com.fixora.app.feature.income.domain.SettlementFilter
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

data class IncomeUiState(
    val filters: IncomeFilters = IncomeFilters(),
    val isLoading: Boolean = true,
    val loadError: ApiError? = null,
    /** Todas las sucursales de la cuenta: con el filtro de una, la API solo regresa esa. */
    val branches: List<IncomeBranch> = emptyList(),
    val totals: IncomeTotals? = null,
    val entries: List<IncomeEntry> = emptyList(),
    val page: Int = 0,
    val totalPages: Int = 0,
    val isLoadingMore: Boolean = false,
    val loadMoreError: ApiError? = null,
) {
    val canLoadMore: Boolean get() = page in 1 until totalPages
}

/**
 * Registro de ingresos (ANDROID-34): lo cobrado por servicio con bruto, comisión y neto, filtrado
 * por periodo, sucursal y si ya se liquidó; arriba, lo que se le debe a la plataforma.
 */
@HiltViewModel
class IncomeViewModel @Inject constructor(
    private val repository: IncomeRepository,
) : ViewModel() {

    internal var today: () -> LocalDate = LocalDate::now

    private val _uiState = MutableStateFlow(IncomeUiState())
    val uiState: StateFlow<IncomeUiState> = _uiState.asStateFlow()

    private var loadJob: Job? = null

    init {
        load(showLoading = true)
    }

    fun retry() = load(showLoading = true)

    /** Al volver a la pantalla: pudo confirmarse un pago mientras tanto. */
    fun refresh() = load(showLoading = false)

    fun selectPeriod(period: IncomePeriod) = changeFilters { it.copy(period = period) }

    fun selectBranch(branchId: String?) = changeFilters { it.copy(branchId = branchId) }

    fun selectSettlement(filter: SettlementFilter) = changeFilters { it.copy(settlement = filter) }

    private fun changeFilters(change: (IncomeFilters) -> IncomeFilters) {
        val filters = change(_uiState.value.filters)
        if (filters == _uiState.value.filters) return
        _uiState.update { it.copy(filters = filters) }
        load(showLoading = true)
    }

    /** Vuelve a pedir desde la primera página con los filtros actuales. */
    private fun load(showLoading: Boolean) {
        val filters = _uiState.value.filters
        if (showLoading) _uiState.update { it.copy(isLoading = true, loadError = null, loadMoreError = null) }
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            when (val result = repository.income(filters, today(), page = 1)) {
                is ApiResult.Success -> _uiState.update {
                    val data = result.data
                    it.copy(
                        isLoading = false,
                        loadError = null,
                        branches = if (filters.branchId == null) data.branches else it.branches.ifEmpty { data.branches },
                        totals = data.totals,
                        entries = data.entries,
                        page = data.page,
                        totalPages = data.totalPages,
                    )
                }
                is ApiResult.Failure -> _uiState.update {
                    if (!showLoading && it.totals != null) it.copy(isLoading = false) else it.copy(isLoading = false, totals = null, entries = emptyList(), loadError = result.error)
                }
            }
        }
    }

    fun loadMore() {
        val state = _uiState.value
        if (!state.canLoadMore || state.isLoadingMore || state.isLoading) return
        val filters = state.filters
        _uiState.update { it.copy(isLoadingMore = true, loadMoreError = null) }
        viewModelScope.launch {
            when (val result = repository.income(filters, today(), page = state.page + 1)) {
                is ApiResult.Success -> _uiState.update {
                    // Si cambiaron los filtros mientras tanto, esta página ya no sirve.
                    if (it.filters != filters) {
                        it.copy(isLoadingMore = false)
                    } else {
                        val known = it.entries.map(IncomeEntry::requestId).toSet()
                        it.copy(
                            isLoadingMore = false,
                            entries = it.entries + result.data.entries.filterNot { e -> e.requestId in known },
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

/** Si la cuenta ve la entrada a Ingresos en su inicio: solo el dueño y el gerente. */
@HiltViewModel
class IncomeAccessViewModel @Inject constructor(
    sessionRepository: SessionRepository,
) : ViewModel() {
    val canSee: StateFlow<Boolean> = sessionRepository.session
        .map { IncomeRules.canSee(it?.role) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)
}
