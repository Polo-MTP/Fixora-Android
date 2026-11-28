package com.fixora.app.feature.history.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.fixora.app.feature.history.ui.HistoryActions
import com.fixora.app.feature.history.ui.HistoryDetailScreen
import kotlinx.serialization.Serializable

/** Detalle de un servicio del historial del cliente (ANDROID-37). */
@Serializable
data class HistoryDetailRoute(val requestId: String)

fun NavGraphBuilder.historyDetailScreen(actions: HistoryActions) {
    composable<HistoryDetailRoute> { HistoryDetailScreen(actions = actions) }
}
