package com.fixora.app.feature.income.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.fixora.app.feature.income.ui.IncomeScreen
import kotlinx.serialization.Serializable

/** Registro de ingresos del dueño y el gerente (ANDROID-34). */
@Serializable
data object IncomeRoute

fun NavGraphBuilder.incomeScreen(onBack: () -> Unit, onOpenRequest: (requestId: String) -> Unit) {
    composable<IncomeRoute> { IncomeScreen(onBack = onBack, onOpenRequest = onOpenRequest) }
}
