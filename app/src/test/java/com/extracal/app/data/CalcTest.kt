package com.extracal.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CalcTest {
    @Test fun strideFromHeight() {
        assertEquals(0.7055, Calc.strideMeters(170), 0.0001)
        assertEquals(7.055, Calc.km(10_000, 170), 0.001)
    }

    @Test fun taller_people_cover_more_distance() {
        assertTrue(Calc.km(10_000, 185) > Calc.km(10_000, 160))
    }

    @Test fun stepCalories() {
        assertEquals(40, Calc.stepKcal(1_000, 80.0))
    }

    @Test fun workoutCalories() {
        // Moderate lifting, 45 min, 80 kg: 5.0 MET × 80 × 0.75 h = 300
        assertEquals(300, Calc.workoutKcal(WorkoutType.LIFTING, 1, 45, 80.0))
    }

    @Test fun walkingIsNotCountedTwice() {
        val walk = Workout("a", WorkoutType.WALKING, "", 30, 1, 150, 0L)
        val lift = Workout("b", WorkoutType.LIFTING, "", 45, 1, 300, 0L)
        val day = DayLog("2026-12-08", workouts = listOf(walk, lift))
        // pedometer says 6000 steps = 240 kcal at 80 kg, which beats the 150 logged walk
        assertEquals(240 + 300, Calc.burned(day, 6_000, 80.0))
        // few steps: the logged walk counts instead
        assertEquals(150 + 300, Calc.burned(day, 500, 80.0))
    }

    @Test fun builtInFoodsParse() {
        assertTrue(Foods.all.size > 100)
        assertTrue(Foods.search("samosa").isNotEmpty())
        assertTrue(Foods.all.all { it.food.kcalServing > 0 })
    }
}
