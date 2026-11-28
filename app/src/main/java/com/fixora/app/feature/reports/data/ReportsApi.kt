package com.fixora.app.feature.reports.data

import com.fixora.app.core.network.ApiResult
import com.fixora.app.core.network.DataResponse
import com.fixora.app.core.network.safeApiCall
import com.fixora.app.feature.reports.domain.ReportList
import com.fixora.app.feature.reports.domain.ReportStatus
import com.fixora.app.feature.reports.domain.ReportSummary
import com.fixora.app.feature.servicerequest.domain.parseApiInstant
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

/** Reportes, garantías y reclamaciones (API-40). Cada usuario ve solo los que levantó. */
interface ReportsApi {
    @GET("reports")
    suspend fun list(@Query("page") page: Int = 1, @Query("limit") limit: Int = 20): DataResponse<ReportListDto>
}

@Serializable
data class ReportListDto(
    val items: List<ReportSummaryDto> = emptyList(),
    val pagination: ReportPaginationDto = ReportPaginationDto(),
)

@Serializable
data class ReportPaginationDto(val total: Int = 0)

@Serializable
data class ReportSummaryDto(
    val id: String,
    val folio: String = "",
    val type: String = "",
    val category: String = "",
    val status: String = "",
    @SerialName("request_id") val requestId: String? = null,
    val description: String = "",
    @SerialName("created_at") val createdAt: String? = null,
)

fun ReportSummaryDto.toDomain() = ReportSummary(
    id = id,
    folio = folio,
    type = type,
    category = category,
    status = ReportStatus.from(status),
    requestId = requestId,
    description = description,
    createdAt = parseApiInstant(createdAt),
)

interface ReportsRepository {
    suspend fun list(page: Int = 1, limit: Int = 20): ApiResult<ReportList>
}

class RemoteReportsRepository(private val api: ReportsApi, private val json: Json) : ReportsRepository {
    override suspend fun list(page: Int, limit: Int) = safeApiCall(json) {
        val data = api.list(page, limit).data
        ReportList(items = data.items.map { it.toDomain() }, total = data.pagination.total)
    }
}

@Module
@InstallIn(SingletonComponent::class)
object ReportsModule {
    @Provides
    @Singleton
    fun provideReportsApi(retrofit: Retrofit): ReportsApi = retrofit.create()

    @Provides
    fun provideReportsRepository(api: ReportsApi, json: Json): ReportsRepository = RemoteReportsRepository(api, json)
}
