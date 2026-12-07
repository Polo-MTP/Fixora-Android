package com.fixora.app.feature.servicerequest.ui.client

import com.fixora.app.feature.servicerequest.domain.RequestStatus
import org.junit.Assert.assertEquals
import org.junit.Test

class TrackingStepsTest {

    @Test
    fun eachStatusFallsOnItsStep() {
        assertEquals(0, TrackingSteps.current(RequestStatus.Accepted))
        assertEquals(1, TrackingSteps.current(RequestStatus.OnTheWay))
        assertEquals(2, TrackingSteps.current(RequestStatus.Arrived))
        assertEquals(3, TrackingSteps.current(RequestStatus.Completed))
    }

    @Test
    fun aScheduledAppointmentCountsAsAccepted() {
        assertEquals(0, TrackingSteps.current(RequestStatus.Scheduled))
        assertEquals(4, TrackingSteps.labels.size)
    }
}
