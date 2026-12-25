package com.amine.anvil.domain

import org.junit.Assert.*
import org.junit.Test

class BodyWeightTest {
    private val day = 86_400_000L

    @Test fun subtractsOnlyWhatIsWorn() {
        assertEquals(1.5, gearKg(gearDefaults, gearUsual), 1e-9)
        assertEquals(0.0, gearKg(gearDefaults, emptySet()), 0.0)
        assertTrue(gearUsual.all { name -> gearDefaults.any { it.name == name } })
    }
    @Test fun readsCommaAndRejectsNonsense() {
        assertEquals(78.4, parseScale("78,4")!!, 1e-9)
        assertEquals(78.4, parseScale(" 78.4 ")!!, 1e-9)
        assertNull(parseScale("")); assertNull(parseScale("784")); assertNull(parseScale("abc"))
    }
    @Test fun averagesTheLastSevenDays() {
        assertNull(weekAverage(emptyList()))
        assertEquals(79.0, weekAverage(listOf(20*day to 78.0, 18*day to 80.0, 10*day to 90.0))!!, 1e-9)
    }
}
