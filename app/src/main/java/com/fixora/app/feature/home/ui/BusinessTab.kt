package com.fixora.app.feature.home.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.fixora.app.R
import com.fixora.app.core.designsystem.theme.Navy900
import com.fixora.app.feature.agenda.ui.AgendaHomeCard
import com.fixora.app.feature.employees.ui.EmployeesEntry
import com.fixora.app.feature.home.ui.components.TabTitle
import com.fixora.app.feature.income.ui.IncomeHomeCard
import com.fixora.app.feature.payment.ui.history.PaymentHistoryEntry
import com.fixora.app.feature.review.ui.MyReviewsSection
import com.fixora.app.feature.stats.ui.ProviderStatsSection

/**
 * Pestaña Mi negocio del proveedor: sus estadísticas (ANDROID-32), los accesos a la agenda, los
 * ingresos y los pagos recibidos (también están en el inicio) y sus reseñas (ANDROID-29).
 */
@Composable
fun BusinessTab(
    onOpenAgenda: () -> Unit,
    onOpenIncome: () -> Unit,
    onOpenPayments: () -> Unit,
    onOpenEmployees: () -> Unit,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 20.dp),
    ) {
        TabTitle(stringResource(R.string.tab_business))
        ProviderStatsSection()

        SectionTitle(stringResource(R.string.business_shortcuts))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            AgendaHomeCard(onOpen = onOpenAgenda)
            // Solo la ven el dueño y el gerente.
            IncomeHomeCard(onOpen = onOpenIncome)
            PaymentHistoryEntry(asProvider = true, onOpen = onOpenPayments)
            // Altas, bajas y cambios de sucursal (ANDROID-35); solo el dueño y el gerente.
            EmployeesEntry(onOpen = onOpenEmployees)
        }

        SectionTitle(stringResource(R.string.business_reviews))
        MyReviewsSection()
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
        color = Navy900,
        modifier = Modifier.padding(top = 8.dp),
    )
}
