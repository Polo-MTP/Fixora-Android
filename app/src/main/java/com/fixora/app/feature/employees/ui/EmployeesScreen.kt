package com.fixora.app.feature.employees.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.fixora.app.R
import com.fixora.app.core.designsystem.component.FixoraPrimaryButton
import com.fixora.app.core.designsystem.theme.ErrorRed
import com.fixora.app.core.designsystem.theme.FixoraTheme
import com.fixora.app.core.designsystem.theme.Mist200
import com.fixora.app.core.designsystem.theme.Navy800
import com.fixora.app.core.designsystem.theme.Navy900
import com.fixora.app.core.designsystem.theme.Slate500
import com.fixora.app.core.designsystem.theme.SuccessGreen
import com.fixora.app.core.designsystem.theme.White
import com.fixora.app.core.session.Roles
import com.fixora.app.core.ui.message
import com.fixora.app.feature.account.ui.components.AccountScaffold
import com.fixora.app.feature.account.ui.components.FormErrorText
import com.fixora.app.feature.account.ui.components.LoadErrorNotice
import com.fixora.app.feature.auth.ui.components.AuthTextField
import com.fixora.app.feature.employees.domain.BranchOption
import com.fixora.app.feature.employees.domain.DraftField
import com.fixora.app.feature.employees.domain.Employee
import com.fixora.app.feature.employees.domain.EmployeeDraft
import com.fixora.app.feature.employees.domain.EmployeeManager
import com.fixora.app.feature.employees.domain.EmployeeRules
import com.fixora.app.feature.payment.ui.ChoiceChip
import com.fixora.app.feature.payment.ui.PaymentSheet

/** Gestión de empleados (ANDROID-35): quién atiende en la sucursal, altas, bajas y cambios. */
@Composable
fun EmployeesScreen(onBack: () -> Unit, viewModel: EmployeesViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsState()
    LifecycleResumeEffect(Unit) {
        viewModel.refresh()
        onPauseOrDispose { }
    }
    EmployeesContent(
        state = state,
        onBack = onBack,
        onRetry = viewModel::retry,
        onSelectBranch = viewModel::selectBranch,
        onAdd = viewModel::startAdd,
        onDeactivate = viewModel::askDeactivate,
        onMove = viewModel::startMove,
    )

    state.adding?.let { adding ->
        AddEmployeeSheet(
            state = adding,
            roles = state.manager?.creatableRoles.orEmpty(),
            branchName = state.selectedBranch?.name.orEmpty(),
            onDismiss = viewModel::dismissAdd,
            onSave = viewModel::add,
        )
    }
    state.confirmDeactivate?.let { employee ->
        AlertDialog(
            onDismissRequest = viewModel::cancelDeactivate,
            title = { Text(stringResource(R.string.employees_deactivate_title, employee.fullName)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.employees_deactivate_message))
                    state.actionError?.let { Text(it.message(), color = ErrorRed, style = MaterialTheme.typography.bodySmall) }
                }
            },
            confirmButton = {
                TextButton(onClick = viewModel::confirmDeactivate, enabled = !state.isWorking) {
                    Text(stringResource(R.string.employees_deactivate_confirm), color = ErrorRed)
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::cancelDeactivate, enabled = !state.isWorking) {
                    Text(stringResource(R.string.employees_cancel))
                }
            },
        )
    }
    state.moving?.let { employee ->
        MoveDialog(
            employee = employee,
            branches = state.branches.filterNot { it.id == state.selectedBranchId },
            isWorking = state.isWorking,
            error = state.actionError?.message(),
            onDismiss = viewModel::cancelMove,
            onMove = viewModel::move,
        )
    }
}

@Composable
private fun EmployeesContent(
    state: EmployeesUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onSelectBranch: (String) -> Unit,
    onAdd: () -> Unit,
    onDeactivate: (Employee) -> Unit,
    onMove: (Employee) -> Unit,
) {
    AccountScaffold(
        title = stringResource(R.string.employees_title),
        onBack = onBack,
        bottomBar = if (state.canAdd) {
            { FixoraPrimaryButton(text = stringResource(R.string.employees_add), onClick = onAdd) }
        } else {
            null
        },
    ) {
        val error = state.error
        when {
            state.isLoading -> CircularProgressIndicator(color = Navy800, strokeWidth = 2.dp, modifier = Modifier.size(24.dp))
            error != null -> LoadErrorNotice(error, onRetry = onRetry)
            state.branches.isEmpty() -> Text(stringResource(R.string.employees_no_branches), style = MaterialTheme.typography.bodyMedium, color = Slate500)
            else -> {
                if (state.branches.size > 1) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    ) {
                        state.branches.forEach { branch ->
                            BranchPill(branch.name, selected = branch.id == state.selectedBranchId, onClick = { onSelectBranch(branch.id) })
                        }
                    }
                } else {
                    Text(state.branches.first().name, style = MaterialTheme.typography.bodyMedium, color = Slate500)
                }
                state.notice?.let { Notice(noticeText(it)) }
                if (state.selectedBranch?.canAddEmployees == false) {
                    Text(stringResource(R.string.employees_independent), style = MaterialTheme.typography.bodySmall, color = Slate500)
                }
                val employeesError = state.employeesError
                when {
                    employeesError != null -> LoadErrorNotice(employeesError, onRetry = { state.selectedBranchId?.let(onSelectBranch) })
                    state.isLoadingEmployees && state.employees.isEmpty() ->
                        CircularProgressIndicator(color = Navy800, strokeWidth = 2.dp, modifier = Modifier.size(24.dp))
                    state.employees.isEmpty() ->
                        Text(stringResource(R.string.employees_empty), style = MaterialTheme.typography.bodyMedium, color = Slate500)
                    else -> {
                        val manager = state.manager
                        state.employees.forEach { employee ->
                            EmployeeCard(
                                employee = employee,
                                isYou = employee.userId == manager?.userId,
                                canDeactivate = manager?.canDeactivate(employee) == true,
                                canMove = manager?.canMove(employee, state.branches.size) == true,
                                onDeactivate = { onDeactivate(employee) },
                                onMove = { onMove(employee) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun noticeText(notice: EmployeeNotice): String = when (notice) {
    is EmployeeNotice.Added -> stringResource(R.string.employees_notice_added, notice.name)
    is EmployeeNotice.Removed -> stringResource(R.string.employees_notice_removed, notice.name)
    is EmployeeNotice.Moved -> stringResource(R.string.employees_notice_moved, notice.name, notice.branch)
}

@Composable
private fun Notice(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodyMedium,
        color = SuccessGreen,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(SuccessGreen.copy(alpha = 0.08f))
            .padding(horizontal = 14.dp, vertical = 12.dp),
    )
}

@Composable
private fun BranchPill(text: String, selected: Boolean, onClick: () -> Unit) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = if (selected) White else Navy900,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) Navy900 else White)
            .border(1.dp, if (selected) Navy900 else Mist200, RoundedCornerShape(50))
            .clickable(role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
    )
}

@Composable
private fun EmployeeCard(
    employee: Employee,
    isYou: Boolean,
    canDeactivate: Boolean,
    canMove: Boolean,
    onDeactivate: () -> Unit,
    onMove: () -> Unit,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(White)
            .border(1.dp, Mist200, RoundedCornerShape(16.dp))
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Navy900.copy(alpha = 0.08f)),
            ) {
                Text(initials(employee.fullName), style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = Navy900)
            }
            Column(Modifier.weight(1f)) {
                Text(
                    listOfNotNull(employee.fullName.ifBlank { employee.email }, stringResource(R.string.employees_you).takeIf { isYou }).joinToString(" · "),
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = Navy900,
                )
                Text(employee.email, style = MaterialTheme.typography.bodySmall, color = Slate500)
            }
            Text(
                roleLabel(employee.role),
                style = MaterialTheme.typography.labelMedium,
                color = Navy800,
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(Navy800.copy(alpha = 0.08f))
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            )
        }
        if (canMove || canDeactivate) {
            Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                if (canMove) TextButton(onClick = onMove) { Text(stringResource(R.string.employees_move), color = Navy800) }
                if (canDeactivate) TextButton(onClick = onDeactivate) { Text(stringResource(R.string.employees_deactivate), color = ErrorRed) }
            }
        }
    }
}

@Composable
private fun roleLabel(role: String): String = stringResource(
    when (role) {
        Roles.MANAGER -> R.string.employees_role_manager
        Roles.PROVIDER -> R.string.employees_role_owner
        else -> R.string.employees_role_employee
    },
)

private fun initials(name: String): String =
    name.split(" ").filter { it.isNotBlank() }.take(2).joinToString("") { it.first().uppercase() }.ifEmpty { "?" }

@Composable
private fun MoveDialog(
    employee: Employee,
    branches: List<BranchOption>,
    isWorking: Boolean,
    error: String?,
    onDismiss: () -> Unit,
    onMove: (String) -> Unit,
) {
    var selected by rememberSaveable { mutableStateOf(branches.firstOrNull()?.id) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.employees_move_title, employee.fullName)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                branches.forEach { branch ->
                    ChoiceChip(text = branch.name, selected = branch.id == selected, onClick = { selected = branch.id })
                }
                Text(stringResource(R.string.employees_move_hint), style = MaterialTheme.typography.bodySmall, color = Slate500)
                error?.let { Text(it, color = ErrorRed, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            TextButton(onClick = { selected?.let(onMove) }, enabled = !isWorking && selected != null) {
                Text(stringResource(R.string.employees_move_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isWorking) { Text(stringResource(R.string.employees_cancel)) }
        },
    )
}

@Composable
private fun AddEmployeeSheet(
    state: AddEmployeeState,
    roles: List<String>,
    branchName: String,
    onDismiss: () -> Unit,
    onSave: (EmployeeDraft) -> Unit,
) {
    var name by rememberSaveable { mutableStateOf("") }
    var lastnameP by rememberSaveable { mutableStateOf("") }
    var lastnameM by rememberSaveable { mutableStateOf("") }
    var phone by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var role by rememberSaveable { mutableStateOf(roles.firstOrNull() ?: Roles.EMPLOYEE) }
    val problems = state.problems

    PaymentSheet(onDismiss = { if (!state.isSaving) onDismiss() }) {
        Text(stringResource(R.string.employees_add_title), style = MaterialTheme.typography.titleLarge, color = Navy900)
        Text(stringResource(R.string.employees_add_hint, branchName), style = MaterialTheme.typography.bodyMedium, color = Slate500)
        if (roles.size > 1) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                roles.forEach { option ->
                    ChoiceChip(roleLabel(option), selected = option == role, onClick = { role = option }, modifier = Modifier.weight(1f))
                }
            }
        }
        AuthTextField(
            value = name,
            onValueChange = { name = it.take(100) },
            label = stringResource(R.string.employees_field_name),
            placeholder = "Juan",
            error = stringResource(R.string.employees_error_required).takeIf { DraftField.Name in problems },
        )
        AuthTextField(
            value = lastnameP,
            onValueChange = { lastnameP = it.take(100) },
            label = stringResource(R.string.employees_field_lastname_p),
            placeholder = "Pérez",
            error = stringResource(R.string.employees_error_required).takeIf { DraftField.LastnameP in problems },
        )
        AuthTextField(
            value = lastnameM,
            onValueChange = { lastnameM = it.take(100) },
            label = stringResource(R.string.employees_field_lastname_m),
            placeholder = "López",
        )
        AuthTextField(
            value = phone,
            onValueChange = { phone = it.filter(Char::isDigit).take(10) },
            label = stringResource(R.string.employees_field_phone),
            placeholder = "8711234567",
            keyboardType = KeyboardType.Phone,
            error = stringResource(R.string.employees_error_phone).takeIf { DraftField.Phone in problems },
        )
        AuthTextField(
            value = email,
            onValueChange = { email = it.trim().take(255) },
            label = stringResource(R.string.employees_field_email),
            placeholder = "juan@correo.com",
            keyboardType = KeyboardType.Email,
            error = stringResource(R.string.employees_error_email).takeIf { DraftField.Email in problems },
        )
        AuthTextField(
            value = password,
            onValueChange = { password = it.take(72) },
            label = stringResource(R.string.employees_field_password),
            placeholder = stringResource(R.string.employees_field_password_placeholder, EmployeeRules.MIN_PASSWORD),
            isPassword = true,
            error = stringResource(R.string.employees_error_password, EmployeeRules.MIN_PASSWORD).takeIf { DraftField.Password in problems },
        )
        state.error?.let { FormErrorText(it.message()) }
        FixoraPrimaryButton(
            text = stringResource(R.string.employees_add_save),
            loading = state.isSaving,
            onClick = { onSave(EmployeeDraft(name, lastnameP, lastnameM, phone, email, password, role)) },
        )
    }
}

@Preview(widthDp = 390, heightDp = 844)
@Composable
private fun EmployeesPreview() {
    FixoraTheme {
        EmployeesContent(
            state = EmployeesUiState(
                isLoading = false,
                manager = EmployeeManager("1", Roles.PROVIDER),
                branches = listOf(BranchOption("2", "Matriz"), BranchOption("3", "Norte")),
                selectedBranchId = "2",
                employees = listOf(
                    Employee("1", "1", "2", "dueno@fixora.test", "Misael", "Torres", Roles.PROVIDER),
                    Employee("4", "7", "2", "juan@fixora.test", "Juan", "Pérez", Roles.EMPLOYEE),
                    Employee("5", "8", "2", "ana@fixora.test", "Ana", "López", Roles.MANAGER),
                ),
                notice = EmployeeNotice.Added("Juan Pérez"),
            ),
            onBack = {}, onRetry = {}, onSelectBranch = {}, onAdd = {}, onDeactivate = {}, onMove = {},
        )
    }
}

/** Entrada a Empleados en Mi negocio; solo la ven el dueño y el gerente. */
@Composable
fun EmployeesEntry(onOpen: () -> Unit, modifier: Modifier = Modifier, viewModel: EmployeesAccessViewModel = hiltViewModel()) {
    val canSee by viewModel.canSee.collectAsState()
    if (!canSee) return
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(White)
            .border(1.dp, Mist200, RoundedCornerShape(16.dp))
            .clickable(role = Role.Button, onClick = onOpen)
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Icon(painterResource(R.drawable.ic_nav_account), contentDescription = null, tint = Navy900, modifier = Modifier.size(22.dp))
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.employees_title), style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = Navy900)
            Text(stringResource(R.string.employees_entry_subtitle), style = MaterialTheme.typography.bodySmall, color = Slate500)
        }
        Icon(painterResource(R.drawable.ic_chevron_right), contentDescription = null, tint = Slate500, modifier = Modifier.size(20.dp))
    }
}
