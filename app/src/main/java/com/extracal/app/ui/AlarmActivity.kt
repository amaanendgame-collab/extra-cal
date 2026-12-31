package com.extracal.app.ui

import android.app.KeyguardManager
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.extracal.app.alarm.AlarmScheduler
import com.extracal.app.alarm.AlarmService
import com.extracal.app.data.Day
import com.extracal.app.data.Fmt
import com.extracal.app.data.Store
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/** The 12 AM full-screen alarm, shown over the lock screen. */
class AlarmActivity : ComponentActivity() {
    private val date = mutableStateOf(Day.today().toString())
    private var test = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON)
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        enableEdgeToEdge()
        Store.init(this)
        read(intent)
        setContent { ExtraCalTheme(Store.now.settings.theme) { AlarmPage() } }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        read(intent)
    }

    private fun read(i: Intent) {
        date.value = i.getStringExtra(AlarmScheduler.EXTRA_DATE) ?: Day.today().toString()
        test = i.getBooleanExtra(AlarmScheduler.EXTRA_TEST, false)
    }

    private fun openCheckin() {
        AlarmService.stop(this)
        val i = Intent(this, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            .putExtra(MainActivity.EXTRA_CHECKIN, date.value)
        val km = getSystemService(KeyguardManager::class.java)
        if (km.isKeyguardLocked) {
            km.requestDismissKeyguard(this, object : KeyguardManager.KeyguardDismissCallback() {
                override fun onDismissSucceeded() { startActivity(i); finish() }
            })
        } else {
            startActivity(i)
            finish()
        }
    }

    private fun snooze() {
        AlarmService.stop(this)
        if (!test) AlarmScheduler.snoozeCheckin(this, date.value)
        finish()
    }

    private fun dismiss() {
        AlarmService.stop(this)
        finish()
    }

    @Composable
    private fun AlarmPage() {
        BackHandler { dismiss() }
        var now by remember { mutableStateOf(LocalTime.now()) }
        LaunchedEffect(Unit) { while (true) { now = LocalTime.now(); delay(1000) } }
        val pulse by rememberInfiniteTransition(label = "pulse").animateFloat(
            1f, 1.08f, infiniteRepeatable(tween(700), RepeatMode.Reverse), label = "scale")
        val d = LocalDate.parse(date.value)
        val dayN = Store.now.dayNumber(d)

        Box(
            Modifier.fillMaxSize().background(Brush.linearGradient(listOf(C.Red, Color(0xFF8A1220))))
                .systemBarsPadding().padding(24.dp)
        ) {
            Column(Modifier.fillMaxWidth().padding(top = 70.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    Modifier.size(128.dp).scale(pulse).clip(CircleShape).background(Color.White.copy(alpha = 0.15f))
                        .border(10.dp, Color.White.copy(alpha = 0.25f), CircleShape),
                    contentAlignment = Alignment.Center
                ) { Icon(Icons.Rounded.Alarm, null, tint = Color.White, modifier = Modifier.size(58.dp)) }
                Spacer(Modifier.height(24.dp))
                Text(now.format(DateTimeFormatter.ofPattern("h:mm", Locale.ENGLISH)),
                    style = T.Huge.copy(color = Color.White, fontSize = 76.sp, lineHeight = 80.sp, fontWeight = FontWeight.Bold))
                Text(now.format(DateTimeFormatter.ofPattern("a", Locale.ENGLISH)).uppercase() + " · " + Fmt.dayFull(LocalDate.now()),
                    style = T.Body.copy(color = Color.White.copy(alpha = 0.85f), fontWeight = FontWeight.Medium))
                Spacer(Modifier.height(28.dp))
                Text("Time to file today", style = T.H1.copy(color = Color.White, fontSize = 24.sp))
                Spacer(Modifier.height(8.dp))
                Text("Add your photo, weight and how Day $dayN went. Takes about a minute.",
                    style = T.BodyReg.copy(color = Color.White.copy(alpha = 0.85f), fontSize = 15.sp, lineHeight = 22.sp),
                    textAlign = TextAlign.Center, modifier = Modifier.padding(horizontal = 24.dp))
            }
            Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color.White).clickable { openCheckin() }.padding(vertical = 17.dp),
                    contentAlignment = Alignment.Center
                ) { Text("Open check-in", style = T.H2.copy(color = C.Red)) }
                Spacer(Modifier.height(12.dp))
                Box(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).border(1.5.dp, Color.White.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
                        .clickable { snooze() }.padding(vertical = 16.dp),
                    contentAlignment = Alignment.Center
                ) { Text("Snooze 10 min", style = T.H2.copy(color = Color.White, fontWeight = FontWeight.SemiBold)) }
                Spacer(Modifier.height(14.dp))
                Text("Dismiss", style = T.Body.copy(color = Color.White.copy(alpha = 0.75f)), modifier = Modifier.clickable { dismiss() }.padding(8.dp))
            }
        }
    }
}
