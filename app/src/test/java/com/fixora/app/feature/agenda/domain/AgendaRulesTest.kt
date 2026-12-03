package com.fixora.app.feature.agenda.domain

import com.fixora.app.core.network.NetworkModule
import com.fixora.app.feature.agenda.data.AgendaBranchDto
import com.fixora.app.feature.agenda.data.AgendaDto
import com.fixora.app.feature.agenda.data.toBody
import com.fixora.app.feature.agenda.data.toDomain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

class AgendaRulesTest {

    private val zone = ZoneId.of("America/Monterrey")
    private val now = Instant.parse("2026-12-01T18:00:00Z") // 12:00 en Torreón

    @Test
    fun `la semana empieza en lunes`() {
        assertEquals(LocalDate.of(2026, 11, 30), AgendaRules.startOf(AgendaView.Week, LocalDate.of(2026, 12, 3)))
        assertEquals(LocalDate.of(2026, 11, 30), AgendaRules.startOf(AgendaView.Week, LocalDate.of(2026, 11, 30)))
        assertEquals(LocalDate.of(2026, 12, 3), AgendaRules.startOf(AgendaView.Day, LocalDate.of(2026, 12, 3)))
        assertEquals(LocalDate.of(2026, 12, 7), AgendaRules.shift(AgendaView.Week, LocalDate.of(2026, 11, 30), 1))
        assertEquals(LocalDate.of(2026, 11, 29), AgendaRules.shift(AgendaView.Day, LocalDate.of(2026, 11, 30), -1))
    }

    @Test
    fun `valida lo mismo que la API`() {
        val day = LocalDate.of(2026, 12, 1)
        fun draft(start: LocalDateTime, end: LocalDateTime) = BlockDraft("Comida", start, end)
        assertNull(AgendaRules.validate(draft(day.atTime(13, 0), day.atTime(14, 0)), zone, now))
        // ANDROID-55: el motivo escrito es obligatorio.
        assertEquals(
            AgendaRules.DraftProblem.NoteMissing,
            AgendaRules.validate(BlockDraft("  ", day.atTime(13, 0), day.atTime(14, 0)), zone, now),
        )
        assertEquals(
            AgendaRules.DraftProblem.EndBeforeStart,
            AgendaRules.validate(draft(day.atTime(14, 0), day.atTime(14, 0)), zone, now),
        )
        assertEquals(
            AgendaRules.DraftProblem.AlreadyOver,
            AgendaRules.validate(draft(day.atTime(9, 0), day.atTime(11, 0)), zone, now),
        )
        // Uno que ya empezó pero todavía no termina sí se puede.
        assertNull(AgendaRules.validate(draft(day.atTime(11, 0), day.atTime(13, 0)), zone, now))
        assertEquals(
            AgendaRules.DraftProblem.TooLong,
            AgendaRules.validate(draft(day.atTime(13, 0), day.plusDays(61).atTime(13, 0)), zone, now),
        )
    }

    @Test
    fun `un bloqueo nuevo propone la siguiente hora en punto`() {
        val today = AgendaRules.defaultDraft(LocalDate.of(2026, 12, 1), zone, Instant.parse("2026-12-01T18:20:00Z"))
        assertEquals(LocalDate.of(2026, 12, 1).atTime(13, 0), today.start)
        assertEquals(LocalDate.of(2026, 12, 1).atTime(14, 0), today.end)
        val tomorrow = AgendaRules.defaultDraft(LocalDate.of(2026, 12, 2), zone, now)
        assertEquals(LocalDate.of(2026, 12, 2).atTime(9, 0), tomorrow.start)
    }

    @Test
    fun `mover el inicio conserva la duracion`() {
        val draft = BlockDraft("Junta", LocalDateTime.of(2026, 12, 1, 10, 0), LocalDateTime.of(2026, 12, 1, 12, 30))
        val moved = AgendaRules.moveStart(draft, LocalDateTime.of(2026, 12, 3, 16, 0))
        assertEquals(LocalDateTime.of(2026, 12, 3, 18, 30), moved.end)
    }

    @Test
    fun `las horas se mandan como el instante en UTC de la hora de la sucursal`() {
        val body = BlockDraft("  Junta   con proveedores ", LocalDateTime.of(2026, 12, 1, 10, 0), LocalDateTime.of(2026, 12, 1, 12, 0)).toBody(zone)
        assertEquals("2026-12-01T16:00:00Z", body.startsAt)
        assertEquals("2026-12-01T18:00:00Z", body.endsAt)
        assertEquals("Junta con proveedores", body.note)
    }

    @Test
    fun `lee la agenda de la API y ordena citas y bloqueos por hora`() {
        val raw = """
            {"branch":{"id":"2","name":"Plomería Prueba","timezone":"America/Monterrey"},
             "from":"2026-12-01","to":"2026-12-01","employees":[{"id":"4","name":"Juan"}],
             "days":[{"date":"2026-12-01","day_of_week":2,
               "hours":[{"open_time":"09:00:00","close_time":"18:00"}],
               "appointments":[{"request_id":"170","status":"pendiente","needs_response":true,
                 "starts_at":"2026-12-01T19:00:00.000Z","ends_at":"2026-12-01T20:00:00.000Z",
                 "employee_id":"4","category":"Plomería","client_name":"Ana","zone":"Centro"}],
               "blocks":[{"id":"9","employee_id":"4","starts_at":"2026-12-01T17:00:00.000Z",
                 "ends_at":"2026-12-01T18:00:00.000Z","reason":"personal","note":"Comida","created_at":"2026-11-30T10:00:00Z"}]}]}
        """.trimIndent()
        val agenda = NetworkModule.provideJson().decodeFromString(AgendaDto.serializer(), raw).toDomain()
        assertEquals(zone, agenda.zone)
        val day = agenda.days.single()
        assertEquals(listOf(OpeningHours(LocalTime.of(9, 0), LocalTime.of(18, 0))), day.hours)
        val timeline = AgendaRules.timeline(day)
        assertEquals("9", (timeline[0] as ScheduleBlock).id)
        assertEquals(BlockReason.Personal, (timeline[0] as ScheduleBlock).reason)
        assertEquals("Comida", (timeline[0] as ScheduleBlock).note)
        assertEquals(true, (timeline[1] as Appointment).needsResponse)
    }

    @Test
    fun `una zona desconocida usa la de Torreon`() {
        val agenda = AgendaDto(branch = AgendaBranchDto(timezone = "Marte/Olympus")).toDomain()
        assertEquals(zone, agenda.zone)
    }
}
