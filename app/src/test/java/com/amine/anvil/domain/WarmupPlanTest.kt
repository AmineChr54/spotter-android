package com.amine.anvil.domain

import org.junit.Assert.*
import org.junit.Test

class WarmupPlanTest {
    @Test fun staysBetweenFourAndFiveMinutes() {
        for (day in DayType.entries) for (machine in WarmupMachine.entries) {
            val steps = day.warmup(machine)
            assertTrue("$day $machine", steps.sumOf { it.seconds } in 240..300)
            assertEquals(180, steps.filter { it.machine }.sumOf { it.seconds })
            assertEquals("machine comes first", steps.sortedByDescending { it.machine }, steps)
        }
    }
    @Test fun rotationDaysDiffer() {
        assertEquals(3, DayType.rotation.map { it.warmup() }.distinct().size)
    }
    @Test fun drillsHavePictures() {
        val assets = java.io.File("src/main/assets")
        val pics = assets.resolve("moves.txt").readLines().associate { it.substringBefore(" ") to it.substringAfter(" ") }
        for (day in DayType.entries) for (step in day.warmup().filter { !it.machine }) for (frame in listOf("start","end"))
            assertTrue(step.title, assets.resolve("moves/${pics[step.pic]}-$frame.webp").exists())
    }
}
