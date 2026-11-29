package com.fixora.app.feature.home

import com.fixora.app.core.network.ApiError
import com.fixora.app.core.network.ApiResult
import com.fixora.app.feature.history.data.HistoryRepository
import com.fixora.app.feature.history.domain.HistoryDetail
import com.fixora.app.feature.history.domain.HistoryFilter
import com.fixora.app.feature.history.domain.HistoryItem
import com.fixora.app.feature.history.domain.HistoryPage
import com.fixora.app.feature.history.domain.HistoryPayment
import com.fixora.app.feature.home.domain.RecentBusinessRules
import com.fixora.app.feature.home.ui.RecentBusinessesViewModel
import com.fixora.app.feature.servicerequest.domain.RequestStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class RecentBusinessesTest {

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun item(id: String, branchId: String?, name: String?, category: String, at: String) = HistoryItem(
        id = id, status = RequestStatus.Completed, isEmergency = false, createdAt = Instant.parse(at), scheduledAt = null,
        completedAt = null, categoryId = category, categoryName = "Servicio $category", branchId = branchId, providerName = name,
        technicianName = null, costCents = null, payment = HistoryPayment.NotApplicable, hasReview = false, canReview = false, hasReport = false,
    )

    @Test
    fun `junta el historial por negocio en el orden de la última vez`() {
        val recent = RecentBusinessRules.from(
            listOf(
                item("5", "2", "Plomería Prueba", "1", "2026-11-27T10:00:00Z"),
                item("4", null, null, "3", "2026-11-26T10:00:00Z"),
                item("3", "7", "Luz Total", "2", "2026-11-20T10:00:00Z"),
                item("2", "2", "Plomería Prueba", "4", "2026-11-10T10:00:00Z"),
                item("1", "9", "Cerrajería Centro", "5", "2026-10-01T10:00:00Z"),
            ),
        )
        assertEquals(listOf("2", "7", "9"), recent.map { it.branchId })
        val first = recent.first()
        // Abre con el último servicio que le pidió y cuenta las dos veces.
        assertEquals("1", first.categoryId)
        assertEquals(2, first.timesRequested)
        assertEquals(Instant.parse("2026-11-27T10:00:00Z"), first.lastAt)
    }

    @Test
    fun `muestra como máximo seis negocios`() {
        val many = (1..10).map { item("$it", "$it", "Negocio $it", "1", "2026-11-01T10:00:00Z") }
        assertEquals(RecentBusinessRules.MAX, RecentBusinessRules.from(many).size)
    }

    @Test
    fun `lee la primera página de todo el historial y si falla no muestra nada`() {
        var asked: Pair<HistoryFilter, Int>? = null
        var fail = false
        val repository = object : HistoryRepository {
            override suspend fun list(filter: HistoryFilter, page: Int): ApiResult<HistoryPage> {
                asked = filter to page
                return if (fail) ApiResult.Failure(ApiError.NoConnection)
                else ApiResult.Success(HistoryPage(listOf(item("1", "2", "Plomería Prueba", "1", "2026-11-27T10:00:00Z")), 1, 1))
            }

            override suspend fun detail(id: String): ApiResult<HistoryDetail> = ApiResult.Failure(ApiError.NoConnection)
        }
        val viewModel = RecentBusinessesViewModel(repository)
        assertEquals(HistoryFilter.All to 1, asked)
        assertEquals(listOf("2"), viewModel.items.value.map { it.branchId })
        // Una recarga que falla deja lo que ya había.
        fail = true
        viewModel.refresh()
        assertEquals(listOf("2"), viewModel.items.value.map { it.branchId })

        val empty = RecentBusinessesViewModel(repository)
        assertTrue(empty.items.value.isEmpty())
    }
}
