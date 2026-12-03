package com.fixora.app.feature.agenda.ui

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.fixora.app.R
import com.fixora.app.core.designsystem.component.FixoraPrimaryButton
import com.fixora.app.core.designsystem.theme.ErrorRed
import com.fixora.app.core.designsystem.theme.Mist200
import com.fixora.app.core.designsystem.theme.Navy900
import com.fixora.app.core.designsystem.theme.Slate500
import com.fixora.app.core.network.ApiError
import com.fixora.app.core.ui.message
import com.fixora.app.feature.agenda.domain.AgendaRules
import com.fixora.app.feature.agenda.domain.BlockDraft
import com.fixora.app.feature.agenda.domain.BlockReason
import com.fixora.app.feature.auth.ui.components.AuthTextField
import com.fixora.app.feature.payment.ui.PaymentSheet
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset

/** Qué campo de fecha u hora se está eligiendo en la hoja. */
private enum class Picking { StartDate, StartTime, EndDate, EndTime }

/**
 * Bloquear un horario o editar un bloqueo (ANDROID-33): motivo y desde / hasta, en la hora de la
 * sucursal. Revisa lo mismo que la API antes de mandar; los choques con citas los dice la API.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BlockSheet(
    isNew: Boolean,
    initial: BlockDraft,
    previousReason: BlockReason?,
    zone: ZoneId,
    now: Instant,
    isSaving: Boolean,
    error: ApiError?,
    onDismiss: () -> Unit,
    onSave: (BlockDraft) -> Unit,
) {
    val previousLabel = previousReason?.let { blockReasonLabel(it) }
    var note by rememberSaveable { mutableStateOf(initial.note.ifBlank { previousLabel.orEmpty() }) }
    var start by rememberSaveable { mutableStateOf(initial.start) }
    var end by rememberSaveable { mutableStateOf(initial.end) }
    var picking by rememberSaveable { mutableStateOf<Picking?>(null) }
    var showErrors by rememberSaveable { mutableStateOf(false) }

    val draft = BlockDraft(note, start, end)
    val problem = AgendaRules.validate(draft, zone, now)

    PaymentSheet(onDismiss = { if (!isSaving) onDismiss() }) {
        Text(
            stringResource(if (isNew) R.string.agenda_block_sheet_new else R.string.agenda_block_sheet_edit),
            style = MaterialTheme.typography.titleLarge,
            color = Navy900,
        )
        Text(stringResource(R.string.agenda_block_sheet_hint), style = MaterialTheme.typography.bodyMedium, color = Slate500)

        // ANDROID-55: el motivo lo escribe el técnico con sus palabras.
        AuthTextField(
            value = note,
            onValueChange = { note = it.take(AgendaRules.MAX_NOTE) },
            label = stringResource(R.string.agenda_block_reason),
            placeholder = stringResource(R.string.agenda_block_reason_placeholder),
            error = stringResource(R.string.agenda_block_error_note).takeIf { showErrors && note.isBlank() },
        )

        DateTimeRow(
            label = stringResource(R.string.agenda_block_starts),
            value = start,
            onPickDate = { picking = Picking.StartDate },
            onPickTime = { picking = Picking.StartTime },
        )
        DateTimeRow(
            label = stringResource(R.string.agenda_block_ends),
            value = end,
            onPickDate = { picking = Picking.EndDate },
            onPickTime = { picking = Picking.EndTime },
        )

        // Sin motivo el aviso ya sale bajo el campo.
        val localError = problem?.takeIf { showErrors && it != AgendaRules.DraftProblem.NoteMissing }?.let { problemText(it) }
        (localError ?: error?.message())?.let {
            Text(it, style = MaterialTheme.typography.bodySmall, color = ErrorRed)
        }
        FixoraPrimaryButton(
            text = stringResource(R.string.agenda_block_save),
            loading = isSaving,
            onClick = {
                showErrors = true
                if (problem == null) onSave(draft)
            },
        )
    }

    when (picking) {
        Picking.StartDate -> BlockDatePicker(start.toLocalDate(), onDismiss = { picking = null }) { date ->
            AgendaRules.moveStart(draft, date.atTime(start.toLocalTime())).let { start = it.start; end = it.end }
            picking = null
        }
        Picking.EndDate -> BlockDatePicker(end.toLocalDate(), onDismiss = { picking = null }) { date ->
            end = date.atTime(end.toLocalTime())
            picking = null
        }
        Picking.StartTime -> BlockTimePicker(start.toLocalTime(), onDismiss = { picking = null }) { time ->
            AgendaRules.moveStart(draft, start.toLocalDate().atTime(time)).let { start = it.start; end = it.end }
            picking = null
        }
        Picking.EndTime -> BlockTimePicker(end.toLocalTime(), onDismiss = { picking = null }) { time ->
            end = end.toLocalDate().atTime(time)
            picking = null
        }
        null -> Unit
    }
}

@Composable
private fun DateTimeRow(label: String, value: LocalDateTime, onPickDate: () -> Unit, onPickTime: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = Navy900)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PickerField(text = AgendaFormats.longDate(value.toLocalDate()), onClick = onPickDate, modifier = Modifier.weight(1.6f))
            PickerField(text = AgendaFormats.time(value.toLocalTime()), onClick = onPickTime, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun PickerField(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyLarge,
        color = Navy900,
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .border(1.dp, Mist200, RoundedCornerShape(14.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp)
            .fillMaxWidth(),
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BlockDatePicker(initial: LocalDate, onDismiss: () -> Unit, onConfirm: (LocalDate) -> Unit) {
    // El selector de Material trabaja en milisegundos UTC; no deja elegir días que ya pasaron.
    val todayMillis = remember { LocalDate.now().atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli() }
    val state = rememberDatePickerState(
        initialSelectedDateMillis = initial.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long) = utcTimeMillis >= todayMillis
        },
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                state.selectedDateMillis?.let { onConfirm(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()) }
            }) { Text(stringResource(R.string.date_picker_ok)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.date_picker_cancel)) } },
    ) {
        DatePicker(state = state)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BlockTimePicker(initial: LocalTime, onDismiss: () -> Unit, onConfirm: (LocalTime) -> Unit) {
    val state = rememberTimePickerState(initialHour = initial.hour, initialMinute = initial.minute, is24Hour = true)
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = { onConfirm(LocalTime.of(state.hour, state.minute)) }) {
                Text(stringResource(R.string.time_picker_ok))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.time_picker_cancel)) } },
        text = { TimePicker(state = state) },
    )
}

@Composable
private fun problemText(problem: AgendaRules.DraftProblem): String = stringResource(
    when (problem) {
        AgendaRules.DraftProblem.NoteMissing -> R.string.agenda_block_error_note
        AgendaRules.DraftProblem.EndBeforeStart -> R.string.agenda_block_error_end_before_start
        AgendaRules.DraftProblem.AlreadyOver -> R.string.agenda_block_error_already_over
        AgendaRules.DraftProblem.TooLong -> R.string.agenda_block_error_too_long
    },
)

@Composable
internal fun blockReasonLabel(reason: BlockReason): String = stringResource(
    when (reason) {
        BlockReason.Vacation -> R.string.agenda_block_title_vacation
        BlockReason.Personal -> R.string.agenda_block_title_personal
        BlockReason.Busy -> R.string.agenda_block_title_busy
    },
)
