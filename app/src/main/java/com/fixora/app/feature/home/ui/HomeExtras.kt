package com.fixora.app.feature.home.ui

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.fixora.app.R
import com.fixora.app.core.designsystem.theme.FixoraTheme
import com.fixora.app.core.designsystem.theme.Mist200
import com.fixora.app.core.designsystem.theme.Navy200
import com.fixora.app.core.designsystem.theme.Navy900
import com.fixora.app.core.designsystem.theme.Orange500
import com.fixora.app.core.designsystem.theme.Slate500
import com.fixora.app.core.designsystem.theme.SuccessGreen
import com.fixora.app.core.designsystem.theme.White
import com.fixora.app.feature.home.domain.ActivePhase
import com.fixora.app.feature.home.domain.ActiveService
import com.fixora.app.feature.home.domain.Recommendation
import com.fixora.app.feature.home.domain.RecentBusiness
import com.fixora.app.feature.history.ui.historyDate
import com.fixora.app.feature.map.ui.serviceIcon
import com.fixora.app.feature.payment.domain.MoneyRules
import java.util.Locale

// --- Servicio en curso -------------------------------------------------------------------------

/** Banner del servicio en curso (ANDROID-36): sin servicio no ocupa lugar. */
@Composable
fun ActiveServiceBanner(
    onOpen: (requestId: String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ActiveServiceViewModel = hiltViewModel(),
) {
    val active by viewModel.active.collectAsState()
    LifecycleResumeEffect(Unit) {
        viewModel.refresh()
        onPauseOrDispose { }
    }
    active?.let { ActiveServiceCard(it, onClick = { onOpen(it.requestId) }, modifier = modifier) }
}

@Composable
private fun ActiveServiceCard(service: ActiveService, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val who = service.technicianName ?: service.providerName
    val title = when (service.phase) {
        // ANDROID-60: una solicitud a un negocio espera su respuesta; solo la emergencia busca técnico.
        ActivePhase.Searching -> when {
            service.isEmergency -> stringResource(R.string.active_service_searching)
            service.providerName != null -> stringResource(R.string.active_service_waiting_named, service.providerName)
            else -> stringResource(R.string.active_service_waiting)
        }
        ActivePhase.Assigned -> who?.let { stringResource(R.string.active_service_assigned_named, it) } ?: stringResource(R.string.active_service_assigned)
        ActivePhase.OnTheWay -> who?.let { stringResource(R.string.active_service_on_the_way_named, it) } ?: stringResource(R.string.active_service_on_the_way)
        ActivePhase.Arrived -> who?.let { stringResource(R.string.active_service_arrived_named, it) } ?: stringResource(R.string.active_service_arrived)
    }
    val detail = listOfNotNull(
        service.categoryName.takeIf { it.isNotBlank() },
        stringResource(R.string.active_service_emergency).takeIf { service.isEmergency },
        stringResource(R.string.active_service_more, service.activeCount - 1).takeIf { service.activeCount > 1 },
    ).joinToString(" · ")
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Navy900)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(16.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(42.dp)
                .background(Orange500.copy(alpha = 0.18f), CircleShape),
        ) {
            Icon(painterResource(R.drawable.ic_vehicle), contentDescription = null, tint = Orange500, modifier = Modifier.size(22.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = White)
            if (detail.isNotBlank()) Text(detail, style = MaterialTheme.typography.bodySmall, color = Navy200)
        }
        Icon(painterResource(R.drawable.ic_chevron_right), contentDescription = null, tint = White, modifier = Modifier.size(20.dp))
    }
}

// --- Recomendados -----------------------------------------------------------------------------

/** Servicios recomendados cerca del cliente (ANDROID-36, API-47), en una fila que se desliza. */
@Composable
fun RecommendedSection(
    onOpenProvider: (branchId: String, distanceKm: String, categoryId: String?) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: RecommendationsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsState()
    LifecycleResumeEffect(Unit) {
        viewModel.refresh()
        onPauseOrDispose { }
    }
    RecommendedContent(state, onOpenProvider, modifier)
}

@Composable
private fun RecommendedContent(
    state: RecommendationsUiState,
    onOpenProvider: (String, String, String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    // Mientras carga la primera vez o si falla no se muestra nada: el inicio sirve sin esto.
    if (state.items.isEmpty() && !state.noOrigin) return
    Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = modifier.fillMaxWidth()) {
        Text(
            stringResource(R.string.recommended_title),
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color = Navy900,
        )
        if (state.items.isEmpty()) {
            Text(stringResource(R.string.recommended_no_origin), style = MaterialTheme.typography.bodyMedium, color = Slate500)
        } else {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState()),
            ) {
                state.items.forEach { item ->
                    RecommendationCard(item, onClick = { onOpenProvider(item.branchId, formatKm(item.distanceKm), item.categoryId) })
                }
            }
        }
    }
}

@Composable
private fun RecommendationCard(item: Recommendation, onClick: () -> Unit) {
    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .width(200.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(White)
            .border(1.dp, Mist200, RoundedCornerShape(16.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(34.dp)
                    .background(Navy900.copy(alpha = 0.06f), CircleShape),
            ) {
                Icon(
                    painterResource(serviceIcon(item.iconKey.orEmpty(), item.categoryName)),
                    contentDescription = null,
                    tint = Navy900,
                    modifier = Modifier.size(18.dp),
                )
            }
            Text(
                item.categoryName,
                style = MaterialTheme.typography.labelLarge,
                color = Navy900,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
        }
        Text(
            item.businessName.ifBlank { item.branchName },
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = Navy900,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            listOfNotNull(
                stringResource(R.string.map_provider_distance, formatKm(item.distanceKm)),
                if (item.reviewsCount > 0) "★ ${String.format(Locale.US, "%.1f", item.ratingAvg)}" else stringResource(R.string.recommended_new),
            ).joinToString(" · "),
            style = MaterialTheme.typography.bodySmall,
            color = Slate500,
        )
        if (item.basePriceCents > 0) {
            Text(
                stringResource(R.string.recommended_from_price, MoneyRules.format(item.basePriceCents)),
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = Navy900,
            )
        }
        if (item.onlineNow || !item.openNow) {
            val (text, color) = if (item.onlineNow) {
                stringResource(R.string.recommended_online_now) to SuccessGreen
            } else {
                stringResource(R.string.recommended_closed_now) to Slate500
            }
            Text(
                text,
                style = MaterialTheme.typography.labelMedium,
                color = color,
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(color.copy(alpha = 0.1f))
                    .padding(horizontal = 8.dp, vertical = 3.dp),
            )
        }
    }
}

// --- Últimos negocios -------------------------------------------------------------------------

/**
 * Los negocios a los que ya les pidió servicio (ANDROID-47), para volver a pedirles: abre su ficha
 * con el último servicio que les pidió. Si no hay ninguno, no aparece.
 */
@Composable
fun RecentBusinessesSection(
    onOpenProvider: (branchId: String, distanceKm: String?, categoryId: String?) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: RecentBusinessesViewModel = hiltViewModel(),
) {
    val items by viewModel.items.collectAsState()
    LifecycleResumeEffect(Unit) {
        viewModel.refresh()
        onPauseOrDispose { }
    }
    RecentBusinessesContent(items, onOpen = { onOpenProvider(it.branchId, null, it.categoryId) }, modifier = modifier)
}

@Composable
private fun RecentBusinessesContent(items: List<RecentBusiness>, onOpen: (RecentBusiness) -> Unit, modifier: Modifier = Modifier) {
    if (items.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = modifier.fillMaxWidth()) {
        Text(
            stringResource(R.string.recent_businesses_title),
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color = Navy900,
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.horizontalScroll(rememberScrollState()),
        ) {
            items.forEach { item -> RecentBusinessCard(item, onClick = { onOpen(item) }) }
        }
    }
}

@Composable
private fun RecentBusinessCard(item: RecentBusiness, onClick: () -> Unit) {
    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .width(180.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(White)
            .border(1.dp, Mist200, RoundedCornerShape(16.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(14.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(34.dp)
                .background(Orange500.copy(alpha = 0.12f), CircleShape),
        ) {
            Icon(painterResource(serviceIcon("", item.categoryName)), contentDescription = null, tint = Orange500, modifier = Modifier.size(18.dp))
        }
        Text(
            item.name,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = Navy900,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            listOfNotNull(item.categoryName.ifBlank { null }, item.lastAt?.let(::historyDate)).joinToString(" · "),
            style = MaterialTheme.typography.bodySmall,
            color = Slate500,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            stringResource(R.string.recent_businesses_again),
            style = MaterialTheme.typography.labelLarge,
            color = Navy900,
        )
    }
}

private fun formatKm(value: Double): String = String.format(Locale.US, "%.1f", value)

@Preview(widthDp = 390)
@Composable
private fun HomeExtrasPreview() {
    FixoraTheme {
        Column(Modifier.background(White).padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            ActiveServiceCard(
                ActiveService("170", ActivePhase.OnTheWay, false, "Plomería", "Juan", "Plomería Prueba", 1),
                onClick = {},
            )
            RecommendedContent(
                RecommendationsUiState(
                    items = listOf(
                        Recommendation("2", "Matriz", "Plomería Prueba", 1.2, 4.7, 3, "1", "Plomería", "plomeria", 35_000, true, true),
                        Recommendation("3", "Centro", "Luz Total", 2.8, 0.0, 0, "2", "Electricidad", "electricidad", 50_000, false, false),
                    ),
                ),
                onOpenProvider = { _, _, _ -> },
            )
            RecentBusinessesContent(
                listOf(
                    RecentBusiness("2", "Plomería Prueba", "1", "Plomería", java.time.Instant.parse("2026-11-20T18:00:00Z"), 3),
                    RecentBusiness("5", "Luz Total", "2", "Electricidad", java.time.Instant.parse("2026-10-02T18:00:00Z"), 1),
                ),
                onOpen = {},
            )
        }
    }
}
