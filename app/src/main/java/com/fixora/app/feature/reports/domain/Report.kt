package com.fixora.app.feature.reports.domain

import java.time.Instant

/** Estado de un reporte; los valores son los de la API (API-40). */
enum class ReportStatus(val apiValue: String) {
    Pending("pendiente"),
    InReview("en_revision"),
    Resolved("resuelto"),
    Rejected("rechazado"),
    ;

    val isOpen: Boolean get() = this == Pending || this == InReview

    companion object {
        fun from(value: String?): ReportStatus = entries.firstOrNull { it.apiValue == value } ?: Pending
    }
}

/** Un reporte en la lista: folio, estado y el principio de la descripción. */
data class ReportSummary(
    val id: String,
    val folio: String,
    val type: String,
    val category: String,
    val status: ReportStatus,
    val requestId: String?,
    val description: String,
    val createdAt: Instant?,
)

data class ReportList(val items: List<ReportSummary>, val total: Int)
