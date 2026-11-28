package com.fixora.app.feature.stats.data

import com.fixora.app.core.network.ApiResult
import com.fixora.app.core.network.DataResponse
import com.fixora.app.core.network.safeApiCall
import com.fixora.app.feature.stats.domain.ProviderDashboard
import com.fixora.app.feature.stats.domain.ProviderStats
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import retrofit2.Retrofit
import retrofit2.create
import retrofit2.http.GET
import retrofit2.http.Query
import java.time.LocalDate
import javax.inject.Singleton

/** Estadísticas del proveedor (API-44). Sin fechas, los últimos 30 días. */
interface StatsApi {
    @GET("stats")
    suspend fun stats(@Query("from") from: String? = null, @Query("to") to: String? = null): DataResponse<StatsDto>
}

@Serializable
data class StatsDto(
    val requests: StatsRequestsDto = StatsRequestsDto(),
    @SerialName("acceptance_rate") val acceptanceRate: Double? = null,
    @SerialName("avg_response_seconds") val avgResponseSeconds: Int? = null,
    val rating: StatsRatingDto = StatsRatingDto(),
)

@Serializable
data class StatsRequestsDto(
    val received: Int = 0,
    val accepted: Int = 0,
    val completed: Int = 0,
)

@Serializable
data class StatsRatingDto(
    @SerialName("period_average") val periodAverage: Double? = null,
    @SerialName("overall_average") val overallAverage: Double? = null,
    @SerialName("overall_count") val overallCount: Int = 0,
)

fun StatsDto.toDomain() = ProviderStats(
    received = requests.received,
    accepted = requests.accepted,
    completed = requests.completed,
    acceptanceRate = acceptanceRate,
    avgResponseSeconds = avgResponseSeconds,
    periodRating = rating.periodAverage,
    overallRating = rating.overallAverage,
    overallReviews = rating.overallCount,
)

/** Inicio del proveedor con estadísticas (ANDROID-32). Interfaz para probar sin red. */
interface StatsRepository {
    suspend fun dashboard(today: LocalDate): ApiResult<ProviderDashboard>
}

class RemoteStatsRepository(private val api: StatsApi, private val json: Json) : StatsRepository {
    /** Las dos consultas van a la vez: el día de hoy (desde y hasta hoy) y los últimos 30 días. */
    override suspend fun dashboard(today: LocalDate) = safeApiCall(json) {
        coroutineScope {
            val day = async { api.stats(from = today.toString(), to = today.toString()) }
            val month = async { api.stats() }
            ProviderDashboard(today = day.await().data.toDomain(), last30Days = month.await().data.toDomain())
        }
    }
}

@Module
@InstallIn(SingletonComponent::class)
object StatsModule {
    @Provides
    @Singleton
    fun provideStatsApi(retrofit: Retrofit): StatsApi = retrofit.create()

    @Provides
    fun provideStatsRepository(api: StatsApi, json: Json): StatsRepository = RemoteStatsRepository(api, json)
}
