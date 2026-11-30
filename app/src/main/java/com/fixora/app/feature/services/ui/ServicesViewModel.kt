package com.fixora.app.feature.services.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fixora.app.core.network.ApiError
import com.fixora.app.core.network.ApiResult
import com.fixora.app.feature.servicerequest.domain.ServiceRequest
import com.fixora.app.feature.services.data.ProviderServicesRepository
import com.fixora.app.feature.services.domain.ServiceGroup
import com.fixora.app.feature.services.domain.ServiceRules
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import javax.inject.Inject

/** Una de las tres listas: lo cargado, su página y si falló. */
data class GroupState(
    val isLoading: Boolean = true,
    val error: ApiError? = null,
    val items: List<ServiceRequest> = emptyList(),
    val page: Int = 0,
    val totalPages: Int = 0,
    val isLoadingMore: Boolean = false,
    val loadMoreError: ApiError? = null,
) {
    val canLoadMore: Boolean get() = page in 1 until totalPages
}

data class ServicesUiState(
    val selected: ServiceGroup = ServiceGroup.Pending,
    val groups: Map<ServiceGroup, GroupState> = emptyMap(),
) {
    val current: GroupState get() = groups[selected] ?: GroupState()

    /** Cuántas hay por responder, para el contador de la pestaña; null mientras carga. */
    val pendingCount: Int? get() = groups[ServiceGroup.Pending]?.takeIf { !it.isLoading && it.error == null }?.items?.size
}

/**
 * Pestaña Servicios del técnico (ANDROID-45): lo que tiene por responder, lo que está en curso o
 * agendado y su historial. Por atender y En curso se cargan al entrar; el historial, al abrirlo.
 */
@HiltViewModel
class ServicesViewModel @Inject constructor(
    private val repository: ProviderServicesRepository,
) : ViewModel() {

    /** Para las pruebas. */
    internal var now: () -> Instant = Instant::now

    private val _uiState = MutableStateFlow(ServicesUiState())
    val uiState: StateFlow<ServicesUiState> = _uiState.asStateFlow()

    private val jobs = mutableMapOf<ServiceGroup, Job>()

    init {
        load(ServiceGroup.Pending, showLoading = true)
        load(ServiceGroup.Active, showLoading = true)
    }

    fun select(group: ServiceGroup) {
        if (group == _uiState.value.selected) return
        _uiState.update { it.copy(selected = group) }
        if (group !in _uiState.value.groups) load(group, showLoading = true)
    }

    fun retry() = load(_uiState.value.selected, showLoading = true)

    /** Al volver a la pestaña: pudo llegar una solicitud o avanzar un servicio. */
    fun refresh() {
        _uiState.value.groups.keys.forEach { load(it, showLoading = false) }
    }

    private fun load(group: ServiceGroup, showLoading: Boolean) {
        if (showLoading) setGroup(group) { GroupState(isLoading = true) }
        jobs[group]?.cancel()
        jobs[group] = viewModelScope.launch {
            when (val result = repository.list(group, page = 1)) {
                is ApiResult.Success -> setGroup(group) {
                    GroupState(isLoading = false, items = arrange(group, result.data.items), page = result.data.page, totalPages = result.data.totalPages)
                }
                is ApiResult.Failure -> setGroup(group) { current ->
                    // Si ya había algo y falló una recarga silenciosa, se queda lo que había.
                    if (!showLoading && current != null && current.page > 0) current.copy(isLoading = false) else GroupState(isLoading = false, error = result.error)
                }
            }
        }
    }

    fun loadMore() {
        val group = _uiState.value.selected
        val state = _uiState.value.current
        if (!state.canLoadMore || state.isLoadingMore || state.isLoading) return
        setGroup(group) { it!!.copy(isLoadingMore = true, loadMoreError = null) }
        viewModelScope.launch {
            when (val result = repository.list(group, page = state.page + 1)) {
                is ApiResult.Success -> setGroup(group) { current ->
                    val base = current ?: GroupState(isLoading = false)
                    val known = base.items.map(ServiceRequest::id).toSet()
                    base.copy(
                        isLoadingMore = false,
                        items = arrange(group, base.items + result.data.items.filterNot { it.id in known }),
                        page = result.data.page,
                        totalPages = result.data.totalPages,
                    )
                }
                is ApiResult.Failure -> setGroup(group) { it?.copy(isLoadingMore = false, loadMoreError = result.error) ?: GroupState(isLoading = false) }
            }
        }
    }

    private fun arrange(group: ServiceGroup, items: List<ServiceRequest>): List<ServiceRequest> = when (group) {
        ServiceGroup.Pending -> items.filter { ServiceRules.stillPending(it, now()) }
        ServiceGroup.Active -> ServiceRules.sortActive(items)
        ServiceGroup.History -> items
    }

    private fun setGroup(group: ServiceGroup, change: (GroupState?) -> GroupState) {
        _uiState.update { it.copy(groups = it.groups + (group to change(it.groups[group]))) }
    }
}
