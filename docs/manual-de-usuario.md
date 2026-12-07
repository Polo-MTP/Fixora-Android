# Manual de usuario de la app Fixora

Cómo usar la app Android de Fixora como **cliente** y como **proveedor** (rúbrica de la Unidad 4, «Documentación de usuario / manual»).

**Versión:** 1.2.0 · **Actualizado:** 7 de diciembre de 2026

## Contenido

1. [Qué es Fixora](#1-qué-es-fixora)
2. [Instalación](#2-instalación)
3. [Cuentas de prueba](#3-cuentas-de-prueba)
4. [Primeros pasos](#4-primeros-pasos)
5. [Manual del cliente](#5-manual-del-cliente)
6. [Manual del proveedor](#6-manual-del-proveedor)
7. [Avisos y notificaciones](#7-avisos-y-notificaciones)
8. [Estados de un servicio](#8-estados-de-un-servicio)
9. [Problemas frecuentes](#9-problemas-frecuentes)

## 1. Qué es Fixora

Fixora conecta a personas que necesitan un servicio en su casa o en la calle (plomería, electricidad, cerrajería, mecánica y otros) con negocios y técnicos verificados que están cerca.

| Rol | Qué hace en la app |
| --- | --- |
| **Cliente** | Busca negocios en el mapa, pide un servicio inmediato, agenda una cita o manda una emergencia, sigue al técnico en tiempo real, paga y califica |
| **Proveedor** | Técnico independiente, gerente o empleado de un negocio. Se pone en línea, recibe solicitudes con alarma, se traslada, cobra y administra su agenda |

Los proveedores **se registran en el portal web**, no en la app: ahí suben sus documentos y el administrador los aprueba. El administrador y el equipo de soporte también trabajan en el portal web.

## 2. Instalación

1. Descarga el APK desde la página de **Releases** del repositorio ([Fixora-Android](https://github.com/Polo-MTP/Fixora-Android/releases)).
2. Ábrelo en el celular. Si Android lo pide, permite **instalar apps de fuentes desconocidas** para el navegador o el administrador de archivos.
3. Toca **Instalar** y luego **Abrir**.

**Requisitos:** Android 8.0 o superior, conexión a internet, ubicación (GPS) y, para recibir solicitudes, permitir notificaciones.

## 3. Cuentas de prueba

| Cuenta | Rol | Para probar |
| --- | --- | --- |
| `cliente@fixora.test` | Cliente | Pedir servicios, citas y emergencias, seguimiento, pagos y reseñas |
| `tecnico@fixora.test` | Técnico independiente aprobado | Recibir y atender solicitudes y citas |
| `alta.directa@fixora.test` | Técnico de un negocio con sucursales | Trabajar como empleado de un negocio |
| `revision@fixora.test` | Proveedor con la solicitud en revisión | Ver que no puede entrar hasta ser aprobado |

Las contraseñas se entregan al profesor por separado; no se publican en el repositorio.

**Para probar un servicio completo** se necesitan dos celulares: uno con la cuenta del cliente y otro con la del técnico.

## 4. Primeros pasos

### Crear una cuenta de cliente

1. Abre la app y toca **Comenzar**.
2. Toca **Regístrate**.
3. **Paso 1 de 3:** escribe tu correo y una contraseña. Debe tener 8 caracteres o más, una mayúscula, una minúscula y un número; las reglas se marcan conforme las cumples.
4. **Paso 2 de 3:** escribe tu nombre, apellidos, fecha de nacimiento (debes ser mayor de edad) y teléfono de 10 dígitos.
5. **Paso 3 de 3:** escribe el código de 6 dígitos que te llega al correo. Si no llega, puedes pedir otro después de 60 segundos.
6. Verás «¡Tu cuenta está lista!».

<p>
  <img src="imagenes/manual/02-registro.png" alt="Paso 1 del registro: correo y contraseña con sus reglas" width="240">
</p>

### Iniciar sesión

1. En la landing toca **Inicia sesión**.
2. Escribe tu correo y contraseña y toca **Iniciar sesión**.
3. La app te lleva al inicio de tu rol: el del cliente o el del proveedor.

La sesión queda guardada de forma segura en el celular: no tienes que iniciar sesión cada vez que abres la app.

<p>
  <img src="imagenes/manual/01-login.png" alt="Pantalla para iniciar sesión" width="240">
</p>

### Recuperar la contraseña

1. En el inicio de sesión toca **¿Olvidaste tu contraseña?**
2. Escribe tu correo y toca **Enviar código**.
3. Escribe el código de 6 dígitos que te llega y tu contraseña nueva.
4. Por seguridad, se cierran las sesiones que tenías abiertas en otros celulares.

<p>
  <img src="imagenes/manual/03-recuperar.png" alt="Pantalla para recuperar la contraseña" width="240">
</p>

### Permisos

La primera vez la app pide:

- **Ubicación:** para mostrar los negocios cercanos y, si eres técnico, para que el cliente te vea llegar.
- **Notificaciones:** para avisarte de tus solicitudes, citas, mensajes y pagos.

Si los niegas, la app sigue funcionando, pero sin esas funciones. Los puedes activar después en los ajustes del celular.

## 5. Manual del cliente

El cliente tiene cuatro pestañas abajo: **Inicio**, **Mapa**, **Actividad** y **Cuenta**.

### 5.1 Inicio

- **Buscador y servicios:** toca un servicio (Plomería, Electricidad, …) para ver en el mapa los negocios que lo ofrecen.
- **Botón de emergencia:** para algo urgente (ver 5.5).
- **Servicio en curso:** si tienes una solicitud abierta, aparece arriba con su estado («Esperando respuesta de…», «En camino»…). Tócala para abrirla.
- **Últimos negocios:** los negocios a los que les has pedido, para repetir rápido.
- **Pagos pendientes:** si debes algo de un servicio, aparece el total por pagar.

<p>
  <img src="imagenes/manual/04-inicio.png" alt="Inicio del cliente con el servicio en curso, el pago pendiente, el buscador y el botón de emergencia" width="240">
</p>

### 5.2 Buscar en el mapa

1. Abre la pestaña **Mapa**. Verás los negocios cercanos con un color según su disponibilidad:
   - **Verde, «Disponible ahora»:** abierto y con técnicos en línea.
   - **Naranja, «Abierto, sin técnicos en línea»:** abierto, pero nadie conectado en este momento.
   - **Rojo, «Ocupado, solo citas»:** sus técnicos están atendiendo otro servicio.
   - **Gris, «Cerrado»:** fuera de su horario.
2. Elige un servicio arriba o escribe el **nombre del negocio** en el buscador.
3. En **Filtros** puedes elegir la distancia, la calificación mínima, el precio máximo y «Solo disponibles ahora».
4. Toca un negocio. Abajo aparece su tarjeta con calificación, distancia y precio, y dos botones:
   - **Ver perfil:** su ficha completa.
   - **Solicitar** (o **Agendar**, si está cerrado u ocupado): abre directo el formulario.
5. Si mueves el mapa, toca **Buscar en esta zona** para ver los negocios de ahí.

<p>
  <img src="imagenes/manual/05-mapa.png" alt="Mapa con los negocios cercanos y los filtros por servicio" width="240">
  <img src="imagenes/manual/06-tarjeta-negocio.png" alt="Tarjeta de un negocio con los botones Ver perfil y Solicitar" width="240">
</p>

### 5.3 Ficha del negocio

Muestra los servicios con su precio base, el horario, la calificación con sus reseñas, los trabajos realizados y los certificados. Desde aquí también puedes solicitar.

### 5.4 Pedir un servicio

1. Toca **Solicitar** en la ficha o en la tarjeta del mapa.
2. Elige el **servicio** si el negocio ofrece varios.
3. En **¿Qué está pasando?** elige el problema más parecido y escribe los detalles.
4. Agrega **fotos** si ayudan a entender el problema (hasta 5).
5. En **¿Cuándo?** deja **Lo antes posible**, o elige **Agendar** (ver 5.6).
6. Revisa la **dirección**: se usa tu dirección principal o tu ubicación actual. Puedes cambiarla. Si está a más de 50 km de donde estás, la app te avisa.
7. Toca **Enviar solicitud**.

**Mientras esperas:** el negocio tiene 5 minutos para responder. Puedes **cancelar** o **volver al inicio**; el aviso de arriba te dice cuándo responden. Si nadie responde a tiempo, puedes reenviarla o elegir otro negocio.

**Una solicitud inmediata a la vez:** si ya tienes un servicio en curso, solo puedes agendar citas hasta que termine.

<p>
  <img src="imagenes/manual/07-solicitar.png" alt="Formulario para pedir un servicio" width="240">
</p>

### 5.5 Emergencia

1. Toca el **botón de emergencia** en el inicio.
2. Elige el servicio y confirma tu ubicación.
3. Toca **Enviar emergencia**.

La emergencia llega con alarma a todos los técnicos disponibles a menos de 10 km, sin formulario, y el primero que acepta la atiende. Úsala solo para emergencias reales: usarla sin necesidad afecta tu calificación como cliente.

<p>
  <img src="imagenes/manual/08-emergencia.png" alt="Confirmación de una emergencia" width="240">
</p>

### 5.6 Agendar una cita

1. En el formulario, en **¿Cuándo?**, elige **Agendar**.
2. Elige el **día** en la tira de los próximos 14 días. Los que dicen **Cerrado** o **Lleno** no se pueden elegir.
3. Elige la **hora**: aparecen agrupadas en **Mañana**, **Tarde** y **Noche**.
4. Revisa el resumen junto al botón (por ejemplo, «Martes 8 de diciembre, de 10:00 a 11:00») y toca **Agendar cita**.
5. El negocio aprueba o rechaza la cita. Te llega un aviso cuando la aprueba, otro **una hora antes** y otro cuando el técnico va en camino.

Si otra persona ganó ese horario mientras llenabas el formulario, la app te avisa y te muestra los horarios que siguen libres.

<p>
  <img src="imagenes/manual/09-agendar.png" alt="Tira de días y horarios disponibles para agendar una cita" width="240">
</p>

### 5.7 Seguimiento del servicio

Cuando el técnico acepta:

- **Arriba**, en grande: cuánto falta para que llegue y a qué hora («8 min · 3.2 km, llega a las 10:42»).
- **El mapa** con la ruta y la posición del técnico en tiempo real.
- **La barra de progreso:** aceptada → en camino → llegó → terminado.
- **La tarjeta del técnico:** foto, nombre, palomita de verificado, vehículo y **placas**, para reconocerlo al llegar.
- **El chat:** el botón redondo sobre el mapa; muestra cuántos mensajes no has leído.
- **Llamar:** llama al negocio.
- **Más:** **Reportar un problema** o **Cancelar servicio** (pide el motivo, que verá el técnico).

Cuando el técnico llega, el celular suena y vibra, y verás «Tu técnico llegó».

<p>
  <img src="imagenes/manual/10-seguimiento.png" alt="Seguimiento con el técnico en camino, su vehículo y sus placas" width="240">
</p>

### 5.8 Ajustes de precio

Si el trabajo resulta mayor, el técnico puede proponer un ajuste. Aparece una tarjeta con:

- el motivo y lo que escribió el técnico;
- el total actual tachado y el **nuevo total**, con la diferencia (por ejemplo, «+$150»).

Toca **Aceptar** o **Rechazar**. Si lo rechazas, el total no cambia. Con **Ver desglose** ves el precio base y cada ajuste.

<p>
  <img src="imagenes/manual/11-ajuste.png" alt="Tarjeta de un ajuste de precio de +$150 con los botones Aceptar y Rechazar" width="240">
</p>

### 5.9 Pagar y calificar

1. Cuando el técnico termina, toca **Registrar pago**, elige **efectivo** o **transferencia** y el monto que pagaste.
2. El técnico confirma que lo recibió y verás **Servicio pagado**. Si pagaste menos del total, lo que falta queda en **Pagos pendientes**.
3. Toca **Calificar al técnico**: elige de 1 a 5 estrellas, escribe un comentario y, si quieres, agrega fotos o un video.

El chat sigue abierto 48 horas después de terminar, por si necesitas comunicarte con el técnico.

<p>
  <img src="imagenes/manual/12-pagar.png" alt="Registro del pago en efectivo o por transferencia" width="240">
  <img src="imagenes/manual/13-calificar.png" alt="Calificación del técnico con estrellas y comentario" width="240">
</p>

### 5.10 Reportar un problema

Desde un servicio, toca **Más** y luego **Reportar un problema**. Elige el motivo, descríbelo y adjunta evidencia. El reporte llega al equipo de soporte, y puedes ver su estado en **Cuenta → Mis reportes**.

<p>
  <img src="imagenes/manual/14-reportar.png" alt="Formulario para reportar un problema" width="240">
</p>

### 5.11 Actividad (historial y citas)

La pestaña **Actividad** muestra todos tus servicios. Arriba puedes filtrar por **Todos**, **Citas**, **En curso**, **Completados** y **Cancelados**. En **Citas** aparecen primero las próximas, la más cercana arriba. Toca uno para ver su detalle: negocio, técnico, precio, pagos y calificación.

<p>
  <img src="imagenes/manual/15-actividad.png" alt="Pestaña Actividad con los filtros y el historial" width="240">
</p>

### 5.12 Cuenta

- **Foto de perfil:** para que el técnico te reconozca.
- **Datos personales:** nombre, fecha de nacimiento y teléfono.
- **Mis direcciones:** agrega, edita o borra direcciones, marca su punto en el mapa y elige la principal.
- **Cambiar contraseña**, **Pagos**, **Pagos pendientes** y **Mis reportes**.
- **Cerrar sesión.**

<p>
  <img src="imagenes/manual/16-cuenta.png" alt="Pestaña Cuenta del cliente" width="240">
</p>

## 6. Manual del proveedor

El proveedor tiene cuatro pestañas abajo: **Inicio**, **Servicios**, **Mi negocio** y **Perfil**.

### 6.1 Inicio y «En línea»

- **En línea / Fuera de línea:** activa el interruptor para aparecer en el mapa de los clientes y **recibir solicitudes inmediatas y emergencias**. Mientras estás en línea, una notificación fija indica que se comparte tu ubicación. Solo te puedes conectar dentro del horario de tu sucursal.
- **Estadísticas de hoy:** solicitudes, completados, aceptación y calificación.
- **Citas por aprobar:** junto a la campana aparece un calendario con el número de citas que esperan tu respuesta; tócalo para abrir la agenda.

Para atender una **cita** no hace falta estar en línea.

<p>
  <img src="imagenes/manual/18-proveedor-inicio.png" alt="Inicio del proveedor con el interruptor En línea y su zona de trabajo" width="240">
</p>

### 6.2 Recibir una solicitud

Cuando un cliente te pide un servicio inmediato o manda una emergencia:

1. Suena una **alarma** y se abre la pantalla de la solicitud, aunque el celular esté bloqueado. Una emergencia dice **EMERGENCIA** arriba.
2. Ves la cuenta regresiva de **5 minutos**, el servicio, la descripción, las fotos, la distancia, el precio y la calificación del cliente como cliente.
3. Toca **Aceptar por $…** o **Rechazar** (elige el motivo: ocupado, muy lejos, no hago ese trabajo u otro).

Si otro técnico acepta primero, el cliente cancela o se acaba el tiempo, la alarma se detiene sola y la pantalla te dice por qué.

<p>
  <img src="imagenes/manual/21-proveedor-solicitud.png" alt="Solicitud entrante con la cuenta regresiva y los botones Aceptar y Rechazar" width="240">
</p>

### 6.3 Citas

1. Una cita nueva llega como **aviso normal**, sin alarma. Al abrirla ves «Cita #N» con el día y la hora en grande.
2. Toca **Aprobar cita** o **Rechazar cita**.
3. **Una hora antes** te llega un recordatorio.
4. No puedes empezarla antes de tiempo: el botón dice «Podrás empezarla desde las 9:00» y se activa solo una hora antes.

<p>
  <img src="imagenes/manual/20-proveedor-citas.png" alt="Agenda del día con una cita por responder" width="240">
</p>

### 6.4 Traslado

1. Al aceptar se abre el traslado con el mapa y la ruta hacia el cliente.
2. **Desliza** la barra naranja hasta el final para **iniciar el traslado**. Si la sueltas antes, regresa y no pasa nada; así no se activa con un toque accidental.
3. Con **Abrir en otra app de mapas** puedes navegar con Google Maps u otra app.
4. Al llegar, **desliza** «Desliza cuando llegues». El cliente recibe el aviso de que llegaste.

Mientras vas en camino, la app comparte tu ubicación con el cliente aunque la tengas en segundo plano.

<p>
  <img src="imagenes/manual/23-proveedor-traslado.png" alt="Traslado con la ruta hacia el cliente y la barra Desliza cuando llegues" width="240">
</p>

### 6.5 En el domicilio

- **Chat:** para coordinar con el cliente.
- **Proponer ajuste de precio:** si el trabajo resulta mayor, escribe el monto y el motivo. No puedes finalizar hasta que el cliente lo acepte o lo rechace.
- **Reportar un problema:** si algo sale mal con el cliente o el servicio.

<p>
  <img src="imagenes/manual/24-proveedor-domicilio.png" alt="Pantalla en el domicilio con las opciones de ajuste y finalizar" width="240">
  <img src="imagenes/manual/25-proveedor-ajuste.png" alt="Formulario para proponer un ajuste de precio" width="240">
  <img src="imagenes/manual/30-proveedor-chat.png" alt="Chat con el cliente" width="240">
</p>

### 6.6 Finalizar y cobrar

1. **Desliza** «Desliza para finalizar el servicio».
2. En **Cobro** ves el total. Cuando el cliente registra su pago, **confírmalo**. Si pagó menos, lo que falta queda en **Adeudos**.
3. Toca **Calificar al cliente**. Tu calificación la verán otros técnicos cuando ese cliente les pida un servicio.

<p>
  <img src="imagenes/manual/26-proveedor-finalizar.png" alt="Servicio finalizado con el total a cobrar" width="240">
  <img src="imagenes/manual/19-proveedor-cobro.png" alt="Confirmación de un pago registrado por el cliente" width="240">
</p>

### 6.7 Cancelar un servicio aceptado

Toca **Cancelar servicio**, escribe el motivo y, si fue por algo ajeno a ti (una falla del vehículo, un accidente), adjunta una foto, un PDF o un video como evidencia. Sin evidencia puede haber una penalización. El cliente ve el motivo.

<p>
  <img src="imagenes/manual/22-proveedor-cancelar.png" alt="Cancelación de un servicio con el motivo y la evidencia" width="240">
</p>

### 6.8 Servicios

La pestaña **Servicios** agrupa tus solicitudes en **Por atender**, **En curso** (incluidas las citas agendadas) e **Historial**. Toca una para abrirla.

<p>
  <img src="imagenes/manual/27-proveedor-servicios.png" alt="Pestaña Servicios con Por atender, En curso e Historial" width="240">
</p>

### 6.9 Mi negocio

- **Mi agenda:** tus citas por día. Para **bloquear un horario** (comida, otro compromiso), elige el rango y escribe el motivo; esas horas ya no se ofrecen a los clientes.
- **Ingresos:** lo que has cobrado por día, semana o mes.
- **Adeudos:** lo que te deben los clientes. Con **Recordar pago** les llega un aviso; puedes repetirlo cada cierto tiempo.
- **Reseñas:** lo que opinan tus clientes.
- **Reportes:** los reportes que has levantado y su estado.
- **Empleados** (solo gerentes de un negocio con sucursales): dar de alta técnicos, **cambiarlos de sucursal** o **darlos de baja**. Un técnico independiente no ve esta opción.

<p>
  <img src="imagenes/manual/28-proveedor-negocio.png" alt="Pestaña Mi negocio con estadísticas y accesos" width="240">
</p>

### 6.10 Perfil

- **Foto y biografía:** usa una foto de frente y con buena luz; el cliente la verá para reconocerte.
- **Vehículo:** marca, modelo, color y placas.
- **Trabajos realizados** (fotos de trabajos anteriores) y **Certificados**: los certificados los revisa el administrador antes de mostrarse.
- **Cuenta:** datos, contraseña y **Cerrar sesión**.

Durante un servicio no puedes cambiar tu nombre, foto ni vehículo: el cliente los usa para reconocerte.

<p>
  <img src="imagenes/manual/29-proveedor-perfil.png" alt="Perfil del proveedor con foto, vehículo, trabajos y certificados" width="240">
</p>

## 7. Avisos y notificaciones

| Aviso | Quién lo recibe | Cómo llega |
| --- | --- | --- |
| Solicitud nueva o emergencia | Técnico | Alarma con pantalla completa y vibración |
| Cita nueva por aprobar | Técnico | Aviso normal, sin alarma |
| Recordatorio de cita, una hora antes | Cliente y técnico | Aviso normal |
| Solicitud aceptada, técnico en camino, técnico llegó | Cliente | Aviso; la llegada suena y vibra |
| Mensaje nuevo en el chat | Los dos | Aviso |
| Ajuste de precio propuesto o respondido | Los dos | Aviso |
| Pago registrado o confirmado, recordatorio de pago | Los dos | Aviso |
| Servicio cancelado | Los dos | Aviso con el motivo |

Cada aviso abre la pantalla de lo que trata. Todos quedan en la **campana** del inicio, donde puedes **marcarlos como leídos**.

<p>
  <img src="imagenes/manual/17-notificaciones.png" alt="Centro de avisos del cliente" width="240">
</p>

## 8. Estados de un servicio

| Estado | Qué significa |
| --- | --- |
| **Pendiente** | Se envió y espera respuesta del negocio (5 minutos en una inmediata) |
| **Aceptada** | El técnico la aceptó; en una cita, el negocio la aprobó |
| **En camino** | El técnico va hacia el domicilio y se ve en el mapa |
| **Llegó** | El técnico está en el domicilio |
| **Completada** | El servicio terminó |
| **Cancelada** | La canceló el cliente, el técnico o el sistema |
| **Expirada** | Nadie la aceptó a tiempo |

## 9. Problemas frecuentes

| Problema | Qué hacer |
| --- | --- |
| No me llegan las notificaciones | Revisa que la app tenga permiso de notificaciones en los ajustes del celular y que no esté en ahorro de batería. Cierra sesión y vuelve a entrar para registrar el celular otra vez. |
| La alarma no suena con el celular bloqueado | Permite a Fixora «mostrar en pantalla completa» y quítala de la optimización de batería. |
| No aparecen negocios en el mapa | Activa la ubicación, aumenta la distancia en **Filtros** o elige «Todos» en lugar de un servicio. |
| El botón dice «Agendar» y no «Solicitar» | El negocio está cerrado o sus técnicos están ocupados: solo acepta citas. |
| No puedo ponerme en línea | Tu sucursal está fuera de su horario o no acepta solicitudes, o falta el permiso de ubicación. |
| No puedo empezar una cita | Se puede empezar desde una hora antes; el botón te dice desde qué hora. |
| No puedo finalizar el servicio | Hay un ajuste de precio esperando la respuesta del cliente. |
| «Tu cuenta está en revisión» | Tu registro de proveedor todavía no se aprueba. Revisa su estado en el portal web. |
| «Esta cuenta es de administración» | Las cuentas de administración y soporte se usan en el portal web, no en la app. |
| Sin conexión | La app avisa arriba; las pantallas se actualizan solas cuando regresa la conexión. |
