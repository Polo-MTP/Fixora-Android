package com.fixora.app.feature.payment.data

import com.fixora.app.core.network.ApiResult
import com.fixora.app.core.network.safeApiCall
import com.fixora.app.feature.payment.domain.MoneyRules
import com.fixora.app.feature.payment.domain.PaymentHistoryPage
import com.fixora.app.feature.payment.domain.PaymentRecord
import com.fixora.app.feature.payment.domain.PaymentStatus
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

/** Historial de pagos (ANDROID-28): los que registró el cliente o los que recibió el proveedor. */
interface PaymentHistoryApi {
    @GET("me/payments")
    suspend fun myPayments(@Query("page") page: Int, @Query("limit") limit: Int): PaymentHistoryResponseDto
}

@Serializable
data class PaymentHistoryResponseDto(
    val data: List<PaymentHistoryDto> = emptyList(),
    val pagination: PaymentHistoryPaginationDto = PaymentHistoryPaginationDto(),
)

@Serializable
data class PaymentHistoryPaginationDto(val page: Int = 1, @SerialName("total_pages") val totalPages: Int = 0)

@Serializable
data class PaymentHistoryDto(
    val id: String,
    @SerialName("request_id") val requestId: String,
    val category: String? = null,
    val amount: String = "0.00",
    val method: String = "",
    val status: String = "",
    @SerialName("rejection_reason") val rejectionReason: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
) {
    fun toDomain() = PaymentRecord(
        id = id,
        requestId = requestId,
        category = category.orEmpty(),
        amountCents = MoneyRules.toCents(amount),
        method = method,
        status = PaymentStatus.from(status),
        rejectionReason = rejectionReason?.trim()?.takeIf { it.isNotEmpty() },
        createdAt = parseApiInstant(createdAt),
    )
}

fun interface PaymentHistoryRepository {
    suspend fun page(page: Int): ApiResult<PaymentHistoryPage>
}

class RemotePaymentHistoryRepository(private val api: PaymentHistoryApi, private val json: Json) : PaymentHistoryRepository {
    override suspend fun page(page: Int) = safeApiCall(json) {
        val response = api.myPayments(page, PAGE_SIZE)
        PaymentHistoryPage(response.data.map { it.toDomain() }, response.pagination.page, response.pagination.totalPages)
    }

    companion object {
        /** El máximo que acepta la API, para llegar rápido al inicio del periodo. */
        const val PAGE_SIZE = 50
    }
}

@Module
@InstallIn(SingletonComponent::class)
object PaymentHistoryModule {
    @Provides
    @Singleton
    fun providePaymentHistoryApi(retrofit: Retrofit): PaymentHistoryApi = retrofit.create()

    @Provides
    fun providePaymentHistoryRepository(api: PaymentHistoryApi, json: Json): PaymentHistoryRepository =
        RemotePaymentHistoryRepository(api, json)
}
