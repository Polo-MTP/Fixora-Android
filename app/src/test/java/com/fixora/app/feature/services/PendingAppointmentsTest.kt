package com.fixora.app.feature.services

import com.fixora.app.core.network.ApiError
import com.fixora.app.core.network.ApiResult
import com.fixora.app.core.network.NetworkModule
import com.fixora.app.feature.services.data.ProviderServicesApi
import com.fixora.app.feature.services.data.RemotePendingAppointmentsSource
import com.fixora.app.feature.services.ui.PendingAppointmentsViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.MediaType.Companion.toMediaType
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import retrofit2.create
import java.util.concurrent.TimeUnit

@OptIn(ExperimentalCoroutinesApi::class)
class PendingAppointmentsTest {

    private val scheduler = TestCoroutineScheduler()
    private val server = MockWebServer()

    @Before
    fun setUp() {
        Dispatchers.setMain(StandardTestDispatcher(scheduler))
        server.start()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
        server.close()
    }

    @Test
    fun countsThePendingAppointmentsWithTheApiTotal() = runBlocking {
        server.enqueue(
            MockResponse.Builder().code(200).addHeader("Content-Type", "application/json")
                .body("""{"data":[],"pagination":{"page":1,"limit":1,"total":3,"total_pages":3}}""").build(),
        )
        val json = NetworkModule.provideJson()
        val api = Retrofit.Builder()
            .baseUrl(server.url("/api/"))
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create<ProviderServicesApi>()

        val count = (RemotePendingAppointmentsSource(api, json).count() as ApiResult.Success).data

        val url = checkNotNull(server.takeRequest(2, TimeUnit.SECONDS)).url
        assertEquals("pendiente", url.queryParameter("status"))
        assertEquals("true", url.queryParameter("scheduled"))
        assertEquals("1", url.queryParameter("limit"))
        assertEquals(3, count)
    }

    @Test
    fun updatesWhileVisibleAndKeepsTheLastNumberIfItFails() {
        var answer: ApiResult<Int> = ApiResult.Success(2)
        var calls = 0
        val viewModel = PendingAppointmentsViewModel { calls++; answer }

        viewModel.start()
        scheduler.runCurrent()
        assertEquals(2, viewModel.count.value)

        answer = ApiResult.Failure(ApiError.NoConnection)
        scheduler.advanceTimeBy(PendingAppointmentsViewModel.INTERVAL_MS + 1)
        scheduler.runCurrent()
        assertEquals(2, viewModel.count.value)

        answer = ApiResult.Success(0)
        scheduler.advanceTimeBy(PendingAppointmentsViewModel.INTERVAL_MS + 1)
        scheduler.runCurrent()
        assertEquals(0, viewModel.count.value)

        viewModel.stop()
        val before = calls
        scheduler.advanceTimeBy(PendingAppointmentsViewModel.INTERVAL_MS * 3)
        scheduler.runCurrent()
        assertEquals(before, calls)
    }
}
