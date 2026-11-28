package com.fixora.app.feature.servicerequest.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.fixora.app.R
import com.fixora.app.core.designsystem.theme.FixoraTheme
import com.fixora.app.core.designsystem.theme.Navy900
import com.fixora.app.core.designsystem.theme.Slate500
import com.fixora.app.feature.servicerequest.domain.ClientWarning
import java.util.Locale

private val WarningAmber = Color(0xFFB45309)

/**
 * Aviso al proveedor antes de aceptar (ANDROID-31): si el cliente tiene una marca, reportes
 * confirmados o en revisión, o una calificación baja. Solo los conteos, sin los motivos.
 */
@Composable
fun ClientWarningCard(warning: ClientWarning, modifier: Modifier = Modifier) {
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(WarningAmber.copy(alpha = 0.08f))
            .border(1.dp, WarningAmber.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
            .padding(16.dp)
            // Se lee en voz alta al aparecer, para que no pase desapercibido con TalkBack.
            .semantics { liveRegion = LiveRegionMode.Polite },
    ) {
        Icon(painterResource(R.drawable.ic_info), contentDescription = null, tint = WarningAmber, modifier = Modifier.size(22.dp))
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                stringResource(R.string.client_warning_title),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = WarningAmber,
            )
            if (warning.hasMark) WarningLine(stringResource(R.string.client_warning_mark))
            if (warning.confirmedReports > 0) {
                WarningLine(pluralStringResource(R.plurals.client_warning_confirmed, warning.confirmedReports, warning.confirmedReports))
            }
            if (warning.reportsInReview > 0) {
                WarningLine(pluralStringResource(R.plurals.client_warning_in_review, warning.reportsInReview, warning.reportsInReview))
            }
            warning.lowRating?.let {
                WarningLine(
                    stringResource(R.string.client_warning_low_rating, String.format(Locale.US, "%.1f", it), warning.reviewsCount),
                )
            }
            Text(stringResource(R.string.client_warning_hint), style = MaterialTheme.typography.bodySmall, color = Slate500)
        }
    }
}

@Composable
private fun WarningLine(text: String) {
    Text("• $text", style = MaterialTheme.typography.bodyMedium, color = Navy900)
}

@Preview(widthDp = 390)
@Composable
private fun ClientWarningPreview() {
    FixoraTheme {
        ClientWarningCard(ClientWarning(hasMark = true, confirmedReports = 2, reportsInReview = 1, lowRating = 2.4, reviewsCount = 5))
    }
}
