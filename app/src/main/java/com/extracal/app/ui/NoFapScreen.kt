package com.extracal.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.extracal.app.data.AppState
import com.extracal.app.data.Day
import com.extracal.app.data.Fmt
import com.extracal.app.data.NoFap
import com.extracal.app.data.Store
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit

@Composable
fun NoFapScreen(s: AppState) {
    val ctx = LocalContext.current
    val today = Day.today()
    val since = NoFap.daysSince(s, today)
    val last = NoFap.last(s, today)
    val next = NoFap.nextOk(s, today)
    val gaps = NoFap.gaps(s, today)
    val start = LocalDate.parse(s.profile.startDate)
    var sel by remember { mutableStateOf(today) }

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().background(C.Card).padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("NoFap", style = T.H1)
                Text("Goal: at least ${NoFap.GAP} days between each time", style = T.Small)
            }
            Pill("${NoFap.GAP}-day gap", C.RedTint, C.Red, Icons.Rounded.Schedule)
        }

        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // ---------- current streak ----------
            val done = since >= NoFap.GAP
            Card(Modifier.fillMaxWidth(), padding = 20.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Ring(since / NoFap.GAP.toFloat(), if (done) C.Green else C.Red, if (done) C.GreenTint else C.RedTint, 136.dp, 13.dp) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("$since", style = T.Huge.copy(fontSize = 42.sp, color = if (done) C.Green else C.Red))
                            Text(if (since == 1) "day clean" else "days clean", style = T.Small)
                        }
                    }
                    Spacer(Modifier.width(18.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        when {
                            last == null -> {
                                Text("No relapse logged", style = T.H2)
                                Text("Counting from ${Fmt.dayShort(start)}. Answer every night so the streak stays honest.", style = T.Small)
                            }
                            !done -> {
                                Text("${NoFap.GAP - since} more day${if (NoFap.GAP - since == 1) "" else "s"}", style = T.H2.copy(color = C.Red))
                                Text("to keep your ${NoFap.GAP}-day gap. Earliest OK: ${next?.let { Fmt.dayFull(it) } ?: "—"}", style = T.Small)
                            }
                            else -> {
                                Text("Gap kept ✓", style = T.H2.copy(color = C.Green))
                                Text("${NoFap.GAP}+ days since ${Fmt.dayShort(last)}. Every extra day is a bonus.", style = T.Small)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                ProgressBar(since / NoFap.GAP.toFloat(), if (done) C.Green else C.Red, if (done) C.GreenTint else C.RedTint)
                Spacer(Modifier.height(6.dp))
                Row {
                    Text("Last: ${last?.let { Fmt.dayShort(it) } ?: "none"}", style = T.Small, modifier = Modifier.weight(1f))
                    Text("Day $since of ${NoFap.GAP}", style = T.SmallBold)
                }
            }

            // ---------- log a day ----------
            Card(Modifier.fillMaxWidth()) {
                Text("Log a day", style = T.H2)
                Text("Answered every night in the 12 AM check-in too", style = T.Small)
                Spacer(Modifier.height(12.dp))
                val days = (0L..6L).map { today.minusDays(it) }.filter { !it.isBefore(start) }
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    days.forEach { d ->
                        val v = s.day(d.toString()).fap
                        val on = d == sel
                        Column(
                            Modifier.width(54.dp).clip(RoundedCornerShape(12.dp))
                                .background(if (on) C.Text else C.Bg)
                                .clickable { sel = d }.padding(vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(if (d == today) "Today" else Fmt.wk(d), style = T.Tiny.copy(color = if (on) Color.White else C.Text3))
                            Text("${d.dayOfMonth}", style = T.H2.copy(color = if (on) Color.White else C.Text))
                            Box(Modifier.size(8.dp).clip(RoundedCornerShape(4.dp)).background(
                                when { v == null -> Color.Transparent; v > 0 -> C.Red; else -> C.Green }))
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                Text(if (sel == today) "Today" else Fmt.dayFull(sel), style = T.Body)
                Spacer(Modifier.height(8.dp))
                FapPicker(s.day(sel.toString()).fap, NoFap.gapBefore(s, sel)) { Store.setFap(ctx, sel.toString(), it) }
            }

            // ---------- stats ----------
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatTile("Current", "$since d", if (done) C.Green else C.Red, Modifier.weight(1f))
                StatTile("Longest", "${NoFap.longest(s, today)} d", C.Green, Modifier.weight(1f))
                StatTile("Gaps kept", if (gaps.isEmpty()) "—" else "${gaps.count { it.kept }}/${gaps.size}", C.Purple, Modifier.weight(1f))
            }
            val month = s.days.values.filter { it.date.startsWith(today.toString().take(7)) && (it.fap ?: 0) > 0 }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatTile("This month", "${month.size} day${if (month.size == 1) "" else "s"}", C.Red, Modifier.weight(1f))
                StatTile("Avg gap", if (gaps.isEmpty()) "—" else "${Fmt.one(gaps.map { it.days }.average())} d", C.Water, Modifier.weight(1f))
                StatTile("Answered", "${s.days.values.count { it.fap != null }} days", C.Text2, Modifier.weight(1f))
            }

            // ---------- calendar ----------
            Card(Modifier.fillMaxWidth()) {
                Text("Last 8 weeks", style = T.H2)
                Spacer(Modifier.height(12.dp))
                val firstMonday = today.minusWeeks(7).with(DayOfWeek.MONDAY)
                Row(Modifier.fillMaxWidth()) {
                    listOf("M", "T", "W", "T", "F", "S", "S").forEach {
                        Text(it, style = T.Tiny, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                    }
                }
                Spacer(Modifier.height(6.dp))
                for (w in 0 until 8) {
                    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                        for (dIdx in 0 until 7) {
                            val d = firstMonday.plusDays((w * 7 + dIdx).toLong())
                            val v = s.day(d.toString()).fap
                            val future = d.isAfter(today)
                            val bg = when {
                                future -> Color.Transparent
                                v == null -> C.Bg
                                v > 0 -> C.Red
                                else -> C.GreenTint
                            }
                            Box(Modifier.weight(1f).padding(horizontal = 3.dp).aspectRatio(1f).clip(RoundedCornerShape(8.dp)).background(bg)
                                .then(if (d == today) Modifier.border(1.5.dp, C.Text, RoundedCornerShape(8.dp)) else Modifier)
                                .clickable(enabled = !future && !d.isBefore(start)) { sel = d },
                                contentAlignment = Alignment.Center) {
                                if (!future) Text("${d.dayOfMonth}", style = T.Tiny.copy(fontSize = 10.sp,
                                    color = when { v != null && v > 0 -> Color.White; v == 0 -> C.Green; else -> C.Text3 }))
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    LegendDot(C.GreenTint, "Clean")
                    LegendDot(C.Red, "Yes")
                    LegendDot(C.Bg, "Not answered")
                }
            }

            // ---------- history ----------
            val yes = NoFap.yesDays(s, today).reversed()
            Card(Modifier.fillMaxWidth()) {
                Text("History", style = T.H2)
                Spacer(Modifier.height(6.dp))
                if (yes.isEmpty()) Text("Nothing logged yet.", style = T.Small)
                yes.forEachIndexed { i, d ->
                    if (i > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(C.Border))
                    val prev = yes.getOrNull(i + 1)
                    val gap = prev?.let { ChronoUnit.DAYS.between(it, d).toInt() }
                    Row(Modifier.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(Fmt.dayFull(d), style = T.Body)
                            val times = s.day(d.toString()).fap ?: 1
                            Text("$times time${if (times == 1) "" else "s"}", style = T.Small)
                        }
                        when {
                            gap == null -> Pill("first logged", C.Bg, C.Text2)
                            gap >= NoFap.GAP -> Pill("$gap-day gap", C.GreenTint, C.Green, Icons.Rounded.Check)
                            else -> Pill("only $gap day${if (gap == 1) "" else "s"}", C.RedTint, C.Red, Icons.Rounded.Close)
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

/** No / Yes answer with a count. Warns when a Yes would break the 7-day gap. */
@Composable
fun FapPicker(value: Int?, gapBefore: Int?, onChange: (Int?) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        val no = value == 0
        val yes = value != null && value > 0
        Box(
            Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(if (no) C.Green else C.GreenTint)
                .clickable { onChange(if (no) null else 0) }.padding(vertical = 14.dp),
            contentAlignment = Alignment.Center
        ) { Text("No · clean", style = T.Body.copy(color = if (no) Color.White else C.Green, fontWeight = FontWeight.Bold)) }
        Box(
            Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(if (yes) C.Red else C.RedTint)
                .clickable { onChange(if (yes) null else 1) }.padding(vertical = 14.dp),
            contentAlignment = Alignment.Center
        ) { Text("Yes", style = T.Body.copy(color = if (yes) Color.White else C.Red, fontWeight = FontWeight.Bold)) }
    }
    if (value != null && value > 0) {
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("How many times?", style = T.BodyReg, modifier = Modifier.weight(1f))
            Row(
                Modifier.clip(RoundedCornerShape(10.dp)).background(C.RedTint).border(1.dp, C.Red, RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("−", style = T.H1.copy(color = C.Red), modifier = Modifier.clickable { onChange((value - 1).coerceAtLeast(1)) }.padding(horizontal = 6.dp))
                Text("$value", style = T.H2.copy(color = C.Red), modifier = Modifier.padding(horizontal = 10.dp))
                Text("+", style = T.H1.copy(color = C.Red), modifier = Modifier.clickable { onChange((value + 1).coerceAtMost(10)) }.padding(horizontal = 6.dp))
            }
        }
        if (gapBefore != null && gapBefore < NoFap.GAP) {
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(C.RedTint).padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Warning, null, tint = C.Red, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
                Text("Only $gapBefore day${if (gapBefore == 1) "" else "s"} since the last time. Goal is ${NoFap.GAP}+.",
                    style = T.Small.copy(color = C.Red))
            }
        }
    }
}

@Composable
private fun StatTile(label: String, value: String, color: Color, modifier: Modifier) {
    Card(modifier, padding = 12.dp) {
        Text(label, style = T.Small.copy(fontSize = 11.sp))
        Spacer(Modifier.height(2.dp))
        Text(value, style = T.H2.copy(color = color, fontWeight = FontWeight.ExtraBold))
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(10.dp).clip(RoundedCornerShape(3.dp)).background(color).border(1.dp, C.Border, RoundedCornerShape(3.dp)))
        Spacer(Modifier.width(5.dp))
        Text(label, style = T.Tiny.copy(color = C.Text2))
    }
}
