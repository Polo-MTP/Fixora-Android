package com.fixora.app.feature.reports.ui

import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fixora.app.core.network.ApiError
import com.fixora.app.core.network.ApiResult
import com.fixora.app.core.session.Roles
import com.fixora.app.core.session.SessionRepository
import com.fixora.app.feature.reports.data.ReportsRepository
import com.fixora.app.feature.reports.domain.ReportCategory
import com.fixora.app.feature.reports.domain.ReportDraft
import com.fixora.app.feature.reports.domain.ReportRules
import com.fixora.app.feature.reports.domain.ReportType
import com.fixora.app.feature.servicerequest.data.EvidenceProblem
import com.fixora.app.feature.servicerequest.data.EvidenceReadResult
import com.fixora.app.feature.servicerequest.data.EvidenceReader
import com.fixora.app.feature.servicerequest.domain.CancelRules
import com.fixora.app.feature.servicerequest.domain.PickedEvidence
import com.fixora.app.feature.servicerequest.domain.evidenceKindOf
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

/** Si la cuenta es de cliente (la garantía solo la pide él). Interfaz para probar sin la sesión. */
fun interface ReporterRoleSource {
    suspend fun isClient(): Boolean
}

@Module
@InstallIn(SingletonComponent::class)
object ReporterRoleModule {
    @Provides
    fun provideReporterRoleSource(session: SessionRepository) = ReporterRoleSource {
        session.session.first()?.role?.trim()?.lowercase() == Roles.CLIENT
    }
}

data class ReportProblemUiState(
    val allowedTypes: List<ReportType> = listOf(ReportType.Report),
    val type: ReportType = ReportType.Report,
    val category: ReportCategory? = null,
    val description: String = "",
    val evidence: List<PickedEvidence> = emptyList(),
    val problem: EvidenceProblem? = null,
    val isReading: Boolean = false,
    val isSending: Boolean = false,
    /** Ya se intentó enviar: se muestran los campos que faltan. */
    val submitted: Boolean = false,
    val error: ApiError? = null,
    /** El reporte quedó levantado: se abre su detalle con el folio. */
    val createdId: String? = null,
) {
    val categoryMissing get() = submitted && category == null
    val descriptionInvalid get() = submitted && !ReportRules.descriptionValid(description)
    val canAddEvidence get() = evidence.size < ReportRules.MAX_EVIDENCE && !isSending && !isReading
}

/**
 * Reportar un problema de un servicio (ANDROID-30), en ambas apps: tipo, categoría, descripción y
 * hasta 5 fotos, videos o PDF. La API acusa de recibido con el folio.
 */
@HiltViewModel
class ReportProblemViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: ReportsRepository,
    private val evidenceReader: EvidenceReader,
    private val role: ReporterRoleSource,
) : ViewModel() {

    private val requestId: String = checkNotNull(savedStateHandle["requestId"])
    private val completed: Boolean = savedStateHandle["completed"] ?: false

    /** El mismo en cada reintento: la API regresa el caso original en vez de duplicarlo. */
    private val clientUuid = UUID.randomUUID().toString()

    private val evidenceFiles = mutableMapOf<Long, Pair<String, ByteArray>>()
    private var nextEvidenceId = 0L

    private val _uiState = MutableStateFlow(ReportProblemUiState())
    val uiState: StateFlow<ReportProblemUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val types = ReportRules.allowedTypes(isClient = role.isClient(), completed = completed)
            _uiState.update { it.copy(allowedTypes = types, type = if (it.type in types) it.type else types.first()) }
        }
    }

    fun selectType(type: ReportType) {
        if (type in _uiState.value.allowedTypes) _uiState.update { it.copy(type = type, error = null) }
    }

    fun selectCategory(category: ReportCategory) = _uiState.update { it.copy(category = category, error = null) }

    fun onDescriptionChange(text: String) =
        _uiState.update { it.copy(description = text.take(ReportRules.MAX_DESCRIPTION), error = null) }

    fun onEvidencePicked(uri: Uri?) {
        if (uri != null) addEvidence { evidenceReader.read(uri, CancelRules.EVIDENCE_MIME_TYPES) }
    }

    /** Lee la evidencia con [read] y la agrega. Separado de la Uri para poder probarlo. */
    fun addEvidence(read: suspend () -> EvidenceReadResult) {
        if (!_uiState.value.canAddEvidence) return
        _uiState.update { it.copy(isReading = true, problem = null) }
        viewModelScope.launch {
            when (val result = read()) {
                is EvidenceReadResult.Ready -> {
                    val id = nextEvidenceId++
                    evidenceFiles[id] = result.mimeType to result.bytes
                    val item = PickedEvidence(id, result.name, evidenceKindOf(result.mimeType))
                    _uiState.update { it.copy(isReading = false, evidence = it.evidence + item, error = null) }
                }
                is EvidenceReadResult.Rejected -> _uiState.update { it.copy(isReading = false, problem = result.problem) }
            }
        }
    }

    fun removeEvidence(id: Long) {
        if (_uiState.value.isSending) return
        evidenceFiles.remove(id)
        _uiState.update { state -> state.copy(evidence = state.evidence.filterNot { it.id == id }, problem = null) }
    }

    /** Sube lo que falte y levanta el reporte; lo ya subido conserva su llave para un reintento. */
    fun submit() {
        val state = _uiState.value
        if (state.isSending || state.isReading || state.createdId != null) return
        _uiState.update { it.copy(submitted = true) }
        val category = state.category ?: return
        if (!ReportRules.descriptionValid(state.description)) return
        _uiState.update { it.copy(isSending = true, error = null, problem = null) }
        viewModelScope.launch {
            for (item in state.evidence) {
                if (item.key != null) continue
                val (mimeType, bytes) = evidenceFiles[item.id] ?: continue
                when (val upload = repository.uploadEvidence(mimeType, bytes)) {
                    is ApiResult.Success -> {
                        evidenceFiles.remove(item.id)
                        _uiState.update { current ->
                            current.copy(evidence = current.evidence.map { if (it.id == item.id) it.copy(key = upload.data) else it })
                        }
                    }
                    is ApiResult.Failure -> {
                        _uiState.update { it.copy(isSending = false, error = upload.error) }
                        return@launch
                    }
                }
            }
            val keys = _uiState.value.evidence.mapNotNull { it.key }
            val draft = ReportDraft(requestId, state.type, category, state.description)
            when (val result = repository.create(draft, keys, clientUuid)) {
                is ApiResult.Success -> _uiState.update { it.copy(isSending = false, createdId = result.data.id) }
                is ApiResult.Failure -> _uiState.update { it.copy(isSending = false, error = result.error) }
            }
        }
    }
}
