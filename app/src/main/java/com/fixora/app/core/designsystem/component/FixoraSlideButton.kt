package com.fixora.app.core.designsystem.component

import androidx.compose.animation.core.animate
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.fixora.app.R
import com.fixora.app.core.designsystem.theme.FixoraTheme
import com.fixora.app.core.designsystem.theme.Orange200
import com.fixora.app.core.designsystem.theme.Orange500
import com.fixora.app.core.designsystem.theme.White
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

private val TrackHeight = 58.dp
private val ThumbPadding = 4.dp
private val ThumbSize = TrackHeight - ThumbPadding * 2

/** Cuándo un deslizado cuenta como confirmación. */
object SlideRules {
    /** Hay que llevar el círculo casi hasta el final (85 %). */
    const val CONFIRM_FRACTION = 0.85f

    fun confirms(offset: Float, maxOffset: Float): Boolean = maxOffset > 0f && offset >= maxOffset * CONFIRM_FRACTION

    fun progress(offset: Float, maxOffset: Float): Float = if (maxOffset > 0f) (offset / maxOffset).coerceIn(0f, 1f) else 0f
}

/**
 * Botón de deslizar estilo Uber (ANDROID-70): se arrastra el círculo hasta el final para confirmar
 * una acción importante, así no se activa con un toque accidental (por ejemplo mientras se maneja).
 * Si se suelta antes, regresa. Con [loading] el círculo se queda al final con un indicador y regresa
 * cuando termina. Con TalkBack se activa con un doble toque, como cualquier botón.
 */
@Composable
fun FixoraSlideButton(
    text: String,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
) {
    val density = LocalDensity.current
    val active = enabled && !loading
    val currentOnConfirm by rememberUpdatedState(onConfirm)
    val isLoading by rememberUpdatedState(loading)
    var trackWidth by remember { mutableIntStateOf(0) }
    var offset by remember { mutableFloatStateOf(0f) }
    val maxOffset = (trackWidth - with(density) { (ThumbSize + ThumbPadding * 2).toPx() }).coerceAtLeast(0f)
    val progress = SlideRules.progress(offset, maxOffset)

    // Al terminar la acción (o si falló) el círculo regresa al inicio; con otro texto, también.
    LaunchedEffect(loading, text) {
        if (!loading && offset > 0f) animate(offset, 0f) { value, _ -> offset = value }
    }

    Box(
        contentAlignment = Alignment.CenterStart,
        modifier = modifier
            .fillMaxWidth()
            .height(TrackHeight)
            .shadow(if (active) 6.dp else 0.dp, CircleShape)
            .clip(CircleShape)
            .background(if (enabled) Orange500 else Orange200)
            .onSizeChanged { trackWidth = it.width }
            .semantics {
                role = Role.Button
                contentDescription = text
                if (active) {
                    onClick(label = text) {
                        currentOnConfirm()
                        true
                    }
                } else {
                    disabled()
                }
            },
    ) {
        // Lo recorrido se aclara detrás del círculo.
        Box(
            Modifier
                .fillMaxHeight()
                .width(with(density) { offset.toDp() } + ThumbSize + ThumbPadding * 2)
                .background(White.copy(alpha = 0.18f), CircleShape),
        )
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium,
            color = White,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = ThumbSize + 16.dp, end = 20.dp)
                .alpha(if (loading) 0f else 1f - progress),
        )
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .offset { IntOffset(offset.roundToInt(), 0) }
                .padding(ThumbPadding)
                .size(ThumbSize)
                .background(White, CircleShape)
                .draggable(
                    state = rememberDraggableState { delta -> offset = (offset + delta).coerceIn(0f, maxOffset) },
                    orientation = Orientation.Horizontal,
                    enabled = active,
                    onDragStopped = {
                        if (SlideRules.confirms(offset, maxOffset)) {
                            animate(offset, maxOffset) { value, _ -> offset = value }
                            currentOnConfirm()
                            // Si la acción no se quedó cargando (por ejemplo falló al instante), regresa.
                            delay(700)
                            if (!isLoading) animate(offset, 0f) { value, _ -> offset = value }
                        } else {
                            animate(offset, 0f) { value, _ -> offset = value }
                        }
                    },
                ),
        ) {
            if (loading) {
                CircularProgressIndicator(color = Orange500, strokeWidth = 2.5.dp, modifier = Modifier.size(24.dp))
            } else {
                Icon(
                    painterResource(R.drawable.ic_arrow_forward),
                    contentDescription = null,
                    tint = if (enabled) Orange500 else Orange200,
                    modifier = Modifier.size(24.dp),
                )
            }
        }
    }
}

@Preview(widthDp = 360)
@Composable
private fun FixoraSlideButtonPreview() {
    FixoraTheme {
        Box(Modifier.padding(16.dp)) {
            FixoraSlideButton(text = "Desliza para iniciar el traslado", onConfirm = {})
        }
    }
}
