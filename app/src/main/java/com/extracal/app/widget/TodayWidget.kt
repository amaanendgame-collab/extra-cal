package com.extracal.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.view.View
import android.widget.RemoteViews
import android.widget.Toast
import com.extracal.app.R
import com.extracal.app.data.Calc
import com.extracal.app.data.Fmt
import com.extracal.app.data.Steps
import com.extracal.app.data.Store
import com.extracal.app.data.WorkoutType
import com.extracal.app.ui.MainActivity

/**
 * Home-screen widget: today's steps (or km), water, active time and extra kcal, with buttons for
 * +Water, a live timer for Sports / Walk-Run / Lifting, and +Extra (opens the add screen).
 */
class TodayWidget : AppWidgetProvider() {
    override fun onUpdate(ctx: Context, mgr: AppWidgetManager, ids: IntArray) {
        Widgets.refresh(ctx)
    }

    override fun onReceive(ctx: Context, intent: Intent) {
        super.onReceive(ctx, intent)
        Store.init(ctx)
        Steps.init(ctx)
        when (intent.action) {
            Widgets.A_WATER -> {
                Store.addWater(ctx, 1)
                toast(ctx, "Water logged · ${Store.now.today.water} of ${Store.now.settings.waterGoal}")
            }
            Widgets.A_START -> {
                val type = intent.getStringExtra(Widgets.X_TYPE) ?: WorkoutType.SPORTS
                if (Store.now.timer == null) {
                    Store.startTimer(ctx, type, 1, "")
                    toast(ctx, "${WorkoutType.label(type)} timer started")
                }
            }
            Widgets.A_STOP -> {
                val t = Store.now.timer
                if (t != null) {
                    val min = ((System.currentTimeMillis() - t.startedAt) / 60_000L).toInt().coerceAtLeast(1)
                    Store.addWorkout(ctx, t.type, t.label, min, t.intensity)
                    toast(ctx, "Saved ${WorkoutType.label(t.type)} · ${Fmt.duration(min)}")
                }
            }
            Widgets.A_CANCEL -> Store.cancelTimer(ctx)
            else -> return
        }
        Widgets.refresh(ctx)
    }

    private fun toast(ctx: Context, text: String) {
        try { Toast.makeText(ctx, text, Toast.LENGTH_SHORT).show() } catch (e: Exception) { }
    }
}

object Widgets {
    const val A_WATER = "com.extracal.widget.WATER"
    const val A_START = "com.extracal.widget.START"
    const val A_STOP = "com.extracal.widget.STOP"
    const val A_CANCEL = "com.extracal.widget.CANCEL"
    const val X_TYPE = "type"

    private var lastStepsRefresh = 0L

    /** Called by the pedometer: redraws at most every 30 seconds. */
    fun refreshForSteps(ctx: Context) {
        val now = System.currentTimeMillis()
        if (now - lastStepsRefresh < 30_000L) return
        lastStepsRefresh = now
        refresh(ctx)
    }

    fun refresh(ctx: Context) {
        try {
            val mgr = AppWidgetManager.getInstance(ctx) ?: return
            val ids = mgr.getAppWidgetIds(ComponentName(ctx, TodayWidget::class.java))
            if (ids == null || ids.isEmpty()) return
            mgr.updateAppWidget(ids, build(ctx))
        } catch (e: Exception) { }
    }

    private fun broadcast(ctx: Context, action: String, code: Int, type: String? = null): PendingIntent {
        val i = Intent(ctx, TodayWidget::class.java).setAction(action)
        if (type != null) i.putExtra(X_TYPE, type)
        return PendingIntent.getBroadcast(ctx, code, i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    private fun open(ctx: Context, code: Int, route: String?): PendingIntent {
        val i = Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        if (route != null) i.putExtra(MainActivity.EXTRA_ROUTE, route)
        return PendingIntent.getActivity(ctx, code, i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    fun build(ctx: Context): RemoteViews {
        Store.init(ctx)
        Steps.init(ctx)
        val s = Store.now
        val day = s.today
        val steps = Steps.today()
        val rv = RemoteViews(ctx.packageName, R.layout.widget_today)

        rv.setTextViewText(R.id.w_day, if (s.settings.onboarded) "Day ${s.dayNumber()}" else "Tap to set up")
        if (s.settings.showDistance) {
            rv.setTextViewText(R.id.v_steps, Fmt.km(Calc.km(steps, s.profile.heightCm)))
            rv.setTextViewText(R.id.l_steps, "km")
        } else {
            rv.setTextViewText(R.id.v_steps, if (steps >= 10_000) "${Fmt.one(steps / 1000.0)}k" else Fmt.int(steps))
            rv.setTextViewText(R.id.l_steps, "steps")
        }
        rv.setTextViewText(R.id.v_water, "${day.water}/${s.settings.waterGoal}")
        rv.setTextViewText(R.id.v_active, Fmt.duration(day.activeMinutes).replace(" min", "m"))
        rv.setTextViewText(R.id.v_extra, Fmt.int(day.extraKcal))
        rv.setTextViewText(R.id.l_extra, "of ${s.settings.budget} kcal")
        rv.setTextColor(R.id.v_extra, if (day.extraKcal > s.settings.budget) 0xFFB81B2B.toInt() else 0xFFE23744.toInt())

        rv.setOnClickPendingIntent(R.id.w_header, open(ctx, 700, null))
        rv.setOnClickPendingIntent(R.id.b_extra, open(ctx, 701, "add"))
        rv.setOnClickPendingIntent(R.id.b_water, broadcast(ctx, A_WATER, 702))
        rv.setOnClickPendingIntent(R.id.b_sports, broadcast(ctx, A_START, 703, WorkoutType.SPORTS))
        rv.setOnClickPendingIntent(R.id.b_walk, broadcast(ctx, A_START, 704, WorkoutType.WALKING))
        rv.setOnClickPendingIntent(R.id.b_lift, broadcast(ctx, A_START, 705, WorkoutType.LIFTING))
        rv.setOnClickPendingIntent(R.id.b_stop, broadcast(ctx, A_STOP, 706))
        rv.setOnClickPendingIntent(R.id.b_cancel, broadcast(ctx, A_CANCEL, 707))

        val t = s.timer
        if (t != null) {
            rv.setViewVisibility(R.id.row_buttons, View.GONE)
            rv.setViewVisibility(R.id.row_timer, View.VISIBLE)
            rv.setTextViewText(R.id.t_label, WorkoutType.label(t.type))
            val base = SystemClock.elapsedRealtime() - (System.currentTimeMillis() - t.startedAt)
            rv.setChronometer(R.id.t_chrono, base, null, true)
        } else {
            rv.setViewVisibility(R.id.row_buttons, View.VISIBLE)
            rv.setViewVisibility(R.id.row_timer, View.GONE)
            rv.setChronometer(R.id.t_chrono, SystemClock.elapsedRealtime(), null, false)
        }
        return rv
    }
}
