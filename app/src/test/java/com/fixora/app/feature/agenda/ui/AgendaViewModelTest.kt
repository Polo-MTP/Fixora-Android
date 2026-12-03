package com.fixora.app.feature.agenda.ui

import com.fixora.app.core.network.ApiError
import com.fixora.app.core.network.ApiResult
import com.fixora.app.feature.agenda.data.AgendaRepository
import com.fixora.app.feature.agenda.domain.Agenda
import com.fixora.app.feature.agenda.domain.AgendaDay
import com.fixora.app.feature.agenda.domain.AgendaView
import com.fixora.app.feature.agenda.domain.BlockDraft
import com.fixora.app.feature.agenda.domain.BlockReason
import com.fixora.app.feature.agenda.domain.ScheduleBlock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

@OptIn(ExperimentalCoroutinesApi::class)
class AgendaViewModelTest {

    private val zone = ZoneId.of("America/Monterrey")

    private class FakeRepository(private val zone: ZoneId) : AgendaRepository {
        val requests = mutableListOf<Pair<LocalDate, Int>>()
        val created = mutableListOf<BlockDraft>()
        val updated = mutableListOf<Pair<String, BlockDraft>>()
        val deleted = mutableListOf<String>()
        var saveError: ApiError? = null
        var loadError: ApiError? = null

        override suspend fun agenda(from: LocalDate, days: Int): ApiResult<Agenda> {
            requests += from to days
            loadError?.let { return ApiResult.Failure(it) }
            val list = (0 until days).map { AgendaDay(from.plusDays(it.toLong()), emptyList(), emptyList(), emptyList()) }
            return ApiResult.Success(Agenda("Plomería Prueba", zone, emptyList(), list))
        }

        override suspend fun createBlock(draft: BlockDraft, zone: ZoneId): ApiResult<Unit> {
            saveError?.let { return ApiResult.Failure(it) }
            created += draft
            return ApiResult.Success(Unit)
        }

        override suspend fun updateBlock(id: String, draft: BlockDraft, zone: ZoneId): ApiResult<Unit> {
            updated += id to draft
            return ApiResult.Success(Unit)
        }

        override suspend fun deleteBlock(id: String): ApiResult<Unit> {
            deleted += id
            return ApiResult.Success(Unit)
        }
    }

    private lateinit var repository: FakeRepository

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        repository = FakeRepository(zone)
    }

    @After
    fun tearDown() = Dispatchers.resetMain()

    /** Martes 1 de diciembre de 2026, 12:00 en Torreón. */
    private fun viewModel() = AgendaViewModel(repository).apply {
        now = { Instant.parse("2026-12-01T18:00:00Z") }
        goToToday()
    }

    @Test
    fun `empieza en el dia de hoy y la semana va de lunes a domingo`() {
        val vm = viewModel()
        assertEquals(LocalDate.of(2026, 12, 1), vm.uiState.value.from)
        assertEquals(LocalDate.of(2026, 12, 1) to 1, repository.requests.last())

        vm.selectView(AgendaView.Week)
        assertEquals(LocalDate.of(2026, 11, 30) to 7, repository.requests.last())
        assertEquals(7, vm.uiState.value.agenda?.days?.size)

        vm.next()
        assertEquals(LocalDate.of(2026, 12, 7), vm.uiState.value.from)
        // Al volver al día desde una semana sin hoy, se queda en el lunes de esa semana.
        vm.selectView(AgendaView.Day)
        assertEquals(LocalDate.of(2026, 12, 7), vm.uiState.value.from)
        vm.goToToday()
        assertEquals(LocalDate.of(2026, 12, 1), vm.uiState.value.from)
    }

    @Test
    fun `bloquear un horario lo manda y recarga la agenda`() {
        val vm = viewModel()
        vm.startNewBlock()
        val editor = vm.uiState.value.editor!!
        assertNull(editor.blockId)
        assertEquals(LocalDateTime.of(2026, 12, 1, 13, 0), editor.initial.start)

        val loads = repository.requests.size
        vm.saveBlock(editor.initial.copy(note = "Comida"))
        assertEquals("Comida", repository.created.single().note)
        assertNull(vm.uiState.value.editor)
        assertEquals(loads + 1, repository.requests.size)
    }

    @Test
    fun `si la API rechaza el bloqueo la hoja sigue abierta con el error`() {
        val vm = viewModel()
        repository.saveError = ApiError.Http(409, "SCHEDULE_CONFLICT", "Tienes citas en ese horario.")
        vm.startNewBlock()
        vm.saveBlock(vm.uiState.value.editor!!.initial)
        val editor = vm.uiState.value.editor!!
        assertEquals("SCHEDULE_CONFLICT", (editor.error as ApiError.Http).code)
        assertEquals(false, editor.isSaving)
    }

    @Test
    fun `editar usa la hora de la sucursal y quitar pide confirmacion`() {
        val vm = viewModel()
        val block = ScheduleBlock("9", "4", Instant.parse("2026-12-02T16:00:00Z"), Instant.parse("2026-12-02T18:00:00Z"), BlockReason.Personal)
        vm.startEditBlock(block)
        val editor = vm.uiState.value.editor!!
        assertEquals("9", editor.blockId)
        assertEquals(LocalDateTime.of(2026, 12, 2, 10, 0), editor.initial.start)
        // Un bloqueo de antes sin motivo escrito: la hoja empieza con el de la lista.
        assertEquals("", editor.initial.note)
        assertEquals(BlockReason.Personal, editor.previousReason)
        vm.saveBlock(editor.initial.copy(end = LocalDateTime.of(2026, 12, 2, 13, 0)))
        assertEquals("9", repository.updated.single().first)

        vm.askDelete(block)
        assertEquals(block, vm.uiState.value.confirmDelete)
        vm.confirmDelete()
        assertEquals(listOf("9"), repository.deleted)
        assertNull(vm.uiState.value.confirmDelete)
    }

    @Test
    fun `un error al cargar se muestra y reintentar vuelve a pedir`() {
        repository.loadError = ApiError.NoConnection
        val vm = viewModel()
        assertEquals(ApiError.NoConnection, vm.uiState.value.loadError)
        assertNull(vm.uiState.value.agenda)
        repository.loadError = null
        vm.retry()
        assertNull(vm.uiState.value.loadError)
        assertNotNull(vm.uiState.value.agenda)
    }
}
