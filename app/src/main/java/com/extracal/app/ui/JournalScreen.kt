package com.extracal.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.MonitorWeight
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.extracal.app.data.AppState
import com.extracal.app.data.Calc
import com.extracal.app.data.Day
import com.extracal.app.data.DayLog
import com.extracal.app.data.Fmt
import com.extracal.app.data.Steps
import android.app.DatePickerDialog
import java.time.LocalDate
import java.time.ZoneId

@Composable
fun JournalScreen(s: AppState, onCheckin: (String) -> Unit) {
    val ctx = LocalContext.current
    val today = Day.today()
    val p = s.profile
    val withPhotos = s.days.values.filter { it.hasPhoto }.sortedBy { it.date }
    val entries = s.days.values.filter { it.filed || it.weight != null || it.extras.isNotEmpty() || it.workouts.isNotEmpty() }
        .sortedByDescending { it.date }

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().background(C.Card).padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("My Journey", style = T.H1)
                Text("Day ${s.dayNumber()} · started ${Fmt.dayShort(LocalDate.parse(p.startDate))}", style = T.Small)
            }
            Row(
                Modifier.clip(RoundedCornerShape(20.dp)).background(C.Red).clickable { onCheckin(today.toString()) }
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.Add, null, tint = Color.White, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Today", style = T.Body.copy(color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold))
            }
        }

        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // ---------- progress ----------
            Card(Modifier.fillMaxWidth()) {
                val now = s.currentWeight
                Row {
                    WeightCol("Start", "${Fmt.one(p.startWeight)} kg", C.Text, Alignment.Start, Modifier.weight(1f))
                    WeightCol("Now", "${Fmt.one(now)} kg", C.Red, Alignment.CenterHorizontally, Modifier.weight(1f))
                    WeightCol("Goal", "${Fmt.one(p.goalWeight)} kg", C.Text, Alignment.End, Modifier.weight(1f))
                }
                Spacer(Modifier.height(12.dp))
                val span = p.startWeight - p.goalWeight
                ProgressBar(if (span > 0) ((p.startWeight - now) / span).toFloat() else 0f, C.Green, C.GreenTint)
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val lost = p.startWeight - now
                    Pill("${Fmt.signed(-lost)} kg in ${s.dayNumber()} days", if (lost >= 0) C.GreenTint else C.RedTint,
                        if (lost >= 0) C.Green else C.Red, Icons.Rounded.Check)
                    Spacer(Modifier.weight(1f))
                    Text("${Fmt.one((now - p.goalWeight).coerceAtLeast(0.0))} kg to go", style = T.SmallBold)
                }
            }

            // ---------- edit any day ----------
            Card(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Edit a day", style = T.H2)
                        Text("Add or change photos, weight, mood and notes for any day", style = T.Small)
                    }
                    Row(
                        Modifier.clip(RoundedCornerShape(10.dp)).background(C.RedTint).clickable {
                            val start = LocalDate.parse(p.startDate)
                            val pick = DatePickerDialog(ctx, { _, y, m, dd -> onCheckin(LocalDate.of(y, m + 1, dd).toString()) },
                                today.year, today.monthValue - 1, today.dayOfMonth)
                            pick.datePicker.maxDate = today.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
                            if (!start.isAfter(today)) pick.datePicker.minDate = start.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
                            pick.show()
                        }.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.CalendarMonth, null, tint = C.Red, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Pick date", style = T.SmallBold.copy(color = C.Red))
                    }
                }
                Spacer(Modifier.height(12.dp))
                val start = LocalDate.parse(p.startDate)
                val recent = (0L..13L).map { today.minusDays(it) }.filter { !it.isBefore(start) }
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    recent.forEach { d ->
                        val log = s.day(d.toString())
                        Column(
                            Modifier.width(56.dp).clip(RoundedCornerShape(12.dp))
                                .background(if (log.filed) C.RedTint else C.Bg)
                                .clickable { onCheckin(d.toString()) }.padding(vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(if (d == today) "Today" else Fmt.wk(d), style = T.Tiny.copy(color = if (log.filed) C.Red else C.Text3))
                            Text("${d.dayOfMonth}", style = T.H2.copy(color = if (log.filed) C.Red else C.Text))
                            Text(if (log.filed) "✓ filed" else "Day ${s.dayNumber(d)}", style = T.Tiny.copy(fontSize = 9.sp, color = if (log.filed) C.Red else C.Text3))
                        }
                    }
                }
            }

            // ---------- photo wall ----------
            if (withPhotos.isNotEmpty()) {
                SectionHeader("Photo wall")
                val tiles = withPhotos.reversed()
                (listOf<DayLog?>(null) + tiles).chunked(2).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        row.forEach { d ->
                            if (d == null) {
                                Column(
                                    Modifier.weight(1f).height(220.dp).clip(RoundedCornerShape(14.dp)).background(C.RedTint)
                                        .clickable { onCheckin(today.toString()) },
                                    verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(Icons.Rounded.CameraAlt, null, tint = C.Red, modifier = Modifier.size(30.dp))
                                    Spacer(Modifier.height(6.dp))
                                    Text("Add Day ${s.dayNumber()}", style = T.Body.copy(color = C.Red))
                                }
                            } else {
                                BigPhoto(d, "Day ${s.dayNumber(LocalDate.parse(d.date))}", Modifier.weight(1f).height(220.dp).clickable { onCheckin(d.date) })
                            }
                        }
                        if (row.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }

            // ---------- entries ----------
            SectionHeader("Entries")
            if (entries.isEmpty()) Card(Modifier.fillMaxWidth()) {
                Text("Your first entry appears after tonight's check-in.", style = T.Small)
            }
            entries.forEach { d -> EntryCard(s, d) { onCheckin(d.date) } }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun WeightCol(label: String, value: String, color: Color, align: Alignment.Horizontal, modifier: Modifier) {
    Column(modifier, horizontalAlignment = align) {
        Text(label, style = T.Small.copy(fontSize = 11.sp))
        Text(value, style = T.H2.copy(fontWeight = FontWeight.ExtraBold, color = color))
    }
}

@Composable
private fun BigPhoto(d: DayLog?, label: String, modifier: Modifier) {
    Box(modifier.clip(RoundedCornerShape(14.dp))) {
        PhotoBox(d?.photo(0) ?: d?.photo(1), Modifier.fillMaxSize()) {
            Icon(Icons.Rounded.Person, null, tint = Color.White, modifier = Modifier.size(72.dp))
        }
        Text(label, style = T.Tiny.copy(color = Color.White, fontSize = 11.sp),
            modifier = Modifier.align(Alignment.BottomStart).padding(8.dp).clip(RoundedCornerShape(20.dp))
                .background(Color.Black.copy(alpha = 0.55f)).padding(horizontal = 8.dp, vertical = 4.dp))
    }
}

@Composable
private fun EntryCard(s: AppState, d: DayLog, onClick: () -> Unit) {
    val date = LocalDate.parse(d.date)
    val prev = s.days.values.filter { it.date < d.date && it.weight != null }.maxByOrNull { it.date }?.weight ?: s.profile.startWeight
    val steps = Steps.get(d.date)
    Card(Modifier.fillMaxWidth(), onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(
                Modifier.size(52.dp, 56.dp).clip(RoundedCornerShape(12.dp)).background(C.RedTint),
                verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("${date.dayOfMonth}", style = T.H1.copy(color = C.Red, fontSize = 20.sp))
                Text(Fmt.monthUp(date), style = T.Tiny.copy(color = C.Red))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("Day ${s.dayNumber(date)} · ${Fmt.weekday(date)}", style = T.Body)
                d.weight?.let { w ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.MonitorWeight, null, tint = C.Text2, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("${Fmt.one(w)} kg ", style = T.SmallBold.copy(color = C.Text))
                        Text(Fmt.signed(w - prev), style = T.SmallBold.copy(color = if (w <= prev) C.Green else C.Red))
                    }
                } ?: Text(if (d.filed) "Filed" else "Not filed yet · tap to fill", style = T.Small)
            }
            d.mood?.let { m ->
                val good = m == "Great" || m == "Okay"
                Pill(m, if (good) C.GreenTint else C.RedTint, if (good) C.Green else C.Red)
            }
            Spacer(Modifier.width(6.dp))
            Icon(Icons.Rounded.Edit, "Edit", tint = C.Text3, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.height(10.dp))
        val over = d.extraKcal > s.settings.budget
        val burned = Calc.burned(d, steps, d.weight ?: s.currentWeight)
        FlowRowSimple(listOf(
            Triple("Extras ${Fmt.int(d.extraKcal)} kcal", if (over) C.RedTint else C.Bg, if (over) C.Red else C.Text),
            Triple("Burned ${Fmt.int(burned)}", C.OrangeTint, C.Orange),
            Triple("${Fmt.int(steps)} steps", C.GreenTint, C.Green),
            Triple("Water ${d.water}/${s.settings.waterGoal}", C.WaterTint, C.Water)
        ))
        if (d.note.isNotBlank()) {
            Spacer(Modifier.height(10.dp))
            Text(d.note, style = T.BodyReg.copy(fontSize = 13.sp, lineHeight = 19.sp))
        }
        if (d.hasPhoto) {
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(0, 1).forEach { i ->
                    d.photo(i)?.let { path ->
                        Box(Modifier.weight(1f).height(220.dp).clip(RoundedCornerShape(12.dp))) {
                            PhotoBox(path, Modifier.fillMaxSize())
                        }
                    }
                }
            }
        }
    }
}

/** Two pills per row; enough for the four stats. */
@Composable
private fun FlowRowSimple(items: List<Triple<String, Color, Color>>) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        items.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                row.forEach { (t, bg, fg) ->
                    Text(t, style = T.SmallBold.copy(color = fg, fontSize = 11.sp),
                        modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(bg).padding(horizontal = 10.dp, vertical = 5.dp))
                }
            }
        }
    }
}
