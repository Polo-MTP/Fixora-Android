package com.fixora.app.feature.services

import com.fixora.app.core.network.ApiError
import com.fixora.app.core.network.ApiResult
import com.fixora.app.feature.servicerequest.data.toServiceRequest
import com.fixora.app.feature.servicerequest.domain.RequestStatus
import com.fixora.app.feature.servicerequest.domain.ServiceRequest
import com.fixora.app.feature.services.data.ProviderServicesRepository
import com.fixora.app.feature.services.data.ProviderServicesResponseDto
import com.fixora.app.feature.services.domain.ServiceGroup
import com.fixora.app.feature.services.domain.ServiceRules
import com.fixora.app.feature.services.domain.ServicesPage
import com.fixora.app.feature.services.ui.ServicesViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.Duration
import java.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class ServicesTest {

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun request(
        id: String,
        status: RequestStatus,
        createdAt: Instant? = Instant.parse("2026-11-28T10:00:00Z"),
        scheduledAt: Instant? = null,
        expiresAt: Instant? = null,
        completedAt: Instant? = null,
    ) = ServiceRequest(
        id = id, status = status, isEmergency = false, description = "", categoryName = "Plomería", clientName = "Ana",
        clientRating = 0.0, zone = "", basePrice = "400.00", photoUrls = emptyList(), createdAt = createdAt,
        expiresAt = expiresAt, scheduledAt = scheduledAt, technicianName = null, completedAt = completedAt,
    )

    /** Responde por grupo y página, y guarda lo que se pidió. */
    private class FakeRepository(val pages: Map<Pair<ServiceGroup, Int>, ApiResult<ServicesPage>>) : ProviderServicesRepository {
        val calls = mutableListOf<Pair<ServiceGroup, Int>>()
        override suspend fun list(group: ServiceGroup, page: Int): ApiResult<ServicesPage> {
            calls += group to page
            return pages[group to page] ?: ApiResult.Success(ServicesPage(emptyList(), 1, 1))
        }
    }

    @Test
    fun `cada grupo manda a la API los estados que junta`() {
        assertEquals("pendiente", ServiceGroup.Pending.statuses)
        assertEquals("aceptada,agendada,en_camino,llegado", ServiceGroup.Active.statuses)
        assertEquals("completada,cancelada,expirada", ServiceGroup.History.statuses)
    }

    @Test
    fun `en curso pone primero lo que está pasando y luego las citas más próximas`() {
        val sorted = ServiceRules.sortActive(
            listOf(
                request("lejana", RequestStatus.Scheduled, scheduledAt = Instant.parse("2026-12-05T16:00:00Z")),
                request("aceptada", RequestStatus.Accepted),
                request("proxima", RequestStatus.Scheduled, scheduledAt = Instant.parse("2026-11-30T16:00:00Z")),
                request("camino", RequestStatus.OnTheWay),
                request("domicilio", RequestStatus.Arrived),
            ),
        )
        assertEquals(listOf("domicilio", "camino", "aceptada", "proxima", "lejana"), sorted.map { it.id })
    }

    @Test
    fun `solo las pendientes se responden y las vencidas ya no cuentan`() {
        val now = Instant.parse("2026-11-28T10:00:00Z")
        assertTrue(ServiceRules.opensAlarm(request("1", RequestStatus.Pending)))
        assertFalse(ServiceRules.opensAlarm(request("2", RequestStatus.Accepted)))
        // ANDROID-66: una cita pendiente se aprueba en su detalle, sin alarma.
        assertFalse(ServiceRules.opensAlarm(request("6", RequestStatus.Pending, scheduledAt = now.plusSeconds(86_400))))
        assertTrue(ServiceRules.stillPending(request("3", RequestStatus.Pending, expiresAt = now.plusSeconds(60)), now))
        assertFalse(ServiceRules.stillPending(request("4", RequestStatus.Pending, expiresAt = now.minusSeconds(1)), now))
        assertTrue(ServiceRules.stillPending(request("5", RequestStatus.Pending, expiresAt = null), now))
    }

    @Test
    fun `la fecha que se muestra es la de la cita o la de cierre`() {
        val cita = Instant.parse("2026-11-30T16:00:00Z")
        val cierre = Instant.parse("2026-11-29T12:00:00Z")
        assertEquals(cita, ServiceRules.shownDate(request("1", RequestStatus.Scheduled, scheduledAt = cita)))
        assertEquals(cierre, ServiceRules.shownDate(request("2", RequestStatus.Completed, scheduledAt = cita, completedAt = cierre)))
        assertEquals(Instant.parse("2026-11-28T10:00:00Z"), ServiceRules.shownDate(request("3", RequestStatus.Accepted)))
    }

    @Test
    fun `al entrar carga por atender y en curso, y el historial solo al abrirlo`() {
        val future = Instant.now().plus(Duration.ofMinutes(5))
        val past = Instant.now().minus(Duration.ofMinutes(5))
        val repository = FakeRepository(
            mapOf(
                (ServiceGroup.Pending to 1) to ApiResult.Success(
                    ServicesPage(listOf(request("10", RequestStatus.Pending, expiresAt = future), request("11", RequestStatus.Pending, expiresAt = past)), 1, 1),
                ),
                (ServiceGroup.History to 1) to ApiResult.Success(ServicesPage(listOf(request("20", RequestStatus.Completed)), 1, 2)),
                (ServiceGroup.History to 2) to ApiResult.Success(
                    ServicesPage(listOf(request("20", RequestStatus.Completed), request("21", RequestStatus.Canceled)), 2, 2),
                ),
            ),
        )
        val viewModel = ServicesViewModel(repository)
        assertEquals(listOf(ServiceGroup.Pending to 1, ServiceGroup.Active to 1), repository.calls)
        // La vencida no se muestra ni cuenta.
        assertEquals(listOf("10"), viewModel.uiState.value.current.items.map { it.id })
        assertEquals(1, viewModel.uiState.value.pendingCount)

        viewModel.select(ServiceGroup.History)
        assertTrue(viewModel.uiState.value.current.canLoadMore)
        viewModel.loadMore()
        val history = viewModel.uiState.value.current
        assertEquals(listOf("20", "21"), history.items.map { it.id })
        assertFalse(history.canLoadMore)
        assertEquals(listOf(ServiceGroup.History to 1, ServiceGroup.History to 2), repository.calls.drop(2))
    }

    @Test
    fun `si falla una recarga al volver se queda lo que había`() {
        var fail = false
        val repository = ProviderServicesRepository { group, _ ->
            when {
                fail -> ApiResult.Failure(ApiError.NoConnection)
                group == ServiceGroup.Active -> ApiResult.Success(ServicesPage(listOf(request("1", RequestStatus.Accepted)), 1, 1))
                else -> ApiResult.Success(ServicesPage(emptyList(), 1, 1))
            }
        }
        val viewModel = ServicesViewModel(repository)
        viewModel.select(ServiceGroup.Active)
        fail = true
        viewModel.refresh()
        val active = viewModel.uiState.value.current
        assertNull(active.error)
        assertEquals(listOf("1"), active.items.map { it.id })
        // Reintentar a mano sí muestra el error.
        viewModel.retry()
        assertEquals(ApiError.NoConnection, viewModel.uiState.value.current.error)
    }

    @Test
    fun `lee la lista de la API con la misma forma que el detalle`() {
        val json = Json { ignoreUnknownKeys = true }
        val body = """
            {"success":true,"data":[{"id":"170","status":"agendada","is_emergency":false,"description":"Fuga",
             "category":{"id":"1","name":"Plomería"},"client":{"name":"Ana López"},
             "address":{"colony":"Centro","municipality":"Torreón"},"base_price":"450.00",
             "scheduled_at":"2026-11-30T16:00:00.000Z","created_at":"2026-11-28T10:00:00.000Z"}],
             "pagination":{"page":1,"limit":30,"total":1,"total_pages":1}}
        """.trimIndent()
        val response = json.decodeFromString(ProviderServicesResponseDto.serializer(), body)
        val item = response.data.single().toServiceRequest()
        assertEquals(RequestStatus.Scheduled, item.status)
        assertEquals("Centro, Torreón", item.zone)
        assertEquals(Instant.parse("2026-11-30T16:00:00Z"), item.scheduledAt)
        assertEquals(1, response.pagination.totalPages)
    }
}
