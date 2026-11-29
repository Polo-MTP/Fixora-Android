package com.fixora.app.feature.employees.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.fixora.app.feature.employees.ui.EmployeesScreen
import kotlinx.serialization.Serializable

/** Gestión de empleados del dueño y el gerente (ANDROID-35). */
@Serializable
data object EmployeesRoute

fun NavGraphBuilder.employeesScreen(onBack: () -> Unit) {
    composable<EmployeesRoute> { EmployeesScreen(onBack = onBack) }
}
