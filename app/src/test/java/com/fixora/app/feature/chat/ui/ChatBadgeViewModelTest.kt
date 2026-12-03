package com.fixora.app.feature.chat.ui

import androidx.lifecycle.SavedStateHandle
import com.fixora.app.core.network.ApiError
import com.fixora.app.core.network.ApiResult
import com.fixora.app.feature.chat.data.ChatMe
import com.fixora.app.feature.chat.data.ChatRepository
import com.fixora.app.feature.chat.domain.ChatEvent
import com.fixora.app.feature.chat.domain.ChatMessage
import com.fixora.app.feature.chat.domain.ChatPage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ChatBadgeViewModelTest {

    private val scheduler = TestCoroutineScheduler()

    private class FakeChat : ChatRepository {
        var unread = 0
        var fails = false
        var pages = 0
        override suspend fun page(requestId: String, before: String?, after: String?): ApiResult<ChatPage> {
            pages++
            if (fails) return ApiResult.Failure(ApiError.NoConnection)
            return ApiResult.Success(ChatPage(canSend = true, unreadCount = unread, messages = emptyList(), hasMore = false, nextBefore = null))
        }
        override suspend fun send(requestId: String, clientUuid: String, text: String?, replyToId: String?, photoKeys: List<String>): ApiResult<ChatMessage> =
            error("No se usa")
        override suspend fun markRead(requestId: String, upToMessageId: String) = ApiResult.Success(Unit)
        override suspend fun uploadPhoto(jpeg: ByteArray): ApiResult<String> = error("No se usa")
        override fun events(requestId: String): Flow<ChatEvent> = emptyFlow()
        override suspend fun me(): ChatMe? = null
    }

    private val chat = FakeChat()
    private lateinit var viewModel: ChatBadgeViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(StandardTestDispatcher(scheduler))
        viewModel = ChatBadgeViewModel(SavedStateHandle(mapOf("requestId" to "15")), chat)
    }

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun showsTheUnreadAndUpdatesWhileVisible() {
        chat.unread = 2
        viewModel.start()
        scheduler.runCurrent()
        assertEquals(2, viewModel.unread.value)

        chat.unread = 5
        scheduler.advanceTimeBy(ChatBadgeViewModel.INTERVAL_MS + 1)
        scheduler.runCurrent()
        assertEquals(5, viewModel.unread.value)
    }

    @Test
    fun stopsAskingWhenHiddenAndKeepsTheLastNumberIfItFails() {
        chat.unread = 1
        viewModel.start()
        scheduler.runCurrent()
        chat.fails = true
        scheduler.advanceTimeBy(ChatBadgeViewModel.INTERVAL_MS + 1)
        scheduler.runCurrent()
        assertEquals(1, viewModel.unread.value)

        viewModel.stop()
        val pages = chat.pages
        scheduler.advanceTimeBy(ChatBadgeViewModel.INTERVAL_MS * 3)
        scheduler.runCurrent()
        assertEquals(pages, chat.pages)
    }
}
