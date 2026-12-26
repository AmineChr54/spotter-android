package com.amine.anvil.domain

import org.junit.Assert.*
import org.junit.Test

class FoodTest {
    private fun food(label: String) = foods.first { it.label == label }

    @Test fun estimatesAndSums() {
        assertEquals("about 160 kcal  ·  28 g protein", foodEstimate(listOf(food("Skyr, plain") to 250.0)))
        assertEquals("about 530 kcal  ·  42 g protein",
            foodEstimate(listOf(food("Rice, cooked") to 280.0, food("Chicken breast, raw") to 150.0)))
        assertEquals("about 0 kcal  ·  0 g protein", foodEstimate(emptyList()))
    }

    @Test fun roundsTheSumNotTheItems() {
        // 4 kcal each would round to zero on its own.
        assertEquals("about 40 kcal  ·  0 g protein", foodEstimate(List(10) { food("Oil") to .45 }))
    }

    @Test fun readsGrams() {
        assertEquals(62.5, parseGrams("62,5")!!, 0.0)
        assertEquals(150.0, parseGrams(" 150 ")!!, 0.0)
        listOf("", "0", "-5", "abc", "9000", "NaN").forEach { assertNull(it, parseGrams(it)) }
    }

    @Test fun tableIsPlausible() {
        assertEquals(foods.size, foods.map { it.label }.toSet().size)
        foods.forEach { assertTrue(it.label, it.kcal in 1.0..900.0 && it.protein * 4 <= it.kcal && it.portion > 0) }
    }
}
