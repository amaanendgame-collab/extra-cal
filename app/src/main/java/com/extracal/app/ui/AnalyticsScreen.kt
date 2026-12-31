package com.extracal.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.extracal.app.data.AppState
import com.extracal.app.data.Calc
import com.extracal.app.data.Day
import com.extracal.app.data.Fmt
import com.extracal.app.data.Steps
import com.extracal.app.data.Store
import com.extracal.app.data.WorkoutType
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt

@Composable
fun AnalyticsScreen(s: AppState, todaySteps: Int) {
    val ctx = LocalContext.current
    var period by remember { mutableStateOf(0) }   // 0 week, 1 month, 2 all
    val today = Day.today()
    val start = LocalDate.parse(s.profile.startDate)
    val from = when (period) {
        0 -> today.minusDays(6)
        1 -> today.minusDays(29)
        else -> if (start.isAfter(today)) today else start
    }
    val dates = (0..ChronoUnit.DAYS.between(from, today)).map { from.plusDays(it) }
    val logs = dates.map { s.day(it.toString()) }
    val steps = dates.map { if (it == today) todaySteps else Steps.get(it.toString()) }
    val dist = s.settings.showDistance
    val h = s.profile.heightCm
    val n = dates.size.coerceAtLeast(1)

    Column(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxWidth().background(C.Card).padding(horizontal = 16.dp, vertical = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Analytics", style = T.H1, modifier = Modifier.weight(1f))
                Pill("${Fmt.dayShort(from)} – ${Fmt.dayShort(today)}", C.Bg, C.Text2)
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Week", "Month", "All time").forEachIndexed { i, l -> Chip(l, period == i) { period = i } }
            }
        }

        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // ---------- KPIs ----------
            val weights = s.days.values.filter { it.weight != null }.sortedBy { it.date }
            val before = weights.lastOrNull { it.date < from.toString() }?.weight ?: s.profile.startWeight
            val latest = weights.lastOrNull { it.date <= today.toString() }?.weight ?: s.profile.startWeight
            val change = latest - before
            val avgExtra = logs.sumOf { it.extraKcal } / n
            val avgSteps = steps.sum() / n
            val activeMin = logs.sumOf { it.activeMinutes }
            val workouts = logs.sumOf { it.workouts.size }
            val overDays = logs.count { it.extraKcal > s.settings.budget }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Kpi("Weight change", "${Fmt.signed(change)} kg", if (change <= 0) C.Green else C.Red, "now ${Fmt.one(latest)} kg", Modifier.weight(1f))
                Kpi("Avg extras / day", "${Fmt.int(avgExtra)} kcal", C.Red, "$overDays day${if (overDays == 1) "" else "s"} over budget", Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (dist) Kpi("Avg distance", "${Fmt.km(Calc.km(avgSteps, h))} km", C.Green, "${Fmt.int(avgSteps)} steps / day", Modifier.weight(1f))
                else Kpi("Avg steps", Fmt.int(avgSteps), C.Green, "${Fmt.km(Calc.km(avgSteps, h))} km / day", Modifier.weight(1f))
                Kpi("Active time", Fmt.duration(activeMin), C.Purple, "$workouts workout${if (workouts == 1) "" else "s"} logged", Modifier.weight(1f))
            }

            // ---------- extras per day ----------
            Card(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Extra calories / day", style = T.H2, modifier = Modifier.weight(1f))
                    Legend(C.Red, "Over")
                    Spacer(Modifier.width(8.dp))
                    Legend(C.Red, "${s.settings.budget} budget", dashed = true)
                }
                Spacer(Modifier.height(12.dp))
                val vals = logs.map { it.extraKcal }
                BarChart(vals, s.settings.budget, color = { v -> if (v > s.settings.budget) C.Red else C.RedTint }, showValues = n <= 7)
                AxisLabels(dates)
            }

            // ---------- weight ----------
            Card(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Weight trend", style = T.H2, modifier = Modifier.weight(1f))
                    Pill("${Fmt.one(latest)} kg now", C.GreenTint, C.Green)
                }
                Spacer(Modifier.height(12.dp))
                val pts = buildList {
                    add(from to before)
                    weights.filter { it.date >= from.toString() && it.date <= today.toString() }.forEach { add(LocalDate.parse(it.date) to it.weight!!) }
                }
                if (pts.size < 2) Text("Log your weight at the nightly check-in to see the trend.", style = T.Small)
                else LineChart(pts, from, today, s.profile.goalWeight)
                AxisLabels(dates)
            }

            // ---------- steps ----------
            Card(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(if (dist) "Distance / day" else "Steps / day", style = T.H2, modifier = Modifier.weight(1f))
                    Segmented(listOf("Steps", "Km"), if (dist) 1 else 0, Modifier.width(120.dp), small = true) { i ->
                        Store.updateSettings(ctx) { it.copy(showDistance = i == 1) }
                    }
                }
                Spacer(Modifier.height(12.dp))
                BarChart(steps, s.settings.stepGoal, color = { v -> if (v >= s.settings.stepGoal) C.Green else C.GreenTint },
                    showValues = n <= 7, label = { v -> if (dist) Fmt.one(Calc.km(v, h)) else if (v >= 1000) "${Fmt.one(v / 1000.0)}k" else "$v" },
                    lineColor = C.Green)
                AxisLabels(dates)
            }

            // ---------- activity mix ----------
            Card(Modifier.fillMaxWidth()) {
                Text("Activity mix", style = T.H2)
                Spacer(Modifier.height(12.dp))
                val all = logs.flatMap { it.workouts }
                val total = all.sumOf { it.minutes }
                val colors = mapOf(WorkoutType.LIFTING to C.Purple, WorkoutType.WALKING to C.Green, WorkoutType.SPORTS to C.Orange)
                if (total == 0) Text("No workouts in this period yet.", style = T.Small)
                else {
                    Row(Modifier.fillMaxWidth().height(14.dp).clip(RoundedCornerShape(7.dp)), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        WorkoutType.all.forEach { t ->
                            val m = all.filter { it.type == t }.sumOf { it.minutes }
                            if (m > 0) Box(Modifier.weight(m.toFloat()).fillMaxHeight().background(colors[t] ?: C.Red))
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    WorkoutType.all.forEach { t ->
                        val ws = all.filter { it.type == t }
                        Row(Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(10.dp).clip(CircleShape).background(colors[t] ?: C.Red))
                            Spacer(Modifier.width(8.dp))
                            Text(WorkoutType.label(t), style = T.BodyReg, modifier = Modifier.weight(1f))
                            Text("${Fmt.duration(ws.sumOf { it.minutes })} · ${Fmt.int(ws.sumOf { it.kcal })} kcal", style = T.SmallBold)
                        }
                    }
                }
            }

            // ---------- top extras ----------
            Card(Modifier.fillMaxWidth()) {
                Text("Your top extras", style = T.H2)
                Spacer(Modifier.height(8.dp))
                val groups = logs.flatMap { it.extras }.groupBy { it.name }
                    .map { (name, es) -> Triple(name, es.size, es.sumOf { it.kcal }) }
                    .sortedByDescending { it.third }.take(5)
                if (groups.isEmpty()) Text("No extras logged in this period. 🎉", style = T.Small)
                groups.forEachIndexed { i, (name, count, kcal) ->
                    if (i > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(C.Border))
                    Row(Modifier.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        val (bg, fg) = tintFor(name)
                        Initials(name, bg, fg, 42.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(name, style = T.Body)
                            Text("$count time${if (count == 1) "" else "s"}", style = T.Small)
                        }
                        Text("${Fmt.int(kcal)} kcal", style = T.Body.copy(fontWeight = FontWeight.Bold))
                    }
                }
                groups.firstOrNull()?.let { (name, count, kcal) ->
                    if (count >= 2) {
                        Spacer(Modifier.height(8.dp))
                        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(C.RedTint).padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            IconCircle(Icons.Rounded.LocalFireDepartment, C.Red, Color.White, 32.dp, 16.dp)
                            Spacer(Modifier.width(10.dp))
                            Text("$name is your #1 extra. Halving the portion would save about ${Fmt.int(kcal / 2)} kcal over this period.",
                                style = T.Small.copy(color = C.Text))
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun Kpi(label: String, value: String, color: Color, sub: String, modifier: Modifier) {
    Card(modifier, padding = 14.dp) {
        Text(label, style = T.Small)
        Spacer(Modifier.height(4.dp))
        Text(value, style = T.H1.copy(color = color, fontSize = 21.sp))
        Spacer(Modifier.height(2.dp))
        Text(sub, style = T.Small.copy(fontSize = 11.sp))
    }
}

@Composable
private fun Legend(color: Color, label: String, dashed: Boolean = false) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(if (dashed) 12.dp else 8.dp, if (dashed) 2.dp else 8.dp).clip(RoundedCornerShape(2.dp)).background(color))
        Spacer(Modifier.width(4.dp))
        Text(label, style = T.Tiny.copy(color = C.Text2))
    }
}

@Composable
private fun BarChart(
    values: List<Int>,
    line: Int,
    color: (Int) -> Color,
    showValues: Boolean,
    label: (Int) -> String = { it.toString() },
    lineColor: Color = C.Red
) {
    val max = maxOf(values.maxOrNull() ?: 0, (line * 1.25).roundToInt(), 1)
    if (showValues) {
        Row(Modifier.fillMaxWidth()) {
            values.forEach { v ->
                Text(if (v > 0) label(v) else "", style = T.Tiny.copy(color = C.Text2, fontSize = 9.sp),
                    modifier = Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            }
        }
        Spacer(Modifier.height(2.dp))
    }
    Canvas(Modifier.fillMaxWidth().height(140.dp)) {
        val w = this.size.width
        val hgt = this.size.height
        val slot = w / values.size
        val bw = (slot * 0.62f).coerceAtMost(34.dp.toPx())
        values.forEachIndexed { i, v ->
            val bh = hgt * v / max
            if (v > 0) drawRoundRect(color(v), Offset(slot * i + (slot - bw) / 2, hgt - bh), Size(bw, bh),
                CornerRadius(minOf(6.dp.toPx(), bw / 2)))
        }
        val y = hgt - hgt * line / max
        drawLine(lineColor, Offset(0f, y), Offset(w, y), strokeWidth = 1.5.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f)))
    }
}

@Composable
private fun LineChart(points: List<Pair<LocalDate, Double>>, from: LocalDate, to: LocalDate, goal: Double) {
    val lo = minOf(points.minOf { it.second }, goal) - 0.5
    val hi = points.maxOf { it.second } + 0.5
    val span = ChronoUnit.DAYS.between(from, to).coerceAtLeast(1).toFloat()
    Row {
        Column(Modifier.height(150.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Text(Fmt.one(hi), style = T.Tiny)
            Text(Fmt.one((hi + lo) / 2), style = T.Tiny)
            Text(Fmt.one(lo), style = T.Tiny)
        }
        Spacer(Modifier.width(6.dp))
        Canvas(Modifier.weight(1f).height(150.dp)) {
            val w = this.size.width
            val hgt = this.size.height
            fun pt(d: LocalDate, v: Double) = Offset(
                w * ChronoUnit.DAYS.between(from, d) / span,
                (hgt * (hi - v) / (hi - lo)).toFloat()
            )
            for (k in 0..2) {
                val y = hgt * k / 2f
                drawLine(C.Border, Offset(0f, y), Offset(w, y), 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f)))
            }
            val gy = (hgt * (hi - goal) / (hi - lo)).toFloat()
            drawLine(C.Red.copy(alpha = 0.5f), Offset(0f, gy), Offset(w, gy), 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 6f)))
            val path = Path()
            val area = Path()
            points.forEachIndexed { i, (d, v) ->
                val p = pt(d, v)
                if (i == 0) { path.moveTo(p.x, p.y); area.moveTo(p.x, hgt); area.lineTo(p.x, p.y) }
                else { path.lineTo(p.x, p.y); area.lineTo(p.x, p.y) }
            }
            val last = pt(points.last().first, points.last().second)
            area.lineTo(last.x, hgt)
            area.close()
            drawPath(area, C.Green.copy(alpha = 0.12f))
            drawPath(path, C.Green, style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawCircle(C.Green, 6.dp.toPx(), last)
            drawCircle(Color.White, 3.dp.toPx(), last)
        }
    }
}

@Composable
private fun AxisLabels(dates: List<LocalDate>) {
    Spacer(Modifier.height(6.dp))
    if (dates.size <= 7) {
        Row(Modifier.fillMaxWidth()) {
            dates.forEachIndexed { i, d ->
                Text(if (i == dates.lastIndex) "Today" else Fmt.wk(d), style = T.Tiny.copy(color = if (i == dates.lastIndex) C.Text else C.Text3),
                    modifier = Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            }
        }
    } else {
        Row(Modifier.fillMaxWidth()) {
            Text(Fmt.dayShort(dates.first()), style = T.Tiny, modifier = Modifier.weight(1f))
            Text(Fmt.dayShort(dates[dates.size / 2]), style = T.Tiny)
            Spacer(Modifier.weight(1f))
            Text("Today", style = T.Tiny.copy(color = C.Text))
        }
    }
}
