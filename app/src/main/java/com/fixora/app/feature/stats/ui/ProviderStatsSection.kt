package com.fixora.app.feature.stats.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.fixora.app.R
import com.fixora.app.core.designsystem.component.FixoraTextLink
import com.fixora.app.core.designsystem.theme.FixoraTheme
import com.fixora.app.core.designsystem.theme.Mist200
import com.fixora.app.core.designsystem.theme.Navy900
import com.fixora.app.core.designsystem.theme.Slate500
import com.fixora.app.core.designsystem.theme.White
import com.fixora.app.core.ui.message
import com.fixora.app.feature.stats.domain.ProviderDashboard
import com.fixora.app.feature.stats.domain.ProviderStats
import com.fixora.app.feature.stats.domain.StatsRules

@Composable
fun ProviderStatsSection(modifier: Modifier = Modifier, viewModel: ProviderStatsViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsState()
    LifecycleResumeEffect(Unit) {
        viewModel.refresh()
        onPauseOrDispose { }
    }
    ProviderStatsContent(state, onRetry = viewModel::refresh, modifier = modifier)
}

@Composable
private fun ProviderStatsContent(state: ProviderStatsUiState, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    val dashboard = state.dashboard
    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = modifier.fillMaxWidth()) {
        when {
            dashboard != null -> {
                SectionLabel(stringResource(R.string.stats_today))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatTile(stringResource(R.string.stats_requests), dashboard.today.received.toString(), Modifier.weight(1f))
                    StatTile(stringResource(R.string.stats_completed), dashboard.today.completed.toString(), Modifier.weight(1f))
                }
                SectionLabel(stringResource(R.string.stats_last_30_days))
                Last30Days(dashboard.last30Days)
            }
            // Sin números todavía: un aviso pequeño, el inicio sigue sirviendo sin ellos.
            state.error != null -> Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(stringResource(R.string.stats_error, state.error.message()), style = MaterialTheme.typography.bodySmall, color = Slate500)
                FixoraTextLink(text = stringResource(R.string.stats_retry), onClick = onRetry)
            }
            else -> Unit
        }
    }
}

@Composable
private fun Last30Days(stats: ProviderStats) {
    val none = stringResource(R.string.stats_none)
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        StatTile(stringResource(R.string.stats_completed), stats.completed.toString(), Modifier.weight(1f))
        StatTile(
            stringResource(R.string.stats_acceptance),
            stats.acceptanceRate?.let(StatsRules::percent) ?: none,
            Modifier.weight(1f),
        )
    }
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        StatTile(
            stringResource(R.string.stats_response_time),
            stats.avgResponseSeconds?.let(StatsRules::responseTime) ?: none,
            Modifier.weight(1f),
        )
        StatTile(
            stringResource(R.string.stats_rating),
            stats.overallRating?.let { "★ ${StatsRules.rating(it)}" } ?: none,
            Modifier.weight(1f),
            footnote = if (stats.overallReviews == 1) {
                stringResource(R.string.stats_reviews_one)
            } else {
                stringResource(R.string.stats_reviews, stats.overallReviews)
            },
        )
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(text, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = Navy900)
}

@Composable
private fun StatTile(label: String, value: String, modifier: Modifier = Modifier, footnote: String? = null) {
    Column(
        verticalArrangement = Arrangement.spacedBy(2.dp),
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(White)
            .border(1.dp, Mist200, RoundedCornerShape(16.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = Slate500)
        Text(value, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = Navy900)
        footnote?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = Slate500) }
    }
}

@Preview(widthDp = 390)
@Composable
private fun ProviderStatsPreview() {
    FixoraTheme {
        ProviderStatsContent(
            state = ProviderStatsUiState(
                isLoading = false,
                dashboard = ProviderDashboard(
                    today = ProviderStats(3, 2, 1, 66.7, 95, null, 4.8, 12),
                    last30Days = ProviderStats(24, 20, 18, 85.7, 210, 4.7, 4.8, 12),
                ),
            ),
            onRetry = {},
        )
    }
}
