package com.fixora.app.feature.income.data

import com.fixora.app.feature.income.domain.IncomeBranch
import com.fixora.app.feature.income.domain.IncomeEntry
import com.fixora.app.feature.income.domain.IncomePage
import com.fixora.app.feature.income.domain.IncomeTotals
import com.fixora.app.feature.payment.domain.MoneyRules
import com.fixora.app.feature.servicerequest.domain.parseApiInstant
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import retrofit2.http.GET
import retrofit2.http.Query

/** Ingresos del proveedor por servicio (API-46): solo el dueño y el gerente. */
interface IncomeApi {
    /** Sin `from` ni `to`, todo; con ellos, el periodo en la zona de la sucursal. */
    @GET("income")
    suspend fun income(
        @Query("from") from: String?,
        @Query("to") to: String?,
        @Query("branch_id") branchId: String?,
        @Query("commission_status") commissionStatus: String?,
        @Query("page") page: Int,
        @Query("limit") limit: Int,
    ): IncomeResponseDto
}

/** Esta respuesta no va dentro de `data`: la lista es `data` y los totales van a su lado. */
@Serializable
data class IncomeResponseDto(
    val branches: List<IncomeBranchDto> = emptyList(),
    val totals: IncomeTotalsDto = IncomeTotalsDto(),
    val data: List<IncomeEntryDto> = emptyList(),
    val pagination: IncomePaginationDto = IncomePaginationDto(),
)

@Serializable
data class IncomeBranchDto(val id: String, val name: String = "")

@Serializable
data class IncomeTotalsDto(
    val services: Int = 0,
    val payments: Int = 0,
    @SerialName("gross_amount") val grossAmount: String = "0.00",
    @SerialName("commission_amount") val commissionAmount: String = "0.00",
    @SerialName("net_amount") val netAmount: String = "0.00",
    @SerialName("commission_owed") val commissionOwed: String = "0.00",
    @SerialName("pending_settlement") val pendingSettlement: String = "0.00",
)

@Serializable
data class IncomeEntryDto(
    @SerialName("request_id") val requestId: String,
    val branch: IncomeBranchDto = IncomeBranchDto(""),
    val category: String = "",
    @SerialName("client_name") val clientName: String = "",
    @SerialName("completed_at") val completedAt: String? = null,
    val payments: Int = 0,
    @SerialName("gross_amount") val grossAmount: String = "0.00",
    @SerialName("commission_amount") val commissionAmount: String = "0.00",
    @SerialName("net_amount") val netAmount: String = "0.00",
    @SerialName("commission_owed") val commissionOwed: String = "0.00",
    val settled: Boolean = false,
    @SerialName("last_payment_at") val lastPaymentAt: String? = null,
)

@Serializable
data class IncomePaginationDto(
    val page: Int = 1,
    val limit: Int = 20,
    val total: Int = 0,
    @SerialName("total_pages") val totalPages: Int = 0,
)

fun IncomeResponseDto.toDomain() = IncomePage(
    branches = branches.map { IncomeBranch(it.id, it.name) },
    totals = IncomeTotals(
        services = totals.services,
        payments = totals.payments,
        grossCents = MoneyRules.toCents(totals.grossAmount),
        commissionCents = MoneyRules.toCents(totals.commissionAmount),
        netCents = MoneyRules.toCents(totals.netAmount),
        commissionOwedCents = MoneyRules.toCents(totals.commissionOwed),
        pendingSettlementCents = MoneyRules.toCents(totals.pendingSettlement),
    ),
    entries = data.map { it.toDomain() },
    page = pagination.page,
    totalPages = pagination.totalPages,
)

fun IncomeEntryDto.toDomain() = IncomeEntry(
    requestId = requestId,
    branchId = branch.id,
    branchName = branch.name,
    category = category,
    clientName = clientName,
    completedAt = parseApiInstant(completedAt),
    payments = payments,
    grossCents = MoneyRules.toCents(grossAmount),
    commissionCents = MoneyRules.toCents(commissionAmount),
    netCents = MoneyRules.toCents(netAmount),
    commissionOwedCents = MoneyRules.toCents(commissionOwed),
    settled = settled,
    lastPaymentAt = parseApiInstant(lastPaymentAt),
)
