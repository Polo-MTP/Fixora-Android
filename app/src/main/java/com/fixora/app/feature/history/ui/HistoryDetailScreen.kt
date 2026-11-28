package com.fixora.app.feature.history.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.fixora.app.R
import com.fixora.app.core.designsystem.component.FixoraPrimaryButton
import com.fixora.app.core.designsystem.theme.FixoraTheme
import com.fixora.app.core.designsystem.theme.Mist200
import com.fixora.app.core.designsystem.theme.Navy800
import com.fixora.app.core.designsystem.theme.Navy900
import com.fixora.app.core.designsystem.theme.Orange500
import com.fixora.app.core.designsystem.theme.Slate500
import com.fixora.app.core.designsystem.theme.White
import com.fixora.app.feature.account.ui.components.AccountScaffold
import com.fixora.app.feature.account.ui.components.LoadErrorNotice
import com.fixora.app.feature.history.domain.HistoryDetail
import com.fixora.app.feature.history.domain.HistoryPayment
import com.fixora.app.feature.history.domain.MyReview
import com.fixora.app.feature.history.domain.PaymentLine
import com.fixora.app.feature.history.domain.PriceAdjustmentLine
import com.fixora.app.feature.payment.domain.AdjustmentReason
import com.fixora.app.feature.payment.domain.MoneyRules
import com.fixora.app.feature.payment.domain.PaymentMethod
import com.fixora.app.feature.payment.ui.OutlineActionButton
import com.fixora.app.feature.payment.ui.adjustmentReasonLabel
import com.fixora.app.feature.payment.ui.paymentMethodLabel
import com.fixora.app.feature.reports.ui.ReportStatusPill
import com.fixora.app.feature.servicerequest.domain.RequestStatus
import java.time.Instant

/** Lo que se puede hacer desde el detalle de un servicio del historial. */
data class HistoryActions(
    val onBack: () -> Unit,
    val onTrack: (requestId: String) -> Unit,
    val onRepeat: (branchId: String, categoryId: String) -> Unit,
    val onRate: (requestId: String) -> Unit,
    val onChat: (requestId: String) -> Unit,
    val onReport: (requestId: String, completed: Boolean) -> Unit,
)

/**
 * Detalle de un servicio del historial (ANDROID-37): proveedor, fechas, desglose del precio, el
 * pago, la reseña y los reportes; con repetir, calificar, ver el chat o el seguimiento.
 */
@Composable
fun HistoryDetailScreen(actions: HistoryActions, viewModel: HistoryDetailViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsState()
    LifecycleResumeEffect(Unit) {
        viewModel.refresh()
        onPauseOrDispose { }
    }
    HistoryDetailContent(state, actions, onRetry = viewModel::retry)
}

@Composable
private fun HistoryDetailContent(state: HistoryDetailUiState, actions: HistoryActions, onRetry: () -> Unit) {
    val detail = state.detail
    AccountScaffold(
        title = detail?.categoryName?.ifBlank { null } ?: stringResource(R.string.history_detail_title),
        onBack = actions.onBack,
        bottomBar = detail?.let { d ->
            {
                when {
                    d.isActive -> FixoraPrimaryButton(text = stringResource(R.string.history_track), onClick = { actions.onTrack(d.id) })
                    d.canReview -> FixoraPrimaryButton(text = stringResource(R.string.history_rate), onClick = { actions.onRate(d.id) })
                    d.canRepeat -> FixoraPrimaryButton(
                        text = stringResource(R.string.history_repeat),
                        onClick = { actions.onRepeat(d.branchId!!, d.categoryId) },
                    )
                }
            }
        },
    ) {
        val error = state.error
        when {
            detail != null -> DetailBody(detail, actions)
            error != null -> LoadErrorNotice(error, onRetry = onRetry)
            else -> CircularProgressIndicator(color = Navy800, strokeWidth = 2.dp, modifier = Modifier.size(24.dp))
        }
    }
}

@Composable
private fun ColumnScope.DetailBody(detail: HistoryDetail, actions: HistoryActions) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        RequestStatusPill(detail.status)
        if (detail.isEmergency) Pill(stringResource(R.string.history_emergency), Orange500)
    }

    Section(stringResource(R.string.history_section_service)) {
        InfoRow(stringResource(R.string.history_provider), detail.providerName ?: stringResource(R.string.history_no_provider))
        detail.technicianName?.let { InfoRow(stringResource(R.string.history_technician), it) }
        detail.address?.let { InfoRow(stringResource(R.string.history_address), it) }
        detail.createdAt?.let { InfoRow(stringResource(R.string.history_requested), historyDateTime(it)) }
        detail.scheduledAt?.let { InfoRow(stringResource(R.string.history_scheduled), historyDateTime(it)) }
        detail.completedAt?.let { InfoRow(stringResource(R.string.history_completed), historyDateTime(it)) }
        if (detail.status == RequestStatus.Canceled) {
            InfoRow(stringResource(R.string.history_canceled_by), canceledByLabel(detail.canceledBy))
            detail.cancelReason?.let { InfoRow(stringResource(R.string.history_cancel_reason), it) }
        }
        if (detail.description.isNotBlank()) {
            Text(detail.description, style = MaterialTheme.typography.bodyMedium, color = Slate500)
        }
    }

    // Lo cancelado o vencido no se cobra: no hay desglose ni pago.
    if (detail.totalCents != null || detail.basePriceCents != null) {
        Section(stringResource(R.string.history_section_price)) {
            detail.basePriceCents?.let { MoneyRow(stringResource(R.string.history_base_price), it) }
            detail.adjustments.forEach { AdjustmentRow(it) }
            detail.totalCents?.let {
                HorizontalDivider(color = Mist200)
                MoneyRow(
                    stringResource(if (detail.status == RequestStatus.Completed) R.string.history_total else R.string.history_estimated_total),
                    it,
                    bold = true,
                )
            }
        }
    }

    if (detail.payment != HistoryPayment.NotApplicable) {
        Section(stringResource(R.string.history_section_payment)) {
            Row { PaymentPill(detail.payment) }
            MoneyRow(stringResource(R.string.history_paid), detail.paidCents)
            if (detail.balanceDueCents > 0) MoneyRow(stringResource(R.string.history_balance_due), detail.balanceDueCents, bold = true)
            detail.payments.forEach { PaymentRow(it) }
        }
    }

    if (detail.review != null || detail.canReview) {
        Section(stringResource(R.string.history_section_review)) {
            val review = detail.review
            if (review != null) {
                ReviewBlock(review)
            } else {
                Text(stringResource(R.string.history_review_pending), style = MaterialTheme.typography.bodyMedium, color = Slate500)
            }
        }
    }

    if (detail.reports.isNotEmpty()) {
        Section(stringResource(R.string.history_section_reports)) {
            detail.reports.forEach { report ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Column(Modifier.weight(1f)) {
                        Text(report.folio, style = MaterialTheme.typography.labelLarge, color = Navy900)
                        report.createdAt?.let { Text(historyDate(it), style = MaterialTheme.typography.bodySmall, color = Slate500) }
                    }
                    ReportStatusPill(report.status)
                }
            }
        }
    }

    // Acciones que no son la principal de abajo.
    if (detail.canChat) OutlineActionButton(text = stringResource(R.string.history_chat), onClick = { actions.onChat(detail.id) })
    // La API pide que el servicio ya tenga técnico (ANDROID-30).
    if (detail.technicianName != null) {
        OutlineActionButton(
            text = stringResource(R.string.report_open),
            onClick = { actions.onReport(detail.id, detail.status == RequestStatus.Completed) },
        )
    }
    if (detail.canReview && detail.canRepeat) {
        OutlineActionButton(text = stringResource(R.string.history_repeat), onClick = { actions.onRepeat(detail.branchId!!, detail.categoryId) })
    }
}

@Composable
private fun Section(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(White)
            .border(1.dp, Mist200, RoundedCornerShape(16.dp))
            .padding(16.dp),
    ) {
        Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = Navy900)
        content()
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Column {
        Text(label, style = MaterialTheme.typography.labelMedium, color = Slate500)
        Text(value, style = MaterialTheme.typography.bodyMedium, color = Navy900)
    }
}

@Composable
private fun MoneyRow(label: String, cents: Long, bold: Boolean = false) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = Navy900, modifier = Modifier.weight(1f))
        Text(
            MoneyRules.format(cents),
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal),
            color = Navy900,
        )
    }
}

@Composable
private fun AdjustmentRow(adjustment: PriceAdjustmentLine) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(
                adjustment.description ?: adjustmentReasonLabel(adjustment.reason),
                style = MaterialTheme.typography.bodyMedium,
                color = if (adjustment.countsTowardTotal) Navy900 else Slate500,
            )
            if (!adjustment.countsTowardTotal) {
                Text(stringResource(R.string.history_adjustment_not_counted), style = MaterialTheme.typography.labelSmall, color = Slate500)
            }
        }
        Text(
            "+" + MoneyRules.format(adjustment.amountCents),
            style = MaterialTheme.typography.bodyMedium,
            color = if (adjustment.countsTowardTotal) Navy900 else Slate500,
        )
    }
}

@Composable
private fun PaymentRow(payment: PaymentLine) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            listOfNotNull(paymentMethodLabel(payment.method), payment.createdAt?.let(::historyDate)).joinToString(" · "),
            style = MaterialTheme.typography.bodySmall,
            color = Slate500,
            modifier = Modifier.weight(1f),
        )
        Text(MoneyRules.format(payment.amountCents), style = MaterialTheme.typography.bodySmall, color = Slate500)
    }
}

@Composable
private fun ReviewBlock(review: MyReview) {
    val stars = review.rating.coerceIn(0, 5)
    Text("★".repeat(stars) + "☆".repeat(5 - stars), style = MaterialTheme.typography.titleMedium, color = Orange500)
    review.comment?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = Navy900) }
}

@Composable
private fun canceledByLabel(by: String?): String = stringResource(
    when (by) {
        "cliente" -> R.string.history_canceled_by_client
        "proveedor" -> R.string.history_canceled_by_provider
        else -> R.string.history_canceled_by_system
    },
)

@Preview(widthDp = 390, heightDp = 1400)
@Composable
private fun HistoryDetailPreview() {
    val detail = HistoryDetail(
        id = "170", status = RequestStatus.Completed, isEmergency = false, description = "Fuga en el lavabo del baño.",
        categoryId = "1", categoryName = "Plomería", branchId = "2", providerName = "Plomería Prueba", providerPhone = null,
        technicianName = "Juan", address = "Av. Juárez 120, Centro, Torreón", createdAt = Instant.parse("2026-11-20T16:00:00Z"),
        scheduledAt = null, completedAt = Instant.parse("2026-11-20T18:00:00Z"), canceledBy = null, cancelReason = null,
        basePriceCents = 35_000, adjustments = listOf(PriceAdjustmentLine(7_000, AdjustmentReason.ExtraMaterials, null, true)),
        totalCents = 42_000, payment = HistoryPayment.Paid, paidCents = 42_000, balanceDueCents = 0,
        payments = listOf(PaymentLine(42_000, PaymentMethod.Cash, "confirmado", Instant.parse("2026-11-20T18:10:00Z"))),
        review = MyReview(5, "Muy puntual."), canReview = false, reports = emptyList(), canTrack = false, canChat = true,
    )
    FixoraTheme {
        HistoryDetailContent(HistoryDetailUiState(isLoading = false, detail = detail), HistoryActions({}, {}, { _, _ -> }, {}, {}, { _, _ -> }), onRetry = {})
    }
}
