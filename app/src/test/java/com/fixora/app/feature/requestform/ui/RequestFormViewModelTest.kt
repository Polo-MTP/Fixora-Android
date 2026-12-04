package com.fixora.app.feature.requestform.ui

import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import com.fixora.app.core.network.ApiError
import com.fixora.app.core.network.ApiResult
import com.fixora.app.feature.account.data.AccountRepository
import com.fixora.app.feature.account.domain.Address
import com.fixora.app.feature.account.domain.PersonalData
import com.fixora.app.feature.availability.location.Coordinates
import com.fixora.app.feature.providerprofile.domain.DaySchedule
import com.fixora.app.feature.providerprofile.domain.ProviderProfile
import com.fixora.app.feature.providerprofile.domain.ProviderService
import com.fixora.app.feature.requestform.data.RequestFormRepository
import com.fixora.app.feature.requestform.domain.AddressChoice
import com.fixora.app.feature.requestform.domain.AvailabilityDay
import com.fixora.app.feature.requestform.domain.CurrentAddress
import com.fixora.app.feature.requestform.domain.RequestDraft
import com.fixora.app.feature.requestform.domain.ScheduleAvailability
import com.fixora.app.feature.requestform.domain.TimeSlot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

@OptIn(ExperimentalCoroutinesApi::class)
class RequestFormViewModelTest {

    private class FakeAccount : AccountRepository {
        val list = MutableStateFlow<List<Address>>(emptyList())
        override val personalData: Flow<PersonalData> = emptyFlow()
        override val addresses: Flow<List<Address>> = list
        override val personalDataError: Flow<ApiError?> = emptyFlow()
        override val addressesError: Flow<ApiError?> = emptyFlow()
        override suspend fun refreshPersonalData() = ApiResult.Success(Unit)
        override suspend fun refreshAddresses() = ApiResult.Success(Unit)
        override suspend fun updatePersonalData(data: PersonalData) = ApiResult.Success(Unit)
        override suspend fun saveAddress(address: Address) = ApiResult.Success(Unit)
        override suspend fun deleteAddress(id: String) = ApiResult.Success(Unit)
        override suspend fun setMainAddress(id: String) = ApiResult.Success(Unit)
        override suspend fun changePassword(current: String, new: String) = ApiResult.Success(Unit)
        override suspend fun updatePhoto(photo: ByteArray?) = ApiResult.Success(Unit)
    }

    private class FakeForm : RequestFormRepository {
        val drafts = mutableListOf<RequestDraft>()
        val availabilityCalls = mutableListOf<Pair<String, Int>>()
        var uploads = 0
        var days: List<AvailabilityDay> = emptyList()
        var createError: ApiError? = null
        override suspend fun uploadPhotos(photos: List<ByteArray>): ApiResult<List<String>> {
            uploads += photos.size
            return ApiResult.Success(photos.indices.map { "photos/30/$it.jpg" })
        }
        override suspend fun availability(branchId: String, categoryId: String, days: Int): ApiResult<ScheduleAvailability> {
            availabilityCalls += categoryId to days
            return ApiResult.Success(ScheduleAvailability(ZoneId.of("America/Mexico_City"), this.days))
        }
        override suspend fun create(draft: RequestDraft): ApiResult<String> {
            drafts += draft
            createError?.let { return ApiResult.Failure(it) }
            return ApiResult.Success("31")
        }
    }

    private val zone = ZoneId.of("America/Mexico_City")
    private val today = LocalDate.of(2026, 11, 21)
    private val now = Instant.parse("2026-11-21T18:00:00Z") // 12:00 en CDMX
    private val plumbing = ProviderService("1", "Plomería", "350.00", 60)
    private val electric = ProviderService("2", "Electricidad", "500.00", 60)
    private val home = Address("14", "Casa", "Av. Juárez", "10", "", "Centro", "06000", "Cuauhtémoc", "CDMX", "", isMain = true, location = Coordinates(19.4352, -99.1412))
    private val work = Address("15", "Trabajo", "Reforma", "222", "", "Juárez", "06600", "Cuauhtémoc", "CDMX", "", isMain = false, location = Coordinates(19.4270, -99.1676))

    private lateinit var account: FakeAccount
    private lateinit var form: FakeForm
    private var services = listOf(plumbing, electric)
    private var currentAddress: CurrentAddress? = null
    private lateinit var viewModel: RequestFormViewModel

    /** Abierto todo el día salvo que la prueba diga otra cosa (ANDROID-50). */
    private var schedules = (0..6).map { DaySchedule(it, "00:00", "24:00") }
    private val state get() = viewModel.uiState.value

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        account = FakeAccount().apply { list.value = listOf(work, home) }
        form = FakeForm()
    }

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun create(categoryId: String? = null) {
        val handle = SavedStateHandle(mapOf("branchId" to "2", "categoryId" to categoryId, "distanceKm" to "1.2"))
        viewModel = RequestFormViewModel(
            savedStateHandle = handle,
            profiles = { ApiResult.Success(provider()) },
            account = account,
            repository = form,
            photoReader = { byteArrayOf(9) },
            currentAddress = { currentAddress },
        )
        viewModel.zone = zone
        viewModel.now = { now }
    }

    /** Todos sus técnicos atienden otro servicio (ANDROID-65). */
    private var busy = false

    private fun provider() = ProviderProfile(
        id = "2", name = "Matriz", businessName = "Plomería Prueba", independent = true, description = "", logoUrl = null,
        verified = true, plates = emptyList(), rating = 0.0, reviewsCount = 0, totalJobs = 0, acceptingRequests = true,
        colony = "", municipality = "", position = null, schedules = schedules, services = services,
        works = emptyList(), certificates = emptyList(), busyNow = busy,
    )

    @Test
    fun theServiceFromTheMapAndTheMainAddressComeChosen() {
        create(categoryId = "2")

        assertEquals("2", state.serviceId)
        assertEquals("$500", "$" + state.service!!.basePrice.removeSuffix(".00"))
        assertEquals(AddressChoice.Saved("14"), state.addressChoice)
        assertEquals(MissingField.Description, state.missing)
    }

    @Test
    fun anAddressSavedWithoutItsPointOnTheMapCannotBeSent() {
        account.list.value = listOf(work, home.copy(location = null))
        create(categoryId = "2")
        viewModel.onProblemSelected("Corto circuito")

        assertEquals(MissingField.AddressLocation, state.missing)

        viewModel.onAddressSelected("15")
        assertNull(state.missing)
    }

    @Test
    fun withOneServiceItIsChosenAlone() {
        services = listOf(plumbing)
        create()

        assertEquals("1", state.serviceId)
        assertEquals("Fuga de agua", state.suggestions.first())
    }

    @Test
    fun withSeveralItAsksWhichOne() {
        create()

        assertNull(state.serviceId)
        assertEquals(MissingField.Service, state.missing)
    }

    @Test
    fun sendsTheRequestNowWithTheProblemAndPhotos() {
        create(categoryId = "1")
        viewModel.onProblemSelected("Fuga de agua")
        viewModel.onDetailsChange("Gotea el lavabo")
        viewModel.onPhotosPicked(listOf(Uri.EMPTY))

        viewModel.send()

        val draft = form.drafts.single()
        assertEquals("Fuga de agua. Gotea el lavabo", draft.description)
        assertEquals("14", draft.savedAddressId)
        assertEquals(listOf("photos/30/0.jpg"), draft.photoKeys)
        assertNull(draft.scheduledAt)
        assertEquals("31", state.createdRequestId)
    }

    @Test
    fun retryingKeepsTheSameClientUuid() {
        create(categoryId = "1")
        viewModel.onProblemSelected("Sin agua")
        viewModel.send()
        viewModel.send()

        assertEquals(1, form.drafts.map { it.clientUuid }.toSet().size)
    }

    private fun slot(start: String) = Instant.parse(start).let { TimeSlot(it, it.plusSeconds(3600)) }

    @Test
    fun schedulingLoadsTheNextDaysAtOnceAndPicksTheFirstWithRoom() {
        create(categoryId = "1")
        viewModel.onProblemSelected("Sin agua")
        val past = slot("2026-11-21T16:00:00Z")
        val later = slot("2026-11-23T16:00:00Z")
        form.days = listOf(
            AvailabilityDay(today, open = true, slots = listOf(past)),
            AvailabilityDay(today.plusDays(1), open = false, slots = emptyList()),
            AvailabilityDay(today.plusDays(2), open = true, slots = listOf(later)),
        )

        viewModel.onWhenModeChange(WhenMode.Scheduled)

        assertEquals(listOf("1" to 14), form.availabilityCalls)
        // Hoy solo tenía un horario que ya pasó: queda apagado y se elige el siguiente día con lugar.
        assertFalse(state.days.first().available)
        assertEquals(today.plusDays(2), state.selectedDay)
        assertEquals(listOf(later), state.slots)
        assertEquals(ZoneId.of("America/Mexico_City"), state.scheduleZone)
        assertEquals(MissingField.Slot, state.missing)

        viewModel.onSlotSelected(later)
        viewModel.send()
        assertEquals(later.startsAt, form.drafts.single().scheduledAt)
    }

    @Test
    fun closedOrFullDaysCantBeChosenAndChangingDayDoesNotCallTheApi() {
        create(categoryId = "1")
        val first = slot("2026-11-22T16:00:00Z")
        val second = slot("2026-11-24T16:00:00Z")
        form.days = listOf(
            AvailabilityDay(today.plusDays(1), open = true, slots = listOf(first)),
            AvailabilityDay(today.plusDays(2), open = false, slots = emptyList()),
            AvailabilityDay(today.plusDays(3), open = true, slots = listOf(second)),
        )
        viewModel.onWhenModeChange(WhenMode.Scheduled)
        viewModel.onSlotSelected(first)

        viewModel.onDaySelected(today.plusDays(2))
        assertEquals(today.plusDays(1), state.selectedDay)
        assertEquals(first, state.selectedSlot)

        viewModel.onDaySelected(today.plusDays(3))
        assertEquals(today.plusDays(3), state.selectedDay)
        assertEquals(listOf(second), state.slots)
        assertNull(state.selectedSlot)
        assertEquals(1, form.availabilityCalls.size)
    }

    @Test
    fun aTakenSlotReloadsTheDaysWithoutIt() {
        create(categoryId = "1")
        viewModel.onProblemSelected("Sin agua")
        val taken = slot("2026-11-22T16:00:00Z")
        val other = slot("2026-11-22T17:00:00Z")
        form.days = listOf(AvailabilityDay(today.plusDays(1), open = true, slots = listOf(taken, other)))
        viewModel.onWhenModeChange(WhenMode.Scheduled)
        viewModel.onSlotSelected(taken)

        form.days = listOf(AvailabilityDay(today.plusDays(1), open = true, slots = listOf(other)))
        form.createError = ApiError.Http(409, "SLOT_TAKEN", "El horario seleccionado ya no está libre.")
        viewModel.send()

        assertEquals(2, form.availabilityCalls.size)
        assertEquals(listOf(other), state.slots)
        assertNull(state.selectedSlot)
        assertEquals("SLOT_TAKEN", (state.sendError as ApiError.Http).code)
    }

    @Test
    fun aChosenSlotSurvivesAReloadIfItIsStillFree() {
        create(categoryId = "1")
        val chosen = slot("2026-11-24T16:00:00Z")
        form.days = listOf(
            AvailabilityDay(today.plusDays(1), open = true, slots = listOf(slot("2026-11-22T16:00:00Z"))),
            AvailabilityDay(today.plusDays(3), open = true, slots = listOf(chosen)),
        )
        viewModel.onWhenModeChange(WhenMode.Scheduled)
        viewModel.onDaySelected(today.plusDays(3))
        viewModel.onSlotSelected(chosen)

        viewModel.retrySlots()

        assertEquals(today.plusDays(3), state.selectedDay)
        assertEquals(chosen, state.selectedSlot)
    }

    @Test
    fun noRoomInTheNextDaysLeavesNothingSelected() {
        create(categoryId = "1")
        viewModel.onProblemSelected("Sin agua")
        form.days = listOf(AvailabilityDay(today, open = false, slots = emptyList()))

        viewModel.onWhenModeChange(WhenMode.Scheduled)

        assertNull(state.selectedDay)
        assertTrue(state.slots.isEmpty())
        assertEquals(MissingField.Slot, state.missing)
    }

    @Test
    fun currentLocationIsUsedWhenItResolves() {
        create(categoryId = "1")
        viewModel.onProblemSelected("Sin agua")

        viewModel.onUseCurrentLocation()
        assertTrue(state.currentAddressFailed)
        assertEquals(AddressChoice.Saved("14"), state.addressChoice)

        currentAddress = CurrentAddress("Av. Juárez", "10", "Centro", "Cuauhtémoc", "CDMX", "06000", Coordinates(19.43, -99.13))
        viewModel.onUseCurrentLocation()
        viewModel.send()

        assertEquals(AddressChoice.Current, state.addressChoice)
        assertNull(form.drafts.single().savedAddressId)
        assertEquals("06000", form.drafts.single().currentAddress?.postalCode)
    }

    @Test
    fun withoutAMainAddressItUsesTheCurrentLocationInsteadOfTheFirstSaved() {
        account.list.value = listOf(work, home.copy(isMain = false))
        currentAddress = CurrentAddress("Colón", "100", "Centro", "Torreón", "Coahuila", "27000", Coordinates(25.5428, -103.4068))

        create(categoryId = "1")

        assertEquals(AddressChoice.Current, state.addressChoice)
        assertEquals("27000", state.currentAddress?.postalCode)
        assertFalse(state.isResolvingCurrent)
    }

    @Test
    fun withoutAMainAddressNorLocationItAsksToChooseOne() {
        account.list.value = listOf(work, home.copy(isMain = false))

        create(categoryId = "1")
        viewModel.onProblemSelected("Sin agua")

        assertNull(state.addressChoice)
        assertEquals(MissingField.Address, state.missing)
        // Fue automático: no se muestra el error de «Mi ubicación actual».
        assertFalse(state.currentAddressFailed)
    }

    @Test
    fun aSavedAddressFarFromWhereThePhoneIsGetsAWarning() {
        // El celular en Torreón y la dirección principal en la CDMX.
        currentAddress = CurrentAddress("Colón", "100", "Centro", "Torreón", "Coahuila", "27000", Coordinates(25.5428, -103.4068))

        create(categoryId = "1")

        assertEquals(AddressChoice.Saved("14"), state.addressChoice)
        val km = checkNotNull(state.farAddressKm)
        assertTrue(km > 800)

        // Cerca de la dirección no hay aviso.
        currentAddress = CurrentAddress("Av. Juárez", "10", "Centro", "Cuauhtémoc", "CDMX", "06000", Coordinates(19.43, -99.13))
        create(categoryId = "1")
        assertNull(state.farAddressKm)
    }

    @Test
    fun theDistanceIsWrittenWithThousands() {
        assertEquals("1,050", formatKm(1050.4))
        assertEquals("63", formatKm(62.6))
    }

    @Test
    fun anAddressAddedFromHereGetsChosen() {
        create(categoryId = "1")
        val new = Address("16", "Mamá", "Insurgentes", "5", "", "Roma", "06700", "Cuauhtémoc", "CDMX", "", isMain = false)

        account.list.value = listOf(work, home, new)

        assertEquals(AddressChoice.Saved("16"), state.addressChoice)
    }

    @Test
    fun aClosedBusinessOnlyAllowsScheduling() {
        schedules = emptyList()
        create(categoryId = "2")

        assertFalse(state.openNow)
        assertEquals(WhenMode.Scheduled, state.whenMode)
        viewModel.onWhenModeChange(WhenMode.Now)
        assertEquals(WhenMode.Scheduled, state.whenMode)
    }

    @Test
    fun aBusyBusinessOnlyAllowsSchedulingAndSaysWhy() {
        busy = true
        create(categoryId = "2")

        assertFalse(state.openNow)
        assertTrue(state.busyNow)
        assertEquals(WhenMode.Scheduled, state.whenMode)
        viewModel.onWhenModeChange(WhenMode.Now)
        assertEquals(WhenMode.Scheduled, state.whenMode)
    }

    @Test
    fun ifItGetsBusyWhileFillingTheFormItSwitchesToScheduling() {
        create(categoryId = "1")
        viewModel.onProblemSelected("Fuga de agua")
        form.createError = ApiError.Http(409, "BRANCH_BUSY", "El negocio está atendiendo otro servicio en este momento.")

        viewModel.send()

        assertEquals(WhenMode.Scheduled, state.whenMode)
        assertFalse(state.openNow)
        assertTrue(state.busyNow)
        assertEquals("BRANCH_BUSY", (state.sendError as ApiError.Http).code)
        assertNull(state.createdRequestId)
    }

    @Test
    fun anOpenBusinessStartsAsSoonAsPossible() {
        create(categoryId = "2")

        assertTrue(state.openNow)
        assertEquals(WhenMode.Now, state.whenMode)
    }

    @Test
    fun withAServiceInProgressItSwitchesToSchedulingAndSaysWhy() {
        create(categoryId = "1")
        viewModel.onProblemSelected("Fuga de agua")
        form.createError = ApiError.Http(409, "ACTIVE_SERVICE_IN_PROGRESS", "Ya tienes un servicio en curso (#408).")

        viewModel.send()

        assertEquals(WhenMode.Scheduled, state.whenMode)
        assertEquals("ACTIVE_SERVICE_IN_PROGRESS", (state.sendError as ApiError.Http).code)
        assertNull(state.createdRequestId)
    }
}
