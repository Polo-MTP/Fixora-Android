package com.fixora.app.feature.reports.ui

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.fixora.app.R
import com.fixora.app.core.designsystem.theme.FixoraTheme
import com.fixora.app.core.designsystem.theme.Mist200
import com.fixora.app.core.designsystem.theme.Mist50
import com.fixora.app.core.designsystem.theme.Navy800
import com.fixora.app.core.designsystem.theme.Navy900
import com.fixora.app.core.designsystem.theme.Slate500
import com.fixora.app.core.designsystem.theme.White
import com.fixora.app.core.ui.message
import com.fixora.app.feature.account.ui.components.AccountScaffold
import com.fixora.app.feature.account.ui.components.FormErrorText
import com.fixora.app.feature.account.ui.components.LoadErrorNotice
import com.fixora.app.feature.auth.ui.components.AuthTextField
import com.fixora.app.feature.payment.ui.OutlineActionButton
import com.fixora.app.feature.reports.domain.ReportCategory
import com.fixora.app.feature.reports.domain.ReportDetail
import com.fixora.app.feature.reports.domain.ReportEvent
import com.fixora.app.feature.reports.domain.ReportStatus
import com.fixora.app.feature.reports.domain.ReportSummary
import com.fixora.app.feature.reports.domain.ReportType
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

// --- Mis reportes ------------------------------------------------------------------------------

/** Mis reportes (ANDROID-30): folio, estado y el principio de la descripción. */
@Composable
fun ReportsListScreen(onBack: () -> Unit, onOpen: (reportId: String) -> Unit, viewModel: ReportsListViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsState()
    LifecycleResumeEffect(Unit) {
        viewModel.refresh()
        onPauseOrDispose { }
    }
    AccountScaffold(title = stringResource(R.string.reports_title), onBack = onBack) {
        val error = state.loadError
        when {
            error != null -> LoadErrorNotice(error, onRetry = viewModel::retry)
            state.isLoading -> CircularProgressIndicator(color = Navy800, strokeWidth = 2.dp, modifier = Modifier.size(24.dp))
            state.items.isEmpty() -> Text(stringResource(R.string.reports_empty), style = MaterialTheme.typography.bodyMedium, color = Slate500)
            else -> {
                state.items.forEach { ReportCard(it, onClick = { onOpen(it.id) }) }
                if (state.canLoadMore) {
                    OutlineActionButton(text = stringResource(R.string.reports_load_more), onClick = viewModel::loadMore, loading = state.isLoadingMore)
                }
            }
        }
    }
}

@Composable
private fun ReportCard(report: ReportSummary, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(White)
            .border(1.dp, Mist200, RoundedCornerShape(16.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(16.dp),
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(report.folio, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = Navy900)
            Text(
                listOfNotNull(
                    reportCategoryLabel(ReportCategory.from(report.category)),
                    report.createdAt?.let(::reportDate),
                ).joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = Slate500,
            )
            if (report.description.isNotBlank()) {
                Text(report.description, style = MaterialTheme.typography.bodySmall, color = Slate500, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            ReportStatusPill(report.status)
            Icon(painterResource(R.drawable.ic_chevron_right), contentDescription = null, tint = Slate500, modifier = Modifier.size(20.dp))
        }
    }
}

// --- Detalle -----------------------------------------------------------------------------------

/** Detalle de un reporte (ANDROID-30): lo reportado, la evidencia y la bitácora con Soporte. */
@Composable
fun ReportDetailScreen(onBack: () -> Unit, viewModel: ReportDetailViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsState()
    LifecycleResumeEffect(Unit) {
        viewModel.refresh()
        onPauseOrDispose { }
    }
    ReportDetailContent(
        state = state,
        onBack = onBack,
        onRetry = viewModel::retry,
        onCommentChange = viewModel::onCommentChange,
        onSend = viewModel::sendComment,
    )
}

@Composable
private fun ReportDetailContent(
    state: ReportDetailUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onCommentChange: (String) -> Unit,
    onSend: () -> Unit,
) {
    val report = state.report
    AccountScaffold(
        title = report?.folio ?: stringResource(R.string.reports_detail_title),
        onBack = onBack,
        bottomBar = if (report?.canComment == true) {
            {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AuthTextField(
                        value = state.comment,
                        onValueChange = onCommentChange,
                        label = stringResource(R.string.reports_comment),
                        placeholder = stringResource(R.string.reports_comment_placeholder),
                        minLines = 2,
                    )
                    state.sendError?.let { FormErrorText(it.message()) }
                    OutlineActionButton(
                        text = stringResource(R.string.reports_comment_send),
                        onClick = onSend,
                        loading = state.isSending,
                        enabled = state.comment.isNotBlank(),
                    )
                }
            }
        } else {
            null
        },
    ) {
        val error = state.loadError
        when {
            report != null -> ReportBody(report)
            error != null -> LoadErrorNotice(error, onRetry = onRetry)
            else -> CircularProgressIndicator(color = Navy800, strokeWidth = 2.dp, modifier = Modifier.size(24.dp))
        }
    }
}

@Composable
private fun ReportBody(report: ReportDetail) {
    val uriHandler = LocalUriHandler.current
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        ReportStatusPill(report.status)
        Text(
            listOf(reportTypeLabel(report.type), reportCategoryLabel(report.category)).joinToString(" · "),
            style = MaterialTheme.typography.bodySmall,
            color = Slate500,
        )
    }
    report.createdAt?.let { Text(stringResource(R.string.reports_created, reportDateTime(it)), style = MaterialTheme.typography.bodySmall, color = Slate500) }
    Text(report.description, style = MaterialTheme.typography.bodyMedium, color = Navy900)

    report.resolutionNote?.let {
        Column(
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Mist50)
                .padding(16.dp),
        ) {
            Text(stringResource(R.string.reports_resolution), style = MaterialTheme.typography.labelLarge, color = Navy900)
            Text(it, style = MaterialTheme.typography.bodyMedium, color = Navy900)
        }
    }

    if (report.evidence.isNotEmpty()) {
        Text(stringResource(R.string.reports_evidence, report.evidence.size), style = MaterialTheme.typography.labelLarge, color = Navy900)
        report.evidence.forEachIndexed { index, evidence ->
            val url = evidence.url
            Text(
                stringResource(R.string.reports_evidence_item, index + 1, evidenceKindLabel(evidence.mimeType)),
                style = MaterialTheme.typography.bodyMedium,
                color = if (url != null) Navy800 else Slate500,
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(enabled = url != null, role = Role.Button) { url?.let { runCatching { uriHandler.openUri(it) } } }
                    .padding(vertical = 6.dp),
            )
        }
    }

    Text(stringResource(R.string.reports_timeline), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = Navy900)
    report.events.forEach { EventRow(it) }
    if (!report.canComment) {
        Text(stringResource(R.string.reports_closed), style = MaterialTheme.typography.bodySmall, color = Slate500)
    }
}

@Composable
private fun EventRow(event: ReportEvent) {
    if (!event.isComment) {
        // Cambio de estado, asignación o resolución: una línea discreta.
        val status = event.toStatus
        Text(
            listOfNotNull(
                if (status != null) stringResource(R.string.reports_event_status, reportStatusLabel(status).first) else event.body.ifBlank { null },
                event.createdAt?.let(::reportDateTime),
            ).joinToString(" · "),
            style = MaterialTheme.typography.bodySmall,
            color = Slate500,
        )
        return
    }
    // Las respuestas de Soporte a la izquierda; lo que escribió la cuenta, a la derecha.
    Box(Modifier.fillMaxWidth(), contentAlignment = if (event.isStaff) Alignment.CenterStart else Alignment.CenterEnd) {
        Column(
            verticalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier
                .widthIn(max = 300.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(if (event.isStaff) White else Navy900)
                .border(1.dp, if (event.isStaff) Mist200 else Navy900, RoundedCornerShape(16.dp))
                .padding(horizontal = 14.dp, vertical = 10.dp),
        ) {
            Text(
                if (event.isStaff) event.authorName.ifBlank { stringResource(R.string.reports_support) } else stringResource(R.string.reports_you),
                style = MaterialTheme.typography.labelMedium,
                color = if (event.isStaff) Navy800 else White.copy(alpha = 0.8f),
            )
            Text(event.body, style = MaterialTheme.typography.bodyMedium, color = if (event.isStaff) Navy900 else White)
            event.createdAt?.let {
                Text(reportDateTime(it), style = MaterialTheme.typography.labelSmall, color = if (event.isStaff) Slate500 else White.copy(alpha = 0.7f))
            }
        }
    }
}

@Composable
private fun evidenceKindLabel(mimeType: String): String = stringResource(
    when {
        mimeType.startsWith("image/") -> R.string.reports_evidence_photo
        mimeType.startsWith("video/") -> R.string.reports_evidence_video
        else -> R.string.reports_evidence_document
    },
)

private val DateFormat = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.forLanguageTag("es-MX"))
private val DateTimeFormat = DateTimeFormatter.ofPattern("d MMM, HH:mm", Locale.forLanguageTag("es-MX"))

private fun reportDate(instant: Instant): String = DateFormat.format(instant.atZone(ZoneId.systemDefault())).replace(".", "")

private fun reportDateTime(instant: Instant): String = DateTimeFormat.format(instant.atZone(ZoneId.systemDefault())).replace(".", "")

@Preview(widthDp = 390, heightDp = 1000)
@Composable
private fun ReportDetailPreview() {
    val report = ReportDetail(
        id = "7", folio = "REP-2026-000007", type = ReportType.Report, category = ReportCategory.Overcharge,
        status = ReportStatus.InReview, description = "Me cobraron $100 más de lo acordado.", requestId = "170",
        resolutionNote = null, evidence = emptyList(),
        events = listOf(
            ReportEvent("1", "cambio_estado", "Soporte", true, "", ReportStatus.InReview, Instant.parse("2026-11-27T18:10:00Z")),
            ReportEvent("2", "comentario", "Soporte", true, "¿Nos compartes la foto del ticket?", null, Instant.parse("2026-11-27T18:12:00Z")),
            ReportEvent("3", "comentario", "Ana", false, "Claro, ya la subí.", null, Instant.parse("2026-11-27T18:20:00Z")),
        ),
        createdAt = Instant.parse("2026-11-27T18:00:00Z"),
    )
    FixoraTheme {
        ReportDetailContent(ReportDetailUiState(isLoading = false, report = report), onBack = {}, onRetry = {}, onCommentChange = {}, onSend = {})
    }
}
