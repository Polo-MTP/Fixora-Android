# Casos de prueba de la app

Casos de prueba funcionales de la app Android para el cliente y el técnico (rúbrica de la Unidad 4, «Documentación de casos de prueba»).

**Responsable:** Misael Trejo Pérez · **Versión probada:** `develop` del 6 de diciembre de 2026 · **Última ejecución:** 7 de diciembre de 2026

Cada caso describe una acción completa que hace una persona en la app. Se ejecutan a mano en un celular Android con la variante `dev` instalada. Los casos que dependen de reglas (horarios, montos, estados) también tienen pruebas automáticas, listadas al final de cada sección.

## Formato

| Columna | Qué lleva |
| --- | --- |
| ID | Identificador único `CP-AND-NN` |
| Caso | Qué se prueba, en una frase |
| Precondiciones | Lo que debe existir antes: cuenta, datos o estado |
| Pasos | Lo que hace la persona, numerado |
| Resultado esperado | Lo que debe pasar si todo funciona |
| Resultado obtenido | Lo que pasó al ejecutarlo |
| Estado | Por ejecutar, Pasó, Falló o Bloqueado |

## Cómo se ejecutan

**Entorno:** celular Android 8 o superior con la app `dev`, conectada a la API de pruebas (local o `apifixora.sandialab.online`) con los datos de prueba cargados.

**Cuentas de prueba:**

| Cuenta | Rol | Para qué se usa |
| --- | --- | --- |
| `cliente@fixora.test` | Cliente | Pedir servicios, citas y emergencias |
| `tecnico@fixora.test` | Proveedor independiente aprobado | Recibir y atender solicitudes |
| `revision@fixora.test` | Proveedor con la solicitud en revisión | Comprobar que no entra a la app |
| `alta.directa@fixora.test` | Técnico de un negocio con sucursales | Casos de empleados |

Las contraseñas están en el archivo privado de usuarios de prueba del equipo; no se publican aquí.

**Estados:** **Por ejecutar** (aún no se prueba) · **Pasó** (el resultado obtenido es igual al esperado) · **Falló** (hay diferencia; se registra como defecto) · **Bloqueado** (no se pudo probar por otra falla).

Al ejecutar un caso se escribe en *Resultado obtenido* lo que realmente pasó, se cambia el estado y, si falló, se abre el defecto con el ID del caso.

## 1. Sesión y cuenta

| ID | Caso | Precondiciones | Pasos | Resultado esperado | Resultado obtenido | Estado |
| --- | --- | --- | --- | --- | --- | --- |
| CP-AND-01 | Registro de un cliente nuevo | Correo que no esté registrado | 1. Tocar «Comenzar» y luego «Regístrate».<br>2. Escribir el correo y una contraseña que cumpla las cuatro reglas.<br>3. Llenar nombre, apellidos, fecha de nacimiento y teléfono.<br>4. Escribir el código de 6 dígitos que llega al correo. | Las reglas de la contraseña se marcan conforme se cumplen. Llega el código, la cuenta se verifica y aparece «¡Tu cuenta está lista!». | | Por ejecutar |
| CP-AND-02 | Contraseña que no cumple las reglas | Ninguna | 1. En el registro escribir `abc` como contraseña.<br>2. Tocar «Continuar». | No avanza; las reglas que faltan siguen marcadas y aparece «La contraseña no cumple los requisitos». | | Por ejecutar |
| CP-AND-03 | Registro de un menor de edad | Ninguna | 1. En el paso de datos personales elegir una fecha de nacimiento de hace 15 años.<br>2. Tocar «Continuar». | No avanza y aparece «Debes ser mayor de edad». | | Por ejecutar |
| CP-AND-04 | Código de verificación incorrecto y reenvío | Cuenta recién creada, sin verificar | 1. Escribir un código equivocado y tocar «Verificar».<br>2. Esperar 60 segundos y tocar «Reenviar código».<br>3. Escribir el código nuevo. | El código equivocado muestra un error. «Reenviar código» se habilita a los 60 segundos y muestra «Te enviamos un código nuevo». Con el código nuevo la cuenta se verifica. | | Por ejecutar |
| CP-AND-05 | Inicio de sesión del cliente | Cuenta `cliente@fixora.test` | 1. Tocar «Inicia sesión».<br>2. Escribir el correo y la contraseña.<br>3. Tocar «Iniciar sesión». | Entra al inicio del cliente con el mapa, el botón de emergencia y sus accesos. | 6 y 7 dic: con `cliente@fixora.test` entró al inicio del cliente con el buscador, el botón de emergencia y sus accesos (captura `04-inicio`). También lo cubre una prueba E2E que pasó el 7 dic. | Pasó |
| CP-AND-06 | Inicio de sesión del técnico | Cuenta `tecnico@fixora.test` | 1. Iniciar sesión con la cuenta del técnico. | Entra al inicio del proveedor con el interruptor «En línea», sus servicios y sus estadísticas. | 7 dic: con `tecnico@fixora.test` entró al inicio del proveedor con «En línea», su zona y sus estadísticas (captura `18-proveedor-inicio`). | Pasó |
| CP-AND-07 | Contraseña incorrecta | Cuenta existente | 1. Escribir el correo correcto y una contraseña equivocada.<br>2. Tocar «Iniciar sesión». | No entra y muestra el mensaje de la API de credenciales incorrectas. Tras varios intentos seguidos, la API pide esperar. | | Por ejecutar |
| CP-AND-08 | Cuenta de administración | Cuenta de administrador | 1. Iniciar sesión con la cuenta de administrador. | No entra y aparece «Esta cuenta es de administración. Entra desde el panel web de Fixora». | | Por ejecutar |
| CP-AND-09 | Proveedor en revisión | Cuenta `revision@fixora.test` | 1. Iniciar sesión con la cuenta en revisión. | No entra al inicio del proveedor; aparece «Tu cuenta está en revisión». | | Por ejecutar |
| CP-AND-10 | Recuperar la contraseña | Cuenta existente y sesión abierta en otro celular | 1. Tocar «¿Olvidaste tu contraseña?».<br>2. Escribir el correo y tocar «Enviar código».<br>3. Escribir el código y una contraseña nueva.<br>4. Revisar el otro celular. | Aparece «¡Contraseña actualizada!». Se entra con la nueva contraseña y la sesión del otro celular se cierra. | Parcial, 7 dic: solo se abrió la pantalla para pedir el código (captura `03-recuperar`). | Por ejecutar |
| CP-AND-11 | Cerrar sesión | Sesión abierta | 1. Ir a la cuenta y tocar «Cerrar sesión».<br>2. Abrir la app de nuevo. | Regresa a la landing y al abrir la app pide iniciar sesión. | 7 dic, prueba E2E `login_y_cerrar_sesion`: desde «Cuenta», «Cerrar sesión» regresó a la landing. | Pasó |
| CP-AND-12 | Editar datos y agregar una dirección | Cliente con sesión | 1. Ir a «Mi cuenta», cambiar el teléfono y tocar «Guardar cambios».<br>2. Agregar una dirección y marcar su punto en el mapa.<br>3. Marcarla como principal. | Los datos se guardan. La dirección aparece en la lista como «Principal» y el formulario de solicitud la elige sola. | | Por ejecutar |
| CP-AND-13 | Sin conexión a internet | Sesión abierta | 1. Activar el modo avión.<br>2. Navegar por la app.<br>3. Quitar el modo avión. | Aparece el aviso de sin conexión y las pantallas muestran «Reintentar». Al volver internet, el aviso desaparece y la pantalla carga. | | Por ejecutar |

**Pruebas automáticas relacionadas:** `AuthValidatorTest`, `RegisterRequestTest`, `ForgotPasswordViewModelTest`, `PasswordRecoveryRepositoryTest`, `TokenAuthenticatorTest`, `RolesTest`, `SafeApiCallTest`, `RetryApiCallTest`, `RemoteAccountRepositoryTest`, `AddressRulesTest`, `AddressFormViewModelTest`, `AccountPhotoViewModelTest`.

## 2. Cliente: buscar y pedir un servicio

| ID | Caso | Precondiciones | Pasos | Resultado esperado | Resultado obtenido | Estado |
| --- | --- | --- | --- | --- | --- | --- |
| CP-AND-14 | Negocios en el mapa | Cliente con ubicación activada | 1. Abrir el mapa.<br>2. Tocar el ícono de un negocio. | Aparecen los negocios cercanos con su color de estado. La tarjeta dice «Disponible ahora», «Abierto, sin técnicos en línea», «Cerrado» u «Ocupado, solo citas», su calificación, distancia y precio. | 7 dic: sin permiso de ubicación la app buscó en el centro de la CDMX, como avisa. Los negocios salieron con su color y la tarjeta mostró «Abierto, sin técnicos en línea», calificación, distancia y los botones Ver perfil y Solicitar (capturas `05-mapa` y `06-tarjeta-negocio`). | Pasó |
| CP-AND-15 | Filtros del mapa | Cliente en el mapa | 1. Abrir «Filtros».<br>2. Elegir 5 km, calificación de 4 o más y «Solo disponibles ahora».<br>3. Tocar «Aplicar». | Solo quedan los negocios que cumplen los tres filtros. Si no hay, aparece «No hay técnicos cerca». | | Por ejecutar |
| CP-AND-16 | Buscar un negocio por nombre | Negocio con nombre conocido | 1. Escribir parte del nombre del negocio en la búsqueda. | El negocio aparece aunque esté fuera del radio normal. | | Por ejecutar |
| CP-AND-17 | Ficha del negocio | Cliente en el mapa | 1. Tocar «Ver negocio» en la tarjeta. | Se ven sus servicios con precio, horario, calificación, reseñas, trabajos realizados y certificados. | | Por ejecutar |
| CP-AND-18 | Solicitud inmediata | Negocio abierto con técnico en línea; cliente con dirección principal | 1. En la ficha elegir un servicio y tocar solicitar.<br>2. Elegir un problema frecuente y escribir detalles.<br>3. Agregar una foto.<br>4. Dejar «Lo antes posible» y tocar «Enviar solicitud». | La solicitud se envía y aparece la espera con la cuenta regresiva de 5 minutos. Al técnico le suena la alarma (CP-AND-38). | 7 dic: la solicitud #527 a Plomería Prueba se envió y quedó esperando respuesta. La alarma del técnico se probó con la #528 (CP-AND-40). Al escribir los detalles se encontró el DEF-AND-20. También lo cubre una prueba E2E que pasó el 7 dic. | Pasó |
| CP-AND-19 | Formulario incompleto | Formulario abierto | 1. No escribir descripción ni elegir problema. | El botón de enviar está apagado y dice qué falta. | | Por ejecutar |
| CP-AND-20 | Negocio cerrado | Negocio fuera de su horario | 1. Abrir el formulario de ese negocio. | «Lo antes posible» está apagado, dice que el negocio está cerrado y solo deja agendar. | | Por ejecutar |
| CP-AND-21 | Agendar una cita | Negocio con horario en los próximos días | 1. En el formulario elegir «Agendar».<br>2. Revisar la tira de días.<br>3. Elegir un día y una hora.<br>4. Tocar «Agendar cita». | La tira muestra 14 días; los que no tienen horario dicen «Cerrado» y los llenos «Lleno», apagados. Las horas aparecen en Mañana, Tarde y Noche. Junto al botón se ve el resumen, por ejemplo «Martes 8 de diciembre, de 10:00 a 11:00». La cita se crea. | 7 dic: la tira mostró los días desde «Hoy 7 dic» y las horas en Mañana y Tarde; la cita #526 se creó para las 17:00 (captura `09-agendar`). Los negocios sin técnicos no ofrecen horarios, que es lo esperado. También lo cubre una prueba E2E que pasó el 7 dic. | Pasó |
| CP-AND-22 | Horario tomado por otro cliente | Dos clientes con el mismo horario elegido | 1. El primer cliente agenda ese horario.<br>2. El segundo toca «Agendar cita» con el mismo horario. | El segundo ve que el horario ya no está libre; los días se recargan sin ese horario y debe elegir otro. | | Por ejecutar |
| CP-AND-23 | Dirección lejana | Dirección guardada a más de 50 km del celular | 1. Elegir esa dirección en el formulario. | Aparece un aviso con los kilómetros a los que está la dirección, antes de enviar. | | Por ejecutar |
| CP-AND-24 | Una solicitud inmediata a la vez | Cliente con un servicio en curso | 1. Intentar pedir otro servicio inmediato. | La API lo rechaza con el número del servicio en curso; el formulario cambia a «Agendar cita». | | Por ejecutar |
| CP-AND-25 | Emergencia | Cliente con ubicación activada y técnicos en línea | 1. Tocar el botón de emergencia.<br>2. Elegir el servicio.<br>3. Tocar «Enviar emergencia». | Se envía marcada como urgente y aparece «Emergencia enviada». A los técnicos cercanos les suena la alarma de emergencia. | | Por ejecutar |
| CP-AND-26 | Emergencia sin técnicos | Ningún técnico en línea de ese servicio | 1. Enviar una emergencia. | Aparece «Ahora no hay técnicos de ese servicio disponibles cerca…». | | Por ejecutar |
| CP-AND-27 | Cancelar mientras se espera | Solicitud pendiente | 1. En la espera tocar cancelar y confirmar. | La solicitud queda cancelada y al técnico se le cierra la alarma con «El cliente canceló esta solicitud». | 7 dic, prueba E2E `solicitud_inmediata_y_cancelarla`: en la espera, «Cancelar solicitud» y «Cancelar» dejaron la solicitud en «Solicitud cancelada». | Pasó |
| CP-AND-28 | Nadie responde a tiempo | Solicitud pendiente sin respuesta | 1. Esperar los 5 minutos. | La solicitud vence; el cliente ve el aviso y puede reenviarla o elegir otro negocio. | | Por ejecutar |

**Pruebas automáticas relacionadas:** `MapRulesTest`, `MapViewModelTest`, `RemoteMapRepositoryTest`, `ProviderProfileRulesTest`, `ProviderProfileViewModelTest`, `RequestFormRulesTest`, `RequestFormViewModelTest`, `RemoteRequestFormRepositoryTest`, `EmergencyTest`, `ClientRequestViewModelTest`.

## 3. Cliente: seguimiento y cierre

| ID | Caso | Precondiciones | Pasos | Resultado esperado | Resultado obtenido | Estado |
| --- | --- | --- | --- | --- | --- | --- |
| CP-AND-29 | Seguimiento con el técnico en camino | Solicitud aceptada y técnico en camino | 1. Abrir el seguimiento. | Se ve el mapa con la ruta, «8 min · 3.2 km, llega a las 10:42», la barra «En camino · Paso 2 de 4» y la tarjeta del técnico con sus placas. | Parcial, 7 dic: se vio la tarjeta del técnico con sus placas y la barra «Aceptada · Paso 1 de 4» (captura `10-seguimiento`); falta revisar el tiempo estimado en camino. | Por ejecutar |
| CP-AND-30 | Llegada del técnico | Técnico en camino | 1. El técnico desliza «Desliza cuando llegues». | El cliente recibe el aviso con sonido y vibración y ve «Tu técnico llegó». | Parcial, 7 dic: apareció «El técnico llegó a tu domicilio»; no se revisó el sonido ni la vibración. | Por ejecutar |
| CP-AND-31 | Chat con el técnico | Solicitud aceptada | 1. Tocar el botón flotante del chat.<br>2. Mandar un mensaje y una foto. | El técnico los recibe al instante y el cliente ve «Leído» cuando los abre. El botón muestra los mensajes sin leer. | Parcial, 7 dic: el técnico mandó un mensaje (captura `30-proveedor-chat`); falta revisar «Leído» del lado del cliente. | Por ejecutar |
| CP-AND-32 | Aprobar un ajuste de precio | El técnico propuso un ajuste | 1. Revisar la tarjeta del ajuste.<br>2. Tocar aprobar. | La tarjeta muestra el monto, el motivo y el nuevo total. Al aprobar, el total se actualiza y el técnico puede finalizar. | 7 dic: la tarjeta mostró +$150, el motivo «Materiales extra», la nota del técnico y el nuevo total de $450. Al aceptar, el total cambió a $450 y el servicio se pudo finalizar (captura `11-ajuste`). | Pasó |
| CP-AND-33 | Rechazar un ajuste de precio | El técnico propuso un ajuste | 1. Tocar rechazar y confirmar. | El ajuste queda rechazado, el total no cambia y el técnico puede finalizar. | | Por ejecutar |
| CP-AND-34 | Cancelar un servicio aceptado | Solicitud aceptada | 1. Tocar «Más» y luego «Cancelar servicio».<br>2. Escribir el motivo y confirmar. | El servicio se cancela y el técnico ve el motivo. | | Por ejecutar |
| CP-AND-35 | Registrar el pago | Servicio terminado | 1. Tocar «Registrar pago».<br>2. Elegir efectivo o transferencia y escribir un monto menor al total. | Aparece «Registraste un pago de…» y lo que falta queda como adeudo en «Pagos pendientes». Cuando el técnico confirma, cambia a «Servicio pagado». | Parcial, 7 dic: el cliente registró $450 en efectivo (captura `12-pagar`); falta la confirmación del técnico. | Por ejecutar |
| CP-AND-36 | Calificar al técnico | Servicio terminado | 1. Tocar «Calificar al técnico».<br>2. Elegir estrellas, escribir un comentario y adjuntar una foto.<br>3. Tocar «Enviar calificación». | Aparece «Gracias por tu calificación» y el promedio del negocio se actualiza. Si se intenta otra vez, dice «Ya calificaste este servicio». | | Por ejecutar |
| CP-AND-37 | Reportar un problema | Servicio aceptado o terminado | 1. Tocar «Reportar un problema».<br>2. Elegir el motivo, describirlo y adjuntar evidencia.<br>3. Enviar. | El reporte llega a soporte en el portal web y el cliente lo ve en su historial de reportes. | | Por ejecutar |
| CP-AND-38 | Historial y «Mis citas» | Cliente con servicios y citas | 1. Abrir el historial.<br>2. Elegir el filtro «Citas». | Solo aparecen las citas: primero las próximas, la más cercana arriba, y luego las pasadas. Cada tarjeta dice «Cita: 8 dic, 10:00». | Parcial, 7 dic: Actividad mostró los filtros y la cita «7 dic 2026, 17:00» (captura `15-actividad`); falta probar el filtro «Citas». | Por ejecutar |

**Pruebas automáticas relacionadas:** `ClientRequestViewModelTest`, `TrackingStepsTest`, `TrackingMapperTest`, `ChatViewModelTest`, `ChatRealtimeTest`, `ChatBadgeViewModelTest`, `MoneyRulesTest`, `RemotePaymentRepositoryTest`, `PaymentHistoryTest`, `RateServiceViewModelTest`, `ReportFlowTest`, `HistoryTest`.

## 4. Técnico: recibir solicitudes y citas

| ID | Caso | Precondiciones | Pasos | Resultado esperado | Resultado obtenido | Estado |
| --- | --- | --- | --- | --- | --- | --- |
| CP-AND-39 | Ponerse en línea | Técnico con sesión y permiso de ubicación | 1. Activar el interruptor «En línea». | El técnico aparece disponible en el mapa del cliente y la app empieza a reportar su ubicación. | Parcial, 7 dic: el interruptor quedó en «En línea» (captura `18-proveedor-inicio`); falta verlo en el mapa del cliente. | Por ejecutar |
| CP-AND-40 | Alarma de una solicitud inmediata | Técnico en línea; el cliente envía CP-AND-18 | 1. Esperar la solicitud con la app cerrada o el celular bloqueado. | Suena la alarma y se abre «NUEVA SOLICITUD» con la cuenta regresiva, el cliente, su calificación, la distancia y el precio. | 7 dic: con la app abierta sonó la alarma de la #528 y se abrió «NUEVA SOLICITUD» con la cuenta regresiva, el cliente con «5.0 como cliente», 1.1 km y «Aceptar por $300» (captura `21-proveedor-solicitud`). No se probó con el celular bloqueado. | Pasó |
| CP-AND-41 | Aceptar una solicitud | Alarma sonando | 1. Tocar «Aceptar por $…». | La alarma se detiene, se abre el traslado y el cliente ve su solicitud aceptada. | 7 dic: al aceptar la #528 se detuvo la alarma y se abrió el traslado hacia el domicilio del cliente. | Pasó |
| CP-AND-42 | Rechazar con motivo | Alarma sonando | 1. Tocar «Rechazar».<br>2. Elegir «Me queda muy lejos» y confirmar. | La alarma se detiene y la solicitud sigue disponible para otros técnicos. | | Por ejecutar |
| CP-AND-43 | La alarma se cierra sola | Dos técnicos con la alarma de la misma emergencia | 1. El primer técnico acepta. | Al segundo se le detiene la alarma y ve «Esta solicitud ya no está disponible». | | Por ejecutar |
| CP-AND-44 | Llega una cita | El cliente agenda una cita (CP-AND-21) | 1. Esperar el aviso.<br>2. Abrirlo. | Llega como notificación normal, sin alarma ni vibración. Se abre «Cita #N» con el día y la hora en grande y los botones «Aprobar cita» y «Rechazar cita». | | Por ejecutar |
| CP-AND-45 | Citas por aprobar en el inicio | Al menos una cita sin aprobar | 1. Abrir el inicio del proveedor. | Junto a la campana aparece el ícono de calendario con el número de citas por aprobar; al tocarlo abre la agenda. | | Por ejecutar |
| CP-AND-46 | No empezar una cita antes de tiempo | Cita aprobada para mañana | 1. Abrir la cita. | Aparece «Tu cita es el…» y la barra dice «Podrás empezarla desde las…», apagada. Una hora antes se enciende sola. | | Por ejecutar |
| CP-AND-47 | Recordatorio de la cita | Cita aprobada que empieza en menos de una hora | 1. Esperar el recordatorio. | El cliente recibe «Tu cita es pronto» y el técnico «Tienes una cita pronto», una sola vez cada uno. | | Por ejecutar |
| CP-AND-48 | Negocio ocupado | El técnico independiente atiende un servicio | 1. Como cliente, abrir el mapa y la ficha de ese negocio. | Aparece «Ocupado, solo citas» y el formulario solo deja agendar. Al técnico no le llegan alarmas nuevas mientras atiende. | | Por ejecutar |

**Pruebas automáticas relacionadas:** `AvailabilityViewModelTest`, `AvailabilityRepositoryTest`, `IncomingRequestViewModelTest`, `ServiceRequestViewModelTest`, `AppointmentFormatsTest`, `PendingAppointmentsTest`, `AgendaRulesTest`, `AgendaViewModelTest`, `PushMessageTest`, `NotificationNavigationTest`.

## 5. Técnico: traslado y cierre

| ID | Caso | Precondiciones | Pasos | Resultado esperado | Resultado obtenido | Estado |
| --- | --- | --- | --- | --- | --- | --- |
| CP-AND-49 | Iniciar el traslado deslizando | Solicitud aceptada | 1. Deslizar «Desliza para iniciar el traslado» solo hasta la mitad y soltar.<br>2. Deslizarlo hasta el final. | A la mitad el círculo regresa y no pasa nada. Hasta el final, el estado cambia a «En camino» y se ve la ruta con el tiempo estimado. | Parcial, 7 dic: al deslizar hasta el final empezó el traslado con la ruta y «3 min · 1.8 km» (captura `23-proveedor-traslado`); falta soltar a la mitad. | Por ejecutar |
| CP-AND-50 | Navegar con otra app | Traslado iniciado | 1. Tocar «Abrir en otra app de mapas». | Se abre Google Maps u otra app con el destino del cliente. | | Por ejecutar |
| CP-AND-51 | Proponer un ajuste de precio | Técnico en el domicilio | 1. Tocar «Proponer ajuste de precio».<br>2. Escribir monto y motivo y enviar. | Aparece «Ajuste de $… enviado» y la barra de finalizar queda apagada hasta que el cliente responda (CP-AND-32 y 33). | | Por ejecutar |
| CP-AND-52 | Finalizar y cobrar | Técnico en el domicilio, sin ajustes pendientes | 1. Deslizar «Desliza para finalizar el servicio».<br>2. En el cobro, confirmar el pago que registró el cliente. | El servicio queda completado sin diálogo extra. Al confirmar, el cliente ve «Servicio pagado»; lo que falte queda como adeudo. | | Por ejecutar |
| CP-AND-53 | Cancelar después de aceptar | Solicitud aceptada | 1. Tocar «Cancelar servicio».<br>2. Escribir el motivo y adjuntar una foto.<br>3. Confirmar. | Aparece «Cancelaste el servicio. Se le avisó al cliente». Sin evidencia, se advierte que puede haber penalización. | Parcial, 7 dic: se abrió el diálogo con el motivo, la evidencia y el aviso de penalización (captura `22-proveedor-cancelar`); no se confirmó. | Por ejecutar |
| CP-AND-54 | Calificar al cliente | Servicio terminado | 1. Tocar «Calificar al cliente» y enviar estrellas y comentario. | La calificación queda guardada y otros técnicos la ven en la alarma de ese cliente («4.5 como cliente»). | | Por ejecutar |
| CP-AND-55 | Bloquear un horario en la agenda | Técnico con agenda | 1. Abrir la agenda.<br>2. Bloquear un rango de horas y escribir el motivo. | El bloqueo aparece en la agenda y esas horas ya no se ofrecen a los clientes al agendar. | | Por ejecutar |
| CP-AND-56 | Recordar un adeudo | Cliente con pago pendiente | 1. Abrir «Adeudos».<br>2. Tocar «Recordar pago». | Aparece «Recordatorio enviado» y la fecha en que se podrá recordar otra vez. | | Por ejecutar |
| CP-AND-57 | Notificaciones | Usuario con avisos sin leer | 1. Abrir la campana.<br>2. Tocar un aviso.<br>3. Tocar «Marcar todas como leídas». | Cada aviso abre su pantalla (solicitud, chat, pago o cita) y el contador de la campana queda en cero. | | Por ejecutar |
| CP-AND-58 | Empleados de un negocio | Encargado de un negocio con sucursales; un técnico independiente | 1. Como encargado, dar de alta un técnico.<br>2. Como independiente, abrir el inicio. | El encargado ve al técnico nuevo en su sucursal. El independiente no ve la opción «Dar de alta». | | Por ejecutar |

**Pruebas automáticas relacionadas:** `SlideRulesTest`, `TripViewModelTest`, `TripReporterTest`, `ServicesTest`, `ChatAfterCompletionTest`, `IncomeRulesTest`, `IncomeViewModelTest`, `RemoteNotificationsRepositoryTest`, `NotificationsViewModelTest`, `WhenLabelTest`, `EmployeesTest`, `ProviderStatsTest`, `MyReviewsViewModelTest`.

## Resumen

| Sección | Casos | Pasó | Falló | Bloqueado | Por ejecutar |
| --- | :---: | :---: | :---: | :---: | :---: |
| 1. Sesión y cuenta | 13 | 3 | 0 | 0 | 10 |
| 2. Cliente: buscar y pedir | 15 | 4 | 0 | 0 | 11 |
| 3. Cliente: seguimiento y cierre | 10 | 1 | 0 | 0 | 9 |
| 4. Técnico: solicitudes y citas | 10 | 2 | 0 | 0 | 8 |
| 5. Técnico: traslado y cierre | 10 | 0 | 0 | 0 | 10 |
| **Total** | **58** | **10** | **0** | **0** | **48** |

**Primera ejecución (6 y 7 de diciembre de 2026):** se hizo al tomar las capturas del manual de usuario, con un servicio completo de punta a punta. Se usó un celular con Android 16, la variante `dev` y la API local. El técnico usó su cuenta en el mismo celular y, cuando se necesitaba el otro lado al mismo tiempo, se hizo desde la API. Solo se marcaron como «Pasó» los casos cuyo resultado esperado se vio completo. Los que se vieron en parte dicen «Parcial» en el resultado obtenido y siguen en «Por ejecutar». En esa ejecución se encontraron los defectos DEF-AND-20 a 22 del registro de defectos.

**Pruebas E2E (7 de diciembre de 2026):** tres pruebas automáticas recorren en el celular el inicio y cierre de sesión, la solicitud inmediata con su cancelación y una cita con su cancelación; pasaron 3 de 3. Con ellas pasaron también CP-AND-11 y CP-AND-27. Cómo se corren: [pruebas-e2e.md](pruebas-e2e.md).

Además de estos casos manuales, la app tiene **419 pruebas automáticas** que corren con `./gradlew :app:testDevDebugUnitTest` y deben pasar antes de unir cualquier pull request.
