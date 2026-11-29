package com.fixora.app.feature.home.domain

import com.fixora.app.feature.history.domain.HistoryItem
import java.time.Instant

/** Un negocio al que el cliente ya le pidió servicio, para volver a pedirle (ANDROID-47). */
data class RecentBusiness(
    val branchId: String,
    val name: String,
    /** El último servicio que le pidió: con él se abre la ficha para pedir lo mismo. */
    val categoryId: String,
    val categoryName: String,
    val lastAt: Instant?,
    /** Cuántas veces aparece en lo que se revisó del historial. */
    val timesRequested: Int,
)

object RecentBusinessRules {
    const val MAX = 6

    /**
     * Del historial (lo más reciente primero) a los negocios sin repetir, en el orden de la última
     * vez que se les pidió. Las solicitudes que nadie tomó no tienen negocio y no cuentan.
     */
    fun from(items: List<HistoryItem>, max: Int = MAX): List<RecentBusiness> {
        val byBranch = items.filter { !it.branchId.isNullOrBlank() && !it.providerName.isNullOrBlank() }.groupBy { it.branchId!! }
        return byBranch.values
            .map { visits ->
                val last = visits.first()
                RecentBusiness(
                    branchId = last.branchId!!,
                    name = last.providerName!!,
                    categoryId = last.categoryId,
                    categoryName = last.categoryName,
                    lastAt = last.completedAt ?: last.scheduledAt ?: last.createdAt,
                    timesRequested = visits.size,
                )
            }
            .take(max)
    }
}
