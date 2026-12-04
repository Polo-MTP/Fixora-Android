package com.fixora.app.feature.requestform.ui

import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fixora.app.core.network.ApiError
import com.fixora.app.core.network.ApiResult
import com.fixora.app.feature.account.data.AccountRepository
import com.fixora.app.feature.account.domain.Address
import com.fixora.app.feature.availability.location.Coordinates
import com.fixora.app.feature.map.domain.MapRules
import com.fixora.app.feature.providerprofile.data.ProviderProfileRepository
import com.fixora.app.feature.providerprofile.domain.ProviderProfile
import com.fixora.app.feature.providerprofile.domain.ProviderService
import com.fixora.app.feature.providerprofile.domain.ScheduleRules
import com.fixora.app.feature.requestform.data.CurrentAddressResolver
import com.fixora.app.feature.requestform.data.RequestFormRepository
import com.fixora.app.feature.requestform.data.RequestPhotoReader
import com.fixora.app.feature.requestform.domain.AddressChoice
import com.fixora.app.feature.requestform.domain.AvailabilityDay
import com.fixora.app.feature.requestform.domain.CurrentAddress
import com.fixora.app.feature.requestform.domain.RequestDraft
import com.fixora.app.feature.requestform.domain.RequestFormRules
import com.fixora.app.feature.requestform.domain.TimeSlot
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID
import javax.inject.Inject

enum class WhenMode { Now, Scheduled }

/** Qué impide enviar; la pantalla lo explica junto al botón. */
enum class MissingField { Service, Description, Address, AddressLocation, Slot }

data class RequestFormUiState(
    val isLoading: Boolean = true,
    val loadError: ApiError? = null,
    val provider: ProviderProfile? = null,
    /** Distancia que mostró el mapa, ya escrita: «1.2». */
    val distanceKm: String? = null,
    val serviceId: String? = null,
    val problem: String? = null,
    val details: String = "",
    val photos: List<Uri> = emptyList(),
    val photoUnreadable: Boolean = false,
    val addresses: List<Address> = emptyList(),
    val addressChoice: AddressChoice? = null,
    val currentAddress: CurrentAddress? = null,
    val isResolvingCurrent: Boolean = false,
    val currentAddressFailed: Boolean = false,
    /** Dónde está el celular al abrir el formulario; null sin permiso o sin señal (ANDROID-64). */
    val here: Coordinates? = null,
    val whenMode: WhenMode = WhenMode.Now,
    /** Fuera de su horario solo se puede agendar (ANDROID-50); la API rechaza «lo antes posible». */
    val openNow: Boolean = true,
    /** Todos sus técnicos atienden otro servicio: tampoco hay «lo antes posible» (ANDROID-65). */
    val busyNow: Boolean = false,
    /** Los próximos 14 días con sus horarios libres (ANDROID-69); sin lugar se ven apagados. */
    val days: List<AvailabilityDay> = emptyList(),
    /** Zona del negocio: las horas se muestran como las ve él. */
    val scheduleZone: ZoneId? = null,
    val selectedDay: LocalDate? = null,
    val isLoadingSlots: Boolean = false,
    val slotsError: ApiError? = null,
    val selectedSlot: TimeSlot? = null,
    val isSending: Boolean = false,
    val sendError: ApiError? = null,
    val createdRequestId: String? = null,
) {
    val service: ProviderService? get() = provider?.services?.firstOrNull { it.id == serviceId }
    val suggestions: List<String> get() = service?.let { RequestFormRules.suggestions(it.name) }.orEmpty()
    val description: String get() = RequestFormRules.description(problem, details)
    val selectedAddress: Address? get() = (addressChoice as? AddressChoice.Saved)?.let { choice -> addresses.firstOrNull { it.id == choice.id } }
    val canAddPhoto: Boolean get() = photos.size < RequestFormRules.MAX_PHOTOS

    /**
     * Kilómetros a los que está la dirección guardada elegida, solo si está lejos de donde está el
     * celular (ANDROID-64): así no se manda sin querer a una dirección de otra ciudad.
     */
    val farAddressKm: Double?
        get() {
            val target = selectedAddress?.location ?: return null
            val from = here ?: return null
            return MapRules.distanceKm(from, target).takeIf { it > FAR_ADDRESS_KM }
        }

    /** Horarios libres del día elegido. */
    val slots: List<TimeSlot> get() = days.firstOrNull { it.date == selectedDay }?.slots.orEmpty()

    val missing: MissingField?
        get() = when {
            service == null -> MissingField.Service
            description.isBlank() -> MissingField.Description
            selectedAddress == null && !(addressChoice == AddressChoice.Current && currentAddress != null) -> MissingField.Address
            // Sin el punto en el mapa el técnico no sabe a dónde llegar (ANDROID-41).
            selectedAddress != null && selectedAddress?.location == null -> MissingField.AddressLocation
            whenMode == WhenMode.Scheduled && selectedSlot == null -> MissingField.Slot
            else -> null
        }

    companion object {
        /** A partir de aquí la dirección ya no es de la misma zona y se avisa. */
        const val FAR_ADDRESS_KM = 50.0
    }
}

/** Formulario de solicitud y agendar cita (ANDROID-15, Figma «Fixora - Solicitar servicio»). */
@HiltViewModel
class RequestFormViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val profiles: ProviderProfileRepository,
    private val account: AccountRepository,
    private val repository: RequestFormRepository,
    private val photoReader: RequestPhotoReader,
    private val currentAddress: CurrentAddressResolver,
) : ViewModel() {

    private val branchId: String = checkNotNull(savedStateHandle["branchId"])

    internal var zone: ZoneId = ZoneId.systemDefault()
    internal var now: () -> Instant = Instant::now

    /**
     * Id para que la API no duplique la solicitud si se reintenta (client_uuid). Se guarda para
     * que sobreviva si Android recrea la pantalla.
     */
    private val clientUuid: String = savedStateHandle.get<String>(KEY_UUID)
        ?: UUID.randomUUID().toString().also { savedStateHandle[KEY_UUID] = it }

    private val _uiState = MutableStateFlow(
        RequestFormUiState(distanceKm = savedStateHandle["distanceKm"], serviceId = savedStateHandle["categoryId"]),
    )
    val uiState: StateFlow<RequestFormUiState> = _uiState.asStateFlow()

    private var slotsJob: Job? = null

    /** Sin dirección principal se intenta una sola vez con la ubicación actual (ANDROID-64). */
    private var triedCurrentByDefault = false

    init {
        loadProvider()
        watchAddresses()
        viewModelScope.launch {
            val here = currentAddress.here()
            _uiState.update { it.copy(here = here) }
        }
    }

    fun retry() = loadProvider()

    fun onServiceSelected(id: String) {
        if (id == _uiState.value.serviceId) return
        // Otro servicio tiene otros problemas frecuentes y otros horarios libres.
        _uiState.update { it.copy(serviceId = id, problem = null, selectedSlot = null) }
        if (_uiState.value.whenMode == WhenMode.Scheduled) loadDays()
    }

    fun onProblemSelected(problem: String) = _uiState.update { it.copy(problem = problem.takeUnless { p -> p == it.problem }) }

    fun onDetailsChange(text: String) = _uiState.update { it.copy(details = text.take(RequestFormRules.MAX_DESCRIPTION)) }

    fun onPhotosPicked(uris: List<Uri>) = _uiState.update { state ->
        state.copy(photos = (state.photos + uris).distinct().take(RequestFormRules.MAX_PHOTOS), photoUnreadable = false)
    }

    fun onPhotoRemoved(uri: Uri) = _uiState.update { it.copy(photos = it.photos - uri) }

    fun onAddressSelected(id: String) = _uiState.update { it.copy(addressChoice = AddressChoice.Saved(id), currentAddressFailed = false) }

    /** «Mi ubicación actual»: se convierte en dirección; si no se puede, se avisa y se queda la anterior. */
    fun onUseCurrentLocation() {
        _uiState.update { it.copy(isResolvingCurrent = true, currentAddressFailed = false) }
        viewModelScope.launch {
            val resolved = currentAddress.resolve()
            _uiState.update {
                if (resolved == null) {
                    it.copy(isResolvingCurrent = false, currentAddressFailed = true)
                } else {
                    it.copy(isResolvingCurrent = false, currentAddress = resolved, addressChoice = AddressChoice.Current)
                }
            }
        }
    }

    fun onWhenModeChange(mode: WhenMode) {
        if (mode == _uiState.value.whenMode) return
        if (mode == WhenMode.Now && !_uiState.value.openNow) return
        if (mode == WhenMode.Scheduled) {
            _uiState.update { it.copy(whenMode = mode) }
            loadDays()
        } else {
            _uiState.update { it.copy(whenMode = mode, selectedSlot = null) }
        }
    }

    /** Los días ya traen sus horarios; uno cerrado o lleno no se puede elegir. */
    fun onDaySelected(day: LocalDate) {
        val state = _uiState.value
        if (day == state.selectedDay || state.days.none { it.date == day && it.available }) return
        _uiState.update { it.copy(selectedDay = day, selectedSlot = null) }
    }

    fun onSlotSelected(slot: TimeSlot) = _uiState.update { it.copy(selectedSlot = slot) }

    fun retrySlots() = loadDays()

    fun send() {
        val state = _uiState.value
        if (state.isSending || state.missing != null) return
        val service = state.service ?: return
        _uiState.update { it.copy(isSending = true, sendError = null, photoUnreadable = false) }
        viewModelScope.launch {
            val photos = mutableListOf<ByteArray>()
            for (uri in state.photos) {
                photos += photoReader.read(uri) ?: run {
                    _uiState.update { it.copy(isSending = false, photoUnreadable = true) }
                    return@launch
                }
            }
            val keys = if (photos.isEmpty()) {
                emptyList()
            } else {
                when (val upload = repository.uploadPhotos(photos)) {
                    is ApiResult.Success -> upload.data
                    is ApiResult.Failure -> {
                        _uiState.update { it.copy(isSending = false, sendError = upload.error) }
                        return@launch
                    }
                }
            }
            val draft = RequestDraft(
                clientUuid = clientUuid,
                branchId = branchId,
                categoryId = service.id,
                description = state.description,
                savedAddressId = state.selectedAddress?.id,
                currentAddress = state.currentAddress.takeIf { state.addressChoice == AddressChoice.Current },
                photoKeys = keys,
                scheduledAt = state.selectedSlot?.startsAt?.takeIf { state.whenMode == WhenMode.Scheduled },
            )
            when (val result = repository.create(draft)) {
                is ApiResult.Success -> _uiState.update { it.copy(isSending = false, createdRequestId = result.data) }
                is ApiResult.Failure -> {
                    _uiState.update { it.copy(isSending = false, sendError = result.error) }
                    // ANDROID-59: ya tiene un servicio en curso; lo que sí puede es agendar una cita.
                    if (result.error.isActiveServiceInProgress()) {
                        onWhenModeChange(WhenMode.Scheduled)
                        _uiState.update { it.copy(sendError = result.error) }
                    }
                    // ANDROID-69: alguien más tomó ese horario; se recargan los días sin él.
                    if (result.error.isSlotTaken()) loadDays()
                    // ANDROID-65: el negocio se ocupó mientras llenaba el formulario; solo agendar.
                    if (result.error.isBranchBusy()) {
                        _uiState.update { it.copy(openNow = false, busyNow = true) }
                        onWhenModeChange(WhenMode.Scheduled)
                        _uiState.update { it.copy(sendError = result.error) }
                    }
                }
            }
        }
    }

    private fun loadProvider() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, loadError = null) }
            when (val result = profiles.profile(branchId)) {
                is ApiResult.Success -> _uiState.update { state ->
                    val services = result.data.services
                    // El servicio que venía del mapa o, si solo ofrece uno, ese.
                    val serviceId = state.serviceId?.takeIf { id -> services.any { it.id == id } } ?: services.singleOrNull()?.id
                    val busy = result.data.busyNow
                    state.copy(
                        isLoading = false,
                        provider = result.data,
                        serviceId = serviceId,
                        openNow = isOpenNow(result.data) && !busy,
                        busyNow = busy,
                    )
                }
                is ApiResult.Failure -> _uiState.update { it.copy(isLoading = false, loadError = result.error) }
            }
            if (!_uiState.value.openNow) onWhenModeChange(WhenMode.Scheduled)
        }
    }

    private fun isOpenNow(provider: ProviderProfile): Boolean {
        val here = now().atZone(zone)
        val time = "%02d:%02d".format(here.hour, here.minute)
        return ScheduleRules.isOpen(provider.acceptingRequests, provider.schedules, here.dayOfWeek.value % 7, time)
    }

    /** Si se agrega una dirección nueva desde aquí, se elige sola al regresar. */
    private fun watchAddresses() {
        viewModelScope.launch {
            account.addresses.catch { }.collect { addresses ->
                _uiState.update { state ->
                    val known = state.addresses.mapNotNull { it.id }.toSet()
                    val added = addresses.firstOrNull { it.id != null && state.addresses.isNotEmpty() && it.id !in known }
                    val stillThere = (state.addressChoice as? AddressChoice.Saved)?.takeIf { choice -> addresses.any { it.id == choice.id } }
                    val choice = when {
                        added?.id != null -> AddressChoice.Saved(added.id)
                        stillThere != null || state.addressChoice == AddressChoice.Current -> state.addressChoice
                        // ANDROID-64: sin principal ya no se elige la primera guardada (podía ser de
                        // otra ciudad); se intenta con la ubicación actual y, si no, que la elija.
                        else -> addresses.firstOrNull { it.isMain }?.id?.let(AddressChoice::Saved)
                    }
                    state.copy(addresses = addresses, addressChoice = choice)
                }
                if (_uiState.value.addressChoice == null && !triedCurrentByDefault) useCurrentByDefault()
            }
        }
    }

    /** Como «Mi ubicación actual», pero sin avisar si falla: solo queda sin dirección elegida. */
    private fun useCurrentByDefault() {
        triedCurrentByDefault = true
        _uiState.update { it.copy(isResolvingCurrent = true) }
        viewModelScope.launch {
            val resolved = currentAddress.resolve()
            _uiState.update {
                when {
                    resolved == null -> it.copy(isResolvingCurrent = false)
                    // Mientras se buscaba, eligió otra.
                    it.addressChoice != null -> it.copy(isResolvingCurrent = false, currentAddress = resolved)
                    else -> it.copy(isResolvingCurrent = false, currentAddress = resolved, addressChoice = AddressChoice.Current)
                }
            }
        }
    }

    /**
     * Pide los próximos 14 días de una vez (API-80). Quita los horarios que ya pasaron, conserva el
     * día y la hora elegidos si siguen libres y, si no, elige el primer día con lugar.
     */
    private fun loadDays() {
        val serviceId = _uiState.value.serviceId ?: return
        slotsJob?.cancel()
        _uiState.update { it.copy(isLoadingSlots = true, slotsError = null) }
        slotsJob = viewModelScope.launch {
            when (val result = repository.availability(branchId, serviceId, RequestFormRules.SCHEDULE_DAYS)) {
                is ApiResult.Success -> _uiState.update { current ->
                    val days = result.data.days.map { day -> day.copy(slots = day.slots.filter { it.startsAt.isAfter(now()) }) }
                    val selectedDay = current.selectedDay?.takeIf { date -> days.any { it.date == date && it.available } }
                        ?: days.firstOrNull { it.available }?.date
                    val selectedSlot = current.selectedSlot?.takeIf { slot -> days.any { it.date == selectedDay && slot in it.slots } }
                    current.copy(
                        isLoadingSlots = false,
                        days = days,
                        scheduleZone = result.data.zone,
                        selectedDay = selectedDay,
                        selectedSlot = selectedSlot,
                    )
                }
                is ApiResult.Failure -> _uiState.update { it.copy(isLoadingSlots = false, slotsError = result.error) }
            }
        }
    }

    private companion object {
        const val KEY_UUID = "clientUuid"
    }
}

/** La API no deja pedir otra inmediata con una en marcha (API-71). */
internal fun ApiError.isActiveServiceInProgress(): Boolean =
    this is ApiError.Http && code == ACTIVE_SERVICE_IN_PROGRESS

internal const val ACTIVE_SERVICE_IN_PROGRESS = "ACTIVE_SERVICE_IN_PROGRESS"

/** Otro cliente tomó el horario mientras se llenaba el formulario (API-27). */
internal fun ApiError.isSlotTaken(): Boolean = this is ApiError.Http && code == SLOT_TAKEN

internal const val SLOT_TAKEN = "SLOT_TAKEN"

/** Todos los técnicos del negocio atienden otro servicio (API-75). */
internal fun ApiError.isBranchBusy(): Boolean = this is ApiError.Http && code == BRANCH_BUSY

internal const val BRANCH_BUSY = "BRANCH_BUSY"

