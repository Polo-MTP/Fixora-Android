package com.fixora.app.feature.review.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.fixora.app.R
import com.fixora.app.core.designsystem.theme.Navy800
import com.fixora.app.core.designsystem.theme.Slate500
import com.fixora.app.feature.account.ui.components.LoadErrorNotice

/** Las reseñas del proveedor, dentro de la pestaña Mi negocio (ANDROID-29). */
@Composable
fun MyReviewsSection(modifier: Modifier = Modifier, viewModel: MyReviewsViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsState()
    LifecycleResumeEffect(Unit) {
        viewModel.refresh()
        onPauseOrDispose { }
    }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = modifier) {
        val error = state.error
        when {
            state.isLoading -> CircularProgressIndicator(color = Navy800, strokeWidth = 2.dp, modifier = Modifier.size(24.dp))
            state.noBranch -> Text(stringResource(R.string.my_reviews_no_branch), style = MaterialTheme.typography.bodyMedium, color = Slate500)
            error != null -> LoadErrorNotice(error, onRetry = viewModel::retry)
            state.reviewsCount == 0 || state.reviews.isEmpty() ->
                Text(stringResource(R.string.my_reviews_empty), style = MaterialTheme.typography.bodyMedium, color = Slate500)
            else -> ReviewsSection(
                rating = state.rating,
                reviewsCount = state.reviewsCount,
                reviews = state.reviews,
                hasMore = state.hasMore,
                isLoadingMore = state.isLoadingMore,
                error = state.loadMoreError,
                onMore = viewModel::loadMore,
            )
        }
    }
}
