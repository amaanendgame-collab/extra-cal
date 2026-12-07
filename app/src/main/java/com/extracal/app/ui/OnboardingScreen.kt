package com.extracal.app.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.extracal.app.data.Calc
import com.extracal.app.data.Day
import com.extracal.app.data.Profile
import com.extracal.app.data.Store
import java.util.Locale
import kotlin.math.roundToInt

/** First launch: your height (for stride / distance), weights, budget and goal, then permissions. */
@Composable
fun OnboardingScreen() {
    val ctx = LocalContext.current
    var name by remember { mutableStateOf("") }
    var height by remember { mutableStateOf(170.0) }
    var weight by remember { mutableStateOf(80.0) }
    var goal by remember { mutableStateOf(72.0) }
    var budget by remember { mutableStateOf(500.0) }
    var stepGoal by remember { mutableStateOf(10000.0) }

    val perms = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        Store.finishOnboarding(ctx,
            Profile(name.trim(), height.roundToInt(), weight, goal, Day.today().toString()),
            budget.roundToInt(), stepGoal.roundToInt())
    }

    Column(
        Modifier.fillMaxSize().background(C.Bg).verticalScroll(rememberScrollState()).imePadding()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Spacer(Modifier.height(8.dp))
        Box(Modifier.size(64.dp).clip(RoundedCornerShape(18.dp)).background(C.Red), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.LocalFireDepartment, null, tint = Color.White, modifier = Modifier.size(34.dp))
        }
        Text("Welcome to Extra Cal", style = T.H1.copy(fontSize = 26.sp))
        Text("Only the food you eat on top of your regular meals gets counted. A few numbers first.", style = T.BodyReg.copy(color = C.Text2))

        Card {
            Label("Your name")
            Spacer(Modifier.height(8.dp))
            Field(name, { name = it }, "Optional", Modifier.fillMaxWidth())
        }
        Card {
            Label("Height")
            Text("Sets your stride length, so steps turn into accurate distance.", style = T.Small)
            Spacer(Modifier.height(12.dp))
            NumberStepper(height, { height = it }, 1.0, 120.0, 230.0, "cm", big = true)
            Spacer(Modifier.height(8.dp))
            val inches = height / 2.54
            Text(
                "≈ ${(inches / 12).toInt()} ft ${(inches % 12).roundToInt()} in · stride ${String.format(Locale.US, "%.0f", Calc.strideMeters(height.roundToInt()) * 100)} cm",
                style = T.SmallBold, modifier = Modifier.fillMaxWidth(), textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }
        Card {
            Label("Current weight")
            Spacer(Modifier.height(10.dp))
            NumberStepper(weight, { weight = it }, 0.1, 30.0, 250.0, "kg", decimals = 1)
            Spacer(Modifier.height(14.dp))
            Label("Goal weight")
            Spacer(Modifier.height(10.dp))
            NumberStepper(goal, { goal = it }, 0.5, 30.0, 250.0, "kg", decimals = 1)
        }
        Card {
            Label("Extra calories allowed per day")
            Text("Food outside breakfast, lunch and dinner. You can change this later.", style = T.Small)
            Spacer(Modifier.height(10.dp))
            NumberStepper(budget, { budget = it }, 50.0, 0.0, 3000.0, "kcal")
            Spacer(Modifier.height(14.dp))
            Label("Daily step goal")
            Spacer(Modifier.height(10.dp))
            NumberStepper(stepGoal, { stepGoal = it }, 500.0, 1000.0, 50000.0, "steps")
        }
        Text("Next, Android will ask to let Extra Cal count your steps and send water reminders. Allow both.",
            style = T.Small, modifier = Modifier.padding(horizontal = 4.dp))
        PrimaryButton("Start", Modifier.fillMaxWidth()) {
            val list = mutableListOf<String>()
            if (Build.VERSION.SDK_INT >= 29) list += Manifest.permission.ACTIVITY_RECOGNITION
            if (Build.VERSION.SDK_INT >= 33) list += Manifest.permission.POST_NOTIFICATIONS
            if (list.isEmpty()) Store.finishOnboarding(ctx,
                Profile(name.trim(), height.roundToInt(), weight, goal, Day.today().toString()),
                budget.roundToInt(), stepGoal.roundToInt())
            else perms.launch(list.toTypedArray())
        }
        Spacer(Modifier.height(24.dp))
    }
}

