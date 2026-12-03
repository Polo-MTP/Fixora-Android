package com.fixora.app.feature.agenda.domain

import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters

/** Por qué no se puede agendar en un horario; los valores son los de la API (API-45). */
enum class BlockReason(val apiValue: String) {
    Vacation("vacaciones"),
    Personal("personal"),
    Busy("ocupado"),
    ;

    companion object {
        fun from(value: String?): BlockReason = entries.firstOrNull { it.apiValue == value } ?: Busy
    }
}

/** Lo que aparece en un día de la agenda: una cita o un bloqueo, ordenados por hora. */
sealed interface AgendaEntry {
    val startsAt: Instant
    val endsAt: Instant
    val employeeId: String?
}

/** Una cita: una solicitud con fecha y hora. Las pendientes esperan que el técnico responda. */
data class Appointment(
    val requestId: String,
    val status: String,
    val needsResponse: Boolean,
    override val startsAt: Instant,
    override val endsAt: Instant,
    override val employeeId: String?,
    val category: String,
    val clientName: String,
    val zone: String?,
) : AgendaEntry

/** Un rato bloqueado en el que no se ofrecen horarios. */
data class ScheduleBlock(
    val id: String,
    override val employeeId: String?,
    override val startsAt: Instant,
    override val endsAt: Instant,
    /** El de la lista; los bloqueos de antes de ANDROID-55 solo tienen este. */
    val reason: BlockReason,
    /** Lo que escribió el técnico (ANDROID-55). */
    val note: String? = null,
) : AgendaEntry

data class OpeningHours(val opens: LocalTime, val closes: LocalTime)

data class AgendaDay(
    val date: LocalDate,
    /** Horario de atención de la sucursal; vacío si ese día no abre. */
    val hours: List<OpeningHours>,
    val appointments: List<Appointment>,
    val blocks: List<ScheduleBlock>,
)

data class AgendaEmployee(val id: String, val name: String)

data class Agenda(
    val branchName: String,
    val zone: ZoneId,
    val employees: List<AgendaEmployee>,
    val days: List<AgendaDay>,
)

/** Lo que el técnico escribe al bloquear un horario, en la hora de la sucursal. */
data class BlockDraft(
    /** El motivo con sus palabras (ANDROID-55): «Comida», «Junta con proveedores». */
    val note: String,
    val start: LocalDateTime,
    val end: LocalDateTime,
)

enum class AgendaView(val days: Int) { Day(1), Week(7) }

/** Reglas de la agenda sin Android para probarlas solas. */
object AgendaRules {
    /** Lo mismo que acepta la API (MAX_BLOCK_DAYS). */
    const val MAX_BLOCK_DAYS = 60L

    /** Largo máximo del motivo, como la columna `note` de la API. */
    const val MAX_NOTE = 80

    /** La semana empieza en lunes, como el calendario en México. */
    fun startOf(view: AgendaView, date: LocalDate): LocalDate = when (view) {
        AgendaView.Day -> date
        AgendaView.Week -> date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    }

    fun shift(view: AgendaView, from: LocalDate, steps: Long): LocalDate = from.plusDays(view.days * steps)

    enum class DraftProblem { NoteMissing, EndBeforeStart, AlreadyOver, TooLong }

    /** Las mismas reglas que la API, para avisar antes de mandar. */
    fun validate(draft: BlockDraft, zone: ZoneId, now: Instant): DraftProblem? {
        val start = draft.start.atZone(zone).toInstant()
        val end = draft.end.atZone(zone).toInstant()
        return when {
            draft.note.isBlank() -> DraftProblem.NoteMissing
            !end.isAfter(start) -> DraftProblem.EndBeforeStart
            !end.isAfter(now) -> DraftProblem.AlreadyOver
            Duration.between(start, end) > Duration.ofDays(MAX_BLOCK_DAYS) -> DraftProblem.TooLong
            else -> null
        }
    }

    /** Al mover el inicio, el final se mueve igual para conservar la duración. */
    fun moveStart(draft: BlockDraft, newStart: LocalDateTime): BlockDraft {
        val duration = Duration.between(draft.start, draft.end).takeIf { !it.isNegative && !it.isZero } ?: Duration.ofHours(1)
        return draft.copy(start = newStart, end = newStart.plus(duration))
    }

    /** Un bloqueo nuevo propone la siguiente hora en punto, por una hora. */
    fun defaultDraft(day: LocalDate, zone: ZoneId, now: Instant): BlockDraft {
        val localNow = LocalDateTime.ofInstant(now, zone)
        val start = if (day.isAfter(localNow.toLocalDate())) {
            day.atTime(9, 0)
        } else {
            localNow.withMinute(0).withSecond(0).withNano(0).plusHours(1)
        }
        return BlockDraft("", start, start.plusHours(1))
    }

    /** Citas y bloqueos de un día en orden de hora, para mostrarlos juntos. */
    fun timeline(day: AgendaDay): List<AgendaEntry> = (day.appointments + day.blocks).sortedBy { it.startsAt }
}
