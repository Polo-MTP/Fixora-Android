package com.fixora.app.feature.reports.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.fixora.app.feature.reports.ui.ReportDetailScreen
import com.fixora.app.feature.reports.ui.ReportProblemScreen
import com.fixora.app.feature.reports.ui.ReportsListScreen
import kotlinx.serialization.Serializable

/** Reportar un problema de un servicio; [completed] habilita garantía y reclamación (ANDROID-30). */
@Serializable
data class ReportProblemRoute(val requestId: String, val completed: Boolean)

/** Mis reportes. */
@Serializable
data object ReportsRoute

/** Detalle de un reporte con su bitácora; lo abre también su notificación. */
@Serializable
data class ReportDetailRoute(val reportId: String)

fun NavGraphBuilder.reportScreens(
    onBack: () -> Unit,
    onCreated: (reportId: String) -> Unit,
    onOpenReport: (reportId: String) -> Unit,
) {
    composable<ReportProblemRoute> { ReportProblemScreen(onBack = onBack, onCreated = onCreated) }
    composable<ReportsRoute> { ReportsListScreen(onBack = onBack, onOpen = onOpenReport) }
    composable<ReportDetailRoute> { ReportDetailScreen(onBack = onBack) }
}
