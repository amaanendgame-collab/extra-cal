package com.extracal.app.data

/**
 * Built-in list of common Indian home, street and restaurant foods with typical serving sizes.
 * Calories are approximate averages for a normal serving; edit or save your own version if your portion differs.
 * Packaged products come from Open Food Facts instead (search or barcode).
 */
object Foods {
    // name | serving | grams-or-ml (0 = n/a) | kcal | category
    private const val RAW = """
Samosa|1 piece|100|260|Street food
Kachori|1 piece|60|190|Street food
Aloo tikki|1 piece|70|150|Street food
Pani puri|6 pieces|90|180|Street food
Bhel puri|1 plate|150|280|Street food
Sev puri|6 pieces|120|300|Street food
Dahi puri|6 pieces|150|270|Street food
Papdi chaat|1 plate|150|330|Street food
Pav bhaji|1 plate (2 pav)|300|600|Street food
Vada pav|1 piece|150|300|Street food
Dabeli|1 piece|130|260|Street food
Onion pakora|5 pieces|100|300|Street food
Bread pakora|1 piece|110|280|Street food
Chole bhature|1 plate|350|750|Street food
Chole kulche|1 plate|300|550|Street food
Veg momos (steamed)|6 pieces|150|240|Street food
Chicken momos (steamed)|6 pieces|150|290|Street food
Fried momos|6 pieces|150|390|Street food
Spring roll|1 piece|60|150|Street food
Egg roll|1 roll|200|420|Street food
Chicken kathi roll|1 roll|220|480|Street food
Paneer roll|1 roll|220|470|Street food
Chicken shawarma|1 roll|250|500|Street food
Veg sandwich|1 sandwich|150|250|Street food
Grilled cheese sandwich|1 sandwich|150|380|Street food
Maggi (cooked)|1 pack|70|315|Snacks
Poha|1 plate|150|250|Snacks
Upma|1 plate|150|220|Snacks
Idli|2 pieces|100|140|Snacks
Medu vada|1 piece|50|140|Snacks
Masala dosa|1 dosa|200|380|Snacks
Plain dosa|1 dosa|100|170|Snacks
Uttapam|1 piece|150|250|Snacks
Dhokla|4 pieces|100|160|Snacks
Khandvi|6 pieces|100|180|Snacks
Mathri|2 pieces|30|150|Snacks
Namak pare|1 small bowl|30|150|Snacks
Chakli|2 pieces|30|160|Snacks
Roasted peanuts|1 handful|30|170|Snacks
Roasted makhana|1 bowl|25|100|Snacks
Butter popcorn|1 medium tub|60|330|Snacks
Glucose biscuits|4 biscuits|25|112|Snacks
Marie biscuits|4 biscuits|28|125|Snacks
Cream biscuits|2 biscuits|25|120|Snacks
Rusk|2 pieces|30|125|Snacks
Gulab jamun|1 piece|50|175|Sweets
Rasgulla|1 piece|50|125|Sweets
Jalebi|2 pieces|50|210|Sweets
Kaju katli|2 pieces|25|130|Sweets
Besan ladoo|1 piece|40|180|Sweets
Motichoor ladoo|1 piece|40|170|Sweets
Barfi|1 piece|30|130|Sweets
Rasmalai|1 piece|60|180|Sweets
Kheer|1 small bowl|150|250|Sweets
Gajar halwa|1 small bowl|100|300|Sweets
Sooji halwa|1 small bowl|100|320|Sweets
Soan papdi|2 pieces|30|160|Sweets
Peda|1 piece|25|100|Sweets
Vanilla ice cream|1 scoop|65|140|Sweets
Kulfi|1 stick|70|190|Sweets
Chocolate brownie|1 piece|60|260|Sweets
Pastry / cake slice|1 slice|80|300|Sweets
Glazed donut|1 donut|60|250|Sweets
Dark chocolate|2 squares|20|110|Sweets
Masala chai (with sugar)|1 cup|150|90|Drinks
Coffee with milk & sugar|1 cup|150|100|Drinks
Cold coffee|1 glass|300|250|Drinks
Sweet lassi|1 glass|250|260|Drinks
Mango lassi|1 glass|250|300|Drinks
Chaas / buttermilk|1 glass|250|45|Drinks
Sugarcane juice|1 glass|250|180|Drinks
Sweet lime soda|1 glass|300|110|Drinks
Banana shake|1 glass|300|280|Drinks
Coconut water|1 glass|250|45|Drinks
Beer|1 bottle (330 ml)|330|145|Drinks
Beer pint|500 ml|500|215|Drinks
Whisky|1 peg (30 ml)|30|70|Drinks
Wine|1 glass (150 ml)|150|125|Drinks
Protein shake (water)|1 scoop|33|120|Drinks
Extra roti|1 roti|40|110|Meals
Butter naan|1 naan|90|300|Meals
Aloo paratha|1 paratha|130|300|Meals
Plain paratha|1 paratha|80|250|Meals
Puri|2 pieces|50|200|Meals
Extra rice|1 bowl (cooked)|150|200|Meals
Chicken biryani|1 plate|350|650|Meals
Veg biryani|1 plate|300|450|Meals
Butter chicken|1 bowl|200|450|Meals
Paneer butter masala|1 bowl|200|400|Meals
Dal makhani|1 bowl|200|300|Meals
Rajma chawal|1 plate|350|450|Meals
Chole|1 bowl|150|220|Meals
Omelette (2 eggs)|1 omelette|120|200|Meals
Boiled egg|1 egg|50|75|Meals
Chicken tikka|6 pieces|150|280|Meals
Paneer tikka|6 pieces|150|330|Meals
Tandoori chicken|half|250|450|Meals
Pizza slice|1 slice|100|260|Fast food
Veg burger|1 burger|150|360|Fast food
Chicken burger|1 burger|180|440|Fast food
French fries|medium|115|370|Fast food
Fried chicken|1 piece|120|320|Fast food
White sauce pasta|1 plate|250|450|Fast food
Veg chowmein|1 plate|250|400|Fast food
Veg manchurian|1 bowl|150|300|Fast food
Fried rice|1 plate|250|420|Fast food
Chilli paneer|1 bowl|150|350|Fast food
Banana|1 medium|120|105|Fruit & nuts
Apple|1 medium|180|95|Fruit & nuts
Mango|1 medium|200|150|Fruit & nuts
Dates|3 pieces|24|70|Fruit & nuts
Almonds|10 pieces|12|70|Fruit & nuts
Cashews|10 pieces|15|85|Fruit & nuts
Ghee|1 tsp|5|45|Add-ons
Butter|1 tsp|5|36|Add-ons
Sugar|1 tsp|5|20|Add-ons
Honey|1 tbsp|21|64|Add-ons
Peanut butter|1 tbsp|16|95|Add-ons
"""

    data class Entry(val food: Food, val category: String)

    val all: List<Entry> by lazy {
        RAW.trim().lines().mapNotNull { line ->
            val p = line.split("|")
            if (p.size < 5) return@mapNotNull null
            val grams = p[2].toDoubleOrNull()?.takeIf { it > 0 }
            val kcal = p[3].toDoubleOrNull() ?: return@mapNotNull null
            val unit = if (p[4] == "Drinks") "ml" else "g"
            Entry(
                Food(
                    id = "ind_" + p[0].lowercase().replace(Regex("[^a-z0-9]+"), "_"),
                    name = p[0], servingLabel = p[1], servingAmount = grams, unit = unit, kcalServing = kcal,
                    kcal100 = grams?.let { kcal * 100.0 / it }, source = "IND"
                ),
                p[4]
            )
        }
    }

    val categories: List<String> by lazy { all.map { it.category }.distinct() }

    fun search(q: String): List<Food> {
        val words = q.lowercase().split(" ").filter { it.isNotBlank() }
        if (words.isEmpty()) return emptyList()
        return all.map { it.food }.filter { f -> words.all { f.name.lowercase().contains(it) } }
    }

    fun inCategory(c: String): List<Food> = all.filter { it.category == c }.map { it.food }
}
