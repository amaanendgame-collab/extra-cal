package com.extracal.app.ui

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material3.Icon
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
import com.extracal.app.data.AppState
import com.extracal.app.data.Calc
import com.extracal.app.data.Fmt
import com.extracal.app.data.NoFap
import com.extracal.app.data.Photos
import com.extracal.app.data.Store
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

/** The daily check-in the 12 AM alarm opens. Also used to edit any past day from the journal. */
@Composable
fun CheckinScreen(s: AppState, date: String, steps: Int, onDone: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val day = s.day(date)
    val d = LocalDate.parse(date)
    val prevWeight = s.days.values.filter { it.date < date && it.weight != null }.maxByOrNull { it.date }?.weight ?: s.profile.startWeight

    var weight by remember(date) { mutableStateOf(day.weight ?: s.currentWeight) }
    var photos by remember(date) { mutableStateOf(listOf(day.photo(0) ?: "", day.photo(1) ?: "")) }
    var mood by remember(date) { mutableStateOf(day.mood) }
    var note by remember(date) { mutableStateOf(day.note) }
    var fap by remember(date) { mutableStateOf(day.fap) }
    var picking by remember { mutableStateOf<Int?>(null) }   // which slot is choosing camera/gallery
    var target by remember { mutableStateOf(0) }

    fun setPhoto(i: Int, path: String) { photos = photos.toMutableList().also { it[i] = path } }

    fun importUri(uri: android.net.Uri, slot: Int) {
        scope.launch {
            val path = withContext(Dispatchers.IO) { Photos.import(ctx, uri, if (slot == 0) "p1" else "p2") }
            if (path != null) setPhoto(slot, path) else Toast.makeText(ctx, "Couldn't read that photo", Toast.LENGTH_SHORT).show()
        }
    }

    val takePic = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        if (ok) importUri(Photos.cameraTarget(ctx, keep = true).second, target)
    }
    val pickPic = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) importUri(uri, target)
    }

    Box(Modifier.fillMaxSize().background(C.Bg)) {
        Column(Modifier.fillMaxSize()) {
            Column(Modifier.fillMaxWidth().background(C.Red).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Close, "Close", tint = Color.White, modifier = Modifier.size(26.dp).clickable { onDone() })
                    Spacer(Modifier.width(10.dp))
                    Text(if (day.filed) "Edit this day" else "Close today's log", style = T.H1.copy(color = Color.White, fontSize = 20.sp))
                }
                Text("${Fmt.dayFull(d)} · Day ${s.dayNumber(d)}", style = T.Body.copy(color = Color.White.copy(alpha = 0.85f), fontSize = 13.sp))
                Pill("Rings every night at 12:00 AM", Color.White.copy(alpha = 0.2f), Color.White, Icons.Rounded.Alarm)
            }
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).imePadding().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Card(Modifier.fillMaxWidth()) {
                    Text(if (date == com.extracal.app.data.Day.today().toString()) "Today's photos" else "Photos", style = T.H2)
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        listOf("Photo 1", "Photo 2").forEachIndexed { i, l ->
                            val path = photos[i]
                            Box(
                                Modifier.weight(1f).height(230.dp).clip(RoundedCornerShape(14.dp))
                                    .then(if (path.isBlank()) Modifier.background(C.RedTint).border(1.5.dp, C.Red, RoundedCornerShape(14.dp)) else Modifier)
                                    .clickable { picking = i }
                            ) {
                                if (path.isBlank()) {
                                    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                                        IconCircle(Icons.Rounded.CameraAlt, C.Red, Color.White, 52.dp, 24.dp)
                                        Spacer(Modifier.height(8.dp))
                                        Text(l, style = T.Body.copy(color = C.Red))
                                        Text("Tap to shoot / upload", style = T.Small.copy(fontSize = 11.sp))
                                    }
                                } else {
                                    PhotoBox(path, Modifier.fillMaxSize())
                                    Text(l, style = T.Tiny.copy(color = Color.White), modifier = Modifier.align(Alignment.BottomStart).padding(8.dp)
                                        .clip(RoundedCornerShape(20.dp)).background(Color.Black.copy(alpha = 0.55f)).padding(horizontal = 8.dp, vertical = 3.dp))
                                    Box(Modifier.align(Alignment.TopEnd).padding(6.dp).size(30.dp).clip(RoundedCornerShape(15.dp))
                                        .background(Color.Black.copy(alpha = 0.5f)).clickable { setPhoto(i, "") }, contentAlignment = Alignment.Center) {
                                        Icon(Icons.Rounded.Close, "Remove photo", tint = Color.White, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                Card(Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Weight", style = T.H2, modifier = Modifier.weight(1f))
                        val diff = weight - prevWeight
                        Pill("${Fmt.signed(diff)} kg vs last", if (diff <= 0) C.GreenTint else C.RedTint, if (diff <= 0) C.Green else C.Red)
                    }
                    Spacer(Modifier.height(14.dp))
                    NumberStepper(weight, { weight = it }, 0.1, 30.0, 250.0, "kg", decimals = 1, big = true)
                }

                Card(Modifier.fillMaxWidth()) {
                    Text("Your day, auto-filled", style = T.H2)
                    Text("From your extras, workouts, pedometer and water taps.", style = T.Small)
                    Spacer(Modifier.height(12.dp))
                    val burned = Calc.burned(day, steps, weight)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        SummaryCell(Icons.Rounded.LocalFireDepartment, C.Red, C.RedTint, "Extras", "${Fmt.int(day.extraKcal)} kcal",
                            "of ${Fmt.int(s.settings.budget)} budget", Modifier.weight(1f))
                        SummaryCell(Icons.Rounded.FitnessCenter, C.Orange, C.OrangeTint, "Burned", "${Fmt.int(burned)} kcal",
                            "${Fmt.duration(day.activeMinutes)} workouts", Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        SummaryCell(Icons.AutoMirrored.Rounded.DirectionsWalk, C.Green, C.GreenTint, "Steps", Fmt.int(steps),
                            "${Fmt.km(Calc.km(steps, s.profile.heightCm))} km", Modifier.weight(1f))
                        SummaryCell(Icons.Rounded.WaterDrop, C.Water, C.WaterTint, "Water", "${day.water} / ${s.settings.waterGoal}",
                            "glasses", Modifier.weight(1f))
                    }
                }

                Card(Modifier.fillMaxWidth()) {
                    Text("How did today feel?", style = T.H2)
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Great", "Okay", "Tough", "Cheat day").forEach { m -> Chip(m, mood == m) { mood = if (mood == m) null else m } }
                    }
                }

                Card(Modifier.fillMaxWidth()) {
                    Text("NoFap", style = T.H2)
                    val gap = NoFap.gapBefore(s, d)
                    Text(gap?.let { "$it day${if (it == 1) "" else "s"} since the last time · goal ${NoFap.GAP}+" } ?: "Goal: at least ${NoFap.GAP} days between", style = T.Small)
                    Spacer(Modifier.height(10.dp))
                    FapPicker(fap, gap) { fap = it }
                }

                Card(Modifier.fillMaxWidth()) {
                    Text("Notes", style = T.H2)
                    Spacer(Modifier.height(10.dp))
                    Field(note, { note = it }, "Wins, cravings, what triggered the extras…", Modifier.fillMaxWidth(), singleLine = false, minHeight = 70)
                }

                PrimaryButton("Save Day ${s.dayNumber(d)}", Modifier.fillMaxWidth()) {
                    Store.saveCheckin(ctx, date, weight, photos, mood, note, fap)
                    Toast.makeText(ctx, "Day ${s.dayNumber(d)} saved", Toast.LENGTH_SHORT).show()
                    onDone()
                }
                Spacer(Modifier.height(16.dp))
            }
        }

        picking?.let { slot ->
            Sheet(onClose = { picking = null }) {
                Text("Photo ${slot + 1}", style = T.H2)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlineButton("Camera", Modifier.weight(1f), icon = Icons.Rounded.CameraAlt) {
                        target = slot; picking = null
                        try { takePic.launch(Photos.cameraTarget(ctx).second) }
                        catch (e: Exception) { Toast.makeText(ctx, "No camera app found", Toast.LENGTH_SHORT).show() }
                    }
                    OutlineButton("Gallery", Modifier.weight(1f), icon = Icons.Rounded.Image) {
                        target = slot; picking = null
                        pickPic.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryCell(icon: ImageVector, fg: Color, bg: Color, label: String, value: String, sub: String, modifier: Modifier) {
    Column(modifier.clip(RoundedCornerShape(12.dp)).background(bg).padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = fg, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(5.dp))
            Text(label, style = T.Small)
        }
        Text(value, style = T.H2.copy(color = fg, fontSize = 19.sp))
        Text(sub, style = T.Small.copy(fontSize = 11.sp))
    }
}
