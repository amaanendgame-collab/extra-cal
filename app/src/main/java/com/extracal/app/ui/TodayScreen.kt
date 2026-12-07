package com.extracal.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MonitorWeight
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.extracal.app.data.AppState
import com.extracal.app.data.Calc
import com.extracal.app.data.Day
import com.extracal.app.data.Fmt
import com.extracal.app.data.Store

@Composable
fun TodayScreen(
    s: AppState,
    steps: Int,
    onAddExtra: () -> Unit,
    onSettings: () -> Unit,
    onCheckin: (String) -> Unit,
    onTab: (String) -> Unit
) {
    val ctx = LocalContext.current
    val day = s.today
    val today = Day.today()
    val budget = s.settings.budget
    val extras = day.extraKcal
    val burned = Calc.burned(day, steps, s.currentWeight)

    Column(Modifier.fillMaxSize()) {
        // Header
        Row(
            Modifier.fillMaxWidth().background(C.Card).padding(start = 16.dp, end = 12.dp, top = 10.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.LocalFireDepartment, null, tint = C.Red, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (s.profile.name.isBlank()) "Today" else "Hi, ${s.profile.name}", style = T.H1)
                }
                Text("${Fmt.dayFull(today)} · Day ${s.dayNumber()} of your journey", style = T.Small)
            }
            IconCircle(Icons.Rounded.Settings, C.Text2, C.Bg, size = 40.dp, onClick = onSettings)
        }

        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Red hero card
            Column(
                Modifier.fillMaxWidth()
                    .shadow(10.dp, RoundedCornerShape(20.dp), spotColor = C.Red, ambientColor = C.Red)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Brush.linearGradient(listOf(C.Red, C.RedDark)))
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("EXTRA CALORIES TODAY", style = T.Overline.copy(color = Color.White.copy(alpha = 0.85f)), modifier = Modifier.weight(1f))
                    Pill("Meals not counted", Color.White.copy(alpha = 0.2f), Color.White, Icons.Rounded.Check)
                }
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(Fmt.int(extras), style = T.Huge.copy(color = Color.White))
                    Text("  / ${Fmt.int(budget)} kcal budget", style = T.Body.copy(color = Color.White.copy(alpha = 0.85f), fontWeight = FontWeight.Medium),
                        modifier = Modifier.padding(bottom = 8.dp))
                }
                ProgressBar(if (budget > 0) extras / budget.toFloat() else 0f, Color.White, Color.White.copy(alpha = 0.25f))
                Text(
                    if (extras <= budget) "${Fmt.int(budget - extras)} kcal left for extras today" else "${Fmt.int(extras - budget)} kcal over your extra budget",
                    style = T.Body.copy(color = Color.White, fontWeight = FontWeight.Medium, fontSize = 13.sp)
                )
                Box(Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = 0.25f)))
                Row {
                    HeroStat("Burned", "${Fmt.int(burned)} kcal", Modifier.weight(1f))
                    val net = extras - burned
                    HeroStat("Net extra", (if (net > 0) "+" else if (net < 0) "–" else "") + "${Fmt.int(kotlin.math.abs(net))} kcal", Modifier.weight(1f))
                    HeroStat("Journey", "Day ${s.dayNumber()}", Modifier.weight(0.8f))
                }
            }

            // Big panes: steps / distance, water, active minutes, weight
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StepsPane(s, steps, Modifier.weight(1f)) { onTab("activity") }
                WaterPane(s, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Pane(Modifier.weight(1f), onClick = { onTab("activity") }) {
                    IconCircle(Icons.Rounded.FitnessCenter, C.Purple, C.PurpleTint, size = 40.dp, iconSize = 20.dp)
                    Spacer(Modifier.height(12.dp))
                    Text(Fmt.duration(day.activeMinutes), style = T.Big)
                    Text("active today", style = T.Small.copy(fontSize = 13.sp))
                    Spacer(Modifier.height(10.dp))
                    Text("${day.workouts.size} workout${if (day.workouts.size == 1) "" else "s"} · ${Fmt.int(day.workouts.sumOf { it.kcal })} kcal",
                        style = T.SmallBold.copy(color = C.Purple))
                }
                Pane(Modifier.weight(1f), onClick = { onCheckin(today.toString()) }) {
                    IconCircle(Icons.Rounded.MonitorWeight, C.Green, C.GreenTint, size = 40.dp, iconSize = 20.dp)
                    Spacer(Modifier.height(12.dp))
                    Text("${Fmt.one(s.currentWeight)}", style = T.Big)
                    Text("kg now", style = T.Small.copy(fontSize = 13.sp))
                    Spacer(Modifier.height(10.dp))
                    val diff = s.currentWeight - s.profile.startWeight
                    Text(
                        if (day.filed) "Today filed ✓" else "${Fmt.signed(diff)} kg · file today",
                        style = T.SmallBold.copy(color = if (diff <= 0) C.Green else C.Red)
                    )
                }
            }

            PrimaryButton("Add an extra", Modifier.fillMaxWidth(), icon = Icons.Rounded.Add, onClick = onAddExtra)

            SectionHeader("Extras logged today")
            if (day.extras.isEmpty()) {
                Card(Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconCircle(Icons.Rounded.Restaurant, C.Text3, C.Bg)
                        Spacer(Modifier.width(12.dp))
                        Text("Nothing extra yet. Only snacks, sweets, drinks and second helpings go here.", style = T.Small, modifier = Modifier.weight(1f))
                    }
                }
            } else {
                Card(Modifier.fillMaxWidth(), padding = 0.dp) {
                    day.extras.sortedByDescending { it.time }.forEachIndexed { i, e ->
                        if (i > 0) Box(Modifier.padding(horizontal = 16.dp).fillMaxWidth().height(1.dp).background(C.Border))
                        Row(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                            val (bg, fg) = tintFor(e.name)
                            Initials(e.name, bg, fg, 44.dp)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(e.name, style = T.Body)
                                Text("${Fmt.time(e.time)} · ${e.detail}", style = T.Small)
                            }
                            Text("${e.kcal} kcal", style = T.Body.copy(fontWeight = FontWeight.Bold))
                            Box(Modifier.size(36.dp).clip(CircleShape).clickable { Store.removeExtra(ctx, day.date, e.id) },
                                contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Close, "Remove", tint = C.Text3, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                    Box(Modifier.padding(horizontal = 16.dp).fillMaxWidth().height(1.dp).background(C.Border))
                    Row(Modifier.padding(16.dp)) {
                        Text("Total extras", style = T.Small.copy(fontSize = 13.sp), modifier = Modifier.weight(1f))
                        Text("${Fmt.int(extras)} kcal", style = T.Body.copy(color = C.Red, fontWeight = FontWeight.ExtraBold))
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun HeroStat(label: String, value: String, modifier: Modifier) {
    Column(modifier) {
        Text(label, style = T.Small.copy(color = Color.White.copy(alpha = 0.8f), fontSize = 11.sp))
        Text(value, style = T.H2.copy(color = Color.White))
    }
}

@Composable
fun Pane(modifier: Modifier, onClick: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    Card(modifier.heightIn(min = 176.dp), padding = 16.dp, radius = 18.dp, onClick = onClick, content = content)
}

@Composable
private fun StepsPane(s: AppState, steps: Int, modifier: Modifier, onClick: () -> Unit) {
    val ctx = LocalContext.current
    val dist = s.settings.showDistance
    val goal = s.settings.stepGoal
    val km = Calc.km(steps, s.profile.heightCm)
    val goalKm = Calc.km(goal, s.profile.heightCm)
    Pane(modifier, onClick = onClick) {
        Segmented(listOf("Steps", "Km"), if (dist) 1 else 0, small = true) { i ->
            Store.updateSettings(ctx) { it.copy(showDistance = i == 1) }
        }
        Spacer(Modifier.height(12.dp))
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Ring(steps / goal.coerceAtLeast(1).toFloat(), C.Green, C.GreenTint, 104.dp, 10.dp) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(if (dist) Fmt.km(km) else Fmt.int(steps), style = T.H1.copy(fontSize = if (!dist && steps >= 10000) 19.sp else 22.sp))
                    Text(if (dist) "km" else "steps", style = T.Tiny)
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            if (dist) "of ${Fmt.km(goalKm)} km goal" else "of ${Fmt.int(goal)} goal",
            style = T.Small, modifier = Modifier.fillMaxWidth(), textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
    }
}

@Composable
private fun WaterPane(s: AppState, modifier: Modifier) {
    val ctx = LocalContext.current
    val w = s.today.water
    val goal = s.settings.waterGoal
    Pane(modifier) {
        IconCircle(Icons.Rounded.WaterDrop, C.Water, C.WaterTint, size = 40.dp, iconSize = 20.dp)
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text("$w", style = T.Big)
            Text(" / $goal", style = T.H2.copy(color = C.Text2), modifier = Modifier.padding(bottom = 3.dp))
        }
        Text("glasses of water", style = T.Small.copy(fontSize = 13.sp))
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            repeat(goal.coerceAtMost(8)) { i ->
                Icon(Icons.Rounded.WaterDrop, null, tint = if (i < w) C.Water else C.WaterTint, modifier = Modifier.size(16.dp))
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.weight(1f).clip(RoundedCornerShape(10.dp)).background(C.Bg).clickable { Store.addWater(ctx, -1) }
                .padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.Remove, "One less", tint = C.Text2, modifier = Modifier.size(18.dp))
            }
            Box(Modifier.weight(1f).clip(RoundedCornerShape(10.dp)).background(C.Water).clickable { Store.addWater(ctx, 1) }
                .padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.Add, "One glass", tint = Color.White, modifier = Modifier.size(18.dp))
            }
        }
    }
}
