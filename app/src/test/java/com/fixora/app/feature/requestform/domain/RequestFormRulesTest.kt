package com.fixora.app.feature.requestform.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId

class RequestFormRulesTest {

    @Test
    fun suggestionsDependOnTheServiceAndEndWithOther() {
        assertEquals(listOf("Fuga de agua", "Tubería rota", "Sin agua", "Drenaje tapado", "Otro"), RequestFormRules.suggestions("Plomería"))
        assertTrue("No enfría" in RequestFormRules.suggestions("Climatización"))
        assertEquals("Otro", RequestFormRules.suggestions("Algo nuevo").last())
    }

    @Test
    fun theChosenProblemGoesFirstInTheDescription() {
        assertEquals("Fuga de agua. Gotea el lavabo", RequestFormRules.description("Fuga de agua", "  Gotea el lavabo "))
        assertEquals("Fuga de agua", RequestFormRules.description("Fuga de agua", ""))
        assertEquals("Gotea el lavabo", RequestFormRules.description("Otro", "Gotea el lavabo"))
        assertEquals("", RequestFormRules.description(null, "  "))
        assertEquals(RequestFormRules.MAX_DESCRIPTION, RequestFormRules.description("Fuga", "x".repeat(3000)).length)
    }

    @Test
    fun hoursAreGroupedIntoMorningAfternoonAndEvening() {
        assertEquals(DayPeriod.Morning, RequestFormRules.period(11))
        assertEquals(DayPeriod.Afternoon, RequestFormRules.period(12))
        assertEquals(DayPeriod.Afternoon, RequestFormRules.period(18))
        assertEquals(DayPeriod.Evening, RequestFormRules.period(19))
    }

    @Test
    fun slotsAreGroupedInTheBusinessZoneInOrderWithoutEmptyGroups() {
        val zone = ZoneId.of("America/Monterrey")
        fun at(local: String) = LocalDateTime.parse(local).atZone(zone).toInstant().let { TimeSlot(it, it.plusSeconds(3600)) }
        val evening = at("2026-12-08T19:30")
        val morning = at("2026-12-08T09:00")
        val late = at("2026-12-08T11:30")

        val groups = RequestFormRules.byPeriod(listOf(evening, late, morning), zone)

        assertEquals(listOf(DayPeriod.Morning, DayPeriod.Evening), groups.keys.toList())
        assertEquals(listOf(morning, late), groups[DayPeriod.Morning])
        assertEquals(listOf(evening), groups[DayPeriod.Evening])
    }
}
