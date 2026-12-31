package com.extracal.app.alarm

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.extracal.app.R
import com.extracal.app.data.Day
import com.extracal.app.data.Settings
import com.extracal.app.data.Store
import com.extracal.app.steps.StepService
import com.extracal.app.ui.MainActivity

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        Store.init(ctx)
        val kind = intent.getStringExtra(AlarmScheduler.EXTRA_KIND) ?: return
        val test = intent.getBooleanExtra(AlarmScheduler.EXTRA_TEST, false)
        val s = Store.now
        when (kind) {
            Kind.WATER -> {
                val hour = intent.getIntExtra(AlarmScheduler.EXTRA_HOUR, 12)
                if (test || (s.settings.waterOn && s.settings.onboarded)) Water.post(ctx, hour)
            }
            Kind.CHECKIN -> {
                val date = intent.getStringExtra(AlarmScheduler.EXTRA_DATE) ?: Day.today().toString()
                if (test || (s.settings.alarmOn && !s.day(date).filed)) AlarmService.start(ctx, date, test)
            }
            Kind.KEEPALIVE -> {
                StepService.ensure(ctx, flush = true)
                com.extracal.app.widget.Widgets.refresh(ctx)   // also rolls the widget over to the new day
            }
        }
        if (!test) AlarmScheduler.syncAll(ctx)
        StepService.ensure(ctx)
    }
}

/** Alarms are wiped when the phone restarts, the clock changes or the app updates; book them again and restart the pedometer. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        Store.init(ctx)
        Store.sideEffects(ctx)
    }
}

/** Buttons on the water notification. */
class WaterReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        Store.init(ctx)
        val hour = intent.getIntExtra(AlarmScheduler.EXTRA_HOUR, 12)
        when (intent.action) {
            Water.ACTION_DRANK -> {
                Store.addWater(ctx, 1)
                Water.confirm(ctx)
            }
            Water.ACTION_SNOOZE -> {
                ctx.getSystemService(NotificationManager::class.java).cancel(Water.NOTIF_ID)
                AlarmScheduler.snoozeWater(ctx, hour)
            }
        }
    }
}

/** The water reminder: a normal notification with an "I drank it" button. Never rings like an alarm. */
object Water {
    const val CHANNEL = "water"
    const val NOTIF_ID = 51
    const val ACTION_DRANK = "com.extracal.WATER_DRANK"
    const val ACTION_SNOOZE = "com.extracal.WATER_SNOOZE"

    fun channel(ctx: Context) {
        ctx.getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(CHANNEL, "Water reminders", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "6 reminders a day to drink a glass of water"
            }
        )
    }

    private fun action(ctx: Context, action: String, hour: Int, code: Int): PendingIntent =
        PendingIntent.getBroadcast(ctx, code, Intent(ctx, WaterReceiver::class.java).setAction(action)
            .putExtra(AlarmScheduler.EXTRA_HOUR, hour), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

    private fun open(ctx: Context): PendingIntent = PendingIntent.getActivity(ctx, 52,
        Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

    fun post(ctx: Context, hour: Int) {
        channel(ctx)
        val s = Store.now
        val goal = s.settings.waterGoal
        val done = s.today.water
        val n = (Settings.WATER_HOURS.indexOf(hour) + 1).takeIf { it > 0 } ?: (done + 1)
        val title = if (done >= goal) "Water goal done today · bonus glass?" else "Water break · glass $n of $goal"
        val text = "${com.extracal.app.data.Fmt.hourLabel(hour).replace(":00", "")} reminder. You've had $done of $goal glasses today."
        val nb = NotificationCompat.Builder(ctx, CHANNEL)
            .setSmallIcon(R.drawable.ic_flame)
            .setColor(0xFF2F80ED.toInt())
            .setContentTitle(title)
            .setContentText(text)
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setContentIntent(open(ctx))
            .addAction(0, "I drank it", action(ctx, ACTION_DRANK, hour, 53))
            .addAction(0, "Snooze 20 min", action(ctx, ACTION_SNOOZE, hour, 54))
        try { ctx.getSystemService(NotificationManager::class.java).notify(NOTIF_ID, nb.build()) } catch (e: Exception) { }
    }

    fun confirm(ctx: Context) {
        channel(ctx)
        val s = Store.now
        val nb = NotificationCompat.Builder(ctx, CHANNEL)
            .setSmallIcon(R.drawable.ic_flame)
            .setColor(0xFF2F80ED.toInt())
            .setContentTitle("Logged · ${s.today.water} of ${s.settings.waterGoal} glasses")
            .setContentText("Nice. See you at the next reminder.")
            .setSilent(true)
            .setAutoCancel(true)
            .setTimeoutAfter(4_000)
            .setContentIntent(open(ctx))
        try { ctx.getSystemService(NotificationManager::class.java).notify(NOTIF_ID, nb.build()) } catch (e: Exception) { }
    }
}
