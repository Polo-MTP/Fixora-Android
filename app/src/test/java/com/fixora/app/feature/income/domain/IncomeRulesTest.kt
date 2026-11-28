package com.fixora.app.feature.income.domain

import com.fixora.app.core.network.NetworkModule
import com.fixora.app.feature.income.data.IncomeResponseDto
import com.fixora.app.feature.income.data.toDomain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class IncomeRulesTest {

    @Test
    fun `solo el dueno y el gerente ven los ingresos`() {
        assertTrue(IncomeRules.canSee("proveedor"))
        assertTrue(IncomeRules.canSee(" Gerente "))
        assertFalse(IncomeRules.canSee("empleado"))
        assertFalse(IncomeRules.canSee("cliente"))
        assertFalse(IncomeRules.canSee(null))
    }

    @Test
    fun `los periodos van en fechas del calendario`() {
        val today = LocalDate.of(2026, 3, 15)
        assertEquals(LocalDate.of(2026, 3, 1) to today, IncomeRules.range(IncomePeriod.ThisMonth, today))
        assertEquals(LocalDate.of(2026, 2, 1) to LocalDate.of(2026, 2, 28), IncomeRules.range(IncomePeriod.LastMonth, today))
        assertEquals(LocalDate.of(2026, 3, 9) to today, IncomeRules.range(IncomePeriod.Last7Days, today))
        assertNull(IncomeRules.range(IncomePeriod.All, today))
        // Enero: el mes pasado es diciembre del año anterior.
        assertEquals(
            LocalDate.of(2025, 12, 1) to LocalDate.of(2025, 12, 31),
            IncomeRules.range(IncomePeriod.LastMonth, LocalDate.of(2026, 1, 10)),
        )
    }

    @Test
    fun `lee la respuesta de la API con los montos en centavos`() {
        val raw = """
            {"success":true,"message":"ok","branches":[{"id":"2","name":"Matriz"}],
             "period":{"from":"2026-11-01","to":"2026-11-28","timezone":"America/Monterrey"},
             "totals":{"services":1,"payments":2,"gross_amount":"8908.50","commission_amount":"1336.28",
               "net_amount":"7572.22","commission_owed":"1336.28","pending_settlement":"7572.22"},
             "data":[{"request_id":"170","branch":{"id":"2","name":"Matriz"},"category":"Plomería",
               "client_name":"Ana","completed_at":null,"payments":2,"gross_amount":"8908.50",
               "commission_amount":"1336.28","net_amount":"7572.22","commission_owed":"1336.28",
               "settled":false,"first_payment_at":"2026-11-20T18:00:00.000Z","last_payment_at":"2026-11-21T18:00:00.000Z"}],
             "pagination":{"page":1,"limit":20,"total":1,"total_pages":1}}
        """.trimIndent()
        val page = NetworkModule.provideJson().decodeFromString(IncomeResponseDto.serializer(), raw).toDomain()
        assertEquals(890_850L, page.totals.grossCents)
        assertEquals(133_628L, page.totals.commissionOwedCents)
        assertEquals(757_222L, page.totals.pendingSettlementCents)
        val entry = page.entries.single()
        assertEquals("Matriz", entry.branchName)
        assertNull(entry.completedAt)
        assertFalse(entry.settled)
        assertEquals(1, page.totalPages)
    }
}
