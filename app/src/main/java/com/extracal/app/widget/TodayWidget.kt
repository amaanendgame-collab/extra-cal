package com.extracal.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import android.widget.Toast
import com.extracal.app.R
import com.extracal.app.data.Calc
import com.extracal.app.data.Day
import com.extracal.app.data.Fmt
import com.extracal.app.data.Steps
import com.extracal.app.data.Store
import com.extracal.app.data.WorkoutType
import com.extracal.app.ui.MainActivity

/**
 * Home-screen widget (4×3): today's steps or km, water, active time and extra kcal with progress bars;
 * +10 min buttons for Sports / Walk-Run / Lifting; + Water, + Extra (opens the add screen) and Undo (steps back through today's taps).
 * Light/dark follows the phone's setting through the values-night colours.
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
                Widgets.push(ctx, "water")
                toast(ctx, "Water · ${Store.now.today.water} of ${Store.now.settings.waterGoal}")
            }
            Widgets.A_ADD10 -> {
                val type = intent.getStringExtra(Widgets.X_TYPE) ?: WorkoutType.SPORTS
                Store.addQuickMinutes(ctx, type, 10)
                Widgets.push(ctx, "min:$type")
                val total = Store.now.today.workouts.filter { it.type == type }.sumOf { it.minutes }
                toast(ctx, "+10 min ${WorkoutType.label(type)} · ${Fmt.duration(total)} today")
            }
            Widgets.A_UNDO -> {
                // Steps back one widget tap per press, as many times as you like (today's taps only).
                val last = Widgets.pop(ctx)
                when {
                    last == "water" -> {
                        Store.addWater(ctx, -1)
                        toast(ctx, "Undid water · ${Store.now.today.water} of ${Store.now.settings.waterGoal}")
                    }
                    last != null && last.startsWith("min:") -> {
                        val type = last.removePrefix("min:")
                        Store.addQuickMinutes(ctx, type, -10)
                        toast(ctx, "Removed 10 min ${WorkoutType.label(type)}")
                    }
                    else -> toast(ctx, "Nothing left to undo today")
                }
            }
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
    const val A_ADD10 = "com.extracal.widget.ADD10"
    const val A_UNDO = "com.extracal.widget.UNDO"
    const val X_TYPE = "type"

    private var lastStepsRefresh = 0L

    /** Today's widget taps, newest last, so Undo can walk back through all of them. */
    private fun prefs(ctx: Context) = ctx.getSharedPreferences("extracal_widget", Context.MODE_PRIVATE)

    private fun stack(ctx: Context): MutableList<String> {
        val p = prefs(ctx)
        if (p.getString("stack_day", null) != Day.today().toString()) return mutableListOf()
        return p.getString("stack", "")!!.split(";").filter { it.isNotBlank() }.toMutableList()
    }

    private fun save(ctx: Context, list: List<String>) {
        prefs(ctx).edit().putString("stack_day", Day.today().toString()).putString("stack", list.takeLast(200).joinToString(";")).apply()
    }

    fun push(ctx: Context, action: String) = save(ctx, stack(ctx).also { it.add(action) })

    fun pop(ctx: Context): String? {
        val list = stack(ctx)
        val last = list.removeLastOrNull()
        save(ctx, list)
        return last
    }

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

    private fun open(ctx: Context, code: Int, route: String?, tab: String? = null): PendingIntent {
        val i = Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        if (route != null) i.putExtra(MainActivity.EXTRA_ROUTE, route)
        if (tab != null) i.putExtra(MainActivity.EXTRA_TAB, tab)
        return PendingIntent.getActivity(ctx, code, i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    private fun pct(v: Int, goal: Int) = if (goal <= 0) 0 else (v * 100 / goal).coerceIn(0, 100)

    fun build(ctx: Context): RemoteViews {
        Store.init(ctx)
        Steps.init(ctx)
        val s = Store.now
        val day = s.today
        val steps = Steps.today()
        val rv = RemoteViews(ctx.packageName, R.layout.widget_today)

        rv.setTextViewText(R.id.w_day,
            if (s.settings.onboarded) "${Fmt.dayFull(Day.today())} · Day ${s.dayNumber()}" else "Tap to set up Extra Cal")

        // status pill
        val over = day.extraKcal > s.settings.budget
        val (statusText, statusBg, statusColor) = when {
            over -> Triple("${Fmt.int(day.extraKcal - s.settings.budget)} over", R.drawable.w_tile_red, R.color.w_red)
            steps >= s.settings.stepGoal -> Triple("Step goal ✓", R.drawable.w_tile_green, R.color.w_green)
            else -> Triple("${Fmt.int(s.settings.budget - day.extraKcal)} kcal left", R.drawable.w_tile_green, R.color.w_green)
        }
        rv.setTextViewText(R.id.w_status, statusText)
        rv.setInt(R.id.w_status, "setBackgroundResource", statusBg)
        rv.setTextColor(R.id.w_status, ctx.getColor(statusColor))

        // tiles
        if (s.settings.showDistance) {
            rv.setTextViewText(R.id.l_steps, "KM")
            rv.setTextViewText(R.id.v_steps, Fmt.km(Calc.km(steps, s.profile.heightCm)))
        } else {
            rv.setTextViewText(R.id.l_steps, "STEPS")
            rv.setTextViewText(R.id.v_steps, if (steps >= 10_000) "${Fmt.one(steps / 1000.0)}k" else Fmt.int(steps))
        }
        rv.setProgressBar(R.id.p_steps, 100, pct(steps, s.settings.stepGoal), false)
        rv.setTextViewText(R.id.v_water, "${day.water}/${s.settings.waterGoal}")
        rv.setProgressBar(R.id.p_water, 100, pct(day.water, s.settings.waterGoal), false)
        rv.setTextViewText(R.id.v_active, Fmt.duration(day.activeMinutes).replace(" min", "m"))
        rv.setProgressBar(R.id.p_active, 100, pct(day.activeMinutes, 60), false)
        rv.setTextViewText(R.id.v_extra, Fmt.int(day.extraKcal))
        rv.setTextViewText(R.id.l_extra, "EXTRA / ${s.settings.budget}")
        rv.setProgressBar(R.id.p_extra, 100, pct(day.extraKcal, s.settings.budget), false)

        // +10 min buttons show today's total for each activity
        fun mins(t: String) = day.workouts.filter { it.type == t }.sumOf { it.minutes }
        rv.setTextViewText(R.id.n_sports, "Sports · ${Fmt.duration(mins(WorkoutType.SPORTS)).replace(" min", "m")}")
        rv.setTextViewText(R.id.n_walk, "Walk/Run · ${Fmt.duration(mins(WorkoutType.WALKING)).replace(" min", "m")}")
        rv.setTextViewText(R.id.n_lift, "Lifting · ${Fmt.duration(mins(WorkoutType.LIFTING)).replace(" min", "m")}")

        rv.setOnClickPendingIntent(R.id.w_header, open(ctx, 700, null, "today"))
        rv.setOnClickPendingIntent(R.id.tile_steps, open(ctx, 708, null, "activity"))
        rv.setOnClickPendingIntent(R.id.tile_active, open(ctx, 709, null, "activity"))
        rv.setOnClickPendingIntent(R.id.tile_water, broadcast(ctx, A_WATER, 710))
        rv.setOnClickPendingIntent(R.id.tile_extra, open(ctx, 711, "add"))
        rv.setOnClickPendingIntent(R.id.b_extra, open(ctx, 701, "add"))
        rv.setOnClickPendingIntent(R.id.b_water, broadcast(ctx, A_WATER, 702))
        rv.setOnClickPendingIntent(R.id.b_undo, broadcast(ctx, A_UNDO, 713))
        rv.setOnClickPendingIntent(R.id.b_sports, broadcast(ctx, A_ADD10, 703, WorkoutType.SPORTS))
        rv.setOnClickPendingIntent(R.id.b_walk, broadcast(ctx, A_ADD10, 704, WorkoutType.WALKING))
        rv.setOnClickPendingIntent(R.id.b_lift, broadcast(ctx, A_ADD10, 705, WorkoutType.LIFTING))
        return rv
    }
}
