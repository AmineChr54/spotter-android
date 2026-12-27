package com.amine.anvil.domain

import com.amine.anvil.data.db.SetEntity
import com.amine.anvil.data.db.WorkoutSummary
import org.junit.Assert.*
import org.junit.Test

class CoachTest {
    private val now = 100L * 86400000
    private fun session(n: Long, day: String) = WorkoutSummary(n,day,now-10000+n,now,1,1,0.0)
    private fun row(n: Long, kg: Double = 60.0, reps: Int = 6, rir: Int? = 2, id: String = BENCH) =
        SetEntity(workoutId=n,exerciseId=id,weightKg=kg,reps=reps,performedAt=n,e1rm=0.0,rir=rir)
    private val history = (1L..6L).map { session(it, "ABC"[(it.toInt()-1)%3].toString()) }
    private val work = history.flatMap { h ->
        List(2) { row(h.id,if(h.dayType == "C") 50.0 else 60.0,id=if(h.dayType=="B") HINGE else BENCH) }
    }
    private fun plan(extra: List<SetEntity> = emptyList(), time: Long = now) =
        Coach(history,work+extra,time).plan(DayType.A,false)

    @Test fun sixthCompletionSwitchesProgramming() {
        val early = Coach(history.take(5),work,now)
        assertTrue(early.intro)
        assertEquals(2,early.plan(DayType.A,false).first().targets.size)
        val rx = plan().first()
        assertEquals(listOf(4,6,6),rx.targets.map { it.reps })
        assertEquals(listOf(62.5,57.5,57.5),rx.targets.map { it.kg })
    }

    @Test fun ignoreEmptyWarmupFreestyleAndUnfinished() {
        val entries = history.take(3) + session(4,"PUSH") + session(5,"C").copy(finishedAt=null)
        val coach = Coach(entries, listOf(row(1),row(3).copy(isWarmup=true),row(4),row(5)),now)
        assertEquals(1,coach.count)
        assertEquals(DayType.B,coach.next)
    }

    @Test fun manualDayDeterminesNext() {
        assertEquals(DayType.C, Coach(history + session(7,"B"),work+row(7),now).next)
        assertEquals(DayType.A, Coach(history,work,now).next)
    }

    @Test fun pausedBenchDoesNotChangeHeavyBench() {
        val paused = Coach(history,work,now).plan(DayType.C,false).first()
        assertEquals(3,paused.targets.size)
        assertEquals(50.0,paused.targets.first().kg,0.0)
        assertEquals(7,paused.targets.first().reps)
    }

    @Test fun pausedBenchFollowsTheHeavyDay() {
        fun paused(coach: Coach) = coach.plan(DayType.C,false).first().targets.first()
        val heavy = List(2) { row(1,80.0,5,2) }
        val weakLegs = List(2) { row(1,60.0,10,2,LEG_PRESS) }
        // 80 x 5 with 2 left is a max of about 99, so 6 paused reps with 3 left are 70. Weak legs change nothing.
        assertEquals(70.0,paused(Coach(listOf(session(1,"A")),heavy+weakLegs,now)).kg,0.0)
        val both = listOf(session(1,"A"),session(3,"C"))
        // An old light paused day catches up, unless it was rated hard.
        assertEquals(70.0,paused(Coach(both,heavy+List(2) { row(3,45.0,8,4) },now)).kg,0.0)
        assertEquals(70.0,paused(Coach(both,heavy+List(2) { row(3,45.0,8,null) },now)).kg,0.0)
        assertEquals(45.0,paused(Coach(both,heavy+List(2) { row(3,45.0,7,2) },now)).kg,0.0)
    }
    @Test fun pressesJudgePresses() {
        fun incline(vararg sets: SetEntity) = incline(Coach(listOf(session(1,"C")),sets.toList(),now)).first().kg
        val bench = row(1,80.0,5,2)
        assertEquals(incline(bench),incline(bench,row(1,40.0,10,2,HACK)),0.0)
    }

    @Test fun overridesDriveBothLighterSets() {
        val coach = Coach(history,work,now)
        val targets = coach.plan(DayType.A,true,current=listOf(row(7,70.0,4))).first().targets
        assertEquals(listOf(65.0,65.0),targets.drop(1).map { it.kg })
        val hard = coach.plan(DayType.A,true,current=listOf(row(7,70.0,3,0))).first().targets
        assertEquals(62.5,hard[1].kg,0.0)
    }

    @Test fun staleLiftsResetLoadAndVolume() {
        val targets = plan(time=now+22L*86400000).first().targets
        assertEquals(2,targets.size)
        assertTrue(targets.first().kg < 60)
        assertEquals(3,targets.first().rir)
    }

    @Test fun repeatedFailureBacksOff() {
        val coach = Coach(history,work.map { it.copy(rir=0) },now)
        val rx = coach.plan(DayType.A,false).first()
        assertEquals(2,rx.targets.size)
        assertTrue(rx.targets.first().kg < 60)
    }

    @Test fun legVolumeRequiresEvidence() {
        fun volume(n: Int) = plan(listOf(1L,4L).flatMap { day ->
            List(n) { row(day,40.0,10,2,LEG_PRESS) }
        }).first { it.lift.id == LEG_PRESS }.targets.size
        assertEquals(listOf(2,3,3),(1..3).map { volume(it) })
    }

    private val incline = "Incline_Dumbbell_Press"
    private fun incline(coach: Coach, today: List<SetEntity> = emptyList()) =
        coach.plan(DayType.A,false,current=today).first { it.lift.id == incline }.targets

    @Test fun easySetRaisesTheNextOne() {
        // 18 kg x 12 with four or more left, planned for 8-12.
        val next = incline(Coach(),listOf(row(7,18.0,12,4,incline)))[1]
        assertEquals(20.0,next.kg,0.0)
        assertEquals(8,next.reps)
        assertEquals(20.0,incline(Coach(history,work,now),listOf(row(7,18.0,12,4,incline)))[1].kg,0.0)
    }
    @Test fun ordinarySetKeepsLoadAndReps() {
        val next = incline(Coach(),listOf(row(7,18.0,10,3,incline)))[1]
        assertEquals(18.0,next.kg,0.0)
        assertEquals(10,next.reps)
        assertEquals(18.0,incline(Coach(),listOf(row(7,18.0,12,null,incline)))[1].kg,0.0)
    }
    @Test fun easyVisitStartsHeavierNextTime() {
        fun nextVisit(vararg sets: SetEntity) = incline(Coach(history.take(1),sets.toList(),now)).first().kg
        assertEquals(20.0,nextVisit(row(1,18.0,12,4,incline),row(1,18.0,12,4,incline)),0.0)
        assertEquals(20.0,nextVisit(row(1,18.0,12,4,incline),row(1,20.0,9,2,incline)),0.0)
        assertEquals(18.0,nextVisit(row(1,18.0,10,2,incline),row(1,18.0,10,2,incline)),0.0)
    }
    @Test fun jumpsStayModestNearTheRightLoad() {
        val next = Coach().plan(DayType.A,false,current=listOf(row(7,130.0,30,4,LEG_PRESS)))[2].targets[1]
        assertEquals(147.5,next.kg,0.0)
    }

    private val raise = "Cable_Seated_Lateral_Raise"
    private fun raises(coach: Coach, vararg today: SetEntity) =
        coach.plan(DayType.A,false,current=today.toList()).first { it.lift.id == raise }.targets
    @Test fun smallLiftsEndCloseToFailure() {
        for (coach in listOf(Coach(),Coach(history,work,now)))
            assertEquals(listOf(false,true),raises(coach).map { it.rir == 1 })
        assertTrue(plan().filterNot { it.lift.isSmall }.all { rx -> rx.targets.all { it.rir >= 2 } })
    }
    @Test fun failureOnASmallLiftIsNotAMiss() {
        val done = Coach(history,work+row(4,5.0,14,2,raise)+row(4,5.0,13,0,raise),now)
        assertEquals(listOf(5.0,5.0),raises(done).map { it.kg })
        assertEquals(14,raises(done)[1].reps)
        assertEquals(5.0,raises(Coach(),row(7,5.0,13,0,raise))[1].kg,0.0)
        // Too few reps still means too heavy.
        assertTrue(raises(Coach(history,work+row(4,7.5,8,0,raise),now)).first().kg < 7.5)
    }
    @Test fun bigLiftsStillBackOffAfterFailure() {
        val hard = Coach(history,work+List(2) { row(4,20.0,9,0,incline) },now)
        assertTrue(incline(hard).first().kg < 20.0)
    }

    private fun legCurl(coach: Coach, vararg today: SetEntity) =
        coach.plan(DayType.B,false,current=today.toList()).first { it.lift.id == CURL }.targets
    @Test fun firstWeightIsRealistic() {
        assertEquals(42.5,legCurl(Coach()).first().kg,0.0)
        // The bench starting weights did not move.
        assertEquals(60.0,Coach().plan(DayType.A,false).first().targets.first().kg,0.0)
        assertEquals(52.5,Coach().plan(DayType.C,false).first().targets.first().kg,0.0)
    }
    @Test fun farTooLightClimbsFast() {
        assertEquals(20.0,legCurl(Coach(),row(7,10.0,10,4,CURL))[1].kg,0.0)
        assertEquals(15.0,legCurl(Coach(),row(7,10.0,10,null,CURL))[1].kg,0.0)
        // Never past what the lifter is expected to manage.
        assertEquals(42.5,legCurl(Coach(),row(7,27.5,15,4,CURL))[1].kg,0.0)
        // A set rated hard is believed, however light it is.
        assertEquals(10.0,legCurl(Coach(),row(7,10.0,10,2,CURL))[1].kg,0.0)
    }
    @Test fun repsLeftOverRaiseTheRepTarget() {
        val next = legCurl(Coach(),row(7,42.5,10,4,CURL))[1]
        assertEquals(42.5,next.kg,0.0)
        assertEquals(11,next.reps)
    }
    @Test fun oldTooLightLogClimbsNextVisit() {
        val coach = Coach(listOf(session(1,"B")),List(2) { row(1,10.0,10,null,CURL) },now)
        assertEquals(15.0,legCurl(coach).first().kg,0.0)
    }
    @Test fun farTooHeavyDropsProperlyAndSticks() {
        assertEquals(32.5,legCurl(Coach(),row(7,42.5,3,0,CURL))[1].kg,0.0)
        val coach = Coach(listOf(session(1,"B")),listOf(row(1,42.5,4,0,CURL),row(1,32.5,11,2,CURL)),now)
        assertEquals(32.5,legCurl(coach).first().kg,0.0)
    }
    @Test fun otherLiftsSetTheScale() {
        fun start(bench: Double) = legCurl(Coach(listOf(session(1,"A")),List(2) { row(1,bench,6,2) },now)).first().kg
        assertTrue(start(40.0) < 42.5)
        assertTrue(start(100.0) > 42.5)
    }

    @Test fun strictPullupsNeverSuggestAssistance() {
        fun pullups(coach: Coach, strict: Boolean, today: List<SetEntity> = emptyList()) =
            coach.plan(DayType.A,false,current=today,strictPullups=strict).first { it.lift.id == PULLUP }.targets
        val failed = Coach(history,work+List(2) { row(4,0.0,6,0,PULLUP) },now)
        val assisted = Coach(history,work+List(2) { row(4,0.0,8,2,PULLUP).copy(assisted=true) },now)
        for (coach in listOf(Coach(),failed,assisted)) {
            assertTrue(pullups(coach,true).none { it.assisted })
            assertTrue(pullups(coach,true,listOf(row(7,0.0,4,0,PULLUP))).none { it.assisted })
        }
        assertTrue(pullups(failed,false).all { it.assisted })
    }

    @Test fun strictBaselineExcludesAssistance() {
        val extra = listOf(row(4,0.0,12,2,PULLUP).copy(assisted=true),row(1,0.0,5,2,PULLUP))
        assertEquals(5,Coach(history,work+extra,now).pullupBest)
        assertTrue(Coach().plan(DayType.B,true).first().each)
    }
}
