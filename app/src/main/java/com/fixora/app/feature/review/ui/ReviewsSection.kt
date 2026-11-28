package com.fixora.app.feature.review.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.fixora.app.R
import com.fixora.app.core.designsystem.theme.ErrorRed
import com.fixora.app.core.designsystem.theme.FixoraTheme
import com.fixora.app.core.designsystem.theme.Mist200
import com.fixora.app.core.designsystem.theme.Navy200
import com.fixora.app.core.designsystem.theme.Navy900
import com.fixora.app.core.designsystem.theme.Slate500
import com.fixora.app.core.designsystem.theme.White
import com.fixora.app.core.network.ApiError
import com.fixora.app.core.ui.message
import com.fixora.app.feature.payment.ui.OutlineActionButton
import com.fixora.app.feature.providerprofile.domain.Review
import com.fixora.app.feature.providerprofile.ui.Stars
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Promedio y reseñas con «Ver más» (ANDROID-29). La usan la ficha pública del proveedor y su
 * pestaña Mi negocio: arriba el promedio grande y abajo cada reseña en su tarjeta.
 */
@Composable
fun ReviewsSection(
    rating: Double,
    reviewsCount: Int,
    reviews: List<Review>,
    hasMore: Boolean,
    isLoadingMore: Boolean,
    error: ApiError?,
    onMore: () -> Unit,
    modifier: Modifier = Modifier,
    now: Instant = Instant.now(),
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = modifier.fillMaxWidth()) {
        RatingSummary(rating, reviewsCount)
        reviews.forEach { ReviewCard(it, now) }
        if (hasMore) {
            Text(
                stringResource(R.string.provider_profile_reviews_latest, reviews.size, reviewsCount),
                style = MaterialTheme.typography.labelSmall,
                color = Slate500,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
            error?.let { Text(it.message(), style = MaterialTheme.typography.bodySmall, color = ErrorRed) }
            OutlineActionButton(text = stringResource(R.string.provider_profile_reviews_more), onClick = onMore, loading = isLoadingMore)
        }
    }
}

@Composable
private fun RatingSummary(rating: Double, reviewsCount: Int) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Navy900)
            .padding(horizontal = 20.dp, vertical = 18.dp),
    ) {
        Text(
            String.format(Locale.US, "%.1f", rating),
            style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
            color = White,
        )
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Stars(rating = rating.roundToInt(), size = 20.dp, emptyTint = White.copy(alpha = 0.25f))
            Text(
                pluralStringResource(R.plurals.provider_profile_reviews, reviewsCount, reviewsCount),
                style = MaterialTheme.typography.bodyMedium,
                color = Navy200,
            )
        }
    }
}

@Composable
private fun ReviewCard(review: Review, now: Instant) {
    val author = review.author.ifBlank { stringResource(R.string.provider_profile_review_author_unknown) }
    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(White)
            .border(1.dp, Mist200, RoundedCornerShape(16.dp))
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            val color = avatarColor(author)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(color.copy(alpha = 0.15f)),
            ) {
                Text(initials(author), style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = color)
            }
            Column(Modifier.weight(1f)) {
                Text(author, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = Navy900)
                review.createdAt?.let {
                    Text(relativeDate(it, now), style = MaterialTheme.typography.labelSmall, color = Slate500)
                }
            }
            Stars(rating = review.rating, size = 14.dp)
        }
        if (review.comment.isNotEmpty()) {
            Text(review.comment, style = MaterialTheme.typography.bodyMedium, color = Navy900)
        }
        if (review.photoUrls.isNotEmpty()) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                review.photoUrls.forEach { url ->
                    AsyncImage(
                        model = url,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(72.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Mist200),
                    )
                }
            }
        }
    }
}

/** Colores del círculo de iniciales: el mismo nombre siempre sale del mismo color. */
private val AvatarColors = listOf(
    Color(0xFF1A3556),
    Color(0xFF1E8E5A),
    Color(0xFFB45309),
    Color(0xFF6D28D9),
    Color(0xFF0E7490),
    Color(0xFFBE185D),
)

private fun avatarColor(name: String): Color = AvatarColors[abs(name.hashCode()) % AvatarColors.size]

private fun initials(name: String): String =
    name.split(" ").filter { it.isNotBlank() }.take(2).joinToString("") { it.first().uppercase() }.ifEmpty { "?" }

private val LongDate = DateTimeFormatter.ofPattern("d 'de' MMMM 'de' yyyy", Locale.forLanguageTag("es-MX"))

/** «Hoy», «Ayer», «Hace 3 días», «Hace 2 semanas»; después de un mes, la fecha completa. */
@Composable
private fun relativeDate(at: Instant, now: Instant): String {
    val days = Duration.between(at, now).toDays()
    return when {
        days < 1 -> stringResource(R.string.reviews_date_today)
        days < 2 -> stringResource(R.string.reviews_date_yesterday)
        days < 7 -> stringResource(R.string.reviews_date_days, days.toInt())
        days < 31 -> pluralStringResource(R.plurals.reviews_date_weeks, (days / 7).toInt(), (days / 7).toInt())
        else -> LongDate.format(at.atZone(ZoneId.systemDefault()))
    }
}

@Preview(widthDp = 390, heightDp = 900)
@Composable
private fun ReviewsSectionPreview() {
    val now = Instant.parse("2026-11-28T18:00:00Z")
    FixoraTheme {
        ReviewsSection(
            rating = 4.7,
            reviewsCount = 12,
            reviews = listOf(
                Review(5, "Llegó puntual y dejó todo limpio. Muy recomendable.", "Ana López", Instant.parse("2026-11-27T18:00:00Z")),
                Review(4, "Buen trabajo, solo tardó un poco más de lo dicho.", "Luis P.", Instant.parse("2026-11-20T18:00:00Z")),
                Review(5, "", "Carla M.", Instant.parse("2026-09-02T18:00:00Z")),
            ),
            hasMore = true,
            isLoadingMore = false,
            error = null,
            onMore = {},
            now = now,
        )
    }
}
