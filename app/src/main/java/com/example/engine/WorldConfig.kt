package com.example.engine

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import com.example.data.*
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

object WorldConfig {
    // Massive expansive valley + climbable Alpine Mountain Ranges!
    const val WORLD_W = 6800f
    const val WORLD_H = 3800f
    const val VALLEY_TOP_Y = 420f
    const val MOUNTAIN_MIN_Y = 110f

    // Expansive Farm Field: 12 columns x 8 rows = 96 rich soil plots
    const val PLOT_COLS = 12
    const val PLOT_ROWS = 8
    const val PLOT_SIZE = 64f
    const val FARM_ORIGIN_X = 280f
    const val FARM_ORIGIN_Y = 960f

    // --- WEST-NORTH: Farmer's Homestead ---
    val farmhouseRect = Rect(310f, 520f, 570f, 725f)
    val farmhouseDoor = Pair(440f, 748f)
    val kitchenHearthPos = Pair(645f, 695f)
    val shippingBinPos = Pair(735f, 718f)
    val gardenWellPos = Pair(195f, 825f)
    val scarecrowPos = Pair(1108f, 1085f)

    // --- CENTER-WEST: Grand Livestock Pasture & Northern Mine ---
    val redBarnRect = Rect(1420f, 555f, 1690f, 745f)
    val barnDoorPos = Pair(1555f, 758f)
    val artisanStationPos = Pair(1735f, 795f)        // 3D Artisan Cheese/Mayo/Loom/Tea Station!
    val chickenCoopRect = Rect(1775f, 590f, 1975f, 740f)
    val chickenCoopDoorPos = Pair(1875f, 745f)
    val pigPenRect = Rect(1450f, 1340f, 1790f, 1595f) // Walkable mud wallow pen
    val pastureBounds = Rect(1360f, 765f, 2240f, 1650f)
    val mineEntrancePos = Pair(2080f, 472f)            // 3D Northern Hilltop Mine Shaft!

    // --- SOUTH-WEST: Sakura Grove & Lily-Pad Pond ---
    val pondCenter = Pair(1210f, 2410f)
    const val POND_RX = 250f
    const val POND_RY = 155f
    val pondDockRect = Rect(930f, 2375f, 1065f, 2445f)

    // --- EAST SIDE: Bustling Village Square & Shops ---
    val bimaShopRect = Rect(3240f, 780f, 3480f, 955f)
    val sariBakeryRect = Rect(3640f, 790f, 3875f, 960f)
    val darmaRanchRect = Rect(3610f, 1545f, 3860f, 1720f)
    val villageFountainPos = Pair(3520f, 1260f)
    val noticeboardPos = Pair(3265f, 1135f)

    // --- FAR-EAST: Scenic Overlook, Sakura Gazebo & Towering Alpine Mountains ---
    val eastGazeboRect = Rect(4480f, 1120f, 4710f, 1310f)
    val southShrinePos = Pair(4240f, 2380f)
    val mountainLakeCenter = Pair(5680f, 1460f)
    const val MOUNTAIN_LAKE_RX = 230f
    const val MOUNTAIN_LAKE_RY = 155f
    val mountainWaterfallPos = Pair(5860f, 1080f)
    val mountainSummitPos = Pair(6260f, 680f)
    val mountainNorthPeakPos = Pair(2640f, 180f)

    // Two Arched 3D Wooden Bridges crossing the wide river
    const val NORTH_BRIDGE_TOP = 1135f
    const val NORTH_BRIDGE_BOTTOM = 1280f
    const val SOUTH_BRIDGE_TOP = 2285f
    const val SOUTH_BRIDGE_BOTTOM = 2425f

    // Scenic Northern Hilltop Windmills
    val windmillPos = Pair(960f, 265f)
    val windmillEastPos = Pair(3410f, 250f)

    enum class TreeKind { OAK, SAKURA, PINE, ORCHARD }

    data class TreeSpot(
        val x: Float,
        val y: Float,
        val canopyRadius: Float,
        val kind: TreeKind
    ) {
        val isSakura: Boolean get() = kind == TreeKind.SAKURA
    }

    data class RockProp(val x: Float, val y: Float, val radius: Float, val mossy: Boolean)
    data class LampPost(val x: Float, val y: Float)

    val lampPosts: List<LampPost> = listOf(
        LampPost(600f, 810f),
        LampPost(1300f, 980f),
        LampPost(2430f, 1110f),
        LampPost(2890f, 1110f),
        LampPost(3340f, 1135f),
        LampPost(3720f, 1135f),
        LampPost(3350f, 1410f),
        LampPost(3710f, 1410f),
        LampPost(4320f, 1250f),
        LampPost(2445f, 2265f),
        LampPost(2920f, 2265f)
    )

    val rocks: List<RockProp> = listOf(
        RockProp(150f, 540f, 26f, true),
        RockProp(185f, 1540f, 22f, false),
        RockProp(865f, 1960f, 30f, true),
        RockProp(1520f, 2240f, 26f, true),
        RockProp(1455f, 2600f, 32f, true),
        RockProp(2285f, 1895f, 24f, false),
        RockProp(3065f, 665f, 28f, true),
        RockProp(4180f, 890f, 26f, false),
        RockProp(4880f, 1520f, 32f, true),
        RockProp(4620f, 2560f, 28f, true),
        RockProp(3360f, 2720f, 25f, true),
        RockProp(615f, 2780f, 30f, true),
        // Northern Ridge & Eastern Alpine Mountain Boulders
        RockProp(1520f, 250f, 28f, false),
        RockProp(2890f, 240f, 32f, true),
        RockProp(5240f, 1220f, 34f, true),
        RockProp(5410f, 1690f, 30f, true),
        RockProp(5980f, 1360f, 36f, false),
        RockProp(6180f, 910f, 38f, false),
        RockProp(6440f, 1490f, 34f, true),
        RockProp(5740f, 2240f, 32f, true),
        RockProp(6320f, 2720f, 36f, false)
    )

    val trees: List<TreeSpot> = listOf(
        // Northern Foothills & Homestead Orchard
        TreeSpot(140f, 470f, 58f, TreeKind.SAKURA),
        TreeSpot(230f, 650f, 50f, TreeKind.ORCHARD),
        TreeSpot(660f, 510f, 54f, TreeKind.ORCHARD),
        TreeSpot(860f, 540f, 56f, TreeKind.OAK),
        TreeSpot(1090f, 500f, 58f, TreeKind.PINE),
        TreeSpot(1250f, 560f, 54f, TreeKind.SAKURA),
        TreeSpot(2090f, 520f, 60f, TreeKind.OAK),
        TreeSpot(2320f, 570f, 56f, TreeKind.PINE),
        TreeSpot(2360f, 860f, 52f, TreeKind.SAKURA),
        // West Farm Perimeter
        TreeSpot(140f, 1080f, 54f, TreeKind.ORCHARD),
        TreeSpot(155f, 1390f, 58f, TreeKind.OAK),
        TreeSpot(215f, 1740f, 56f, TreeKind.SAKURA),
        TreeSpot(520f, 1675f, 52f, TreeKind.ORCHARD),
        TreeSpot(890f, 1695f, 54f, TreeKind.OAK),
        TreeSpot(1205f, 1640f, 50f, TreeKind.SAKURA),
        // South-West Sakura & Meadow Forest
        TreeSpot(290f, 2110f, 64f, TreeKind.SAKURA),
        TreeSpot(540f, 2030f, 58f, TreeKind.OAK),
        TreeSpot(410f, 2450f, 62f, TreeKind.SAKURA),
        TreeSpot(220f, 2780f, 66f, TreeKind.PINE),
        TreeSpot(660f, 2690f, 58f, TreeKind.SAKURA),
        TreeSpot(950f, 2860f, 60f, TreeKind.OAK),
        TreeSpot(1420f, 2890f, 58f, TreeKind.SAKURA),
        TreeSpot(1760f, 2680f, 62f, TreeKind.OAK),
        TreeSpot(1810f, 2140f, 56f, TreeKind.SAKURA),
        TreeSpot(2120f, 2040f, 58f, TreeKind.PINE),
        TreeSpot(2210f, 2640f, 62f, TreeKind.SAKURA),
        TreeSpot(1980f, 2940f, 58f, TreeKind.OAK),
        // East Village Perimeter & Market Gardens
        TreeSpot(3040f, 550f, 58f, TreeKind.SAKURA),
        TreeSpot(3390f, 560f, 56f, TreeKind.OAK),
        TreeSpot(3820f, 540f, 58f, TreeKind.PINE),
        TreeSpot(4140f, 620f, 60f, TreeKind.SAKURA),
        TreeSpot(4490f, 540f, 62f, TreeKind.PINE),
        TreeSpot(4880f, 610f, 64f, TreeKind.OAK),
        TreeSpot(3060f, 1480f, 54f, TreeKind.SAKURA),
        TreeSpot(3180f, 1840f, 58f, TreeKind.OAK),
        TreeSpot(3510f, 1980f, 54f, TreeKind.ORCHARD),
        TreeSpot(3980f, 1860f, 58f, TreeKind.SAKURA),
        // Far-East Scenic Overlook & Gazebo Park
        TreeSpot(4340f, 940f, 56f, TreeKind.SAKURA),
        TreeSpot(4780f, 950f, 58f, TreeKind.SAKURA),
        TreeSpot(4960f, 1280f, 62f, TreeKind.PINE),
        TreeSpot(4840f, 1740f, 60f, TreeKind.OAK),
        TreeSpot(4420f, 1680f, 56f, TreeKind.SAKURA),
        // South-East Rolling Valley & Shrine Woods
        TreeSpot(3140f, 2560f, 60f, TreeKind.SAKURA),
        TreeSpot(3460f, 2410f, 56f, TreeKind.OAK),
        TreeSpot(3680f, 2840f, 62f, TreeKind.PINE),
        TreeSpot(4010f, 2240f, 58f, TreeKind.SAKURA),
        TreeSpot(4440f, 2230f, 56f, TreeKind.SAKURA),
        TreeSpot(4840f, 2260f, 62f, TreeKind.PINE),
        TreeSpot(4180f, 2860f, 60f, TreeKind.OAK),
        TreeSpot(4680f, 2880f, 64f, TreeKind.SAKURA),
        TreeSpot(4970f, 2680f, 60f, TreeKind.PINE),
        // Walkable Northern Ridge Pine & Sakura Forest
        TreeSpot(520f, 240f, 58f, TreeKind.PINE),
        TreeSpot(1320f, 260f, 60f, TreeKind.PINE),
        TreeSpot(1850f, 230f, 56f, TreeKind.SAKURA),
        TreeSpot(3080f, 250f, 62f, TreeKind.PINE),
        TreeSpot(3920f, 240f, 60f, TreeKind.PINE),
        TreeSpot(4680f, 260f, 64f, TreeKind.PINE),
        // Towering Eastern Alpine Mountains & Waterfall Forest
        TreeSpot(5280f, 760f, 64f, TreeKind.PINE),
        TreeSpot(5520f, 560f, 62f, TreeKind.PINE),
        TreeSpot(5340f, 1420f, 58f, TreeKind.SAKURA),
        TreeSpot(5480f, 1840f, 62f, TreeKind.PINE),
        TreeSpot(6080f, 1280f, 60f, TreeKind.PINE),
        TreeSpot(6140f, 1820f, 64f, TreeKind.OAK),
        TreeSpot(6480f, 980f, 62f, TreeKind.PINE),
        TreeSpot(6520f, 1890f, 60f, TreeKind.PINE),
        TreeSpot(5420f, 2560f, 62f, TreeKind.SAKURA),
        TreeSpot(5960f, 2620f, 64f, TreeKind.PINE),
        TreeSpot(6380f, 3120f, 64f, TreeKind.PINE),
        // Deep Southern Valley Pines
        TreeSpot(1120f, 3360f, 62f, TreeKind.SAKURA),
        TreeSpot(2180f, 3420f, 64f, TreeKind.OAK),
        TreeSpot(3440f, 3380f, 60f, TreeKind.PINE),
        TreeSpot(4780f, 3390f, 64f, TreeKind.SAKURA)
    )

    // Solid colliders (building footprints + fountain + gazebo pillars)
    val solidColliders: List<Rect> = listOf(
        Rect(322f, 605f, 558f, 720f),      // Farmhouse base
        Rect(1432f, 630f, 1678f, 740f),    // Red Barn base
        Rect(1788f, 650f, 1962f, 735f),    // Chicken Coop base
        Rect(3252f, 845f, 3468f, 950f),    // Pak Bima Seed Shop
        Rect(3652f, 855f, 3862f, 955f),    // Ibu Sari Bakery
        Rect(3622f, 1615f, 3848f, 1715f),  // Pak Darma Ranch Stall
        Rect(3465f, 1208f, 3575f, 1312f),  // Village Fountain
        Rect(4510f, 1185f, 4680f, 1280f)   // East Gazebo base
    )

    /**
     * Sweeping natural S-curve river meandering north-to-south through the valley.
     * Passes smoothly under both bridges while curving organically between bends.
     */
    fun riverCenterX(y: Float): Float {
        // Multi-harmonic natural meander anchored cleanly near ~2660f at both bridges (1208 & 2355)
        val primary = sin((y - 1208f) * 0.00273f) * 165f
        val secondary = sin((y - 480f) * 0.0054f) * 52f
        val drift = cos(y * 0.00115f) * 38f
        return 2645f + primary + secondary + drift
    }

    fun riverHalfWidth(y: Float, weather: WeatherType, floodLevel: Float = 0f): Float {
        val base = 86f + sin(y * 0.0042f + 0.6f) * 18f + cos(y * 0.0091f) * 7f
        // Taper gracefully near the northern mountain spring origin
        val springTaper = ((y - (VALLEY_TOP_Y - 70f)) / 140f).coerceIn(0.42f, 1f)
        val overflow = floodLevel.coerceIn(0f, 1f) * 28f
        return (base + weather.riverSwell * 0.28f + overflow) * springTaper
    }

    fun isOnBridge(x: Float, y: Float): Boolean {
        val cx = riverCenterX(y)
        val onNorth = y in NORTH_BRIDGE_TOP..NORTH_BRIDGE_BOTTOM && abs(x - cx) <= 178f
        val onSouth = y in SOUTH_BRIDGE_TOP..SOUTH_BRIDGE_BOTTOM && abs(x - cx) <= 178f
        return onNorth || onSouth
    }

    fun isInsidePond(x: Float, y: Float, floodLevel: Float = 0f): Boolean {
        if (pondDockRect.contains(androidx.compose.ui.geometry.Offset(x, y))) return false
        val expand = floodLevel.coerceIn(0f, 1f) * 16f
        val dx = (x - pondCenter.first) / (POND_RX + expand)
        val dy = (y - pondCenter.second) / (POND_RY + expand * 0.7f)
        return dx * dx + dy * dy < 0.92f
    }

    fun isInsideMountainLake(x: Float, y: Float): Boolean {
        val dx = (x - mountainLakeCenter.first) / MOUNTAIN_LAKE_RX
        val dy = (y - mountainLakeCenter.second) / MOUNTAIN_LAKE_RY
        return dx * dx + dy * dy < 0.92f
    }

    fun isInsideRiver(x: Float, y: Float, weather: WeatherType, floodLevel: Float = 0f): Boolean {
        if (isOnBridge(x, y)) return false
        if (isInsidePond(x, y, floodLevel)) return true
        if (isInsideMountainLake(x, y)) return true
        if (y < VALLEY_TOP_Y - 12f) return false
        val cx = riverCenterX(y)
        val hw = riverHalfWidth(y, weather, floodLevel)
        return abs(x - cx) < hw
    }

    fun isNearRiverbank(x: Float, y: Float, weather: WeatherType, floodLevel: Float = 0f): Boolean {
        // Also allow fishing or refilling water at the South Lily-Pad Pond, Mountain Lake, or Garden Well!
        if (dist(x, y, gardenWellPos.first, gardenWellPos.second) < 75f) return true
        val pdx = (x - pondCenter.first) / (POND_RX + 65f + floodLevel * 18f)
        val pdy = (y - pondCenter.second) / (POND_RY + 65f + floodLevel * 14f)
        if (pdx * pdx + pdy * pdy <= 1.0f) return true

        val mdx = (x - mountainLakeCenter.first) / (MOUNTAIN_LAKE_RX + 75f)
        val mdy = (y - mountainLakeCenter.second) / (MOUNTAIN_LAKE_RY + 75f)
        if (mdx * mdx + mdy * mdy <= 1.0f) return true

        if (y < VALLEY_TOP_Y - 12f) return false
        val cx = riverCenterX(y)
        val hw = riverHalfWidth(y, weather, floodLevel)
        val distToBank = abs(x - cx) - hw
        return distToBank in -12f..82f || isOnBridge(x, y)
    }

    fun regionNameAt(x: Float, y: Float): String {
        val riverX = riverCenterX(y)
        return when {
            dist(x, y, mountainSummitPos.first, mountainSummitPos.second) < 420f -> "Puncak Gunung Timur"
            dist(x, y, mountainLakeCenter.first, mountainLakeCenter.second) < 380f ||
                dist(x, y, mountainWaterfallPos.first, mountainWaterfallPos.second) < 320f -> "Danau & Air Terjun Gunung"
            x > 5050f -> "Pegunungan Timur"
            y < VALLEY_TOP_Y -> "Bukit Puncak Utara"
            dist(x, y, mineEntrancePos.first, mineEntrancePos.second) < 230f -> "Gua Tambang Utara"
            abs(x - riverX) < 210f -> if (y > 1800f) "Sungai Selatan" else "Jembatan Lembah"
            x < riverX && y < 1780f && x < 1300f -> "Kebun & Rumah Petani"
            x < riverX && y < 1780f -> "Padang Ternak"
            x < riverX -> "Hutan Sakura & Kolam"
            x > 4120f && y < 1900f -> "Taman Bukit Timur"
            y > 1950f -> "Lembah Kuil Selatan"
            else -> "Desa & Alun-Alun Pasar"
        }
    }

    fun plotCenter(col: Int, row: Int): Pair<Float, Float> {
        val cx = FARM_ORIGIN_X + col * PLOT_SIZE + PLOT_SIZE * 0.5f
        val cy = FARM_ORIGIN_Y + row * PLOT_SIZE + PLOT_SIZE * 0.5f
        return Pair(cx, cy)
    }

    fun findPlotAt(x: Float, y: Float): Pair<Int, Int>? {
        val col = ((x - FARM_ORIGIN_X) / PLOT_SIZE).toInt()
        val row = ((y - FARM_ORIGIN_Y) / PLOT_SIZE).toInt()
        if (col in 0 until PLOT_COLS && row in 0 until PLOT_ROWS) {
            return Pair(col, row)
        }
        return null
    }

    fun createInitialPlots(): List<FarmPlotState> {
        val list = mutableListOf<FarmPlotState>()
        for (row in 0 until PLOT_ROWS) {
            for (col in 0 until PLOT_COLS) {
                val starterTilled = col in 1..6 && row in 0..3
                val (cropId, stage, growth) = when {
                    col == 1 && row == 0 -> Triple("turnip", 4, 1.0f)
                    col == 2 && row == 0 -> Triple("carrot", 4, 1.0f)
                    col == 3 && row == 0 -> Triple("tomato", 4, 1.0f)
                    col == 4 && row == 0 -> Triple("strawberry", 4, 1.0f)
                    col == 5 && row == 0 -> Triple("cabbage", 4, 1.0f)
                    col == 6 && row == 0 -> Triple("pumpkin", 4, 1.0f)
                    col == 1 && row == 1 -> Triple("corn", 4, 1.0f)
                    col == 2 && row == 1 -> Triple("potato", 4, 1.0f)
                    col == 3 && row == 1 -> Triple("tomato", 3, 0.78f)
                    col == 4 && row == 1 -> Triple("corn", 2, 0.54f)
                    col == 5 && row == 1 -> Triple("carrot", 2, 0.52f)
                    col == 6 && row == 1 -> Triple("strawberry", 1, 0.28f)
                    else -> Triple("", 0, 0f)
                }
                val weed = !starterTilled && ((col * 7 + row * 13) % 10 == 0)
                list.add(
                    FarmPlotState(
                        col = col,
                        row = row,
                        tilled = starterTilled,
                        moisture = if (starterTilled) 0.76f else 0.25f,
                        cropId = cropId,
                        stage = stage,
                        growth = growth,
                        health = 1f,
                        hasWeed = weed
                    )
                )
            }
        }
        return list
    }

    fun createInitialAnimals(): List<LivestockState> = listOf(
        LivestockState(
            animalId = "chick_1",
            type = AnimalType.CHICKEN,
            name = "Kiko",
            x = 1865f,
            y = 850f,
            affection = 2,
            hasProduct = true
        ),
        LivestockState(
            animalId = "chick_2",
            type = AnimalType.CHICKEN,
            name = "Pipi",
            x = 1975f,
            y = 910f,
            affection = 1
        ),
        LivestockState(
            animalId = "cow_1",
            type = AnimalType.COW,
            name = "Moli",
            x = 1565f,
            y = 950f,
            affection = 2,
            hasProduct = true
        ),
        LivestockState(
            animalId = "pig_1",
            type = AnimalType.PIG,
            name = "Bubu",
            x = 1615f,
            y = 1460f,
            affection = 2,
            hasProduct = false
        ),
        LivestockState(
            animalId = "sheep_1",
            type = AnimalType.SHEEP,
            name = "Milo",
            x = 1710f,
            y = 1045f,
            affection = 2,
            hasProduct = true
        )
    )

    fun createInitialInventory(): Map<String, Int> = mapOf(
        "seed_turnip" to 6,
        "seed_carrot" to 4,
        "seed_tomato" to 3,
        "seed_strawberry" to 2,
        "feed" to 8,
        "fertilizer" to 4,
        "egg" to 1,
        "milk" to 1
    )

    fun createDailyForageItems(day: Int): List<ForageItem> {
        val spots = listOf(
            Triple(680f, 2060f, "wild_mushroom"),
            Triple(1010f, 2760f, "wild_berry"),
            Triple(1690f, 2780f, "wild_mushroom"),
            Triple(4160f, 2460f, "mountain_herb"),
            Triple(4790f, 1640f, "wild_berry"),
            Triple(5390f, 1560f, "wild_mushroom"),
            Triple(5720f, 1210f, "mountain_herb"),
            Triple(6120f, 820f, "mountain_herb"),
            Triple(1480f, 290f, "wild_berry"),
            Triple(3010f, 340f, "wild_mushroom")
        )
        return spots.mapIndexedNotNull { idx, (x, y, item) ->
            if ((idx + day) % 2 == 0 || idx >= 6) {
                ForageItem(id = "forage_${day}_$idx", itemId = item, x = x, y = y)
            } else null
        }
    }

    fun createInitialNpcs(): List<NpcState> = listOf(
        NpcState(
            id = "bima",
            name = "Pak Bima",
            role = "Pedagang Toko Benih",
            gender = Gender.BOY,
            hairStyle = 2,
            hairColor = Color(0xFF4F3828),
            skinTone = Color(0xFFE5AE84),
            outfitColor = Color(0xFF3E7C41),
            accentColor = Color(0xFFF2D078),
            hatStyle = 3,
            x = 3360f,
            y = 995f,
            favoriteItems = setOf("corn", "pumpkin", "dish_pumpkin_soup"),
            opensShop = true
        ),
        NpcState(
            id = "sari",
            name = "Ibu Sari",
            role = "Koki Warung Desa",
            gender = Gender.GIRL,
            hairStyle = 3,
            hairColor = Color(0xFF3A241A),
            skinTone = Color(0xFFF6C8A4),
            outfitColor = Color(0xFFC94B4B),
            accentColor = Color(0xFFFFF5E1),
            hatStyle = 2,
            x = 3755f,
            y = 1005f,
            favoriteItems = setOf("milk", "egg", "strawberry", "dish_berry_pudding")
        ),
        NpcState(
            id = "darma",
            name = "Pak Darma",
            role = "Pedagang Ternak & Pakan",
            gender = Gender.BOY,
            hairStyle = 1,
            hairColor = Color(0xFF69615B),
            skinTone = Color(0xFFC98B5E),
            outfitColor = Color(0xFF8A5430),
            accentColor = Color(0xFFD99B2B),
            hatStyle = 0,
            x = 3735f,
            y = 1755f,
            favoriteItems = setOf("turnip", "truffle", "dish_omelet"),
            opensLivestockShop = true
        ),
        NpcState(
            id = "rina",
            name = "Rina",
            role = "Pelukis Lembah",
            gender = Gender.GIRL,
            hairStyle = 0,
            hairColor = Color(0xFFA8422B),
            skinTone = Color(0xFFFFDFC4),
            outfitColor = Color(0xFF7B5799),
            accentColor = Color(0xFFF5B7C9),
            hatStyle = 2,
            x = 3380f,
            y = 1365f,
            favoriteItems = setOf("strawberry", "tomato", "dish_salad", "dish_corn_milk")
        ),
        NpcState(
            id = "tono",
            name = "Tono",
            role = "Pemancing Sungai",
            gender = Gender.BOY,
            hairStyle = 0,
            hairColor = Color(0xFF231F26),
            skinTone = Color(0xFFE5AE84),
            outfitColor = Color(0xFF3E6FA8),
            accentColor = Color(0xFF8CD3E8),
            hatStyle = 1,
            x = 2915f,
            y = 1385f,
            favoriteItems = setOf("fish_carp", "fish_catfish", "dish_grilled_fish")
        )
    )

    /**
     * Daily schedule target position & activity label for each villager NPC.
     * Shopkeepers (Pak Bima & Pak Darma) stay reliably near their village stalls so players can always shop with them!
     */
    fun npcScheduleTarget(
        npcId: String,
        minuteOfDay: Int,
        weather: WeatherType,
        isFestival: Boolean = false
    ): Triple<Float, Float, String> {
        val isRaining = weather == WeatherType.HUJAN || weather == WeatherType.BADAI
        val isNight = minuteOfDay >= 1170
        if (isFestival && !isNight && !isRaining) {
            return when (npcId) {
                "bima" -> Triple(3430f, 1175f, "Merayakan Festival di Alun-Alun!")
                "sari" -> Triple(3610f, 1190f, "Menjamu warga di Festival!")
                "darma" -> Triple(3620f, 1340f, "Menikmati keramaian Festival!")
                "rina" -> Triple(3415f, 1335f, "Melukis kemeriahan Festival!")
                else -> Triple(3520f, 1375f, "Bersorak di Alun-Alun Festival!")
            }
        }
        return when (npcId) {
            "bima" -> when {
                isNight -> Triple(3355f, 965f, "Beristirahat di dalam Toko Benih")
                minuteOfDay < 600 -> Triple(3360f, 995f, "Menata benih segar di Toko")
                minuteOfDay < 1080 -> Triple(3365f, 1020f, "Melayani di Toko Benih")
                isRaining -> Triple(3350f, 985f, "Berteduh di teras Toko Benih")
                else -> Triple(3415f, 1085f, "Bersiap menutup Toko Benih")
            }
            "sari" -> when {
                isNight -> Triple(3755f, 970f, "Beristirahat malam di Warung")
                minuteOfDay < 540 && !isRaining -> Triple(3560f, 705f, "Memetik rempah segar pagi")
                minuteOfDay < 990 -> Triple(3755f, 1005f, "Memasak di Warung Desa")
                else -> Triple(3615f, 1210f, "Berbincang di air mancur")
            }
            "darma" -> when {
                isNight -> Triple(3735f, 1730f, "Beristirahat malam di Pondok Ternak")
                isRaining -> Triple(3735f, 1745f, "Menjaga lapak ternak saat hujan")
                minuteOfDay < 1080 -> Triple(3735f, 1765f, "Melayani di Lapak Ternak")
                else -> Triple(3640f, 1520f, "Memeriksa stok pakan ternak")
            }
            "rina" -> when {
                isNight -> Triple(3690f, 1010f, "Beristirahat malam di penginapan")
                isRaining -> Triple(3560f, 1015f, "Melukis hujan dari teras")
                minuteOfDay < 660 -> Triple(4370f, 1265f, "Melukis pemandangan Taman Timur")
                minuteOfDay < 990 -> Triple(3395f, 1365f, "Membuat sketsa air mancur")
                else -> Triple(2975f, 1185f, "Menikmati senja di jembatan")
            }
            else -> when { // tono
                isNight -> Triple(3280f, 970f, "Beristirahat malam di pondok")
                isRaining -> Triple(3185f, 1130f, "Memperbaiki joran pancing")
                minuteOfDay < 780 -> Triple(2915f, 1390f, "Memancing ikan di sungai")
                minuteOfDay < 1050 -> Triple(2955f, 2240f, "Memancing dekat jembatan selatan")
                else -> Triple(3420f, 1320f, "Bercerita di alun-alun")
            }
        }
    }

    fun buildNpcDialogue(
        npc: NpcState,
        weather: WeatherType,
        minuteOfDay: Int,
        hearts: Int,
        farmerName: String
    ): String {
        val greeting = when {
            minuteOfDay < 660 -> "Selamat pagi, $farmerName!"
            minuteOfDay < 960 -> "Halo $farmerName, siang yang cerah di lembah!"
            else -> "Sore yang damai ya, $farmerName."
        }
        val weatherNote = when (weather) {
            WeatherType.CERAH -> "Matahari hangat sekali, kebun luasmu pasti bersinar indah."
            WeatherType.BERAWAN -> "Langit teduh hari ini, nyaman untuk berkeliling lembah."
            WeatherType.BERANGIN -> "Angin bukit bertiup segar! Lihat tanaman dan pepohonan ikut menari."
            WeatherType.HUJAN -> "Hujan menyirami kebunmu secara alami, tanah langsung gembur!"
            WeatherType.BADAI -> "Waduh badai deras! Arus sungai meluap, hati-hati di jembatan ya."
        }
        val personal = when (npc.id) {
            "bima" -> if (hearts >= 3) {
                "Selamat datang di Toko Benihku! Kini tersedia juga benih Semangka, Bluberi, dan Daun Teh!"
            } else {
                "Toko Benih cuma ada di lapakku ini! Aku jual benih sayuran, buah, daun teh, dan pupuk."
            }
            "sari" -> if (hearts >= 3) {
                "Aroma masakanmu harum sampai alun-alun! Cobalah Kue Keju Desa dan Teh Susu Hangat!"
            } else {
                "Kalau tenaga berkurang setelah menjelajah lembah luas, masaklah hasil panenmu di tungku rumah!"
            }
            "darma" -> if (hearts >= 3) {
                "Ternakmu tampak bahagia! Olah susu, telur, dan bulu domba di Mesin Olahan samping kandang ya!"
            } else {
                "Di Lapak Ternakku kamu bisa membeli ayam, sapi, babi, dan domba berbulu wol lebat!"
            }
            "rina" -> if (hearts >= 3) {
                "Taman Bukit Timur dan Hutan Sakura Selatan jadi spot favoritku untuk melukis, $farmerName!"
            } else {
                "Lembah ini luas sekali! Sudah pernah jalan ke kolam teratai selatan atau gazebo timur?"
            }
            else -> if (hearts >= 3) {
                "Di sungai dekat jembatan selatan dan kolam teratai, ikan besar sering menyambar kail!"
            } else {
                "Bawa pancing ke tepi sungai, jembatan, atau dermaga kolam selatan lalu tarik saat pelampung goyang!"
            }
        }
        return "$greeting $weatherNote $personal"
    }

    fun windField(x: Float, y: Float, time: Float, weather: WeatherType): Float {
        val gust = sin(time * 1.4f + x * 0.0045f + y * 0.0025f) * weather.windGust
        val ripple = sin(time * 3.1f + x * 0.012f) * (weather.windBase * 0.35f)
        return weather.windBase + gust + ripple
    }

    fun cropWindSensitivity(cropId: String): Float = when (cropId) {
        "corn" -> 1.55f
        "tomato", "tea_leaf" -> 1.25f
        "strawberry", "carrot", "blueberry" -> 1.05f
        "turnip", "potato" -> 0.85f
        "cabbage", "pumpkin", "watermelon" -> 0.55f
        else -> 0.9f
    }

    fun dist(x1: Float, y1: Float, x2: Float, y2: Float): Float = hypot(x2 - x1, y2 - y1)
}
