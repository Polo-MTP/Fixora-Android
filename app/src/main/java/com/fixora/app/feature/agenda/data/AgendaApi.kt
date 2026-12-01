package com.fixora.app.feature.agenda.data

import com.fixora.app.core.network.DataResponse
import com.fixora.app.feature.agenda.domain.Agenda
import com.fixora.app.feature.agenda.domain.AgendaDay
import com.fixora.app.feature.agenda.domain.AgendaEmployee
import com.fixora.app.feature.agenda.domain.Appointment
import com.fixora.app.feature.agenda.domain.BlockReason
import com.fixora.app.feature.agenda.domain.OpeningHours
import com.fixora.app.feature.agenda.domain.ScheduleBlock
import com.fixora.app.feature.servicerequest.domain.parseApiInstant
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query
import java.time.DateTimeException
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

/** Agenda del proveedor y bloqueos de horario (API-45). */
interface AgendaApi {
    /** Sin parámetros, la del propio técnico; el gerente ve toda su sucursal. */
    @GET("agenda")
    suspend fun agenda(@Query("from") from: String, @Query("days") days: Int): DataResponse<AgendaDto>

    @POST("agenda/blocks")
    suspend fun createBlock(@Body body: BlockBody): DataResponse<ScheduleBlockDto>

    @PATCH("agenda/blocks/{id}")
    suspend fun updateBlock(@Path("id") id: String, @Body body: BlockBody): DataResponse<ScheduleBlockDto>

    @DELETE("agenda/blocks/{id}")
    suspend fun deleteBlock(@Path("id") id: String)
}

@Serializable
data class BlockBody(
    @SerialName("starts_at") val startsAt: String,
    @SerialName("ends_at") val endsAt: String,
    /** Con el motivo escrito la API ya no pide el de la lista (API-67). */
    val note: String,
)

@Serializable
data class AgendaDto(
    val branch: AgendaBranchDto = AgendaBranchDto(),
    val employees: List<AgendaEmployeeDto> = emptyList(),
    val days: List<AgendaDayDto> = emptyList(),
)

@Serializable
data class AgendaBranchDto(val id: String = "", val name: String = "", val timezone: String = "")

@Serializable
data class AgendaEmployeeDto(val id: String, val name: String = "")

@Serializable
data class AgendaDayDto(
    val date: String,
    val hours: List<OpeningHoursDto> = emptyList(),
    val appointments: List<AppointmentDto> = emptyList(),
    val blocks: List<ScheduleBlockDto> = emptyList(),
)

@Serializable
data class OpeningHoursDto(
    @SerialName("open_time") val openTime: String,
    @SerialName("close_time") val closeTime: String,
)

@Serializable
data class AppointmentDto(
    @SerialName("request_id") val requestId: String,
    val status: String = "",
    @SerialName("needs_response") val needsResponse: Boolean = false,
    @SerialName("starts_at") val startsAt: String,
    @SerialName("ends_at") val endsAt: String,
    @SerialName("employee_id") val employeeId: String? = null,
    val category: String = "",
    @SerialName("client_name") val clientName: String = "",
    val zone: String? = null,
)

@Serializable
data class ScheduleBlockDto(
    val id: String,
    @SerialName("employee_id") val employeeId: String? = null,
    @SerialName("starts_at") val startsAt: String,
    @SerialName("ends_at") val endsAt: String,
    val reason: String = "",
    val note: String? = null,
)

/** Torreón, por si la API no manda la zona de la sucursal o no se reconoce. */
private val FallbackZone: ZoneId = ZoneId.of("America/Monterrey")

private fun zoneOf(id: String): ZoneId = try {
    if (id.isBlank()) FallbackZone else ZoneId.of(id)
} catch (_: DateTimeException) {
    FallbackZone
}

private fun instant(value: String): Instant = parseApiInstant(value) ?: Instant.EPOCH

private fun time(value: String): LocalTime? = runCatching { LocalTime.parse(value.take(5)) }.getOrNull()

fun AgendaDto.toDomain() = Agenda(
    branchName = branch.name,
    zone = zoneOf(branch.timezone),
    employees = employees.map { AgendaEmployee(it.id, it.name) },
    days = days.mapNotNull { day ->
        val date = runCatching { LocalDate.parse(day.date) }.getOrNull() ?: return@mapNotNull null
        AgendaDay(
            date = date,
            hours = day.hours.mapNotNull { h ->
                val opens = time(h.openTime) ?: return@mapNotNull null
                val closes = time(h.closeTime) ?: return@mapNotNull null
                OpeningHours(opens, closes)
            },
            appointments = day.appointments.map { it.toDomain() },
            blocks = day.blocks.map { it.toDomain() },
        )
    },
)

fun AppointmentDto.toDomain() = Appointment(
    requestId = requestId,
    status = status,
    needsResponse = needsResponse,
    startsAt = instant(startsAt),
    endsAt = instant(endsAt),
    employeeId = employeeId,
    category = category,
    clientName = clientName,
    zone = zone?.takeIf { it.isNotBlank() },
)

fun ScheduleBlockDto.toDomain() = ScheduleBlock(
    id = id,
    employeeId = employeeId,
    startsAt = instant(startsAt),
    endsAt = instant(endsAt),
    reason = BlockReason.from(reason),
    note = note?.trim()?.takeIf { it.isNotEmpty() },
)
