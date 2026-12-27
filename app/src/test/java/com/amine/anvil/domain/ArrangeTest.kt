package com.amine.anvil.domain

import com.amine.anvil.data.db.SetEntity
import org.junit.Assert.*
import org.junit.Test

class ArrangeTest {
    private val plan = Coach().plan(DayType.B, false)
    private fun set(id: String) = SetEntity(id=1,workoutId=1,exerciseId=id,weightKg=40.0,reps=10,performedAt=1,e1rm=0.0)
    private fun slots(note: String?, today: List<SetEntity> = emptyList()) = plan.arrange(note, today).map { it.lift.slot }

    @Test fun skipRemovesAndUnskipRestores() {
        val note = skip("plan,intro", "Hammer_Curls")
        assertFalse("Hammer_Curls" in slots(note))
        assertEquals(plan.size - 1, slots(note).size)
        assertEquals("plan,intro", unskip(note, "Hammer_Curls"))
        assertEquals(plan.map { it.lift.slot }, slots("plan,intro"))
        assertEquals(plan.map { it.lift.slot }, slots(null))
    }
    @Test fun skippingHalfwayKeepsDoneSets() {
        val today = listOf(set(CURL))
        val rx = plan.arrange(skip("plan", CURL), today).first { it.lift.slot == CURL }
        assertEquals(1, rx.lift.sets)
        assertEquals(1, rx.targets.size)
        assertNotEquals(CURL, nextSet(plan.arrange(skip("plan", CURL), today), today)!!.title)
    }
    @Test fun laterGoesToTheEndInOrder() {
        val first = plan[0].lift.slot; val second = plan[1].lift.slot
        val note = putOff(putOff("plan", first), second)
        assertEquals(listOf(first, second), slots(note).takeLast(2))
        assertEquals(listOf(second, first), slots(putOff(note, first)).takeLast(2))
        assertEquals(plan.size, slots(note).size)
    }
    @Test fun flagsSurvive() {
        val note = putOff(skip("plan,short,intro", CURL), HINGE)
        assertTrue(note.contains("short") && note.contains("intro"))
        for (d in DayType.rotation) for (l in d.lifts(false, false)) assertFalse(l.slot, "short" in l.slot || "intro" in l.slot || "," in l.slot)
    }
    @Test fun everythingSkippedLeavesNothing() {
        assertEquals(emptyList<String>(), slots(plan.fold("plan") { n, rx -> skip(n, rx.lift.slot) }))
    }
}
