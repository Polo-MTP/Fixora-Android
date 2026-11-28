package com.fixora.app.feature.agenda.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.fixora.app.feature.agenda.ui.AgendaScreen
import kotlinx.serialization.Serializable

/** Agenda del proveedor: citas y bloqueos de horario (ANDROID-33). */
@Serializable
data object AgendaRoute

fun NavGraphBuilder.agendaScreen(onBack: () -> Unit, onOpenRequest: (requestId: String, needsResponse: Boolean) -> Unit) {
    composable<AgendaRoute> { AgendaScreen(onBack = onBack, onOpenRequest = onOpenRequest) }
}
