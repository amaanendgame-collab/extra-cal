package com.extracal.app.data

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt

/** Your body numbers, asked on first launch. Height sets the stride length used for distance. */
data class Profile(
    val name: String = "",
    val heightCm: Int = 170,
    val startWeight: Double = 80.0,
    val goalWeight: Double = 72.0,
    val startDate: String = Day.today().toString()
)

data class Settings(
    val onboarded: Boolean = false,
    val budget: Int = 500,                    // extra kcal allowed per day
    val stepGoal: Int = 10_000,
    val waterGoal: Int = 6,
    val waterOn: Boolean = true,
    val waterHours: List<Int> = WATER_HOURS,  // which of the 6 reminders are on
    val alarmOn: Boolean = true,              // 12 AM "file today" alarm
    val showDistance: Boolean = false,        // steps ⇄ distance toggle
    val pedometerOn: Boolean = true,
    val theme: String = "system"             // system, light or dark
) {
    companion object {
        /** 12 PM, 3 PM, 6 PM, 9 PM, 12 AM, 3 AM */
        val WATER_HOURS = listOf(12, 15, 18, 21, 0, 3)
    }
}

/**
 * A food you can log in one tap. Every food you scan, pick from search or create yourself is kept here
 * until you delete it.
 */
data class Food(
    val id: String,
    val name: String,
    val brand: String = "",
    val servingLabel: String,      // "1 piece", "30 g", "1 can (300 ml)"
    val servingAmount: Double?,    // grams / ml in one serving, if known
    val unit: String = "g",        // g or ml
    val kcalServing: Double,
    val kcal100: Double? = null,   // per 100 g / ml, if known
    val source: String,            // OFF (Open Food Facts), IND (built-in Indian list), MINE (made by you)
    val barcode: String? = null,
    val uses: Int = 0,
    val lastUsed: Long = 0L
) {
    val sourceLabel: String get() = when (source) {
        "OFF" -> "PACKAGED · OPEN FOOD FACTS"
        "IND" -> "INDIAN · TYPICAL SERVING"
        else -> "MY FOOD"
    }
}

data class Extra(
    val id: String,
    val foodId: String?,
    val name: String,
    val detail: String,
    val kcal: Int,
    val time: Long
)

object WorkoutType {
    const val SPORTS = "Sports"
    const val WALKING = "Walking"
    const val LIFTING = "Lifting"
    val all = listOf(SPORTS, WALKING, LIFTING)
    /** What the app shows for each type (walking also covers running). */
    fun label(type: String): String = if (type == WALKING) "Walk / Run" else type
}

data class Workout(
    val id: String,
    val type: String,
    val label: String,       // e.g. "Badminton" for sports; may be blank
    val minutes: Int,
    val intensity: Int,      // 0 light, 1 moderate, 2 intense
    val kcal: Int,
    val time: Long
)

/** A running live timer for a workout. */
data class TimerState(val type: String, val intensity: Int, val label: String, val startedAt: Long)

data class DayLog(
    val date: String,
    val extras: List<Extra> = emptyList(),
    val workouts: List<Workout> = emptyList(),
    val water: Int = 0,
    val weight: Double? = null,
    val photos: List<String> = emptyList(),   // [front, side] file paths ("" = empty slot)
    val mood: String? = null,
    val note: String = "",
    val filed: Boolean = false,
    val fap: Int? = null                      // NoFap: null = not answered, 0 = no, n = times
) {
    val extraKcal: Int get() = extras.sumOf { it.kcal }
    val activeMinutes: Int get() = workouts.sumOf { it.minutes }
    fun photo(i: Int): String? = photos.getOrNull(i)?.takeIf { it.isNotBlank() }
    val hasPhoto: Boolean get() = photos.any { it.isNotBlank() }
}

data class AppState(
    val profile: Profile = Profile(),
    val settings: Settings = Settings(),
    val foods: List<Food> = emptyList(),
    val days: Map<String, DayLog> = emptyMap(),
    val timer: TimerState? = null
) {
    fun day(date: String) = days[date] ?: DayLog(date)
    val today: DayLog get() = day(Day.today().toString())

    /** Latest weight you entered, else your starting weight. */
    val currentWeight: Double get() =
        days.values.filter { it.weight != null }.maxByOrNull { it.date }?.weight ?: profile.startWeight

    val savedFoods: List<Food> get() = foods.sortedWith(compareByDescending<Food> { it.uses }.thenByDescending { it.lastUsed })

    fun dayNumber(date: LocalDate = Day.today()): Int =
        (ChronoUnit.DAYS.between(LocalDate.parse(profile.startDate), date) + 1).toInt().coerceAtLeast(1)
}

/** The app's day runs 4 AM → 4 AM, so your 12 AM and 3 AM water and late-night snacks count for the day you're still in. */
object Day {
    const val ROLLOVER_HOUR = 4L
    fun today(): LocalDate = LocalDateTime.now().minusHours(ROLLOVER_HOUR).toLocalDate()
    fun of(millis: Long): LocalDate =
        java.time.Instant.ofEpochMilli(millis).atZone(java.time.ZoneId.systemDefault()).toLocalDateTime()
            .minusHours(ROLLOVER_HOUR).toLocalDate()
}

/** All the arithmetic, in one place so it can be unit-tested. */
object Calc {
    /** Walking stride ≈ 41.5% of height. */
    fun strideMeters(heightCm: Int): Double = heightCm * 0.415 / 100.0

    fun km(steps: Int, heightCm: Int): Double = steps * strideMeters(heightCm) / 1000.0

    /** Roughly 0.0005 kcal per step per kg of body weight (≈ 40 kcal per 1,000 steps at 80 kg). */
    fun stepKcal(steps: Int, weightKg: Double): Int = (steps * weightKg * 0.0005).roundToInt()

    /** MET values for light / moderate / intense. */
    fun met(type: String, intensity: Int): Double {
        val i = intensity.coerceIn(0, 2)
        return when (type) {
            WorkoutType.WALKING -> listOf(3.0, 3.8, 5.0)[i]
            WorkoutType.LIFTING -> listOf(3.5, 5.0, 6.0)[i]
            else -> listOf(4.5, 7.0, 9.0)[i]
        }
    }

    fun workoutKcal(type: String, intensity: Int, minutes: Int, weightKg: Double): Int =
        (met(type, intensity) * weightKg * minutes / 60.0).roundToInt()

    /**
     * Calories burned in a day. Walking you logged by hand and the pedometer measure the same walk,
     * so only the larger of the two counts; sports and lifting are added on top.
     */
    fun burned(day: DayLog, steps: Int, weightKg: Double): Int {
        val walk = day.workouts.filter { it.type == WorkoutType.WALKING }.sumOf { it.kcal }
        val other = day.workouts.filter { it.type != WorkoutType.WALKING }.sumOf { it.kcal }
        return maxOf(walk, stepKcal(steps, weightKg)) + other
    }
}
