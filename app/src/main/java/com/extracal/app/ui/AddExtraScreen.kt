package com.extracal.app.ui

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.extracal.app.data.AppState
import com.extracal.app.data.Fmt
import com.extracal.app.data.Food
import com.extracal.app.data.Foods
import com.extracal.app.data.OpenFoodFacts
import com.extracal.app.data.Store
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import kotlinx.coroutines.launch
import java.util.UUID
import kotlin.math.roundToInt

@Composable
fun AddExtraScreen(s: AppState, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    var tab by remember { mutableStateOf("Saved") }
    var online by remember { mutableStateOf<List<Food>>(emptyList()) }
    var onlineFor by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var sheet by remember { mutableStateOf<Food?>(null) }
    var creating by remember { mutableStateOf<String?>(null) }   // non-null = custom-food form open (value = barcode or "")

    fun quickAdd(f: Food) {
        Store.logExtra(ctx, f, 1.0)
        Toast.makeText(ctx, "Added ${f.name} · ${f.kcalServing.roundToInt()} kcal", Toast.LENGTH_SHORT).show()
    }

    fun searchOnline() {
        val q = query.trim()
        if (q.length < 2) return
        loading = true
        message = null
        scope.launch {
            val (list, err) = OpenFoodFacts.search(q)
            online = list
            onlineFor = q
            loading = false
            message = err ?: if (list.isEmpty()) "No packaged products found for \"$q\". Try the brand name, or scan the barcode." else null
        }
    }

    fun scan() {
        val opts = GmsBarcodeScannerOptions.Builder()
            .setBarcodeFormats(Barcode.FORMAT_EAN_13, Barcode.FORMAT_EAN_8, Barcode.FORMAT_UPC_A, Barcode.FORMAT_UPC_E)
            .build()
        GmsBarcodeScanning.getClient(ctx, opts).startScan()
            .addOnSuccessListener { bc ->
                val code = bc.rawValue ?: return@addOnSuccessListener
                // Already saved? Works offline.
                val local = Store.now.foods.firstOrNull { it.barcode == code }
                if (local != null) { sheet = local; return@addOnSuccessListener }
                loading = true
                message = "Looking up $code…"
                scope.launch {
                    val r = OpenFoodFacts.barcode(code)
                    loading = false
                    val f = r.food
                    if (f != null) {
                        Store.saveFood(ctx, f)   // scanned products are always kept in Saved foods
                        message = null
                        sheet = Store.now.foods.firstOrNull { it.barcode == code } ?: f
                    } else {
                        message = r.error ?: "Barcode $code isn't in Open Food Facts yet. Enter it once from the pack and it's saved for next time."
                        if (r.error == null) creating = code
                    }
                }
            }
            .addOnFailureListener { e ->
                Toast.makeText(ctx, "Scanner unavailable: ${e.message ?: "needs Google Play services"}", Toast.LENGTH_LONG).show()
            }
    }

    BackHandler(sheet != null || creating != null) { sheet = null; creating = null }

    val q = query.trim()
    val savedMatches = remember(q, s.foods) {
        if (q.isEmpty()) s.savedFoods
        else s.savedFoods.filter { f -> q.lowercase().split(" ").filter { it.isNotBlank() }.all { f.name.lowercase().contains(it) || f.brand.lowercase().contains(it) } }
    }
    val builtIn = remember(q, tab) { if (q.isEmpty()) (if (tab == "Saved") emptyList() else Foods.inCategory(tab)) else Foods.search(q) }

    Box(Modifier.fillMaxSize().background(C.Bg)) {
        Column(Modifier.fillMaxSize()) {
            TopBar("Add an extra", onBack) {
                Box(
                    Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(C.RedTint).clickable { scan() },
                    contentAlignment = Alignment.Center
                ) { Icon(Icons.Rounded.QrCodeScanner, "Scan barcode", tint = C.Red) }
                Spacer(Modifier.width(8.dp))
            }
            // Search box
            Column(Modifier.fillMaxWidth().background(C.Card).padding(horizontal = 16.dp).padding(bottom = 12.dp)) {
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).border(1.5.dp, C.Red, RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Search, null, tint = C.Red, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Box(Modifier.weight(1f)) {
                        if (query.isEmpty()) Text("Samosa, Lay's, Coke, chai…", style = T.BodyReg.copy(color = C.Text3))
                        BasicTextField(
                            query, { query = it; if (it.isBlank()) { online = emptyList(); message = null } },
                            singleLine = true, textStyle = T.BodyReg.copy(fontSize = 15.sp), cursorBrush = SolidColor(C.Red),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = { searchOnline() }),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (query.isNotEmpty()) Icon(Icons.Rounded.Close, "Clear", tint = C.Text3,
                        modifier = Modifier.size(18.dp).clickable { query = ""; online = emptyList(); message = null })
                }
                if (q.isEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        (listOf("Saved") + Foods.categories).forEach { c -> Chip(c, tab == c) { tab = c } }
                    }
                }
            }

            LazyColumn(
                Modifier.fillMaxSize().imePadding(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (message != null || loading) item {
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(C.OrangeTint).padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        if (loading) CircularProgressIndicator(Modifier.size(18.dp), color = C.Orange, strokeWidth = 2.dp)
                        if (loading && message != null) Spacer(Modifier.width(10.dp))
                        message?.let { Text(it, style = T.Small.copy(color = C.Text), modifier = Modifier.weight(1f)) }
                    }
                }

                if (q.isEmpty() && tab == "Saved") {
                    item {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Saved foods · tap ADD to log 1 serving", style = T.SmallBold, modifier = Modifier.weight(1f))
                            Text("+ My food", style = T.Body.copy(color = C.Red, fontSize = 14.sp), modifier = Modifier.clickable { creating = "" })
                        }
                    }
                    if (savedMatches.isEmpty()) item {
                        Card(Modifier.fillMaxWidth()) {
                            Text("Nothing saved yet", style = T.Body)
                            Spacer(Modifier.height(4.dp))
                            Text("Every food you log, scan or create is saved here automatically, so next time it's one tap.", style = T.Small)
                        }
                    } else item { FoodList(savedMatches, true, { sheet = it }, ::quickAdd) }
                } else if (q.isEmpty()) {
                    item { Text("$tab · typical Indian servings", style = T.SmallBold) }
                    item { FoodList(builtIn, false, { sheet = it }, ::quickAdd) }
                } else {
                    if (savedMatches.isNotEmpty()) {
                        item { SectionHeader("Saved") }
                        item { FoodList(savedMatches, true, { sheet = it }, ::quickAdd) }
                    }
                    if (builtIn.isNotEmpty()) {
                        item { SectionHeader("Indian foods") }
                        item { FoodList(builtIn, false, { sheet = it }, ::quickAdd) }
                    }
                    item { SectionHeader("Packaged · Open Food Facts") }
                    if (online.isNotEmpty() && onlineFor == q) item { FoodList(online, false, { sheet = it }, ::quickAdd) }
                    else item {
                        OutlineButton(if (loading) "Searching…" else "Search packaged foods for \"$q\"", Modifier.fillMaxWidth(),
                            icon = Icons.Rounded.Language) { searchOnline() }
                    }
                    item {
                        Text("Can't find it? Create it", style = T.Body.copy(color = C.Red, fontSize = 14.sp),
                            modifier = Modifier.padding(vertical = 4.dp).clickable { creating = "" })
                    }
                }
                item { Spacer(Modifier.height(24.dp)) }
            }
        }

        sheet?.let { f -> QuantitySheet(f, onClose = { sheet = null }, onAdded = { sheet = null; onBack() }) }
        creating?.let { code -> CreateFoodSheet(code, query, onClose = { creating = null }, onSaved = { creating = null; sheet = it }) }
    }
}

@Composable
private fun FoodList(foods: List<Food>, saved: Boolean, onOpen: (Food) -> Unit, onAdd: (Food) -> Unit) {
    Card(Modifier.fillMaxWidth(), padding = 0.dp) {
        foods.forEachIndexed { i, f ->
            if (i > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(C.Border))
            Row(
                Modifier.fillMaxWidth().clickable { onOpen(f) }.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val (bg, fg) = tintFor(f.name)
                Initials(f.name, bg, fg, 52.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val (tb, tf) = when (f.source) {
                            "OFF" -> C.GreenTint to C.Green
                            "IND" -> C.OrangeTint to C.Orange
                            else -> C.PurpleTint to C.Purple
                        }
                        Text(if (f.source == "OFF") "PACKAGED" else if (f.source == "IND") "INDIAN" else "MY FOOD",
                            style = T.Tiny.copy(color = tf, fontSize = 9.sp),
                            modifier = Modifier.clip(RoundedCornerShape(4.dp)).background(tb).padding(horizontal = 6.dp, vertical = 2.dp))
                        if (saved) {
                            Spacer(Modifier.width(6.dp))
                            Icon(Icons.Rounded.Bookmark, "Saved", tint = C.Red, modifier = Modifier.size(12.dp))
                        }
                    }
                    Spacer(Modifier.height(3.dp))
                    Text(f.name, style = T.Body, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(listOf(f.brand, f.servingLabel).filter { it.isNotBlank() }.joinToString(" · "), style = T.Small, maxLines = 1,
                        overflow = TextOverflow.Ellipsis)
                    Text("${f.kcalServing.roundToInt()} kcal", style = T.Body.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold))
                }
                Spacer(Modifier.width(8.dp))
                AddButton { onAdd(f) }
            }
        }
    }
}

/** Bottom sheet over a dark scrim. */
@Composable
fun Sheet(onClose: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Box(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.45f))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onClose() })
        Column(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)).background(C.Card)
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { }
                .navigationBarsPadding().imePadding().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Box(Modifier.width(40.dp).height(4.dp).clip(RoundedCornerShape(2.dp)).background(C.Border))
            }
            content()
        }
    }
}

@Composable
private fun QuantitySheet(f: Food, onClose: () -> Unit, onAdded: () -> Unit) {
    val ctx = LocalContext.current
    var servings by remember(f.id) { mutableStateOf(1.0) }
    val saved = Store.isSaved(f)
    val kcal = (f.kcalServing * servings).roundToInt()
    Sheet(onClose) {
        Column {
            Text(f.name, style = T.H1.copy(fontSize = 19.sp))
            val per100 = f.kcal100?.let { " · ${it.roundToInt()} kcal per 100 ${f.unit}" } ?: ""
            val src = when (f.source) { "OFF" -> "Open Food Facts"; "IND" -> "Typical Indian serving"; else -> "Made by you" }
            Text(listOf(f.brand, src).filter { it.isNotBlank() }.joinToString(" · ") + per100 +
                (f.barcode?.let { " · $it" } ?: ""), style = T.Small)
        }
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(0.5, 1.0, 1.5, 2.0, 3.0).forEach { m ->
                Chip(if (m == 1.0) f.servingLabel else "${Fmt.num(m)} ×", servings == m) { servings = m }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Servings", style = T.Body)
                val amt = f.servingAmount?.let { " = ${Fmt.num(it * servings)} ${f.unit}" } ?: ""
                Text("1 serving = ${f.servingLabel}$amt", style = T.Small)
            }
            Row(
                Modifier.clip(RoundedCornerShape(10.dp)).background(C.RedTint).border(1.dp, C.Red, RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("−", style = T.H1.copy(color = C.Red), modifier = Modifier.clickable { servings = (servings - 0.5).coerceAtLeast(0.5) }.padding(horizontal = 6.dp))
                Text(Fmt.num(servings), style = T.H2.copy(color = C.Red), modifier = Modifier.padding(horizontal = 10.dp))
                Text("+", style = T.H1.copy(color = C.Red), modifier = Modifier.clickable { servings = (servings + 0.5).coerceAtMost(20.0) }.padding(horizontal = 6.dp))
            }
        }
        PrimaryButton("Add extra · $kcal kcal", Modifier.fillMaxWidth()) {
            Store.logExtra(ctx, f, servings)
            Toast.makeText(ctx, "Added ${f.name} · $kcal kcal", Toast.LENGTH_SHORT).show()
            onAdded()
        }
        if (saved) {
            Text("Remove from saved foods", style = T.SmallBold.copy(color = C.Text3),
                modifier = Modifier.align(Alignment.CenterHorizontally).clickable {
                    Store.now.foods.firstOrNull { it.id == f.id || (f.barcode != null && it.barcode == f.barcode) }?.let { Store.deleteFood(ctx, it.id) }
                    onClose()
                }.padding(6.dp))
        } else {
            Text("Save without logging", style = T.SmallBold.copy(color = C.Red),
                modifier = Modifier.align(Alignment.CenterHorizontally).clickable {
                    Store.saveFood(ctx, f)
                    Toast.makeText(ctx, "Saved ${f.name}", Toast.LENGTH_SHORT).show()
                    onClose()
                }.padding(6.dp))
        }
    }
}

/** Create your own food (also used when a scanned barcode isn't in Open Food Facts). */
@Composable
private fun CreateFoodSheet(barcode: String, query: String, onClose: () -> Unit, onSaved: (Food) -> Unit) {
    val ctx = LocalContext.current
    var name by remember { mutableStateOf(if (barcode.isEmpty()) query.trim() else "") }
    var serving by remember { mutableStateOf("1 piece") }
    var grams by remember { mutableStateOf("") }
    var kcal by remember { mutableStateOf("") }
    val k = kcal.replace(",", ".").toDoubleOrNull()
    Sheet(onClose) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(if (barcode.isEmpty()) "Create a food" else "New product · $barcode", style = T.H2, modifier = Modifier.weight(1f))
            Icon(Icons.Rounded.Close, "Close", tint = C.Text3, modifier = Modifier.clickable { onClose() })
        }
        Text("Copy it from the pack's nutrition label. It stays in Saved foods for one-tap logging.", style = T.Small)
        Field(name, { name = it }, "Name, e.g. Haldiram's Aloo Bhujia", Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Field(serving, { serving = it }, "Serving, e.g. 30 g", Modifier.weight(1.3f))
            Field(grams, { grams = it }, "g / ml (optional)", Modifier.weight(1f), keyboard = KeyboardType.Decimal)
        }
        Field(kcal, { kcal = it }, "kcal per serving", Modifier.fillMaxWidth(), keyboard = KeyboardType.Decimal)
        PrimaryButton("Save food", Modifier.fillMaxWidth(), enabled = name.isNotBlank() && k != null && k >= 0) {
            val g = grams.replace(",", ".").toDoubleOrNull()?.takeIf { it > 0 }
            val f = Food(
                id = "mine_" + UUID.randomUUID().toString().take(10),
                name = name.trim(), servingLabel = serving.trim().ifBlank { "1 serving" }, servingAmount = g,
                kcalServing = k ?: 0.0, kcal100 = if (g != null && k != null) k * 100.0 / g else null,
                source = "MINE", barcode = barcode.ifBlank { null }
            )
            Store.saveFood(ctx, f)
            onSaved(Store.now.foods.firstOrNull { it.id == f.id || (f.barcode != null && it.barcode == f.barcode) } ?: f)
        }
    }
}
