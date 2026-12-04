package com.fixora.app.feature.history

import androidx.lifecycle.SavedStateHandle
import com.fixora.app.core.network.ApiError
import com.fixora.app.core.network.ApiResult
import com.fixora.app.core.network.NetworkModule
import com.fixora.app.feature.history.data.HistoryDetailDto
import com.fixora.app.feature.history.data.HistoryListResponseDto
import com.fixora.app.feature.history.data.HistoryRepository
import com.fixora.app.feature.history.data.toDomain
import com.fixora.app.feature.history.domain.HistoryDetail
import com.fixora.app.feature.history.domain.HistoryFilter
import com.fixora.app.feature.history.domain.HistoryItem
import com.fixora.app.feature.history.domain.HistoryPage
import com.fixora.app.feature.history.domain.HistoryPayment
import com.fixora.app.feature.history.ui.HistoryDetailViewModel
import com.fixora.app.feature.history.ui.HistoryListViewModel
import com.fixora.app.feature.payment.domain.AdjustmentReason
import com.fixora.app.feature.reports.domain.ReportStatus
import com.fixora.app.feature.servicerequest.domain.RequestStatus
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

@OptIn(ExperimentalCoroutinesApi::class)
class HistoryTest {

    private val json = NetworkModule.provideJson()

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `lee la lista con costo, pago y si falta calificar`() {
        val raw = """{"success":true,"message":"ok","data":[
            {"id":"170","status":"completada","phase":"terminado","is_emergency":false,"created_at":"2026-11-20T16:00:00Z",
             "scheduled_at":null,"completed_at":"2026-11-20T18:00:00Z","category":{"id":"1","name":"Plomería"},
             "provider":{"branch_id":"2","name":"Matriz","business_name":"Plomería Prueba","phone":null},"technician_name":"Juan",
             "cost":"420.00","payment_status":"pagado","has_review":false,"can_review":true,"has_report":false},
            {"id":"171","status":"expirada","is_emergency":true,"created_at":"2026-11-18T16:00:00Z","category":{"id":"3","name":"Cerrajería"},
             "provider":null,"technician_name":null,"cost":null,"payment_status":"no_aplica","has_review":false,"can_review":false,"has_report":false}],
            "pagination":{"page":1,"limit":20,"total":2,"total_pages":1}}"""
        val response = json.decodeFromString(HistoryListResponseDto.serializer(), raw)
        val (done, expired) = response.data.map { it.toDomain() }
        assertEquals(RequestStatus.Completed, done.status)
        assertEquals(42_000L, done.costCents)
        assertEquals(HistoryPayment.Paid, done.payment)
        assertEquals("Plomería Prueba", done.providerName)
        assertTrue(done.canReview)
        assertNull(expired.costCents)
        assertNull(expired.branchId)
        assertEquals(1, response.pagination.totalPages)
    }

    @Test
    fun `lee el detalle con su desglose, pago, resena y reportes`() {
        val raw = """{"id":"170","status":"completada","phase":"terminado","is_emergency":false,"description":"Fuga",
            "category":{"id":"1","name":"Plomería"},"provider":{"branch_id":"2","name":"Matriz","business_name":"Plomería Prueba","phone":"8711"},
            "technician":{"employee_id":"4","name":"Juan","photo_url":null,"vehicle":null},
            "address":{"alias":"Casa","street":"Av. Juárez","num_ext":"120","colony":"Centro","municipality":"Torreón","state":"Coahuila","postal_code":"27000","full":"Av. Juárez 120, Centro, Torreón"},
            "location":null,"dates":{"created_at":"2026-11-20T16:00:00Z","accepted_at":"2026-11-20T16:01:00Z","completed_at":"2026-11-20T18:00:00Z"},
            "canceled":null,"price":{"base_price":"350.00","adjustments":[
              {"id":"1","amount":"70.00","reason":"materiales_extra","description":null,"status":"aprobado","counts_toward_total":true,"created_at":"2026-11-20T17:00:00Z"},
              {"id":"2","amount":"50.00","reason":"otro","description":"Llave","status":"rechazado","counts_toward_total":false,"created_at":"2026-11-20T17:10:00Z"}],
              "adjustments_total":"70.00","total":"420.00"},
            "payment":{"status":"parcial","total_amount":"420.00","paid":"200.00","pending_confirmation":"0.00","balance_due":"220.00","has_debt":true,
              "payments":[{"id":"9","amount":"200.00","currency":"MXN","method":"transferencia","reference":"ABC","status":"confirmado","created_at":"2026-11-20T18:05:00Z"}]},
            "review":{"mine":{"id":"3","rating":4,"comment":"Bien","created_at":"2026-11-21T10:00:00Z"},"can_review":false},
            "reports":[{"id":"7","folio":"REP-2026-000007","type":"reporte","category":"otro","status":"resuelto","created_at":"2026-11-22T10:00:00Z","resolved_at":null}],
            "can_track":false,"can_chat":true}"""
        val detail = json.decodeFromString(HistoryDetailDto.serializer(), raw).toDomain()
        assertEquals(35_000L, detail.basePriceCents)
        assertEquals(2, detail.adjustments.size)
        assertEquals(AdjustmentReason.ExtraMaterials, detail.adjustments[0].reason)
        assertFalse(detail.adjustments[1].countsTowardTotal)
        assertEquals(42_000L, detail.totalCents)
        assertEquals(HistoryPayment.Partial, detail.payment)
        assertEquals(22_000L, detail.balanceDueCents)
        assertEquals(4, detail.review?.rating)
        assertEquals(ReportStatus.Resolved, detail.reports.single().status)
        assertEquals("Av. Juárez 120, Centro, Torreón", detail.address)
        assertFalse(detail.isActive)
        assertTrue(detail.canRepeat)
    }

    private class FakeRepository : HistoryRepository {
        val calls = mutableListOf<Pair<HistoryFilter, Int>>()
        var listError: ApiError? = null
        var pages = 2
        override suspend fun list(filter: HistoryFilter, page: Int): ApiResult<HistoryPage> {
            calls += filter to page
            listError?.let { return ApiResult.Failure(it) }
            return ApiResult.Success(HistoryPage(listOf(HistoryTestItems.make("$page-a"), HistoryTestItems.make("$page-b")), page, pages))
        }
        var detail: ApiResult<HistoryDetail>? = null
        override suspend fun detail(id: String) = detail ?: ApiResult.Failure(ApiError.Http(404, "NOT_FOUND", "No existe"))
    }

    private object HistoryTestItems {
        fun make(id: String) = HistoryItem(id, RequestStatus.Completed, false, null, null, null, "1", "Plomería", "2", null, null, 10_000, HistoryPayment.Paid, false, false, false)
    }

    @Test
    fun `filtra, pagina y no repite`() {
        val repository = FakeRepository()
        val vm = HistoryListViewModel(repository)
        assertEquals(HistoryFilter.All to 1, repository.calls.single())
        vm.loadMore()
        assertEquals(listOf("1-a", "1-b", "2-a", "2-b"), vm.uiState.value.items.map { it.id })
        vm.selectFilter(HistoryFilter.Canceled)
        assertEquals(HistoryFilter.Canceled to 1, repository.calls.last())
        assertEquals("cancelada,expirada", HistoryFilter.Canceled.statuses)
        assertEquals(2, vm.uiState.value.items.size)
    }

    @Test
    fun `el filtro Citas pide solo las citas y no filtra por estado`() {
        // ANDROID-68: «Mis citas» del cliente, con las próximas primero (lo ordena la API).
        val repository = FakeRepository()
        val vm = HistoryListViewModel(repository)
        vm.selectFilter(HistoryFilter.Appointments)
        assertEquals(HistoryFilter.Appointments to 1, repository.calls.last())
        assertEquals(true, HistoryFilter.Appointments.scheduled)
        assertNull(HistoryFilter.Appointments.statuses)
        assertNull(HistoryFilter.All.scheduled)
        // Va justo después de «Todos».
        assertEquals(HistoryFilter.Appointments, HistoryFilter.entries[1])
    }

    @Test
    fun `el detalle lee el id de la ruta y muestra el error de la API`() {
        val repository = FakeRepository()
        val vm = HistoryDetailViewModel(SavedStateHandle(mapOf("requestId" to "170")), repository)
        assertEquals(404, (vm.uiState.value.error as ApiError.Http).status)
        assertNull(vm.uiState.value.detail)
    }
}
