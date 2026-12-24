package com.amine.anvil.domain

import org.junit.Assert.*
import org.junit.Test

class ProgramTest {
    @Test fun rotationIgnoresFreestyle() {
        assertEquals(DayType.A,DayType.next(listOf("PUSH","PUSH")))
        assertEquals(DayType.B,DayType.next(listOf("LEGS","A","C")))
        assertEquals(DayType.C,DayType.next(listOf("B")))
        assertEquals(DayType.A,DayType.next(listOf("C")))
    }
    @Test fun volumesAndQuickMode() {
        assertEquals(listOf(19,21,21),DayType.rotation.map { day -> day.lifts(false,false).sumOf { it.sets } })
        DayType.rotation.forEach { day ->
            assertEquals(6,day.lifts(true,true).sumOf { it.sets })
            assertEquals(day.lifts(false,false).take(3),day.lifts(true,false))
            assertTrue(day.lifts(false,true).all { it.sets == 2 && it.rir == "2–3" })
        }
    }
    @Test fun progressionRequiresAllSetsAtSameLoad() {
        val bench = DayType.A.lifts(false,false).first()
        assertTrue(bench.readyToAdd(List(3) { 60.0 to 6 }))
        assertFalse(bench.readyToAdd(List(2) { 60.0 to 6 }))
        assertFalse(bench.readyToAdd(listOf(60.0 to 6,60.0 to 6,60.0 to 5)))
        assertFalse(bench.readyToAdd(listOf(60.0 to 6,60.0 to 6,50.0 to 6)))
    }
    @Test fun gripVariantsUseDistinctLogs() {
        assertEquals(4,grips.keys.map { DayType.B.lifts(false,false,it)[3].id }.distinct().size)
    }
    @Test fun everyPlanEntryHasPictures() {
        val assets = java.io.File("src/main/assets")
        val pics = assets.resolve("moves.txt").readLines().associate { it.substringBefore(" ") to it.substringAfter(" ") }
        val library = assets.resolve("exercises.json").readText()
        for (day in DayType.rotation) for (grip in grips.keys) for (move in day.lifts(false,false,grip)) {
            assertTrue(move.id, library.contains("\"${move.id}\""))
            for (frame in listOf("start","end"))
                assertTrue(move.id,assets.resolve("moves/${pics[move.id]}-$frame.webp").isFile)
        }
    }

    @Test fun platePairsRebuildTheBarWeight() {
        assertEquals(listOf(20.0), platesFor(60.0))
        assertEquals(listOf(20.0,1.25), platesFor(62.5))
        assertEquals(listOf(20.0,20.0), platesFor(100.0))
        assertNull(platesFor(17.5))
        assertNull(platesFor(61.0))
        repeat(100) {
            val total = 20 + 2.5 * it
            assertEquals(total,20 + 2 * platesFor(total)!!.sum(),0.0)
        }
    }
}
