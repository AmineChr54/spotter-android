package com.amine.anvil.domain

import org.junit.Assert.*
import org.junit.Test
import kotlin.math.abs

class ChimeTest {
    @Test fun `every chime is loud, short and starts after the Bluetooth gap`() = Chime.entries.forEach { chime ->
        val samples = chime.samples()
        assertEquals(chime.name, 24_000, samples.maxOf { abs(it.toInt()) })
        assertTrue(chime.name, samples.size <= Chime.MAX_SECONDS * CHIME_RATE)
        assertTrue(chime.name, samples.take(CHIME_RATE * 3 / 10).all { it.toInt() == 0 })
        assertTrue(chime.name, abs(samples.last().toInt()) < 500)
    }

    @Test fun `an unknown saved name falls back to the first chime`() {
        assertEquals(Chime.GONG, Chime.from("GONG"))
        assertEquals(Chime.WHISTLE, Chime.from(null))
        assertEquals(Chime.WHISTLE, Chime.from("REMOVED"))
    }
}
