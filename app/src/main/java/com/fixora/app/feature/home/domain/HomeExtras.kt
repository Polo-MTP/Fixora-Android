package com.fixora.app.feature.home.domain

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
