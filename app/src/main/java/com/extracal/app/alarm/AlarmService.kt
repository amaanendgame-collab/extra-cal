package com.extracal.app.alarm

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.extracal.app.R
import com.extracal.app.ui.AlarmActivity

/** Rings the 12 AM alarm on a loop and shows the full-screen page. Stops on its own after 5 minutes. */
class AlarmService : Service() {
    private var player: MediaPlayer? = null
    private var vibrator: Vibrator? = null
    private val handler = Handler(Looper.getMainLooper())

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopEverything()
            return START_NOT_STICKY
        }
        val date = intent?.getStringExtra(AlarmScheduler.EXTRA_DATE)
        val test = intent?.getBooleanExtra(AlarmScheduler.EXTRA_TEST, false) ?: false
        try {
            ServiceCompat.startForeground(this, NOTIF_ID, buildNotification(this, date, test),
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK else 0)
        } catch (e: Exception) {
            getSystemService(NotificationManager::class.java).notify(NOTIF_ID, buildNotification(this, date, test))
            stopSelf()
            return START_NOT_STICKY
        }
        startSound()
        handler.removeCallbacksAndMessages(null)
        handler.postDelayed({ stopEverything() }, 5 * 60_000L)
        return START_NOT_STICKY
    }

    private fun startSound() {
        stopSound()
        val uri = RingtoneManager.getActualDefaultRingtoneUri(this, RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
        try {
            player = MediaPlayer().apply {
                setAudioAttributes(AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
                if (uri != null) setDataSource(this@AlarmService, uri)
                isLooping = true
                prepare()
                start()
            }
        } catch (e: Exception) {
            player = null
        }
        try {
            vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S)
                getSystemService(VibratorManager::class.java).defaultVibrator
            else getSystemService(Vibrator::class.java)
            vibrator?.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 600, 400, 600, 1200), 0))
        } catch (e: Exception) { }
    }

    private fun stopSound() {
        try { player?.stop() } catch (e: Exception) { }
        player?.release()
        player = null
        vibrator?.cancel()
    }

    private fun stopEverything() {
        handler.removeCallbacksAndMessages(null)
        stopSound()
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        stopSound()
        super.onDestroy()
    }

    companion object {
        const val CHANNEL = "alarm"
        const val NOTIF_ID = 77
        private const val ACTION_STOP = "com.extracal.STOP_ALARM"

        fun channel(ctx: Context) {
            ctx.getSystemService(NotificationManager::class.java).createNotificationChannel(
                NotificationChannel(CHANNEL, "12 AM alarm", NotificationManager.IMPORTANCE_HIGH).apply {
                    description = "The midnight alarm to file today's results"
                    setSound(null, null)   // the service plays the sound itself, on a loop
                    enableVibration(false)
                    lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                }
            )
        }

        fun start(ctx: Context, date: String, test: Boolean) {
            val i = Intent(ctx, AlarmService::class.java)
                .putExtra(AlarmScheduler.EXTRA_DATE, date).putExtra(AlarmScheduler.EXTRA_TEST, test)
            try {
                ContextCompat.startForegroundService(ctx, i)
            } catch (e: Exception) {
                ctx.getSystemService(NotificationManager::class.java).notify(NOTIF_ID, buildNotification(ctx, date, test))
            }
        }

        fun stop(ctx: Context) {
            try { ctx.startService(Intent(ctx, AlarmService::class.java).setAction(ACTION_STOP)) } catch (e: Exception) { }
            ctx.getSystemService(NotificationManager::class.java).cancel(NOTIF_ID)
        }

        fun buildNotification(ctx: Context, date: String?, test: Boolean): Notification {
            channel(ctx)
            val open = Intent(ctx, AlarmActivity::class.java)
                .putExtra(AlarmScheduler.EXTRA_DATE, date).putExtra(AlarmScheduler.EXTRA_TEST, test)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_USER_ACTION)
            val full = PendingIntent.getActivity(ctx, 900, open, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            val stop = PendingIntent.getService(ctx, 901, Intent(ctx, AlarmService::class.java).setAction(ACTION_STOP),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            return NotificationCompat.Builder(ctx, CHANNEL)
                .setSmallIcon(R.drawable.ic_flame)
                .setColor(0xFFE23744.toInt())
                .setContentTitle("Time to file today")
                .setContentText("Add your photo, weight and how the day went")
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setPriority(NotificationCompat.PRIORITY_MAX)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setOngoing(true)
                .setFullScreenIntent(full, true)
                .setContentIntent(full)
                .addAction(0, "Stop", stop)
                .build()
        }
    }
}
