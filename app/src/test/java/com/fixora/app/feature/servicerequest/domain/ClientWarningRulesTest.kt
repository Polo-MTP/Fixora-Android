package com.fixora.app.feature.servicerequest.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ClientWarningRulesTest {

    private fun request(rating: Double = 0.0, reviews: Int = 0, alert: ClientAlert? = null) = ServiceRequest(
        id = "1", status = RequestStatus.Pending, isEmergency = false, description = "", categoryName = "Plomería",
        clientName = "Ana", clientRating = rating, clientReviewsCount = reviews, clientAlert = alert, zone = "",
        basePrice = null, photoUrls = emptyList(), createdAt = null, expiresAt = null, scheduledAt = null, technicianName = null,
    )

    @Test
    fun `sin marca, reportes ni calificacion baja no hay aviso`() {
        assertNull(ClientWarningRules.warningFor(request()))
        assertNull(ClientWarningRules.warningFor(request(rating = 4.8, reviews = 10)))
        // La API puede mandar la alerta vacía: tampoco se avisa.
        assertNull(ClientWarningRules.warningFor(request(alert = ClientAlert(false, 0, 0))))
    }

    @Test
    fun `una sola resena mala no alcanza para avisar`() {
        assertNull(ClientWarningRules.warningFor(request(rating = 1.0, reviews = 1)))
        assertEquals(2.5, ClientWarningRules.warningFor(request(rating = 2.5, reviews = 2))!!.lowRating!!, 0.0)
        assertNull(ClientWarningRules.warningFor(request(rating = 3.0, reviews = 6)))
    }

    @Test
    fun `la marca o los reportes avisan aunque la calificacion sea buena`() {
        val warning = ClientWarningRules.warningFor(request(rating = 4.9, reviews = 8, alert = ClientAlert(false, 0, 1)))!!
        assertEquals(1, warning.reportsInReview)
        assertNull(warning.lowRating)
        assertTrue(ClientWarningRules.warningFor(request(alert = ClientAlert(true, 0, 0)))!!.hasMark)
    }
}
