package com.fixora.app.feature.agenda.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fixora.app.core.network.ApiError
import com.fixora.app.core.network.ApiResult
import com.fixora.app.feature.agenda.data.AgendaRepository
import com.fixora.app.feature.agenda.domain.Agenda
import com.fixora.app.feature.agenda.domain.AgendaRules
import com.fixora.app.feature.agenda.domain.AgendaView
import com.fixora.app.feature.agenda.domain.BlockDraft
import com.fixora.app.feature.agenda.domain.BlockReason
import com.fixora.app.feature.agenda.domain.ScheduleBlock
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import javax.inject.Inject

/** La hoja para bloquear un horario nuevo ([blockId] nulo) o editar uno. */
data class BlockEditor(
    val blockId: String?,
    val initial: BlockDraft,
    /** Un bloqueo de antes sin motivo escrito: la hoja empieza con el nombre de este. */
    val previousReason: BlockReason? = null,
    val isSaving: Boolean = false,
    val error: ApiError? = null,
)

data class AgendaUiState(
    val view: AgendaView = AgendaView.Day,
    /** Primer día que se ve: el día elegido o el lunes de la semana. */
    val from: LocalDate,
    val today: LocalDate,
    val isLoading: Boolean = true,
    val agenda: Agenda? = null,
    val loadError: ApiError? = null,
    val editor: BlockEditor? = null,
    /** Bloqueo que se está borrando o que se pidió confirmar para borrar. */
    val confirmDelete: ScheduleBlock? = null,
    val deletingId: String? = null,
    val deleteError: ApiError? = null,
)

/**
 * Agenda del proveedor (ANDROID-33): las citas y los bloqueos por día o por semana, con el horario
 * de la sucursal. El técnico ve la suya y el gerente toda la sucursal (lo decide la API).
 */
@HiltViewModel
class AgendaViewModel @Inject constructor(
    private val repository: AgendaRepository,
) : ViewModel() {

    internal var now: () -> Instant = Instant::now

    /** Hasta que llegue la agenda se usa la zona del teléfono; después, la de la sucursal. */
    private fun zone(): ZoneId = _uiState.value.agenda?.zone ?: ZoneId.systemDefault()

    private fun localToday(zone: ZoneId = zone()): LocalDate = now().atZone(zone).toLocalDate()

    private val _uiState = MutableStateFlow(
        LocalDate.now().let { AgendaUiState(from = it, today = it) },
    )
    val uiState: StateFlow<AgendaUiState> = _uiState.asStateFlow()

    private var loadJob: Job? = null

    init {
        load(showLoading = true)
    }

    fun retry() = load(showLoading = true)

    /** Al volver a la pantalla: pudo aceptarse una cita o llegar otra. */
    fun refresh() = load(showLoading = false)

    fun selectView(view: AgendaView) {
        val state = _uiState.value
        if (state.view == view) return
        // Al cambiar a la semana se ve la del día elegido; al cambiar al día, hoy si cae en esa semana.
        val anchor = if (view == AgendaView.Day && state.today in state.from..state.from.plusDays(6)) state.today else state.from
        _uiState.update { it.copy(view = view, from = AgendaRules.startOf(view, anchor)) }
        load(showLoading = true)
    }

    fun previous() = move(-1)

    fun next() = move(1)

    fun goToToday() {
        val today = localToday()
        _uiState.update { it.copy(today = today, from = AgendaRules.startOf(it.view, today)) }
        load(showLoading = true)
    }

    private fun move(steps: Long) {
        _uiState.update { it.copy(from = AgendaRules.shift(it.view, it.from, steps)) }
        load(showLoading = true)
    }

    private fun load(showLoading: Boolean) {
        val state = _uiState.value
        if (showLoading) _uiState.update { it.copy(isLoading = true, loadError = null) }
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            when (val result = repository.agenda(state.from, state.view.days)) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(isLoading = false, loadError = null, agenda = result.data, today = localToday(result.data.zone))
                }
                is ApiResult.Failure -> _uiState.update {
                    // Si ya había una agenda en pantalla y solo falló al refrescar, se queda.
                    if (!showLoading && it.agenda != null) it.copy(isLoading = false) else it.copy(isLoading = false, agenda = null, loadError = result.error)
                }
            }
        }
    }

    // --- Bloqueos ----------------------------------------------------------------------------

    /** Bloquear un horario nuevo, propuesto en el día que se está viendo. */
    fun startNewBlock(day: LocalDate = _uiState.value.from) {
        val draft = AgendaRules.defaultDraft(day, zone(), now())
        _uiState.update { it.copy(editor = BlockEditor(blockId = null, initial = draft)) }
    }

    fun startEditBlock(block: ScheduleBlock) {
        val zone = zone()
        val draft = BlockDraft(
            note = block.note.orEmpty(),
            start = LocalDateTime.ofInstant(block.startsAt, zone),
            end = LocalDateTime.ofInstant(block.endsAt, zone),
        )
        _uiState.update { it.copy(editor = BlockEditor(blockId = block.id, initial = draft, previousReason = block.reason.takeIf { block.note == null })) }
    }

    fun dismissEditor() {
        if (_uiState.value.editor?.isSaving == true) return
        _uiState.update { it.copy(editor = null) }
    }

    fun saveBlock(draft: BlockDraft) {
        val editor = _uiState.value.editor ?: return
        if (editor.isSaving) return
        val zone = zone()
        _uiState.update { it.copy(editor = editor.copy(initial = draft, isSaving = true, error = null)) }
        viewModelScope.launch {
            val result = editor.blockId?.let { repository.updateBlock(it, draft, zone) } ?: repository.createBlock(draft, zone)
            when (result) {
                is ApiResult.Success -> {
                    _uiState.update { it.copy(editor = null) }
                    load(showLoading = false)
                }
                is ApiResult.Failure -> _uiState.update {
                    it.copy(editor = it.editor?.copy(isSaving = false, error = result.error))
                }
            }
        }
    }

    fun askDelete(block: ScheduleBlock) = _uiState.update { it.copy(confirmDelete = block, deleteError = null) }

    fun cancelDelete() {
        if (_uiState.value.deletingId != null) return
        _uiState.update { it.copy(confirmDelete = null) }
    }

    fun confirmDelete() {
        val block = _uiState.value.confirmDelete ?: return
        if (_uiState.value.deletingId != null) return
        _uiState.update { it.copy(deletingId = block.id, deleteError = null) }
        viewModelScope.launch {
            when (val result = repository.deleteBlock(block.id)) {
                is ApiResult.Success -> {
                    _uiState.update { it.copy(deletingId = null, confirmDelete = null) }
                    load(showLoading = false)
                }
                is ApiResult.Failure -> _uiState.update { it.copy(deletingId = null, deleteError = result.error) }
            }
        }
    }
}
