package com.fixora.app.feature.home.domain

/** Un negocio y uno de sus servicios recomendados cerca del cliente (API-47). */
data class Recommendation(
    val branchId: String,
    val branchName: String,
    val businessName: String,
    val distanceKm: Double,
    val ratingAvg: Double,
    val reviewsCount: Int,
    val categoryId: String,
    val categoryName: String,
    val iconKey: String?,
    val basePriceCents: Long,
    val openNow: Boolean,
    /** Hay técnicos de ese negocio en línea ahora. */
    val onlineNow: Boolean,
)

/** En qué va el servicio en curso, para el texto del banner (API-48). */
enum class ActivePhase(val apiValue: String) {
    Searching("buscando_tecnico"),
    Assigned("tecnico_asignado"),
    OnTheWay("tecnico_en_camino"),
    Arrived("tecnico_en_el_lugar"),
    ;

    companion object {
        fun from(value: String?): ActivePhase = entries.firstOrNull { it.apiValue == value } ?: Searching
    }
}

/** El servicio en curso del cliente para el banner del inicio. */
data class ActiveService(
    val requestId: String,
    val phase: ActivePhase,
    val isEmergency: Boolean,
    val categoryName: String,
    val technicianName: String?,
    val providerName: String?,
    /** Cuántos servicios en curso hay; el banner muestra el más avanzado. */
    val activeCount: Int,
)
