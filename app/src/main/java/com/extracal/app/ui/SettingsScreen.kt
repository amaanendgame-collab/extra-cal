package com.extracal.app.ui

import android.Manifest
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.TextButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.extracal.app.alarm.AlarmScheduler
import com.extracal.app.alarm.Setup
import com.extracal.app.data.AppState
import com.extracal.app.data.Calc
import com.extracal.app.data.Fmt
import com.extracal.app.data.Settings
import com.extracal.app.data.Store
import com.extracal.app.steps.StepService
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(s: AppState, onBack: () -> Unit) {
    val ctx = LocalContext.current
    var resumeTick by remember { mutableStateOf(0) }
    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner) {
        val obs = LifecycleEventObserver { _, e -> if (e == Lifecycle.Event.ON_RESUME) resumeTick++ }
        owner.lifecycle.addObserver(obs)
        onDispose { owner.lifecycle.removeObserver(obs) }
    }
    val perm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        resumeTick++
        StepService.ensure(ctx)
    }
    val items = remember(resumeTick, s) { Setup.items(ctx) }

    Column(Modifier.fillMaxSize().background(C.Bg)) {
        TopBar("Settings", onBack)
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).imePadding().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // ---------- phone setup ----------
            Card(Modifier.fillMaxWidth(), padding = 0.dp) {
                Header(Icons.Rounded.CheckCircle, C.Green, C.GreenTint, "Phone setup",
                    if (items.all { it.ok }) "All set. Steps and reminders will run in the background." else "Fix these so steps and reminders never stop")
                items.forEach { it ->
                    Line()
                    Row(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(if (it.ok) Icons.Rounded.CheckCircle else Icons.Rounded.Warning, null,
                            tint = if (it.ok) C.Green else C.Red, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(it.title, style = T.Body.copy(fontSize = 14.sp))
                            Text(it.why, style = T.Small)
                        }
                        if (!it.ok) Text("Fix", style = T.Body.copy(color = C.Red), modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable {
                            when {
                                it.key == "activity" && Build.VERSION.SDK_INT >= 29 -> perm.launch(Manifest.permission.ACTIVITY_RECOGNITION)
                                it.key == "notif" && Build.VERSION.SDK_INT >= 33 -> perm.launch(Manifest.permission.POST_NOTIFICATIONS)
                                it.fix != null -> try { ctx.startActivity(it.fix) } catch (e: Exception) {
                                    Toast.makeText(ctx, "Open Settings → Apps → Extra Cal", Toast.LENGTH_LONG).show()
                                }
                            }
                        }.padding(8.dp))
                    }
                }
                Line()
                Text("On Nothing OS / OnePlus / Xiaomi also set Battery → Unrestricted for Extra Cal, and don't swipe it away from Recents.",
                    style = T.Small, modifier = Modifier.padding(16.dp))
            }

            // ---------- appearance ----------
            Card(Modifier.fillMaxWidth()) {
                Text("Appearance", style = T.H2.copy(fontSize = 16.sp))
                Text("Dark mode for the app. The widget follows your phone's setting.", style = T.Small)
                Spacer(Modifier.height(12.dp))
                val modes = listOf("system", "light", "dark")
                Segmented(listOf("System", "Light", "Dark"), modes.indexOf(s.settings.theme).coerceAtLeast(0)) { i ->
                    Store.updateSettings(ctx) { it.copy(theme = modes[i]) }
                }
            }

            // ---------- body ----------
            Card(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconCircle(Icons.Rounded.Person, C.Purple, C.PurpleTint)
                    Spacer(Modifier.width(12.dp))
                    Text("You", style = T.H2)
                }
                Spacer(Modifier.height(14.dp))
                Label("Name")
                Spacer(Modifier.height(6.dp))
                var name by remember { mutableStateOf(s.profile.name) }
                Field(name, { name = it; Store.updateProfile(ctx) { p -> p.copy(name = it.trim()) } }, "Your name", Modifier.fillMaxWidth())
                Spacer(Modifier.height(16.dp))
                Label("Height")
                Text("Stride ${(Calc.strideMeters(s.profile.heightCm) * 100).roundToInt()} cm · used for distance", style = T.Small)
                Spacer(Modifier.height(8.dp))
                NumberStepper(s.profile.heightCm.toDouble(), { v -> Store.updateProfile(ctx) { it.copy(heightCm = v.roundToInt()) } }, 1.0, 120.0, 230.0, "cm")
                Spacer(Modifier.height(16.dp))
                Label("Starting weight")
                Spacer(Modifier.height(8.dp))
                NumberStepper(s.profile.startWeight, { v -> Store.updateProfile(ctx) { it.copy(startWeight = v) } }, 0.1, 30.0, 250.0, "kg", decimals = 1)
                Spacer(Modifier.height(16.dp))
                Label("Goal weight")
                Spacer(Modifier.height(8.dp))
                NumberStepper(s.profile.goalWeight, { v -> Store.updateProfile(ctx) { it.copy(goalWeight = v) } }, 0.5, 30.0, 250.0, "kg", decimals = 1)
            }

            // ---------- goals ----------
            Card(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconCircle(Icons.Rounded.LocalFireDepartment, C.Orange, C.OrangeTint)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("Daily goals", style = T.H2)
                        Text("Only food outside your basic meals counts as an extra", style = T.Small)
                    }
                }
                Spacer(Modifier.height(14.dp))
                Label("Extra calorie budget")
                Spacer(Modifier.height(8.dp))
                NumberStepper(s.settings.budget.toDouble(), { v -> Store.updateSettings(ctx) { it.copy(budget = v.roundToInt()) } }, 50.0, 0.0, 3000.0, "kcal")
                Spacer(Modifier.height(16.dp))
                Label("Step goal")
                Spacer(Modifier.height(8.dp))
                NumberStepper(s.settings.stepGoal.toDouble(), { v -> Store.updateSettings(ctx) { it.copy(stepGoal = v.roundToInt()) } }, 500.0, 1000.0, 50000.0, "steps")
                Spacer(Modifier.height(16.dp))
                Label("Water goal")
                Spacer(Modifier.height(8.dp))
                NumberStepper(s.settings.waterGoal.toDouble(), { v -> Store.updateSettings(ctx) { it.copy(waterGoal = v.roundToInt()) } }, 1.0, 1.0, 20.0, "glasses")
            }

            // ---------- pedometer ----------
            Card(Modifier.fillMaxWidth(), padding = 0.dp) {
                Header(Icons.AutoMirrored.Rounded.DirectionsWalk, C.Green, C.GreenTint, "Step counter",
                    "Phone's step sensor · runs all day in the background", s.settings.pedometerOn) { on ->
                    Store.updateSettings(ctx) { it.copy(pedometerOn = on) }
                }
                Line()
                Row(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Show distance instead of steps", style = T.Body.copy(fontSize = 14.sp))
                        Text("Same toggle as on the Today and Activity screens", style = T.Small)
                    }
                    Toggle(s.settings.showDistance) { on -> Store.updateSettings(ctx) { it.copy(showDistance = on) } }
                }
            }

            // ---------- water ----------
            Card(Modifier.fillMaxWidth(), padding = 0.dp) {
                Header(Icons.Rounded.WaterDrop, C.Water, C.WaterTint, "Water reminders",
                    "6 a day · every 3 hours · 12 PM → 3 AM", s.settings.waterOn) { on ->
                    Store.updateSettings(ctx) { it.copy(waterOn = on) }
                }
                Settings.WATER_HOURS.forEachIndexed { i, hr ->
                    Line()
                    Row(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(Fmt.hourLabel(hr), style = T.Body)
                            Text("Glass ${i + 1} of 6" + if (hr < 6) " · counts for the day before" else "", style = T.Small)
                        }
                        Pill("Notification", C.WaterTint, C.Water, Icons.Rounded.Notifications)
                        Spacer(Modifier.width(8.dp))
                        Toggle(hr in s.settings.waterHours) { on ->
                            Store.updateSettings(ctx) { st ->
                                st.copy(waterHours = if (on) (st.waterHours + hr).distinct() else st.waterHours - hr)
                            }
                        }
                    }
                }
                Line()
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Plain notification with an \"I drank it\" button. Never rings like an alarm.", style = T.Small, modifier = Modifier.weight(1f))
                    Text("Test", style = T.Body.copy(color = C.Red), modifier = Modifier.clickable {
                        AlarmScheduler.testWater(ctx)
                        Toast.makeText(ctx, "Water reminder in 5 seconds", Toast.LENGTH_SHORT).show()
                    }.padding(8.dp))
                }
            }

            // ---------- alarm ----------
            Card(Modifier.fillMaxWidth(), padding = 0.dp) {
                Header(Icons.Rounded.Alarm, C.Red, C.RedTint, "Daily results alarm",
                    "12:00 AM every day · full-screen, rings until you open it", s.settings.alarmOn) { on ->
                    Store.updateSettings(ctx) { it.copy(alarmOn = on) }
                }
                Line()
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Opens the check-in for the day that's ending. Skipped if you've already filed it.", style = T.Small, modifier = Modifier.weight(1f))
                    Text("Test", style = T.Body.copy(color = C.Red), modifier = Modifier.clickable {
                        AlarmScheduler.testAlarm(ctx)
                        Toast.makeText(ctx, "Alarm in 5 seconds. Lock your phone to see it.", Toast.LENGTH_SHORT).show()
                    }.padding(8.dp))
                }
            }

            // ---------- start over ----------
            var confirmReset by remember { mutableStateOf(false) }
            Card(Modifier.fillMaxWidth()) {
                Text("Restart tracking", style = T.H2.copy(fontSize = 16.sp))
                Text("Deletes every logged extra, workout, step count, photo, journal entry and saved food, then shows the setup screen again.",
                    style = T.Small)
                Spacer(Modifier.height(12.dp))
                OutlineButton("Restart from Day 1", Modifier.fillMaxWidth(), icon = Icons.Rounded.DeleteForever) { confirmReset = true }
            }
            if (confirmReset) {
                AlertDialog(
                    onDismissRequest = { confirmReset = false },
                    title = { Text("Delete everything?", style = T.H2) },
                    text = { Text("All your Extra Cal data on this phone will be erased. This can't be undone.", style = T.BodyReg) },
                    confirmButton = {
                        TextButton(onClick = {
                            confirmReset = false
                            Store.resetAll(ctx)
                            Toast.makeText(ctx, "All data deleted. Set up again to start tracking.", Toast.LENGTH_LONG).show()
                        }) { Text("Delete all", style = T.Body.copy(color = C.Red)) }
                    },
                    dismissButton = {
                        TextButton(onClick = { confirmReset = false }) { Text("Cancel", style = T.Body.copy(color = C.Text2)) }
                    },
                    containerColor = C.Card
                )
            }

            Text("Your day runs from 4 AM to 4 AM, so the 12 AM and 3 AM water and late-night snacks count for the day you're still in. " +
                "All data stays on this phone (and your phone's Google backup). To start over, use Restart from Day 1 above.", style = T.Small, modifier = Modifier.padding(horizontal = 4.dp))
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun Line() = Box(Modifier.padding(horizontal = 16.dp).fillMaxWidth().height(1.dp).background(C.Border))

@Composable
private fun Header(icon: ImageVector, fg: Color, bg: Color, title: String, sub: String, on: Boolean? = null, onToggle: (Boolean) -> Unit = {}) {
    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
        IconCircle(icon, fg, bg)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = T.H2.copy(fontSize = 16.sp))
            Text(sub, style = T.Small)
        }
        if (on != null) Toggle(on, onToggle)
    }
}
