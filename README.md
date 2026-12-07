# Fixora Android

[![Android CI](https://github.com/Polo-MTP/Fixora-Android/actions/workflows/android-ci.yml/badge.svg?branch=develop)](https://github.com/Polo-MTP/Fixora-Android/actions/workflows/android-ci.yml)

App móvil de Fixora en Kotlin y Jetpack Compose. Una sola app sirve a los dos tipos de usuario: después de iniciar sesión, el **cliente** entra a su inicio para buscar negocios, pedir servicios, agendar citas o mandar una emergencia, y el **proveedor** (técnico independiente, gerente o empleado de un negocio) entra al suyo para ponerse en línea, recibir solicitudes, trasladarse y cobrar. Las cuentas de administración y soporte trabajan en el portal web.

## Contenido

- [Requisitos](#requisitos)
- [Puesta en marcha](#puesta-en-marcha)
- [Variantes y entornos](#variantes-y-entornos)
- [Arquitectura](#arquitectura)
- [Autenticación y seguridad](#autenticación-y-seguridad)
- [Notificaciones](#notificaciones)
- [Ubicación, mapa y tiempo real](#ubicación-mapa-y-tiempo-real)
- [Pruebas](#pruebas)
- [Versiones y liberación](#versiones-y-liberación)
- [Flujo de trabajo](#flujo-de-trabajo)

## Requisitos

| Qué | Versión |
| --- | --- |
| Android Studio | Reciente, con su JDK incluido |
| JDK | 25 (el de Android Studio sirve; lo pide `gradle/gradle-daemon-jvm.properties`) |
| Android SDK | Plataforma 37 (`compileSdk` y `targetSdk`) |
| Celular o emulador | Android 8.0 (API 26) o superior |
| API de Fixora | La de producción, o [Fixora-Api](https://github.com/Polo-MTP/Fixora-Api) corriendo en local |

## Puesta en marcha

1. Clonar y abrir la carpeta en Android Studio. Al sincronizar Gradle se activa el hook de commits (`.githooks`).
2. Desde la terminal, apuntar `JAVA_HOME` al JDK 25. Con el de Android Studio en Linux:

   ```bash
   export JAVA_HOME=$HOME/.local/opt/android-studio/jbr
   ```

3. Compilar e instalar la variante de desarrollo en el celular conectado por USB:

   ```bash
   ./gradlew :app:installDevDebug
   ```

4. Para usar la API local en lugar de la de producción, ver [Variantes y entornos](#variantes-y-entornos).

| Tarea | Comando |
| --- | --- |
| Compilar el APK de desarrollo | `./gradlew :app:assembleDevDebug` |
| Instalar en el celular | `./gradlew :app:installDevDebug` |
| Pruebas unitarias | `./gradlew :app:testDevDebugUnitTest` |
| Cobertura | `./gradlew :app:createDevDebugUnitTestCoverageReport` |
| Lint | `./gradlew :app:lintDevDebug` |
| APK de producción para entregar | `./gradlew :app:assembleProdProfile` |

Los APK quedan en `app/build/outputs/apk/` y los reportes en `app/build/reports/`.

## Variantes y entornos

La app tiene dos *flavors* y tres tipos de compilación:

| Flavor | `applicationId` | Nombre de versión | Red |
| --- | --- | --- | --- |
| `dev` | `com.fixora.app.dev` | `1.1.0-dev` | Permite HTTP, para la API local |
| `prod` | `com.fixora.app` | `1.1.0` | Solo HTTPS |

| Tipo | Para qué |
| --- | --- |
| `debug` | Desarrollo y pruebas; con cobertura de pruebas activada |
| `release` | Producción, optimizada con R8; necesita la llave de firma de release |
| `profile` | Igual que release, firmada con la llave de depuración para instalarla y medir rendimiento |

Las dos variantes se pueden tener instaladas al mismo tiempo, porque `dev` usa otro `applicationId`.

### Variables de entorno

Cada flavor lee sus valores de `app/env/<flavor>.properties` y los expone en código con `BuildConfig`. Esos archivos se suben a Git y **no llevan secretos**. Toda llave de `dev.properties` debe existir también en `prod.properties`.

| Variable | Qué es |
| --- | --- |
| `API_URL` | URL base de la API, terminada en `/` (por ejemplo `https://apifixora.sandialab.online/api/`) |
| `PROVIDER_SIGNUP_URL` | Registro de proveedores del portal web («Únete como proveedor») |
| `PROVIDER_PORTAL_URL` | Login del portal, para el proveedor en revisión |
| `FIREBASE_APP_ID`, `FIREBASE_API_KEY`, `FIREBASE_PROJECT_ID`, `FIREBASE_SENDER_ID` | Datos públicos de la app en Firebase, del `google-services.json` del flavor |
| `MAP_STYLE_URL` | Estilo del mapa de MapLibre (OpenFreeMap, sin llave) |

Para cambiar un valor solo en tu computadora, agrégalo a `local.properties` (no se sube a Git) con el prefijo del flavor:

```properties
dev.API_URL=http://192.168.1.50:3001/api/
```

- **Emulador:** `http://10.0.2.2:3001/api/` es la API corriendo en tu computadora.
- **Celular en la misma red Wi-Fi:** la IP de tu computadora, como en el ejemplo.
- **Celular por USB:** `http://localhost:3001/api/` después de `adb reverse tcp:3001 tcp:3001`.

Si un valor de Firebase falta, la app compila y funciona, solo que sin notificaciones push.

## Arquitectura

La app sigue **MVVM** con repositorios, organizada por funcionalidad:

```text
Pantalla (Compose) ──eventos──► ViewModel ──► Repositorio (interfaz) ──► API (Retrofit) / WebSocket
        ▲                          │                                  ──► Sesión cifrada (DataStore)
        └──── estado (StateFlow) ──┘
```

- **Pantallas de Compose:** solo dibujan el estado que reciben y avisan las acciones del usuario. No llaman a la red.
- **ViewModels:** guardan el estado de cada pantalla en un `StateFlow` y deciden qué hacer con cada acción. Sobreviven a la rotación y se prueban sin Android.
- **Repositorios:** cada funcionalidad define una interfaz (`RequestFormRepository`, `MapRepository`, …) y una implementación remota. Los ViewModels dependen de la interfaz, así que en las pruebas se usa una falsa.
- **Reglas (`domain`):** cálculos y validaciones puras (horarios, montos, estados), con la mayor cobertura de pruebas.
- **Inyección de dependencias con Hilt:** cada módulo (`NetworkModule`, `SessionModule`, `RequestFormModule`, …) dice cómo crear sus objetos; los compartidos (cliente HTTP, sesión) son únicos en toda la app.

```text
app/src/main/java/com/fixora/app/
├── core/            Lo que comparten todas las funcionalidades
│   ├── designsystem/   Tema, colores, tipografía y componentes (botones, botón de deslizar)
│   ├── network/        Retrofit, OkHttp, manejo de errores (ApiResult) y conexión
│   ├── session/        Sesión cifrada, tokens, roles y renovación
│   ├── notifications/  Firebase, canales y alarmas
│   └── ui/             Utilidades de pantalla
├── feature/         Una carpeta por funcionalidad, cada una con data/, domain/, ui/ y navigation/
│   ├── auth/  account/  map/  providerprofile/  requestform/  emergency/
│   ├── servicerequest/  tracking/  chat/  payment/  review/  reports/
│   └── availability/  agenda/  income/  employees/  services/  history/  …
└── navigation/      Grafo de navegación y rutas por rol
```

| Librería | Para qué |
| --- | --- |
| Jetpack Compose y Material 3 | Interfaz |
| Navigation Compose | Navegación entre pantallas |
| Hilt | Inyección de dependencias |
| Retrofit, OkHttp y kotlinx.serialization | API REST y WebSocket |
| DataStore | Sesión guardada (cifrada) |
| Firebase Cloud Messaging | Notificaciones push |
| Play Services Location | Ubicación del técnico |
| MapLibre | Mapas |
| Coil | Imágenes |

## Autenticación y seguridad

**Inicio de sesión:**

1. La app manda correo y contraseña a `POST auth/login`. La API responde un **token de acceso** (JWT de vida corta) y un **refresh token**.
2. La sesión se guarda en DataStore **cifrada con AES-GCM**, con una llave del **Android Keystore** (`SessionCipher`). La llave vive en el hardware seguro del celular y no se puede extraer, así que copiar el archivo de la app no sirve para leer los tokens. El archivo de la sesión está excluido de los respaldos de Android.
3. `AuthInterceptor` agrega `Authorization: Bearer <token>` a cada petición.
4. Cuando la API responde 401, `TokenAuthenticator` pide tokens nuevos con el refresh token y repite la petición sin que la pantalla se entere. Si varias peticiones fallan a la vez, solo una renueva. Si la renovación es rechazada, la sesión se borra y la app regresa a la landing.

**Roles** (`Roles.kt`): el cliente entra al inicio del cliente; el proveedor, el gerente y el empleado al del proveedor. Un proveedor cuya solicitud sigue en revisión ve «Tu cuenta está en revisión», y las cuentas de administración y soporte no entran a la app. La API vuelve a revisar el rol en cada petición, así que ocultar una pantalla no es la única protección.

**Registro y recuperación:** el registro pide verificar el correo con un código de 6 dígitos. Para recuperar la contraseña se pide un código por correo; al cambiarla, la API cierra las demás sesiones abiertas.

**Red:** en `prod` solo se permite HTTPS (`network_security_config.xml`). El flavor `dev` permite HTTP únicamente para trabajar con la API local.

**Permisos que pide la app y por qué:**

| Permiso | Para qué |
| --- | --- |
| Ubicación precisa | Mostrar negocios cercanos y reportar la ubicación del técnico |
| Servicio en primer plano de ubicación | Seguir reportando la ubicación del técnico con la app en segundo plano |
| Notificaciones | Avisos de solicitudes, citas, chat y pagos |
| Pantalla completa | Mostrar la alarma de una emergencia aunque el celular esté bloqueado |
| Vibración | Alarmas y aviso de llegada |

La app no pide permiso de cámara: para las fotos abre la app de cámara del celular, que es la que lo tiene.

## Notificaciones

La app usa Firebase Cloud Messaging. Al iniciar sesión registra el token del celular en la API (`DeviceTokenRegistrar`, una sola vez por usuario y token) y lo da de baja al cerrar sesión.

| Canal | Qué llega | Cómo suena |
| --- | --- | --- |
| `emergency_alarms` | Solicitudes inmediatas y emergencias para el técnico | Alarma con pantalla completa y vibración, con 5 minutos para responder |
| `citas` | Citas nuevas y recordatorios una hora antes | Aviso normal, sin vibración |
| `general` | Cambios de estado, chat, pagos y reseñas | Aviso normal |

Cada aviso abre la pantalla de lo que trata. Los avisos silenciosos `solicitud_retirada` cierran la alarma cuando otro técnico ya aceptó o el cliente canceló.

## Ubicación, mapa y tiempo real

- **En línea:** al activarlo, `OnlineService` (servicio en primer plano) reporta la ubicación del técnico para que aparezca disponible.
- **Traslado:** `TripTrackingService` reporta la posición mientras el técnico va en camino, y el cliente la recibe en tiempo real por WebSocket (`TripSocket`).
- **Mapa:** MapLibre con el estilo gratuito de OpenFreeMap. Las rutas y el tiempo estimado de llegada los calcula la API con su servidor de rutas (OSRM); si no puede, la app dibuja una línea recta de respaldo.

## Pruebas

- **Pruebas unitarias:** más de 400 en `app/src/test`, de reglas, ViewModels y repositorios. Los repositorios se prueban contra un servidor simulado (MockWebServer).
- **Integración continua:** el workflow **Android CI** corre las pruebas, la cobertura, el lint y la compilación en cada pull request ([detalle](docs/pruebas/integracion-continua.md)).
- **Documentación de pruebas** en [`docs/pruebas/`](docs/pruebas/):
  - [Casos de prueba](docs/pruebas/casos-de-prueba.md) de la app para el cliente y el técnico.
  - [Cobertura](docs/pruebas/cobertura.md) por capa y por módulo.
  - [Registro de defectos](docs/pruebas/registro-de-defectos.md).

## Versiones y liberación

- La versión se cambia en un solo lugar, `fixora.version` en `gradle.properties`; el `versionCode` se calcula de ella.
- Los cambios de cada versión están en el [CHANGELOG](CHANGELOG.md) y las versiones publicadas en [Releases](https://github.com/Polo-MTP/Fixora-Android/releases).
- El checklist, los pasos, el despliegue y el plan de rollback están en el [proceso de liberación](docs/pruebas/proceso-de-liberacion.md).

## Flujo de trabajo

- **Ramas:** `feature/ANDROID-XX-descripcion`, `bugfix/…` o `hotfix/…` desde `develop`; `release/vX.Y.Z` hacia `main`.
- **Pull requests:** con la plantilla del repositorio, una aprobación y las revisiones en verde; se unen con squash.
- **Commits:** Conventional Commits con el ID de la tarea de Plane:

  ```txt
  <tipo>(<ámbito>): <descripción> (ANDROID-XX)
  ```

  El hook `.githooks/commit-msg` rechaza los mensajes que no cumplen el formato. Se activa solo al sincronizar Gradle en Android Studio; para activarlo a mano:

  ```bash
  git config core.hooksPath .githooks
  ```

  Cada pull request pasa además por el workflow **Conventional Commits**, que revisa el nombre de la rama, el título del PR y los commits.
