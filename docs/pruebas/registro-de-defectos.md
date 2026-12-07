# Registro de defectos de la app

Defectos encontrados en la app Android durante las Unidades 3 y 4, con su severidad, cómo reproducirlos, su estado y cómo se resolvieron (rúbrica de la Unidad 4, «Registro y gestión de defectos»).

**Responsable:** Misael Trejo Pérez · **Actualizado:** 7 de diciembre de 2026

## Cómo se registra un defecto

Cada defecto lleva un ID `DEF-AND-NN` y se le da seguimiento con una tarea en Plane (`ANDROID-NN`) y un pull request. Se cierra cuando el pull request se une a `develop` y la corrección pasa sus pruebas.

| Severidad | Cuándo se usa |
| --- | --- |
| **Alta** | Rompe un flujo principal (pedir, atender o cobrar un servicio) o hace que el usuario actúe con información equivocada |
| **Media** | El flujo funciona, pero de forma confusa o con un dato incorrecto que el usuario puede rodear |
| **Baja** | Detalle visual, de entorno de desarrollo o que no afecta al usuario final |

| Estado | Significado |
| --- | --- |
| **Abierto** | Encontrado y sin corregir |
| **Mitigado** | Se redujo el problema, pero falta una parte |
| **Resuelto** | Corregido y unido a `develop` |
| **Descartado** | Se revisó y no era un defecto |

**Origen:** *Desarrollo* (lo encontró el desarrollador al programar o probar), *Simulación* (simulación completa del sistema del 30 de noviembre de 2026, con un cliente y un técnico de punta a punta) *Revisión* (al revisar un pull request) o *Manual* (al tomar las capturas del manual de usuario, el 6 y 7 de diciembre de 2026, con un servicio completo de prueba).

## Resumen

| ID | Defecto | Severidad | Origen | Estado | Tarea | Corregido en |
| --- | --- | :---: | --- | :---: | --- | --- |
| DEF-AND-01 | Conflicto de firma al instalar la app | Baja | Desarrollo, 17 nov | Resuelto | — | Entorno |
| DEF-AND-02 | `gradlew` sin permiso de ejecución | Baja | Desarrollo, 16 nov | Resuelto | ANDROID-5 | [#16](https://github.com/Polo-MTP/Fixora-Android/pull/16) |
| DEF-AND-03 | Token de notificaciones registrado dos veces | Media | Desarrollo, 17 nov | Mitigado | ANDROID-6 | [#17](https://github.com/Polo-MTP/Fixora-Android/pull/17) |
| DEF-AND-04 | El proveedor en revisión entra al inicio normal | Media | Desarrollo, 17 nov | Resuelto | ANDROID-4 | [#20](https://github.com/Polo-MTP/Fixora-Android/pull/20) |
| DEF-AND-05 | El proveedor aprobado no puede subir certificados | Media | Desarrollo, 17 nov | Resuelto | ANDROID-8 | [#18](https://github.com/Polo-MTP/Fixora-Android/pull/18) |
| DEF-AND-06 | El técnico no se entera si el cliente cancela en el traslado | Alta | Simulación | Resuelto | ANDROID-48 | [#42](https://github.com/Polo-MTP/Fixora-Android/pull/42) |
| DEF-AND-07 | El aviso de emergencia sin técnicos no se ve | Media | Simulación | Resuelto | ANDROID-49 | [#42](https://github.com/Polo-MTP/Fixora-Android/pull/42) |
| DEF-AND-08 | Con el negocio cerrado deja pedir «Lo antes posible» | Media | Simulación | Resuelto | ANDROID-50 | [#42](https://github.com/Polo-MTP/Fixora-Android/pull/42) |
| DEF-AND-09 | El técnico independiente ve «Dar de alta» empleados | Baja | Simulación | Resuelto | ANDROID-51 | [#42](https://github.com/Polo-MTP/Fixora-Android/pull/42) |
| DEF-AND-10 | El mapa muestra estados viejos al volver | Media | Simulación | Resuelto | ANDROID-52 | [#43](https://github.com/Polo-MTP/Fixora-Android/pull/43) |
| DEF-AND-11 | Deja pedir otra solicitud inmediata con una en curso | Media | Simulación | Resuelto | ANDROID-59 | [#47](https://github.com/Polo-MTP/Fixora-Android/pull/47) |
| DEF-AND-12 | La alarma sigue sonando cuando otro técnico ya aceptó | Alta | Simulación | Resuelto | ANDROID-63 | [#51](https://github.com/Polo-MTP/Fixora-Android/pull/51) |
| DEF-AND-13 | Sin dirección principal no se puede pedir; dirección de otra ciudad sin aviso | Media | Simulación | Resuelto | ANDROID-64 | [#52](https://github.com/Polo-MTP/Fixora-Android/pull/52) |
| DEF-AND-14 | Un negocio ocupado aparece disponible y acepta solicitudes inmediatas | Alta | Simulación | Resuelto | ANDROID-65 | [#53](https://github.com/Polo-MTP/Fixora-Android/pull/53) |
| DEF-AND-15 | Una cita llega como alarma de solicitud inmediata | Media | Simulación | Resuelto | ANDROID-66 | [#54](https://github.com/Polo-MTP/Fixora-Android/pull/54) |
| DEF-AND-16 | Se puede empezar una cita días antes | Media | Simulación | Resuelto | ANDROID-67 | [#55](https://github.com/Polo-MTP/Fixora-Android/pull/55) |
| DEF-AND-17 | Una solicitud rechazada sigue como «Esperando respuesta» | Baja | Revisión | Abierto | — | — |
| DEF-AND-18 | El técnico aparece en la CDMX con una ruta recta | — | Simulación | Descartado | — | — |
| DEF-AND-19 | Deja empezar una cita con «En línea» apagado | — | Simulación | Descartado | — | — |
| DEF-AND-20 | El campo de detalles solo responde al tocar su primera línea | Media | Manual | Resuelto | ANDROID-85 | [#74](https://github.com/Polo-MTP/Fixora-Android/pull/74) |
| DEF-AND-21 | Una cita pendiente con la fecha vencida sigue «Buscando técnico» | Media | Manual | Abierto | — | — |
| DEF-AND-22 | El resumen del servicio terminado muestra el precio base, no el total | Media | Manual | Resuelto | ANDROID-86 | [#75](https://github.com/Polo-MTP/Fixora-Android/pull/75) |

**Totales:** 22 registrados · 17 resueltos · 1 mitigado · 2 abiertos · 2 descartados. Por severidad: 3 altas, 13 medias y 4 bajas (sin contar los descartados).

## Detalle

### DEF-AND-01 · Conflicto de firma al instalar la app

- **Severidad:** Baja · **Estado:** Resuelto · **Origen:** desarrollo, 17 de noviembre de 2026
- **Cómo reproducirlo:** instalar la app desde la terminal con una llave de depuración y luego darle *Run* en Android Studio con otra.
- **Resultado obtenido:** «Application Installation Failed: the device already has an application with the same package but a different signature».
- **Causa:** Android no deja reemplazar una app firmada con otra llave.
- **Resolución:** se desinstaló la versión anterior y desde entonces se instala siempre con la misma llave de depuración. No requirió cambios de código.

### DEF-AND-02 · `gradlew` sin permiso de ejecución

- **Severidad:** Baja · **Estado:** Resuelto · **Origen:** desarrollo, 16 de noviembre de 2026
- **Cómo reproducirlo:** clonar el repositorio en Linux o macOS y correr `./gradlew`.
- **Resultado obtenido:** «Permiso denegado».
- **Causa:** el archivo estaba en Git con modo `100644`, sin permiso de ejecución.
- **Resolución:** se cambió a `100755` en [#16](https://github.com/Polo-MTP/Fixora-Android/pull/16).

### DEF-AND-03 · Token de notificaciones registrado dos veces

- **Severidad:** Media · **Estado:** Mitigado · **Origen:** desarrollo, 17 de noviembre de 2026
- **Cómo reproducirlo:** instalar la app desde cero, iniciar sesión y revisar la tabla `device_tokens` de la API.
- **Resultado esperado:** un registro por celular. **Obtenido:** el mismo token dos veces; al cerrar sesión solo se desactivaba uno.
- **Causa:** el inicio de sesión y el aviso de token nuevo de Firebase llegaban casi juntos, y la API consultaba e insertaba sin una restricción única.
- **Resolución:** la app registra una sola vez por usuario y token con un candado (`Mutex`), con dos pruebas en `DeviceTokenRegistrarTest` ([#17](https://github.com/Polo-MTP/Fixora-Android/pull/17)). **Pendiente:** la restricción única en la API (incidente BCK-04 del back).

### DEF-AND-04 · El proveedor en revisión entra al inicio normal

- **Severidad:** Media · **Estado:** Resuelto · **Origen:** desarrollo, 17 de noviembre de 2026
- **Cómo reproducirlo:** iniciar sesión con `revision@fixora.test`, un proveedor cuya solicitud sigue por aprobar.
- **Resultado esperado:** que no entre al inicio del proveedor. **Obtenido:** entraba con un token limitado y las pantallas fallaban al pedir datos.
- **Causa:** la app suponía que la API rechazaba ese login; la API lo dejaba entrar con un token de solicitud.
- **Resolución:** la app revisa el estado al iniciar sesión y muestra «Tu cuenta está en revisión» ([#20](https://github.com/Polo-MTP/Fixora-Android/pull/20)). Lo cubre `RolesTest` y el caso CP-AND-09.

### DEF-AND-05 · El proveedor aprobado no puede subir certificados

- **Severidad:** Media · **Estado:** Resuelto · **Origen:** desarrollo, 17 de noviembre de 2026
- **Cómo reproducirlo:** con un técnico aprobado, intentar agregar un certificado a su perfil.
- **Resultado esperado:** subirlo para revisión. **Obtenido:** no existía en la API un endpoint para eso; solo se podían subir documentos al registrarse.
- **Resolución:** la API agregó el portafolio y los certificados (API-20) y la app las pantallas de evidencias y certificados ([#18](https://github.com/Polo-MTP/Fixora-Android/pull/18)), con `CertificatesViewModelTest`.

### DEF-AND-06 · El técnico no se entera si el cliente cancela en el traslado

- **Severidad:** Alta · **Estado:** Resuelto · **Origen:** simulación
- **Cómo reproducirlo:** el técnico acepta una solicitud y abre el traslado; el cliente cancela antes de que llegue.
- **Resultado esperado:** que el técnico vea que se canceló. **Obtenido:** seguía mostrando el botón para avisar que llegó, con el servicio ya cancelado.
- **Causa:** antes de llegar, la pantalla solo pedía la ruta y la posición, no el estado.
- **Resolución:** el traslado revisa el estado cada 5 segundos y al volver a la app, y muestra quién canceló y el motivo ([#42](https://github.com/Polo-MTP/Fixora-Android/pull/42)). Pruebas en `TripViewModelTest`.

### DEF-AND-07 · El aviso de emergencia sin técnicos no se ve

- **Severidad:** Media · **Estado:** Resuelto · **Origen:** simulación
- **Cómo reproducirlo:** sin técnicos en línea del servicio elegido, enviar una emergencia.
- **Resultado esperado:** un aviso claro. **Obtenido:** el aviso quedaba al final de la pantalla, fuera de la vista, y parecía que el botón no hacía nada.
- **Resolución:** el aviso aparece junto al botón ([#42](https://github.com/Polo-MTP/Fixora-Android/pull/42)). Caso CP-AND-26.

### DEF-AND-08 · Con el negocio cerrado deja pedir «Lo antes posible»

- **Severidad:** Media · **Estado:** Resuelto · **Origen:** simulación
- **Cómo reproducirlo:** abrir el formulario de un negocio fuera de su horario y enviar una solicitud inmediata.
- **Resultado esperado:** que solo deje agendar. **Obtenido:** la solicitud se mandaba a un negocio cerrado.
- **Resolución:** fuera del horario «Lo antes posible» se apaga y se abre agendar con una explicación ([#42](https://github.com/Polo-MTP/Fixora-Android/pull/42)); la API también lo rechaza (API-63). Pruebas en `RequestFormViewModelTest` y caso CP-AND-20.

### DEF-AND-09 · El técnico independiente ve «Dar de alta» empleados

- **Severidad:** Baja · **Estado:** Resuelto · **Origen:** simulación
- **Cómo reproducirlo:** iniciar sesión con `tecnico@fixora.test` y abrir la sección de empleados.
- **Resultado esperado:** que no pueda dar de alta empleados, porque trabaja solo. **Obtenido:** aparecía la opción.
- **Resolución:** la app usa `can_add_employees` de la API para ocultarla y muestra una nota ([#42](https://github.com/Polo-MTP/Fixora-Android/pull/42)); la API también lo rechaza (API-64). Pruebas en `EmployeesTest`.

### DEF-AND-10 · El mapa muestra estados viejos al volver

- **Severidad:** Media · **Estado:** Resuelto · **Origen:** simulación
- **Cómo reproducirlo:** abrir el mapa, cambiar a otra pestaña o salir de la app mientras un negocio cierra o un técnico se desconecta, y regresar.
- **Resultado esperado:** el estado actual. **Obtenido:** seguía mostrando el negocio abierto y el técnico en línea.
- **Resolución:** el mapa vuelve a buscar al regresar a la pestaña o a la app, sin mover la cámara ([#43](https://github.com/Polo-MTP/Fixora-Android/pull/43)). Pruebas en `MapViewModelTest`.

### DEF-AND-11 · Deja pedir otra solicitud inmediata con una en curso

- **Severidad:** Media · **Estado:** Resuelto · **Origen:** simulación
- **Cómo reproducirlo:** con un servicio aceptado o en camino, pedir otro servicio inmediato.
- **Resultado esperado:** que solo deje agendar. **Obtenido:** se creaba una segunda solicitud inmediata.
- **Resolución:** la API responde `ACTIVE_SERVICE_IN_PROGRESS` (API-71) y el formulario cambia a «Agendar cita» con el mensaje ([#47](https://github.com/Polo-MTP/Fixora-Android/pull/47)). Caso CP-AND-24.

### DEF-AND-12 · La alarma sigue sonando cuando otro técnico ya aceptó

- **Severidad:** Alta · **Estado:** Resuelto · **Origen:** simulación
- **Cómo reproducirlo:** dos técnicos en línea reciben la misma emergencia; uno acepta.
- **Resultado esperado:** que al otro se le detenga la alarma. **Obtenido:** seguía sonando hasta 5 minutos, y al tocar «Aceptar» recibía «Otro técnico ya aceptó».
- **Causa:** la API no avisaba a los demás técnicos y la pantalla de la alarma no volvía a consultar la solicitud.
- **Resolución:** la API manda un aviso silencioso `solicitud_retirada` (API-74); la app quita la notificación, detiene la alarma y, como respaldo, consulta cada 5 segundos ([#51](https://github.com/Polo-MTP/Fixora-Android/pull/51)). Pruebas en `IncomingRequestViewModelTest` y caso CP-AND-43.

### DEF-AND-13 · Sin dirección principal no se puede pedir; dirección de otra ciudad sin aviso

- **Severidad:** Media · **Estado:** Resuelto · **Origen:** simulación
- **Cómo reproducirlo:** con un cliente sin dirección principal, abrir el formulario; o elegir una dirección guardada en otra ciudad.
- **Resultado esperado:** usar la ubicación actual, y avisar si la dirección está lejos. **Obtenido:** el formulario quedaba sin dirección, y una dirección de la CDMX se mandaba sin aviso desde Torreón.
- **Resolución:** sin dirección principal se usa la ubicación actual, y si la dirección está a más de 50 km del celular aparece un aviso ([#52](https://github.com/Polo-MTP/Fixora-Android/pull/52)). Casos CP-AND-12 y CP-AND-23.

### DEF-AND-14 · Un negocio ocupado aparece disponible y acepta solicitudes inmediatas

- **Severidad:** Alta · **Estado:** Resuelto · **Origen:** simulación
- **Cómo reproducirlo:** el único técnico de un negocio independiente atiende un servicio; otro cliente abre el mapa y le pide uno inmediato.
- **Resultado esperado:** que se vea ocupado y solo deje agendar. **Obtenido:** aparecía «Disponible ahora» y le sonaba la alarma al técnico ocupado.
- **Resolución:** la API calcula quién está ocupado (API-75) y la app muestra «Ocupado, solo citas» en el mapa y la ficha, y el formulario solo deja agendar ([#53](https://github.com/Polo-MTP/Fixora-Android/pull/53)). Caso CP-AND-48.

### DEF-AND-15 · Una cita llega como alarma de solicitud inmediata

- **Severidad:** Media · **Estado:** Resuelto · **Origen:** simulación
- **Cómo reproducirlo:** como cliente, agendar una cita; revisar el celular del técnico.
- **Resultado esperado:** un aviso normal, porque la cita es para otro día. **Obtenido:** sonaba la alarma con la cuenta regresiva de 5 minutos, como una emergencia.
- **Resolución:** la cita llega en el canal `citas`, sin alarma ni vibración, y abre su detalle con el día y la hora ([#54](https://github.com/Polo-MTP/Fixora-Android/pull/54)); la API manda el tipo `nueva_cita` (API-76). Caso CP-AND-44.

### DEF-AND-16 · Se puede empezar una cita días antes

- **Severidad:** Media · **Estado:** Resuelto · **Origen:** simulación
- **Cómo reproducirlo:** aprobar una cita para dentro de dos días e iniciar el traslado.
- **Resultado esperado:** que no deje empezarla hasta poco antes. **Obtenido:** dejaba iniciar el traslado de inmediato.
- **Resolución:** la API rechaza el inicio antes de una hora previa (`APPOINTMENT_TOO_EARLY`, API-77) y la app dice desde cuándo se podrá, con el botón apagado ([#55](https://github.com/Polo-MTP/Fixora-Android/pull/55)). Pruebas en `TripViewModelTest` y caso CP-AND-46.

### DEF-AND-17 · Una solicitud rechazada sigue como «Esperando respuesta»

- **Severidad:** Baja · **Estado:** Abierto · **Origen:** revisión de ANDROID-60
- **Cómo reproducirlo:** el cliente pide un servicio a un negocio con un solo técnico y el técnico lo rechaza.
- **Resultado esperado:** que el cliente sepa que se rechazó. **Obtenido:** el aviso del inicio sigue diciendo «Esperando respuesta de…» hasta que la solicitud vence a los 5 minutos.
- **Causa:** la API deja la solicitud en `pendiente` mientras otros técnicos del negocio todavía podrían aceptarla.
- **Qué falta:** que la API marque la solicitud como rechazada cuando ya nadie del negocio puede aceptarla, y que la app lo muestre.

### DEF-AND-18 · El técnico aparece en la CDMX con una ruta recta (descartado)

- **Origen:** simulación
- **Qué se vio:** en el seguimiento, el técnico salía a cientos de kilómetros y la ruta era una línea recta.
- **Por qué no es defecto:** la dirección de prueba de `cliente@fixora.test` estaba en la CDMX y el técnico en Torreón. El servidor de rutas solo tiene mapas de Coahuila y Durango, así que la app usó la ruta de respaldo en línea recta, que es lo esperado. Se cambió la dirección principal de la cuenta de prueba a Torreón.

### DEF-AND-19 · Deja empezar una cita con «En línea» apagado (descartado)

- **Origen:** simulación
- **Qué se vio:** el técnico pudo iniciar una cita sin estar en línea.
- **Por qué no es defecto:** se decidió que «En línea» solo sirve para recibir solicitudes inmediatas y emergencias. Una cita ya está asignada, así que el técnico puede atenderla aunque no esté recibiendo solicitudes nuevas.

### DEF-AND-20 · El campo de detalles solo responde al tocar su primera línea

- **Severidad:** Media · **Estado:** Resuelto · **Origen:** manual, 6 de diciembre de 2026
- **Cómo reproducirlo:** en el formulario para pedir un servicio, tocar el campo «Cuéntale al técnico qué pasa…» en su segunda o tercera línea.
- **Resultado esperado:** que el campo reciba el foco y se abra el teclado. **Obtenido:** no pasa nada; solo responde si se toca la primera línea. Sin el foco, la tecla de espacio del teclado activó el botón «Regresar».
- **Causa probable:** la zona que recibe el toque solo cubre la altura de una línea y no la del campo completo.
- **Causa:** el recuadro medía 96 dp, pero el campo de texto de adentro solo medía una línea.
- **Resolución:** ahora el campo de texto es todo el recuadro (el borde y el relleno van en su `decorationBox`). Con el campo enfocado, el teclado ya no puede activar otro botón. Lo cubre la prueba E2E `campo_de_detalles_responde_en_todo_el_recuadro`, que pasó en el celular el 7 de diciembre.

### DEF-AND-21 · Una cita pendiente con la fecha vencida sigue «Buscando técnico»

- **Severidad:** Media · **Estado:** Abierto · **Origen:** manual, 6 de diciembre de 2026
- **Cómo reproducirlo:** agendar una cita que el negocio no responde y dejar que pase su fecha (por ejemplo, la de Electricidad Torreón del 24 de noviembre).
- **Resultado esperado:** que la cita venza sola y el cliente lo sepa. **Obtenido:** sigue en «Buscando técnico» en Actividad y el inicio del cliente muestra «Esperando respuesta de…» para siempre.
- **Causa probable:** la API solo vence las solicitudes inmediatas a los 5 minutos; las citas pendientes no tienen un vencimiento cuando pasa su hora.
- **Qué falta:** que la API marque como vencida una cita pendiente cuando ya pasó su hora de inicio, y que la app deje de mostrarla como en espera.

### DEF-AND-22 · El resumen del servicio terminado muestra el precio base, no el total

- **Severidad:** Media · **Estado:** Resuelto · **Origen:** manual, 6 de diciembre de 2026
- **Cómo reproducirlo:** el técnico propone un ajuste de +$150 a un servicio de $300, el cliente lo acepta y el técnico finaliza el servicio.
- **Resultado esperado:** que la tarjeta del resumen diga $450. **Obtenido:** dice $300, aunque el pago se registra correctamente por $450.
- **Causa:** la tarjeta de resumen mostraba `agreedPrice ?: basePrice`, el precio sin ajustes.
- **Resolución:** la tarjeta usa `summaryPriceCents`, que es el total con los ajustes aprobados (el mismo de «Ver desglose»). Si la solicitud todavía no tiene precio, no muestra nada. Lo cubren dos pruebas en `AdjustmentPreviewTest`.

## Incidentes del proyecto

Los problemas que no son defectos de la app, sino del entorno o de la organización (la falla de la laptop, los recursos de la máquina virtual, la falta de emulador, Firebase sin configurar y Plane desactualizado), están en el registro de incidentes de la Unidad 3 (AND-01, 02, 03, 07 y 10).
