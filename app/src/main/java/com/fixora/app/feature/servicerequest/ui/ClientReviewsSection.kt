package com.fixora.app.feature.servicerequest.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.fixora.app.R
import com.fixora.app.core.designsystem.theme.FixoraTheme
import com.fixora.app.core.designsystem.theme.Mist50
import com.fixora.app.core.designsystem.theme.Navy900
import com.fixora.app.core.designsystem.theme.Slate500
import com.fixora.app.feature.providerprofile.ui.Stars
import com.fixora.app.feature.servicerequest.domain.ClientReviewLine
import java.util.Locale

/**
 * Lo que dijeron otros proveedores del cliente, antes de aceptar (ANDROID-29): su promedio y los
 * últimos comentarios. Sin reseñas no ocupa lugar.
 */
@Composable
fun ClientReviewsSection(rating: Double, reviewsCount: Int, reviews: List<ClientReviewLine>, modifier: Modifier = Modifier) {
    if (reviewsCount == 0 || reviews.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                stringResource(R.string.client_reviews_title),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = Navy900,
                modifier = Modifier.weight(1f),
            )
            Text(
                stringResource(R.string.client_reviews_summary, String.format(Locale.US, "%.1f", rating), reviewsCount),
                style = MaterialTheme.typography.labelMedium,
                color = Slate500,
            )
        }
        reviews.take(MAX_SHOWN).forEach { review ->
            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Mist50)
                    .padding(12.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        review.author.ifBlank { stringResource(R.string.client_reviews_author_unknown) },
                        style = MaterialTheme.typography.labelLarge,
                        color = Navy900,
                        modifier = Modifier.weight(1f),
                    )
                    Stars(rating = review.rating)
                }
                review.comment?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = Slate500) }
            }
        }
    }
}

/** Con 3 basta para darse una idea sin tapar los botones de aceptar y rechazar. */
private const val MAX_SHOWN = 3

@Preview(widthDp = 390)
@Composable
private fun ClientReviewsPreview() {
    FixoraTheme {
        ClientReviewsSection(
            rating = 4.2,
            reviewsCount = 6,
            reviews = listOf(
                ClientReviewLine(5, "Muy amable y pagó a tiempo.", "Luis P.", null),
                ClientReviewLine(3, null, "Plomería D.", null),
            ),
        )
    }
}
