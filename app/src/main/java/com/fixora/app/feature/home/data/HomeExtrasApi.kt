package com.fixora.app.feature.home.data

import com.fixora.app.core.network.ApiResult
import com.fixora.app.core.network.DataResponse
import com.fixora.app.core.network.safeApiCall
import com.fixora.app.feature.home.domain.ActivePhase
import com.fixora.app.feature.home.domain.ActiveService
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
import javax.inject.Singleton

/** Servicio en curso (API-48) del inicio del cliente. */
interface HomeExtrasApi {
    @GET("me/services/active")
    suspend fun activeService(): DataResponse<ActiveServiceResponseDto>
}

@Serializable
data class ActiveServiceResponseDto(
    val active: ActiveServiceDto? = null,
    @SerialName("active_count") val activeCount: Int = 0,
)

@Serializable
data class ActiveServiceDto(
    val id: String,
    val phase: String? = null,
    @SerialName("is_emergency") val isEmergency: Boolean = false,
    val category: ActiveCategoryDto? = null,
    val provider: ActiveProviderDto? = null,
    val technician: ActiveTechnicianDto? = null,
)

@Serializable
data class ActiveCategoryDto(val name: String = "")

@Serializable
data class ActiveProviderDto(val name: String? = null, @SerialName("business_name") val businessName: String? = null)

@Serializable
data class ActiveTechnicianDto(val name: String? = null)

fun ActiveServiceResponseDto.toDomain(): ActiveService? = active?.let {
    ActiveService(
        requestId = it.id,
        phase = ActivePhase.from(it.phase),
        isEmergency = it.isEmergency,
        categoryName = it.category?.name.orEmpty(),
        technicianName = it.technician?.name?.takeIf(String::isNotBlank),
        providerName = (it.provider?.businessName ?: it.provider?.name)?.takeIf(String::isNotBlank),
        activeCount = activeCount,
    )
}

interface HomeExtrasRepository {
    /** null si no hay servicio en curso. */
    suspend fun activeService(): ApiResult<ActiveService?>
}

class RemoteHomeExtrasRepository(private val api: HomeExtrasApi, private val json: Json) : HomeExtrasRepository {
    override suspend fun activeService() = safeApiCall(json) { api.activeService().data.toDomain() }
}

@Module
@InstallIn(SingletonComponent::class)
object HomeExtrasModule {
    @Provides
    @Singleton
    fun provideHomeExtrasApi(retrofit: Retrofit): HomeExtrasApi = retrofit.create()

    @Provides
    fun provideHomeExtrasRepository(api: HomeExtrasApi, json: Json): HomeExtrasRepository = RemoteHomeExtrasRepository(api, json)
}
