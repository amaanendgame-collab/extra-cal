package com.extracal.app.alarm

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import com.extracal.app.steps.StepService

/** The phone switches that decide whether the pedometer, water reminders and 12 AM alarm really work. */
object Setup {
    data class Item(val key: String, val title: String, val why: String, val ok: Boolean, val fix: Intent?)

    fun notifications(ctx: Context): Boolean =
        if (Build.VERSION.SDK_INT >= 33) ctx.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        else ctx.getSystemService(NotificationManager::class.java).areNotificationsEnabled()

    fun fullScreen(ctx: Context): Boolean =
        if (Build.VERSION.SDK_INT >= 34) ctx.getSystemService(NotificationManager::class.java).canUseFullScreenIntent() else true

    fun battery(ctx: Context): Boolean =
        ctx.getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(ctx.packageName)

    private fun pkg(ctx: Context) = Uri.parse("package:" + ctx.packageName)

    private fun appDetails(ctx: Context) = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, pkg(ctx))

    @SuppressLint("BatteryLife")
    fun items(ctx: Context): List<Item> = listOf(
        Item("activity", "Physical activity", "Lets the pedometer read your steps", StepService.hasPermission(ctx), appDetails(ctx)),
        Item("notif", "Notifications", "Water reminders and the step counter", notifications(ctx),
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, ctx.packageName)),
        Item("battery", "No battery limits", "Stops Android from killing the pedometer in the background", battery(ctx),
            Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, pkg(ctx))),
        Item("exact", "Exact alarms", "So reminders come on the hour, not late", AlarmScheduler.canExact(ctx),
            if (Build.VERSION.SDK_INT >= 31) Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, pkg(ctx)) else null),
        Item("full", "Full-screen alarm", "So the 12 AM alarm opens over the lock screen", fullScreen(ctx),
            if (Build.VERSION.SDK_INT >= 34) Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, pkg(ctx)) else null)
    )

    fun allOk(ctx: Context) = items(ctx).all { it.ok }
}
