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

    // --- WEST-NORTH: Farmer's Homestead (Scaled realistically vs player height ~70f) ---
    val farmhouseRect = Rect(270f, 475f, 610f, 725f)
    val farmhouseDoor = Pair(440f, 748f)
    val kitchenHearthPos = Pair(668f, 695f)
    val shippingBinPos = Pair(762f, 718f)
    val gardenWellPos = Pair(195f, 825f)
    val scarecrowPos = Pair(1108f, 1085f)

    // --- CENTER-WEST: Grand Livestock Pasture & Northern Mine ---
    val redBarnRect = Rect(1390f, 515f, 1720f, 745f)
    val barnDoorPos = Pair(1555f, 760f)
    val chickenCoopRect = Rect(1785f, 565f, 2025f, 740f)
    val chickenCoopDoorPos = Pair(1905f, 755f)
    val artisanStationPos = Pair(2095f, 795f)        // 3D Artisan Cheese/Mayo/Loom/Tea Station!
    val pigPenRect = Rect(1450f, 1340f, 1790f, 1595f) // Walkable mud wallow pen
    val pastureBounds = Rect(1360f, 765f, 2240f, 1650f)
    val mineEntrancePos = Pair(2080f, 472f)            // 3D Northern Hilltop Mine Shaft!

    // --- SOUTH-WEST: Sakura Grove & Lily-Pad Pond ---
    val pondCenter = Pair(1210f, 2410f)
    const val POND_RX = 250f
    const val POND_RY = 155f
    val pondDockRect = Rect(930f, 2375f, 1065f, 2445f)

    // --- EAST SIDE: Bustling Village Square & Enterable Shops ---
    val bimaShopRect = Rect(3170f, 755f, 3460f, 965f)
    val bimaShopDoor = Pair(3315f, 982f)
    val sariBakeryRect = Rect(3590f, 755f, 3880f, 965f)
    val sariBakeryDoor = Pair(3735f, 982f)
    val darmaRanchRect = Rect(3610f, 1525f, 3910f, 1740f)
    val darmaRanchDoor = Pair(3760f, 1756f)
    val villageFountainPos = Pair(3520f, 1260f)
    val noticeboardPos = Pair(3175f, 1110f)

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

    // Every lamp post sits cleanly on road shoulders or outside the Bundaran outer curb (r=292f) — zero blocking!
    val lampPosts: List<LampPost> = listOf(
        LampPost(575f, 895f),
        LampPost(1140f, 795f),
        LampPost(1225f, 1095f),
        LampPost(2420f, 1095f),
        LampPost(2900f, 1095f),
        LampPost(3314f, 1054f),
        LampPost(3726f, 1054f),
        LampPost(3314f, 1466f),
        LampPost(3726f, 1466f),
        LampPost(3640f, 1985f),
        LampPost(4140f, 1140f),
        LampPost(4380f, 1140f),
        LampPost(2425f, 2245f),
        LampPost(2925f, 2245f),
        LampPost(3480f, 2255f)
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
        TreeSpot(175f, 630f, 50f, TreeKind.ORCHARD),
        TreeSpot(715f, 505f, 54f, TreeKind.ORCHARD),
        TreeSpot(890f, 540f, 56f, TreeKind.OAK),
        TreeSpot(1090f, 500f, 58f, TreeKind.PINE),
        TreeSpot(1250f, 560f, 54f, TreeKind.SAKURA),
        TreeSpot(2210f, 560f, 58f, TreeKind.OAK),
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
        TreeSpot(4960f, 1135f, 62f, TreeKind.PINE),
        TreeSpot(4840f, 1740f, 60f, TreeKind.OAK),
        TreeSpot(4420f, 1680f, 56f, TreeKind.SAKURA),
        // South-East Rolling Valley & Shrine Woods
        TreeSpot(3140f, 2560f, 60f, TreeKind.SAKURA),
        TreeSpot(3460f, 2555f, 56f, TreeKind.OAK),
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

    // Solid colliders (matched to expanded building bases, clear front doorways!)
    val solidColliders: List<Rect> = listOf(
        Rect(284f, 535f, 596f, 718f),      // Farmhouse base
        Rect(1404f, 575f, 1706f, 738f),    // Red Barn base
        Rect(1798f, 615f, 2012f, 734f),    // Chicken Coop base
        Rect(3184f, 815f, 3446f, 958f),    // Pak Bima Seed Shop
        Rect(3604f, 815f, 3866f, 958f),    // Ibu Sari Bakery
        Rect(3624f, 1585f, 3896f, 1732f),  // Pak Darma Ranch Shop
        Rect(3465f, 1208f, 3575f, 1312f),  // Village Fountain
        Rect(4510f, 1185f, 4680f, 1280f)   // East Gazebo base
    )

    fun doorPosFor(room: InteriorRoomType): Pair<Float, Float> = when (room) {
        InteriorRoomType.FARMHOUSE -> farmhouseDoor
        InteriorRoomType.RED_BARN -> barnDoorPos
        InteriorRoomType.CHICKEN_COOP -> chickenCoopDoorPos
        InteriorRoomType.BIMA_SHOP -> bimaShopDoor
        InteriorRoomType.SARI_BAKERY -> sariBakeryDoor
        InteriorRoomType.DARMA_RANCH -> darmaRanchDoor
        InteriorRoomType.NONE -> farmhouseDoor
    }

    fun exitOutsidePosFor(room: InteriorRoomType): Pair<Float, Float> {
        val (dx, dy) = doorPosFor(room)
        return Pair(dx, dy + 28f)
    }

    fun findEnterableDoorAt(x: Float, y: Float, maxDist: Float = 66f): InteriorRoomType? {
        val doors = listOf(
            InteriorRoomType.FARMHOUSE to farmhouseDoor,
            InteriorRoomType.RED_BARN to barnDoorPos,
            InteriorRoomType.CHICKEN_COOP to chickenCoopDoorPos,
            InteriorRoomType.BIMA_SHOP to bimaShopDoor,
            InteriorRoomType.SARI_BAKERY to sariBakeryDoor,
            InteriorRoomType.DARMA_RANCH to darmaRanchDoor
        )
        return doors
            .map { (type, pos) -> type to dist(x, y, pos.first, pos.second) }
            .filter { it.second < maxDist }
            .minByOrNull { it.second }
            ?.first
    }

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
            x = 3315f,
            y = 1020f,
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
            x = 3735f,
            y = 1020f,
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
            x = 3760f,
            y = 1790f,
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
        ),
        // --- Bustling Village Crowd NPCs ---
        NpcState(
            id = "tari",
            name = "Tari",
            role = "Penjual Bunga",
            gender = Gender.GIRL,
            hairStyle = 2,
            hairColor = Color(0xFF5A3122),
            skinTone = Color(0xFFF2C19E),
            outfitColor = Color(0xFFE86F92),
            accentColor = Color(0xFFFFE57F),
            hatStyle = 2,
            x = 3455f,
            y = 1145f,
            favoriteItems = setOf("carrot", "strawberry", "wild_berry")
        ),
        NpcState(
            id = "laras",
            name = "Laras",
            role = "Pengunjung Pasar",
            gender = Gender.GIRL,
            hairStyle = 1,
            hairColor = Color(0xFF2B211E),
            skinTone = Color(0xFFEBC09C),
            outfitColor = Color(0xFF4CA88B),
            accentColor = Color(0xFFFFF0D4),
            hatStyle = 0,
            x = 3595f,
            y = 1165f,
            favoriteItems = setOf("tomato", "milk", "tea_leaf")
        ),
        NpcState(
            id = "budi",
            name = "Budi",
            role = "Tukang Kayu",
            gender = Gender.BOY,
            hairStyle = 1,
            hairColor = Color(0xFF3A2A20),
            skinTone = Color(0xFFD69A6F),
            outfitColor = Color(0xFF9C5E34),
            accentColor = Color(0xFFE6C27A),
            hatStyle = 1,
            x = 3245f,
            y = 1265f,
            favoriteItems = setOf("wood", "corn", "potato")
        ),
        NpcState(
            id = "maya",
            name = "Maya",
            role = "Pembuat Roti",
            gender = Gender.GIRL,
            hairStyle = 3,
            hairColor = Color(0xFF6B3E26),
            skinTone = Color(0xFFF7CEAE),
            outfitColor = Color(0xFFE39E3B),
            accentColor = Color(0xFFFFFFFF),
            hatStyle = 3,
            x = 3665f,
            y = 1095f,
            favoriteItems = setOf("egg", "milk", "pumpkin")
        ),
        NpcState(
            id = "andi",
            name = "Andi",
            role = "Kurir Lembah",
            gender = Gender.BOY,
            hairStyle = 0,
            hairColor = Color(0xFF1F1C1B),
            skinTone = Color(0xFFDFAC84),
            outfitColor = Color(0xFF3C78A8),
            accentColor = Color(0xFFF2C84B),
            hatStyle = 1,
            x = 2990f,
            y = 1225f,
            favoriteItems = setOf("turnip", "wild_mushroom", "watermelon")
        ),
        NpcState(
            id = "siti",
            name = "Siti",
            role = "Peracik Herbal",
            gender = Gender.GIRL,
            hairStyle = 0,
            hairColor = Color(0xFF33221A),
            skinTone = Color(0xFFE6B58E),
            outfitColor = Color(0xFF56944D),
            accentColor = Color(0xFFB3E5A8),
            hatStyle = 2,
            x = 3530f,
            y = 1450f,
            favoriteItems = setOf("mountain_herb", "tea_leaf", "blueberry")
        ),
        NpcState(
            id = "joko",
            name = "Joko",
            role = "Penjaga Jembatan",
            gender = Gender.BOY,
            hairStyle = 2,
            hairColor = Color(0xFF47413D),
            skinTone = Color(0xFFC99068),
            outfitColor = Color(0xFF5E6D7A),
            accentColor = Color(0xFFD99B2B),
            hatStyle = 0,
            x = 2380f,
            y = 1215f,
            favoriteItems = setOf("fish_carp", "cabbage", "potato")
        ),
        NpcState(
            id = "nisa",
            name = "Nisa",
            role = "Penyanyi Alun-Alun",
            gender = Gender.GIRL,
            hairStyle = 2,
            hairColor = Color(0xFF4F2B1D),
            skinTone = Color(0xFFF5C9A8),
            outfitColor = Color(0xFF9E5EB8),
            accentColor = Color(0xFFFFD6E4),
            hatStyle = 0,
            x = 3425f,
            y = 1320f,
            favoriteItems = setOf("strawberry", "blueberry", "wild_berry")
        ),
        NpcState(
            id = "rendi",
            name = "Rendi",
            role = "Pendaki Bukit",
            gender = Gender.BOY,
            hairStyle = 3,
            hairColor = Color(0xFF3D2C1F),
            skinTone = Color(0xFFD99E72),
            outfitColor = Color(0xFFCC5833),
            accentColor = Color(0xFFE8D5B0),
            hatStyle = 1,
            x = 4280f,
            y = 1245f,
            favoriteItems = setOf("mountain_herb", "wild_mushroom", "corn")
        ),
        NpcState(
            id = "dewi",
            name = "Dewi",
            role = "Pengamat Alam",
            gender = Gender.GIRL,
            hairStyle = 1,
            hairColor = Color(0xFF2E1E17),
            skinTone = Color(0xFFEFC19E),
            outfitColor = Color(0xFF3A8FB8),
            accentColor = Color(0xFFFFF5CC),
            hatStyle = 2,
            x = 1295f,
            y = 2340f,
            favoriteItems = setOf("wild_berry", "tomato", "watermelon")
        ),
        NpcState(
            id = "fajar",
            name = "Fajar",
            role = "Pemuda Desa",
            gender = Gender.BOY,
            hairStyle = 0,
            hairColor = Color(0xFF2B221D),
            skinTone = Color(0xFFE2AE85),
            outfitColor = Color(0xFF2F8C66),
            accentColor = Color(0xFFF5C842),
            hatStyle = 3,
            x = 1210f,
            y = 955f,
            favoriteItems = setOf("carrot", "corn", "pumpkin")
        )
    )

    /**
     * Daily schedule target position & activity label for all 16 villager NPCs.
     * Shopkeepers stay reliably near their shops so players can always visit & trade!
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
                "tari" -> Triple(3495f, 1120f, "Membagikan bunga Festival!")
                "laras" -> Triple(3660f, 1265f, "Berfoto di Festival Lembah!")
                "budi" -> Triple(3350f, 1255f, "Memasang lentera Festival!")
                "maya" -> Triple(3575f, 1110f, "Membawa kue Festival!")
                "andi" -> Triple(3385f, 1165f, "Berbincang ramai di Festival!")
                "siti" -> Triple(3565f, 1410f, "Menyeduh teh hangat Festival!")
                "joko" -> Triple(3300f, 1295f, "Menjaga ketertiban Festival!")
                "nisa" -> Triple(3485f, 1385f, "Bernyanyi di panggung Festival!")
                "rendi" -> Triple(3690f, 1320f, "Pulang gunung untuk Festival!")
                "dewi" -> Triple(3440f, 1415f, "Menikmati suasana Festival!")
                "fajar" -> Triple(3520f, 1085f, "Bersorak di gerbang Festival!")
                else -> Triple(3520f, 1375f, "Bersorak di Alun-Alun Festival!")
            }
        }
        return when (npcId) {
            "bima" -> when {
                isNight -> Triple(3315f, 995f, "Menutup Toko Benih")
                minuteOfDay < 600 -> Triple(3315f, 1015f, "Menata benih segar di Toko")
                minuteOfDay < 1080 -> Triple(3315f, 1030f, "Melayani di Toko Benih")
                isRaining -> Triple(3315f, 1005f, "Berteduh di teras Toko Benih")
                else -> Triple(3390f, 1085f, "Bersiap menutup Toko Benih")
            }
            "sari" -> when {
                isNight -> Triple(3735f, 995f, "Menutup Warung Desa")
                minuteOfDay < 540 && !isRaining -> Triple(3545f, 945f, "Memetik rempah segar pagi")
                minuteOfDay < 990 -> Triple(3735f, 1020f, "Memasak di Warung Desa")
                else -> Triple(3615f, 1210f, "Berbincang di air mancur")
            }
            "darma" -> when {
                isNight -> Triple(3760f, 1775f, "Menutup Pondok Ternak")
                isRaining -> Triple(3760f, 1785f, "Menjaga lapak ternak saat hujan")
                minuteOfDay < 1080 -> Triple(3760f, 1800f, "Melayani di Lapak Ternak")
                else -> Triple(3640f, 1520f, "Memeriksa stok pakan ternak")
            }
            "rina" -> when {
                isNight -> Triple(3690f, 1055f, "Berjalan pulang sore")
                isRaining -> Triple(3560f, 1045f, "Melukis hujan dari teras")
                minuteOfDay < 660 -> Triple(4370f, 1265f, "Melukis pemandangan Taman Timur")
                minuteOfDay < 990 -> Triple(3395f, 1365f, "Membuat sketsa air mancur")
                else -> Triple(2975f, 1215f, "Menikmati senja di jembatan")
            }
            "tari" -> when {
                isNight -> Triple(3430f, 1110f, "Merapikan keranjang bunga")
                minuteOfDay < 720 -> Triple(3445f, 1145f, "Menjual bunga segar di Bundaran")
                minuteOfDay < 1020 -> Triple(3610f, 1345f, "Menyiram pot bunga alun-alun")
                else -> Triple(3380f, 1185f, "Berbincang dengan warga")
            }
            "laras" -> when {
                minuteOfDay < 660 -> Triple(3350f, 1055f, "Berbelanja di Toko Benih")
                minuteOfDay < 900 -> Triple(3630f, 1145f, "Berkeliling pasar desa")
                else -> Triple(3495f, 1385f, "Bersantai di tepi air mancur")
            }
            "budi" -> when {
                minuteOfDay < 700 -> Triple(3225f, 1255f, "Memeriksa papan pengumuman")
                minuteOfDay < 1020 -> Triple(3415f, 1430f, "Merawat bangku alun-alun")
                else -> Triple(3675f, 1065f, "Mampir ke Warung Ibu Sari")
            }
            "maya" -> when {
                minuteOfDay < 750 -> Triple(3685f, 1060f, "Membantu di Warung Ibu Sari")
                minuteOfDay < 1020 -> Triple(3565f, 1160f, "Menawarkan roti hangat")
                else -> Triple(3430f, 1295f, "Beristirahat di Bundaran")
            }
            "andi" -> when {
                minuteOfDay < 600 -> Triple(1650f, 1205f, "Mengantar surat ke padang ternak")
                minuteOfDay < 840 -> Triple(2990f, 1220f, "Melintasi Jembatan Utara")
                minuteOfDay < 1050 -> Triple(3545f, 1195f, "Mengantar paket di desa")
                else -> Triple(3280f, 1240f, "Beristirahat dari perjalanan")
            }
            "siti" -> when {
                minuteOfDay < 720 -> Triple(3535f, 1445f, "Meracik teh herbal desa")
                minuteOfDay < 1000 -> Triple(4060f, 1235f, "Mencari tanaman obat timur")
                else -> Triple(3620f, 1360f, "Berbagi cerita di Bundaran")
            }
            "joko" -> when {
                minuteOfDay < 840 -> Triple(2370f, 1215f, "Berjaga di Jembatan Utara")
                else -> Triple(2385f, 2350f, "Berjaga di Jembatan Selatan")
            }
            "nisa" -> when {
                minuteOfDay < 680 -> Triple(3430f, 1335f, "Berlatih lagu di alun-alun")
                minuteOfDay < 980 -> Triple(4420f, 1225f, "Bernyanyi di dekat Gazebo Timur")
                else -> Triple(3530f, 1365f, "Menghibur warga sore hari")
            }
            "rendi" -> when {
                minuteOfDay < 760 -> Triple(4890f, 1295f, "Menjelajah lereng pegunungan")
                minuteOfDay < 1020 -> Triple(4280f, 1245f, "Beristirahat sepulang mendaki")
                else -> Triple(3680f, 1245f, "Menceritakan puncak gunung")
            }
            "dewi" -> when {
                minuteOfDay < 780 -> Triple(1310f, 2345f, "Mengamati teratai kolam selatan")
                else -> Triple(2960f, 2355f, "Menikmati angin jembatan selatan")
            }
            "fajar" -> when {
                minuteOfDay < 660 -> Triple(1185f, 945f, "Menyapa di jalan menuju kebun")
                minuteOfDay < 960 -> Triple(1845f, 1205f, "Jalan santai di padang ternak")
                else -> Triple(3350f, 1210f, "Berkumpul sore di Bundaran")
            }
            else -> when { // tono
                isNight -> Triple(3260f, 1020f, "Merapikan alat pancing")
                isRaining -> Triple(3185f, 1145f, "Memperbaiki joran pancing")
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
                "Masuk saja ke dalam Toko Benihku! Kini tersedia juga benih Semangka, Bluberi, dan Daun Teh!"
            } else {
                "Toko Benihku bisa dimasuki lho! Aku jual benih sayuran, buah, daun teh, dan pupuk."
            }
            "sari" -> if (hearts >= 3) {
                "Silakan mampir ke dalam Warungku! Aroma kue dan sup hangat selalu menanti!"
            } else {
                "Kalau tenaga berkurang setelah menjelajah lembah luas, masaklah hasil panenmu di tungku rumah!"
            }
            "darma" -> if (hearts >= 3) {
                "Masuk saja ke Pondok Ternakku! Olah susu, telur, dan bulu domba di Mesin Olahan samping kandang!"
            } else {
                "Di Pondok Ternakku kamu bisa membeli ayam, sapi, babi, dan domba berbulu wol lebat!"
            }
            "rina" -> if (hearts >= 3) {
                "Taman Bukit Timur dan Hutan Sakura Selatan jadi spot favoritku untuk melukis, $farmerName!"
            } else {
                "Lembah ini luas sekali! Sudah pernah jalan ke kolam teratai selatan atau gazebo timur?"
            }
            "tari" -> "Kalau punya wortel manis segar dari kebunmu, mampir ya! Aku suka sekali warna cerahnya!"
            "laras" -> "Ramai sekali alun-alun desa hari ini! Semua toko dan rumah sekarang terasa luas dan nyaman."
            "budi" -> "Aku baru selesai merapikan rangka kayu rumah, kandang ternak, dan toko-toko desa supaya lebih lega!"
            "maya" -> "Kue hangat dari Warung Ibu Sari paling nikmat dimakan habis lari keliling lembah!"
            "andi" -> "Jalan setapak desa sudah rapi dan bebas lampu penghalang, jadi mengantar paket makin cepat!"
            "siti" -> "Herbal dari pegunungan timur dan daun teh segar sangat ampuh memulihkan tenaga."
            "joko" -> "Jembatan utara dan selatan aman dilintasi! Lompat saja kalau ingin bersenang-senang di tepian."
            "nisa" -> "Nada angin lembah dan riak sungai selalu jadi inspirasi lagu baruku hari ini!"
            "rendi" -> "Air terjun dan kuil puncak di timur luar biasa indahnya kalau cuaca sedang cerah."
            "dewi" -> "Kolam teratai selatan penuh bunga merah muda tiap pagi. Pas sekali untuk bersantai."
            "fajar" -> "Coba tahan tombol Lari atau tekan Lompat saat menjelajah kebunmu, terasa makin seru!"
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
