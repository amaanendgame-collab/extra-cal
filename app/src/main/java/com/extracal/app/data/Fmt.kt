package com.extracal.app.data

import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

object Fmt {
    private val nf = NumberFormat.getIntegerInstance(Locale("en", "IN"))
    private val time = DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH)
    private val dayFull = DateTimeFormatter.ofPattern("EEE, d MMM", Locale.ENGLISH)
    private val dayShort = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH)
    private val weekday = DateTimeFormatter.ofPattern("EEEE", Locale.ENGLISH)
    private val wk3 = DateTimeFormatter.ofPattern("EEE", Locale.ENGLISH)
    private val monthUp = DateTimeFormatter.ofPattern("MMM", Locale.ENGLISH)

    fun int(n: Int): String = nf.format(n)

    /** 1.0 → "1", 1.5 → "1.5" */
    fun num(d: Double): String = if (d == d.roundToInt().toDouble()) d.roundToInt().toString() else String.format(Locale.US, "%.1f", d)

    fun one(d: Double): String = String.format(Locale.US, "%.1f", d)
    fun km(d: Double): String = String.format(Locale.US, if (d < 10) "%.2f" else "%.1f", d)

    /** "+0.3" / "–0.2" */
    fun signed(d: Double): String = (if (d > 0) "+" else if (d < 0) "–" else "±") + one(abs(d))

    fun time(millis: Long): String = time.format(Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault())).lowercase()
        .replace("am", "AM").replace("pm", "PM")

    fun dayFull(d: LocalDate): String = dayFull.format(d)
    fun dayShort(d: LocalDate): String = dayShort.format(d)
    fun weekday(d: LocalDate): String = weekday.format(d)
    fun wk(d: LocalDate): String = wk3.format(d)
    fun monthUp(d: LocalDate): String = monthUp.format(d).uppercase()

    fun hourLabel(h: Int): String = when {
        h == 0 -> "12:00 AM"
        h < 12 -> "$h:00 AM"
        h == 12 -> "12:00 PM"
        else -> "${h - 12}:00 PM"
    }

    fun duration(minutes: Int): String = when {
        minutes < 60 -> "$minutes min"
        minutes % 60 == 0 -> "${minutes / 60} h"
        else -> "${minutes / 60}h ${minutes % 60}m"
    }

    fun clock(ms: Long): String {
        val s = (ms / 1000).coerceAtLeast(0)
        return if (s >= 3600) String.format(Locale.US, "%d:%02d:%02d", s / 3600, (s % 3600) / 60, s % 60)
        else String.format(Locale.US, "%02d:%02d", s / 60, s % 60)
    }
}
