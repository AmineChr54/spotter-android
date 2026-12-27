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
    @Test fun everyPictureExists() {
        val assets = java.io.File("src/main/assets")
        fun table(name: String) = assets.resolve(name).readLines().filter { it.isNotBlank() }.associate { it.substringBefore(" ") to it.substringAfter(" ") }
        val moves = table("moves.txt")
        val similar = table("similar.txt")
        for ((id, slug) in moves + similar) assertTrue("$id $slug", assets.resolve("moves/$slug.webp").isFile)
        assertTrue((moves.keys intersect similar.keys).isEmpty())
        val steps = DayType.rotation.flatMap { day -> Cardio.entries.flatMap { day.warmup(it) } }.map { it.pic }
        val drills = listOf("skill_hang", "skill_scap", "skill_transition", "cardio_bike", "cardio_rower", "cardio_elliptical")
        for (id in steps + drills) assertTrue(id, id in moves)
        // Only a few strongman odds and ends may go without.
        val library = Regex("\"id\":\"([^\"]+)\"").findAll(assets.resolve("exercises.json").readText()).map { it.groupValues[1] }.toList()
        assertTrue(library.count { it !in moves && it !in similar } <= 10)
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
