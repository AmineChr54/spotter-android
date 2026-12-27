package com.amine.anvil.domain

import com.amine.anvil.data.db.SetEntity
import kotlinx.serialization.json.*
import org.junit.Assert.*
import org.junit.Test

class VariantsTest {
    private val library = Json.parseToJsonElement(java.io.File("src/main/assets/exercises.json").readText())
        .jsonArray.associateBy { it.jsonObject.getValue("id").jsonPrimitive.content }
    private fun set(id: String, kg: Double) =
        SetEntity(id=1,workoutId=9,exerciseId=id,weightKg=kg,reps=8,performedAt=1,e1rm=0.0,rir=2)

    @Test fun matchTheLibrary() {
        for (day in DayType.rotation) for (lift in day.lifts(false,false)) {
            val all = variantsOf(lift.slot)
            assertTrue(lift.title, all.size > 1 && all.first().id == lift.slot)
            for (v in all) {
                val entry = library[v.id]?.jsonObject
                assertNotNull(v.id, entry)
                assertEquals(v.id, entry!!.getValue("perHand").jsonPrimitive.boolean, v.perHand)
            }
        }
    }
    @Test fun everyVersionHasTipsAndAShort() {
        val shorts = java.io.File("src/main/assets/shorts.txt").readLines().associate { it.substringBefore(" ") to it.substringAfter(" ") }
        for (day in DayType.rotation) for (lift in day.lifts(false,false)) for (v in variantsOf(lift.slot)) {
            assertNotNull(v.id, tipFor(v.id))
            assertEquals(v.id, 11, shorts[v.id]?.length)
        }
    }
    @Test fun everyPlannedLiftHasAReason() {
        for (day in DayType.rotation) for (lift in day.lifts(false,false)) assertNotNull(lift.slot, whyFor(lift.slot))
    }
    @Test fun neverCollideWithinADay() {
        for (day in DayType.rotation) {
            val ids = day.lifts(false,false).flatMap { variantsOf(it.slot) }.map { it.id }
            assertEquals(day.name, ids.distinct(), ids)
        }
    }
    @Test fun swapKeepsTheSlotAndUsesItsOwnLoad() {
        val rx = Coach().plan(DayType.A,false,mapOf(BENCH to "Dumbbell_Bench_Press")).first()
        assertEquals("Bench press · Dumbbells", rx.lift.title)
        assertEquals(BENCH, rx.lift.slot)
        assertTrue(rx.each)
        assertEquals(24.0, rx.targets.first().kg, 0.0)
    }
    @Test fun loggedVersionWinsForTheRestOfTheWorkout() {
        val swaps = mapOf(LEG_PRESS to "Barbell_Squat")
        val rx = Coach().plan(DayType.A,false,swaps,listOf(set(LEG_PRESS,100.0)))[2]
        assertEquals(LEG_PRESS, rx.lift.id)
        assertEquals(100.0, rx.targets[1].kg, 0.0)
    }
}
