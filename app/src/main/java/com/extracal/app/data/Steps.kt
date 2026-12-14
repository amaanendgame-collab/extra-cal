package com.extracal.app.data

import android.content.Context
import android.content.SharedPreferences
import android.os.SystemClock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.time.LocalDateTime

/**
 * Step storage. Android's step sensor reports a running total since the phone last booted, and keeps counting
 * in hardware even when this app is asleep. Each reading adds (total − previous total) to the current day,
 * so a gap in readings loses nothing; it is caught up on the next reading.
 */
object Steps {
    private const val PREFS = "extracal_steps"
    private var prefs: SharedPreferences? = null

    /** Bumped on every change so the UI can redraw. */
    private val _tick = MutableStateFlow(0L)
    val tick: StateFlow<Long> get() = _tick

    @Synchronized
    fun init(ctx: Context) {
        if (prefs == null) prefs = ctx.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    }

    private fun bootTime(): Long = System.currentTimeMillis() - SystemClock.elapsedRealtime()

    /** Called with every reading of the step counter. Returns today's steps. */
    @Synchronized
    fun onSensor(ctx: Context, total: Float): Int {
        init(ctx)
        val p = prefs!!
        val last = p.getFloat("last", -1f)
        val lastBoot = p.getLong("boot", 0L)
        val boot = bootTime()
        val rebooted = lastBoot != 0L && kotlin.math.abs(boot - lastBoot) > 120_000L
        val delta = when {
            last < 0f -> 0                          // very first reading: just remember where the counter is
            rebooted || total < last -> total.toInt() // phone restarted: the counter started again from 0
            else -> (total - last).toInt()
        }.coerceIn(0, 60_000)

        val now = LocalDateTime.now()
        val date = Day.today().toString()
        val e = p.edit().putFloat("last", total).putLong("boot", boot)
        if (delta > 0) {
            e.putInt("d_$date", p.getInt("d_$date", 0) + delta)
            val hours = hourly(date).toMutableList()
            hours[now.hour] = hours[now.hour] + delta
            e.putString("h_$date", hours.joinToString(","))
        }
        e.apply()
        if (delta > 0) _tick.value = System.currentTimeMillis()
        return get(date)
    }

    /** Forget all past step counts but keep the sensor position, so counting carries on correctly from now. */
    @Synchronized
    fun clearHistory(ctx: Context) {
        init(ctx)
        val p = prefs!!
        val e = p.edit()
        p.all.keys.filter { it.startsWith("d_") || it.startsWith("h_") }.forEach { e.remove(it) }
        e.commit()
        _tick.value = System.currentTimeMillis()
    }

    fun get(date: String): Int = prefs?.getInt("d_$date", 0) ?: 0
    fun today(): Int = get(Day.today().toString())

    /** Steps by clock hour (index 0..23) for a day. */
    fun hourly(date: String): List<Int> {
        val raw = prefs?.getString("h_$date", null) ?: return List(24) { 0 }
        val parts = raw.split(",").mapNotNull { it.toIntOrNull() }
        return if (parts.size == 24) parts else List(24) { 0 }
    }

    /** Whether the sensor has ever reported (used to tell "0 steps" from "not counting yet"). */
    fun hasReading(): Boolean = (prefs?.getFloat("last", -1f) ?: -1f) >= 0f
}
