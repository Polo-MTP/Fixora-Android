package com.fixora.app.feature.stats.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fixora.app.core.network.ApiError
import com.fixora.app.core.network.ApiResult
import com.fixora.app.feature.stats.data.StatsRepository
import com.fixora.app.feature.stats.domain.ProviderDashboard
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

data class ProviderStatsUiState(
    val isLoading: Boolean = true,
    val dashboard: ProviderDashboard? = null,
    val error: ApiError? = null,
)

/** Estadísticas del inicio del proveedor (ANDROID-32): las de hoy y las de los últimos 30 días. */
@HiltViewModel
class ProviderStatsViewModel @Inject constructor(
    private val repository: StatsRepository,
) : ViewModel() {

    internal var today: () -> LocalDate = LocalDate::now

    private val _uiState = MutableStateFlow(ProviderStatsUiState())
    val uiState: StateFlow<ProviderStatsUiState> = _uiState.asStateFlow()

    private var job: Job? = null

    init {
        refresh()
    }

    /** Al volver al inicio: pudo llegar o terminarse una solicitud. */
    fun refresh() {
        job?.cancel()
        job = viewModelScope.launch {
            when (val result = repository.dashboard(today())) {
                is ApiResult.Success -> _uiState.update { ProviderStatsUiState(isLoading = false, dashboard = result.data) }
                // Si ya había números en pantalla, un fallo al refrescar no los quita.
                is ApiResult.Failure -> _uiState.update {
                    if (it.dashboard != null) it.copy(isLoading = false) else it.copy(isLoading = false, error = result.error)
                }
            }
        }
    }
}
