package com.fixora.app.feature.review.ui

import com.fixora.app.core.network.ApiError
import com.fixora.app.core.network.ApiResult
import com.fixora.app.feature.providerprofile.data.ProviderProfileRepository
import com.fixora.app.feature.providerprofile.domain.ProviderProfile
import com.fixora.app.feature.providerprofile.domain.Review
import com.fixora.app.feature.review.data.ReviewRepository
import com.fixora.app.feature.review.domain.RequestReviews
import com.fixora.app.feature.review.domain.ReviewsPage
import com.fixora.app.feature.review.domain.ServiceReview
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MyReviewsViewModelTest {

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun profile(count: Int, latest: List<Review>) = ProviderProfile(
        id = "2", name = "Matriz", businessName = "Plomería Prueba", independent = true, description = "",
        logoUrl = null, verified = true, plates = emptyList(), rating = 4.7, reviewsCount = count, totalJobs = 0,
        acceptingRequests = true, colony = "", municipality = "", position = null, schedules = emptyList(),
        services = emptyList(), works = emptyList(), certificates = emptyList(), latestReviews = latest,
    )

    private class FakeReviews : ReviewRepository {
        val pages = mutableListOf<Pair<String, Int>>()
        override suspend fun requestReviews(requestId: String): ApiResult<RequestReviews> = error("no se usa")
        override suspend fun uploadEvidence(mimeType: String, bytes: ByteArray): ApiResult<String> = error("no se usa")
        override suspend fun create(requestId: String, rating: Int, comment: String?, evidenceKeys: List<String>, clientUuid: String): ApiResult<ServiceReview> =
            error("no se usa")
        override suspend fun branchReviews(branchId: String, page: Int, limit: Int): ApiResult<ReviewsPage> {
            pages += branchId to page
            val items = (1..limit).map { ServiceReview("$page-$it", null, 5, "Bien", "Ana L.", null) }
            return ApiResult.Success(ReviewsPage(items, page, totalPages = 2))
        }
    }

    @Test
    fun `sin sucursal propia lo explica y no pide nada`() {
        var asked = false
        val vm = MyReviewsViewModel({ null }, ProviderProfileRepository { asked = true; error("no") }, FakeReviews())
        assertTrue(vm.uiState.value.noBranch)
        assertFalse(asked)
    }

    @Test
    fun `muestra el promedio y las ultimas, y ver mas las reemplaza por la lista completa`() {
        val latest = listOf(Review(5, "Excelente", "Ana L."), Review(4, "", "Luis P."))
        val reviews = FakeReviews()
        val vm = MyReviewsViewModel({ "2" }, { ApiResult.Success(profile(count = 12, latest = latest)) }, reviews)
        val state = vm.uiState.value
        assertEquals(4.7, state.rating, 0.0)
        assertEquals(12, state.reviewsCount)
        assertEquals(latest, state.reviews)
        assertTrue(state.hasMore)

        vm.loadMore()
        assertEquals("2" to 1, reviews.pages.single())
        assertEquals(MyReviewsViewModel.PAGE_SIZE, vm.uiState.value.reviews.size)
        vm.loadMore()
        assertEquals(2 * MyReviewsViewModel.PAGE_SIZE, vm.uiState.value.reviews.size)
        assertFalse(vm.uiState.value.hasMore)
    }

    @Test
    fun `un error al cargar se puede reintentar`() {
        var fail = true
        val vm = MyReviewsViewModel(
            { "2" },
            { if (fail) ApiResult.Failure(ApiError.NoConnection) else ApiResult.Success(profile(0, emptyList())) },
            FakeReviews(),
        )
        assertEquals(ApiError.NoConnection, vm.uiState.value.error)
        fail = false
        vm.retry()
        assertEquals(null, vm.uiState.value.error)
        assertEquals(0, vm.uiState.value.reviewsCount)
    }
}
