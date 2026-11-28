package com.fixora.app.feature.stats

import com.fixora.app.core.network.ApiResult
import com.fixora.app.core.network.DataResponse
import com.fixora.app.core.network.NetworkModule
import com.fixora.app.feature.availability.location.Coordinates
import com.fixora.app.feature.availability.ui.SERVICE_ZONE_KM
import com.fixora.app.feature.availability.ui.zoneCircle
import com.fixora.app.feature.stats.data.RemoteStatsRepository
import com.fixora.app.feature.stats.data.StatsApi
import com.fixora.app.feature.stats.data.StatsDto
import com.fixora.app.feature.stats.domain.StatsRules
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import kotlin.math.abs
import kotlin.math.cos

class ProviderStatsTest {

    private val json = NetworkModule.provideJson()

    @Test
    fun `formatea el tiempo de respuesta, el porcentaje y la calificacion`() {
        assertEquals("45 s", StatsRules.responseTime(45))
        assertEquals("3 min", StatsRules.responseTime(170))
        assertEquals("1 h", StatsRules.responseTime(3600))
        assertEquals("1 h 20 min", StatsRules.responseTime(4800))
        assertEquals("85.7 %", StatsRules.percent(85.7))
        assertEquals("100 %", StatsRules.percent(100.0))
        assertEquals("4.8", StatsRules.rating(4.75))
    }

    @Test
    fun `pide el dia de hoy y los ultimos 30 dias`() = runBlocking {
        val calls = mutableListOf<Pair<String?, String?>>()
        val api = object : StatsApi {
            override suspend fun stats(from: String?, to: String?): DataResponse<StatsDto> {
                calls += from to to
                val raw = if (from == null) {
                    """{"requests":{"received":24,"accepted":20,"completed":18},"acceptance_rate":85.7,
                        "avg_response_seconds":210,"rating":{"period_average":4.7,"period_count":5,"overall_average":4.8,"overall_count":12}}"""
                } else {
                    """{"requests":{"received":3,"accepted":2,"completed":1},"acceptance_rate":null,
                        "avg_response_seconds":null,"rating":{"period_average":null,"period_count":0,"overall_average":4.8,"overall_count":12}}"""
                }
                return DataResponse(json.decodeFromString(StatsDto.serializer(), raw))
            }
        }
        val result = RemoteStatsRepository(api, json).dashboard(LocalDate.of(2026, 12, 1))
        val dashboard = (result as ApiResult.Success).data
        assertTrue(("2026-12-01" to "2026-12-01") in calls)
        assertTrue((null to null) in calls)
        assertEquals(3, dashboard.today.received)
        assertNull(dashboard.today.acceptanceRate)
        assertEquals(85.7, dashboard.last30Days.acceptanceRate!!, 0.0)
        assertEquals(12, dashboard.last30Days.overallReviews)
    }

    @Test
    fun `la zona es un circulo cerrado de 10 km`() {
        val center = Coordinates(25.54, -103.41)
        val ring = zoneCircle(center)
        assertEquals(ring.first().latitude, ring.last().latitude, 1e-9)
        assertEquals(ring.first().longitude, ring.last().longitude, 1e-9)
        // Al norte, 10 km son unos 0.09 grados de latitud; al este, algo más de longitud.
        val north = ring.first()
        assertEquals(SERVICE_ZONE_KM / 111.2, north.latitude - center.latitude, 0.001)
        val east = ring[ring.size / 4]
        assertEquals(SERVICE_ZONE_KM / (111.2 * cos(Math.toRadians(center.latitude))), east.longitude - center.longitude, 0.002)
        assertTrue(abs(east.latitude - center.latitude) < 0.001)
    }
}
