package com.fixora.app.feature.payment

import com.fixora.app.core.network.ApiError
import com.fixora.app.core.network.ApiResult
import com.fixora.app.core.network.NetworkModule
import com.fixora.app.feature.payment.data.PaymentHistoryRepository
import com.fixora.app.feature.payment.data.PaymentHistoryResponseDto
import com.fixora.app.feature.payment.data.PaymentRepository
import com.fixora.app.feature.payment.domain.AdjustmentReason
import com.fixora.app.feature.payment.domain.Debt
import com.fixora.app.feature.payment.domain.Debts
import com.fixora.app.feature.payment.domain.PaymentHistoryPage
import com.fixora.app.feature.payment.domain.PaymentHistoryRules
import com.fixora.app.feature.payment.domain.PaymentMethod
import com.fixora.app.feature.payment.domain.PaymentPeriod
import com.fixora.app.feature.payment.domain.PaymentRecord
import com.fixora.app.feature.payment.domain.PaymentStatus
import com.fixora.app.feature.payment.domain.PaymentSummary
import com.fixora.app.feature.payment.ui.debts.DebtsViewModel
import com.fixora.app.feature.payment.ui.history.PaymentHistoryViewModel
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
import java.time.LocalDate
import java.time.ZoneId

@OptIn(ExperimentalCoroutinesApi::class)
class PaymentHistoryTest {

    private val zone = ZoneId.of("America/Monterrey")
    private val today = LocalDate.of(2026, 11, 28)

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun record(id: String, at: String, status: PaymentStatus = PaymentStatus.Confirmed, cents: Long = 10_000) =
        PaymentRecord(id, "r$id", "Plomería", cents, "efectivo", status, null, Instant.parse(at))

    @Test
    fun `el periodo va en dias del calendario del telefono`() {
        val (from, to) = PaymentHistoryRules.range(PaymentPeriod.ThisMonth, today, zone)
        assertEquals(Instant.parse("2026-11-01T06:00:00Z"), from)
        assertEquals(Instant.parse("2026-11-29T06:00:00Z"), to)
        val (lastFrom, lastTo) = PaymentHistoryRules.range(PaymentPeriod.LastMonth, today, zone)
        assertEquals(Instant.parse("2026-10-01T06:00:00Z"), lastFrom)
        assertEquals(Instant.parse("2026-11-01T06:00:00Z"), lastTo)
    }

    @Test
    fun `suma lo confirmado y lo pendiente y cuenta los rechazados`() {
        val summary = PaymentHistoryRules.summary(
            listOf(
                record("1", "2026-11-20T18:00:00Z", cents = 42_000),
                record("2", "2026-11-19T18:00:00Z", PaymentStatus.Pending, 5_000),
                record("3", "2026-11-18T18:00:00Z", PaymentStatus.Failed, 9_000),
                record("4", "2026-11-17T18:00:00Z", cents = 8_000),
            ),
        )
        assertEquals(50_000L, summary.confirmedCents)
        assertEquals(2, summary.confirmedCount)
        assertEquals(5_000L, summary.pendingCents)
        assertEquals(1, summary.rejectedCount)
    }

    @Test
    fun `pide otra pagina solo si lo mas viejo sigue dentro del periodo`() {
        val from = Instant.parse("2026-11-01T06:00:00Z")
        assertTrue(PaymentHistoryRules.needsMore(emptyList(), hasMore = true, pagesLoaded = 0, from = from))
        assertTrue(PaymentHistoryRules.needsMore(listOf(record("1", "2026-11-02T00:00:00Z")), true, 1, from))
        assertFalse(PaymentHistoryRules.needsMore(listOf(record("1", "2026-10-30T00:00:00Z")), true, 1, from))
        assertFalse(PaymentHistoryRules.needsMore(listOf(record("1", "2026-11-02T00:00:00Z")), false, 1, from))
        assertFalse(PaymentHistoryRules.needsMore(listOf(record("1", "2026-11-02T00:00:00Z")), true, PaymentHistoryRules.MAX_PAGES, from))
    }

    @Test
    fun `lee la lista de la API con el servicio de cada pago`() {
        val raw = """{"success":true,"message":"ok","data":[{"id":"9","amount":"420.00","currency":"MXN","method":"tarjeta",
            "reference":null,"status":"fallido","registered_by":"5","confirmed_by":null,"rejection_reason":" No llegó ",
            "created_at":"2026-11-20T18:00:00.000Z","responded_at":null,"paid_at":null,"request_id":"170","category":"Plomería"}],
            "pagination":{"page":1,"limit":50,"total":1,"total_pages":1}}"""
        val response = NetworkModule.provideJson().decodeFromString(PaymentHistoryResponseDto.serializer(), raw)
        val payment = response.data.single().toDomain()
        assertEquals(42_000L, payment.amountCents)
        assertEquals("tarjeta", payment.method)
        assertEquals(PaymentStatus.Failed, payment.status)
        assertEquals("No llegó", payment.rejectionReason)
        assertEquals("170", payment.requestId)
    }

    private class FakePayments(private val debts: ApiResult<Debts>) : PaymentRepository {
        override suspend fun proposeAdjustment(requestId: String, amountCents: Long, reason: AdjustmentReason, description: String?, clientUuid: String) =
            error("no se usa")
        override suspend fun respondAdjustment(requestId: String, adjustmentId: String, approve: Boolean): ApiResult<Unit> = error("no se usa")
        override suspend fun registerPayment(requestId: String, method: PaymentMethod, amountCents: Long, reference: String?, clientUuid: String) =
            error("no se usa")
        override suspend fun respondPayment(requestId: String, paymentId: String, received: Boolean, reason: String?): ApiResult<Unit> = error("no se usa")
        override suspend fun debts() = debts
        override suspend fun sendReminder(requestId: String): ApiResult<Unit> = error("no se usa")
    }

    @Test
    fun `junta las paginas del mes, y el mes pasado reusa lo que ya tenia`() {
        // Página 1: noviembre; página 2: fin de octubre y principio; página 3: septiembre.
        val pages = mapOf(
            1 to listOf(record("1", "2026-11-25T18:00:00Z"), record("2", "2026-11-10T18:00:00Z", PaymentStatus.Pending)),
            2 to listOf(record("3", "2026-11-02T18:00:00Z"), record("4", "2026-10-20T18:00:00Z")),
            3 to listOf(record("5", "2026-09-20T18:00:00Z")),
        )
        val asked = mutableListOf<Int>()
        val history = PaymentHistoryRepository { page ->
            asked += page
            ApiResult.Success(PaymentHistoryPage(pages.getValue(page), page, totalPages = 3))
        }
        val vm = PaymentHistoryViewModel(history, FakePayments(ApiResult.Failure(ApiError.NoConnection))).apply {
            today = { this@PaymentHistoryTest.today }
            zone = { this@PaymentHistoryTest.zone }
            retry()
        }
        // init corre con la fecha real; tras fijarla, retry vuelve a empezar.
        val state = vm.uiState.value
        assertEquals(listOf("1", "2", "3"), state.payments.map { it.id })
        assertEquals(20_000L, state.summary!!.confirmedCents)
        assertEquals(1, state.summary!!.pendingCount)
        assertFalse(state.truncated)
        // Los adeudos fallaron: el historial se muestra igual.
        assertNull(state.debts)

        asked.clear()
        vm.selectPeriod(PaymentPeriod.LastMonth)
        assertEquals(listOf(3), asked)
        assertEquals(listOf("4"), vm.uiState.value.payments.map { it.id })
    }

    @Test
    fun `ver mas muestra de 20 en 20 y pide mas paginas al llegar al tope`() {
        // 12 páginas de 5 pagos, todas de noviembre: el tope inicial (10 páginas) deja 10 pagos fuera.
        val pages = (1..12).associateWith { page ->
            (1..5).map { n -> record("$page-$n", "2026-11-${(28 - page).toString().padStart(2, '0')}T18:00:00Z") }
        }
        val history = PaymentHistoryRepository { page -> ApiResult.Success(PaymentHistoryPage(pages.getValue(page), page, totalPages = 12)) }
        val vm = PaymentHistoryViewModel(history, FakePayments(ApiResult.Failure(ApiError.NoConnection))).apply {
            today = { this@PaymentHistoryTest.today }
            zone = { this@PaymentHistoryTest.zone }
            retry()
        }
        assertEquals(50, vm.uiState.value.payments.size)
        assertEquals(20, vm.uiState.value.visiblePayments.size)
        assertTrue(vm.uiState.value.truncated)

        vm.showMore()
        vm.showMore()
        assertEquals(50, vm.uiState.value.visiblePayments.size)
        assertTrue(vm.uiState.value.canShowMore)

        // Ya se ve todo lo cargado: ahora pide las páginas que faltaban y las suma al resumen.
        vm.showMore()
        assertEquals(60, vm.uiState.value.payments.size)
        assertEquals(60, vm.uiState.value.summary!!.confirmedCount)
        assertFalse(vm.uiState.value.truncated)
        assertFalse(vm.uiState.value.canShowMore)
    }

    private fun debt(id: String) = Debt(id, "Plomería", null, PaymentSummary("100.00", "0.00", "0.00", "100.00", true), 0, null, null)

    private class PagedDebts(private val pages: Map<Int, Debts>) : PaymentRepository by FakePayments(ApiResult.Failure(ApiError.NoConnection)) {
        val asked = mutableListOf<Int>()
        override suspend fun debtsPage(page: Int): ApiResult<Debts> {
            asked += page
            return ApiResult.Success(pages.getValue(page))
        }
    }

    @Test
    fun `los adeudos llegan de 20 en 20 con ver mas`() {
        val first = Debts("4000.00", (1..20).map { debt("$it") }, count = 40, hasMore = true, page = 1)
        val second = Debts("4000.00", (21..40).map { debt("$it") } + debt("20"), count = 40, hasMore = false, page = 2)
        val repository = PagedDebts(mapOf(1 to first, 2 to second))
        val vm = DebtsViewModel(repository)
        assertEquals(20, vm.uiState.value.debts!!.debts.size)
        assertEquals(40, vm.uiState.value.debts!!.count)

        vm.loadMore()
        val debts = vm.uiState.value.debts!!
        assertEquals(listOf(1, 2), repository.asked)
        // El repetido de la página anterior no se duplica.
        assertEquals(40, debts.debts.size)
        assertFalse(debts.hasMore)
    }
}
