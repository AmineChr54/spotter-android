package com.amine.anvil.domain

import com.amine.anvil.data.db.*
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset

class MotivationTest {
    private val day = 86_400_000L
    private val now = 400 * day
    private fun set(kg: Double, reps: Int, id: String = BENCH, n: Long = 1, at: Long = now, assisted: Boolean = false) =
        SetEntity(id=n,workoutId=9,exerciseId=id,weightKg=kg,reps=reps,performedAt=at,e1rm=0.0,rir=2,assisted=assisted)

    @Test fun beatingLastTime() {
        assertTrue(set(60.0,6).beats(set(60.0,5)))
        assertFalse(set(60.0,5).beats(set(60.0,5)))
        assertTrue(set(62.5,5).beats(set(60.0,6)))
        assertFalse(set(62.5,3).beats(set(60.0,6)))
        assertTrue(set(0.0,5,PULLUP).beats(set(0.0,9,PULLUP,assisted=true)))
        assertFalse(set(0.0,9,PULLUP,assisted=true).beats(set(0.0,5,PULLUP)))
        assertTrue(set(2.5,6,PULLUP).beats(set(0.0,6,PULLUP)))
        assertFalse(set(2.5,3,PULLUP).beats(set(0.0,8,PULLUP)))
    }

    @Test fun nextSetStaysOnTheLiftThenMovesOn() {
        val plan = Coach().plan(DayType.A,false)
        assertEquals(1,nextSet(plan,emptyList())!!.number)
        val second = nextSet(plan,listOf(set(60.0,5)))!!
        assertEquals("Set 2. 60 kilos, 5 reps.",second.spoken)
        val moved = nextSet(plan,listOf(set(60.0,5),set(60.0,5,n=2)))!!
        assertEquals("Next, Pull-up. Set 1. bodyweight, 5 reps.",moved.spoken)
        val before = java.util.Locale.getDefault()
        try {
            java.util.Locale.setDefault(java.util.Locale.GERMANY)
            assertEquals("Set 2. 67.5 kilos, 5 reps.",NextSet("Bench",Target(67.5,5,2,""),2,false,false).spoken)
        } finally { java.util.Locale.setDefault(before) }
        // Out of order: stay with the leg press that was just started.
        assertEquals("Leg press",nextSet(plan,listOf(set(100.0,8,LEG_PRESS)))!!.title)
        val all = plan.flatMap { rx -> rx.targets.map { set(it.kg,it.reps,rx.lift.id) } }
        assertNull(nextSet(plan,all))
    }

    @Test fun streakIgnoresTheRunningWeek() {
        val monday = LocalDate.of(2026,12,21)
        fun at(vararg offsets: Long) = offsets.map { monday.plusDays(it).atTime(19,0).toInstant(ZoneOffset.UTC).toEpochMilli() }
        fun check(starts: List<Long>, today: Long = 2) = streak(starts,monday.plusDays(today),ZoneOffset.UTC)
        assertEquals(Streak(0,0),check(emptyList()))
        assertEquals(Streak(1,2),check(at(0,-7,-5,-3,-14,-12,-10)))
        assertEquals(Streak(3,2),check(at(0,1,2,-7,-5,-3)))
        assertEquals(Streak(3,1),check(at(0,1,2,-7,-5,-14,-12,-10)))
        assertEquals(Streak(1,1),check(at(6,-1,-2,-3),6))
    }

    @Test fun forecastNeedsARealTrend() {
        fun rising(n: Int, perWeek: Double) = List(n) { (now - (n - 1 - it) * 7 * day) to 70.0 + it * perWeek }
        assertEquals(Forecast.NeedsData(3),forecast(rising(3,1.0),100.0,now))
        val f = forecast(rising(8,1.0),100.0,now) as Forecast.Around
        assertEquals(23 * 7.0,(f.date - now) / day.toDouble(),.5)
        assertEquals(Forecast.NoTrend,forecast(rising(8,0.0),100.0,now))
        assertEquals(Forecast.NoTrend,forecast(rising(8,-1.0),100.0,now))
        assertEquals(Forecast.NoTrend,forecast(rising(8,.05),100.0,now))
        assertEquals(Forecast.Reached,forecast(listOf(now to 101.0),100.0,now))
    }

    @Test fun musclesCountHelpersAsHalf() {
        fun lift(id: String, muscle: String, mechanic: String) = ExerciseEntity(id,id,"","$muscle",mechanic,"",false,2.5,"","")
        val library = listOf(lift(BENCH,"chest","compound"),lift("curl","biceps","isolation")).associateBy { it.id }
        val sets = muscleSets(listOf(set(60.0,5),set(60.0,5),set(10.0,10,"curl"),set(60.0,5,at=now-8*day),
            set(20.0,5).copy(isWarmup=true)),library,now)
        assertEquals(2.0,sets.getValue("chest"),0.0)
        assertEquals(1.0,sets.getValue("triceps"),0.0)
        assertEquals(1.0,sets.getValue("biceps"),0.0)
        assertEquals(mainMuscles,sets.keys.toList())
    }

    @Test fun insightsNeedEnoughDaysAndAGap() {
        fun day(n: Long, energy: Int, meal: String) = CheckinEntity(n,energy,meal,"None","Normal",n)
        val clear = List(4) { day(it.toLong(),5,"2–3 h") } + List(4) { day(10L+it,2,"Under 1 h") }
        assertEquals(listOf("Last meal 2–3 h before: energy 5.0 instead of 2.0"),insights(clear))
        assertTrue(insights(clear.take(7)).isEmpty())
        assertTrue(insights(clear.map { it.copy(energy=3) }).isEmpty())
    }
}
