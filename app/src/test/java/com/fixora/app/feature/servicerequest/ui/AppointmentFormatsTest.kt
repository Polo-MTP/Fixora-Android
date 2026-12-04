package com.fixora.app.feature.servicerequest.ui

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.ZoneId

class AppointmentFormatsTest {

    private val torreon = ZoneId.of("America/Monterrey")

    @Test
    fun theDayIsWrittenInFull() {
        assertEquals("Martes 8 de diciembre", AppointmentFormats.day(Instant.parse("2026-12-08T16:00:00Z"), torreon))
    }

    @Test
    fun theHoursShowTheRangeOrJustTheStart() {
        val start = Instant.parse("2026-12-08T16:00:00Z")
        assertEquals("10:00 a 11:30", AppointmentFormats.hours(start, Instant.parse("2026-12-08T17:30:00Z"), torreon))
        assertEquals("10:00", AppointmentFormats.hours(start, null, torreon))
    }
}
