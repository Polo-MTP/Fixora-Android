# Changelog

Cambios de cada versión de la app Android de Fixora. El formato sigue [Keep a Changelog](https://keepachangelog.com/es-ES/1.1.0/) y las versiones siguen [versionado semántico](https://semver.org/lang/es/). El proceso para liberar una versión está en [docs/pruebas/proceso-de-liberacion.md](docs/pruebas/proceso-de-liberacion.md).

Cada cambio lleva su tarea de Plane (`ANDROID-NN`) y su pull request.

## [Sin publicar]

Lo que está en `develop` y saldrá en la siguiente versión.

## [1.2.0] - 2026-12-07

Necesita la versión de la API que trae API-62 a API-82.

### Agregado

- **Sprint 6:** agenda del proveedor, ingresos, Mi negocio, historial, reportes, reseñas recibidas y pagos ([ANDROID-33](https://app.plane.so/fixora/browse/ANDROID-33/), #39).
- Gestión de empleados desde Mi negocio ([ANDROID-35](https://app.plane.so/fixora/browse/ANDROID-35/), #40).
- Pestaña Servicios, leyenda del mapa y últimos negocios visitados ([ANDROID-45](https://app.plane.so/fixora/browse/ANDROID-45/), #41).
- Buscar negocios por su nombre en el mapa ([ANDROID-56](https://app.plane.so/fixora/browse/ANDROID-56/), #44).
- «Ver más» en Adeudos y en Pagos ([ANDROID-57](https://app.plane.so/fixora/browse/ANDROID-57/), #45).
- Ícono de citas por aprobar en el inicio del proveedor ([ANDROID-58](https://app.plane.so/fixora/browse/ANDROID-58/), #46).
- «Volver al inicio» mientras se espera respuesta y aviso «Esperando respuesta» ([ANDROID-60](https://app.plane.so/fixora/browse/ANDROID-60/), #48).
- Chat abierto 48 horas después de terminar el servicio ([ANDROID-61](https://app.plane.so/fixora/browse/ANDROID-61/), #49).
- Simulador del recorrido del técnico, solo en la variante dev ([ANDROID-62](https://app.plane.so/fixora/browse/ANDROID-62/), #50).
- **Citas:** la cita llega como aviso normal y se abre en su detalle con día y hora ([ANDROID-66](https://app.plane.so/fixora/browse/ANDROID-66/), #54); se dice desde cuándo se puede empezar ([ANDROID-67](https://app.plane.so/fixora/browse/ANDROID-67/), #55); «Mis citas» del cliente con el filtro Citas ([ANDROID-68](https://app.plane.so/fixora/browse/ANDROID-68/), #56); selector nuevo de 14 días con horas por mañana, tarde y noche ([ANDROID-69](https://app.plane.so/fixora/browse/ANDROID-69/), #57).
- Negocio ocupado en el mapa y la ficha: «Ocupado, solo citas» ([ANDROID-65](https://app.plane.so/fixora/browse/ANDROID-65/), #53).
- Tarjeta del negocio en el mapa con «Ver perfil» y «Solicitar» o «Agendar» ([ANDROID-81](https://app.plane.so/fixora/browse/ANDROID-81/), #69).
- **Pruebas y calidad:** CI con pruebas, lint y compilación en cada pull request ([ANDROID-73](https://app.plane.so/fixora/browse/ANDROID-73/), #61); reporte de cobertura con Jacoco ([ANDROID-74](https://app.plane.so/fixora/browse/ANDROID-74/), #62); pruebas E2E de los flujos del cliente ([ANDROID-38](https://app.plane.so/fixora/browse/ANDROID-38/), #73).
- **Documentación:** casos de prueba ([ANDROID-72](https://app.plane.so/fixora/browse/ANDROID-72/), #60) y su primera ejecución (#73); registro de defectos ([ANDROID-75](https://app.plane.so/fixora/browse/ANDROID-75/), #63, y [ANDROID-83](https://app.plane.so/fixora/browse/ANDROID-83/), #72); proceso de liberación y changelog ([ANDROID-76](https://app.plane.so/fixora/browse/ANDROID-76/), #64); README ([ANDROID-77](https://app.plane.so/fixora/browse/ANDROID-77/), #65); patrones de diseño ([ANDROID-78](https://app.plane.so/fixora/browse/ANDROID-78/), #66); plantilla de pull request con checklist de revisión ([ANDROID-79](https://app.plane.so/fixora/browse/ANDROID-79/), #67); manual de usuario con capturas ([ANDROID-82](https://app.plane.so/fixora/browse/ANDROID-82/), #70 y #71).

### Cambiado

- Chat del seguimiento como botón flotante con los mensajes sin leer, motivo escrito al bloquear un horario y sin la sección Recomendados ([ANDROID-52](https://app.plane.so/fixora/browse/ANDROID-52/) a [ANDROID-55](https://app.plane.so/fixora/browse/ANDROID-55/), #43).
- Los pasos del traslado se confirman deslizando, estilo Uber; se quitó el diálogo de finalizar ([ANDROID-70](https://app.plane.so/fixora/browse/ANDROID-70/), #58).
- Rediseño de la solicitud aceptada del cliente: barra de progreso, tarjeta del técnico en una fila y acciones «Llamar» y «Más» ([ANDROID-71](https://app.plane.so/fixora/browse/ANDROID-71/), #59).
- La versión de la app se define en un solo lugar, `fixora.version` en `gradle.properties`, y el `versionCode` se calcula de ella ([ANDROID-76](https://app.plane.so/fixora/browse/ANDROID-76/), #64).
- Rediseño de la tarjeta de ajuste de precio: total actual tachado, nuevo total y la diferencia ([ANDROID-80](https://app.plane.so/fixora/browse/ANDROID-80/), #68).

### Corregido

- El técnico se entera si el cliente cancela durante el traslado; el aviso de emergencia sin técnicos se ve; con el negocio cerrado solo se puede agendar; el técnico independiente ya no ve «Dar de alta» ([ANDROID-48](https://app.plane.so/fixora/browse/ANDROID-48/) a [ANDROID-51](https://app.plane.so/fixora/browse/ANDROID-51/), #42).
- Aviso de servicio en curso al pedir otra solicitud inmediata ([ANDROID-59](https://app.plane.so/fixora/browse/ANDROID-59/), #47).
- La alarma se cierra cuando la solicitud ya no está disponible ([ANDROID-63](https://app.plane.so/fixora/browse/ANDROID-63/), #51).
- Ubicación actual cuando no hay dirección principal y aviso de dirección lejana ([ANDROID-64](https://app.plane.so/fixora/browse/ANDROID-64/), #52).
- El campo de detalles del formulario responde en todo su recuadro, no solo en la primera línea (DEF-AND-20, [ANDROID-85](https://app.plane.so/fixora/browse/ANDROID-85/), #74).
- El resumen del servicio muestra el total con los ajustes aprobados y no el precio base (DEF-AND-22, [ANDROID-86](https://app.plane.so/fixora/browse/ANDROID-86/), #75).

## [1.1.0] - 2026-11-28

`versionCode` 3. Necesita la API v1.2.0 (reseñas, datos congelados del técnico y `technician.verified`).

### Agregado

- **Sprint 5:** chat del servicio, aprobar y proponer ajustes de precio, registrar el pago, confirmar el cobro y adeudos ([ANDROID-23](https://app.plane.so/fixora/browse/ANDROID-23/) a [ANDROID-25](https://app.plane.so/fixora/browse/ANDROID-25/), #34).
- Cancelación con evidencia, seguimiento del cliente, calificaciones y tarjeta del técnico ([ANDROID-21](https://app.plane.so/fixora/browse/ANDROID-21/), [ANDROID-22](https://app.plane.so/fixora/browse/ANDROID-22/), [ANDROID-26](https://app.plane.so/fixora/browse/ANDROID-26/), [ANDROID-27](https://app.plane.so/fixora/browse/ANDROID-27/), #37).
- Ubicación de la dirección marcada en el mapa ([ANDROID-41](https://app.plane.so/fixora/browse/ANDROID-41/), #35).
- Animación al cerrar sesión ([ANDROID-44](https://app.plane.so/fixora/browse/ANDROID-44/), #37).

### Cambiado

- Nombre, foto y vehículo del técnico bloqueados durante un servicio ([ANDROID-42](https://app.plane.so/fixora/browse/ANDROID-42/), #36).

### Corregido

- Correcciones de la prueba en el celular ([ANDROID-43](https://app.plane.so/fixora/browse/ANDROID-43/), #37).

## [1.0.1] - 2026-11-23

`versionCode` 2.

### Cambiado

- La app usa la API de producción (`https://apifixora.sandialab.online/api/`) y los enlaces reales del portal: «Únete como proveedor» abre el registro de proveedores y el proveedor en revisión abre el login del portal ([ANDROID-40](https://app.plane.so/fixora/browse/ANDROID-40/), #31).

## [1.0.0] - 2026-11-23

`versionCode` 1. Primera versión de entrega, con los sprints 1 a 4 ([ANDROID-39](https://app.plane.so/fixora/browse/ANDROID-39/), #30).

### Agregado

- Sesión cifrada con renovación de tokens, aviso sin conexión, landing y registro del cliente en tres pasos con verificación de correo.
- Inicio de sesión por rol, proveedor en revisión y recuperación de contraseña con código.
- Mi cuenta: datos personales, direcciones y cambio de contraseña.
- Perfil y portafolio del proveedor: foto, biografía, vehículo, evidencias de trabajo y certificados.
- Interruptor En línea con el reporte de la ubicación del técnico.
- Mapa de proveedores con filtros, ficha pública y búsqueda.
- Notificaciones push, alarma de solicitud entrante y centro de notificaciones.
- Formulario de solicitud, botón de emergencia y pantalla de espera del cliente.
- Detalle de la solicitud con aceptar o rechazar, envío de la ubicación en segundo plano y traslado con mapa de ruta.

[Sin publicar]: https://github.com/Polo-MTP/Fixora-Android/compare/v1.2.0...develop
[1.2.0]: https://github.com/Polo-MTP/Fixora-Android/compare/v1.1.0...v1.2.0
[1.1.0]: https://github.com/Polo-MTP/Fixora-Android/compare/v1.0.1...v1.1.0
[1.0.1]: https://github.com/Polo-MTP/Fixora-Android/compare/v1.0.0...v1.0.1
[1.0.0]: https://github.com/Polo-MTP/Fixora-Android/releases/tag/v1.0.0
