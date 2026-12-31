package com.extracal.app.data

import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * NoFap tracking. Each day is answered No (0) or Yes (how many times). The goal: at least [GAP] days
 * between one Yes day and the next.
 */
object NoFap {
    const val GAP = 7

    /** One stretch between two Yes days. */
    data class Gap(val from: LocalDate, val to: LocalDate, val days: Int) {
        val kept: Boolean get() = days >= GAP
    }

    fun yesDays(s: AppState, upTo: LocalDate = Day.today()): List<LocalDate> =
        s.days.values.filter { (it.fap ?: 0) > 0 }.map { LocalDate.parse(it.date) }.filter { !it.isAfter(upTo) }.sorted()

    fun last(s: AppState, upTo: LocalDate = Day.today()): LocalDate? = yesDays(s, upTo).lastOrNull()

    private fun start(s: AppState): LocalDate = LocalDate.parse(s.profile.startDate)

    /** Clean days since the last Yes (or since you started, if there's none). */
    fun daysSince(s: AppState, today: LocalDate = Day.today()): Int {
        val from = last(s, today) ?: start(s)
        return ChronoUnit.DAYS.between(from, today).toInt().coerceAtLeast(0)
    }

    /** First day on which a Yes keeps the 7-day gap. */
    fun nextOk(s: AppState, today: LocalDate = Day.today()): LocalDate? = last(s, today)?.plusDays(GAP.toLong())

    fun gaps(s: AppState, upTo: LocalDate = Day.today()): List<Gap> =
        yesDays(s, upTo).zipWithNext { a, b -> Gap(a, b, ChronoUnit.DAYS.between(a, b).toInt()) }

    /** Longest run of days without a Yes. */
    fun longest(s: AppState, today: LocalDate = Day.today()): Int {
        val ys = yesDays(s, today)
        val first = ys.firstOrNull()?.let { ChronoUnit.DAYS.between(start(s), it).toInt() } ?: 0
        val between = gaps(s, today).maxOfOrNull { it.days - 1 } ?: 0
        return maxOf(first, between, daysSince(s, today))
    }

    /** What saying Yes on [date] would mean for the gap rule: days since the previous Yes before that date, or null if none. */
    fun gapBefore(s: AppState, date: LocalDate): Int? =
        yesDays(s, date.minusDays(1)).lastOrNull()?.let { ChronoUnit.DAYS.between(it, date).toInt() }
}
