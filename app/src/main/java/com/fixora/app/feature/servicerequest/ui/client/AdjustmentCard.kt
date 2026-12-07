package com.fixora.app.feature.servicerequest.ui.client

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.fixora.app.R
import com.fixora.app.core.designsystem.component.FixoraPrimaryButton
import com.fixora.app.core.designsystem.theme.FixoraTheme
import com.fixora.app.core.designsystem.theme.Mist200
import com.fixora.app.core.designsystem.theme.Mist50
import com.fixora.app.core.designsystem.theme.Navy900
import com.fixora.app.core.designsystem.theme.Orange500
import com.fixora.app.core.designsystem.theme.Slate500
import com.fixora.app.core.designsystem.theme.White
import com.fixora.app.feature.availability.location.Coordinates
import com.fixora.app.feature.payment.domain.AdjustmentReason
import com.fixora.app.feature.payment.domain.AdjustmentStatus
import com.fixora.app.feature.payment.domain.MoneyRules
import com.fixora.app.feature.payment.domain.PriceAdjustment
import com.fixora.app.feature.payment.ui.OutlineActionButton
import com.fixora.app.feature.payment.ui.PriceBreakdownCard
import com.fixora.app.feature.payment.ui.adjustmentReasonLabel
import com.fixora.app.feature.servicerequest.domain.AdjustmentPreview
import com.fixora.app.feature.servicerequest.domain.RequestStatus
import com.fixora.app.feature.servicerequest.domain.ServiceRequest

/**
 * Ajustes de precio en el seguimiento del cliente (ANDROID-80): la propuesta que espera respuesta
 * arriba y, abajo, el desglose del precio plegado.
 */
@Composable
internal fun AdjustmentSection(
    request: ServiceRequest,
    responding: Boolean,
    onApprove: () -> Unit,
    onReject: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        val adjustment = request.pendingAdjustment
        val preview = request.adjustmentPreview
        if (adjustment != null && preview != null) {
            AdjustmentProposalCard(adjustment, preview, responding, onApprove, onReject)
        }
        PriceBreakdownToggle(request)
    }
}

/**
 * La propuesta del técnico: el motivo, el total de ahora tachado junto al nuevo y la diferencia, y
 * «Rechazar» y «Aceptar» lado a lado.
 */
@Composable
private fun AdjustmentProposalCard(
    adjustment: PriceAdjustment,
    preview: AdjustmentPreview,
    responding: Boolean,
    onApprove: () -> Unit,
    onReject: () -> Unit,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(White)
            .border(1.5.dp, Orange500.copy(alpha = 0.55f), RoundedCornerShape(20.dp))
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .background(Orange500.copy(alpha = 0.12f), CircleShape),
            ) {
                Icon(painterResource(R.drawable.ic_payments), contentDescription = null, tint = Orange500, modifier = Modifier.size(22.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.client_adjustment_card_title),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = Navy900,
                )
                Text(adjustmentReasonLabel(adjustment.reason), style = MaterialTheme.typography.bodySmall, color = Slate500)
            }
            Text(
                stringResource(R.string.client_adjustment_difference, MoneyRules.format(preview.differenceCents)),
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = Orange500,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Orange500.copy(alpha = 0.12f))
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            )
        }

        adjustment.description?.takeIf { it.isNotBlank() }?.let { description ->
            Text(
                "«$description»",
                style = MaterialTheme.typography.bodyMedium,
                color = Navy900,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Mist50)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
            )
        }

        val totals = stringResource(
            R.string.client_adjustment_totals_description,
            MoneyRules.format(preview.currentCents),
            MoneyRules.format(preview.newCents),
        )
        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.semantics(mergeDescendants = true) { contentDescription = totals },
        ) {
            Column {
                Text(stringResource(R.string.client_adjustment_current_total), style = MaterialTheme.typography.labelMedium, color = Slate500)
                Text(
                    MoneyRules.format(preview.currentCents),
                    style = MaterialTheme.typography.titleMedium.copy(textDecoration = TextDecoration.LineThrough),
                    color = Slate500,
                )
            }
            Icon(
                painterResource(R.drawable.ic_arrow_forward),
                contentDescription = null,
                tint = Slate500,
                modifier = Modifier
                    .padding(bottom = 4.dp)
                    .size(18.dp),
            )
            Column {
                Text(stringResource(R.string.client_adjustment_new_total_label), style = MaterialTheme.typography.labelMedium, color = Slate500)
                Text(
                    MoneyRules.format(preview.newCents),
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = Navy900,
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlineActionButton(
                text = stringResource(R.string.client_adjustment_reject),
                onClick = onReject,
                enabled = !responding,
                color = EmergencyRed,
                modifier = Modifier.weight(1f),
            )
            FixoraPrimaryButton(
                text = stringResource(R.string.client_adjustment_approve),
                onClick = onApprove,
                loading = responding,
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp),
            )
        }
    }
}

/** El total con un toque para ver u ocultar el desglose: precio base y cada ajuste. */
@Composable
private fun PriceBreakdownToggle(request: ServiceRequest) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .border(1.dp, Mist200, RoundedCornerShape(14.dp))
                .clickable(role = Role.Button) { expanded = !expanded }
                .padding(horizontal = 14.dp, vertical = 12.dp),
        ) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.client_payment_total), style = MaterialTheme.typography.labelMedium, color = Slate500)
                Text(
                    MoneyRules.format(request.totalCents),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = Navy900,
                )
            }
            Text(
                stringResource(if (expanded) R.string.client_price_breakdown_hide else R.string.client_price_breakdown_show),
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = Orange500,
            )
            Icon(
                painterResource(R.drawable.ic_chevron_right),
                contentDescription = null,
                tint = Orange500,
                modifier = Modifier
                    .size(20.dp)
                    .rotate(if (expanded) 270f else 90f),
            )
        }
        AnimatedVisibility(visible = expanded) {
            PriceBreakdownCard(request, totalLabel = stringResource(R.string.client_payment_total))
        }
    }
}

@Preview(widthDp = 390)
@Composable
private fun AdjustmentSectionPreview() {
    FixoraTheme {
        Box(Modifier.background(White).padding(16.dp)) {
            AdjustmentSection(
                request = ServiceRequest(
                    id = "31", status = RequestStatus.Arrived, isEmergency = false, description = "", categoryName = "Plomería",
                    clientName = "", clientRating = 0.0, zone = "", position = Coordinates(25.54, -103.41), basePrice = "350.00",
                    photoUrls = emptyList(), createdAt = null, expiresAt = null, scheduledAt = null, technicianName = "Juan Pérez",
                    adjustments = listOf(
                        PriceAdjustment("1", "150.00", AdjustmentReason.ExtraMaterials, "Hay que cambiar la llave de paso", AdjustmentStatus.Pending, null),
                    ),
                ),
                responding = false,
                onApprove = {},
                onReject = {},
            )
        }
    }
}
