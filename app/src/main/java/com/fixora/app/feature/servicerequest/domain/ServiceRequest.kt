package com.fixora.app.feature.servicerequest.domain

import com.fixora.app.feature.availability.location.Coordinates
import com.fixora.app.feature.payment.domain.AdjustmentStatus
import com.fixora.app.feature.payment.domain.MoneyRules
import com.fixora.app.feature.payment.domain.Payment
import com.fixora.app.feature.payment.domain.PaymentStatus
import com.fixora.app.feature.payment.domain.PaymentSummary
import com.fixora.app.feature.payment.domain.PriceAdjustment
import com.fixora.app.feature.profile.domain.Vehicle
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneOffset

/** Estados públicos de una solicitud (API-26). */
enum class RequestStatus {
    Pending, Accepted, Scheduled, OnTheWay, Arrived, Completed, Canceled, Expired, Unknown;

    companion object {
        fun from(value: String): RequestStatus = when (value.trim().lowercase()) {
            "pendiente" -> Pending
            "aceptada" -> Accepted
            "agendada" -> Scheduled
            "en_camino", "en_curso" -> OnTheWay
            "llegado" -> Arrived
            "completada" -> Completed
            "cancelada" -> Canceled
            "expirada" -> Expired
            else -> Unknown
        }
    }
}

/** Solicitud de servicio tal como la ve quien la abre desde un aviso (ANDROID-13). */
data class ServiceRequest(
    val id: String,
    val status: RequestStatus,
    val isEmergency: Boolean,
    val description: String,
    val categoryName: String,
    val clientName: String,
    val clientRating: Double,
    val clientReviewsCount: Int = 0,
    /** Lo que escribieron otros proveedores del cliente (las últimas, hasta 5; ANDROID-29). */
    val clientReviews: List<ClientReviewLine> = emptyList(),
    /** Marca o reportes del cliente que ve el proveedor antes de aceptar (API-42). */
    val clientAlert: ClientAlert? = null,
    /** Colonia y municipio; la dirección exacta se ve hasta aceptarla. */
    val zone: String,
    /** Dónde es el servicio (la ubicación de la solicitud o, si no, la de su dirección). */
    val position: Coordinates? = null,
    val basePrice: String?,
    val photoUrls: List<String>,
    val createdAt: Instant?,
    val expiresAt: Instant?,
    val scheduledAt: Instant?,
    val technicianName: String?,
    /** Fin de la cita según la duración del servicio (API-76); null si no es cita. */
    val scheduledEnd: Instant? = null,
    /** Desde cuándo el técnico puede empezar la cita (una hora antes, API-77); null si no es cita. */
    val startAvailableAt: Instant? = null,
    val categoryId: String? = null,
    val branchId: String? = null,
    val branchName: String? = null,
    val branchPhone: String? = null,
    val technicianPhotoUrl: String? = null,
    /** Con qué llega el técnico (ANDROID-27): la copia guardada al aceptar. */
    val technicianVehicle: Vehicle? = null,
    /** Insignia de datos verificados: el proveedor tiene su alta aprobada. */
    val technicianVerified: Boolean = false,
    /** Para reenviarla igual: la dirección guardada y las llaves de sus fotos. */
    val addressId: String? = null,
    val photoKeys: List<String> = emptyList(),
    val agreedPrice: String? = null,
    val acceptedAt: Instant? = null,
    val arrivedAt: Instant? = null,
    val completedAt: Instant? = null,
    /** Calle y número; la API la manda ya aceptada. */
    val street: String? = null,
    /** Cómo encontrar el domicilio («portón negro», «frente a la farmacia»). */
    val addressReference: String? = null,
    val dispatchesSent: Int = 0,
    val dispatchesRejected: Int = 0,
    /** Fijo al finalizar; antes se calcula con el acordado y los ajustes aprobados. */
    val totalAmount: String? = null,
    val adjustments: List<PriceAdjustment> = emptyList(),
    val paymentSummary: PaymentSummary? = null,
    val payments: List<Payment> = emptyList(),
    /** Quién la canceló: cliente, proveedor o sistema; y su motivo. */
    val canceledBy: String? = null,
    val canceledReason: String? = null,
) {
    /** El ajuste que espera la respuesta del cliente; la API permite uno a la vez. */
    val pendingAdjustment: PriceAdjustment?
        get() = adjustments.firstOrNull { it.status == AdjustmentStatus.Pending }

    /**
     * Cómo queda el total si el cliente acepta el ajuste que espera su respuesta (ANDROID-80); null si
     * no hay ninguno.
     */
    val adjustmentPreview: AdjustmentPreview?
        get() = pendingAdjustment?.let { adjustment ->
            val difference = MoneyRules.toCents(adjustment.amount)
            AdjustmentPreview(currentCents = totalCents, newCents = totalCents + difference, differenceCents = difference)
        }

    /** Precio del servicio sin ajustes: el acordado al aceptar o, si no, el de la sucursal. */
    val baseCents: Long get() = MoneyRules.toCents(agreedPrice ?: basePrice)

    /** Lo que se cobra: el total fijo o el acordado más los ajustes aprobados. */
    val totalCents: Long
        get() = totalAmount?.let(MoneyRules::toCents)
            ?: (baseCents + adjustments.filter { it.status.countsTowardTotal }.sumOf { MoneyRules.toCents(it.amount) })

    /**
     * Precio que se muestra en el resumen del servicio: el total con los ajustes aprobados
     * (DEF-AND-22). Null si la solicitud todavía no tiene ningún precio.
     */
    val summaryPriceCents: Long?
        get() = if (totalAmount == null && agreedPrice == null && basePrice == null) null else totalCents

    /** El pago que el cliente registró y el proveedor todavía no confirma. */
    val pendingPayment: Payment? get() = payments.lastOrNull { it.status == PaymentStatus.Pending }

    /** Lo que falta por pagar; sin resumen de la API, el total. */
    val balanceCents: Long get() = paymentSummary?.let { MoneyRules.toCents(it.balanceDue) } ?: totalCents

    /**
     * El proveedor ya dijo que no. Una normal va a un solo negocio: con un rechazo se acabó. Una
     * emergencia sigue abierta mientras quede algún técnico avisado sin responder.
     */
    val wasRejected: Boolean
        get() = status == RequestStatus.Pending && dispatchesRejected > 0 &&
            (!isEmergency || dispatchesRejected >= dispatchesSent)
}

/**
 * Las fechas llegan como ISO 8601 («2026-11-20T13:27:28.626Z»); algunas sin zona, que la API
 * guarda en UTC. Si no se puede leer queda en null.
 */
fun parseApiInstant(value: String?): Instant? {
    if (value.isNullOrBlank()) return null
    return runCatching { Instant.parse(value) }.getOrNull()
        ?: runCatching { LocalDateTime.parse(value).toInstant(ZoneOffset.UTC) }.getOrNull()
}

/** Lo que dura abierto el chat después de terminar el servicio, igual que en la API (API-72). */
val CHAT_AFTER_COMPLETION: java.time.Duration = java.time.Duration.ofHours(48)

/** ANDROID-61: terminado hace menos de 48 horas, todavía se pueden escribir. */
fun ServiceRequest.chatOpenAfterCompletion(now: Instant): Boolean =
    status == RequestStatus.Completed &&
        completedAt?.let { java.time.Duration.between(it, now) < CHAT_AFTER_COMPLETION } == true

/** El total de ahora, el que quedaría al aceptar un ajuste y la diferencia entre los dos. */
data class AdjustmentPreview(val currentCents: Long, val newCents: Long, val differenceCents: Long)
