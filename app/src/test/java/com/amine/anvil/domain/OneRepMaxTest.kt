package com.amine.anvil.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OneRepMaxTest {

    @Test fun `single rep is its own max`() {
        assertEquals(100.0, OneRepMax.epley(100.0, 1), 0.001)
    }

    @Test fun `zero or negative reps do not inflate the estimate`() {
        assertEquals(100.0, OneRepMax.epley(100.0, 0), 0.001)
    }

    @Test fun `epley matches the formula`() {
        // 120 * (1 + 5/30) = 140
        assertEquals(140.0, OneRepMax.epley(120.0, 5), 0.001)
    }

    @Test fun `more reps at lighter weight can beat a heavy single`() {
        val heavySingle = OneRepMax.epley(100.0, 1)
        val volumeSet = OneRepMax.epley(95.0, 8)
        assertTrue("95x8 should out-rank 100x1", volumeSet > heavySingle)
    }

    @Test fun `warmups never count`() {
        assertFalse(OneRepMax.countsTowardPr(reps = 5, isWarmup = true))
        assertEquals(0.0, OneRepMax.forStorage(120.0, 5, isWarmup = true), 0.001)
    }

    @Test fun `high rep sets are logged but cannot set a record`() {
        assertTrue(OneRepMax.countsTowardPr(12, false))
        assertFalse(OneRepMax.countsTowardPr(13, false))
        assertEquals(0.0, OneRepMax.forStorage(60.0, 20, isWarmup = false), 0.001)
    }

    @Test fun `formatting drops pointless decimals`() {
        assertEquals("60", 60.0.formatKg())
        assertEquals("62.5", 62.5.formatKg())
        assertEquals("2", 2.0.formatKg())
    }
}
