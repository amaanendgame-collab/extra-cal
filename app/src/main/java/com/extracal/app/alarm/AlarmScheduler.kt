package com.extracal.app.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.extracal.app.data.Day
import com.extracal.app.data.Store
import com.extracal.app.ui.MainActivity
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

object Kind {
    const val WATER = "water"          // water reminder notification (not an alarm)
    const val CHECKIN = "checkin"      // 12:00 AM full-screen alarm: file today's results
    const val KEEPALIVE = "keepalive"  // every 15 min: make sure the pedometer is still running
}

/** Keeps every scheduled reminder in line with the settings. Safe to call any number of times. */
object AlarmScheduler {
    const val EXTRA_KIND = "kind"
    const val EXTRA_HOUR = "hour"
    const val EXTRA_DATE = "date"
    const val EXTRA_TEST = "test"

    private fun pi(ctx: Context, kind: String, code: Int, hour: Int = -1, date: String? = null, test: Boolean = false): PendingIntent {
        val i = Intent(ctx, AlarmReceiver::class.java)
            .setAction("com.extracal.ALARM.$kind.$code")
            .putExtra(EXTRA_KIND, kind).putExtra(EXTRA_HOUR, hour).putExtra(EXTRA_TEST, test)
        if (date != null) i.putExtra(EXTRA_DATE, date)
        return PendingIntent.getBroadcast(ctx, code, i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    private fun am(ctx: Context) = ctx.getSystemService(AlarmManager::class.java)

    fun canExact(ctx: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S || am(ctx).canScheduleExactAlarms()

    private fun millis(dt: LocalDateTime) = dt.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

    /** A real alarm clock: rings on time even in deep sleep. */
    private fun setClock(ctx: Context, at: Long, op: PendingIntent) {
        if (canExact(ctx)) {
            val show = PendingIntent.getActivity(ctx, 1, Intent(ctx, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            am(ctx).setAlarmClock(AlarmManager.AlarmClockInfo(at, show), op)
        } else am(ctx).setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, op)
    }

    /** On time, but quiet (no alarm icon in the status bar). Used for water notifications and keep-alive. */
    private fun setExact(ctx: Context, at: Long, op: PendingIntent) {
        if (canExact(ctx)) am(ctx).setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, op)
        else am(ctx).setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, op)
    }

    /** The next time (after now) that one of the given clock hours comes round. */
    fun nextHour(hours: List<Int>, now: LocalDateTime = LocalDateTime.now()): Pair<Int, LocalDateTime>? {
        if (hours.isEmpty()) return null
        return hours.map { h ->
            var t = LocalDateTime.of(now.toLocalDate(), LocalTime.of(h, 0))
            if (!t.isAfter(now.plusSeconds(5))) t = t.plusDays(1)
            h to t
        }.minByOrNull { it.second }
    }

    fun syncAll(ctx: Context) {
        Store.init(ctx)
        val s = Store.now
        val now = LocalDateTime.now()

        // 1) The next water reminder
        val waterPi = pi(ctx, Kind.WATER, 300)
        val next = if (s.settings.onboarded && s.settings.waterOn) nextHour(s.settings.waterHours, now) else null
        if (next != null) setExact(ctx, millis(next.second), pi(ctx, Kind.WATER, 300, next.first))
        else am(ctx).cancel(waterPi)

        // 2) 12:00 AM alarm to file the day that's ending
        val checkPi = pi(ctx, Kind.CHECKIN, 400)
        if (s.settings.onboarded && s.settings.alarmOn) {
            val midnight = LocalDateTime.of(LocalDate.now().plusDays(1), LocalTime.MIDNIGHT)
            setClock(ctx, millis(midnight), pi(ctx, Kind.CHECKIN, 400, date = LocalDate.now().toString()))
        } else am(ctx).cancel(checkPi)

        // 3) Pedometer keep-alive
        val kaPi = pi(ctx, Kind.KEEPALIVE, 500)
        if (s.settings.onboarded && s.settings.pedometerOn) setExact(ctx, System.currentTimeMillis() + 15 * 60_000L, kaPi)
        else am(ctx).cancel(kaPi)
    }

    fun snoozeWater(ctx: Context, hour: Int, minutes: Int = 20) {
        setExact(ctx, System.currentTimeMillis() + minutes * 60_000L, pi(ctx, Kind.WATER, 310, hour))
    }

    fun snoozeCheckin(ctx: Context, date: String, minutes: Int = 10) {
        setClock(ctx, System.currentTimeMillis() + minutes * 60_000L, pi(ctx, Kind.CHECKIN, 410, date = date))
    }

    /** Settings → test buttons. */
    fun testAlarm(ctx: Context) = setClock(ctx, System.currentTimeMillis() + 5_000L,
        pi(ctx, Kind.CHECKIN, 420, date = Day.today().toString(), test = true))

    fun testWater(ctx: Context) = setExact(ctx, System.currentTimeMillis() + 5_000L, pi(ctx, Kind.WATER, 320, 15, test = true))
}
