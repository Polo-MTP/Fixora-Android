package com.fixora.app.feature.reports.data

import com.fixora.app.core.network.ApiResult
import com.fixora.app.core.network.DataResponse
import com.fixora.app.core.network.safeApiCall
import com.fixora.app.feature.reports.domain.ReportCategory
import com.fixora.app.feature.reports.domain.ReportDetail
import com.fixora.app.feature.reports.domain.ReportDraft
import com.fixora.app.feature.reports.domain.ReportEvent
import com.fixora.app.feature.reports.domain.ReportEvidence
import com.fixora.app.feature.reports.domain.ReportList
import com.fixora.app.feature.reports.domain.ReportStatus
import com.fixora.app.feature.reports.domain.ReportSummary
import com.fixora.app.feature.reports.domain.ReportType
import com.fixora.app.feature.servicerequest.data.EvidencesCategory
import com.fixora.app.feature.servicerequest.data.UploadedEvidenceDto
import com.fixora.app.feature.servicerequest.data.evidencePart
import com.fixora.app.feature.servicerequest.domain.parseApiInstant
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.Retrofit
import retrofit2.create
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query
import javax.inject.Singleton

/** Reportes, garantías y reclamaciones (API-40). Cada usuario ve solo los que levantó. */
interface ReportsApi {
    @GET("reports")
    suspend fun list(@Query("page") page: Int = 1, @Query("limit") limit: Int = 20): DataResponse<ReportListDto>

    @GET("reports/{id}")
    suspend fun detail(@Path("id") id: String): DataResponse<ReportDetailDto>

    @POST("reports")
    suspend fun create(@Body body: CreateReportBody): DataResponse<ReportDetailDto>

    @POST("reports/{id}/comments")
    suspend fun comment(@Path("id") id: String, @Body body: CommentBody): DataResponse<ReportEventDto>

    /** La evidencia se sube antes (categoría «evidences») y al reporte se mandan sus llaves. */
    @Multipart
    @POST("files/upload")
    suspend fun upload(@Part("category") category: RequestBody, @Part file: MultipartBody.Part): DataResponse<UploadedEvidenceDto>
}

@Serializable
data class CreateReportBody(
    @SerialName("request_id") val requestId: String,
    val type: String,
    val category: String,
    val description: String,
    @SerialName("attachment_keys") val attachmentKeys: List<String>,
    /** Si se reintenta con el mismo, la API regresa el caso original en vez de duplicarlo. */
    @SerialName("client_uuid") val clientUuid: String,
)

@Serializable
data class CommentBody(val body: String)

@Serializable
data class ReportListDto(
    val items: List<ReportSummaryDto> = emptyList(),
    val pagination: ReportPaginationDto = ReportPaginationDto(),
)

@Serializable
data class ReportPaginationDto(
    val page: Int = 1,
    val total: Int = 0,
    @SerialName("total_pages") val totalPages: Int = 1,
)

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

@Serializable
data class ReportDetailDto(
    val id: String,
    val folio: String = "",
    val type: String = "",
    val category: String = "",
    val status: String = "",
    val description: String = "",
    val request: ReportRequestDto? = null,
    @SerialName("resolution_note") val resolutionNote: String? = null,
    val evidence: List<ReportEvidenceDto> = emptyList(),
    val events: List<ReportEventDto> = emptyList(),
    @SerialName("created_at") val createdAt: String? = null,
)

@Serializable
data class ReportRequestDto(val id: String)

@Serializable
data class ReportEvidenceDto(val id: String, @SerialName("mime_type") val mimeType: String = "", val url: String? = null)

@Serializable
data class ReportEventDto(
    val id: String,
    val type: String = "",
    @SerialName("author_name") val authorName: String = "",
    @SerialName("author_is_staff") val authorIsStaff: Boolean = false,
    val body: String = "",
    @SerialName("to_status") val toStatus: String? = null,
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

fun ReportEventDto.toDomain() = ReportEvent(
    id = id,
    type = type,
    authorName = authorName,
    isStaff = authorIsStaff,
    body = body,
    toStatus = toStatus?.let(ReportStatus::from),
    createdAt = parseApiInstant(createdAt),
)

fun ReportDetailDto.toDomain() = ReportDetail(
    id = id,
    folio = folio,
    type = ReportType.from(type),
    category = ReportCategory.from(category),
    status = ReportStatus.from(status),
    description = description,
    requestId = request?.id,
    resolutionNote = resolutionNote?.takeIf { it.isNotBlank() },
    evidence = evidence.map { ReportEvidence(it.id, it.mimeType, it.url) },
    events = events.map { it.toDomain() },
    createdAt = parseApiInstant(createdAt),
)

interface ReportsRepository {
    suspend fun list(page: Int = 1, limit: Int = 20): ApiResult<ReportList>

    suspend fun detail(id: String): ApiResult<ReportDetail>

    /** Sube un archivo de evidencia y regresa su llave. */
    suspend fun uploadEvidence(mimeType: String, bytes: ByteArray): ApiResult<String>

    suspend fun create(draft: ReportDraft, attachmentKeys: List<String>, clientUuid: String): ApiResult<ReportDetail>

    suspend fun comment(id: String, body: String): ApiResult<ReportEvent>
}

class RemoteReportsRepository(private val api: ReportsApi, private val json: Json) : ReportsRepository {
    override suspend fun list(page: Int, limit: Int) = safeApiCall(json) {
        val data = api.list(page, limit).data
        ReportList(
            items = data.items.map { it.toDomain() },
            total = data.pagination.total,
            page = data.pagination.page,
            totalPages = data.pagination.totalPages,
        )
    }

    override suspend fun detail(id: String) = safeApiCall(json) { api.detail(id).data.toDomain() }

    override suspend fun uploadEvidence(mimeType: String, bytes: ByteArray) = safeApiCall(json) {
        api.upload(EvidencesCategory, evidencePart(mimeType, bytes)).data.fileKey
    }

    override suspend fun create(draft: ReportDraft, attachmentKeys: List<String>, clientUuid: String) = safeApiCall(json) {
        api.create(
            CreateReportBody(
                requestId = draft.requestId,
                type = draft.type.apiValue,
                category = draft.category.apiValue,
                description = draft.description.trim(),
                attachmentKeys = attachmentKeys,
                clientUuid = clientUuid,
            ),
        ).data.toDomain()
    }

    override suspend fun comment(id: String, body: String) = safeApiCall(json) {
        api.comment(id, CommentBody(body.trim())).data.toDomain()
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
