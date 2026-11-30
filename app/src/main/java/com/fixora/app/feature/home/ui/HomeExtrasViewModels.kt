package com.fixora.app.feature.home.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fixora.app.core.network.ApiResult
import com.fixora.app.feature.home.data.ClientOriginSource
import com.fixora.app.feature.home.data.HomeExtrasRepository
import com.fixora.app.feature.home.domain.ActiveService
import com.fixora.app.feature.home.domain.Recommendation
import com.fixora.app.feature.home.domain.RecentBusiness
import com.fixora.app.feature.home.domain.RecentBusinessRules
import com.fixora.app.feature.history.data.HistoryRepository
import com.fixora.app.feature.history.domain.HistoryFilter
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** El servicio en curso para el banner del inicio (ANDROID-36). */
@HiltViewModel
class ActiveServiceViewModel @Inject constructor(
    private val repository: HomeExtrasRepository,
) : ViewModel() {
    private val _active = MutableStateFlow<ActiveService?>(null)
    val active: StateFlow<ActiveService?> = _active.asStateFlow()

    private var job: Job? = null

    init {
        refresh()
    }

    /** Al volver al inicio: el servicio pudo avanzar o terminar. */
    fun refresh() {
        job?.cancel()
        job = viewModelScope.launch {
            // Si falla, se deja lo que había: no hay que esconder un servicio que sí está en curso.
            (repository.activeService() as? ApiResult.Success)?.let { _active.value = it.data }
        }
    }
}

data class RecommendationsUiState(
    val items: List<Recommendation> = emptyList(),
    /** No hay ubicación ni dirección guardada desde dónde recomendar. */
    val noOrigin: Boolean = false,
)

/** Servicios recomendados cerca del cliente (ANDROID-36). */
@HiltViewModel
class RecommendationsViewModel @Inject constructor(
    private val repository: HomeExtrasRepository,
    private val origin: ClientOriginSource,
) : ViewModel() {
    private val _uiState = MutableStateFlow(RecommendationsUiState())
    val uiState: StateFlow<RecommendationsUiState> = _uiState.asStateFlow()

    private var job: Job? = null

    init {
        refresh()
    }

    fun refresh() {
        if (job?.isActive == true) return
        job = viewModelScope.launch {
            val from = origin.origin()
            if (from == null) {
                _uiState.update { it.copy(noOrigin = it.items.isEmpty()) }
                return@launch
            }
            when (val result = repository.recommendations(from)) {
                is ApiResult.Success -> _uiState.value = RecommendationsUiState(items = result.data)
                // Con recomendaciones en pantalla, un fallo no las quita; sin ellas, la sección no aparece.
                is ApiResult.Failure -> Unit
            }
        }
    }
}

/**
 * Los últimos negocios a los que el cliente les pidió servicio (ANDROID-47). Salen de la primera
 * página de su historial; si falla, la sección no aparece y el inicio sigue igual.
 */
@HiltViewModel
class RecentBusinessesViewModel @Inject constructor(
    private val history: HistoryRepository,
) : ViewModel() {
    private val _items = MutableStateFlow<List<RecentBusiness>>(emptyList())
    val items: StateFlow<List<RecentBusiness>> = _items.asStateFlow()

    private var job: Job? = null

    init {
        refresh()
    }

    /** Al volver al inicio: pudo terminar o pedirse otro servicio. */
    fun refresh() {
        if (job?.isActive == true) return
        job = viewModelScope.launch {
            when (val result = history.list(HistoryFilter.All, page = 1)) {
                is ApiResult.Success -> _items.value = RecentBusinessRules.from(result.data.items)
                is ApiResult.Failure -> Unit
            }
        }
    }
}
