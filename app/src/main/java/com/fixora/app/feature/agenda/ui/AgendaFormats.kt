package com.fixora.app.feature.agenda.ui

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Fechas y horas de la agenda, en español de México y en la hora de la sucursal. */
object AgendaFormats {
    private val Spanish: Locale = Locale.forLanguageTag("es-MX")
    private val LongDate = DateTimeFormatter.ofPattern("EEEE d 'de' MMMM", Spanish)
    private val ShortDay = DateTimeFormatter.ofPattern("EEE d MMM", Spanish)
    private val DayMonth = DateTimeFormatter.ofPattern("d MMM", Spanish)
    private val Day = DateTimeFormatter.ofPattern("d", Spanish)
    private val Time = DateTimeFormatter.ofPattern("HH:mm", Spanish)

    /** «martes 1 de diciembre». */
    fun longDate(date: LocalDate): String = LongDate.format(date)

    /** «mar 1 dic». */
    fun shortDay(date: LocalDate): String = ShortDay.format(date).replace(".", "")

    fun time(time: LocalTime): String = Time.format(time)

    /** «1 – 7 dic» o, si cambia de mes, «29 nov – 5 dic». */
    fun weekRange(from: LocalDate, to: LocalDate): String {
        val end = DayMonth.format(to).replace(".", "")
        val start = if (from.month == to.month) Day.format(from) else DayMonth.format(from).replace(".", "")
        return "$start – $end"
    }

    /** «10:00 – 11:00»; si termina otro día, «1 dic 10:00 – 3 dic 18:00». */
    fun range(start: Instant, end: Instant, zone: ZoneId): String {
        val from = start.atZone(zone)
        val to = end.atZone(zone)
        return if (from.toLocalDate() == to.toLocalDate()) {
            "${Time.format(from)} – ${Time.format(to)}"
        } else {
            "${DayMonth.format(from).replace(".", "")} ${Time.format(from)} – ${DayMonth.format(to).replace(".", "")} ${Time.format(to)}"
        }
    }
}
