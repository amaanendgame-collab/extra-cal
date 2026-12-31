package com.extracal.app.steps

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.extracal.app.R
import com.extracal.app.data.Calc
import com.extracal.app.data.Fmt
import com.extracal.app.data.Steps
import com.extracal.app.data.Store
import com.extracal.app.ui.MainActivity

/**
 * Always-on pedometer. Runs as a foreground service (the small "steps" notification keeps Android from
 * killing it), listens to the phone's hardware step counter, and is restarted at boot, after app updates
 * and every 15 minutes by a keep-alive alarm if Android ever stops it.
 */
class StepService : Service(), SensorEventListener {
    private var sm: SensorManager? = null
    private var lastNotify = 0L

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        Store.init(this)
        Steps.init(this)
        channels(this)
        goForeground(Steps.today())
        val manager = getSystemService(SensorManager::class.java)
        val sensor = manager?.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)
        if (manager == null || sensor == null) {
            noSensor = true
            stopSelf()
            return
        }
        sm = manager
        // Non-wake-up sensor: readings are batched while the screen is off and arrive with the right total later.
        manager.registerListener(this, sensor, SensorManager.SENSOR_DELAY_NORMAL)
        running = true
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        goForeground(Steps.today())
        if (intent?.action == ACTION_FLUSH) {
            try { sm?.flush(this) } catch (e: Exception) { }
        }
        return START_STICKY
    }

    private fun goForeground(steps: Int) {
        val type = if (Build.VERSION.SDK_INT >= 34) ServiceInfo.FOREGROUND_SERVICE_TYPE_HEALTH else 0
        try {
            ServiceCompat.startForeground(this, NOTIF_ID, notification(this, steps), type)
        } catch (e: Exception) {
            // Missing permission or background start refused: nothing we can do from here.
            stopSelf()
        }
    }

    override fun onSensorChanged(event: SensorEvent) {
        if (event.sensor.type != Sensor.TYPE_STEP_COUNTER) return
        val steps = Steps.onSensor(this, event.values[0])
        com.extracal.app.widget.Widgets.refreshForSteps(this)
        val now = System.currentTimeMillis()
        if (now - lastNotify > 4_000) {
            lastNotify = now
            try {
                getSystemService(NotificationManager::class.java).notify(NOTIF_ID, notification(this, steps))
            } catch (e: Exception) { }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    override fun onDestroy() {
        running = false
        try { sm?.unregisterListener(this) } catch (e: Exception) { }
        super.onDestroy()
    }

    companion object {
        const val CHANNEL = "steps"
        const val NOTIF_ID = 41
        const val ACTION_FLUSH = "com.extracal.FLUSH_STEPS"
        @Volatile var running = false
        @Volatile var noSensor = false

        fun channels(ctx: Context) {
            ctx.getSystemService(NotificationManager::class.java).createNotificationChannel(
                NotificationChannel(CHANNEL, "Step counter", NotificationManager.IMPORTANCE_LOW).apply {
                    description = "Keeps the pedometer running in the background"
                    setShowBadge(false)
                }
            )
        }

        fun hasPermission(ctx: Context): Boolean =
            Build.VERSION.SDK_INT < 29 ||
                ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACTIVITY_RECOGNITION) == PackageManager.PERMISSION_GRANTED

        fun hasSensor(ctx: Context): Boolean =
            ctx.getSystemService(SensorManager::class.java)?.getDefaultSensor(Sensor.TYPE_STEP_COUNTER) != null

        /** Starts the pedometer if it's switched on and allowed, stops it otherwise. Safe to call any time. */
        fun ensure(ctx: Context, flush: Boolean = false) {
            Store.init(ctx)
            val want = Store.now.settings.onboarded && Store.now.settings.pedometerOn && hasPermission(ctx) && hasSensor(ctx)
            val i = Intent(ctx, StepService::class.java)
            if (want) {
                if (running && !flush) return
                if (flush) i.action = ACTION_FLUSH
                try { ContextCompat.startForegroundService(ctx, i) } catch (e: Exception) { }
            } else if (running) {
                try { ctx.stopService(i) } catch (e: Exception) { }
            }
        }

        fun notification(ctx: Context, steps: Int): Notification {
            val s = Store.now
            val km = Calc.km(steps, s.profile.heightCm)
            val title = if (s.settings.showDistance) "${Fmt.km(km)} km today" else "${Fmt.int(steps)} steps today"
            val text = if (s.settings.showDistance) "${Fmt.int(steps)} steps · goal ${Fmt.int(s.settings.stepGoal)}"
                else "${Fmt.km(km)} km · goal ${Fmt.int(s.settings.stepGoal)} steps"
            val open = PendingIntent.getActivity(ctx, 41,
                Intent(ctx, MainActivity::class.java).putExtra(MainActivity.EXTRA_TAB, "activity")
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            return NotificationCompat.Builder(ctx, CHANNEL)
                .setSmallIcon(R.drawable.ic_flame)
                .setColor(0xFFE23744.toInt())
                .setContentTitle(title)
                .setContentText(text)
                .setProgress(s.settings.stepGoal.coerceAtLeast(1), steps.coerceAtMost(s.settings.stepGoal), false)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setSilent(true)
                .setShowWhen(false)
                .setCategory(NotificationCompat.CATEGORY_STATUS)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
                .setContentIntent(open)
                .build()
        }
    }
}
