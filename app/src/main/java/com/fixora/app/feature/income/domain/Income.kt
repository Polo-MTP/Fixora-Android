package com.fixora.app.feature.income.domain

import com.fixora.app.core.session.Roles
import java.time.Instant
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

/** Lo cobrado en un servicio (puede tener varios pagos), en centavos. */
data class IncomeEntry(
    val requestId: String,
    val branchId: String,
    val branchName: String,
    val category: String,
    val clientName: String,
    val completedAt: Instant?,
    val payments: Int,
    val grossCents: Long,
    val commissionCents: Long,
    val netCents: Long,
    /** Comisión que el proveedor todavía le debe a la plataforma por este servicio. */
    val commissionOwedCents: Long,
    /** Ya se pagó la comisión: el ingreso quedó liquidado. */
    val settled: Boolean,
    val lastPaymentAt: Instant?,
)

data class IncomeTotals(
    val services: Int,
    val payments: Int,
    val grossCents: Long,
    val commissionCents: Long,
    val netCents: Long,
    val commissionOwedCents: Long,
    /** Neto de lo que todavía no se liquida. */
    val pendingSettlementCents: Long,
)

data class IncomeBranch(val id: String, val name: String)

data class IncomePage(
    val branches: List<IncomeBranch>,
    val totals: IncomeTotals,
    val entries: List<IncomeEntry>,
    val page: Int,
    val totalPages: Int,
)

/** Periodos que se pueden elegir; [All] no manda fechas y la API regresa todo. */
enum class IncomePeriod { ThisMonth, LastMonth, Last7Days, All }

/** Filtro por estado de la comisión; los valores son los de la API. */
enum class SettlementFilter(val apiValue: String?) {
    Any(null),
    Pending("pendiente"),
    Settled("pagada"),
}

data class IncomeFilters(
    val period: IncomePeriod = IncomePeriod.ThisMonth,
    /** Nulo: todas las sucursales que le tocan a la cuenta. */
    val branchId: String? = null,
    val settlement: SettlementFilter = SettlementFilter.Any,
)

object IncomeRules {
    /** Solo el dueño (todas sus sucursales) y el gerente (la suya) ven los ingresos (API-46). */
    fun canSee(role: String?): Boolean = when (role?.trim()?.lowercase()) {
        Roles.PROVIDER, Roles.MANAGER -> true
        else -> false
    }

    /** Fechas del periodo (desde, hasta), o nulas para ver todo. */
    fun range(period: IncomePeriod, today: LocalDate): Pair<LocalDate, LocalDate>? = when (period) {
        IncomePeriod.ThisMonth -> today.withDayOfMonth(1) to today
        IncomePeriod.LastMonth -> today.minusMonths(1).let { it.withDayOfMonth(1) to it.with(TemporalAdjusters.lastDayOfMonth()) }
        IncomePeriod.Last7Days -> today.minusDays(6) to today
        IncomePeriod.All -> null
    }
}
