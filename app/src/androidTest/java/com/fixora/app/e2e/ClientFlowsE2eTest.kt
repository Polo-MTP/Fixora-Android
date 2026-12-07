package com.fixora.app.e2e

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.printToLog
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fixora.app.MainActivity
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestWatcher
import org.junit.runner.Description
import org.junit.runner.RunWith

/**
 * Pruebas de punta a punta de los tres flujos principales del cliente (ANDROID-38), sobre la app
 * real y la API local. La de sesión empieza y termina en la landing; las otras reutilizan la
 * sesión del cliente si ya está abierta. Las solicitudes que crean se cancelan al final, para no
 * dejar datos de prueba abiertos.
 */
@RunWith(AndroidJUnit4::class)
class ClientFlowsE2eTest {

    @get:Rule(order = 1)
    val compose = createEmptyComposeRule()

    /** Si una prueba falla, deja en el log («adb logcat -s E2E») lo que había en pantalla. */
    @get:Rule(order = 0)
    val dumpOnFailure = object : TestWatcher() {
        override fun failed(e: Throwable?, description: Description?) {
            runCatching { compose.onRoot().printToLog("E2E") }
        }
    }

    private lateinit var scenario: ActivityScenario<MainActivity>
    private val account by lazy { E2e.clientAccount() }

    @Before
    fun openApp() {
        account // Si faltan las credenciales, la prueba se salta antes de abrir la app.
        scenario = ActivityScenario.launch(MainActivity::class.java)
    }

    @After
    fun closeApp() = scenario.close()

    /** CP-AND-05 y CP-AND-11: iniciar sesión como cliente y cerrarla. */
    @Test
    fun login_y_cerrar_sesion() {
        compose.ensureLoggedOut()
        compose.loginAsClient(account)
        compose.waitForText("Emergencia")

        compose.ensureLoggedOut()
        compose.waitForText("Comenzar")
    }

    /** CP-AND-18 y CP-AND-27: pedir un servicio inmediato y cancelarlo mientras se espera. */
    @Test
    fun solicitud_inmediata_y_cancelarla() {
        compose.ensureClientHome(account)
        compose.openRequestFormOfTestBusiness()

        compose.onNode(hasSetTextAction()).performTextInput("Prueba automática: fuga debajo del fregadero.")
        compose.onNode(androidx.compose.ui.test.hasText("Lo antes posible") and E2e.isRadioButton).scrollIfNeeded().tap()
        compose.clickButton("Enviar solicitud")

        compose.waitForText("ESPERANDO RESPUESTA")
        compose.cancelCurrentRequest()
    }

    /**
     * DEF-AND-20: tocar la parte de abajo del recuadro de detalles también abre el campo. Antes solo
     * respondía la primera línea. Vuelve al inicio sin enviar nada.
     */
    @Test
    fun campo_de_detalles_responde_en_todo_el_recuadro() {
        compose.ensureClientHome(account)
        compose.openRequestFormOfTestBusiness()

        val details = compose.onNode(hasSetTextAction())
        // El campo mide todo el recuadro (96 dp), no solo una línea, y se activa tocando abajo.
        details.scrollIfNeeded().assertHeightIsAtLeast(96.dp)
        details.performTouchInput { click(Offset(centerX, bottom - 8f)) }
        details.assertIsFocused()
        details.performTextInput("Escrito tocando la parte de abajo")
        details.assert(hasText("Escrito tocando la parte de abajo"))
    }

    /** CP-AND-21: agendar una cita eligiendo día y hora, y cancelarla. */
    @Test
    fun agendar_cita_y_cancelarla() {
        compose.ensureClientHome(account)
        compose.openRequestFormOfTestBusiness()

        compose.onNode(hasSetTextAction()).performTextInput("Prueba automática: revisar el calentador.")
        compose.onNode(androidx.compose.ui.test.hasText("Agendar cita") and E2e.isRadioButton).scrollIfNeeded().tap()
        compose.waitUntil(E2e.TIMEOUT_MS) {
            compose.onAllNodes(E2e.isTimeSlot and E2e.isRadioButton).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onAllNodes(E2e.isTimeSlot and E2e.isRadioButton).onFirst().scrollIfNeeded().tap()
        compose.clickButton("Agendar cita")

        // Una cita pendiente se muestra igual que una solicitud en espera, con su descripción.
        compose.waitForText("ESPERANDO RESPUESTA")
        compose.waitForText("Prueba automática: revisar el calentador.")
        compose.cancelCurrentRequest()
    }
}
