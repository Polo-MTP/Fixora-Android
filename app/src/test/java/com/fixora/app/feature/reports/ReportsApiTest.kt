package com.fixora.app.feature.reports

import com.fixora.app.core.network.NetworkModule
import com.fixora.app.feature.reports.data.ReportListDto
import com.fixora.app.feature.reports.data.toDomain
import com.fixora.app.feature.reports.domain.ReportStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReportsApiTest {
    @Test
    fun `lee la lista de reportes con su estado`() {
        val raw = """
            {"items":[{"id":"7","folio":"REP-2026-000007","type":"reporte","category":"cobro_indebido",
              "priority":"media","status":"en_revision","request_id":"170","description":"Me cobraron de más",
              "created_at":"2026-11-27T18:00:00.000Z","updated_at":"2026-11-27T18:00:00.000Z","resolved_at":null}],
             "pagination":{"page":1,"limit":3,"total":5,"total_pages":2}}
        """.trimIndent()
        val list = NetworkModule.provideJson().decodeFromString(ReportListDto.serializer(), raw)
        val report = list.items.single().toDomain()
        assertEquals("REP-2026-000007", report.folio)
        assertEquals(ReportStatus.InReview, report.status)
        assertTrue(report.status.isOpen)
        assertFalse(ReportStatus.Resolved.isOpen)
        assertEquals(5, list.pagination.total)
        assertEquals(ReportStatus.Pending, ReportStatus.from("otro"))
    }
}
