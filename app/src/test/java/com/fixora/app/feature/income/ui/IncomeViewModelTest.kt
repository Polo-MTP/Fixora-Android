package com.fixora.app.feature.income.ui

import com.fixora.app.core.network.ApiError
import com.fixora.app.core.network.ApiResult
import com.fixora.app.feature.income.data.IncomeRepository
import com.fixora.app.feature.income.domain.IncomeBranch
import com.fixora.app.feature.income.domain.IncomeEntry
import com.fixora.app.feature.income.domain.IncomeFilters
import com.fixora.app.feature.income.domain.IncomePage
import com.fixora.app.feature.income.domain.IncomePeriod
import com.fixora.app.feature.income.domain.IncomeTotals
import com.fixora.app.feature.income.domain.SettlementFilter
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
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class IncomeViewModelTest {

    private val allBranches = listOf(IncomeBranch("2", "Matriz"), IncomeBranch("3", "Norte"))
    private val totals = IncomeTotals(0, 0, 0, 0, 0, 0, 0)

    private fun entry(id: String) =
        IncomeEntry(id, "2", "Matriz", "Plomería", "Ana", null, 1, 10_000, 1_500, 8_500, 1_500, false, null)

    private inner class FakeRepository : IncomeRepository {
        val calls = mutableListOf<Pair<IncomeFilters, Int>>()
        var error: ApiError? = null

        override suspend fun income(filters: IncomeFilters, today: LocalDate, page: Int): ApiResult<IncomePage> {
            calls += filters to page
            error?.let { return ApiResult.Failure(it) }
            // Como la API: con una sucursal elegida, solo regresa esa.
            val branches = filters.branchId?.let { id -> allBranches.filter { it.id == id } } ?: allBranches
            return ApiResult.Success(IncomePage(branches, totals, listOf(entry("p$page-a"), entry("p$page-b")), page, totalPages = 2))
        }
    }

    private lateinit var repository: FakeRepository

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        repository = FakeRepository()
    }

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `empieza con este mes y todas las sucursales`() {
        val vm = IncomeViewModel(repository)
        assertEquals(IncomeFilters(), repository.calls.single().first)
        assertEquals(IncomePeriod.ThisMonth, vm.uiState.value.filters.period)
        assertEquals(2, vm.uiState.value.entries.size)
        assertTrue(vm.uiState.value.canLoadMore)
    }

    @Test
    fun `al filtrar por sucursal no se pierden las demas en el selector`() {
        val vm = IncomeViewModel(repository)
        vm.selectBranch("3")
        assertEquals("3", repository.calls.last().first.branchId)
        assertEquals(allBranches, vm.uiState.value.branches)
        vm.selectSettlement(SettlementFilter.Pending)
        assertEquals(SettlementFilter.Pending, repository.calls.last().first.settlement)
        assertEquals(1, repository.calls.last().second)
    }

    @Test
    fun `ver mas agrega la siguiente pagina sin repetir`() {
        val vm = IncomeViewModel(repository)
        vm.loadMore()
        assertEquals(2, repository.calls.last().second)
        assertEquals(listOf("p1-a", "p1-b", "p2-a", "p2-b"), vm.uiState.value.entries.map { it.requestId })
        assertFalse(vm.uiState.value.canLoadMore)
        val calls = repository.calls.size
        vm.loadMore()
        assertEquals(calls, repository.calls.size)
    }

    @Test
    fun `un error al cargar se muestra y reintentar lo quita`() {
        repository.error = ApiError.Http(403, "FORBIDDEN", "Sin permiso")
        val vm = IncomeViewModel(repository)
        assertEquals(403, (vm.uiState.value.loadError as ApiError.Http).status)
        repository.error = null
        vm.retry()
        assertNull(vm.uiState.value.loadError)
        assertEquals(2, vm.uiState.value.entries.size)
    }
}
