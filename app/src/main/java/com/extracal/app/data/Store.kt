package com.extracal.app.data

import android.content.Context
import android.content.SharedPreferences
import com.extracal.app.alarm.AlarmScheduler
import com.extracal.app.steps.StepService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID
import kotlin.math.roundToInt

/**
 * Everything (profile, saved foods, daily logs) lives in one JSON blob on the phone.
 * Steps live separately in [Steps] because they change every few seconds. Photos are files.
 */
object Store {
    private const val PREFS = "extracal"
    private const val KEY = "state_v1"
    private var prefs: SharedPreferences? = null
    private val _state = MutableStateFlow(AppState())
    val state: StateFlow<AppState> get() = _state
    val now: AppState get() = _state.value

    @Synchronized
    fun init(ctx: Context) {
        if (prefs != null) return
        val p = ctx.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        prefs = p
        val raw = p.getString(KEY, null)
        _state.value = if (raw == null) AppState() else try { decode(JSONObject(raw)) } catch (e: Exception) { AppState() }
    }

    @Synchronized
    fun update(ctx: Context, change: (AppState) -> AppState) {
        init(ctx)
        _state.value = change(_state.value)
        save()
        sideEffects(ctx)
    }

    fun sideEffects(ctx: Context) {
        val app = ctx.applicationContext
        AlarmScheduler.syncAll(app)
        StepService.ensure(app)
        com.extracal.app.widget.Widgets.refresh(app)
    }

    private fun save() {
        prefs?.edit()?.putString(KEY, encode(_state.value).toString())?.apply()
    }

    private fun newId() = UUID.randomUUID().toString().take(12)

    private fun AppState.withDay(log: DayLog) = copy(days = days + (log.date to log))
    private fun AppState.editDay(date: String, f: (DayLog) -> DayLog) = withDay(f(day(date)))
    private fun todayKey() = Day.today().toString()

    // ---------------- setup ----------------
    fun finishOnboarding(ctx: Context, profile: Profile, budget: Int, stepGoal: Int) = update(ctx) {
        it.copy(profile = profile, settings = it.settings.copy(onboarded = true, budget = budget, stepGoal = stepGoal))
    }

    fun updateSettings(ctx: Context, f: (Settings) -> Settings) = update(ctx) { it.copy(settings = f(it.settings)) }
    fun updateProfile(ctx: Context, f: (Profile) -> Profile) = update(ctx) { it.copy(profile = f(it.profile)) }

    // ---------------- foods ----------------
    /** Adds a food to Saved foods, or refreshes it if it's already there (same id or same barcode). */
    private fun AppState.upsertFood(food: Food): Pair<AppState, Food> {
        val existing = foods.firstOrNull { it.id == food.id || (food.barcode != null && it.barcode == food.barcode) }
        return if (existing == null) copy(foods = foods + food) to food
        else {
            val merged = food.copy(id = existing.id, uses = existing.uses, lastUsed = existing.lastUsed)
            copy(foods = foods.map { if (it.id == existing.id) merged else it }) to merged
        }
    }

    fun saveFood(ctx: Context, food: Food) = update(ctx) { it.upsertFood(food).first }

    fun deleteFood(ctx: Context, id: String) = update(ctx) { s -> s.copy(foods = s.foods.filter { it.id != id }) }

    fun isSaved(food: Food): Boolean = now.foods.any { it.id == food.id || (food.barcode != null && it.barcode == food.barcode) }

    /** Logs an extra and keeps the food in Saved foods for next time. */
    fun logExtra(ctx: Context, food: Food, servings: Double) = update(ctx) { s0 ->
        val (s, saved) = s0.upsertFood(food)
        val used = saved.copy(uses = saved.uses + 1, lastUsed = System.currentTimeMillis())
        val s2 = s.copy(foods = s.foods.map { if (it.id == used.id) used else it })
        val kcal = (food.kcalServing * servings).roundToInt()
        val qty = if (servings == 1.0) food.servingLabel else "${Fmt.num(servings)} × ${food.servingLabel}"
        val extra = Extra(newId(), used.id, food.name, qty, kcal, System.currentTimeMillis())
        s2.editDay(todayKey()) { it.copy(extras = it.extras + extra) }
    }

    fun removeExtra(ctx: Context, date: String, id: String) = update(ctx) { s ->
        s.editDay(date) { d -> d.copy(extras = d.extras.filter { it.id != id }) }
    }

    // ---------------- water ----------------
    fun addWater(ctx: Context, delta: Int, date: String = todayKey()) = update(ctx) { s ->
        s.editDay(date) { it.copy(water = (it.water + delta).coerceIn(0, 30)) }
    }

    // ---------------- workouts ----------------
    fun addWorkout(ctx: Context, type: String, label: String, minutes: Int, intensity: Int) = update(ctx) { s ->
        val kcal = Calc.workoutKcal(type, intensity, minutes, s.currentWeight)
        val w = Workout(newId(), type, label.trim(), minutes, intensity, kcal, System.currentTimeMillis())
        s.editDay(todayKey()) { it.copy(workouts = it.workouts + w) }.copy(timer = null)
    }

    /** Widget "+10 min" buttons: adds to one running total per activity for today (negative minutes undo). */
    fun addQuickMinutes(ctx: Context, type: String, minutes: Int) = update(ctx) { s ->
        val d = s.today
        val w = s.currentWeight
        val now = System.currentTimeMillis()
        val existing = d.workouts.firstOrNull { it.id.startsWith("q_") && it.type == type }
        val list = if (existing != null) {
            d.workouts.map {
                if (it.id != existing.id) it
                else { val m = (it.minutes + minutes).coerceAtLeast(0); it.copy(minutes = m, kcal = Calc.workoutKcal(type, it.intensity, m, w), time = now) }
            }.filter { it.minutes > 0 }
        } else if (minutes > 0) d.workouts + Workout("q_" + newId(), type, "", minutes, 1, Calc.workoutKcal(type, 1, minutes, w), now)
        else d.workouts
        s.withDay(d.copy(workouts = list))
    }

    fun removeWorkout(ctx: Context, date: String, id: String) = update(ctx) { s ->
        s.editDay(date) { d -> d.copy(workouts = d.workouts.filter { it.id != id }) }
    }

    fun startTimer(ctx: Context, type: String, intensity: Int, label: String) = update(ctx) {
        it.copy(timer = TimerState(type, intensity, label, System.currentTimeMillis()))
    }

    fun cancelTimer(ctx: Context) = update(ctx) { it.copy(timer = null) }

    // ---------------- journal / check-in ----------------
    fun setFap(ctx: Context, date: String, times: Int?) = update(ctx) { s ->
        s.editDay(date) { it.copy(fap = times?.coerceIn(0, 20)) }
    }

    fun saveCheckin(ctx: Context, date: String, weight: Double?, photos: List<String>, mood: String?, note: String, fap: Int?) = update(ctx) { s ->
        val old = s.day(date)
        // delete photo files that were replaced
        old.photos.filter { it.isNotBlank() && it !in photos }.forEach { File(it).delete() }
        s.withDay(old.copy(weight = weight, photos = photos, mood = mood, note = note.trim(), filed = true, fap = fap))
    }

    // ---------------- reset ----------------
    /** Wipes every log, saved food, photo and setting so tracking starts again from the setup screen. */
    fun resetAll(ctx: Context) {
        synchronized(this) {
            init(ctx)
            prefs?.edit()?.clear()?.commit()
            File(ctx.filesDir, "photos").deleteRecursively()
            Steps.clearHistory(ctx)
            _state.value = AppState()
        }
        sideEffects(ctx)   // cancels reminders and stops the pedometer until setup is done again
    }

    // ---------------- json ----------------
    private fun encode(s: AppState): JSONObject {
        val p = s.profile
        val st = s.settings
        val o = JSONObject()
        o.put("profile", JSONObject().put("name", p.name).put("heightCm", p.heightCm).put("startWeight", p.startWeight)
            .put("goalWeight", p.goalWeight).put("startDate", p.startDate))
        o.put("settings", JSONObject().put("onboarded", st.onboarded).put("budget", st.budget).put("stepGoal", st.stepGoal)
            .put("waterGoal", st.waterGoal).put("waterOn", st.waterOn).put("waterHours", JSONArray(st.waterHours))
            .put("alarmOn", st.alarmOn).put("showDistance", st.showDistance).put("pedometerOn", st.pedometerOn).put("theme", st.theme))
        o.put("foods", JSONArray().apply {
            s.foods.forEach { f ->
                put(JSONObject().put("id", f.id).put("name", f.name).put("brand", f.brand).put("servingLabel", f.servingLabel)
                    .put("servingAmount", f.servingAmount ?: JSONObject.NULL).put("unit", f.unit).put("kcalServing", f.kcalServing)
                    .put("kcal100", f.kcal100 ?: JSONObject.NULL).put("source", f.source).put("barcode", f.barcode ?: JSONObject.NULL)
                    .put("uses", f.uses).put("lastUsed", f.lastUsed))
            }
        })
        o.put("days", JSONArray().apply {
            s.days.values.forEach { d ->
                put(JSONObject().put("date", d.date).put("water", d.water).put("weight", d.weight ?: JSONObject.NULL)
                    .put("photos", JSONArray(d.photos)).put("mood", d.mood ?: JSONObject.NULL).put("note", d.note).put("filed", d.filed)
                    .put("fap", d.fap ?: JSONObject.NULL)
                    .put("extras", JSONArray().apply {
                        d.extras.forEach { e ->
                            put(JSONObject().put("id", e.id).put("foodId", e.foodId ?: JSONObject.NULL).put("name", e.name)
                                .put("detail", e.detail).put("kcal", e.kcal).put("time", e.time))
                        }
                    })
                    .put("workouts", JSONArray().apply {
                        d.workouts.forEach { w ->
                            put(JSONObject().put("id", w.id).put("type", w.type).put("label", w.label).put("minutes", w.minutes)
                                .put("intensity", w.intensity).put("kcal", w.kcal).put("time", w.time))
                        }
                    }))
            }
        })
        s.timer?.let { t ->
            o.put("timer", JSONObject().put("type", t.type).put("intensity", t.intensity).put("label", t.label).put("startedAt", t.startedAt))
        }
        return o
    }

    private fun JSONObject.str(k: String, def: String = ""): String = if (has(k) && !isNull(k)) getString(k) else def
    private fun JSONObject.strOrNull(k: String): String? = if (has(k) && !isNull(k)) getString(k) else null
    private fun JSONObject.dblOrNull(k: String): Double? = if (has(k) && !isNull(k)) getDouble(k) else null
    private fun <T> JSONArray?.map(f: (JSONObject) -> T): List<T> =
        if (this == null) emptyList() else (0 until length()).map { f(getJSONObject(it)) }
    private fun JSONArray?.strings(): List<String> =
        if (this == null) emptyList() else (0 until length()).map { getString(it) }
    private fun JSONArray?.ints(): List<Int> =
        if (this == null) emptyList() else (0 until length()).map { getInt(it) }

    private fun decode(o: JSONObject): AppState {
        val p = o.optJSONObject("profile") ?: JSONObject()
        val dp = Profile()
        val profile = Profile(
            name = p.str("name"),
            heightCm = p.optInt("heightCm", dp.heightCm),
            startWeight = p.optDouble("startWeight", dp.startWeight),
            goalWeight = p.optDouble("goalWeight", dp.goalWeight),
            startDate = p.str("startDate", dp.startDate)
        )
        val st = o.optJSONObject("settings") ?: JSONObject()
        val ds = Settings()
        val settings = Settings(
            onboarded = st.optBoolean("onboarded", false),
            budget = st.optInt("budget", ds.budget),
            stepGoal = st.optInt("stepGoal", ds.stepGoal),
            waterGoal = st.optInt("waterGoal", ds.waterGoal),
            waterOn = st.optBoolean("waterOn", true),
            waterHours = if (st.has("waterHours")) st.optJSONArray("waterHours").ints() else ds.waterHours,
            alarmOn = st.optBoolean("alarmOn", true),
            showDistance = st.optBoolean("showDistance", false),
            pedometerOn = st.optBoolean("pedometerOn", true),
            theme = st.str("theme", "system")
        )
        val foods = o.optJSONArray("foods").map { f ->
            Food(
                id = f.str("id"), name = f.str("name"), brand = f.str("brand"), servingLabel = f.str("servingLabel", "1 serving"),
                servingAmount = f.dblOrNull("servingAmount"), unit = f.str("unit", "g"), kcalServing = f.optDouble("kcalServing", 0.0),
                kcal100 = f.dblOrNull("kcal100"), source = f.str("source", "MINE"), barcode = f.strOrNull("barcode"),
                uses = f.optInt("uses", 0), lastUsed = f.optLong("lastUsed", 0L)
            )
        }
        val days = o.optJSONArray("days").map { d ->
            DayLog(
                date = d.str("date"),
                water = d.optInt("water", 0),
                weight = d.dblOrNull("weight"),
                photos = d.optJSONArray("photos").strings(),
                mood = d.strOrNull("mood"),
                note = d.str("note"),
                filed = d.optBoolean("filed", false),
                fap = if (d.has("fap") && !d.isNull("fap")) d.getInt("fap") else null,
                extras = d.optJSONArray("extras").map { e ->
                    Extra(e.str("id"), e.strOrNull("foodId"), e.str("name"), e.str("detail"), e.optInt("kcal", 0), e.optLong("time", 0L))
                },
                workouts = d.optJSONArray("workouts").map { w ->
                    Workout(w.str("id"), w.str("type", WorkoutType.SPORTS), w.str("label"), w.optInt("minutes", 0),
                        w.optInt("intensity", 1), w.optInt("kcal", 0), w.optLong("time", 0L))
                }
            )
        }.associateBy { it.date }
        val timer = o.optJSONObject("timer")?.let {
            TimerState(it.str("type", WorkoutType.SPORTS), it.optInt("intensity", 1), it.str("label"), it.optLong("startedAt", System.currentTimeMillis()))
        }
        return AppState(profile, settings, foods, days, timer)
    }
}
