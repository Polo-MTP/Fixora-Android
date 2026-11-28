package com.fixora.app.feature.review.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fixora.app.core.network.ApiError
import com.fixora.app.core.network.ApiResult
import com.fixora.app.feature.profile.data.ProfileState
import com.fixora.app.feature.profile.data.TechnicianProfileRepository
import com.fixora.app.feature.providerprofile.data.ProviderProfileRepository
import com.fixora.app.feature.providerprofile.domain.Review
import com.fixora.app.feature.review.data.ReviewRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** La sucursal donde atiende la cuenta; nula si no atiende servicios. Interfaz para probar. */
fun interface ProviderBranchSource {
    suspend fun branchId(): String?
}

@Module
@InstallIn(SingletonComponent::class)
object ProviderBranchModule {
    @Provides
    fun provideProviderBranchSource(profile: TechnicianProfileRepository) = ProviderBranchSource {
        (profile.state.first() as? ProfileState.Loaded)?.profile?.branchId ?: run {
            profile.refresh()
            (profile.state.first() as? ProfileState.Loaded)?.profile?.branchId
        }
    }
}

data class MyReviewsUiState(
    val isLoading: Boolean = true,
    val error: ApiError? = null,
    /** La cuenta no atiende servicios (el encargado de una empresa): no hay sucursal propia. */
    val noBranch: Boolean = false,
    val rating: Double = 0.0,
    val reviewsCount: Int = 0,
    val reviews: List<Review> = emptyList(),
    val page: Int = 0,
    val hasMore: Boolean = false,
    val isLoadingMore: Boolean = false,
    val loadMoreError: ApiError? = null,
)

/**
 * Pestaña Reseñas del proveedor (ANDROID-29): su promedio y lo que escribieron los clientes, de la
 * sucursal donde atiende. Es lo mismo que ve el cliente en la ficha pública.
 */
@HiltViewModel
class MyReviewsViewModel @Inject constructor(
    private val branchSource: ProviderBranchSource,
    private val profiles: ProviderProfileRepository,
    private val reviews: ReviewRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(MyReviewsUiState())
    val uiState: StateFlow<MyReviewsUiState> = _uiState.asStateFlow()

    private var branchId: String? = null

    init {
        load(showLoading = true)
    }

    fun retry() = load(showLoading = true)

    fun refresh() = load(showLoading = false)

    private fun load(showLoading: Boolean) {
        if (showLoading) _uiState.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            val branch = branchId ?: branchSource.branchId().also { branchId = it }
            if (branch == null) {
                _uiState.update { it.copy(isLoading = false, noBranch = true) }
                return@launch
            }
            // La ficha trae el promedio, el total y las últimas reseñas en una sola llamada.
            when (val result = profiles.profile(branch)) {
                is ApiResult.Success -> _uiState.update {
                    val profile = result.data
                    it.copy(
                        isLoading = false,
                        error = null,
                        rating = profile.rating,
                        reviewsCount = profile.reviewsCount,
                        reviews = profile.latestReviews,
                        page = 0,
                        hasMore = profile.reviewsCount > profile.latestReviews.size,
                    )
                }
                is ApiResult.Failure -> _uiState.update {
                    if (!showLoading && it.reviewsCount > 0) it.copy(isLoading = false) else it.copy(isLoading = false, error = result.error)
                }
            }
        }
    }

    /** La siguiente página; la primera reemplaza a las últimas que trae la ficha. */
    fun loadMore() {
        val state = _uiState.value
        val branch = branchId ?: return
        if (state.isLoadingMore || !state.hasMore) return
        val page = state.page + 1
        _uiState.update { it.copy(isLoadingMore = true, loadMoreError = null) }
        viewModelScope.launch {
            when (val result = reviews.branchReviews(branch, page, PAGE_SIZE)) {
                is ApiResult.Success -> _uiState.update {
                    val items = result.data.items.map { review ->
                        Review(
                            rating = review.rating,
                            comment = review.comment,
                            author = review.authorName,
                            createdAt = review.createdAt,
                            photoUrls = review.evidence.filterNot { item -> item.isVideo }.map { item -> item.url },
                        )
                    }
                    it.copy(
                        isLoadingMore = false,
                        reviews = if (page == 1) items else it.reviews + items,
                        page = page,
                        hasMore = result.data.hasMore,
                    )
                }
                is ApiResult.Failure -> _uiState.update { it.copy(isLoadingMore = false, loadMoreError = result.error) }
            }
        }
    }

    companion object {
        const val PAGE_SIZE = 10
    }
}
