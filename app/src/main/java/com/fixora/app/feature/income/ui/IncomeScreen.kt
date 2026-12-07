package com.fixora.app.feature.income.ui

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
import com.fixora.app.core.ui.message
import com.fixora.app.feature.account.ui.components.AccountScaffold
import com.fixora.app.feature.account.ui.components.LoadErrorNotice
import com.fixora.app.feature.income.domain.IncomeBranch
import com.fixora.app.feature.income.domain.IncomeEntry
import com.fixora.app.feature.income.domain.IncomeFilters
import com.fixora.app.feature.income.domain.IncomePeriod
import com.fixora.app.feature.income.domain.IncomeTotals
import com.fixora.app.feature.income.domain.SettlementFilter
import com.fixora.app.feature.payment.domain.MoneyRules
import com.fixora.app.feature.payment.ui.OutlineActionButton
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Registro de ingresos (ANDROID-34): totales del periodo, lo que se le debe a la plataforma y lo
 * cobrado en cada servicio. Tocar uno abre su solicitud.
 */
@Composable
fun IncomeScreen(
    onBack: () -> Unit,
    onOpenRequest: (requestId: String) -> Unit,
    viewModel: IncomeViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsState()
    LifecycleResumeEffect(Unit) {
        viewModel.refresh()
        onPauseOrDispose { }
    }
    IncomeContent(
        state = state,
        onBack = onBack,
        onRetry = viewModel::retry,
        onSelectPeriod = viewModel::selectPeriod,
        onSelectBranch = viewModel::selectBranch,
        onSelectSettlement = viewModel::selectSettlement,
        onLoadMore = viewModel::loadMore,
        onOpenRequest = onOpenRequest,
    )
}

@Composable
private fun IncomeContent(
    state: IncomeUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onSelectPeriod: (IncomePeriod) -> Unit,
    onSelectBranch: (String?) -> Unit,
    onSelectSettlement: (SettlementFilter) -> Unit,
    onLoadMore: () -> Unit,
    onOpenRequest: (String) -> Unit,
) {
    AccountScaffold(title = stringResource(R.string.income_title), onBack = onBack) {
        Filters(state.filters, state.branches, onSelectPeriod, onSelectBranch, onSelectSettlement)

        val totals = state.totals
        val error = state.loadError
        when {
            error != null -> LoadErrorNotice(error, onRetry = onRetry)
            totals == null || state.isLoading -> Box(Modifier.fillMaxWidth().padding(vertical = 24.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Navy800, strokeWidth = 2.dp, modifier = Modifier.size(24.dp))
            }
            else -> {
                TotalsCard(totals)
                if (state.entries.isEmpty()) {
                    Text(stringResource(R.string.income_empty), style = MaterialTheme.typography.bodyMedium, color = Slate500)
                }
                val showBranch = state.branches.size > 1 && state.filters.branchId == null
                state.entries.forEach { entry ->
                    EntryCard(entry, showBranch = showBranch, onClick = { onOpenRequest(entry.requestId) })
                }
                if (state.canLoadMore) {
                    OutlineActionButton(
                        text = stringResource(R.string.income_load_more),
                        onClick = onLoadMore,
                        loading = state.isLoadingMore,
                    )
                }
                state.loadMoreError?.let { Text(it.message(), style = MaterialTheme.typography.bodySmall, color = ErrorRed) }
            }
        }
    }
}

@Composable
private fun Filters(
    filters: IncomeFilters,
    branches: List<IncomeBranch>,
    onSelectPeriod: (IncomePeriod) -> Unit,
    onSelectBranch: (String?) -> Unit,
    onSelectSettlement: (SettlementFilter) -> Unit,
) {
    ChipRow {
        IncomePeriod.entries.forEach { period ->
            FilterPill(periodLabel(period), selected = filters.period == period, onClick = { onSelectPeriod(period) })
        }
    }
    // Con una sola sucursal no hay nada que elegir.
    if (branches.size > 1) {
        ChipRow {
            FilterPill(stringResource(R.string.income_all_branches), selected = filters.branchId == null, onClick = { onSelectBranch(null) })
            branches.forEach { branch ->
                FilterPill(branch.name, selected = filters.branchId == branch.id, onClick = { onSelectBranch(branch.id) })
            }
        }
    }
    ChipRow {
        SettlementFilter.entries.forEach { filter ->
            FilterPill(settlementLabel(filter), selected = filters.settlement == filter, onClick = { onSelectSettlement(filter) })
        }
    }
}

@Composable
private fun ChipRow(content: @Composable () -> Unit) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
    ) { content() }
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
private fun periodLabel(period: IncomePeriod): String = stringResource(
    when (period) {
        IncomePeriod.ThisMonth -> R.string.income_period_this_month
        IncomePeriod.LastMonth -> R.string.income_period_last_month
        IncomePeriod.Last7Days -> R.string.income_period_last_7_days
        IncomePeriod.All -> R.string.income_period_all
    },
)

@Composable
private fun settlementLabel(filter: SettlementFilter): String = stringResource(
    when (filter) {
        SettlementFilter.Any -> R.string.income_settlement_any
        SettlementFilter.Pending -> R.string.income_settlement_pending
        SettlementFilter.Settled -> R.string.income_settlement_settled
    },
)

@Composable
private fun TotalsCard(totals: IncomeTotals) {
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Navy900)
            .padding(20.dp),
    ) {
        Text(stringResource(R.string.income_net), style = MaterialTheme.typography.labelLarge, color = Navy200)
        Text(MoneyRules.format(totals.netCents), style = MaterialTheme.typography.headlineMedium, color = White)
        Text(
            stringResource(R.string.income_totals_line, MoneyRules.format(totals.grossCents), MoneyRules.format(totals.commissionCents)) +
                " · " + servicesCount(totals.services),
            style = MaterialTheme.typography.bodySmall,
            color = Navy200,
        )
        HorizontalDivider(color = White.copy(alpha = 0.15f))
        TotalRow(stringResource(R.string.income_commission_owed), totals.commissionOwedCents, highlight = totals.commissionOwedCents > 0)
        TotalRow(stringResource(R.string.income_pending_settlement), totals.pendingSettlementCents, highlight = false)
    }
}

@Composable
private fun TotalRow(label: String, cents: Long, highlight: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = White, modifier = Modifier.weight(1f))
        Text(
            MoneyRules.format(cents),
            style = MaterialTheme.typography.titleMedium,
            color = if (highlight) Orange500 else White,
        )
    }
}

@Composable
private fun servicesCount(count: Int): String =
    if (count == 1) stringResource(R.string.income_services_one) else stringResource(R.string.income_services, count)

@Composable
private fun EntryCard(entry: IncomeEntry, showBranch: Boolean, onClick: () -> Unit) {
    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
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
                    entry.category,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = Navy900,
                )
                Text(
                    listOfNotNull(
                        entry.clientName.takeIf { it.isNotBlank() },
                        (entry.completedAt ?: entry.lastPaymentAt)?.let(::formatDate),
                        entry.branchName.takeIf { showBranch && it.isNotBlank() },
                    ).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = Slate500,
                )
            }
            Icon(painterResource(R.drawable.ic_chevron_right), contentDescription = null, tint = Slate500, modifier = Modifier.size(20.dp))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            AmountColumn(stringResource(R.string.income_gross), entry.grossCents, Modifier.weight(1f))
            AmountColumn(stringResource(R.string.income_commission), entry.commissionCents, Modifier.weight(1f))
            AmountColumn(stringResource(R.string.income_net_short), entry.netCents, Modifier.weight(1f), bold = true)
        }
        SettlementPill(entry)
    }
}

@Composable
private fun AmountColumn(label: String, cents: Long, modifier: Modifier = Modifier, bold: Boolean = false) {
    Column(modifier) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = Slate500)
        Text(
            MoneyRules.format(cents),
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal),
            color = Navy900,
        )
    }
}

@Composable
private fun SettlementPill(entry: IncomeEntry) {
    val (text, color) = if (entry.settled) {
        stringResource(R.string.income_settled) to SuccessGreen
    } else {
        stringResource(R.string.income_commission_pending, MoneyRules.format(entry.commissionOwedCents)) to Orange500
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

private val DateFormat = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.forLanguageTag("es-MX"))

private fun formatDate(instant: Instant): String = DateFormat.format(instant.atZone(ZoneId.systemDefault())).replace(".", "")

/** Entrada a Ingresos en el inicio del proveedor; solo la ven el dueño y el gerente. */
@Composable
fun IncomeHomeCard(onOpen: () -> Unit, modifier: Modifier = Modifier, viewModel: IncomeAccessViewModel = hiltViewModel()) {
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
        Icon(painterResource(R.drawable.ic_payments), contentDescription = null, tint = Navy900, modifier = Modifier.size(22.dp))
        Column(Modifier.weight(1f)) {
            Text(
                stringResource(R.string.income_home_title),
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = Navy900,
            )
            Text(stringResource(R.string.income_home_subtitle), style = MaterialTheme.typography.bodySmall, color = Slate500)
        }
        Icon(painterResource(R.drawable.ic_chevron_right), contentDescription = null, tint = Slate500, modifier = Modifier.size(20.dp))
    }
}

@Preview(widthDp = 390, heightDp = 900)
@Composable
private fun IncomePreview() {
    val entries = listOf(
        IncomeEntry("170", "2", "Matriz", "Plomería", "Ana López", Instant.parse("2026-11-20T18:00:00Z"), 1, 50_000, 7_500, 42_500, 7_500, false, null),
        IncomeEntry("168", "3", "Norte", "Electricidad", "Luis Pérez", Instant.parse("2026-11-18T18:00:00Z"), 2, 80_000, 12_000, 68_000, 0, true, null),
    )
    FixoraTheme {
        IncomeContent(
            state = IncomeUiState(
                isLoading = false,
                branches = listOf(IncomeBranch("2", "Matriz"), IncomeBranch("3", "Norte")),
                totals = IncomeTotals(2, 3, 130_000, 19_500, 110_500, 7_500, 42_500),
                entries = entries,
                page = 1,
                totalPages = 2,
            ),
            onBack = {}, onRetry = {}, onSelectPeriod = {}, onSelectBranch = {}, onSelectSettlement = {}, onLoadMore = {}, onOpenRequest = {},
        )
    }
}
