package com.extracal.app.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlin.math.roundToInt

/**
 * Packaged foods from Open Food Facts (free, open database with barcode lookup and a growing India catalogue).
 * https://openfoodfacts.github.io/openfoodfacts-server/api/
 */
object OpenFoodFacts {
    private const val UA = "ExtraCal/1.0 (personal Android app)"
    private const val FIELDS = "code,product_name,product_name_en,brands,nutriments,serving_size,serving_quantity,quantity"

    class Lookup(val food: Food?, val error: String?)

    private fun get(url: String): JSONObject {
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = 12_000
        c.readTimeout = 15_000
        c.setRequestProperty("User-Agent", UA)
        c.setRequestProperty("Accept", "application/json")
        try {
            val code = c.responseCode
            val body = (if (code in 200..299) c.inputStream else c.errorStream)?.bufferedReader()?.use { it.readText() } ?: ""
            if (code == 404) return JSONObject().put("status", 0)
            if (code !in 200..299) throw IllegalStateException("Server said $code")
            return JSONObject(body)
        } finally {
            c.disconnect()
        }
    }

    /** Looks a barcode up. Returns null food if Open Food Facts doesn't know it or has no calories for it. */
    suspend fun barcode(code: String): Lookup = withContext(Dispatchers.IO) {
        try {
            val o = get("https://world.openfoodfacts.org/api/v2/product/${URLEncoder.encode(code, "UTF-8")}.json?fields=$FIELDS")
            val p = o.optJSONObject("product")
            if (o.optInt("status", 0) != 1 || p == null) Lookup(null, null)
            else Lookup(parse(p, code), null)
        } catch (e: Exception) {
            Lookup(null, "Couldn't reach Open Food Facts. Check your internet.")
        }
    }

    /** Text search, Indian products first, then worldwide if India has nothing. */
    suspend fun search(q: String): Pair<List<Food>, String?> = withContext(Dispatchers.IO) {
        try {
            val enc = URLEncoder.encode(q.trim(), "UTF-8")
            val base = "https://world.openfoodfacts.org/cgi/search.pl?search_terms=$enc&search_simple=1&action=process&json=1&page_size=40&fields=$FIELDS"
            var list = parseList(get("$base&tagtype_0=countries&tag_contains_0=contains&tag_0=india"))
            if (list.isEmpty()) list = parseList(get(base))
            list to null
        } catch (e: Exception) {
            emptyList<Food>() to "Online search failed. Check your internet and try again."
        }
    }

    private fun parseList(o: JSONObject): List<Food> {
        val arr = o.optJSONArray("products") ?: return emptyList()
        return (0 until arr.length()).mapNotNull { parse(arr.getJSONObject(it), null) }
            .distinctBy { it.barcode ?: it.name }
    }

    private fun JSONObject.num(k: String): Double? {
        if (!has(k) || isNull(k)) return null
        val v = optDouble(k, Double.NaN)
        if (!v.isNaN()) return v
        return optString(k).replace(",", ".").toDoubleOrNull()
    }

    fun parse(p: JSONObject, code: String?): Food? {
        val name = p.optString("product_name").ifBlank { p.optString("product_name_en") }.trim()
        if (name.isBlank()) return null
        val n = p.optJSONObject("nutriments") ?: return null
        val per100 = n.num("energy-kcal_100g") ?: n.num("energy_100g")?.let { it / 4.184 }
        val perServing = n.num("energy-kcal_serving") ?: n.num("energy_serving")?.let { it / 4.184 }
        val qtyText = (p.optString("quantity") + " " + p.optString("serving_size")).lowercase()
        val unit = if (qtyText.contains("ml") || Regex("\\d\\s*l\\b").containsMatchIn(qtyText)) "ml" else "g"
        val servingQty = p.num("serving_quantity")?.takeIf { it > 0 }
        val servingSize = p.optString("serving_size").trim()

        val (label, amount, kcal) = when {
            servingQty != null && (perServing != null || per100 != null) -> Triple(
                servingSize.ifBlank { "${Fmt.num(servingQty)} $unit" }, servingQty,
                perServing ?: (per100!! * servingQty / 100.0)
            )
            per100 != null -> Triple("100 $unit", 100.0, per100)
            perServing != null -> Triple(servingSize.ifBlank { "1 serving" }, null, perServing)
            else -> return null
        }
        if (kcal <= 0.0 && (per100 ?: 0.0) <= 0.0) return null
        val bc = (code ?: p.optString("code")).ifBlank { null }
        return Food(
            id = "off_" + (bc ?: name.lowercase().replace(Regex("[^a-z0-9]+"), "_")),
            name = name,
            brand = p.optString("brands").split(",").firstOrNull()?.trim() ?: "",
            servingLabel = label.take(40),
            servingAmount = amount,
            unit = unit,
            kcalServing = (kcal * 10).roundToInt() / 10.0,
            kcal100 = per100?.let { (it * 10).roundToInt() / 10.0 },
            source = "OFF",
            barcode = bc
        )
    }
}
