# Pruebas de punta a punta (E2E)

Pruebas automáticas que usan la app real en un celular, conectada a la API local, como lo haría una persona: tocan botones, escriben y revisan lo que aparece en pantalla. Cubren los tres flujos principales del cliente y una prueba de regresión de un defecto (rúbrica de la Unidad 4, «Pruebas de integración / E2E»).

**Responsable:** Misael Trejo Pérez · **Tarea:** ANDROID-38 · **Código:** `app/src/androidTest/java/com/fixora/app/e2e/`

## Qué prueban

| Prueba | Flujo | Casos que cubre |
| --- | --- | --- |
| `login_y_cerrar_sesion` | Desde la landing: «Comenzar», correo y contraseña, «Iniciar sesión». Revisa que salga el inicio del cliente con el botón de emergencia y luego cierra la sesión desde «Cuenta». | CP-AND-05, CP-AND-11 |
| `solicitud_inmediata_y_cancelarla` | Desde «Volver a pedir» abre Plomería Prueba, «Solicitar servicio», escribe los detalles, elige «Lo antes posible» y envía. Revisa que quede «ESPERANDO RESPUESTA» y la cancela. | CP-AND-18, CP-AND-27 |
| `agendar_cita_y_cancelarla` | Igual, pero elige «Agendar cita» y el primer horario libre. Revisa que se cree la cita y la cancela. | CP-AND-21 |
| `campo_de_detalles_responde_en_todo_el_recuadro` | Abre el formulario, revisa que el campo de detalles mida todo el recuadro (96 dp), lo toca en la parte de abajo y escribe. No envía nada. | DEF-AND-20 |

Las pruebas cancelan lo que crean, para no dejar solicitudes de prueba abiertas.

## Cómo están hechas

- **Herramienta:** Compose UI Test (`createEmptyComposeRule`) con `ActivityScenario`, que abre la `MainActivity` real con Hilt y la red reales. No se usan datos simulados: es la misma app que se instala para el usuario, contra la API.
- **Cómo encuentran cada elemento:** por su texto en pantalla y su papel (botón, opción), igual que lo vería una persona. Cuando un texto se repite, por ejemplo «Agendar cita» como opción y como botón, se distingue por el papel.
- **Sesión:** la prueba de inicio de sesión empieza y termina en la landing. Las otras dos reutilizan la sesión del cliente si ya está abierta, porque la API permite 10 inicios de sesión cada 15 minutos por cuenta.
- **Credenciales:** no están en el repositorio. Se pasan al correr las pruebas como argumentos (`clientEmail` y `clientPassword`). Si faltan, las pruebas se saltan en lugar de fallar.

## Cómo se corren

Requisitos:
- la API local encendida en el puerto 3001, con los datos de prueba;
- un celular con depuración USB, desbloqueado y con la pantalla encendida;
- la cuenta `cliente@fixora.test`, que tiene a Plomería Prueba en «Volver a pedir».

```bash
# 1. Compilar la app y las pruebas.
./gradlew :app:assembleDevDebug :app:assembleDevDebugAndroidTest

# 2. Instalarlas sin borrar los datos de la app.
adb install -r -t app/build/outputs/apk/dev/debug/app-dev-debug.apk
adb install -r -t app/build/outputs/apk/androidTest/dev/debug/app-dev-debug-androidTest.apk

# 3. Que el celular llegue a la API de la computadora.
adb reverse tcp:3001 tcp:3001

# 4. Correrlas, con la contraseña de la cuenta de prueba.
adb shell am instrument -w -r \
  -e clientEmail cliente@fixora.test -e clientPassword '<contraseña>' \
  -e class com.fixora.app.e2e.ClientFlowsE2eTest \
  com.fixora.app.dev.test/androidx.test.runner.AndroidJUnitRunner

# 5. Al terminar, quitar el APK de pruebas.
adb uninstall com.fixora.app.dev.test
```

No se usa `./gradlew connectedDevDebugAndroidTest`, porque al terminar desinstala también la app del celular, con su sesión y sus datos.

Mientras corren no se debe usar el celular. Las pruebas cierran la sesión que esté abierta y entran como el cliente de prueba.

## Si una prueba falla

Cuando un texto esperado no aparece, el error incluye el árbol de lo que había en pantalla («No apareció «…» en 20 s. En pantalla: …»). Así se ve en qué pantalla se quedó sin tener que reproducirlo a mano.

## Resultados

| Fecha | Celular | Resultado | Duración |
| --- | --- | --- | --- |
| 7 dic 2026 | Android 16, variante `dev` | **3 de 3 pasaron**. Se corrió dos veces seguidas para revisar que fueran estables, y las solicitudes que crearon quedaron canceladas. | 33 s |

### Problemas que se encontraron al prepararlas

Ninguno de estos fue un defecto de la app: eran ajustes de las propias pruebas.

1. **Desplazar hasta un botón que no está en una lista:** `performScrollTo` falla si el elemento no está dentro de algo desplazable. Ahora solo se desplaza cuando se puede.
2. **El nombre del negocio aparece dos veces en el inicio:** en el aviso de la solicitud en curso y en la tarjeta de «Volver a pedir». La prueba tocaba el aviso. Ahora busca la tarjeta que dice «Pedir de nuevo».
3. **La tarjeta está en una fila horizontal más abajo:** desplazar la fila no bajaba la pantalla. Ahora la prueba desliza hacia arriba hasta que la tarjeta se ve.
4. **El toque caía durante una animación:** en la landing y en el inicio, el toque llegaba mientras la pantalla cambiaba y se perdía. Ahora los botones se activan con su acción de clic de accesibilidad (la misma que usa TalkBack), que no depende de la posición en pantalla. Si la pantalla esperada no aparece, se intenta de nuevo, hasta 3 veces.
5. **Sin pantalla durante el cambio de pantalla:** al pasar de una pantalla a otra, Compose puede no tener ninguna pantalla por un momento. La espera lo trataba como error; ahora cuenta como «todavía no».
6. **Una cita pendiente no dice «Cita #»:** se muestra igual que una solicitud en espera («ESPERANDO RESPUESTA»). La prueba ahora revisa ese texto y la descripción de la cita. En la base se confirmó que la #561 se guardó con su horario.
7. **Límite de inicios de sesión de la API:** cada corrida iniciaba sesión varias veces y, con varias corridas seguidas, la API respondió «Demasiados intentos con esta cuenta» (10 cada 15 minutos). Es el comportamiento esperado de la API, así que no se desactivó. Las pruebas ahora reutilizan la sesión.
