package com.fixora.app.feature.reports.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.viewModelScope
import com.fixora.app.R
import com.fixora.app.core.designsystem.theme.Mist200
import com.fixora.app.core.designsystem.theme.Navy800
import com.fixora.app.core.designsystem.theme.Navy900
import com.fixora.app.core.designsystem.theme.Orange500
import com.fixora.app.core.designsystem.theme.Slate500
import com.fixora.app.core.designsystem.theme.SuccessGreen
import com.fixora.app.core.designsystem.theme.White
import com.fixora.app.core.network.ApiResult
import com.fixora.app.feature.reports.data.ReportsRepository
import com.fixora.app.feature.reports.domain.ReportList
import com.fixora.app.feature.reports.domain.ReportStatus
import com.fixora.app.feature.reports.domain.ReportSummary
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject

/** Los últimos reportes que levantó la cuenta, para el inicio del proveedor (ANDROID-32). */
@HiltViewModel
class RecentReportsViewModel @Inject constructor(
    private val repository: ReportsRepository,
) : ViewModel() {
    private val _reports = MutableStateFlow<ReportList?>(null)
    val reports: StateFlow<ReportList?> = _reports.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            // Si falla, la tarjeta simplemente no aparece: no es lo principal del inicio.
            (repository.list(page = 1, limit = RECENT) as? ApiResult.Success)?.let { _reports.value = it.data }
        }
    }

    companion object {
        const val RECENT = 3
    }
}

/** Historial de reportes en el inicio; sin reportes no ocupa lugar. */
@Composable
fun RecentReportsCard(onOpen: () -> Unit, modifier: Modifier = Modifier, viewModel: RecentReportsViewModel = hiltViewModel()) {
    val reports by viewModel.reports.collectAsState()
    LifecycleResumeEffect(Unit) {
        viewModel.refresh()
        onPauseOrDispose { }
    }
    val list = reports ?: return
    if (list.items.isEmpty()) return
    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(White)
            .border(1.dp, Mist200, RoundedCornerShape(16.dp))
            .clickable(role = Role.Button, onClick = onOpen)
            .padding(16.dp),
    ) {
        Text(
            stringResource(R.string.reports_home_title),
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = Navy900,
        )
        list.items.forEach { ReportRow(it) }
        if (list.total > list.items.size) {
            Text(
                stringResource(R.string.reports_home_more, list.total - list.items.size),
                style = MaterialTheme.typography.bodySmall,
                color = Slate500,
            )
        }
    }
}

@Composable
private fun ReportRow(report: ReportSummary) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Column(Modifier.weight(1f)) {
            Text(report.folio, style = MaterialTheme.typography.labelLarge, color = Navy900)
            Text(
                listOfNotNull(report.createdAt?.let { DateFormat.format(it.atZone(ZoneId.systemDefault())).replace(".", "") }, report.description)
                    .joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = Slate500,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        ReportStatusPill(report.status)
    }
}

@Composable
fun ReportStatusPill(status: ReportStatus) {
    val (text, color) = reportStatusLabel(status)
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
fun reportStatusLabel(status: ReportStatus): Pair<String, Color> = when (status) {
    ReportStatus.Pending -> stringResource(R.string.report_status_pending) to Orange500
    ReportStatus.InReview -> stringResource(R.string.report_status_in_review) to Navy800
    ReportStatus.Resolved -> stringResource(R.string.report_status_resolved) to SuccessGreen
    ReportStatus.Rejected -> stringResource(R.string.report_status_rejected) to Slate500
}

private val DateFormat = DateTimeFormatter.ofPattern("d MMM", Locale.forLanguageTag("es-MX"))
