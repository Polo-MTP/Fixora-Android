package com.fixora.app.feature.stats.domain

/** Estadísticas del proveedor en un periodo (API-44). */
data class ProviderStats(
    val received: Int,
    val accepted: Int,
    val completed: Int,
    /** Porcentaje con un decimal; nulo si no le llegó ninguna solicitud. */
    val acceptanceRate: Double?,
    val avgResponseSeconds: Int?,
    val periodRating: Double?,
    val overallRating: Double?,
    val overallReviews: Int,
)

/** Lo que muestra el inicio: el día de hoy y los últimos 30 días. */
data class ProviderDashboard(val today: ProviderStats, val last30Days: ProviderStats)

object StatsRules {
    /** «85.7 %» sin el «.0» de los enteros. */
    fun percent(value: Double): String =
        if (value % 1.0 == 0.0) "${value.toInt()} %" else "${"%.1f".format(java.util.Locale.US, value)} %"

    fun rating(value: Double): String = "%.1f".format(java.util.Locale.US, value)
}
