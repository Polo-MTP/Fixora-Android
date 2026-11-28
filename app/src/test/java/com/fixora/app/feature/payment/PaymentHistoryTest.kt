package com.fixora.app.feature.payment

import com.fixora.app.core.network.ApiError
import com.fixora.app.core.network.ApiResult
import com.fixora.app.core.network.NetworkModule
import com.fixora.app.feature.payment.data.PaymentHistoryRepository
import com.fixora.app.feature.payment.data.PaymentHistoryResponseDto
import com.fixora.app.feature.payment.data.PaymentRepository
import com.fixora.app.feature.payment.domain.AdjustmentReason
import com.fixora.app.feature.payment.domain.Debts
import com.fixora.app.feature.payment.domain.PaymentHistoryPage
import com.fixora.app.feature.payment.domain.PaymentHistoryRules
import com.fixora.app.feature.payment.domain.PaymentMethod
import com.fixora.app.feature.payment.domain.PaymentPeriod
import com.fixora.app.feature.payment.domain.PaymentRecord
import com.fixora.app.feature.payment.domain.PaymentStatus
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
}
