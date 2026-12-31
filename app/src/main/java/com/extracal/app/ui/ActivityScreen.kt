package com.extracal.app.ui

import android.Manifest
import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SportsTennis
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.extracal.app.alarm.Setup
import com.extracal.app.data.AppState
import com.extracal.app.data.Calc
import com.extracal.app.data.Day
import com.extracal.app.data.Fmt
import com.extracal.app.data.Steps
import com.extracal.app.data.Store
import com.extracal.app.data.WorkoutType
import com.extracal.app.steps.StepService
import kotlinx.coroutines.delay

@Composable
fun ActivityScreen(s: AppState, steps: Int) {
    val ctx = LocalContext.current
    var permTick by remember { mutableStateOf(0) }
    val perm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        permTick++
        StepService.ensure(ctx)
    }
    val hasPerm = remember(permTick, s) { StepService.hasPermission(ctx) }
    val hasSensor = remember { StepService.hasSensor(ctx) }
    val dist = s.settings.showDistance
    val h = s.profile.heightCm

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().background(C.Card).padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Activity", style = T.H1)
                Text(Fmt.dayFull(Day.today()), style = T.Small)
            }
            when {
                !hasSensor -> Pill("No step sensor", C.RedTint, C.Red, Icons.Rounded.Warning)
                !hasPerm || !s.settings.pedometerOn -> Pill("Pedometer off · tap", C.RedTint, C.Red, Icons.Rounded.Warning,
                    Modifier.clickable {
                        if (!s.settings.pedometerOn) Store.updateSettings(ctx) { it.copy(pedometerOn = true) }
                        if (Build.VERSION.SDK_INT >= 29 && !hasPerm) perm.launch(Manifest.permission.ACTIVITY_RECOGNITION)
                    })
                else -> Pill("Pedometer on", C.GreenTint, C.Green, Icons.AutoMirrored.Rounded.DirectionsWalk)
            }
        }

        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // ---------- Pedometer ----------
            Card(Modifier.fillMaxWidth(), padding = 20.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Steps today", style = T.H2, modifier = Modifier.weight(1f))
                    Segmented(listOf("Steps", "Distance"), if (dist) 1 else 0, Modifier.width(170.dp), small = true) { i ->
                        Store.updateSettings(ctx) { it.copy(showDistance = i == 1) }
                    }
                }
                Spacer(Modifier.height(16.dp))
                val km = Calc.km(steps, h)
                val goal = s.settings.stepGoal
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Ring(steps / goal.coerceAtLeast(1).toFloat(), C.Green, C.GreenTint, 140.dp, 13.dp) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(if (dist) Fmt.km(km) else Fmt.int(steps), style = T.H1.copy(fontSize = 26.sp))
                            Text(if (dist) "of ${Fmt.km(Calc.km(goal, h))} km" else "of ${Fmt.int(goal)}", style = T.Small)
                        }
                    }
                    Spacer(Modifier.width(20.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        if (dist) StatLine(Icons.AutoMirrored.Rounded.DirectionsWalk, C.Green, C.GreenTint, Fmt.int(steps), "steps")
                        else StatLine(Icons.Rounded.Place, C.Water, C.WaterTint, "${Fmt.km(km)} km", "distance")
                        StatLine(Icons.Rounded.LocalFireDepartment, C.Orange, C.OrangeTint, "${Calc.stepKcal(steps, s.currentWeight)} kcal", "burned walking")
                        StatLine(Icons.Rounded.Straighten, C.Purple, C.PurpleTint, "${(Calc.strideMeters(h) * 100).toInt()} cm", "stride · ${h} cm tall")
                    }
                }
                Spacer(Modifier.height(16.dp))
                HourlyBars(Day.today().toString())
                Spacer(Modifier.height(12.dp))
                val left = goal - steps
                Pill(if (left > 0) "${Fmt.int(left)} steps to today's goal" else "Goal reached! +${Fmt.int(-left)} extra",
                    C.GreenTint, C.Green, Icons.AutoMirrored.Rounded.DirectionsWalk)
                if (!hasPerm || !Setup.battery(ctx)) {
                    Spacer(Modifier.height(10.dp))
                    Text("For steps to count all day with the app closed, allow Physical activity and turn off battery limits in Settings → Phone setup.",
                        style = T.Small.copy(color = C.Red))
                }
            }

            // ---------- Last 7 days ----------
            Card(Modifier.fillMaxWidth()) {
                Text(if (dist) "Distance · last 7 days" else "Steps · last 7 days", style = T.H2)
                Spacer(Modifier.height(12.dp))
                val days = (6 downTo 0).map { Day.today().minusDays(it.toLong()) }
                val values = days.map { d -> if (d == Day.today()) steps else Steps.get(d.toString()) }
                val max = (values.maxOrNull() ?: 0).coerceAtLeast(s.settings.stepGoal)
                Row(Modifier.fillMaxWidth().height(130.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
                    days.forEachIndexed { i, d ->
                        val v = values[i]
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                            Text(if (dist) Fmt.one(Calc.km(v, h)) else if (v >= 1000) "${Fmt.one(v / 1000.0)}k" else "$v",
                                style = T.Tiny.copy(color = C.Text2))
                            Spacer(Modifier.height(3.dp))
                            Box(Modifier.width(24.dp).height((90f * v / max).dp.coerceAtLeast(3.dp))
                                .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                                .background(if (v >= s.settings.stepGoal) C.Green else C.GreenTint))
                            Spacer(Modifier.height(6.dp))
                            Text(if (i == 6) "Today" else Fmt.wk(d), style = T.Tiny.copy(color = if (i == 6) C.Text else C.Text3))
                        }
                    }
                }
            }

            SectionHeader("Log a workout")
            WorkoutLogger(s)

            SectionHeader("Today's workouts")
            val ws = s.today.workouts
            if (ws.isEmpty()) {
                Card(Modifier.fillMaxWidth()) { Text("No workouts logged yet today.", style = T.Small) }
            } else Card(Modifier.fillMaxWidth(), padding = 0.dp) {
                ws.sortedByDescending { it.time }.forEachIndexed { i, w ->
                    if (i > 0) Box(Modifier.padding(horizontal = 16.dp).fillMaxWidth().height(1.dp).background(C.Border))
                    Row(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        val (icon, fg, bg) = typeStyle(w.type)
                        IconCircle(icon, fg, bg, 44.dp, 22.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(if (w.label.isNotBlank()) "${w.label} · ${WorkoutType.label(w.type).lowercase()}" else WorkoutType.label(w.type), style = T.Body)
                            Text("${Fmt.time(w.time)} · ${Fmt.duration(w.minutes)} · ${listOf("light", "moderate", "intense")[w.intensity.coerceIn(0, 2)]}", style = T.Small)
                        }
                        Text("${w.kcal} kcal", style = T.Body.copy(fontWeight = FontWeight.Bold))
                        Box(Modifier.size(36.dp).clip(CircleShape).clickable { Store.removeWorkout(ctx, s.today.date, w.id) }, contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Close, "Remove", tint = C.Text3, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

fun typeStyle(type: String): Triple<ImageVector, Color, Color> = when (type) {
    WorkoutType.WALKING -> Triple(Icons.AutoMirrored.Rounded.DirectionsWalk, C.Green, C.GreenTint)
    WorkoutType.LIFTING -> Triple(Icons.Rounded.FitnessCenter, C.Purple, C.PurpleTint)
    else -> Triple(Icons.Rounded.SportsTennis, C.Orange, C.OrangeTint)
}

@Composable
private fun StatLine(icon: ImageVector, fg: Color, bg: Color, value: String, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconCircle(icon, fg, bg, 34.dp, 17.dp)
        Spacer(Modifier.width(10.dp))
        Column {
            Text(value, style = T.Body)
            Text(label, style = T.Small.copy(fontSize = 11.sp))
        }
    }
}

/** Steps per hour, in the app's day order (4 AM → 3 AM). */
@Composable
private fun HourlyBars(date: String) {
    val tick by Steps.tick.collectAsState()
    val raw = remember(tick, date) { Steps.hourly(date) }
    val order = (4..23) + (0..3)
    val vals = order.map { raw[it] }
    val max = (vals.maxOrNull() ?: 0).coerceAtLeast(200)
    val nowHour = java.time.LocalTime.now().hour
    Row(Modifier.fillMaxWidth().height(50.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
        order.forEachIndexed { i, hr ->
            Box(Modifier.width(8.dp).height((46f * vals[i] / max).dp.coerceAtLeast(3.dp)).clip(RoundedCornerShape(3.dp))
                .background(if (hr == nowHour) C.Green else C.GreenTint))
        }
    }
    Spacer(Modifier.height(4.dp))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        listOf("4 AM", "10 AM", "4 PM", "10 PM", "3 AM").forEach { Text(it, style = T.Tiny) }
    }
}

@Composable
private fun WorkoutLogger(s: AppState) {
    val ctx = LocalContext.current
    val timer = s.timer
    var type by remember { mutableStateOf(timer?.type ?: WorkoutType.LIFTING) }
    var label by remember { mutableStateOf(timer?.label ?: "") }
    var minutes by remember { mutableStateOf(45) }
    var intensity by remember { mutableStateOf(timer?.intensity ?: 1) }

    var now by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(timer) {
        while (timer != null) {
            now = System.currentTimeMillis()
            delay(1000)
        }
    }

    Card(Modifier.fillMaxWidth(), padding = 16.dp) {
        Segmented(WorkoutType.all.map { WorkoutType.label(it) }, WorkoutType.all.indexOf(type)) { if (timer == null) type = WorkoutType.all[it] }
        Spacer(Modifier.height(14.dp))
        if (type == WorkoutType.SPORTS) {
            Field(label, { label = it }, "Which sport? e.g. Badminton, Football", Modifier.fillMaxWidth())
            Spacer(Modifier.height(14.dp))
        }

        if (timer != null) {
            // ---------- live timer ----------
            val elapsed = now - timer.startedAt
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(C.RedTint).padding(vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("LIVE · ${WorkoutType.label(timer.type).uppercase()}", style = T.Overline.copy(color = C.Red))
                Text(Fmt.clock(elapsed), style = T.Huge.copy(color = C.Red))
                Text("Started ${Fmt.time(timer.startedAt)}", style = T.Small)
            }
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlineButton("Cancel", Modifier.weight(1f), color = C.Text2) { Store.cancelTimer(ctx) }
                PrimaryButton("Stop & save", Modifier.weight(1f), icon = Icons.Rounded.Stop) {
                    val m = (elapsed / 60_000L).toInt().coerceAtLeast(1)
                    Store.addWorkout(ctx, timer.type, timer.label, m, timer.intensity)
                }
            }
        } else {
        Text("Duration", style = T.Body)
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            TimeBox(minutes / 60, "hours", Modifier.weight(1f), on = false,
                onMinus = { minutes = (minutes - 60).coerceAtLeast(5) }, onPlus = { minutes = (minutes + 60).coerceAtMost(600) })
            Text(":", style = T.H1.copy(color = C.Text3))
            TimeBox(minutes % 60, "minutes", Modifier.weight(1f), on = true,
                onMinus = { minutes = (minutes - 5).coerceAtLeast(5) }, onPlus = { minutes = (minutes + 5).coerceAtMost(600) })
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(15 to "15m", 30 to "30m", 45 to "45m", 60 to "1h", 90 to "1.5h").forEach { (m, l) ->
                Chip(l, minutes == m) { minutes = m }
            }
        }
        Spacer(Modifier.height(14.dp))
        Text("Intensity", style = T.Body)
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Light", "Moderate", "Intense").forEachIndexed { i, l -> Chip(l, intensity == i) { intensity = i } }
        }
        Spacer(Modifier.height(14.dp))
        val est = Calc.workoutKcal(type, intensity, minutes, s.currentWeight)
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(C.OrangeTint).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.LocalFireDepartment, null, tint = C.Orange, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("≈ $est kcal burned · from activity, time and your weight (${Fmt.one(s.currentWeight)} kg)", style = T.Small.copy(color = C.Text))
        }
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlineButton("Live timer", Modifier.weight(1f), icon = Icons.Rounded.PlayArrow) { Store.startTimer(ctx, type, intensity, label) }
            PrimaryButton("Save workout", Modifier.weight(1f)) {
                Store.addWorkout(ctx, type, label, minutes, intensity)
                label = ""
            }
        }
        }
    }
}

@Composable
private fun TimeBox(value: Int, unit: String, modifier: Modifier, on: Boolean, onMinus: () -> Unit, onPlus: () -> Unit) {
    Row(
        modifier.clip(RoundedCornerShape(14.dp)).background(if (on) C.RedTint else C.Bg)
            .border(1.dp, if (on) C.Red else C.Border, RoundedCornerShape(14.dp)).padding(vertical = 10.dp, horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("−", style = T.H1.copy(color = C.Text2), modifier = Modifier.clickable { onMinus() }.padding(horizontal = 8.dp))
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(String.format(java.util.Locale.US, "%02d", value), style = T.Big.copy(color = if (on) C.Red else C.Text), textAlign = TextAlign.Center)
            Text(unit, style = T.Tiny)
        }
        Text("+", style = T.H1.copy(color = C.Text2), modifier = Modifier.clickable { onPlus() }.padding(horizontal = 8.dp))
    }
}
