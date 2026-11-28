package com.fixora.app.feature.servicerequest.domain

import java.time.Instant

/** Una reseña que otro proveedor dejó del cliente. */
data class ClientReviewLine(val rating: Int, val comment: String?, val author: String, val createdAt: Instant?)

/** Lo que la API avisa del cliente al proveedor (API-42); no trae los motivos internos. */
data class ClientAlert(
    val hasMark: Boolean,
    val confirmedReports: Int,
    val reportsInReview: Int,
)

/** El aviso que ve el proveedor al recibir una solicitud (ANDROID-31). */
data class ClientWarning(
    val hasMark: Boolean,
    val confirmedReports: Int,
    val reportsInReview: Int,
    /** Promedio bajo con suficientes reseñas para que no sea casualidad; nulo si no aplica. */
    val lowRating: Double?,
    val reviewsCount: Int,
)

object ClientWarningRules {
    /** Por debajo de 3 estrellas se considera una calificación baja. */
    const val LOW_RATING = 3.0

    /** Con una sola reseña mala no se avisa: puede ser un mal día. */
    const val MIN_REVIEWS_FOR_LOW_RATING = 2

    /** El aviso para [request], o nulo si no hay nada que advertir. */
    fun warningFor(request: ServiceRequest): ClientWarning? {
        val alert = request.clientAlert
        val lowRating = request.clientRating.takeIf {
            request.clientReviewsCount >= MIN_REVIEWS_FOR_LOW_RATING && it > 0 && it < LOW_RATING
        }
        val hasAlert = alert != null && (alert.hasMark || alert.confirmedReports > 0 || alert.reportsInReview > 0)
        if (!hasAlert && lowRating == null) return null
        return ClientWarning(
            hasMark = alert?.hasMark == true,
            confirmedReports = alert?.confirmedReports ?: 0,
            reportsInReview = alert?.reportsInReview ?: 0,
            lowRating = lowRating,
            reviewsCount = request.clientReviewsCount,
        )
    }
}
