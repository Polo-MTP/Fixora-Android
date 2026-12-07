package com.fixora.app.feature.home.ui

import com.fixora.app.core.network.ApiError
import com.fixora.app.core.network.ApiResult
import com.fixora.app.core.network.NetworkModule
import com.fixora.app.feature.home.data.ActiveServiceResponseDto
import com.fixora.app.feature.home.data.HomeExtrasRepository
import com.fixora.app.feature.home.data.toDomain
import com.fixora.app.feature.home.domain.ActivePhase
import com.fixora.app.feature.home.domain.ActiveService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HomeExtrasTest {

    private val json = NetworkModule.provideJson()

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `lee el servicio en curso o su ausencia`() {
        val none = json.decodeFromString(ActiveServiceResponseDto.serializer(), """{"active":null,"active_count":0}""")
        assertNull(none.toDomain())
        val raw = """{"active":{"id":"170","status":"en_camino","phase":"tecnico_en_camino","is_emergency":true,
            "category":{"id":"1","name":"Plomería"},"provider":{"branch_id":"2","name":"Matriz","business_name":"Plomería Prueba","phone":null},
            "technician":{"employee_id":"4","name":"Juan","photo_url":null,"vehicle":null},"can_track":true,"can_chat":true},"active_count":2}"""
        val active = json.decodeFromString(ActiveServiceResponseDto.serializer(), raw).toDomain()!!
        assertEquals(ActivePhase.OnTheWay, active.phase)
        assertEquals("Juan", active.technicianName)
        assertEquals("Plomería Prueba", active.providerName)
        assertEquals(2, active.activeCount)
        // Una emergencia sin técnico todavía no trae proveedor ni técnico.
        val searching = json.decodeFromString(
            ActiveServiceResponseDto.serializer(),
            """{"active":{"id":"171","phase":"buscando_tecnico","is_emergency":true,"category":{"name":"Cerrajería"},"provider":null,"technician":null},"active_count":1}""",
        ).toDomain()!!
        assertEquals(ActivePhase.Searching, searching.phase)
        assertNull(searching.technicianName)
        assertNull(searching.providerName)
    }

    private class FakeRepository : HomeExtrasRepository {
        var active: ApiResult<ActiveService?> = ApiResult.Success(null)
        override suspend fun activeService() = active
    }

    @Test
    fun `el banner se quita cuando termina el servicio pero no si falla la red`() {
        val active = ActiveService("170", ActivePhase.Arrived, false, "Plomería", "Juan", null, 1)
        val repository = FakeRepository().apply { this.active = ApiResult.Success(active) }
        val vm = ActiveServiceViewModel(repository)
        assertEquals(active, vm.active.value)
        repository.active = ApiResult.Failure(ApiError.Timeout)
        vm.refresh()
        assertEquals(active, vm.active.value)
        repository.active = ApiResult.Success(null)
        vm.refresh()
        assertNull(vm.active.value)
    }
}
