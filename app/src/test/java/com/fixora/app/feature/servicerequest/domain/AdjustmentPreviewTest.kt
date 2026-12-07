package com.fixora.app.feature.servicerequest.domain

import com.fixora.app.feature.availability.location.Coordinates
import com.fixora.app.feature.payment.domain.AdjustmentReason
import com.fixora.app.feature.payment.domain.AdjustmentStatus
import com.fixora.app.feature.payment.domain.PriceAdjustment
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AdjustmentPreviewTest {

    private fun adjustment(id: String, amount: String, status: AdjustmentStatus) =
        PriceAdjustment(id, amount, AdjustmentReason.ExtraMaterials, null, status, null)

    private fun request(vararg adjustments: PriceAdjustment) = ServiceRequest(
        id = "31", status = RequestStatus.Arrived, isEmergency = false, description = "", categoryName = "Plomería",
        clientName = "", clientRating = 0.0, zone = "", position = Coordinates(25.54, -103.41), basePrice = "350.00",
        photoUrls = emptyList(), createdAt = null, expiresAt = null, scheduledAt = null, technicianName = "Juan",
        adjustments = adjustments.toList(),
    )

    @Test
    fun withoutAPendingAdjustmentThereIsNothingToPreview() {
        assertNull(request().adjustmentPreview)
        assertNull(request(adjustment("1", "100.00", AdjustmentStatus.Approved)).adjustmentPreview)
    }

    @Test
    fun thePendingAdjustmentIsAddedToTheCurrentTotal() {
        val preview = request(adjustment("1", "150.00", AdjustmentStatus.Pending)).adjustmentPreview

        assertEquals(AdjustmentPreview(currentCents = 35_000, newCents = 50_000, differenceCents = 15_000), preview)
    }

    @Test
    fun approvedAdjustmentsAreAlreadyInTheCurrentTotalAndRejectedOnesAreNot() {
        val preview = request(
            adjustment("1", "100.00", AdjustmentStatus.Approved),
            adjustment("2", "80.00", AdjustmentStatus.Rejected),
            adjustment("3", "50.50", AdjustmentStatus.Pending),
        ).adjustmentPreview

        assertEquals(AdjustmentPreview(currentCents = 45_000, newCents = 50_050, differenceCents = 5_050), preview)
    }

    /** DEF-AND-22: el resumen muestra el total con los ajustes aprobados, no el precio base. */
    @Test
    fun theSummaryShowsTheTotalWithApprovedAdjustments() {
        assertEquals(35_000L, request().summaryPriceCents)
        val withAdjustments = request(
            adjustment("1", "150.00", AdjustmentStatus.Approved),
            adjustment("2", "80.00", AdjustmentStatus.Rejected),
            adjustment("3", "50.00", AdjustmentStatus.Pending),
        )
        assertEquals(50_000L, withAdjustments.summaryPriceCents)
    }

    @Test
    fun theSummaryHasNoPriceWhenTheRequestHasNone() {
        assertNull(request().copy(basePrice = null).summaryPriceCents)
        assertEquals(45_000L, request().copy(basePrice = null, totalAmount = "450.00").summaryPriceCents)
    }
}
