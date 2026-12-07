package com.fixora.app.feature.history.data

import com.fixora.app.core.network.ApiResult
import com.fixora.app.core.network.DataResponse
import com.fixora.app.core.network.safeApiCall
import com.fixora.app.feature.history.domain.HistoryDetail
import com.fixora.app.feature.history.domain.HistoryFilter
import com.fixora.app.feature.history.domain.HistoryItem
import com.fixora.app.feature.history.domain.HistoryPage
import com.fixora.app.feature.history.domain.HistoryPayment
import com.fixora.app.feature.history.domain.MyReview
import com.fixora.app.feature.history.domain.PaymentLine
import com.fixora.app.feature.history.domain.PriceAdjustmentLine
import com.fixora.app.feature.history.domain.ServiceReportLine
import com.fixora.app.feature.payment.domain.AdjustmentReason
import com.fixora.app.feature.payment.domain.MoneyRules
import com.fixora.app.feature.payment.domain.PaymentMethod
import com.fixora.app.feature.reports.domain.ReportStatus
import com.fixora.app.feature.servicerequest.domain.RequestStatus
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
import retrofit2.http.Path
import retrofit2.http.Query
import javax.inject.Singleton

/** Historial de servicios del cliente con su desglose (API-48). */
interface HistoryApi {
    @GET("me/services")
    suspend fun list(
        @Query("status") status: String?,
        @Query("page") page: Int,
        @Query("limit") limit: Int,
        /** «Mis citas» (API-79): true = solo citas, con las próximas primero. */
        @Query("scheduled") scheduled: Boolean? = null,
    ): HistoryListResponseDto

    @GET("me/services/{id}")
    suspend fun detail(@Path("id") id: String): DataResponse<HistoryDetailDto>
}

@Serializable
data class HistoryListResponseDto(
    val data: List<HistoryItemDto> = emptyList(),
    val pagination: HistoryPaginationDto = HistoryPaginationDto(),
)

@Serializable
data class HistoryPaginationDto(val page: Int = 1, @SerialName("total_pages") val totalPages: Int = 0)

@Serializable
data class HistoryCategoryDto(val id: String = "", val name: String = "")

@Serializable
data class HistoryProviderDto(
    @SerialName("branch_id") val branchId: String? = null,
    val name: String? = null,
    @SerialName("business_name") val businessName: String? = null,
    val phone: String? = null,
) {
    val displayName: String? get() = (businessName ?: name)?.takeIf { it.isNotBlank() }
}

@Serializable
data class HistoryItemDto(
    val id: String,
    val status: String = "",
    @SerialName("is_emergency") val isEmergency: Boolean = false,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("scheduled_at") val scheduledAt: String? = null,
    @SerialName("completed_at") val completedAt: String? = null,
    val category: HistoryCategoryDto = HistoryCategoryDto(),
    val provider: HistoryProviderDto? = null,
    @SerialName("technician_name") val technicianName: String? = null,
    val cost: String? = null,
    @SerialName("payment_status") val paymentStatus: String? = null,
    @SerialName("has_review") val hasReview: Boolean = false,
    @SerialName("can_review") val canReview: Boolean = false,
    @SerialName("has_report") val hasReport: Boolean = false,
)

@Serializable
data class HistoryDetailDto(
    val id: String,
    val status: String = "",
    @SerialName("is_emergency") val isEmergency: Boolean = false,
    val description: String = "",
    val category: HistoryCategoryDto = HistoryCategoryDto(),
    val provider: HistoryProviderDto? = null,
    val technician: HistoryTechnicianDto? = null,
    val address: HistoryAddressDto? = null,
    val dates: HistoryDatesDto = HistoryDatesDto(),
    val canceled: HistoryCanceledDto? = null,
    val price: HistoryPriceDto = HistoryPriceDto(),
    val payment: HistoryPaymentDto = HistoryPaymentDto(),
    val review: HistoryReviewDto = HistoryReviewDto(),
    val reports: List<HistoryReportDto> = emptyList(),
    @SerialName("can_track") val canTrack: Boolean = false,
    @SerialName("can_chat") val canChat: Boolean = false,
)

@Serializable
data class HistoryTechnicianDto(val name: String? = null)

@Serializable
data class HistoryAddressDto(val full: String? = null)

@Serializable
data class HistoryDatesDto(
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("scheduled_at") val scheduledAt: String? = null,
    @SerialName("completed_at") val completedAt: String? = null,
)

@Serializable
data class HistoryCanceledDto(val by: String? = null, val reason: String? = null)

@Serializable
data class HistoryPriceDto(
    @SerialName("base_price") val basePrice: String? = null,
    val adjustments: List<HistoryAdjustmentDto> = emptyList(),
    val total: String? = null,
)

@Serializable
data class HistoryAdjustmentDto(
    val amount: String = "0.00",
    val reason: String = "",
    val description: String? = null,
    @SerialName("counts_toward_total") val countsTowardTotal: Boolean = false,
)

@Serializable
data class HistoryPaymentDto(
    val status: String? = null,
    val paid: String = "0.00",
    @SerialName("balance_due") val balanceDue: String = "0.00",
    val payments: List<HistoryPaymentLineDto> = emptyList(),
)

@Serializable
data class HistoryPaymentLineDto(
    val amount: String = "0.00",
    val method: String = "",
    val status: String = "",
    @SerialName("created_at") val createdAt: String? = null,
)

@Serializable
data class HistoryReviewDto(val mine: HistoryMyReviewDto? = null, @SerialName("can_review") val canReview: Boolean = false)

@Serializable
data class HistoryMyReviewDto(val rating: Int = 0, val comment: String? = null)

@Serializable
data class HistoryReportDto(
    val id: String,
    val folio: String = "",
    val status: String = "",
    @SerialName("created_at") val createdAt: String? = null,
)

private fun cents(value: String?): Long? = value?.let { MoneyRules.toCents(it) }

fun HistoryItemDto.toDomain() = HistoryItem(
    id = id,
    status = RequestStatus.from(status),
    isEmergency = isEmergency,
    createdAt = parseApiInstant(createdAt),
    scheduledAt = parseApiInstant(scheduledAt),
    completedAt = parseApiInstant(completedAt),
    categoryId = category.id,
    categoryName = category.name,
    branchId = provider?.branchId,
    providerName = provider?.displayName,
    technicianName = technicianName?.takeIf { it.isNotBlank() },
    costCents = cents(cost),
    payment = HistoryPayment.from(paymentStatus),
    hasReview = hasReview,
    canReview = canReview,
    hasReport = hasReport,
)

fun HistoryDetailDto.toDomain() = HistoryDetail(
    id = id,
    status = RequestStatus.from(status),
    isEmergency = isEmergency,
    description = description,
    categoryId = category.id,
    categoryName = category.name,
    branchId = provider?.branchId,
    providerName = provider?.displayName,
    providerPhone = provider?.phone?.takeIf { it.isNotBlank() },
    technicianName = technician?.name?.takeIf { it.isNotBlank() },
    address = address?.full?.takeIf { it.isNotBlank() },
    createdAt = parseApiInstant(dates.createdAt),
    scheduledAt = parseApiInstant(dates.scheduledAt),
    completedAt = parseApiInstant(dates.completedAt),
    canceledBy = canceled?.by,
    cancelReason = canceled?.reason?.takeIf { it.isNotBlank() },
    basePriceCents = cents(price.basePrice),
    adjustments = price.adjustments.map {
        PriceAdjustmentLine(MoneyRules.toCents(it.amount), AdjustmentReason.from(it.reason), it.description, it.countsTowardTotal)
    },
    totalCents = cents(price.total),
    payment = HistoryPayment.from(payment.status),
    paidCents = MoneyRules.toCents(payment.paid),
    balanceDueCents = MoneyRules.toCents(payment.balanceDue),
    payments = payment.payments.map {
        PaymentLine(MoneyRules.toCents(it.amount), PaymentMethod.from(it.method), it.status, parseApiInstant(it.createdAt))
    },
    review = review.mine?.let { MyReview(it.rating, it.comment?.takeIf(String::isNotBlank)) },
    canReview = review.canReview,
    reports = reports.map { ServiceReportLine(it.id, it.folio, ReportStatus.from(it.status), parseApiInstant(it.createdAt)) },
    canTrack = canTrack,
    canChat = canChat,
)

interface HistoryRepository {
    suspend fun list(filter: HistoryFilter, page: Int): ApiResult<HistoryPage>

    suspend fun detail(id: String): ApiResult<HistoryDetail>
}

class RemoteHistoryRepository(private val api: HistoryApi, private val json: Json) : HistoryRepository {
    override suspend fun list(filter: HistoryFilter, page: Int) = safeApiCall(json) {
        val response = api.list(filter.statuses, page, PAGE_SIZE, filter.scheduled)
        HistoryPage(response.data.map { it.toDomain() }, response.pagination.page, response.pagination.totalPages)
    }

    override suspend fun detail(id: String) = safeApiCall(json) { api.detail(id).data.toDomain() }

    companion object {
        const val PAGE_SIZE = 20
    }
}

@Module
@InstallIn(SingletonComponent::class)
object HistoryModule {
    @Provides
    @Singleton
    fun provideHistoryApi(retrofit: Retrofit): HistoryApi = retrofit.create()

    @Provides
    fun provideHistoryRepository(api: HistoryApi, json: Json): HistoryRepository = RemoteHistoryRepository(api, json)
}
