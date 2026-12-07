package com.fixora.app.feature.payment.ui.history

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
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
import com.fixora.app.core.designsystem.theme.Navy200
import com.fixora.app.core.designsystem.theme.Navy800
import com.fixora.app.core.designsystem.theme.Navy900
import com.fixora.app.core.designsystem.theme.Orange500
import com.fixora.app.core.designsystem.theme.Slate500
import com.fixora.app.core.designsystem.theme.SuccessGreen
import com.fixora.app.core.designsystem.theme.White
import com.fixora.app.feature.account.ui.components.AccountScaffold
import com.fixora.app.feature.account.ui.components.LoadErrorNotice
import com.fixora.app.feature.payment.domain.Debts
import com.fixora.app.feature.payment.domain.MoneyRules
import com.fixora.app.feature.payment.domain.PaymentPeriod
import com.fixora.app.feature.payment.domain.PaymentPeriodSummary
import com.fixora.app.feature.payment.domain.PaymentRecord
import com.fixora.app.feature.payment.domain.PaymentStatus
import com.fixora.app.feature.payment.ui.OutlineActionButton
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Historial de pagos y adeudos (ANDROID-28). El cliente ve lo que pagó y el proveedor lo que
 * recibió, con el resumen del periodo y el acceso a los adeudos. Tocar un pago abre su solicitud.
 */
@Composable
fun PaymentHistoryScreen(
    asProvider: Boolean,
    onBack: () -> Unit,
    onOpenRequest: (requestId: String) -> Unit,
    onOpenDebts: () -> Unit,
    viewModel: PaymentHistoryViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsState()
    LifecycleResumeEffect(Unit) {
        viewModel.refresh()
        onPauseOrDispose { }
    }
    PaymentHistoryContent(
        state = state,
        asProvider = asProvider,
        onBack = onBack,
        onRetry = viewModel::retry,
        onShowMore = viewModel::showMore,
        onSelectPeriod = viewModel::selectPeriod,
        onOpenRequest = onOpenRequest,
        onOpenDebts = onOpenDebts,
    )
}

@Composable
private fun PaymentHistoryContent(
    state: PaymentHistoryUiState,
    asProvider: Boolean,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onShowMore: () -> Unit = {},
    onSelectPeriod: (PaymentPeriod) -> Unit,
    onOpenRequest: (String) -> Unit,
    onOpenDebts: () -> Unit,
) {
    AccountScaffold(
        title = stringResource(if (asProvider) R.string.payment_history_title_provider else R.string.payment_history_title_client),
        onBack = onBack,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        ) {
            PaymentPeriod.entries.forEach { period ->
                PeriodPill(periodLabel(period), selected = period == state.period, onClick = { onSelectPeriod(period) })
            }
        }
        state.debts?.takeIf { it.debts.isNotEmpty() }?.let { DebtsRow(it, asProvider, onOpenDebts) }

        val error = state.error
        val summary = state.summary
        when {
            error != null -> LoadErrorNotice(error, onRetry = onRetry)
            summary == null || state.isLoading -> CircularProgressIndicator(color = Navy800, strokeWidth = 2.dp, modifier = Modifier.size(24.dp))
            else -> {
                SummaryCard(summary, asProvider)
                if (state.payments.isEmpty()) {
                    Text(stringResource(R.string.payment_history_empty), style = MaterialTheme.typography.bodyMedium, color = Slate500)
                }
                state.visiblePayments.forEach { PaymentRow(it, onClick = { onOpenRequest(it.requestId) }) }
                // ANDROID-57: de 20 en 20; si faltan pagos viejos del periodo, se piden aquí.
                if (state.canShowMore) {
                    OutlineActionButton(text = stringResource(R.string.history_load_more), onClick = onShowMore, loading = state.isLoadingMore)
                }
            }
        }
    }
}

@Composable
private fun PeriodPill(text: String, selected: Boolean, onClick: () -> Unit) {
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
private fun periodLabel(period: PaymentPeriod): String = stringResource(
    when (period) {
        PaymentPeriod.ThisMonth -> R.string.income_period_this_month
        PaymentPeriod.LastMonth -> R.string.income_period_last_month
        PaymentPeriod.Last30Days -> R.string.payment_history_last_30_days
    },
)

@Composable
private fun SummaryCard(summary: PaymentPeriodSummary, asProvider: Boolean) {
    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Navy900)
            .padding(20.dp),
    ) {
        Text(
            stringResource(if (asProvider) R.string.payment_history_received else R.string.payment_history_paid),
            style = MaterialTheme.typography.labelLarge,
            color = Navy200,
        )
        Text(MoneyRules.format(summary.confirmedCents), style = MaterialTheme.typography.headlineMedium, color = White)
        Text(
            stringResource(R.string.payment_history_count, summary.confirmedCount),
            style = MaterialTheme.typography.bodySmall,
            color = Navy200,
        )
        if (summary.pendingCount > 0 || summary.rejectedCount > 0) {
            HorizontalDivider(color = White.copy(alpha = 0.15f))
            if (summary.pendingCount > 0) {
                SummaryLine(
                    stringResource(R.string.payment_history_pending, summary.pendingCount),
                    MoneyRules.format(summary.pendingCents),
                    Orange500,
                )
            }
            if (summary.rejectedCount > 0) {
                SummaryLine(stringResource(R.string.payment_history_rejected), summary.rejectedCount.toString(), White)
            }
        }
    }
}

@Composable
private fun SummaryLine(label: String, value: String, valueColor: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = White, modifier = Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.titleSmall, color = valueColor)
    }
}

@Composable
private fun DebtsRow(debts: Debts, asProvider: Boolean, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Orange500.copy(alpha = 0.07f))
            .border(1.dp, Orange500.copy(alpha = 0.25f), RoundedCornerShape(16.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Icon(painterResource(R.drawable.ic_receipt), contentDescription = null, tint = Orange500, modifier = Modifier.size(22.dp))
        Text(
            stringResource(
                if (asProvider) R.string.debts_home_provider else R.string.debts_home_client,
                MoneyRules.format(debts.totalDue),
            ),
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            color = Navy900,
            modifier = Modifier.weight(1f),
        )
        Icon(painterResource(R.drawable.ic_chevron_right), contentDescription = null, tint = Orange500, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun PaymentRow(payment: PaymentRecord, onClick: () -> Unit) {
    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(White)
            .border(1.dp, Mist200, RoundedCornerShape(16.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    payment.category.ifBlank { stringResource(R.string.payment_history_service, payment.requestId) },
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = Navy900,
                )
                Text(
                    listOfNotNull(methodLabel(payment.method), payment.createdAt?.let(::formatDate)).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = Slate500,
                )
            }
            Text(MoneyRules.format(payment.amountCents), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = Navy900)
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatusPill(payment.status)
        }
        payment.rejectionReason?.let {
            Text(stringResource(R.string.payment_history_rejection, it), style = MaterialTheme.typography.bodySmall, color = ErrorRed)
        }
    }
}

@Composable
private fun StatusPill(status: PaymentStatus) {
    val (text, color) = when (status) {
        PaymentStatus.Confirmed -> stringResource(R.string.payment_history_status_confirmed) to SuccessGreen
        PaymentStatus.Pending -> stringResource(R.string.payment_history_status_pending) to Orange500
        PaymentStatus.Failed -> stringResource(R.string.payment_history_status_rejected) to ErrorRed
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

@Composable
private fun methodLabel(method: String): String = stringResource(
    when (method) {
        "transferencia" -> R.string.payment_history_method_transfer
        "tarjeta" -> R.string.payment_history_method_card
        else -> R.string.payment_history_method_cash
    },
)

private val DateFormat = DateTimeFormatter.ofPattern("d MMM, HH:mm", Locale.forLanguageTag("es-MX"))

private fun formatDate(instant: Instant): String = DateFormat.format(instant.atZone(ZoneId.systemDefault())).replace(".", "")

/** Entrada al historial de pagos desde el inicio del proveedor o Mi cuenta del cliente. */
@Composable
fun PaymentHistoryEntry(asProvider: Boolean, onOpen: () -> Unit, modifier: Modifier = Modifier) {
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
        Icon(painterResource(R.drawable.ic_payments), contentDescription = null, tint = Navy900, modifier = Modifier.size(22.dp))
        Column(Modifier.weight(1f)) {
            Text(
                stringResource(if (asProvider) R.string.payment_history_title_provider else R.string.payment_history_title_client),
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = Navy900,
            )
            Text(stringResource(R.string.payment_history_entry_subtitle), style = MaterialTheme.typography.bodySmall, color = Slate500)
        }
        Icon(painterResource(R.drawable.ic_chevron_right), contentDescription = null, tint = Slate500, modifier = Modifier.size(20.dp))
    }
}

@Preview(widthDp = 390, heightDp = 900)
@Composable
private fun PaymentHistoryPreview() {
    val payments = listOf(
        PaymentRecord("1", "170", "Plomería", 42_000, "efectivo", PaymentStatus.Confirmed, null, Instant.parse("2026-11-20T18:00:00Z")),
        PaymentRecord("2", "171", "Electricidad", 50_000, "transferencia", PaymentStatus.Pending, null, Instant.parse("2026-11-18T18:00:00Z")),
        PaymentRecord("3", "172", "Cerrajería", 30_000, "transferencia", PaymentStatus.Failed, "No llegó la transferencia", Instant.parse("2026-11-15T18:00:00Z")),
    )
    FixoraTheme {
        PaymentHistoryContent(
            state = PaymentHistoryUiState(
                isLoading = false,
                payments = payments,
                summary = PaymentPeriodSummary(42_000, 50_000, 1, 1, 1),
            ),
            asProvider = true,
            onBack = {}, onRetry = {}, onSelectPeriod = {}, onOpenRequest = {}, onOpenDebts = {},
        )
    }
}
