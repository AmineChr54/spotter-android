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
        assertEquals(listOf(18,18,18),DayType.rotation.map { day -> day.lifts(false,false).sumOf { it.sets } })
        DayType.rotation.forEach { day ->
            assertEquals(6,day.lifts(true,true).sumOf { it.sets })
            assertEquals(day.lifts(false,false).take(3),day.lifts(true,false))
            assertTrue(day.lifts(false,true).all { it.sets == 2 && it.rir == "2–3" })
        }
    }
    @Test fun gripVariantsUseDistinctLogs() {
        val ids = variantsOf(PULLDOWN).map { it.id }
        assertEquals(ids,ids.map { DayType.B.lifts(false,false,mapOf(PULLDOWN to it))[3].id })
    }
    @Test fun everyPlanEntryHasPictures() {
        val assets = java.io.File("src/main/assets")
        val pics = assets.resolve("moves.txt").readLines().associate { it.substringBefore(" ") to it.substringAfter(" ") }
        val library = assets.resolve("exercises.json").readText()
        for (day in DayType.rotation) for (move in day.lifts(false,false)) {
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
