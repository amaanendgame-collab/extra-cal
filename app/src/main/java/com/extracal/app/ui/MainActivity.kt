package com.extracal.app.ui

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.extracal.app.data.Steps
import com.extracal.app.data.Store
import com.extracal.app.steps.StepService

class MainActivity : ComponentActivity() {
    companion object {
        const val EXTRA_TAB = "tab"
        const val EXTRA_CHECKIN = "checkin_date"
        const val EXTRA_ROUTE = "route"
    }

    private val pending = mutableStateOf<Intent?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
        )
        Store.init(this)
        Steps.init(this)
        pending.value = intent
        setContent {
            val st by Store.state.collectAsState()
            ExtraCalTheme(st.settings.theme) {
                val view = LocalView.current
                SideEffect {
                    val c = WindowCompat.getInsetsController(window, view)
                    c.isAppearanceLightStatusBars = !C.dark
                    c.isAppearanceLightNavigationBars = !C.dark
                }
                Root(pending)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        pending.value = intent
    }

    override fun onResume() {
        super.onResume()
        // Coming back to the app: re-book reminders and make sure the pedometer is alive and up to date.
        Store.sideEffects(this)
        StepService.ensure(this, flush = true)
    }
}

sealed class Route {
    data object AddExtra : Route()
    data object Settings : Route()
    data class Checkin(val date: String) : Route()
}

@Composable
private fun Root(pending: MutableState<Intent?>) {
    val s by Store.state.collectAsState()
    val tick by Steps.tick.collectAsState()

    Box(Modifier.fillMaxSize().background(C.Card).statusBarsPadding()) {
        if (!s.settings.onboarded) OnboardingScreen() else Main(s, tick, pending)
    }
}

@Composable
private fun Main(s: com.extracal.app.data.AppState, tick: Long, pending: MutableState<Intent?>) {
    run {
        var tab by rememberSaveable { mutableStateOf("today") }
        var route by remember { mutableStateOf<Route?>(null) }

        LaunchedEffect(pending.value) {
            val i = pending.value ?: return@LaunchedEffect
            i.getStringExtra(MainActivity.EXTRA_TAB)?.let { tab = it; route = null }
            i.getStringExtra(MainActivity.EXTRA_CHECKIN)?.let { route = Route.Checkin(it) }
            if (i.getStringExtra(MainActivity.EXTRA_ROUTE) == "add") route = Route.AddExtra
            pending.value = null
        }
        BackHandler(route != null) { route = null }
        BackHandler(route == null && tab != "today") { tab = "today" }

        val steps = remember(tick, s) { Steps.today() }

        when (val r = route) {
            Route.AddExtra -> AddExtraScreen(s, onBack = { route = null })
            Route.Settings -> SettingsScreen(s, onBack = { route = null })
            is Route.Checkin -> CheckinScreen(s, r.date, steps = Steps.get(r.date), onDone = { route = null; tab = "journal" })
            null -> Column(Modifier.fillMaxSize().background(C.Bg)) {
                Box(Modifier.weight(1f)) {
                    when (tab) {
                        "activity" -> ActivityScreen(s, steps)
                        "nofap" -> NoFapScreen(s)
                        "journal" -> JournalScreen(s, onCheckin = { route = Route.Checkin(it) })
                        "analytics" -> AnalyticsScreen(s, steps)
                        else -> TodayScreen(s, steps,
                            onAddExtra = { route = Route.AddExtra },
                            onSettings = { route = Route.Settings },
                            onCheckin = { route = Route.Checkin(it) },
                            onTab = { tab = it })
                    }
                }
                BottomNav(tab) { tab = it }
            }
        }
    }
}

@Composable
private fun BottomNav(tab: String, onTab: (String) -> Unit) {
    val items = listOf(
        Triple("today", "Today", Icons.Rounded.Home),
        Triple("activity", "Activity", Icons.AutoMirrored.Rounded.DirectionsWalk),
        Triple("journal", "Journal", Icons.Rounded.PhotoLibrary),
        Triple("nofap", "NoFap", Icons.Rounded.SelfImprovement),
        Triple("analytics", "Analytics", Icons.Rounded.BarChart)
    )
    Column(Modifier.fillMaxWidth().background(C.Card)) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(C.Border))
        Row(Modifier.fillMaxWidth().navigationBarsPadding().padding(bottom = 6.dp)) {
            items.forEach { (key, label, icon) -> NavItem(label, icon, tab == key, Modifier.weight(1f)) { onTab(key) } }
        }
    }
}

@Composable
private fun NavItem(label: String, icon: ImageVector, on: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val color = if (on) C.Red else C.Text2
    Column(
        modifier.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onClick() },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(Modifier.width(36.dp).height(3.dp).clip(RoundedCornerShape(2.dp)).background(if (on) C.Red else Color.Transparent))
        Spacer(Modifier.height(7.dp))
        Icon(icon, label, tint = color, modifier = Modifier.size(23.dp))
        Spacer(Modifier.height(3.dp))
        Text(label, style = TextStyle(fontFamily = DmSans, fontSize = 11.sp,
            fontWeight = if (on) FontWeight.Bold else FontWeight.Medium, color = color))
    }
}
