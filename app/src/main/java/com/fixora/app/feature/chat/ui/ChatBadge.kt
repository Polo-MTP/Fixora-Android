package com.fixora.app.feature.chat.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.viewModelScope
import com.fixora.app.R
import com.fixora.app.core.designsystem.theme.FixoraTheme
import com.fixora.app.core.designsystem.theme.Navy900
import com.fixora.app.core.designsystem.theme.Orange500
import com.fixora.app.core.designsystem.theme.White
import com.fixora.app.core.network.ApiResult
import com.fixora.app.feature.chat.data.ChatRepository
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
 * Mensajes sin leer del chat de la solicitud, para el botón flotante (ANDROID-54). Se consulta
 * mientras la pantalla está a la vista; si falla se queda el último número.
 */
@HiltViewModel
class ChatBadgeViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val chat: ChatRepository,
) : ViewModel() {
    private val requestId: String = checkNotNull(savedStateHandle["requestId"])

    private val _unread = MutableStateFlow(0)
    val unread: StateFlow<Int> = _unread.asStateFlow()

    private var watcher: Job? = null

    fun start() {
        if (watcher?.isActive == true) return
        watcher = viewModelScope.launch {
            while (isActive) {
                (chat.page(requestId) as? ApiResult.Success)?.let { _unread.value = it.data.unreadCount }
                delay(INTERVAL_MS)
            }
        }
    }

    fun stop() {
        watcher?.cancel()
        watcher = null
    }

    companion object {
        const val INTERVAL_MS = 10_000L
    }
}

/** Botón redondo del chat que flota sobre el mapa, con los mensajes sin leer (ANDROID-54). */
@Composable
fun ChatFloatingButton(onOpen: () -> Unit, modifier: Modifier = Modifier, viewModel: ChatBadgeViewModel = hiltViewModel()) {
    val unread by viewModel.unread.collectAsState()
    LifecycleResumeEffect(Unit) {
        viewModel.start()
        onPauseOrDispose { viewModel.stop() }
    }
    ChatFloatingButtonContent(unread, onOpen, modifier)
}

@Composable
internal fun ChatFloatingButtonContent(unread: Int, onOpen: () -> Unit, modifier: Modifier = Modifier) {
    val description = if (unread > 0) {
        pluralStringResource(R.plurals.chat_fab_unread, unread, unread)
    } else {
        stringResource(R.string.chat_open_technician)
    }
    Box(modifier) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(56.dp)
                .shadow(8.dp, CircleShape)
                .background(Navy900, CircleShape)
                .clickable(role = Role.Button, onClick = onOpen)
                .semantics { contentDescription = description },
        ) {
            Icon(painterResource(R.drawable.ic_chat), contentDescription = null, tint = White, modifier = Modifier.size(24.dp))
        }
        if (unread > 0) {
            Text(
                if (unread > 99) "99+" else unread.toString(),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = White,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 4.dp, y = (-4).dp)
                    .defaultMinSize(minWidth = 22.dp)
                    .background(Orange500, CircleShape)
                    .border(2.dp, White, CircleShape)
                    .padding(horizontal = 6.dp, vertical = 2.dp),
            )
        }
    }
}

@Preview
@Composable
private fun ChatFloatingButtonPreview() {
    FixoraTheme {
        Box(Modifier.padding(12.dp)) { ChatFloatingButtonContent(unread = 3, onOpen = {}) }
    }
}
