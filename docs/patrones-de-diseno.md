# Patrones de diseño de la app

Patrones que usa la app Android, por qué se eligieron y dónde están en el código (rúbrica de la Unidad 3, «Uso de patrones de diseño»).

**Responsable:** Misael Trejo Pérez

| Patrón | Tipo | Dónde | Qué problema resuelve |
| --- | --- | --- | --- |
| **MVVM** | Arquitectura | 45 ViewModels, uno por pantalla | Separar lo que se ve de las decisiones, para probarlas sin Android |
| **Repository** | Acceso a datos | 17 repositorios con interfaz | Que las pantallas no dependan de la red y se puedan probar con datos falsos |
| **Observer** | Comportamiento | `StateFlow` y `SharedFlow` | Que la pantalla se actualice sola cuando cambia el estado o llega un aviso |
| **Singleton con inyección de dependencias** | Creación | Módulos de Hilt | Una sola sesión, un solo cliente HTTP y una sola llave de cifrado en toda la app |
| **Chain of Responsibility** | Comportamiento | Interceptores de OkHttp | Agregar el token y renovarlo sin repetir código en cada llamada |

## MVVM (Model-View-ViewModel)

**Por qué:** en Android las pantallas se destruyen y se vuelven a crear al girar el celular, al cambiar de app o cuando el sistema necesita memoria. Si la lógica viviera en la pantalla, se perdería el formulario a medias o se repetiría una solicitud. Además, el código de Compose solo se puede probar con un celular, y el de un ViewModel se prueba en milisegundos con JUnit.

**Cómo se aplica:**

- **View:** las pantallas de Compose solo dibujan el estado que reciben y avisan las acciones. No llaman a la red ni deciden nada.
- **ViewModel:** guarda el estado en un `StateFlow` inmutable y expone funciones para cada acción. Sobrevive a la rotación.
- **Model:** los repositorios y las reglas de `domain`.

Ejemplo del formulario de solicitud (`feature/requestform`):

```kotlin
// ViewModel: estado inmutable y una función por acción del usuario.
@HiltViewModel
class RequestFormViewModel @Inject constructor(
    private val repository: RequestFormRepository,
    /* … */
) : ViewModel() {
    private val _uiState = MutableStateFlow(RequestFormUiState())
    val uiState: StateFlow<RequestFormUiState> = _uiState.asStateFlow()

    fun onDaySelected(day: LocalDate) { /* actualiza el día elegido */ }
    fun send() { /* valida y manda la solicitud */ }
}

// View: solo lee el estado y avisa las acciones.
@Composable
fun RequestFormScreen(viewModel: RequestFormViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsState()
    RequestFormContent(state = state, onDay = viewModel::onDaySelected, onSend = viewModel::send)
}
```

**Resultado:** los ViewModels tienen 72.5 % de cobertura de pruebas sin necesitar un celular, y las reglas de `domain`, 95.5 % ([cobertura](pruebas/cobertura.md)).

## Repository

**Por qué:** la misma información viene de varias fuentes (la API REST, el WebSocket, la sesión guardada en el celular), y las respuestas de la API cambian de forma con el tiempo. Si cada ViewModel llamara directo a Retrofit, un cambio en la API obligaría a tocar muchas pantallas y no se podría probar ninguna sin red.

**Cómo se aplica:** cada funcionalidad define una **interfaz** con lo que necesita, en términos del dominio (`TimeSlot`, `ServiceRequest`), y una implementación remota que habla con la API, convierte los DTO y maneja los errores en un `ApiResult`.

```kotlin
// Lo que el ViewModel necesita, sin saber de dónde sale.
interface RequestFormRepository {
    suspend fun availability(branchId: String, categoryId: String, days: Int): ApiResult<ScheduleAvailability>
    suspend fun create(draft: RequestDraft): ApiResult<String>
}

// La implementación real: Retrofit, DTO y errores.
class RemoteRequestFormRepository(private val api: RequestFormApi, private val json: Json) : RequestFormRepository {
    override suspend fun availability(...) = safeApiCall(json) { api.availabilityDays(...).data.toDomain() }
}

// En las pruebas, una versión falsa con datos fijos.
private class FakeForm : RequestFormRepository { /* devuelve días y horarios de prueba */ }
```

**Resultado:** 17 repositorios con interfaz; las pruebas los reemplazan con versiones falsas (`FakeForm`, `FakeAccount`, …) o con un servidor simulado. Cuando la API pasó de pedir los horarios día por día a mandar 14 días de una vez (API-80), solo cambió `RemoteRequestFormRepository`, y el ViewModel se probó con el falso.

## Observer

**Por qué:** muchas cosas cambian sin que el usuario toque nada: llega una alarma de solicitud, otro técnico acepta, el cliente cancela, se pierde la conexión o vence la sesión. Las pantallas tienen que enterarse solas, sin preguntar a cada rato.

**Cómo se aplica:** con los flujos de Kotlin. Un `StateFlow` guarda el último valor (el estado de una pantalla, la sesión, la conexión) y un `SharedFlow` reparte eventos (una alarma, un aviso). Quien los observa se actualiza solo y deja de escuchar cuando la pantalla se cierra.

Ejemplo de las alarmas (`core/notifications/IncomingAlarms.kt`): el servicio de Firebase **publica** y las pantallas **observan**, sin conocerse entre sí.

```kotlin
@Singleton
class IncomingAlarms @Inject constructor() {
    private val withdrawals = MutableSharedFlow<AlarmWithdrawal>(extraBufferCapacity = 4)
    val withdrawn: SharedFlow<AlarmWithdrawal> = withdrawals.asSharedFlow()

    fun withdraw(withdrawal: AlarmWithdrawal) { withdrawals.tryEmit(withdrawal) }
}

// Publica: el servicio de Firebase, al llegar el aviso silencioso «solicitud_retirada».
incomingAlarms.withdraw(AlarmWithdrawal(requestId, status))

// Observa: la pantalla de la alarma, que se cierra y deja de sonar.
alarms.withdrawn.collect { withdrawal ->
    if (withdrawal.requestId == requestId) close(withdrawal.status?.let(RequestStatus::from))
}
```

Otros observadores: `AppViewModel` observa la sesión (si vence, la app regresa a la landing) y la conexión (muestra el aviso de sin internet), y cada pantalla observa su `uiState` con `collectAsState()`.

La API usa el mismo patrón del lado del servidor: un bus de eventos con observadores para notificaciones, historial, tiempo real y correos.

## Singleton con inyección de dependencias (Hilt)

**Por qué:** algunas piezas deben existir **una sola vez**: el cliente HTTP (para reusar conexiones), la sesión (todos deben ver el mismo usuario), la llave de cifrado y el canal de alarmas. Crear varias causaría sesiones distintas o alarmas que nadie escucha. Pero un singleton escrito a mano (`object` o `getInstance()`) no se puede reemplazar en las pruebas.

**Cómo se aplica:** Hilt crea los objetos y los entrega a quien los pide en su constructor (`@Inject`). Los módulos dicen cómo se construye cada uno, y `@Singleton` asegura que haya uno solo.

```kotlin
@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {
    @Provides
    @Singleton
    fun provideOkHttpClient(
        @PublicApi publicClient: OkHttpClient,
        authInterceptor: AuthInterceptor,
        tokenAuthenticator: TokenAuthenticator,
    ): OkHttpClient = publicClient.newBuilder()
        .addInterceptor(authInterceptor)
        .authenticator(tokenAuthenticator)
        .build()
}

@Singleton
class SessionCipher @Inject constructor() { /* llave AES del Android Keystore */ }
```

**Resultado:** ninguna clase crea sus propias dependencias. En las pruebas, los ViewModels se construyen pasándoles repositorios falsos directamente, sin Hilt.

## Chain of Responsibility

**Por qué:** casi todas las llamadas a la API necesitan el token de acceso, y cualquiera puede recibir un 401 cuando el token vence. Repetir eso en cada repositorio sería fácil de olvidar.

**Cómo se aplica:** OkHttp pasa cada petición por una cadena de interceptores, donde cada eslabón hace su parte y la pasa al siguiente:

1. `AuthInterceptor` agrega `Authorization: Bearer <token>` si hay sesión.
2. La petición llega a la API.
3. Si la respuesta es 401, `TokenAuthenticator` pide tokens nuevos con el refresh token y repite la petición. Si varias fallan a la vez, solo una renueva; si la renovación falla, cierra la sesión.

Los repositorios no saben nada de tokens: solo piden datos.

## Relación con el resto del proyecto

- La arquitectura completa, las librerías y el flujo de autenticación están en el [README](../README.md).
- El patrón Observer de la API está documentado en el anteproyecto (Unidad 1, «Patrón de diseño»).
