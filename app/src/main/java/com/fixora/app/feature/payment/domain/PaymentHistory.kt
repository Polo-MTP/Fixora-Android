package com.fixora.app.feature.payment.domain

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** Un pago del historial: el cobro de un servicio que registró el cliente (API-37). */
data class PaymentRecord(
    val id: String,
    val requestId: String,
    val category: String,
    val amountCents: Long,
    /** «efectivo», «transferencia» o «tarjeta», como lo manda la API. */
    val method: String,
    val status: PaymentStatus,
    val rejectionReason: String?,
    val createdAt: Instant?,
)

data class PaymentHistoryPage(val items: List<PaymentRecord>, val page: Int, val totalPages: Int) {
    val hasMore: Boolean get() = page < totalPages
}

enum class PaymentPeriod { ThisMonth, LastMonth, Last30Days }

/** Lo que se pagó (o recibió) en el periodo. */
data class PaymentPeriodSummary(
    val confirmedCents: Long,
    val pendingCents: Long,
    val confirmedCount: Int,
    val pendingCount: Int,
    val rejectedCount: Int,
)

/**
 * La API no filtra por fecha ni suma (GET /me/payments): la app pide páginas hasta llegar al inicio
 * del periodo y hace las cuentas. Los pagos vienen del más reciente al más antiguo.
 */
object PaymentHistoryRules {
    /** Para no pedir páginas sin fin si alguien tiene años de pagos; «Ver más» sube el tope. */
    const val MAX_PAGES = 10

    /** Cuántos pagos se muestran de inicio y cuántos más con «Ver más» (ANDROID-57). */
    const val ROWS_STEP = 20

    /** Desde (inclusive) y hasta (exclusive), en la zona del teléfono. */
    fun range(period: PaymentPeriod, today: LocalDate, zone: ZoneId): Pair<Instant, Instant> {
        val (from, toExclusive) = when (period) {
            PaymentPeriod.ThisMonth -> today.withDayOfMonth(1) to today.plusDays(1)
            PaymentPeriod.LastMonth -> today.minusMonths(1).withDayOfMonth(1) to today.withDayOfMonth(1)
            PaymentPeriod.Last30Days -> today.minusDays(29) to today.plusDays(1)
        }
        return from.atStartOfDay(zone).toInstant() to toExclusive.atStartOfDay(zone).toInstant()
    }

    fun inRange(record: PaymentRecord, range: Pair<Instant, Instant>): Boolean {
        val at = record.createdAt ?: return false
        return !at.isBefore(range.first) && at.isBefore(range.second)
    }

    /** Hace falta otra página: hay más y lo más viejo que se tiene todavía cae dentro del periodo. */
    fun needsMore(records: List<PaymentRecord>, hasMore: Boolean, pagesLoaded: Int, from: Instant, maxPages: Int = MAX_PAGES): Boolean {
        if (!hasMore || pagesLoaded >= maxPages) return false
        val oldest = records.lastOrNull()?.createdAt ?: return true
        return !oldest.isBefore(from)
    }

    fun summary(records: List<PaymentRecord>): PaymentPeriodSummary {
        val confirmed = records.filter { it.status == PaymentStatus.Confirmed }
        val pending = records.filter { it.status == PaymentStatus.Pending }
        return PaymentPeriodSummary(
            confirmedCents = confirmed.sumOf { it.amountCents },
            pendingCents = pending.sumOf { it.amountCents },
            confirmedCount = confirmed.size,
            pendingCount = pending.size,
            rejectedCount = records.count { it.status == PaymentStatus.Failed },
        )
    }
}
