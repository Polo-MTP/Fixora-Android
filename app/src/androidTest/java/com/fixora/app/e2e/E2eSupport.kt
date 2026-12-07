package com.fixora.app.e2e

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.printToString
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assume.assumeTrue

/**
 * Apoyo de las pruebas de punta a punta (ANDROID-38). Corren la app real contra la API local,
 * así que necesitan la API encendida, `adb reverse tcp:3001 tcp:3001` y la cuenta de prueba del
 * cliente. La contraseña no va en el repositorio: se pasa al correr las pruebas con
 * `-e clientEmail ... -e clientPassword ...` (ver docs/pruebas/pruebas-e2e.md).
 */
object E2e {
    const val TIMEOUT_MS = 20_000L

    /** Negocio de prueba con un técnico, abierto todo el día y con citas libres. */
    const val TEST_BUSINESS = "Plomería Prueba"

    data class Account(val email: String, val password: String)

    fun clientAccount(): Account {
        val args = InstrumentationRegistry.getArguments()
        val email = args.getString("clientEmail").orEmpty()
        val password = args.getString("clientPassword").orEmpty()
        assumeTrue("Faltan clientEmail y clientPassword en los argumentos de la prueba.", email.isNotBlank() && password.isNotBlank())
        return Account(email, password)
    }

    val isRadioButton = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton)
    val isButton = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button)

    /** Una hora del día como «9:30» o «17:00», para elegir un horario de la cita. */
    val isTimeSlot = SemanticsMatcher("es un horario") { node ->
        val texts = if (node.config.contains(SemanticsProperties.Text)) node.config[SemanticsProperties.Text] else emptyList()
        texts.any { Regex("""^\d{1,2}:\d{2}$""").matches(it.text.trim()) }
    }
}

/** Desplaza hasta el elemento si está dentro de algo desplazable; si no, lo deja como está. */
fun SemanticsNodeInteraction.scrollIfNeeded(): SemanticsNodeInteraction {
    runCatching { performScrollTo() }
    return this
}

fun ComposeTestRule.waitForText(text: String, substring: Boolean = false, timeoutMs: Long = E2e.TIMEOUT_MS) {
    try {
        waitUntil(timeoutMs) { exists(text, substring) }
    } catch (e: Throwable) {
        // El mensaje incluye lo que había en pantalla, para saber por qué no apareció.
        val screen = runCatching { onRoot().printToString() }.getOrDefault("(sin pantalla)")
        throw AssertionError("No apareció «$text» en ${timeoutMs / 1000} s. En pantalla:\n$screen", e)
    }
}

/**
 * Si hay un elemento con ese texto. Durante el cambio de pantalla Compose puede no tener ninguna
 * jerarquía por un momento; eso cuenta como «todavía no».
 */
fun ComposeTestRule.exists(text: String, substring: Boolean = false): Boolean =
    runCatching { onAllNodesWithText(text, substring = substring).fetchSemanticsNodes().isNotEmpty() }
        .getOrDefault(false)

fun ComposeTestRule.clickText(text: String, substring: Boolean = false) {
    onAllNodes(hasText(text, substring = substring) and hasClickAction())[0].scrollIfNeeded().tap()
}

/**
 * Activa el elemento con su acción de clic de accesibilidad, como lo haría TalkBack: no depende de
 * que el elemento esté en el centro de la pantalla ni de que termine una animación.
 */
fun SemanticsNodeInteraction.tap(): SemanticsNodeInteraction = performSemanticsAction(SemanticsActions.OnClick)

/** Toca y, si la pantalla no cambia a la esperada, vuelve a intentar (por animaciones a medias). */
fun ComposeTestRule.tapUntil(expected: String, attempts: Int = 3, node: () -> SemanticsNodeInteraction) {
    repeat(attempts) {
        runCatching { node().tap() }
        val appeared = runCatching { waitUntil(6_000) { exists(expected) } }.isSuccess
        if (appeared) return
    }
    waitForText(expected)
}

/** El botón principal de una pantalla, aunque otro elemento diga lo mismo (como «Agendar cita»). */
fun ComposeTestRule.clickButton(text: String): SemanticsNodeInteraction =
    onAllNodes(hasText(text) and E2e.isButton)[0].scrollIfNeeded().also { it.tap() }

/**
 * Deja la app en la landing: espera a que termine la intro y, si quedó una sesión abierta de una
 * prueba anterior o de otra cuenta, la cierra desde la app.
 */
fun ComposeTestRule.ensureLoggedOut() {
    waitUntil(E2e.TIMEOUT_MS) { exists("Comenzar") || exists("Cuenta") || exists("Perfil") }
    val tab = when {
        exists("Comenzar") -> return
        exists("Cuenta") -> "Cuenta"
        else -> "Perfil"
    }
    tapUntil("Cerrar sesión") { onAllNodes(hasText(tab) and hasClickAction())[0] }
    clickText("Cerrar sesión")
    waitForText("Comenzar")
}

/**
 * Deja la app en el inicio del cliente: si ya hay una sesión de cliente la reutiliza y, si no,
 * cierra la que haya e inicia sesión. Así una corrida no gasta los 10 inicios de sesión cada
 * 15 minutos que permite la API por cuenta.
 */
fun ComposeTestRule.ensureClientHome(account: E2e.Account) {
    waitUntil(E2e.TIMEOUT_MS) { exists("Comenzar") || exists("Cuenta") || exists("Perfil") }
    if (exists("Cuenta")) {
        tapUntil("¿Qué necesitas arreglar hoy?") { onAllNodes(hasText("Inicio") and hasClickAction())[0] }
        return
    }
    ensureLoggedOut()
    loginAsClient(account)
}

/** Inicia sesión desde la landing y espera el inicio del cliente. */
fun ComposeTestRule.loginAsClient(account: E2e.Account) {
    tapUntil("Bienvenido de nuevo") { onAllNodes(hasText("Comenzar") and hasClickAction())[0] }
    val fields = onAllNodes(hasSetTextAction())
    fields[0].performTextInput(account.email)
    fields[1].performTextInput(account.password)
    clickButton("Iniciar sesión")
    waitForText("¿Qué necesitas arreglar hoy?")
}

/** Desde el inicio del cliente abre el formulario del negocio de prueba con «Volver a pedir». */
fun ComposeTestRule.openRequestFormOfTestBusiness() {
    // La tarjeta de «Volver a pedir»; el aviso de una solicitud en curso también dice el nombre.
    val recentCard = hasText(E2e.TEST_BUSINESS, substring = true) and
        hasText("Pedir de nuevo", substring = true) and hasClickAction()
    waitUntil(E2e.TIMEOUT_MS) { onAllNodes(recentCard).fetchSemanticsNodes().isNotEmpty() }
    // La tarjeta va en una fila horizontal más abajo: se baja la página del inicio hasta ella.
    val page = SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange)
    runCatching { onAllNodes(page)[0].performScrollToNode(recentCard) }
    tapUntil("Solicitar servicio") { onAllNodes(recentCard)[0] }
    clickButton("Solicitar servicio")
    waitForText("¿Qué está pasando?")
}

/** Cancela la solicitud que se acaba de enviar, para no dejar datos de prueba abiertos. */
fun ComposeTestRule.cancelCurrentRequest() {
    waitForText("Cancelar solicitud")
    clickText("Cancelar solicitud")
    waitForText("¿Cancelar la solicitud?")
    onAllNodes(hasText("Cancelar") and hasClickAction())[0].tap()
    waitForText("Solicitud cancelada")
}
