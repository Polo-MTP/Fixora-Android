package com.fixora.app.feature.map.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AvailabilityTest {

    @Test
    fun openBusinessesAcceptAnImmediateRequest() {
        assertTrue(Availability.AvailableNow.acceptsImmediate)
        assertTrue(Availability.OpenOffline.acceptsImmediate)
    }

    @Test
    fun closedOrBusyBusinessesOnlyTakeAppointments() {
        assertFalse(Availability.Closed.acceptsImmediate)
        assertFalse(Availability.Busy.acceptsImmediate)
    }
}
