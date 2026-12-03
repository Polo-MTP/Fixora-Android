package com.fixora.app.feature.services.data

import com.fixora.app.core.network.ApiResult
import com.fixora.app.core.network.safeApiCall
import com.fixora.app.feature.servicerequest.data.ServiceRequestDto
import com.fixora.app.feature.servicerequest.data.toServiceRequest
import com.fixora.app.feature.services.domain.ServiceGroup
import com.fixora.app.feature.services.domain.ServicesPage
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import retrofit2.Retrofit
import retrofit2.create
import retrofit2.http.GET
import retrofit2.http.Query
import javax.inject.Singleton

/** Las solicitudes que ve el técnico, por grupo de estados (API-26 y API-60). */
interface ProviderServicesApi {
    @GET("service-requests")
    suspend fun list(
        @Query("status") status: String,
        @Query("page") page: Int,
        @Query("limit") limit: Int,
        /** API-70: true solo citas, false solo inmediatas. */
        @Query("scheduled") scheduled: Boolean? = null,
    ): ProviderServicesResponseDto
}

@Serializable
data class ProviderServicesResponseDto(
    val data: List<ServiceRequestDto> = emptyList(),
    val pagination: ProviderServicesPaginationDto = ProviderServicesPaginationDto(),
)

@Serializable
data class ProviderServicesPaginationDto(
    val page: Int = 1,
    @SerialName("total_pages") val totalPages: Int = 0,
    val total: Int = 0,
)

/** Cuántas citas esperan que el técnico las acepte o rechace (ANDROID-58). */
fun interface PendingAppointmentsSource {
    suspend fun count(): ApiResult<Int>
}

class RemotePendingAppointmentsSource(
    private val api: ProviderServicesApi,
    private val json: Json,
) : PendingAppointmentsSource {
    // Con limit=1 la API solo manda una; lo que importa es el total de la paginación.
    override suspend fun count() = safeApiCall(json) { api.list("pendiente", page = 1, limit = 1, scheduled = true).pagination.total }
}

/** Interfaz para probar la pestaña sin red. */
fun interface ProviderServicesRepository {
    suspend fun list(group: ServiceGroup, page: Int): ApiResult<ServicesPage>
}

class RemoteProviderServicesRepository(
    private val api: ProviderServicesApi,
    private val json: Json,
) : ProviderServicesRepository {
    override suspend fun list(group: ServiceGroup, page: Int) = safeApiCall(json) {
        val response = api.list(group.statuses, page, PAGE_SIZE)
        ServicesPage(response.data.map { it.toServiceRequest() }, response.pagination.page, response.pagination.totalPages)
    }

    private companion object {
        /** Por atender y En curso casi nunca pasan de una página; el historial pide más al bajar. */
        const val PAGE_SIZE = 30
    }
}

@Module
@InstallIn(SingletonComponent::class)
object ProviderServicesModule {
    @Provides
    @Singleton
    fun provideProviderServicesApi(retrofit: Retrofit): ProviderServicesApi = retrofit.create()

    @Provides
    @Singleton
    fun provideProviderServicesRepository(api: ProviderServicesApi, json: Json): ProviderServicesRepository =
        RemoteProviderServicesRepository(api, json)

    @Provides
    fun providePendingAppointmentsSource(api: ProviderServicesApi, json: Json): PendingAppointmentsSource =
        RemotePendingAppointmentsSource(api, json)
}
