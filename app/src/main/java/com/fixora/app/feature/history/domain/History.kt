package com.fixora.app.feature.history.domain

import com.fixora.app.feature.payment.domain.AdjustmentReason
import com.fixora.app.feature.payment.domain.PaymentMethod
import com.fixora.app.feature.reports.domain.ReportStatus
import com.fixora.app.feature.servicerequest.domain.RequestStatus
import java.time.Instant

/** Estado del pago de un servicio (API-48). */
enum class HistoryPayment(val apiValue: String) {
    Paid("pagado"),
    Partial("parcial"),
    AwaitingConfirmation("por_confirmar"),
    Unpaid("sin_pago"),
    NotApplicable("no_aplica"),
    ;

    companion object {
        fun from(value: String?): HistoryPayment = entries.firstOrNull { it.apiValue == value } ?: NotApplicable
    }
}

/** Un servicio en la lista del historial. */
data class HistoryItem(
    val id: String,
    val status: RequestStatus,
    val isEmergency: Boolean,
    val createdAt: Instant?,
    val scheduledAt: Instant?,
    val completedAt: Instant?,
    val categoryId: String,
    val categoryName: String,
    val branchId: String?,
    val providerName: String?,
    val technicianName: String?,
    /** Total cobrado (o el estimado si sigue en curso); nulo si se canceló o venció. */
    val costCents: Long?,
    val payment: HistoryPayment,
    val hasReview: Boolean,
    val canReview: Boolean,
    val hasReport: Boolean,
)

data class HistoryPage(val items: List<HistoryItem>, val page: Int, val totalPages: Int)

/**
 * Los filtros de la lista; cada uno manda a la API los estados que agrupa. «Citas» (ANDROID-68)
 * pide solo las que tienen fecha, con las próximas primero.
 */
enum class HistoryFilter(val statuses: String?, val scheduled: Boolean? = null) {
    All(null),
    Appointments(null, scheduled = true),
    InProgress("pendiente,aceptada,agendada,en_camino,llegado"),
    Completed("completada"),
    Canceled("cancelada,expirada"),
}

data class PriceAdjustmentLine(
    val amountCents: Long,
    val reason: AdjustmentReason,
    val description: String?,
    /** Aprobado o pagado: cuenta en el total. */
    val countsTowardTotal: Boolean,
)

data class PaymentLine(
    val amountCents: Long,
    val method: PaymentMethod,
    val status: String,
    val createdAt: Instant?,
)

data class ServiceReportLine(val id: String, val folio: String, val status: ReportStatus, val createdAt: Instant?)

data class MyReview(val rating: Int, val comment: String?)

/** Detalle de un servicio del historial con su desglose (API-48). */
data class HistoryDetail(
    val id: String,
    val status: RequestStatus,
    val isEmergency: Boolean,
    val description: String,
    val categoryId: String,
    val categoryName: String,
    val branchId: String?,
    val providerName: String?,
    val providerPhone: String?,
    val technicianName: String?,
    val address: String?,
    val createdAt: Instant?,
    val scheduledAt: Instant?,
    val completedAt: Instant?,
    val canceledBy: String?,
    val cancelReason: String?,
    val basePriceCents: Long?,
    val adjustments: List<PriceAdjustmentLine>,
    val totalCents: Long?,
    val payment: HistoryPayment,
    val paidCents: Long,
    val balanceDueCents: Long,
    val payments: List<PaymentLine>,
    val review: MyReview?,
    val canReview: Boolean,
    val reports: List<ServiceReportLine>,
    val canTrack: Boolean,
    val canChat: Boolean,
) {
    /** Sigue en curso: se puede abrir el seguimiento en vivo. */
    val isActive: Boolean get() = status in ActiveStatuses

    /** Se puede volver a pedir al mismo negocio y servicio. */
    val canRepeat: Boolean get() = branchId != null && !isActive

    companion object {
        val ActiveStatuses = setOf(
            RequestStatus.Pending,
            RequestStatus.Accepted,
            RequestStatus.Scheduled,
            RequestStatus.OnTheWay,
            RequestStatus.Arrived,
        )
    }
}
