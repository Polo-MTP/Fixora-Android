package com.fixora.app.feature.services.ui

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
import com.fixora.app.core.designsystem.theme.White
import com.fixora.app.core.ui.message
import com.fixora.app.feature.account.ui.components.LoadErrorNotice
import com.fixora.app.feature.history.ui.Pill
import com.fixora.app.feature.history.ui.RequestStatusPill
import com.fixora.app.feature.history.ui.historyDateTime
import com.fixora.app.feature.home.ui.components.TabTitle
import com.fixora.app.feature.payment.domain.MoneyRules
import com.fixora.app.feature.payment.ui.OutlineActionButton
import com.fixora.app.feature.servicerequest.domain.RequestStatus
import com.fixora.app.feature.servicerequest.domain.ServiceRequest
import com.fixora.app.feature.services.domain.ServiceGroup
import com.fixora.app.feature.services.domain.ServiceRules
import java.time.Instant

/** Pestaña Servicios del técnico (ANDROID-45). */
@Composable
fun ServicesTab(
    onOpenRequest: (requestId: String, needsResponse: Boolean) -> Unit,
    viewModel: ServicesViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsState()
    LifecycleResumeEffect(Unit) {
        viewModel.refresh()
        onPauseOrDispose { }
    }
    ServicesContent(
        state = state,
        onSelect = viewModel::select,
        onRetry = viewModel::retry,
        onLoadMore = viewModel::loadMore,
        onOpen = { onOpenRequest(it.id, ServiceRules.needsResponse(it)) },
    )
}

@Composable
private fun ServicesContent(
    state: ServicesUiState,
    onSelect: (ServiceGroup) -> Unit,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
    onOpen: (ServiceRequest) -> Unit,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 20.dp),
    ) {
        TabTitle(stringResource(R.string.tab_services))
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        ) {
            ServiceGroup.entries.forEach { group ->
                GroupPill(groupLabel(group, state.pendingCount), selected = state.selected == group, onClick = { onSelect(group) })
            }
        }
        val current = state.current
        val error = current.error
        when {
            error != null -> LoadErrorNotice(error, onRetry = onRetry)
            current.isLoading -> Box(Modifier.fillMaxWidth().padding(vertical = 24.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Navy800, strokeWidth = 2.dp, modifier = Modifier.size(24.dp))
            }
            current.items.isEmpty() -> Text(emptyMessage(state.selected), style = MaterialTheme.typography.bodyMedium, color = Slate500)
            else -> {
                current.items.forEach { request -> ServiceCard(request, onClick = { onOpen(request) }) }
                if (current.canLoadMore) {
                    OutlineActionButton(text = stringResource(R.string.history_load_more), onClick = onLoadMore, loading = current.isLoadingMore)
                }
                current.loadMoreError?.let { Text(it.message(), style = MaterialTheme.typography.bodySmall, color = ErrorRed) }
            }
        }
    }
}

@Composable
private fun GroupPill(text: String, selected: Boolean, onClick: () -> Unit) {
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
private fun groupLabel(group: ServiceGroup, pendingCount: Int?): String = when (group) {
    ServiceGroup.Pending -> if (pendingCount != null && pendingCount > 0) {
        stringResource(R.string.services_group_pending_count, pendingCount)
    } else {
        stringResource(R.string.services_group_pending)
    }
    ServiceGroup.Active -> stringResource(R.string.services_group_active)
    ServiceGroup.History -> stringResource(R.string.services_group_history)
}

@Composable
private fun emptyMessage(group: ServiceGroup): String = stringResource(
    when (group) {
        ServiceGroup.Pending -> R.string.services_empty_pending
        ServiceGroup.Active -> R.string.services_empty_active
        ServiceGroup.History -> R.string.services_empty_history
    },
)

@Composable
private fun ServiceCard(request: ServiceRequest, onClick: () -> Unit) {
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(White)
            .border(1.dp, if (request.isEmergency && request.status == RequestStatus.Pending) Orange500 else Mist200, RoundedCornerShape(16.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    listOfNotNull(
                        request.categoryName.ifBlank { null },
                        stringResource(R.string.history_emergency).takeIf { request.isEmergency },
                    ).joinToString(" · "),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = Navy900,
                )
                Text(
                    listOf(request.clientName, request.zone).filter(String::isNotBlank).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = Slate500,
                )
                ServiceRules.shownDate(request)?.let { date ->
                    val text = historyDateTime(date)
                    Text(
                        if (request.status == RequestStatus.Scheduled) stringResource(R.string.services_appointment, text) else text,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (request.status == RequestStatus.Scheduled) Navy800 else Slate500,
                    )
                }
            }
            Icon(painterResource(R.drawable.ic_chevron_right), contentDescription = null, tint = Slate500, modifier = Modifier.size(20.dp))
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (request.status == RequestStatus.Pending) {
                Pill(stringResource(R.string.services_status_pending), Orange500)
            } else {
                RequestStatusPill(request.status)
            }
            Box(Modifier.weight(1f))
            request.totalCents.takeIf { it > 0 && request.status !in ClosedWithoutCharge }?.let {
                Text(MoneyRules.format(it), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = Navy900)
            }
        }
    }
}

private val ClosedWithoutCharge = setOf(RequestStatus.Canceled, RequestStatus.Expired)

@Preview(widthDp = 390, heightDp = 844)
@Composable
private fun ServicesPreview() {
    fun request(id: String, status: RequestStatus, emergency: Boolean = false, scheduled: Instant? = null) = ServiceRequest(
        id = id, status = status, isEmergency = emergency, description = "", categoryName = "Plomería", clientName = "Ana López",
        clientRating = 4.8, zone = "Centro, Torreón", basePrice = "450.00", photoUrls = emptyList(),
        createdAt = Instant.parse("2026-11-28T18:00:00Z"), expiresAt = null, scheduledAt = scheduled, technicianName = null,
    )
    FixoraTheme {
        ServicesContent(
            state = ServicesUiState(
                selected = ServiceGroup.Active,
                groups = mapOf(
                    ServiceGroup.Pending to GroupState(isLoading = false, items = listOf(request("1", RequestStatus.Pending, emergency = true)), page = 1, totalPages = 1),
                    ServiceGroup.Active to GroupState(
                        isLoading = false,
                        items = listOf(
                            request("2", RequestStatus.OnTheWay),
                            request("3", RequestStatus.Scheduled, scheduled = Instant.parse("2026-11-30T16:00:00Z")),
                        ),
                        page = 1,
                        totalPages = 1,
                    ),
                ),
            ),
            onSelect = {}, onRetry = {}, onLoadMore = {}, onOpen = {},
        )
    }
}
