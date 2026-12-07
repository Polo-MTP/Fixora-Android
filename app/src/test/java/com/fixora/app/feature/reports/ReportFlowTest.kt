package com.fixora.app.feature.reports

import androidx.lifecycle.SavedStateHandle
import com.fixora.app.core.network.ApiError
import com.fixora.app.core.network.ApiResult
import com.fixora.app.core.network.NetworkModule
import com.fixora.app.feature.reports.data.ReportDetailDto
import com.fixora.app.feature.reports.data.ReportsRepository
import com.fixora.app.feature.reports.data.toDomain
import com.fixora.app.feature.reports.domain.ReportCategory
import com.fixora.app.feature.reports.domain.ReportDetail
import com.fixora.app.feature.reports.domain.ReportDraft
import com.fixora.app.feature.reports.domain.ReportEvent
import com.fixora.app.feature.reports.domain.ReportList
import com.fixora.app.feature.reports.domain.ReportRules
import com.fixora.app.feature.reports.domain.ReportStatus
import com.fixora.app.feature.reports.domain.ReportType
import com.fixora.app.feature.reports.ui.ReportDetailViewModel
import com.fixora.app.feature.reports.ui.ReportProblemViewModel
import com.fixora.app.feature.servicerequest.data.EvidenceReadResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class ReportFlowTest {

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun detail(status: ReportStatus = ReportStatus.Pending, events: List<ReportEvent> = emptyList()) = ReportDetail(
        "7", "REP-2026-000007", ReportType.Report, ReportCategory.Overcharge, status, "Me cobraron de más", "170", null,
        emptyList(), events, Instant.parse("2026-11-27T18:00:00Z"),
    )

    private inner class FakeRepository : ReportsRepository {
        val uploads = mutableListOf<String>()
        var uploadFails = false
        val created = mutableListOf<Triple<ReportDraft, List<String>, String>>()
        var createResult: ApiResult<ReportDetail> = ApiResult.Success(detail())
        val comments = mutableListOf<String>()
        var commentResult: ApiResult<ReportEvent> =
            ApiResult.Success(ReportEvent("9", "comentario", "Ana", false, "Ya subí la foto", null, null))
        var detailResult: ApiResult<ReportDetail> = ApiResult.Success(detail())

        override suspend fun list(page: Int, limit: Int) = ApiResult.Success(ReportList(emptyList(), 0))
        override suspend fun detail(id: String) = detailResult
        override suspend fun uploadEvidence(mimeType: String, bytes: ByteArray): ApiResult<String> {
            if (uploadFails) return ApiResult.Failure(ApiError.NoConnection)
            uploads += mimeType
            return ApiResult.Success("evidences/1/2026/11/foto-${uploads.size}.jpg")
        }
        override suspend fun create(draft: ReportDraft, attachmentKeys: List<String>, clientUuid: String): ApiResult<ReportDetail> {
            created += Triple(draft, attachmentKeys, clientUuid)
            return createResult
        }
        override suspend fun comment(id: String, body: String): ApiResult<ReportEvent> {
            comments += body
            return commentResult
        }
    }

    private fun form(repository: FakeRepository, completed: Boolean, isClient: Boolean) = ReportProblemViewModel(
        SavedStateHandle(mapOf("requestId" to "170", "completed" to completed)),
        repository,
        evidenceReader = { _, _ -> EvidenceReadResult.Rejected(com.fixora.app.feature.servicerequest.data.EvidenceProblem.Unreadable) },
        role = { isClient },
    )

    @Test
    fun `los tipos dependen de si termino el servicio y de quien reporta`() {
        assertEquals(listOf(ReportType.Report), ReportRules.allowedTypes(isClient = true, completed = false))
        assertEquals(listOf(ReportType.Report, ReportType.Warranty, ReportType.Claim), ReportRules.allowedTypes(isClient = true, completed = true))
        assertEquals(listOf(ReportType.Report, ReportType.Claim), ReportRules.allowedTypes(isClient = false, completed = true))
        val repository = FakeRepository()
        assertEquals(listOf(ReportType.Report, ReportType.Claim), form(repository, completed = true, isClient = false).uiState.value.allowedTypes)
    }

    @Test
    fun `no envia sin categoria ni con descripcion corta`() {
        val repository = FakeRepository()
        val vm = form(repository, completed = false, isClient = true)
        vm.onDescriptionChange("corto")
        vm.submit()
        assertTrue(vm.uiState.value.categoryMissing)
        assertTrue(vm.uiState.value.descriptionInvalid)
        assertTrue(repository.created.isEmpty())
    }

    @Test
    fun `sube la evidencia, levanta el reporte y un reintento no la vuelve a subir`() {
        val repository = FakeRepository()
        val vm = form(repository, completed = true, isClient = true)
        vm.addEvidence { EvidenceReadResult.Ready("foto.jpg", "image/jpeg", byteArrayOf(1, 2, 3)) }
        vm.selectType(ReportType.Warranty)
        vm.selectCategory(ReportCategory.Incomplete)
        vm.onDescriptionChange("La fuga regresó al día siguiente.")

        repository.createResult = ApiResult.Failure(ApiError.Http(409, "REPORT_ALREADY_OPEN", "Ya tienes uno abierto"))
        vm.submit()
        assertEquals(1, repository.uploads.size)
        assertEquals("REPORT_ALREADY_OPEN", (vm.uiState.value.error as ApiError.Http).code)

        repository.createResult = ApiResult.Success(detail())
        vm.submit()
        assertEquals(1, repository.uploads.size)
        val (draft, keys, uuid) = repository.created.last()
        assertEquals(ReportType.Warranty, draft.type)
        assertEquals(listOf("evidences/1/2026/11/foto-1.jpg"), keys)
        assertEquals(repository.created.first().third, uuid)
        assertEquals("7", vm.uiState.value.createdId)
    }

    @Test
    fun `comentar agrega la linea a la bitacora y un caso cerrado no deja`() {
        val repository = FakeRepository()
        val vm = ReportDetailViewModel(SavedStateHandle(mapOf("reportId" to "7")), repository)
        vm.onCommentChange("  Ya subí la foto ")
        vm.sendComment()
        assertEquals(listOf("Ya subí la foto"), repository.comments)
        assertEquals("", vm.uiState.value.comment)
        assertEquals(1, vm.uiState.value.report!!.events.size)

        repository.detailResult = ApiResult.Success(detail(ReportStatus.Resolved))
        vm.refresh()
        assertFalse(vm.uiState.value.report!!.canComment)
        vm.onCommentChange("otro")
        vm.sendComment()
        assertEquals(1, repository.comments.size)
    }

    @Test
    fun `lee el detalle con evidencia y bitacora`() {
        val raw = """{"id":"7","folio":"REP-2026-000007","type":"reporte","category":"cobro_indebido","priority":"media",
            "status":"en_revision","description":"Me cobraron de más","request":{"id":"170","status":"completada"},
            "resolution_type":null,"resolution_note":null,
            "evidence":[{"id":"1","mime_type":"image/jpeg","size_bytes":1200,"url":"https://x/y","created_at":"2026-11-27T18:00:00Z"}],
            "events":[{"id":"1","type":"cambio_estado","author_name":"Soporte","author_is_staff":true,"body":"","from_status":"pendiente","to_status":"en_revision","created_at":"2026-11-27T18:10:00Z"},
              {"id":"2","type":"comentario","author_name":"Soporte","author_is_staff":true,"body":"¿Nos mandas el ticket?","created_at":"2026-11-27T18:12:00Z"}],
            "created_at":"2026-11-27T18:00:00Z","updated_at":"2026-11-27T18:12:00Z","resolved_at":null}"""
        val report = NetworkModule.provideJson().decodeFromString(ReportDetailDto.serializer(), raw).toDomain()
        assertEquals(ReportCategory.Overcharge, report.category)
        assertEquals("170", report.requestId)
        assertEquals(ReportStatus.InReview, report.events.first().toStatus)
        assertTrue(report.events.last().isComment)
        assertTrue(report.events.last().isStaff)
        assertEquals("https://x/y", report.evidence.single().url)
        assertNull(report.resolutionNote)
        assertTrue(report.canComment)
    }
}
