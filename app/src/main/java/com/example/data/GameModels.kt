package com.example.data

import androidx.compose.ui.graphics.Color

enum class Gender(val label: String) {
    BOY("Cowo"),
    GIRL("Cewe")
}

enum class Season(val label: String) {
    SEMI("Semi"),
    PANAS("Panas"),
    GUGUR("Gugur"),
    HUJAN("Hujan"),
    DINGIN("Salju")
}

enum class WeatherType(
    val label: String,
    val windBase: Float,
    val windGust: Float,
    val rainRate: Float,
    val riverSpeed: Float,
    val riverSwell: Float,
    val evapRate: Float
) {
    CERAH("Cerah", 0.25f, 0.2f, 0f, 1.0f, 0f, 0.015f),
    BERAWAN("Berawan", 0.45f, 0.35f, 0f, 1.15f, 2f, 0.009f),
    BERANGIN("Berangin", 1.25f, 0.9f, 0f, 1.45f, 4f, 0.014f),
    HUJAN("Hujan", 0.9f, 0.65f, 0.65f, 1.9f, 10f, 0f),
    BADAI("Badai", 1.85f, 1.35f, 1.0f, 2.75f, 18f, 0f)
}

enum class ToolType(val label: String, val shortLabel: String) {
    HOE("Cangkul", "Cangkul"),
    WATERING_CAN("Penyiram", "Siram"),
    SEEDS("Benih", "Benih"),
    HAND("Tangan", "Panen"),
    SICKLE("Sabit", "Sabit"),
    AXE("Kapak", "Kapak"),
    PICKAXE("Beliung", "Beliung"),
    FEED("Pakan", "Pakan"),
    FERTILIZER("Pupuk", "Pupuk"),
    FISHING_ROD("Pancing", "Pancing")
}

enum class FacingDir { DOWN, UP, LEFT, RIGHT }

enum class ItemCategory(val label: String) {
    ALL("Semua"),
    SEED("Benih"),
    CROP("Sayuran"),
    ANIMAL_PRODUCT("Ternak & Ikan"),
    COOKED("Masakan"),
    MATERIAL("Bahan & Bijih"),
    SUPPLY("Perlengkapan")
}

data class CropType(
    val id: String,
    val name: String,
    val seedId: String,
    val seedPrice: Int,
    val sellPrice: Int,
    val daysToGrow: Int,
    val regrows: Boolean,
    val staminaRestore: Int,
    val accentColor: Color,
    val leafColor: Color
)

data class ItemDef(
    val id: String,
    val name: String,
    val category: ItemCategory,
    val sellPrice: Int,
    val buyPrice: Int = 0,
    val staminaRestore: Int = 0,
    val accentColor: Color,
    val description: String
)

data class RecipeDef(
    val id: String,
    val resultItemId: String,
    val name: String,
    val ingredients: Map<String, Int>,
    val staminaRestore: Int,
    val sellPrice: Int,
    val description: String,
    val accentColor: Color
)

enum class AnimalType(
    val label: String,
    val buyPrice: Int,
    val productId: String,
    val productName: String,
    val mass: Float,
    val baseSpeed: Float
) {
    CHICKEN("Ayam", 220, "egg", "Telur Segar", 0.7f, 68f),
    COW("Sapi", 680, "milk", "Susu Segar", 2.2f, 40f),
    PIG("Babi", 520, "truffle", "Jamur Truffle", 1.6f, 48f),
    SHEEP("Domba", 460, "wool", "Bulu Domba Wol", 1.5f, 44f)
}

object GameCatalog {
    val crops: List<CropType> = listOf(
        CropType("turnip", "Lobak", "seed_turnip", 25, 65, 2, false, 14, Color(0xFFF6F2E9), Color(0xFF4CA84A)),
        CropType("carrot", "Wortel", "seed_carrot", 35, 95, 3, false, 18, Color(0xFFEF7B28), Color(0xFF3E9C47)),
        CropType("potato", "Kentang", "seed_potato", 40, 110, 3, false, 20, Color(0xFFD0A46B), Color(0xFF4E9844)),
        CropType("cabbage", "Kubis", "seed_cabbage", 55, 160, 4, false, 22, Color(0xFF7AD064), Color(0xFF3A8541)),
        CropType("tomato", "Tomat", "seed_tomato", 65, 130, 4, true, 18, Color(0xFFE03E32), Color(0xFF3B8C40)),
        CropType("corn", "Jagung", "seed_corn", 75, 155, 5, true, 24, Color(0xFFF5C83B), Color(0xFF4D9E3E)),
        CropType("strawberry", "Stroberi", "seed_strawberry", 90, 210, 4, true, 22, Color(0xFFE63956), Color(0xFF3A9149)),
        CropType("pumpkin", "Labu", "seed_pumpkin", 110, 320, 5, false, 30, Color(0xFFE9791E), Color(0xFF3A7B3B)),
        CropType("tea_leaf", "Daun Teh", "seed_tea_leaf", 85, 135, 3, true, 16, Color(0xFF53B848), Color(0xFF2F7D38)),
        CropType("blueberry", "Bluberi", "seed_blueberry", 95, 225, 4, true, 24, Color(0xFF4263EB), Color(0xFF3B8C40)),
        CropType("watermelon", "Semangka", "seed_watermelon", 125, 360, 5, false, 36, Color(0xFF2E8B57), Color(0xFF3E9C47))
    )

    val cropById: Map<String, CropType> = crops.associateBy { it.id }
    val cropBySeedId: Map<String, CropType> = crops.associateBy { it.seedId }

    val recipes: List<RecipeDef> = listOf(
        RecipeDef(
            id = "r_omelet",
            resultItemId = "dish_omelet",
            name = "Telur Dadar Desa",
            ingredients = mapOf("egg" to 1, "milk" to 1),
            staminaRestore = 48,
            sellPrice = 240,
            description = "Lembut & gurih, dimasak dengan susu segar pagi.",
            accentColor = Color(0xFFF4C542)
        ),
        RecipeDef(
            id = "r_salad",
            resultItemId = "dish_salad",
            name = "Salad Kebun Segar",
            ingredients = mapOf("turnip" to 1, "carrot" to 1, "cabbage" to 1),
            staminaRestore = 52,
            sellPrice = 390,
            description = "Renyaah! Sayuran organik langsung dari kebun lembah.",
            accentColor = Color(0xFF66BA55)
        ),
        RecipeDef(
            id = "r_pumpkin_soup",
            resultItemId = "dish_pumpkin_soup",
            name = "Sup Labu Hangat",
            ingredients = mapOf("pumpkin" to 1, "milk" to 1),
            staminaRestore = 72,
            sellPrice = 540,
            description = "Hangat dan creamy, sangat nikmat saat hujan.",
            accentColor = Color(0xFFE88524)
        ),
        RecipeDef(
            id = "r_corn_milk",
            resultItemId = "dish_corn_milk",
            name = "Susu Jagung Manis",
            ingredients = mapOf("corn" to 1, "milk" to 1),
            staminaRestore = 58,
            sellPrice = 350,
            description = "Minuman manis gurih favorit warga desa.",
            accentColor = Color(0xFFF9DC68)
        ),
        RecipeDef(
            id = "r_berry_pudding",
            resultItemId = "dish_berry_pudding",
            name = "Puding Stroberi",
            ingredients = mapOf("strawberry" to 1, "milk" to 1, "egg" to 1),
            staminaRestore = 68,
            sellPrice = 490,
            description = "Manis segar dengan topping stroberi kebun.",
            accentColor = Color(0xFFE85370)
        ),
        RecipeDef(
            id = "r_grilled_fish",
            resultItemId = "dish_grilled_fish",
            name = "Ikan Bakar Lembah",
            ingredients = mapOf("fish_carp" to 1, "tomato" to 1),
            staminaRestore = 62,
            sellPrice = 360,
            description = "Ikan sungai segar dibakar dengan sambal tomat.",
            accentColor = Color(0xFFD97236)
        ),
        RecipeDef(
            id = "r_stir_fry",
            resultItemId = "dish_stir_fry",
            name = "Tumis Kentang Wortel",
            ingredients = mapOf("potato" to 1, "carrot" to 1, "tomato" to 1),
            staminaRestore = 64,
            sellPrice = 420,
            description = "Hidangan rumahan penambah tenaga bertani.",
            accentColor = Color(0xFFD96432)
        ),
        RecipeDef(
            id = "r_truffle_risotto",
            resultItemId = "dish_truffle_risotto",
            name = "Nasi Jamur Truffle",
            ingredients = mapOf("truffle" to 1, "milk" to 1, "corn" to 1),
            staminaRestore = 95,
            sellPrice = 780,
            description = "Masakan istimewa beraroma harum jamur truffle.",
            accentColor = Color(0xFFA87D52)
        ),
        RecipeDef(
            id = "r_cheesecake",
            resultItemId = "dish_cheesecake",
            name = "Kue Keju Desa",
            ingredients = mapOf("cheese" to 1, "egg" to 1),
            staminaRestore = 85,
            sellPrice = 560,
            description = "Kue keju lembut dari hasil olahan susu lembah.",
            accentColor = Color(0xFFF6D365)
        ),
        RecipeDef(
            id = "r_valley_tea",
            resultItemId = "dish_valley_tea",
            name = "Teh Susu Hangat",
            ingredients = mapOf("tea_leaf" to 1, "milk" to 1),
            staminaRestore = 68,
            sellPrice = 410,
            description = "Teh hijau seduh susu hangat, memulihkan lelah seketika.",
            accentColor = Color(0xFF70C178)
        ),
        RecipeDef(
            id = "r_melon_sorbet",
            resultItemId = "dish_melon_sorbet",
            name = "Sorbet Semangka Beri",
            ingredients = mapOf("watermelon" to 1, "blueberry" to 1),
            staminaRestore = 92,
            sellPrice = 740,
            description = "Pencuci mulut segar manis buah kebun lembah.",
            accentColor = Color(0xFFFF6B7A)
        )
    )

    val items: Map<String, ItemDef> = buildMap {
        // Seeds
        crops.forEach { crop ->
            put(
                crop.seedId,
                ItemDef(
                    id = crop.seedId,
                    name = "Benih ${crop.name}",
                    category = ItemCategory.SEED,
                    sellPrice = crop.seedPrice / 2,
                    buyPrice = crop.seedPrice,
                    accentColor = crop.accentColor,
                    description = "Tumbuh ${crop.daysToGrow} hari${if (crop.regrows) " (panen berulang)" else ""}."
                )
            )
            put(
                crop.id,
                ItemDef(
                    id = crop.id,
                    name = crop.name,
                    category = ItemCategory.CROP,
                    sellPrice = crop.sellPrice,
                    staminaRestore = crop.staminaRestore,
                    accentColor = crop.accentColor,
                    description = "Hasil panen segar Lembah Panen."
                )
            )
        }
        // Animal products & fish & feed
        put("egg", ItemDef("egg", "Telur Segar", ItemCategory.ANIMAL_PRODUCT, 75, staminaRestore = 18, accentColor = Color(0xFFFFF3D4), description = "Telur hangat dari ayam bahagia."))
        put("milk", ItemDef("milk", "Susu Segar", ItemCategory.ANIMAL_PRODUCT, 145, staminaRestore = 28, accentColor = Color(0xFFF5FAFF), description = "Susu murni bergizi dari sapi perah."))
        put("truffle", ItemDef("truffle", "Jamur Truffle", ItemCategory.ANIMAL_PRODUCT, 260, staminaRestore = 32, accentColor = Color(0xFF7D5A44), description = "Jamur langka temuan babi di tanah lembab."))
        put("wool", ItemDef("wool", "Bulu Domba Wol", ItemCategory.ANIMAL_PRODUCT, 190, accentColor = Color(0xFFF9F6EE), description = "Wol lembut domba, bisa dipintal menjadi Benang Wol bernilai tinggi."))
        put("cheese", ItemDef("cheese", "Keju Lembah", ItemCategory.ANIMAL_PRODUCT, 275, staminaRestore = 40, accentColor = Color(0xFFF7CA44), description = "Keju gurih olahan susu sapi di Mesin Olahan."))
        put("mayonnaise", ItemDef("mayonnaise", "Mayones Emas", ItemCategory.ANIMAL_PRODUCT, 170, staminaRestore = 25, accentColor = Color(0xFFFFEFA8), description = "Mayones creamy olahan telur segar."))
        put("yarn", ItemDef("yarn", "Benang Wol Halus", ItemCategory.ANIMAL_PRODUCT, 360, accentColor = Color(0xFFFFB7C5), description = "Gulungan benang wol lembut hasil alat tenun."))
        put("truffle_oil", ItemDef("truffle_oil", "Minyak Truffle", ItemCategory.ANIMAL_PRODUCT, 590, accentColor = Color(0xFFD99A3B), description = "Minyak truffle emas mewah bernilai jual sangat tinggi."))
        put("green_tea", ItemDef("green_tea", "Teh Hijau Lembah", ItemCategory.COOKED, 230, staminaRestore = 45, accentColor = Color(0xFF56B85C), description = "Seduhan teh hijau aromatik dari daun teh kebun."))
        put("fish_carp", ItemDef("fish_carp", "Ikan Mas Sungai", ItemCategory.ANIMAL_PRODUCT, 120, staminaRestore = 24, accentColor = Color(0xFFE88635), description = "Ikan sungai lincah hasil pancingan."))
        put("fish_catfish", ItemDef("fish_catfish", "Ikan Lele Lembah", ItemCategory.ANIMAL_PRODUCT, 165, staminaRestore = 28, accentColor = Color(0xFF546873), description = "Sering muncul saat sungai deras atau hujan."))
        put("feed", ItemDef("feed", "Pakan Ternak", ItemCategory.SUPPLY, 10, buyPrice = 20, accentColor = Color(0xFFDDB05B), description = "Taburkan di kandang agar ayam, sapi, dan babi kenyang."))
        put("fertilizer", ItemDef("fertilizer", "Pupuk Subur", ItemCategory.SUPPLY, 15, buyPrice = 35, accentColor = Color(0xFF7CB342), description = "Taburkan ke tanah agar panen lebih melimpah & berpeluang Panen Emas!"))
        put("weed_herb", ItemDef("weed_herb", "Herba Liar", ItemCategory.CROP, 20, staminaRestore = 10, accentColor = Color(0xFF5DA956), description = "Dipotong dengan sabit, bisa dimakan atau dijual."))
        put("wild_mushroom", ItemDef("wild_mushroom", "Jamur Hutan", ItemCategory.CROP, 55, staminaRestore = 18, accentColor = Color(0xFFC7844B), description = "Jamur segar hasil meramban di tepi hutan lembah."))
        put("wild_berry", ItemDef("wild_berry", "Beri Gunung", ItemCategory.CROP, 70, staminaRestore = 22, accentColor = Color(0xFF9C3E7A), description = "Beri manis alami dari semak pegunungan timur."))
        put("mountain_herb", ItemDef("mountain_herb", "Herba Puncak", ItemCategory.CROP, 90, staminaRestore = 30, accentColor = Color(0xFF42C4A2), description = "Daun aromatik langka pemulih tenaga di dekat kuil puncak."))

        // Materials, Mining Ores & Romance Proposal Feather
        put("wood", ItemDef("wood", "Kayu Lembah", ItemCategory.MATERIAL, 18, accentColor = Color(0xFF9C6639), description = "Dipanen memakai Kapak di pohon lembah. Untuk perluas rumah & kandang."))
        put("stone", ItemDef("stone", "Batu Lembah", ItemCategory.MATERIAL, 20, accentColor = Color(0xFF8C969E), description = "Dipecah memakai Beliung di batu & gua tambang."))
        put("copper_ore", ItemDef("copper_ore", "Bijih Tembaga", ItemCategory.MATERIAL, 65, accentColor = Color(0xFFD67C43), description = "Bijih tambang untuk upgrade alat ke Lv 2 (Tembaga)."))
        put("silver_ore", ItemDef("silver_ore", "Bijih Perak", ItemCategory.MATERIAL, 125, accentColor = Color(0xFFC9D6DF), description = "Bijih langka lantai dalam gua untuk upgrade alat ke Lv 3 (Perak)."))
        put("gold_ore", ItemDef("gold_ore", "Bijih Emas", ItemCategory.MATERIAL, 240, accentColor = Color(0xFFF5C842), description = "Bijih berkilau lantai dasar gua untuk upgrade alat ke Lv 4 (Emas)."))
        put("valley_crystal", ItemDef("valley_crystal", "Kristal Lembah", ItemCategory.MATERIAL, 460, accentColor = Color(0xFF69D7F5), description = "Permata langka gua utara, sangat bernilai tinggi & disukai warga."))
        put("blue_feather", ItemDef("blue_feather", "Bulu Biru", ItemCategory.SUPPLY, 300, buyPrice = 900, accentColor = Color(0xFF4CA8FF), description = "Lambang lamaran tradisional lembah! Berikan pada warga dengan 8+ Hati (Rumah Lv 2+)."))
        put("sprinkler_basic", ItemDef("sprinkler_basic", "Sprinkler Otomatis Lv1", ItemCategory.SUPPLY, 110, buyPrice = 240, accentColor = Color(0xFFD67C43), description = "Menyiram otomatis 4 petak di sekelilingnya tiap pagi & siang tanpa genangan."))
        put("sprinkler_gold", ItemDef("sprinkler_gold", "Sprinkler Emas 3x3", ItemCategory.SUPPLY, 260, buyPrice = 580, accentColor = Color(0xFFF5C842), description = "Menyiram otomatis 8 petak di sekelilingnya (area 3x3) dengan kabut halus."))

        // Cooked dishes
        recipes.forEach { r ->
            put(
                r.resultItemId,
                ItemDef(
                    id = r.resultItemId,
                    name = r.name,
                    category = ItemCategory.COOKED,
                    sellPrice = r.sellPrice,
                    staminaRestore = r.staminaRestore,
                    accentColor = r.accentColor,
                    description = r.description
                )
            )
        }
    }

    val furniture: List<FurnitureDef> = listOf(
        FurnitureDef("rug_flower", "Karpet Bunga Lembah", 240, woodCost = 4, stoneCost = 0, accentColor = Color(0xFFE87A90), description = "Menghangatkan lantai kayu rumah petanimu."),
        FurnitureDef("fireplace_stone", "Perapian Batu", 420, woodCost = 6, stoneCost = 10, accentColor = Color(0xFFD96B38), description = "Api perapian nyaman saat musim hujan & badai."),
        FurnitureDef("bookshelf_oak", "Rak Buku Ek", 320, woodCost = 10, stoneCost = 0, accentColor = Color(0xFF8C5A32), description = "Koleksi buku bertani & resep kuno desa."),
        FurnitureDef("indoor_plant", "Tanaman Hias Pot", 180, woodCost = 2, stoneCost = 2, accentColor = Color(0xFF4CA84A), description = "Menyegarkan sudut ruangan dengan hijau alami."),
        FurnitureDef("tea_table", "Meja Teh Lembah", 360, woodCost = 8, stoneCost = 2, accentColor = Color(0xFFC48F56), description = "Tempat minum teh sore bersama pasangan atau tamu."),
        FurnitureDef("harvest_painting", "Lukisan Panen Raya", 520, woodCost = 4, stoneCost = 0, accentColor = Color(0xFFF2C14E), description = "Karya seni indah pemandangan Lembah Panen.")
    )

    val artisanRecipes: List<ArtisanRecipeDef> = listOf(
        ArtisanRecipeDef("art_cheese", "milk", 1, "cheese", "Mesin Pembuat Keju", 275, "Fermentasi 1x Susu Segar menjadi Keju Lembah bernilai tinggi."),
        ArtisanRecipeDef("art_mayo", "egg", 1, "mayonnaise", "Pengocok Mayones", 170, "Olah 1x Telur Segar menjadi Mayones Emas gurih."),
        ArtisanRecipeDef("art_yarn", "wool", 1, "yarn", "Alat Tenun Wol", 360, "Pintal 1x Bulu Domba Wol menjadi Benang Wol Halus."),
        ArtisanRecipeDef("art_truffle_oil", "truffle", 1, "truffle_oil", "Pemeras Minyak Truffle", 590, "Peras 1x Jamur Truffle menjadi Minyak Truffle emas mewah."),
        ArtisanRecipeDef("art_green_tea", "tea_leaf", 1, "green_tea", "Tong Seduh Teh", 230, "Seduh 1x Daun Teh menjadi Teh Hijau Lembah pemulih tenaga.")
    )

    val trophies: List<TrophyDef> = listOf(
        TrophyDef("tr_first_harvest", "Petani Pemula", "Panen minimal 5 tanaman dari kebunmu.", 180, "", 0, Color(0xFF66BA55)),
        TrophyDef("tr_harvest_master", "Juragan Panen Lembah", "Total panen mencapai 40 tanaman kebun.", 650, "valley_crystal", 1, Color(0xFFF5C842)),
        TrophyDef("tr_artisan_craft", "Perajin & Koki Handal", "Masak & olah minimal 5 hidangan atau produk artisan.", 480, "fertilizer", 4, Color(0xFFE88524)),
        TrophyDef("tr_animal_care", "Sahabat Hewan & Pipo", "Miliki 5+ ternak atau capai 5+ kasih sayang Pipo.", 420, "wool", 1, Color(0xFFF7A3B5)),
        TrophyDef("tr_village_friend", "Warga Desa Terkasih", "Kumpulkan total 20+ Hati keakraban bersama warga.", 520, "dish_cheesecake", 1, Color(0xFFE63956)),
        TrophyDef("tr_blacksmith", "Pandai Besi Sejati", "Upgrade minimal 1 alat bertani ke Lv 2+ di Tambang.", 550, "silver_ore", 2, Color(0xFFC87442)),
        TrophyDef("tr_festival_champ", "Juara Festival Desa", "Menangkan minimal 1 Festival Musim di Alun-Alun.", 750, "valley_crystal", 1, Color(0xFF56CCF2)),
        TrophyDef("tr_cozy_homestead", "Rumah Impian Lembah", "Perluas Rumah ke Lv 2+ atau miliki 3+ perabot 3D.", 600, "seed_watermelon", 2, Color(0xFF9C6639))
    )

    fun toolTierName(level: Int): String = when (level) {
        2 -> "Tembaga"
        3 -> "Perak"
        4 -> "Emas"
        else -> "Kayu"
    }

    fun toolUpgradeCost(currentLevel: Int): ToolUpgradeCost? = when (currentLevel) {
        1 -> ToolUpgradeCost(nextLevel = 2, tierName = "Tembaga", goldCost = 350, oreId = "copper_ore", oreQty = 4, benefit = "Area 2 petak / +50% hasil & hemat tenaga")
        2 -> ToolUpgradeCost(nextLevel = 3, tierName = "Perak", goldCost = 750, oreId = "silver_ore", oreQty = 5, benefit = "Area 3 petak / +100% hasil & super cepat")
        3 -> ToolUpgradeCost(nextLevel = 4, tierName = "Emas", goldCost = 1400, oreId = "gold_ore", oreQty = 5, benefit = "Area 3x3 (9 petak sekaligus!) / panen maksimal")
        else -> null
    }

    fun dailyQuestsForDay(day: Int, season: Season): List<DailyQuestDef> {
        val pool = listOf(
            DailyQuestDef("q_bima_turnip", "bima", "Pak Bima", "Pesanan Lobak Segar", "turnip", 2, rewardGold = 240, rewardItemId = "seed_strawberry", rewardItemQty = 2),
            DailyQuestDef("q_sari_milk", "sari", "Ibu Sari", "Susu untuk Roti Pagi", "milk", 1, rewardGold = 280, rewardItemId = "dish_omelet", rewardItemQty = 1),
            DailyQuestDef("q_darma_wood", "darma", "Pak Darma", "Perbaikan Pagar Kandang", "wood", 5, rewardGold = 260, rewardItemId = "feed", rewardItemQty = 5),
            DailyQuestDef("q_rina_fish", "rina", "Rina", "Ikan Sungai untuk Sup", "fish_carp", 1, rewardGold = 310, rewardItemId = "copper_ore", rewardItemQty = 2),
            DailyQuestDef("q_tari_carrot", "tari", "Tari", "Wortel Manis Kebun", "carrot", 2, rewardGold = 270, rewardItemId = "seed_corn", rewardItemQty = 2),
            DailyQuestDef("q_bima_stone", "bima", "Pak Bima", "Batu Jalan Pasar", "stone", 5, rewardGold = 250, rewardItemId = "seed_pumpkin", rewardItemQty = 2),
            DailyQuestDef("q_sari_egg", "sari", "Ibu Sari", "Telur Segar Kue Lembah", "egg", 2, rewardGold = 290, rewardItemId = "dish_berry_pudding", rewardItemQty = 1),
            DailyQuestDef("q_darma_copper", "darma", "Pak Darma", "Bijih Tembaga Bengkel", "copper_ore", 2, rewardGold = 380, rewardItemId = "silver_ore", rewardItemQty = 1)
        )
        val start = ((day - 1) * 2 + season.ordinal) % pool.size
        return listOf(
            pool[start],
            pool[(start + 2) % pool.size],
            pool[(start + 5) % pool.size]
        ).map { it.copy(id = "${it.id}_d$day") }
    }

    fun festivalForSeason(season: Season): VillageFestivalDef = when (season) {
        Season.SEMI -> VillageFestivalDef(
            season = Season.SEMI,
            title = "Festival Bunga & Panen Raya",
            description = "Pamerkan hasil panen terbaikmu di Alun-Alun Desa! Semua warga merayakan musim semi.",
            requiredCategory = ItemCategory.CROP,
            prizeGold = 650,
            prizeItemId = "seed_pumpkin",
            prizeItemQty = 4
        )
        Season.PANAS -> VillageFestivalDef(
            season = Season.PANAS,
            title = "Lomba Memancing Sungai Lembah",
            description = "Tunjukkan hasil pancingan sungai atau produk ternak terbaikmu untuk meraih piala musim panas!",
            requiredCategory = ItemCategory.ANIMAL_PRODUCT,
            prizeGold = 720,
            prizeItemId = "silver_ore",
            prizeItemQty = 3
        )
        Season.GUGUR -> VillageFestivalDef(
            season = Season.GUGUR,
            title = "Festival Memasak Lembah",
            description = "Bawa hidangan masakan buatan dapurmu dan menangkan pujian dari Ibu Sari & seluruh desa!",
            requiredCategory = ItemCategory.COOKED,
            prizeGold = 880,
            prizeItemId = "gold_ore",
            prizeItemQty = 2
        )
        Season.HUJAN -> VillageFestivalDef(
            season = Season.HUJAN,
            title = "Pasar Malam Lentera",
            description = "Malam penuh lentera hangat! Cukup hadir untuk menerima berkah tenaga penuh & Kristal Lembah.",
            requiredCategory = null,
            prizeGold = 550,
            prizeItemId = "valley_crystal",
            prizeItemQty = 1
        )
        Season.DINGIN -> VillageFestivalDef(
            season = Season.DINGIN,
            title = "Festival Salju & Lentera Es",
            description = "Rayakan malam bersalju bersama seluruh warga dengan sup hangat & kristal berkilau!",
            requiredCategory = ItemCategory.COOKED,
            prizeGold = 950,
            prizeItemId = "valley_crystal",
            prizeItemQty = 2
        )
    }

    fun isFestivalDay(day: Int): Boolean = day % 5 == 0

    val hairColors: List<Color> = listOf(
        Color(0xFF4A2E1B), // Chestnut brown
        Color(0xFF231F26), // Jet ink black
        Color(0xFFD69E36), // Golden blonde
        Color(0xFFA8422B), // Copper auburn
        Color(0xFF6B4E71), // Soft plum
        Color(0xFFE0C8A4)  // Wheat cream
    )

    val skinTones: List<Color> = listOf(
        Color(0xFFFFDFC4),
        Color(0xFFF6C8A4),
        Color(0xFFE5AE84),
        Color(0xFFC98B5E),
        Color(0xFF9C6440)
    )

    val outfitColors: List<Color> = listOf(
        Color(0xFF3E6FA8), // Classic Harvest Blue overalls
        Color(0xFF4D8E52), // Meadow Green
        Color(0xFFC94B4B), // Berry Red
        Color(0xFFD99B2B), // Sunflower Ochre
        Color(0xFF7B5799), // Lavender
        Color(0xFFBF6541)  // Terracotta
    )

    val hatNames: List<String> = listOf("Topi Jerami", "Bandana Merah", "Pita Bunga", "Tanpa Topi")
    val boyHairNames: List<String> = listOf("Klasik Poninya", "Acak Ceria", "Belah Samping", "Kuncir Belakang")
    val girlHairNames: List<String> = listOf("Kepang Dua", "Bob Manis", "Panjang Gerai", "Cemol Imut")
}

data class CharacterAppearance(
    val farmerName: String = "Raka",
    val gender: Gender = Gender.BOY,
    val hairStyle: Int = 0,
    val hairColorIndex: Int = 0,
    val skinToneIndex: Int = 1,
    val outfitColorIndex: Int = 0,
    val hatStyle: Int = 0
)

enum class AnimalBehavior(val label: String) {
    ROAMING("Berkeliaran"),
    GRAZING("Merumput"),
    PECKING("Mematuk"),
    SUNBATHING("Berjemur"),
    MUD_WALLOWING("Berkubang Lumpur"),
    FORAGING_TRUFFLE("Mencari Truffle"),
    SEEKING_FEED("Makan Pakan"),
    HUDDLING_SHELTER("Berteduh"),
    DRINKING("Minum")
}

data class FarmPlotState(
    val col: Int,
    val row: Int,
    val tilled: Boolean = false,
    val moisture: Float = 0.25f,     // 0f dry -> 1f soaked
    val compaction: Float = 0.10f,   // 0f airy -> 1f hard packed soil
    val puddleDepth: Float = 0f,     // 0f none -> 1f deep surface rain puddle
    val sprinklerLevel: Int = 0,     // 0 none, 1 basic 4-way, 2 gold 3x3
    val cropId: String = "",
    val stage: Int = 0,              // 0..4 (4 = harvestable)
    val growth: Float = 0f,          // 0f..1f progress
    val health: Float = 1f,          // 0f wilted -> 1f thriving
    val hasWeed: Boolean = false,
    val fertilized: Boolean = false,
    // Live physics state (not saved)
    val swayAngle: Float = 0f,
    val swayVelocity: Float = 0f,
    val bounceScale: Float = 1f
)

data class ForageItem(
    val id: String,
    val itemId: String,
    val x: Float,
    val y: Float
)

data class LivestockState(
    val animalId: String,
    val type: AnimalType,
    val name: String,
    val x: Float,
    val y: Float,
    val vx: Float = 0f,
    val vy: Float = 0f,
    val facingLeft: Boolean = false,
    val hunger: Float = 0.85f, // 0..1
    val affection: Int = 1,    // 0..10
    val fedToday: Boolean = false,
    val pettedToday: Boolean = false,
    val hasProduct: Boolean = false,
    val ageDays: Int = 1,
    val behavior: AnimalBehavior = AnimalBehavior.ROAMING,
    val wetness: Float = 0f,   // 0f dry -> 1f drenched / muddy
    val mood: Float = 0.85f,   // 0f stressed -> 1f joyful
    // Live physics animation state
    val walkPhase: Float = 0f,
    val hopZ: Float = 0f,
    val hopVz: Float = 0f,
    val aiTimer: Float = 2f,
    val targetX: Float = x,
    val targetY: Float = y,
    val emoteTimer: Float = 0f,
    val emoteKind: String = ""
)

data class NpcState(
    val id: String,
    val name: String,
    val role: String,
    val gender: Gender,
    val hairStyle: Int,
    val hairColor: Color,
    val skinTone: Color,
    val outfitColor: Color,
    val accentColor: Color,
    val hatStyle: Int,
    val x: Float,
    val y: Float,
    val vx: Float = 0f,
    val vy: Float = 0f,
    val facing: FacingDir = FacingDir.DOWN,
    val walkPhase: Float = 0f,
    val hopZ: Float = 0f,
    val hopVz: Float = 0f,
    val activityLabel: String = "Menyapa pagi",
    val favoriteItems: Set<String> = emptySet(),
    val opensShop: Boolean = false,
    val opensLivestockShop: Boolean = false
)

enum class ParticleKind {
    SOIL_CLOD, WATER_DROP, SEED_SPECK, SLASH_SPARK, HEART, SMOKE, LEAF_BLOSSOM, SPLASH_RING, FEED_PELLET, STEAM
}

data class Particle(
    val x: Float,
    val y: Float,
    val z: Float = 0f,
    val vx: Float = 0f,
    val vy: Float = 0f,
    val vz: Float = 0f,
    val size: Float = 6f,
    val color: Color,
    val life: Float = 1f,
    val maxLife: Float = 1f,
    val kind: ParticleKind
)

data class FeedPellet(
    val id: Long,
    val x: Float,
    val y: Float,
    val z: Float = 18f,
    val vx: Float = 0f,
    val vy: Float = 0f,
    val vz: Float = 80f,
    val life: Float = 25f
)

data class DroppedItem(
    val id: Long,
    val itemId: String,
    val x: Float,
    val y: Float,
    val z: Float = 12f,
    val vx: Float = 0f,
    val vy: Float = 0f,
    val vz: Float = 140f,
    val age: Float = 0f
)

data class FloatingText(
    val text: String,
    val x: Float,
    val y: Float,
    val color: Color,
    val life: Float = 1.4f,
    val maxLife: Float = 1.4f
)

data class FishingState(
    val active: Boolean = false,
    val bobberX: Float = 0f,
    val bobberY: Float = 0f,
    val bobberVx: Float = 0f,
    val bobberVy: Float = 0f,
    val waitTimer: Float = 0f,
    val biting: Boolean = false,
    val biteTimer: Float = 0f
)

data class PlayerPhysicsState(
    val x: Float = 720f,
    val y: Float = 840f,
    val vx: Float = 0f,
    val vy: Float = 0f,
    val facing: FacingDir = FacingDir.DOWN,
    val walkPhase: Float = 0f,
    val stepHopZ: Float = 0f,
    val jumpVz: Float = 0f,
    val isAirborne: Boolean = false,
    val toolSwingProgress: Float = 0f, // 0 = idle, >0..1 = swinging
    val toolSwingActive: Boolean = false,
    val blinkTimer: Float = 3f
)

enum class InteriorRoomType(val displayTitle: String) {
    NONE(""),
    FARMHOUSE("Dalam Rumah"),
    RED_BARN("Kandang Ternak"),
    CHICKEN_COOP("Kandang Ayam"),
    BIMA_SHOP("Toko Benih"),
    SARI_BAKERY("Warung Sari"),
    DARMA_RANCH("Pondok Ternak")
}

enum class ActiveOverlay {
    NONE,
    BAG,
    SHOP,
    KITCHEN,
    WARDROBE,
    VILLAGE_BOARD,
    DIALOG,
    HOUSE_INTERIOR,
    BARN_INTERIOR,
    MINE,
    QUESTS_FESTIVAL,
    FRIEND_FARM,
    WORLD_MAP,
    GUIDE,
    DAILY_SUMMARY,
    TV_FORECAST,
    ARTISAN_MAKER,
    TROPHIES,
    MENU
}

enum class ShopMode {
    SEED_SHOP,      // Pak Bima: buy seeds, supplies & blue feather + sell produce
    LIVESTOCK_SHOP, // Pak Darma: buy animals & feed + sell produce
    SELL_ONLY       // Shipping Bin / Ibu Sari: sell produce only (buying requires visiting NPC!)
}

data class FurnitureDef(
    val id: String,
    val name: String,
    val goldCost: Int,
    val woodCost: Int,
    val stoneCost: Int,
    val accentColor: Color,
    val description: String
)

data class ToolUpgradeCost(
    val nextLevel: Int,
    val tierName: String,
    val goldCost: Int,
    val oreId: String,
    val oreQty: Int,
    val benefit: String
)

data class DailyQuestDef(
    val id: String,
    val npcId: String,
    val npcName: String,
    val title: String,
    val requiredItemId: String,
    val requiredQty: Int,
    val rewardGold: Int,
    val rewardItemId: String,
    val rewardItemQty: Int
)

data class VillageFestivalDef(
    val season: Season,
    val title: String,
    val description: String,
    val requiredCategory: ItemCategory?,
    val prizeGold: Int,
    val prizeItemId: String,
    val prizeItemQty: Int
)

data class ArtisanRecipeDef(
    val id: String,
    val inputItemId: String,
    val inputQty: Int,
    val outputItemId: String,
    val machineName: String,
    val sellPrice: Int,
    val description: String
)

data class TrophyDef(
    val id: String,
    val title: String,
    val requirementText: String,
    val rewardGold: Int,
    val rewardItemId: String,
    val rewardItemQty: Int,
    val accentColor: Color
)

data class DailySummaryReport(
    val endedDay: Int,
    val newDay: Int,
    val newSeason: Season,
    val weatherToday: WeatherType,
    val tomorrowForecast: WeatherType,
    val faintedAtMidnight: Boolean,
    val earnedYesterday: Int,
    val harvestedYesterday: Int,
    val cropsGrownCount: Int,
    val productsReadyCount: Int,
    val seasonChanged: Boolean,
    val spouseMorningNote: String = "",
    val festivalNote: String = ""
)

enum class MineRockKind(val label: String, val dropItemId: String, val color: Color) {
    EMPTY("Kosong", "", Color(0xFF3E352F)),
    STONE("Batu", "stone", Color(0xFF7D858C)),
    COPPER("Tembaga", "copper_ore", Color(0xFFC87442)),
    SILVER("Perak", "silver_ore", Color(0xFFBFCED9)),
    GOLD("Emas", "gold_ore", Color(0xFFEBC13D)),
    CRYSTAL("Kristal", "valley_crystal", Color(0xFF56CCF2)),
    LADDER("Tangga Turun", "", Color(0xFFA6703D))
}

data class MineCell(
    val index: Int,
    val kind: MineRockKind,
    val hp: Int = 1,
    val revealedLadder: Boolean = false
)

data class MineFloorState(
    val floor: Int = 1,
    val cells: List<MineCell> = emptyList(),
    val ladderFound: Boolean = false
)

enum class NpcExpression {
    NEUTRAL, HAPPY, LOVE, SURPRISED
}

data class ActiveDialog(
    val npc: NpcState,
    val message: String,
    val hearts: Int,
    val expression: NpcExpression = NpcExpression.NEUTRAL,
    val aiLoading: Boolean = false,
    val aiError: String? = null
)

enum class CloudSyncStatus {
    IDLE, LOADING, SAVING, SAVED, ERROR
}

enum class GraphicsQuality(val label: String, val subtitle: String) {
    LOW_RAM("Hemat RAM (3-4GB)", "Ringan & lancar di HP 3-4GB RAM"),
    BALANCED("Seimbang", "Detail bagus & frame rate stabil"),
    HIGH("HD Penuh", "Kualitas visual 3D maksimal");

    fun next(): GraphicsQuality = when (this) {
        LOW_RAM -> BALANCED
        BALANCED -> HIGH
        HIGH -> LOW_RAM
    }
}

data class GameWorldUiState(
    val loaded: Boolean = false,
    val characterCreated: Boolean = false,
    val appearance: CharacterAppearance = CharacterAppearance(),
    val day: Int = 1,
    val season: Season = Season.SEMI,
    val minuteOfDay: Int = 420, // 07:00
    val weather: WeatherType = WeatherType.CERAH,
    val worldTime: Float = 0f,
    val windStrength: Float = 0.3f,
    val riverFloodLevel: Float = 0f,
    val farmSoilHealthAvg: Float = 1f,
    val lightningFlash: Float = 0f,
    val gold: Int = 550,
    val energy: Int = 100,
    val maxEnergy: Int = 100,
    val waterLevel: Int = 100,
    val selectedTool: ToolType = ToolType.HOE,
    val selectedSeedId: String = "seed_turnip",
    val player: PlayerPhysicsState = PlayerPhysicsState(),
    val cameraX: Float = 720f,
    val cameraY: Float = 840f,
    val cameraYaw: Float = -0.34f,   // 360° horizontal 3D look/orbit angle (radians)
    val cameraPitch: Float = 0.16f,  // Vertical 3D tilt (FPS: -0.62 sky .. +0.88 ground)
    val cameraZoom: Float = 1.0f,    // 0.68 (wide valley panorama) .. 1.45 (close-up 3D in TPS)
    val isFirstPerson: Boolean = true,
    val plots: List<FarmPlotState> = emptyList(),
    val animals: List<LivestockState> = emptyList(),
    val npcs: List<NpcState> = emptyList(),
    val npcHearts: Map<String, Int> = emptyMap(),
    val inventory: Map<String, Int> = emptyMap(),
    val particles: List<Particle> = emptyList(),
    val feedPellets: List<FeedPellet> = emptyList(),
    val droppedItems: List<DroppedItem> = emptyList(),
    val floatingTexts: List<FloatingText> = emptyList(),
    val fishing: FishingState = FishingState(),
    val totalEarned: Int = 0,
    val cropsHarvested: Int = 0,
    val dishesCooked: Int = 0,
    // --- 5-Pillar Major Expansion State ---
    val houseLevel: Int = 1,
    val barnLevel: Int = 1,
    val ownedFurniture: List<String> = emptyList(),
    val toolLevels: Map<String, Int> = mapOf("HOE" to 1, "WATERING_CAN" to 1, "AXE" to 1, "PICKAXE" to 1),
    val completedQuestIds: List<String> = emptyList(),
    val festivalWins: Int = 0,
    val lastFestivalDayAttended: Int = 0,
    val spouseNpcId: String = "",
    val mineFloor: MineFloorState = MineFloorState(),
    val currentInterior: InteriorRoomType = InteriorRoomType.NONE,
    val isSprinting: Boolean = false,
    val stamina: Float = 100f,
    val savedOutsideX: Float = 440f,
    val savedOutsideY: Float = 772f,
    val lastShrineDay: Int = 0,
    val forageItems: List<ForageItem> = emptyList(),
    val hitShakeTimer: Float = 0f,
    val hitShakeX: Float = 0f,
    val hitShakeY: Float = 0f,
    val audioMuted: Boolean = false,
    val visitingFriend: VillageBoardDoc? = null,
    // --- Major Update Additions: Weather Forecast, Pet Dog, Artisan & Trophies ---
    val tomorrowWeather: WeatherType = WeatherType.CERAH,
    val dogName: String = "Pipo",
    val dogX: Float = 612f,
    val dogY: Float = 820f,
    val dogVx: Float = 0f,
    val dogVy: Float = 0f,
    val dogFacingLeft: Boolean = false,
    val dogWalkPhase: Float = 0f,
    val dogHopZ: Float = 0f,
    val dogHopVz: Float = 0f,
    val dogAffection: Int = 2,
    val dogPettedToday: Boolean = false,
    val todayEarned: Int = 0,
    val todayHarvested: Int = 0,
    val itemsCrafted: Int = 0,
    val claimedTrophyIds: List<String> = emptyList(),
    val dailySummary: DailySummaryReport? = null,
    val contextActionLabel: String = "Cangkul",
    val nearbyHint: String = "",
    val activeOverlay: ActiveOverlay = ActiveOverlay.NONE,
    val activeShopMode: ShopMode = ShopMode.SEED_SHOP,
    val activeShopTitle: String = "Toko Benih Pak Bima",
    val activeDialog: ActiveDialog? = null,
    val cloudSyncStatus: CloudSyncStatus = CloudSyncStatus.IDLE,
    val statusBanner: String? = null,
    val graphicsQuality: GraphicsQuality = GraphicsQuality.BALANCED
) {
    val inHouseRoom: Boolean get() = currentInterior != InteriorRoomType.NONE
}
