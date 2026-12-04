package com.fixora.app.core.designsystem.component

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SlideRulesTest {

    @Test
    fun onlyConfirmsNearTheEnd() {
        assertFalse(SlideRules.confirms(0f, 300f))
        assertFalse(SlideRules.confirms(250f, 300f))
        assertTrue(SlideRules.confirms(255f, 300f))
        assertTrue(SlideRules.confirms(300f, 300f))
    }

    @Test
    fun withoutRoomToSlideItNeverConfirms() {
        assertFalse(SlideRules.confirms(0f, 0f))
        assertEquals(0f, SlideRules.progress(10f, 0f))
    }

    @Test
    fun progressStaysBetweenZeroAndOne() {
        assertEquals(0.5f, SlideRules.progress(150f, 300f))
        assertEquals(1f, SlideRules.progress(400f, 300f))
        assertEquals(0f, SlideRules.progress(-5f, 300f))
    }
}
