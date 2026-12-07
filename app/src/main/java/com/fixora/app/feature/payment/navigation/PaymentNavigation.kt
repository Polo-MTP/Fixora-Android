package com.fixora.app.feature.payment.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.fixora.app.feature.payment.ui.debts.DebtsScreen
import com.fixora.app.feature.payment.ui.history.PaymentHistoryScreen
import kotlinx.serialization.Serializable

/** Adeudos: lo que le deben al proveedor o lo que debe el cliente. */
@Serializable
data class DebtsRoute(val asProvider: Boolean)

fun NavGraphBuilder.debtsScreen(onBack: () -> Unit, onOpenRequest: (requestId: String) -> Unit) {
    composable<DebtsRoute> { entry ->
        DebtsScreen(asProvider = entry.toRoute<DebtsRoute>().asProvider, onBack = onBack, onOpenRequest = onOpenRequest)
    }
}

/** Historial de pagos: lo que pagó el cliente o lo que recibió el proveedor (ANDROID-28). */
@Serializable
data class PaymentHistoryRoute(val asProvider: Boolean)

fun NavGraphBuilder.paymentHistoryScreen(
    onBack: () -> Unit,
    onOpenRequest: (requestId: String) -> Unit,
    onOpenDebts: (asProvider: Boolean) -> Unit,
) {
    composable<PaymentHistoryRoute> { entry ->
        val asProvider = entry.toRoute<PaymentHistoryRoute>().asProvider
        PaymentHistoryScreen(
            asProvider = asProvider,
            onBack = onBack,
            onOpenRequest = onOpenRequest,
            onOpenDebts = { onOpenDebts(asProvider) },
        )
    }
}
