package com.fixora.app.feature.payment.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fixora.app.core.network.ApiError
import com.fixora.app.core.network.ApiResult
import com.fixora.app.feature.payment.data.PaymentHistoryRepository
import com.fixora.app.feature.payment.data.PaymentRepository
import com.fixora.app.feature.payment.domain.Debts
import com.fixora.app.feature.payment.domain.PaymentHistoryRules
import com.fixora.app.feature.payment.domain.PaymentPeriod
import com.fixora.app.feature.payment.domain.PaymentPeriodSummary
import com.fixora.app.feature.payment.domain.PaymentRecord
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject

data class PaymentHistoryUiState(
    val period: PaymentPeriod = PaymentPeriod.ThisMonth,
    val isLoading: Boolean = true,
    val error: ApiError? = null,
    /** Los pagos del periodo elegido, del más reciente al más antiguo. */
    val payments: List<PaymentRecord> = emptyList(),
    val summary: PaymentPeriodSummary? = null,
    /** Se llegó al tope de páginas y puede haber pagos más viejos del periodo que no se sumaron. */
    val truncated: Boolean = false,
    val debts: Debts? = null,
    /** Cuántos pagos del periodo se muestran (ANDROID-57). */
    val visibleCount: Int = PaymentHistoryRules.ROWS_STEP,
    val isLoadingMore: Boolean = false,
) {
    val visiblePayments: List<PaymentRecord> get() = payments.take(visibleCount)
    val canShowMore: Boolean get() = payments.size > visibleCount || truncated
}

/**
 * Historial de pagos y adeudos (ANDROID-28), en ambas apps: el cliente ve lo que pagó y el
 * proveedor lo que recibió, con el resumen del periodo y lo que falta cobrar o pagar.
 */
@HiltViewModel
class PaymentHistoryViewModel @Inject constructor(
    private val history: PaymentHistoryRepository,
    private val payments: PaymentRepository,
) : ViewModel() {

    internal var today: () -> LocalDate = LocalDate::now
    internal var zone: () -> ZoneId = ZoneId::systemDefault

    private val _uiState = MutableStateFlow(PaymentHistoryUiState())
    val uiState: StateFlow<PaymentHistoryUiState> = _uiState.asStateFlow()

    /** Todo lo pedido hasta ahora; cambiar de periodo no vuelve a pedir lo que ya se tiene. */
    private var loaded: List<PaymentRecord> = emptyList()
    private var pagesLoaded = 0
    private var hasMore = true
    /** Tope de páginas; «Ver más» lo sube cuando ya se mostró todo lo cargado. */
    private var maxPages = PaymentHistoryRules.MAX_PAGES
    private var job: Job? = null

    init {
        reload(showLoading = true)
    }

    fun retry() = reload(showLoading = true)

    /** Al volver a la pantalla: pudo confirmarse un pago. Vuelve a empezar desde la primera página. */
    fun refresh() = reload(showLoading = false)

    fun selectPeriod(period: PaymentPeriod) {
        if (period == _uiState.value.period) return
        _uiState.update { it.copy(period = period, visibleCount = PaymentHistoryRules.ROWS_STEP) }
        job?.cancel()
        job = viewModelScope.launch { fillPeriod(showLoading = true) }
    }

    private fun reload(showLoading: Boolean) {
        job?.cancel()
        job = viewModelScope.launch {
            if (showLoading) _uiState.update { it.copy(isLoading = true, error = null) }
            loaded = emptyList()
            pagesLoaded = 0
            hasMore = true
            maxPages = PaymentHistoryRules.MAX_PAGES
            // Los adeudos van aparte; si fallan, el historial se muestra igual.
            (payments.debts() as? ApiResult.Success)?.let { result -> _uiState.update { it.copy(debts = result.data) } }
            fillPeriod(showLoading = showLoading)
        }
    }

    /**
     * «Ver más» (ANDROID-57): muestra los siguientes de lo ya cargado; si ya se veía todo y quedaron
     * pagos más viejos del periodo sin pedir, pide más páginas y los suma al resumen.
     */
    fun showMore() {
        val state = _uiState.value
        if (state.isLoadingMore || job?.isActive == true) return
        if (state.payments.size > state.visibleCount) {
            _uiState.update { it.copy(visibleCount = it.visibleCount + PaymentHistoryRules.ROWS_STEP) }
            return
        }
        if (!state.truncated) return
        maxPages += PaymentHistoryRules.MAX_PAGES
        _uiState.update { it.copy(isLoadingMore = true) }
        job = viewModelScope.launch {
            fillPeriod(showLoading = false)
            _uiState.update { it.copy(isLoadingMore = false, visibleCount = it.visibleCount + PaymentHistoryRules.ROWS_STEP) }
        }
    }

    /** Pide páginas hasta cubrir el inicio del periodo y actualiza la lista y el resumen. */
    private suspend fun fillPeriod(showLoading: Boolean) {
        val range = PaymentHistoryRules.range(_uiState.value.period, today(), zone())
        if (showLoading && PaymentHistoryRules.needsMore(loaded, hasMore, pagesLoaded, range.first, maxPages)) {
            _uiState.update { it.copy(isLoading = true, error = null) }
        }
        while (PaymentHistoryRules.needsMore(loaded, hasMore, pagesLoaded, range.first, maxPages)) {
            when (val result = history.page(pagesLoaded + 1)) {
                is ApiResult.Success -> {
                    val known = loaded.map(PaymentRecord::id).toSet()
                    loaded = loaded + result.data.items.filterNot { it.id in known }
                    pagesLoaded = result.data.page
                    hasMore = result.data.hasMore
                }
                is ApiResult.Failure -> {
                    _uiState.update { it.copy(isLoading = false, error = if (loaded.isEmpty()) result.error else null) }
                    if (loaded.isEmpty()) return
                    break
                }
            }
        }
        val inPeriod = loaded.filter { PaymentHistoryRules.inRange(it, range) }
        val oldest = loaded.lastOrNull()?.createdAt
        _uiState.update {
            it.copy(
                isLoading = false,
                error = null,
                payments = inPeriod,
                summary = PaymentHistoryRules.summary(inPeriod),
                truncated = hasMore && oldest != null && !oldest.isBefore(range.first),
            )
        }
    }
}
