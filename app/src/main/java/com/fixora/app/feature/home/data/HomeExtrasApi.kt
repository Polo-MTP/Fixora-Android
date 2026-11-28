package com.fixora.app.feature.home.data

import com.fixora.app.core.network.ApiResult
import com.fixora.app.core.network.DataResponse
import com.fixora.app.core.network.safeApiCall
import com.fixora.app.feature.account.data.AccountRepository
import com.fixora.app.feature.availability.location.Coordinates
import com.fixora.app.feature.availability.location.LocationSource
import com.fixora.app.feature.home.domain.ActivePhase
import com.fixora.app.feature.home.domain.ActiveService
import com.fixora.app.feature.home.domain.Recommendation
import com.fixora.app.feature.payment.domain.MoneyRules
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import retrofit2.Retrofit
import retrofit2.create
import retrofit2.http.GET
import retrofit2.http.Query
import javax.inject.Singleton

/** Servicios recomendados (API-47) y servicio en curso (API-48) del inicio del cliente. */
interface HomeExtrasApi {
    @GET("search/recommendations")
    suspend fun recommendations(
        @Query("lat") lat: Double,
        @Query("lng") lng: Double,
        @Query("limit") limit: Int,
    ): DataResponse<List<RecommendationDto>>

    @GET("me/services/active")
    suspend fun activeService(): DataResponse<ActiveServiceResponseDto>
}

@Serializable
data class RecommendationDto(
    val branch: RecommendedBranchDto,
    val category: RecommendedCategoryDto,
    @SerialName("base_price") val basePrice: String? = null,
    @SerialName("open_now") val openNow: Boolean = false,
    @SerialName("online_now") val onlineNow: Boolean = false,
)

@Serializable
data class RecommendedBranchDto(
    val id: String,
    val name: String = "",
    @SerialName("business_name") val businessName: String = "",
    @SerialName("distance_km") val distanceKm: Double = 0.0,
    @SerialName("rating_avg") val ratingAvg: Double = 0.0,
    @SerialName("reviews_count") val reviewsCount: Int = 0,
)

@Serializable
data class RecommendedCategoryDto(
    val id: String,
    val name: String = "",
    @SerialName("icon_key") val iconKey: String? = null,
)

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

fun RecommendationDto.toDomain() = Recommendation(
    branchId = branch.id,
    branchName = branch.name,
    businessName = branch.businessName,
    distanceKm = branch.distanceKm,
    ratingAvg = branch.ratingAvg,
    reviewsCount = branch.reviewsCount,
    categoryId = category.id,
    categoryName = category.name,
    iconKey = category.iconKey,
    basePriceCents = MoneyRules.toCents(basePrice),
    openNow = openNow,
    onlineNow = onlineNow,
)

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

/** De dónde recomendar: el GPS si hay permiso; si no, la dirección principal del cliente. */
fun interface ClientOriginSource {
    suspend fun origin(): Coordinates?
}

interface HomeExtrasRepository {
    suspend fun recommendations(origin: Coordinates, limit: Int = 8): ApiResult<List<Recommendation>>

    /** null si no hay servicio en curso. */
    suspend fun activeService(): ApiResult<ActiveService?>
}

class RemoteHomeExtrasRepository(private val api: HomeExtrasApi, private val json: Json) : HomeExtrasRepository {
    override suspend fun recommendations(origin: Coordinates, limit: Int) = safeApiCall(json) {
        api.recommendations(origin.latitude, origin.longitude, limit).data.map { it.toDomain() }
    }

    override suspend fun activeService() = safeApiCall(json) { api.activeService().data.toDomain() }
}

private const val ADDRESSES_TIMEOUT_MS = 5_000L

@Module
@InstallIn(SingletonComponent::class)
object HomeExtrasModule {
    @Provides
    @Singleton
    fun provideHomeExtrasApi(retrofit: Retrofit): HomeExtrasApi = retrofit.create()

    @Provides
    fun provideHomeExtrasRepository(api: HomeExtrasApi, json: Json): HomeExtrasRepository = RemoteHomeExtrasRepository(api, json)

    @Provides
    fun provideClientOriginSource(location: LocationSource, account: AccountRepository) = ClientOriginSource {
        location.current() ?: run {
            // La lista se carga sola al pedirla; si la API falla nunca llega, de ahí el límite.
            val addresses = withTimeoutOrNull(ADDRESSES_TIMEOUT_MS) { account.addresses.first() }.orEmpty()
            (addresses.firstOrNull { it.isMain && it.location != null } ?: addresses.firstOrNull { it.location != null })?.location
        }
    }
}
