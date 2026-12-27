package com.amine.anvil.domain

import org.junit.Assert.*
import org.junit.Test

class WarmupPlanTest {
    @Test fun takesFourMinutes() {
        for (day in DayType.entries) assertEquals(day.name, 240, day.warmup().sumOf { it.seconds })
    }
    @Test fun machinesTakeTwoMinutesInsteadOfTheJacks() {
        for (start in listOf(Cardio.TREADMILL, Cardio.STAIRS)) {
            assertEquals(320, DayType.A.warmup(start).sumOf { it.seconds })
            assertEquals(DayType.A.warmup().drop(1), DayType.A.warmup(start).drop(1))
        }
    }
    @Test fun rotationDaysDiffer() {
        assertEquals(3, DayType.rotation.map { it.warmup() }.distinct().size)
    }
    @Test fun drillsHaveClips() {
        val assets = java.io.File("src/main/assets")
        val pics = assets.resolve("moves.txt").readLines().associate { it.substringBefore(" ") to it.substringAfter(" ") }
        for (day in DayType.entries) for (step in day.warmup())
            assertTrue(step.title, assets.resolve("moves/${pics[step.pic]}.webp").exists())
    }
}
