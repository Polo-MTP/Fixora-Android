package com.fixora.app.feature.services.domain

import com.fixora.app.feature.servicerequest.domain.RequestStatus
import com.fixora.app.feature.servicerequest.domain.ServiceRequest
import java.time.Instant

/**
 * Las tres listas de la pestaña Servicios del técnico (ANDROID-45). Cada una manda a la API los
 * estados que junta (API-60).
 */
enum class ServiceGroup(val statuses: String) {
    /** Le llegaron y todavía no responde. */
    Pending("pendiente"),

    /** Aceptadas, agendadas, en camino o en el domicilio. */
    Active("aceptada,agendada,en_camino,llegado"),

    /** Ya terminaron: completadas, canceladas o vencidas. */
    History("completada,cancelada,expirada"),
}

data class ServicesPage(val items: List<ServiceRequest>, val page: Int, val totalPages: Int)

object ServiceRules {
    /**
     * Inmediata por responder: se abre en la alarma. Una cita pendiente no suena (ANDROID-66): se
     * abre en su detalle, donde también se aprueba o rechaza; las demás, en su seguimiento.
     */
    fun opensAlarm(request: ServiceRequest): Boolean =
        request.status == RequestStatus.Pending && request.scheduledAt == null

    /** Las pendientes que ya vencieron no se pueden responder aunque la API aún no las cierre. */
    fun stillPending(request: ServiceRequest, now: Instant): Boolean =
        request.status == RequestStatus.Pending && request.expiresAt?.isAfter(now) != false

    /**
     * Orden de En curso: primero lo que está pasando (en el domicilio, en camino), luego lo aceptado
     * y al final lo agendado, de la cita más próxima a la más lejana.
     */
    fun sortActive(items: List<ServiceRequest>): List<ServiceRequest> = items.sortedWith(
        compareBy<ServiceRequest> { activeRank(it.status) }
            .thenBy { it.scheduledAt ?: it.acceptedAt ?: it.createdAt ?: Instant.MAX },
    )

    private fun activeRank(status: RequestStatus) = when (status) {
        RequestStatus.Arrived -> 0
        RequestStatus.OnTheWay -> 1
        RequestStatus.Accepted -> 2
        RequestStatus.Scheduled -> 3
        else -> 4
    }

    /** La fecha que se muestra: la de la cita, la de cierre o la de llegada de la solicitud. */
    fun shownDate(request: ServiceRequest): Instant? =
        request.scheduledAt.takeIf { request.status == RequestStatus.Scheduled }
            ?: request.completedAt
            ?: request.scheduledAt
            ?: request.createdAt
}
