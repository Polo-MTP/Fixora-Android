package com.fixora.app.feature.history.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.fixora.app.R
import com.fixora.app.core.designsystem.theme.ErrorRed
import com.fixora.app.core.designsystem.theme.FixoraTheme
import com.fixora.app.core.designsystem.theme.Mist200
import com.fixora.app.core.designsystem.theme.Navy800
import com.fixora.app.core.designsystem.theme.Navy900
import com.fixora.app.core.designsystem.theme.Orange500
import com.fixora.app.core.designsystem.theme.Slate500
import com.fixora.app.core.designsystem.theme.SuccessGreen
import com.fixora.app.core.designsystem.theme.White
import com.fixora.app.core.ui.message
import com.fixora.app.feature.account.ui.components.LoadErrorNotice
import com.fixora.app.feature.history.domain.HistoryFilter
import com.fixora.app.feature.history.domain.HistoryItem
import com.fixora.app.feature.history.domain.HistoryPayment
import com.fixora.app.feature.home.ui.components.TabTitle
import com.fixora.app.feature.payment.domain.MoneyRules
import com.fixora.app.feature.payment.ui.OutlineActionButton
import com.fixora.app.feature.servicerequest.domain.RequestStatus
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Pestaña Actividad del cliente (ANDROID-37): su historial de servicios. */
@Composable
fun HistoryTab(onOpen: (requestId: String) -> Unit, viewModel: HistoryListViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsState()
    LifecycleResumeEffect(Unit) {
        viewModel.refresh()
        onPauseOrDispose { }
    }
    HistoryContent(
        state = state,
        onSelectFilter = viewModel::selectFilter,
        onRetry = viewModel::retry,
        onLoadMore = viewModel::loadMore,
        onOpen = onOpen,
    )
}

@Composable
private fun HistoryContent(
    state: HistoryListUiState,
    onSelectFilter: (HistoryFilter) -> Unit,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
    onOpen: (String) -> Unit,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 20.dp),
    ) {
        TabTitle(stringResource(R.string.history_title))
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        ) {
            HistoryFilter.entries.forEach { filter ->
                FilterPill(filterLabel(filter), selected = state.filter == filter, onClick = { onSelectFilter(filter) })
            }
        }
        val error = state.loadError
        when {
            error != null -> LoadErrorNotice(error, onRetry = onRetry)
            state.isLoading -> Box(Modifier.fillMaxWidth().padding(vertical = 24.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Navy800, strokeWidth = 2.dp, modifier = Modifier.size(24.dp))
            }
            state.items.isEmpty() -> Text(
                stringResource(
                    when (state.filter) {
                        HistoryFilter.All -> R.string.history_empty
                        HistoryFilter.Appointments -> R.string.history_empty_appointments
                        else -> R.string.history_empty_filter
                    },
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = Slate500,
            )
            else -> {
                state.items.forEach { item -> HistoryCard(item, onClick = { onOpen(item.id) }) }
                if (state.canLoadMore) {
                    OutlineActionButton(text = stringResource(R.string.history_load_more), onClick = onLoadMore, loading = state.isLoadingMore)
                }
                state.loadMoreError?.let { Text(it.message(), style = MaterialTheme.typography.bodySmall, color = ErrorRed) }
            }
        }
    }
}

@Composable
private fun FilterPill(text: String, selected: Boolean, onClick: () -> Unit) {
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
private fun filterLabel(filter: HistoryFilter): String = stringResource(
    when (filter) {
        HistoryFilter.All -> R.string.history_filter_all
        HistoryFilter.Appointments -> R.string.history_filter_appointments
        HistoryFilter.InProgress -> R.string.history_filter_in_progress
        HistoryFilter.Completed -> R.string.history_filter_completed
        HistoryFilter.Canceled -> R.string.history_filter_canceled
    },
)

@Composable
private fun HistoryCard(item: HistoryItem, onClick: () -> Unit) {
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(White)
            .border(1.dp, Mist200, RoundedCornerShape(16.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    listOfNotNull(item.categoryName, stringResource(R.string.history_emergency).takeIf { item.isEmergency }).joinToString(" · "),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = Navy900,
                )
                Text(
                    listOfNotNull(item.providerName, (item.completedAt ?: item.scheduledAt ?: item.createdAt)?.let(::historyDate)).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = Slate500,
                )
                // ANDROID-68: una cita dice para cuándo es, con la hora.
                item.scheduledAt?.let { scheduled ->
                    Text(
                        stringResource(R.string.history_appointment_on, historyDateTime(scheduled)),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = Navy800,
                    )
                }
            }
            Icon(painterResource(R.drawable.ic_chevron_right), contentDescription = null, tint = Slate500, modifier = Modifier.size(20.dp))
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            RequestStatusPill(item.status)
            if (item.status == RequestStatus.Completed) PaymentPill(item.payment)
            Box(Modifier.weight(1f))
            item.costCents?.let {
                Text(MoneyRules.format(it), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = Navy900)
            }
        }
        if (item.canReview) {
            Text(stringResource(R.string.history_can_review), style = MaterialTheme.typography.labelMedium, color = Orange500)
        }
    }
}

@Composable
internal fun RequestStatusPill(status: RequestStatus) {
    val (text, color) = when (status) {
        RequestStatus.Completed -> stringResource(R.string.request_status_completed) to SuccessGreen
        RequestStatus.Canceled -> stringResource(R.string.request_status_canceled) to Slate500
        RequestStatus.Expired -> stringResource(R.string.request_status_expired) to Slate500
        RequestStatus.Pending -> stringResource(R.string.history_status_searching) to Orange500
        RequestStatus.Accepted -> stringResource(R.string.request_status_accepted) to Navy800
        RequestStatus.Scheduled -> stringResource(R.string.request_status_scheduled) to Navy800
        RequestStatus.OnTheWay -> stringResource(R.string.request_status_on_the_way) to Navy800
        RequestStatus.Arrived -> stringResource(R.string.request_status_arrived) to Navy800
        RequestStatus.Unknown -> stringResource(R.string.request_status_unknown) to Slate500
    }
    Pill(text, color)
}

@Composable
internal fun PaymentPill(payment: HistoryPayment) {
    val (text, color) = when (payment) {
        HistoryPayment.Paid -> stringResource(R.string.history_payment_paid) to SuccessGreen
        HistoryPayment.Partial -> stringResource(R.string.history_payment_partial) to Orange500
        HistoryPayment.AwaitingConfirmation -> stringResource(R.string.history_payment_awaiting) to Navy800
        HistoryPayment.Unpaid -> stringResource(R.string.history_payment_unpaid) to ErrorRed
        HistoryPayment.NotApplicable -> return
    }
    Pill(text, color)
}

@Composable
internal fun Pill(text: String, color: Color) {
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

private val DateFormat = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.forLanguageTag("es-MX"))
private val DateTimeFormat = DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm", Locale.forLanguageTag("es-MX"))

internal fun historyDate(instant: Instant): String = DateFormat.format(instant.atZone(ZoneId.systemDefault())).replace(".", "")

internal fun historyDateTime(instant: Instant): String = DateTimeFormat.format(instant.atZone(ZoneId.systemDefault())).replace(".", "")

@Preview(widthDp = 390, heightDp = 844)
@Composable
private fun HistoryPreview() {
    val items = listOf(
        HistoryItem("170", RequestStatus.Completed, false, null, null, Instant.parse("2026-11-20T18:00:00Z"), "1", "Plomería", "2", "Plomería Prueba", "Juan", 42_000, HistoryPayment.Paid, false, true, false),
        HistoryItem("171", RequestStatus.Canceled, true, Instant.parse("2026-11-18T18:00:00Z"), null, null, "3", "Cerrajería", null, null, null, null, HistoryPayment.NotApplicable, false, false, false),
    )
    FixoraTheme {
        HistoryContent(
            state = HistoryListUiState(isLoading = false, items = items, page = 1, totalPages = 2),
            onSelectFilter = {}, onRetry = {}, onLoadMore = {}, onOpen = {},
        )
    }
}
