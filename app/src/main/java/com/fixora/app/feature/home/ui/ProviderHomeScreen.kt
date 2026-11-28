package com.fixora.app.feature.home.ui

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.fixora.app.R
import com.fixora.app.core.designsystem.component.BottomBarItem
import com.fixora.app.core.designsystem.theme.FixoraTheme
import com.fixora.app.feature.availability.ui.ProviderHomeTab
import com.fixora.app.feature.home.ui.components.ComingSoonTab
import com.fixora.app.feature.home.ui.components.HomeTabsScaffold
import com.fixora.app.feature.profile.ui.ProviderProfileTab

/** Pestañas del proveedor, en el orden del Figma «Fixora Técnico - Inicio». */
enum class ProviderTab(val item: BottomBarItem) {
    Home(BottomBarItem(R.string.tab_home, R.drawable.ic_nav_home)),
    Services(BottomBarItem(R.string.tab_services, R.drawable.ic_nav_services)),
    Business(BottomBarItem(R.string.tab_business, R.drawable.ic_nav_business)),
    Profile(BottomBarItem(R.string.tab_profile, R.drawable.ic_nav_account)),
}

/**
 * Inicio del proveedor, gerente y empleado (ANDROID-4). Solo entran cuentas aprobadas: la API
 * rechaza el login de las que siguen «por aprobar». Inicio tiene el interruptor En línea (ANDROID-9);
 * Servicios es provisional; Mi negocio reúne sus estadísticas, accesos y reseñas; Perfil tiene la foto, biografía y vehículo (ANDROID-7), y
 * los trabajos realizados y certificados (ANDROID-8).
 */
@Composable
fun ProviderHomeScreen(
    onOpenNotifications: () -> Unit,
    onOpenDebts: () -> Unit,
    onOpenAgenda: () -> Unit,
    onOpenIncome: () -> Unit,
    onOpenReports: () -> Unit,
    onOpenPayments: () -> Unit,
    onOpenEmployees: () -> Unit,
    onOpenPhoto: () -> Unit,
    onOpenVehicle: () -> Unit,
    onOpenPortfolio: () -> Unit,
    onOpenCertificates: () -> Unit,
    onOpenPersonalData: () -> Unit,
    onOpenChangePassword: () -> Unit,
) {
    var tab by rememberSaveable { mutableStateOf(ProviderTab.Home) }
    BackHandler(enabled = tab != ProviderTab.Home) { tab = ProviderTab.Home }

    ProviderHomeContent(
        tab = tab,
        onSelectTab = { tab = it },
        homeTab = {
            ProviderHomeTab(
                onOpenNotifications = onOpenNotifications,
                onOpenDebts = onOpenDebts,
                onOpenAgenda = onOpenAgenda,
                onOpenIncome = onOpenIncome,
                onOpenReports = onOpenReports,
                onOpenPayments = onOpenPayments,
            )
        },
        businessTab = {
            BusinessTab(
                onOpenAgenda = onOpenAgenda,
                onOpenIncome = onOpenIncome,
                onOpenPayments = onOpenPayments,
                onOpenEmployees = onOpenEmployees,
            )
        },
        profileTab = {
            ProviderProfileTab(
                onOpenPhoto = onOpenPhoto,
                onOpenVehicle = onOpenVehicle,
                onOpenPortfolio = onOpenPortfolio,
                onOpenCertificates = onOpenCertificates,
                onOpenPersonalData = onOpenPersonalData,
                onOpenChangePassword = onOpenChangePassword,
            )
        },
    )
}

@Composable
private fun ProviderHomeContent(
    tab: ProviderTab,
    onSelectTab: (ProviderTab) -> Unit,
    homeTab: @Composable () -> Unit,
    profileTab: @Composable () -> Unit,
    businessTab: @Composable () -> Unit = {},
) {
    HomeTabsScaffold(
        items = ProviderTab.entries.map { it.item },
        selectedIndex = tab.ordinal,
        onSelect = { onSelectTab(ProviderTab.entries[it]) },
    ) {
        when (tab) {
            ProviderTab.Home -> homeTab()
            ProviderTab.Services -> ComingSoonTab(
                title = stringResource(R.string.tab_services),
                message = stringResource(R.string.provider_services_soon),
                icon = R.drawable.ic_nav_services,
            )
            ProviderTab.Business -> businessTab()
            ProviderTab.Profile -> profileTab()
        }
    }
}

@Preview(widthDp = 390, heightDp = 844)
@Composable
private fun ProviderHomePreview() {
    FixoraTheme {
        ProviderHomeContent(tab = ProviderTab.Home, onSelectTab = {}, homeTab = {}, profileTab = {})
    }
}
