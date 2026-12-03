package com.fixora.app.feature.services.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.viewModelScope
import com.fixora.app.R
import com.fixora.app.core.designsystem.theme.FixoraTheme
import com.fixora.app.core.designsystem.theme.Mist200
import com.fixora.app.core.designsystem.theme.Navy900
import com.fixora.app.core.designsystem.theme.Orange500
import com.fixora.app.core.designsystem.theme.White
import com.fixora.app.core.network.ApiResult
import com.fixora.app.feature.services.data.PendingAppointmentsSource
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Citas por aprobar para el ícono del inicio del proveedor (ANDROID-58). Se consulta mientras el
 * inicio está a la vista; si falla se queda el último número.
 */
@HiltViewModel
class PendingAppointmentsViewModel @Inject constructor(
    private val source: PendingAppointmentsSource,
) : ViewModel() {
    private val _count = MutableStateFlow(0)
    val count: StateFlow<Int> = _count.asStateFlow()

    private var watcher: Job? = null

    fun start() {
        if (watcher?.isActive == true) return
        watcher = viewModelScope.launch {
            while (isActive) {
                (source.count() as? ApiResult.Success)?.let { _count.value = it.data }
                delay(INTERVAL_MS)
            }
        }
    }

    fun stop() {
        watcher?.cancel()
        watcher = null
    }

    companion object {
        /** Una cita nueva también llega como notificación; esto solo mantiene el número al día. */
        const val INTERVAL_MS = 30_000L
    }
}

/** Calendario con el número de citas por aprobar; sin citas pendientes no aparece. */
@Composable
fun PendingAppointmentsButton(onOpen: () -> Unit, modifier: Modifier = Modifier, viewModel: PendingAppointmentsViewModel = hiltViewModel()) {
    val count by viewModel.count.collectAsState()
    LifecycleResumeEffect(Unit) {
        viewModel.start()
        onPauseOrDispose { viewModel.stop() }
    }
    PendingAppointmentsButtonContent(count, onOpen, modifier)
}

@Composable
internal fun PendingAppointmentsButtonContent(count: Int, onOpen: () -> Unit, modifier: Modifier = Modifier) {
    if (count <= 0) return
    val description = pluralStringResource(R.plurals.appointments_pending_badge, count, count)
    Box(modifier.size(48.dp)) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(44.dp)
                .align(Alignment.Center)
                .clip(CircleShape)
                .background(White)
                .border(1.dp, Orange500.copy(alpha = 0.5f), CircleShape)
                .clickable(role = Role.Button, onClick = onOpen)
                .semantics { contentDescription = description },
        ) {
            Icon(painterResource(R.drawable.ic_calendar), contentDescription = null, tint = Navy900, modifier = Modifier.size(22.dp))
        }
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = 2.dp, y = (-2).dp)
                .sizeIn(minWidth = 20.dp, minHeight = 20.dp)
                .background(Orange500, CircleShape)
                .border(2.dp, White, CircleShape)
                .padding(horizontal = 4.dp),
        ) {
            Text(
                if (count > 99) "99+" else count.toString(),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 11.sp),
                color = White,
            )
        }
    }
}

@Preview
@Composable
private fun PendingAppointmentsButtonPreview() {
    FixoraTheme {
        Box(Modifier.background(White).padding(12.dp)) {
            PendingAppointmentsButtonContent(count = 2, onOpen = {})
        }
    }
}
