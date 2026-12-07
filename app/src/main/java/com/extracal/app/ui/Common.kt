package com.extracal.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale
import kotlin.math.roundToInt

/** White top bar with a back arrow and title. */
@Composable
fun TopBar(title: String, onBack: () -> Unit, right: @Composable RowScope.() -> Unit = {}) {
    Row(
        Modifier.fillMaxWidth().background(C.Card).padding(horizontal = 8.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(44.dp).clip(RoundedCornerShape(22.dp)).clickable { onBack() }, contentAlignment = Alignment.Center) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = C.Text)
        }
        Text(title, style = T.H2.copy(fontSize = 19.sp), modifier = Modifier.weight(1f).padding(start = 4.dp))
        right()
    }
}

/** Plain text field in the app's style. */
@Composable
fun Field(
    value: String,
    onChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    keyboard: KeyboardType = KeyboardType.Text,
    singleLine: Boolean = true,
    minHeight: Int = 0
) {
    Box(
        modifier.clip(RoundedCornerShape(12.dp)).background(C.Bg).border(1.dp, C.Border, RoundedCornerShape(12.dp))
            .padding(horizontal = 14.dp, vertical = 13.dp).heightIn(min = minHeight.dp)
    ) {
        if (value.isEmpty()) Text(placeholder, style = T.BodyReg.copy(color = C.Text3))
        BasicTextField(
            value = value, onValueChange = onChange, singleLine = singleLine,
            textStyle = T.BodyReg.copy(fontSize = 15.sp), cursorBrush = SolidColor(C.Red),
            keyboardOptions = KeyboardOptions(keyboardType = keyboard),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

/** − value + with the middle editable. */
@Composable
fun NumberStepper(
    value: Double,
    onChange: (Double) -> Unit,
    step: Double,
    min: Double,
    max: Double,
    unit: String,
    decimals: Int = 0,
    big: Boolean = false
) {
    fun fmt(v: Double) = if (decimals == 0) v.roundToInt().toString() else String.format(Locale.US, "%.${decimals}f", v)
    var text by remember(value) { mutableStateOf(fmt(value)) }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center, modifier = Modifier.fillMaxWidth()) {
        IconCircle(Icons.Rounded.Remove, C.Text, C.Bg, size = 44.dp) { onChange((value - step).coerceIn(min, max)) }
        Spacer(Modifier.width(16.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            BasicTextField(
                value = text,
                onValueChange = { t ->
                    text = t
                    t.replace(",", ".").toDoubleOrNull()?.let { if (it in min..max) onChange(it) }
                },
                singleLine = true,
                textStyle = TextStyle(fontFamily = DmSans, fontWeight = FontWeight.ExtraBold, fontSize = if (big) 38.sp else 26.sp,
                    color = C.Text, textAlign = TextAlign.Center),
                cursorBrush = SolidColor(C.Red),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.width(if (big) 110.dp else 86.dp)
            )
            Text(unit, style = T.Body.copy(color = C.Text2), modifier = Modifier.padding(bottom = if (big) 8.dp else 4.dp))
        }
        Spacer(Modifier.width(16.dp))
        IconCircle(Icons.Rounded.Add, Color.White, C.Red, size = 44.dp) { onChange((value + step).coerceIn(min, max)) }
    }
}

@Composable
fun Label(text: String, modifier: Modifier = Modifier) = Text(text, style = T.Body, modifier = modifier)
