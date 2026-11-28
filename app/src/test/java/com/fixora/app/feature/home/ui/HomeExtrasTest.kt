package com.fixora.app.feature.home.ui

import com.fixora.app.core.network.ApiError
import com.fixora.app.core.network.ApiResult
import com.fixora.app.core.network.NetworkModule
import com.fixora.app.feature.availability.location.Coordinates
import com.fixora.app.feature.home.data.ActiveServiceResponseDto
import com.fixora.app.feature.home.data.ClientOriginSource
import com.fixora.app.feature.home.data.HomeExtrasRepository
import com.fixora.app.feature.home.data.RecommendationDto
import com.fixora.app.feature.home.data.toDomain
import com.fixora.app.feature.home.domain.ActivePhase
import com.fixora.app.feature.home.domain.ActiveService
import com.fixora.app.feature.home.domain.Recommendation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.serialization.builtins.ListSerializer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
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
    fun `lee los recomendados de la API`() {
        val raw = """[{"branch":{"id":"2","name":"Matriz","business_name":"Plomería Prueba","supplier_type":"independiente",
            "logo_url":null,"latitude":25.5,"longitude":-103.4,"distance_km":1.24,"rating_avg":4.7,"reviews_count":3},
            "category":{"id":"1","name":"Plomería","icon_key":"plomeria"},"base_price":"350.00","duration_minutes":60,
            "open_now":true,"online_now":false,"match_score":0.81}]"""
        val item = json.decodeFromString(ListSerializer(RecommendationDto.serializer()), raw).single().toDomain()
        assertEquals("Plomería Prueba", item.businessName)
        assertEquals(35_000L, item.basePriceCents)
        assertEquals(1.24, item.distanceKm, 0.0)
        assertEquals("plomeria", item.iconKey)
    }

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
        var origins = mutableListOf<Coordinates>()
        var recommendations: ApiResult<List<Recommendation>> = ApiResult.Success(emptyList())
        var active: ApiResult<ActiveService?> = ApiResult.Success(null)
        override suspend fun recommendations(origin: Coordinates, limit: Int): ApiResult<List<Recommendation>> {
            origins += origin
            return recommendations
        }
        override suspend fun activeService() = active
    }

    private val sample = Recommendation("2", "Matriz", "Plomería Prueba", 1.2, 4.7, 3, "1", "Plomería", "plomeria", 35_000, true, true)

    @Test
    fun `sin ubicacion ni direccion avisa y no llama a la API`() {
        val repository = FakeRepository()
        val vm = RecommendationsViewModel(repository) { null }
        assertTrue(vm.uiState.value.noOrigin)
        assertTrue(repository.origins.isEmpty())
    }

    @Test
    fun `recomienda desde el origen y un fallo no quita lo que habia`() {
        val repository = FakeRepository().apply { recommendations = ApiResult.Success(listOf(sample)) }
        val origin = Coordinates(25.54, -103.41)
        val vm = RecommendationsViewModel(repository, ClientOriginSource { origin })
        assertEquals(listOf(origin), repository.origins)
        assertEquals(listOf(sample), vm.uiState.value.items)
        repository.recommendations = ApiResult.Failure(ApiError.NoConnection)
        vm.refresh()
        assertEquals(listOf(sample), vm.uiState.value.items)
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
