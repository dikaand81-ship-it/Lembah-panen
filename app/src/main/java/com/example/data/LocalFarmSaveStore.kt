package com.example.data

import android.content.Context
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class LocalFarmSaveStore(context: Context) {
    private val appContext = context.applicationContext
    private val saveFile = File(appContext.filesDir, "lembah_panen_offline_save.json")
    private val tempFile = File(appContext.filesDir, "lembah_panen_offline_save.tmp")

    fun hasOfflineSave(): Boolean = saveFile.exists() && saveFile.length() > 10L

    suspend fun load(): LoadedFarmCloudData = withContext(Dispatchers.IO) {
        if (!saveFile.exists()) return@withContext LoadedFarmCloudData(exists = false)
        try {
            val root = JSONObject(saveFile.readText())
            val gender = Gender.entries.firstOrNull { it.name == root.optString("gender", "BOY") } ?: Gender.BOY
            val season = Season.entries.firstOrNull { it.name == root.optString("season", "SEMI") } ?: Season.SEMI
            val weather = WeatherType.entries.firstOrNull { it.name == root.optString("weather", "CERAH") } ?: WeatherType.CERAH

            val invObj = root.optJSONObject("inventory")
            val inventory = buildMap {
                if (invObj != null) {
                    val keys = invObj.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        val qty = invObj.optInt(k, 0)
                        if (qty > 0) put(k, qty)
                    }
                }
            }

            val heartsObj = root.optJSONObject("npcHearts")
            val npcHearts = buildMap {
                if (heartsObj != null) {
                    val keys = heartsObj.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        put(k, heartsObj.optInt(k, 0).coerceIn(0, 50))
                    }
                }
            }

            val plotsArr = root.optJSONArray("plots")
            val plots = buildList {
                if (plotsArr != null) {
                    for (i in 0 until plotsArr.length()) {
                        val p = plotsArr.optJSONObject(i) ?: continue
                        add(
                            FarmPlotState(
                                col = p.optInt("col", 0),
                                row = p.optInt("row", 0),
                                tilled = p.optBoolean("tilled", false),
                                moisture = p.optDouble("moisture", 0.25).toFloat().coerceIn(0f, 1f),
                                compaction = p.optDouble("compaction", 0.1).toFloat().coerceIn(0f, 1f),
                                puddleDepth = p.optDouble("puddleDepth", 0.0).toFloat().coerceIn(0f, 1f),
                                sprinklerLevel = p.optInt("sprinklerLevel", 0).coerceIn(0, 2),
                                cropId = p.optString("cropId", ""),
                                stage = p.optInt("stage", 0).coerceIn(0, 4),
                                growth = p.optDouble("growth", 0.0).toFloat().coerceIn(0f, 1f),
                                health = p.optDouble("health", 1.0).toFloat().coerceIn(0f, 1f),
                                hasWeed = p.optBoolean("hasWeed", false),
                                fertilized = p.optBoolean("fertilized", false)
                            )
                        )
                    }
                }
            }

            val animalsArr = root.optJSONArray("animals")
            val animals = buildList {
                if (animalsArr != null) {
                    for (i in 0 until animalsArr.length()) {
                        val a = animalsArr.optJSONObject(i) ?: continue
                        val type = AnimalType.entries.firstOrNull { it.name == a.optString("type", "CHICKEN") } ?: AnimalType.CHICKEN
                        val behavior = AnimalBehavior.entries.firstOrNull { it.name == a.optString("behavior", "ROAMING") } ?: AnimalBehavior.ROAMING
                        val ax = a.optDouble("x", 1080.0).toFloat()
                        val ay = a.optDouble("y", 650.0).toFloat()
                        add(
                            LivestockState(
                                animalId = a.optString("animalId", "animal_$i"),
                                type = type,
                                name = a.optString("name", type.label).take(20),
                                x = ax,
                                y = ay,
                                hunger = a.optDouble("hunger", 0.8).toFloat().coerceIn(0f, 1f),
                                affection = a.optInt("affection", 1).coerceIn(0, 10),
                                fedToday = a.optBoolean("fedToday", false),
                                pettedToday = a.optBoolean("pettedToday", false),
                                hasProduct = a.optBoolean("hasProduct", false),
                                ageDays = a.optInt("ageDays", 1).coerceAtLeast(1),
                                behavior = behavior,
                                wetness = a.optDouble("wetness", 0.0).toFloat().coerceIn(0f, 1f),
                                mood = a.optDouble("mood", 0.85).toFloat().coerceIn(0f, 1f)
                            )
                        )
                    }
                }
            }

            val furnArr = root.optJSONArray("ownedFurniture")
            val ownedFurniture = buildList {
                if (furnArr != null) {
                    for (i in 0 until furnArr.length()) {
                        val s = furnArr.optString(i, "")
                        if (s.isNotBlank()) add(s)
                    }
                }
            }
            val toolsObj = root.optJSONObject("toolLevels")
            val toolLevels = buildMap {
                put("HOE", 1); put("WATERING_CAN", 1); put("AXE", 1); put("PICKAXE", 1)
                if (toolsObj != null) {
                    val keys = toolsObj.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        put(k, toolsObj.optInt(k, 1).coerceIn(1, 4))
                    }
                }
            }
            val questsArr = root.optJSONArray("completedQuestIds")
            val completedQuests = buildList {
                if (questsArr != null) {
                    for (i in 0 until questsArr.length()) {
                        val s = questsArr.optString(i, "")
                        if (s.isNotBlank()) add(s)
                    }
                }
            }
            val trophyArr = root.optJSONArray("claimedTrophyIds")
            val claimedTrophies = buildList {
                if (trophyArr != null) {
                    for (i in 0 until trophyArr.length()) {
                        val s = trophyArr.optString(i, "")
                        if (s.isNotBlank()) add(s)
                    }
                }
            }
            val tomorrowWeather = WeatherType.entries.firstOrNull {
                it.name == root.optString("tomorrowWeather", "CERAH")
            } ?: WeatherType.CERAH

            LoadedFarmCloudData(
                exists = true,
                farmerName = root.optString("farmerName", "Raka").take(24).ifBlank { "Raka" },
                gender = gender,
                hairStyle = root.optInt("hairStyle", 0).coerceIn(0, 3),
                hairColorIndex = root.optInt("hairColorIndex", 0).coerceIn(0, 5),
                skinToneIndex = root.optInt("skinToneIndex", 1).coerceIn(0, 4),
                outfitColorIndex = root.optInt("outfitColorIndex", 0).coerceIn(0, 5),
                hatStyle = root.optInt("hatStyle", 0).coerceIn(0, 3),
                day = root.optInt("day", 1).coerceIn(1, 9999),
                season = season,
                minuteOfDay = root.optInt("minuteOfDay", 420).coerceIn(360, 1440),
                weather = weather,
                gold = root.optInt("gold", 550).coerceIn(0, 9999999),
                energy = root.optInt("energy", 100).coerceIn(0, 200),
                maxEnergy = root.optInt("maxEnergy", 100).coerceIn(50, 200),
                waterLevel = root.optInt("waterLevel", 100).coerceIn(0, 100),
                playerX = root.optDouble("playerX", 720.0).toFloat().coerceIn(80f, 6720f),
                playerY = root.optDouble("playerY", 840.0).toFloat().coerceIn(110f, 3720f),
                inventory = inventory,
                plots = plots,
                animals = animals,
                npcHearts = npcHearts,
                totalEarned = root.optInt("totalEarned", 0).coerceAtLeast(0),
                cropsHarvested = root.optInt("cropsHarvested", 0).coerceAtLeast(0),
                dishesCooked = root.optInt("dishesCooked", 0).coerceAtLeast(0),
                characterCreated = root.optBoolean("characterCreated", true),
                houseLevel = root.optInt("houseLevel", 1).coerceIn(1, 3),
                barnLevel = root.optInt("barnLevel", 1).coerceIn(1, 3),
                ownedFurniture = ownedFurniture,
                toolLevels = toolLevels,
                completedQuestIds = completedQuests,
                festivalWins = root.optInt("festivalWins", 0).coerceAtLeast(0),
                lastFestivalDayAttended = root.optInt("lastFestivalDayAttended", 0).coerceAtLeast(0),
                lastShrineDay = root.optInt("lastShrineDay", 0).coerceAtLeast(0),
                spouseNpcId = root.optString("spouseNpcId", "").take(32),
                tomorrowWeather = tomorrowWeather,
                dogName = root.optString("dogName", "Pipo").take(20).ifBlank { "Pipo" },
                dogAffection = root.optInt("dogAffection", 2).coerceIn(0, 20),
                dogPettedToday = root.optBoolean("dogPettedToday", false),
                todayEarned = root.optInt("todayEarned", 0).coerceAtLeast(0),
                todayHarvested = root.optInt("todayHarvested", 0).coerceAtLeast(0),
                itemsCrafted = root.optInt("itemsCrafted", 0).coerceAtLeast(0),
                claimedTrophyIds = claimedTrophies
            )
        } catch (e: Exception) {
            Log.e(TAG, "Failed to read local offline save", e)
            LoadedFarmCloudData(exists = false)
        }
    }

    suspend fun save(state: GameWorldUiState): Boolean = withContext(Dispatchers.IO) {
        try {
            val root = JSONObject().apply {
                put("farmerName", state.appearance.farmerName.trim().ifBlank { "Petani" }.take(24))
                put("gender", state.appearance.gender.name)
                put("hairStyle", state.appearance.hairStyle.coerceIn(0, 3))
                put("hairColorIndex", state.appearance.hairColorIndex.coerceIn(0, 5))
                put("skinToneIndex", state.appearance.skinToneIndex.coerceIn(0, 4))
                put("outfitColorIndex", state.appearance.outfitColorIndex.coerceIn(0, 5))
                put("hatStyle", state.appearance.hatStyle.coerceIn(0, 3))
                put("day", state.day.coerceIn(1, 9999))
                put("season", state.season.name)
                put("minuteOfDay", state.minuteOfDay.coerceIn(360, 1440))
                put("weather", state.weather.name)
                put("gold", state.gold.coerceIn(0, 9999999))
                put("energy", state.energy.coerceIn(0, 200))
                put("maxEnergy", state.maxEnergy.coerceIn(50, 200))
                put("waterLevel", state.waterLevel.coerceIn(0, 100))
                put("playerX", (if (state.inHouseRoom) state.savedOutsideX else state.player.x).toDouble())
                put("playerY", (if (state.inHouseRoom) state.savedOutsideY else state.player.y).toDouble())
                put("totalEarned", state.totalEarned)
                put("cropsHarvested", state.cropsHarvested)
                put("dishesCooked", state.dishesCooked)
                put("characterCreated", state.characterCreated)
                put("houseLevel", state.houseLevel)
                put("barnLevel", state.barnLevel)
                put("festivalWins", state.festivalWins)
                put("lastFestivalDayAttended", state.lastFestivalDayAttended)
                put("lastShrineDay", state.lastShrineDay)
                put("spouseNpcId", state.spouseNpcId)
                put("tomorrowWeather", state.tomorrowWeather.name)
                put("dogName", state.dogName)
                put("dogAffection", state.dogAffection)
                put("dogPettedToday", state.dogPettedToday)
                put("todayEarned", state.todayEarned)
                put("todayHarvested", state.todayHarvested)
                put("itemsCrafted", state.itemsCrafted)

                val trophyArr = JSONArray()
                state.claimedTrophyIds.forEach { trophyArr.put(it) }
                put("claimedTrophyIds", trophyArr)

                val furnArr = JSONArray()
                state.ownedFurniture.forEach { furnArr.put(it) }
                put("ownedFurniture", furnArr)

                val toolsObj = JSONObject()
                state.toolLevels.forEach { (k, v) -> toolsObj.put(k, v) }
                put("toolLevels", toolsObj)

                val questsArr = JSONArray()
                state.completedQuestIds.takeLast(60).forEach { questsArr.put(it) }
                put("completedQuestIds", questsArr)

                val invObj = JSONObject()
                state.inventory.filterValues { it > 0 }.forEach { (k, v) -> invObj.put(k, v) }
                put("inventory", invObj)

                val heartsObj = JSONObject()
                state.npcHearts.forEach { (k, v) -> heartsObj.put(k, v) }
                put("npcHearts", heartsObj)

                val plotsArr = JSONArray()
                state.plots.forEach { p ->
                    plotsArr.put(
                        JSONObject().apply {
                            put("col", p.col)
                            put("row", p.row)
                            put("tilled", p.tilled)
                            put("moisture", p.moisture.toDouble())
                            put("compaction", p.compaction.toDouble())
                            put("puddleDepth", p.puddleDepth.toDouble())
                            put("sprinklerLevel", p.sprinklerLevel)
                            put("cropId", p.cropId)
                            put("stage", p.stage)
                            put("growth", p.growth.toDouble())
                            put("health", p.health.toDouble())
                            put("hasWeed", p.hasWeed)
                            put("fertilized", p.fertilized)
                        }
                    )
                }
                put("plots", plotsArr)

                val animalsArr = JSONArray()
                state.animals.forEach { a ->
                    animalsArr.put(
                        JSONObject().apply {
                            put("animalId", a.animalId)
                            put("type", a.type.name)
                            put("name", a.name)
                            put("x", a.x.toDouble())
                            put("y", a.y.toDouble())
                            put("hunger", a.hunger.toDouble())
                            put("affection", a.affection)
                            put("fedToday", a.fedToday)
                            put("pettedToday", a.pettedToday)
                            put("hasProduct", a.hasProduct)
                            put("ageDays", a.ageDays)
                            put("behavior", a.behavior.name)
                            put("wetness", a.wetness.toDouble())
                            put("mood", a.mood.toDouble())
                        }
                    )
                }
                put("animals", animalsArr)
            }

            tempFile.writeText(root.toString())
            if (saveFile.exists()) saveFile.delete()
            tempFile.renameTo(saveFile)
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to write local offline save", e)
            false
        }
    }

    private companion object {
        const val TAG = "LocalFarmSaveStore"
    }
}
