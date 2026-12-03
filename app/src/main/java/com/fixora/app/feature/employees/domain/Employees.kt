package com.fixora.app.feature.employees.domain

import com.fixora.app.core.session.Roles

/** Un empleado activo de una sucursal (API-19). */
data class Employee(
    val id: String,
    val userId: String,
    val branchId: String,
    val email: String,
    val name: String,
    val lastnameP: String,
    /** «gerente», «empleado» o «proveedor» (la cuenta del dueño que también atiende). */
    val role: String,
) {
    val fullName: String get() = listOf(name, lastnameP).filter { it.isNotBlank() }.joinToString(" ")
}

/** [canAddEmployees] es falso en el negocio de un proveedor independiente (API-64). */
data class BranchOption(val id: String, val name: String, val canAddEmployees: Boolean = true)

/** Lo que se escribe para dar de alta a un empleado. */
data class EmployeeDraft(
    val name: String,
    val lastnameP: String,
    val lastnameM: String,
    val phone: String,
    val email: String,
    val password: String,
    val role: String,
)

/** Quién administra y qué puede hacer con cada empleado; las mismas reglas que la API (API-59). */
data class EmployeeManager(val userId: String, val role: String) {
    val isOwner: Boolean get() = role == Roles.PROVIDER
    val isManager: Boolean get() = role == Roles.MANAGER

    /** Roles que puede dar de alta: el dueño, gerentes y técnicos; el gerente, solo técnicos. */
    val creatableRoles: List<String> get() = if (isOwner) listOf(Roles.EMPLOYEE, Roles.MANAGER) else listOf(Roles.EMPLOYEE)

    fun canDeactivate(employee: Employee): Boolean = when {
        employee.userId == userId -> false
        employee.role == Roles.PROVIDER -> false
        isOwner -> true
        isManager -> employee.role == Roles.EMPLOYEE
        else -> false
    }

    fun canMove(employee: Employee, branches: Int): Boolean =
        isOwner && branches > 1 && employee.userId != userId && employee.role != Roles.PROVIDER
}

enum class DraftField { Name, LastnameP, Phone, Email, Password }

object EmployeeRules {
    const val MIN_PASSWORD = 8
    private val EmailPattern = Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")

    /** Los campos que la API rechazaría, para marcarlos antes de mandar. */
    fun problems(draft: EmployeeDraft): Set<DraftField> = buildSet {
        if (draft.name.isBlank()) add(DraftField.Name)
        if (draft.lastnameP.isBlank()) add(DraftField.LastnameP)
        if (draft.phone.isNotBlank() && !Regex("^\\d{10}$").matches(draft.phone.trim())) add(DraftField.Phone)
        if (!EmailPattern.matches(draft.email.trim())) add(DraftField.Email)
        if (draft.password.length < MIN_PASSWORD || draft.password.toByteArray().size > 72) add(DraftField.Password)
    }

    /** Quién ve la entrada a Empleados: el dueño y el gerente. */
    fun canManage(role: String?): Boolean = when (role?.trim()?.lowercase()) {
        Roles.PROVIDER, Roles.MANAGER -> true
        else -> false
    }
}
