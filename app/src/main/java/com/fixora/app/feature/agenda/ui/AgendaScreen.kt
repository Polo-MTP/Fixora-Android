package com.fixora.app.feature.agenda.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.fixora.app.R
import com.fixora.app.core.designsystem.component.FixoraPrimaryButton
import com.fixora.app.core.designsystem.component.FixoraTextLink
import com.fixora.app.core.designsystem.theme.ErrorRed
import com.fixora.app.core.designsystem.theme.FixoraTheme
import com.fixora.app.core.designsystem.theme.Mist200
import com.fixora.app.core.designsystem.theme.Navy800
import com.fixora.app.core.designsystem.theme.Navy900
import com.fixora.app.core.designsystem.theme.Orange500
import com.fixora.app.core.designsystem.theme.Slate500
import com.fixora.app.core.designsystem.theme.White
import com.fixora.app.core.ui.message
import com.fixora.app.feature.account.ui.components.AccountScaffold
import com.fixora.app.feature.account.ui.components.LoadErrorNotice
import com.fixora.app.feature.agenda.domain.Agenda
import com.fixora.app.feature.agenda.domain.AgendaDay
import com.fixora.app.feature.agenda.domain.AgendaEmployee
import com.fixora.app.feature.agenda.domain.AgendaRules
import com.fixora.app.feature.agenda.domain.AgendaView
import com.fixora.app.feature.agenda.domain.Appointment
import com.fixora.app.feature.agenda.domain.BlockReason
import com.fixora.app.feature.agenda.domain.OpeningHours
import com.fixora.app.feature.agenda.domain.ScheduleBlock
import com.fixora.app.feature.servicerequest.domain.RequestStatus
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

/**
 * Agenda del proveedor (ANDROID-33): las citas y los bloqueos de horario por día o por semana, con
 * el horario de la sucursal. Tocar una cita abre la solicitud; las pendientes, para responderla.
 */
@Composable
fun AgendaScreen(
    onBack: () -> Unit,
    onOpenRequest: (requestId: String, needsResponse: Boolean) -> Unit,
    viewModel: AgendaViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsState()
    LifecycleResumeEffect(Unit) {
        viewModel.refresh()
        onPauseOrDispose { }
    }
    AgendaContent(
        state = state,
        onBack = onBack,
        onRetry = viewModel::retry,
        onSelectView = viewModel::selectView,
        onPrevious = viewModel::previous,
        onNext = viewModel::next,
        onToday = viewModel::goToToday,
        onOpenRequest = onOpenRequest,
        onNewBlock = { viewModel.startNewBlock() },
        onEditBlock = viewModel::startEditBlock,
        onDeleteBlock = viewModel::askDelete,
    )

    val zone = state.agenda?.zone ?: ZoneId.systemDefault()
    state.editor?.let { editor ->
        BlockSheet(
            isNew = editor.blockId == null,
            initial = editor.initial,
            previousReason = editor.previousReason,
            zone = zone,
            now = Instant.now(),
            isSaving = editor.isSaving,
            error = editor.error,
            onDismiss = viewModel::dismissEditor,
            onSave = viewModel::saveBlock,
        )
    }
    state.confirmDelete?.let { block ->
        AlertDialog(
            onDismissRequest = viewModel::cancelDelete,
            title = { Text(stringResource(R.string.agenda_delete_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.agenda_delete_message, AgendaFormats.range(block.startsAt, block.endsAt, zone)))
                    state.deleteError?.let { Text(it.message(), color = ErrorRed, style = MaterialTheme.typography.bodySmall) }
                }
            },
            confirmButton = {
                TextButton(onClick = viewModel::confirmDelete, enabled = state.deletingId == null) {
                    Text(stringResource(R.string.agenda_delete_confirm), color = ErrorRed)
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::cancelDelete, enabled = state.deletingId == null) {
                    Text(stringResource(R.string.agenda_delete_cancel))
                }
            },
        )
    }
}

@Composable
private fun AgendaContent(
    state: AgendaUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onSelectView: (AgendaView) -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onToday: () -> Unit,
    onOpenRequest: (String, Boolean) -> Unit,
    onNewBlock: () -> Unit,
    onEditBlock: (ScheduleBlock) -> Unit,
    onDeleteBlock: (ScheduleBlock) -> Unit,
) {
    AccountScaffold(
        title = stringResource(R.string.agenda_title),
        onBack = onBack,
        bottomBar = {
            // Sin agenda (por ejemplo, una cuenta que no atiende servicios) no hay a quién bloquear.
            if (state.agenda != null) {
                FixoraPrimaryButton(text = stringResource(R.string.agenda_block_new), onClick = onNewBlock)
            }
        },
    ) {
        ViewSelector(selected = state.view, onSelect = onSelectView)
        PeriodNavigator(state = state, onPrevious = onPrevious, onNext = onNext, onToday = onToday)

        val agenda = state.agenda
        val error = state.loadError
        when {
            error != null -> LoadErrorNotice(error, onRetry = onRetry)
            agenda == null || state.isLoading -> Box(Modifier.fillMaxWidth().padding(vertical = 24.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Navy800, strokeWidth = 2.dp, modifier = Modifier.size(24.dp))
            }
            else -> {
                Text(
                    stringResource(
                        if (agenda.employees.size > 1) R.string.agenda_whole_branch else R.string.agenda_branch,
                        agenda.branchName,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = Slate500,
                )
                agenda.days.forEach { day ->
                    DaySection(
                        day = day,
                        agenda = agenda,
                        isToday = day.date == state.today,
                        showDate = state.view == AgendaView.Week,
                        onOpenRequest = onOpenRequest,
                        onEditBlock = onEditBlock,
                        onDeleteBlock = onDeleteBlock,
                    )
                }
            }
        }
    }
}

@Composable
private fun ViewSelector(selected: AgendaView, onSelect: (AgendaView) -> Unit) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(White)
            .border(1.dp, Mist200, RoundedCornerShape(16.dp))
            .padding(4.dp),
    ) {
        AgendaView.entries.forEach { view ->
            val isSelected = view == selected
            Text(
                text = stringResource(if (view == AgendaView.Day) R.string.agenda_view_day else R.string.agenda_view_week),
                style = MaterialTheme.typography.labelLarge,
                color = if (isSelected) White else Navy900,
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (isSelected) Navy900 else Color.Transparent)
                    .clickable(role = Role.Tab, onClick = { onSelect(view) })
                    .padding(vertical = 10.dp),
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun PeriodNavigator(state: AgendaUiState, onPrevious: () -> Unit, onNext: () -> Unit, onToday: () -> Unit) {
    val isDay = state.view == AgendaView.Day
    val to = state.from.plusDays(state.view.days - 1L)
    val showsToday = state.today in state.from..to
    val label = when {
        isDay && state.from == state.today -> stringResource(R.string.agenda_today_label, AgendaFormats.longDate(state.from))
        isDay -> AgendaFormats.longDate(state.from).replaceFirstChar { it.uppercase() }
        else -> AgendaFormats.weekRange(state.from, to)
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ArrowButton(
            icon = R.drawable.ic_chevron_left,
            description = stringResource(if (isDay) R.string.agenda_previous_day else R.string.agenda_previous_week),
            onClick = onPrevious,
        )
        Text(
            label,
            style = MaterialTheme.typography.titleMedium,
            color = Navy900,
            modifier = Modifier.weight(1f),
            textAlign = TextAlign.Center,
        )
        ArrowButton(
            icon = R.drawable.ic_chevron_right,
            description = stringResource(if (isDay) R.string.agenda_next_day else R.string.agenda_next_week),
            onClick = onNext,
        )
    }
    if (!showsToday) {
        FixoraTextLink(text = stringResource(R.string.agenda_today), onClick = onToday)
    }
}

@Composable
private fun ArrowButton(icon: Int, description: String, onClick: () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(White)
            .border(1.dp, Mist200, CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
    ) {
        Icon(painterResource(icon), contentDescription = null, tint = Navy900, modifier = Modifier.size(22.dp))
    }
}

@Composable
private fun DaySection(
    day: AgendaDay,
    agenda: Agenda,
    isToday: Boolean,
    showDate: Boolean,
    onOpenRequest: (String, Boolean) -> Unit,
    onEditBlock: (ScheduleBlock) -> Unit,
    onDeleteBlock: (ScheduleBlock) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (showDate) {
                Text(
                    AgendaFormats.shortDay(day.date).replaceFirstChar { it.uppercase() },
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (isToday) Orange500 else Navy900,
                )
            }
            Text(
                hoursText(day.hours),
                style = MaterialTheme.typography.bodySmall,
                color = Slate500,
            )
        }
        val entries = AgendaRules.timeline(day)
        if (entries.isEmpty()) {
            Text(stringResource(R.string.agenda_day_empty), style = MaterialTheme.typography.bodyMedium, color = Slate500)
        }
        entries.forEach { entry ->
            when (entry) {
                is Appointment -> AppointmentCard(
                    appointment = entry,
                    zone = agenda.zone,
                    employee = employeeName(agenda.employees, entry.employeeId),
                    // Una cita nunca abre la alarma: se aprueba desde su detalle (ANDROID-66).
                    onClick = { onOpenRequest(entry.requestId, false) },
                )
                is ScheduleBlock -> BlockCard(
                    block = entry,
                    zone = agenda.zone,
                    employee = employeeName(agenda.employees, entry.employeeId),
                    onEdit = { onEditBlock(entry) },
                    onDelete = { onDeleteBlock(entry) },
                )
            }
        }
    }
}

/** El nombre del técnico solo hace falta cuando se ve toda la sucursal. */
private fun employeeName(employees: List<AgendaEmployee>, id: String?): String? =
    if (employees.size > 1) employees.firstOrNull { it.id == id }?.name?.takeIf { it.isNotBlank() } else null

@Composable
private fun hoursText(hours: List<OpeningHours>): String =
    if (hours.isEmpty()) {
        stringResource(R.string.agenda_closed)
    } else {
        stringResource(R.string.agenda_open_hours, hours.joinToString(", ") { "${AgendaFormats.time(it.opens)}–${AgendaFormats.time(it.closes)}" })
    }

@Composable
private fun AppointmentCard(appointment: Appointment, zone: ZoneId, employee: String?, onClick: () -> Unit) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(White)
            .border(1.dp, if (appointment.needsResponse) Orange500.copy(alpha = 0.5f) else Mist200, RoundedCornerShape(16.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(14.dp),
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                AgendaFormats.range(appointment.startsAt, appointment.endsAt, zone),
                style = MaterialTheme.typography.labelLarge,
                color = Slate500,
            )
            Text(
                appointment.category,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = Navy900,
            )
            Text(
                listOfNotNull(appointment.clientName.takeIf { it.isNotBlank() }, appointment.zone, employee).joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = Slate500,
            )
        }
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            StatusPill(appointment)
            Icon(painterResource(R.drawable.ic_chevron_right), contentDescription = null, tint = Slate500, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun StatusPill(appointment: Appointment) {
    val (text, color) = if (appointment.needsResponse) {
        stringResource(R.string.agenda_needs_response) to Orange500
    } else {
        stringResource(statusLabel(RequestStatus.from(appointment.status))) to Navy800
    }
    Text(
        text,
        style = MaterialTheme.typography.labelMedium,
        color = color,
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(color.copy(alpha = 0.1f))
            .padding(horizontal = 8.dp, vertical = 4.dp),
    )
}

private fun statusLabel(status: RequestStatus): Int = when (status) {
    RequestStatus.Pending -> R.string.request_status_pending
    RequestStatus.Accepted -> R.string.request_status_accepted
    RequestStatus.Scheduled -> R.string.request_status_scheduled
    RequestStatus.OnTheWay -> R.string.request_status_on_the_way
    RequestStatus.Arrived -> R.string.request_status_arrived
    RequestStatus.Completed -> R.string.request_status_completed
    RequestStatus.Canceled -> R.string.request_status_canceled
    RequestStatus.Expired -> R.string.request_status_expired
    RequestStatus.Unknown -> R.string.request_status_unknown
}

@Composable
private fun BlockCard(block: ScheduleBlock, zone: ZoneId, employee: String?, onEdit: () -> Unit, onDelete: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Mist200.copy(alpha = 0.45f))
            .padding(14.dp),
    ) {
        Icon(painterResource(R.drawable.ic_lock), contentDescription = null, tint = Slate500, modifier = Modifier.size(20.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                AgendaFormats.range(block.startsAt, block.endsAt, zone),
                style = MaterialTheme.typography.labelLarge,
                color = Slate500,
            )
            Text(
                listOfNotNull(block.note ?: blockReasonLabel(block.reason), employee).joinToString(" · "),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = Navy900,
            )
        }
        TextButton(onClick = onEdit) { Text(stringResource(R.string.agenda_block_edit), color = Navy800) }
        TextButton(onClick = onDelete) { Text(stringResource(R.string.agenda_block_delete), color = ErrorRed) }
    }
}

/** Entrada a la agenda desde el inicio del proveedor. */
@Composable
fun AgendaHomeCard(onOpen: () -> Unit, modifier: Modifier = Modifier) {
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
        Icon(painterResource(R.drawable.ic_calendar), contentDescription = null, tint = Navy900, modifier = Modifier.size(22.dp))
        Column(Modifier.weight(1f)) {
            Text(
                stringResource(R.string.agenda_home_title),
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = Navy900,
            )
            Text(stringResource(R.string.agenda_home_subtitle), style = MaterialTheme.typography.bodySmall, color = Slate500)
        }
        Icon(painterResource(R.drawable.ic_chevron_right), contentDescription = null, tint = Slate500, modifier = Modifier.size(20.dp))
    }
}

private val PreviewZone: ZoneId = ZoneId.of("America/Monterrey")

@Preview(widthDp = 390, heightDp = 900)
@Composable
private fun AgendaWeekPreview() {
    val today = LocalDate.of(2026, 12, 1)
    val at = { d: LocalDate, h: Int -> d.atTime(LocalTime.of(h, 0)).atZone(PreviewZone).toInstant() }
    val days = (0L..2L).map { offset ->
        val date = today.plusDays(offset)
        AgendaDay(
            date = date,
            hours = if (offset == 2L) emptyList() else listOf(OpeningHours(LocalTime.of(9, 0), LocalTime.of(18, 0))),
            appointments = if (offset == 0L) {
                listOf(
                    Appointment("170", "pendiente", true, at(date, 10), at(date, 11), "4", "Plomería", "Ana López", "Centro, Torreón"),
                    Appointment("171", "agendada", false, at(date, 16), at(date, 17), "4", "Electricidad", "Luis Pérez", "Las Rosas, Gómez Palacio"),
                )
            } else {
                emptyList()
            },
            blocks = if (offset == 1L) listOf(ScheduleBlock("9", "4", at(date, 13), at(date, 15), BlockReason.Personal)) else emptyList(),
        )
    }
    FixoraTheme {
        AgendaContent(
            state = AgendaUiState(
                view = AgendaView.Week,
                from = today,
                today = today,
                isLoading = false,
                agenda = Agenda("Plomería Prueba", PreviewZone, listOf(AgendaEmployee("4", "Juan")), days),
            ),
            onBack = {}, onRetry = {}, onSelectView = {}, onPrevious = {}, onNext = {}, onToday = {},
            onOpenRequest = { _, _ -> }, onNewBlock = {}, onEditBlock = {}, onDeleteBlock = {},
        )
    }
}
