package com.fixora.app.feature.servicerequest.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration
import java.time.Instant

class ChatAfterCompletionTest {

    private val completed = Instant.parse("2026-12-01T12:00:00Z")

    private fun request(status: RequestStatus, completedAt: Instant? = completed) = ServiceRequest(
        id = "332", status = status, isEmergency = false, description = "Fuga", categoryName = "Plomería",
        clientName = "Claude", clientRating = 0.0, zone = "Torreón", basePrice = "300.00", photoUrls = emptyList(),
        createdAt = null, expiresAt = null, scheduledAt = null, technicianName = "juan", completedAt = completedAt,
    )

    private fun after(hours: Double) = completed.plus(Duration.ofMinutes((hours * 60).toLong()))

    @Test
    fun `el chat sigue abierto 48 horas despues de terminar, como en la API`() {
        assertTrue(request(RequestStatus.Completed).chatOpenAfterCompletion(after(1.0)))
        assertTrue(request(RequestStatus.Completed).chatOpenAfterCompletion(after(47.9)))
        assertFalse(request(RequestStatus.Completed).chatOpenAfterCompletion(after(48.0)))
    }

    @Test
    fun `sin terminar o cancelado no aplica`() {
        assertFalse(request(RequestStatus.Canceled).chatOpenAfterCompletion(after(1.0)))
        assertFalse(request(RequestStatus.Completed, completedAt = null).chatOpenAfterCompletion(after(1.0)))
    }
}
