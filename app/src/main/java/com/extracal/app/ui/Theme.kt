package com.extracal.app.ui

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.extracal.app.R
import com.extracal.app.data.Photos
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Zomato-style palette, same as the Figma file. Switches between light and dark with [dark]. */
object C {
    /** Set by [ExtraCalTheme]; reading any colour below inside a composable redraws it when this changes. */
    var dark by mutableStateOf(false)
    private fun c(light: Long, night: Long) = Color(if (dark) night else light)

    val Red get() = c(0xFFE23744, 0xFFEF4F5C)
    val RedDark get() = c(0xFFB81B2B, 0xFF9E1626)
    val RedTint get() = c(0xFFFDECEE, 0xFF3A1A1F)
    val Text get() = c(0xFF1C1C1C, 0xFFF2F2F4)
    val Text2 get() = c(0xFF696969, 0xFFA9A9B1)
    val Text3 get() = c(0xFF9C9C9C, 0xFF74747C)
    val Bg get() = c(0xFFF4F5F7, 0xFF111114)
    val Card get() = c(0xFFFFFFFF, 0xFF1D1D22)
    val Border get() = c(0xFFE8E8E8, 0xFF2D2D34)
    val Green get() = c(0xFF24963F, 0xFF3CC35F)
    val GreenTint get() = c(0xFFE9F6EC, 0xFF14301D)
    val Water get() = c(0xFF2F80ED, 0xFF5B9CF2)
    val WaterTint get() = c(0xFFEAF2FD, 0xFF15263F)
    val Orange get() = c(0xFFF2994A, 0xFFF5A75F)
    val OrangeTint get() = c(0xFFFEF3E8, 0xFF392815)
    val Purple get() = c(0xFF7B61FF, 0xFF9C87FF)
    val PurpleTint get() = c(0xFFF0EDFF, 0xFF241F40)
}

val DmSans = FontFamily(
    Font(R.font.dmsans_light, FontWeight.Light),
    Font(R.font.dmsans_regular, FontWeight.Normal),
    Font(R.font.dmsans_medium, FontWeight.Medium),
    Font(R.font.dmsans_semibold, FontWeight.SemiBold),
    Font(R.font.dmsans_bold, FontWeight.Bold),
    Font(R.font.dmsans_extrabold, FontWeight.ExtraBold)
)

object T {
    private fun s(size: Int, w: FontWeight, color: Color = C.Text, lh: Int = size + 6) =
        TextStyle(fontFamily = DmSans, fontWeight = w, fontSize = size.sp, lineHeight = lh.sp, color = color)
    val Huge get() = s(48, FontWeight.ExtraBold, C.Text, 52)
    val Big get() = s(30, FontWeight.ExtraBold, C.Text, 34)
    val H1 get() = s(22, FontWeight.ExtraBold)
    val H2 get() = s(17, FontWeight.Bold)
    val Body get() = s(15, FontWeight.SemiBold)
    val BodyReg get() = s(14, FontWeight.Normal, C.Text, 20)
    val Small get() = s(12, FontWeight.Normal, C.Text2, 16)
    val SmallBold get() = s(12, FontWeight.SemiBold, C.Text2, 16)
    val Tiny get() = s(10, FontWeight.Bold, C.Text3, 13)
    val Overline get() = TextStyle(fontFamily = DmSans, fontWeight = FontWeight.SemiBold, fontSize = 11.sp, letterSpacing = 1.3.sp, color = C.Text3)
}

@Composable
fun ExtraCalTheme(mode: String = "system", content: @Composable () -> Unit) {
    val dark = when (mode) {
        "dark" -> true
        "light" -> false
        else -> isSystemInDarkTheme()
    }
    C.dark = dark
    MaterialTheme(
        colorScheme = if (dark) darkColorScheme(primary = C.Red, onPrimary = Color.White, background = C.Bg, surface = C.Card,
            onSurface = C.Text, secondary = C.Red)
        else lightColorScheme(primary = C.Red, onPrimary = Color.White, background = C.Bg, surface = C.Card,
            onSurface = C.Text, secondary = C.Red),
        content = content
    )
}

@Composable
fun Card(
    modifier: Modifier = Modifier,
    color: Color = C.Card,
    padding: Dp = 16.dp,
    radius: Dp = 16.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(radius)
    Column(
        modifier
            .shadow(3.dp, shape, ambientColor = Color(0x22000000), spotColor = Color(0x22000000))
            .clip(shape)
            .background(color)
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
            .padding(padding),
        content = content
    )
}

/** Zomato-style "—— EXTRAS LOGGED TODAY ——" header. */
@Composable
fun SectionHeader(text: String, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f).height(1.dp).background(C.Border))
        Text(text.uppercase(), style = T.Overline, modifier = Modifier.padding(horizontal = 10.dp))
        Box(Modifier.weight(1f).height(1.dp).background(C.Border))
    }
}

@Composable
fun Chip(label: String, on: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier
            .clip(RoundedCornerShape(20.dp))
            .background(if (on) C.RedTint else C.Card)
            .border(1.dp, if (on) C.Red else C.Border, RoundedCornerShape(20.dp))
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, style = TextStyle(fontFamily = DmSans, fontSize = 13.sp,
            fontWeight = if (on) FontWeight.SemiBold else FontWeight.Medium, color = if (on) C.Red else C.Text))
    }
}

@Composable
fun PrimaryButton(label: String, modifier: Modifier = Modifier, enabled: Boolean = true, icon: ImageVector? = null, onClick: () -> Unit) {
    Row(
        modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (enabled) C.Red else C.Red.copy(alpha = 0.4f))
            .clickable(enabled = enabled) { onClick() }
            .padding(vertical = 15.dp, horizontal = 16.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(icon, null, tint = Color.White, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
        }
        Text(label, style = TextStyle(fontFamily = DmSans, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, color = Color.White))
    }
}

@Composable
fun OutlineButton(label: String, modifier: Modifier = Modifier, icon: ImageVector? = null, color: Color = C.Red, onClick: () -> Unit) {
    Row(
        modifier
            .clip(RoundedCornerShape(12.dp))
            .border(BorderStroke(1.5.dp, color), RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(vertical = 14.dp, horizontal = 16.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(icon, null, tint = color, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
        }
        Text(label, style = TextStyle(fontFamily = DmSans, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = color))
    }
}

/** Zomato's white "ADD +" button with a red outline. */
@Composable
fun AddButton(label: String = "ADD", onClick: () -> Unit) {
    Row(
        Modifier
            .shadow(2.dp, RoundedCornerShape(8.dp))
            .clip(RoundedCornerShape(8.dp))
            .background(C.Card)
            .border(1.dp, C.Red, RoundedCornerShape(8.dp))
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = TextStyle(fontFamily = DmSans, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, color = C.Red))
        Text(" +", style = TextStyle(fontFamily = DmSans, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = C.Red))
    }
}

@Composable
fun IconCircle(icon: ImageVector, tint: Color, bg: Color, size: Dp = 40.dp, iconSize: Dp = 20.dp, onClick: (() -> Unit)? = null) {
    Box(
        Modifier.size(size).clip(CircleShape).background(bg)
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier),
        contentAlignment = Alignment.Center
    ) { Icon(icon, null, tint = tint, modifier = Modifier.size(iconSize)) }
}

@Composable
fun Pill(text: String, bg: Color, fg: Color, icon: ImageVector? = null, modifier: Modifier = Modifier) {
    Row(
        modifier.clip(RoundedCornerShape(20.dp)).background(bg).padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(icon, null, tint = fg, modifier = Modifier.size(13.dp))
            Spacer(Modifier.width(4.dp))
        }
        Text(text, style = TextStyle(fontFamily = DmSans, fontWeight = FontWeight.SemiBold, fontSize = 11.sp, color = fg))
    }
}

/** Initials tile used instead of food photos. */
@Composable
fun Initials(name: String, bg: Color, fg: Color, size: Dp = 48.dp) {
    val ini = name.split(" ", "-", "(").filter { it.isNotBlank() && it[0].isLetterOrDigit() }.take(2)
        .joinToString("") { it.first().uppercase() }.ifBlank { "•" }
    Box(Modifier.size(size).clip(RoundedCornerShape(12.dp)).background(bg), contentAlignment = Alignment.Center) {
        Text(ini, style = TextStyle(fontFamily = DmSans, fontWeight = FontWeight.Bold, fontSize = (size.value * 0.32f).sp, color = fg))
    }
}

/** Picks a stable tint for a name, so the same food always gets the same colour. */
fun tintFor(name: String): Pair<Color, Color> {
    val pairs = listOf(C.RedTint to C.Red, C.OrangeTint to C.Orange, C.GreenTint to C.Green, C.WaterTint to C.Water, C.PurpleTint to C.Purple)
    return pairs[(name.hashCode() and 0x7fffffff) % pairs.size]
}

@Composable
fun ProgressBar(fraction: Float, color: Color, track: Color, modifier: Modifier = Modifier, height: Dp = 8.dp) {
    Box(modifier.fillMaxWidth().height(height).clip(RoundedCornerShape(height / 2)).background(track)) {
        Box(Modifier.fillMaxWidth(fraction.coerceIn(0f, 1f)).fillMaxHeight().clip(RoundedCornerShape(height / 2)).background(color))
    }
}

@Composable
fun Ring(fraction: Float, color: Color, track: Color, size: Dp, stroke: Dp = 12.dp, content: @Composable BoxScope.() -> Unit) {
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val sw = stroke.toPx()
            val d = this.size.minDimension - sw
            val tl = Offset(sw / 2, sw / 2)
            drawArc(track, 0f, 360f, false, tl, Size(d, d), style = Stroke(sw))
            drawArc(color, -90f, 360f * fraction.coerceIn(0f, 1f), false, tl, Size(d, d), style = Stroke(sw, cap = StrokeCap.Round))
        }
        content()
    }
}

@Composable
fun Toggle(on: Boolean, onChange: (Boolean) -> Unit) {
    Switch(
        checked = on, onCheckedChange = onChange,
        colors = SwitchDefaults.colors(checkedTrackColor = C.Red, checkedThumbColor = Color.White,
            uncheckedTrackColor = C.Border, uncheckedThumbColor = Color.White, uncheckedBorderColor = C.Border)
    )
}

/** Two-way segmented switch, e.g. Steps | Distance. */
@Composable
fun Segmented(options: List<String>, selected: Int, modifier: Modifier = Modifier, small: Boolean = false, onSelect: (Int) -> Unit) {
    Row(modifier.clip(RoundedCornerShape(12.dp)).background(C.Bg).padding(3.dp)) {
        options.forEachIndexed { i, o ->
            val on = i == selected
            Box(
                Modifier.weight(1f).clip(RoundedCornerShape(10.dp)).background(if (on) C.Red else Color.Transparent)
                    .clickable { onSelect(i) }.padding(vertical = if (small) 6.dp else 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(o, style = TextStyle(fontFamily = DmSans, fontSize = if (small) 12.sp else 14.sp,
                    fontWeight = if (on) FontWeight.Bold else FontWeight.Medium, color = if (on) Color.White else C.Text2),
                    textAlign = TextAlign.Center)
            }
        }
    }
}

/** A journal photo loaded off the main thread; shows a placeholder while loading or when empty. */
@Composable
fun PhotoBox(path: String?, modifier: Modifier, maxPx: Int = 900, placeholder: @Composable BoxScope.() -> Unit = {}) {
    val bmp by produceState<Bitmap?>(null, path) {
        value = if (path.isNullOrBlank()) null else withContext(Dispatchers.IO) { Photos.load(path, maxPx) }
    }
    Box(modifier.background(Brush.linearGradient(listOf(Color(0xFFDADAE0), Color(0xFFB5B5BE)))), contentAlignment = Alignment.Center) {
        val b = bmp
        if (b != null) Image(b.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        else placeholder()
    }
}
