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

data class ReportList(val items: List<ReportSummary>, val total: Int, val page: Int = 1, val totalPages: Int = 1)

/** Qué se pide: un reporte, una garantía o una reclamación (API-40). */
enum class ReportType(val apiValue: String) {
    Report("reporte"),
    Warranty("garantia"),
    Claim("reclamacion"),
    ;

    companion object {
        fun from(value: String?): ReportType = entries.firstOrNull { it.apiValue == value } ?: Report
    }
}

/** De qué se trata; los valores son los de la API. */
enum class ReportCategory(val apiValue: String) {
    Incomplete("servicio_incompleto"),
    Overcharge("cobro_indebido"),
    Damage("danos"),
    Misconduct("conducta_inapropiada"),
    Other("otro"),
    ;

    companion object {
        fun from(value: String?): ReportCategory = entries.firstOrNull { it.apiValue == value } ?: Other
    }
}

/** Una evidencia del reporte: el enlace firmado vence en unas horas, se pide al abrirlo. */
data class ReportEvidence(val id: String, val mimeType: String, val url: String?)

/** Una línea de la bitácora: un comentario o un cambio de estado. */
data class ReportEvent(
    val id: String,
    val type: String,
    val authorName: String,
    val isStaff: Boolean,
    val body: String,
    val toStatus: ReportStatus?,
    val createdAt: Instant?,
) {
    val isComment: Boolean get() = type == "comentario"
}

data class ReportDetail(
    val id: String,
    val folio: String,
    val type: ReportType,
    val category: ReportCategory,
    val status: ReportStatus,
    val description: String,
    val requestId: String?,
    val resolutionNote: String?,
    val evidence: List<ReportEvidence>,
    val events: List<ReportEvent>,
    val createdAt: Instant?,
) {
    /** Quien reportó ya no puede comentar un caso cerrado. */
    val canComment: Boolean get() = status.isOpen
}

/** Lo que se escribe al reportar un problema. */
data class ReportDraft(
    val requestId: String,
    val type: ReportType,
    val category: ReportCategory,
    val description: String,
)

object ReportRules {
    const val MIN_DESCRIPTION = 10
    const val MAX_DESCRIPTION = 2000
    const val MAX_COMMENT = 2000
    const val MAX_EVIDENCE = 5

    /**
     * Qué se puede pedir: un reporte siempre; garantía y reclamación solo con el servicio terminado,
     * y la garantía solo la pide el cliente (las mismas reglas que la API).
     */
    fun allowedTypes(isClient: Boolean, completed: Boolean): List<ReportType> = buildList {
        add(ReportType.Report)
        if (completed && isClient) add(ReportType.Warranty)
        if (completed) add(ReportType.Claim)
    }

    fun descriptionValid(text: String): Boolean = text.trim().length in MIN_DESCRIPTION..MAX_DESCRIPTION
}
