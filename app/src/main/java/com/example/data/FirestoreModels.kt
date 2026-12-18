package com.example.data

import android.content.Context
import android.util.Log
import androidx.annotation.Keep
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write"),
}

fun handleFirestoreError(exception: Throwable, operationType: OperationType, path: String?): String {
    val causes = generateSequence(exception) { it.cause }
    val rootError = causes.firstOrNull { it is FirebaseFirestoreException }
        ?: causes.firstOrNull { it !is CancellationException }
        ?: exception

    val auth = FirebaseAuth.getInstance()
    val currentUser = auth.currentUser

    val providerInfoList = currentUser?.providerData?.map { provider ->
        JSONObject().apply {
            put("providerId", provider.providerId)
            put("email", provider.email)
        }
    } ?: emptyList()

    val authInfoJson = JSONObject().apply {
        put("userId", currentUser?.uid)
        put("email", currentUser?.email)
        put("emailVerified", currentUser?.isEmailVerified)
        put("tenantId", currentUser?.tenantId)
        put("providerInfo", JSONArray(providerInfoList))
    }

    val errorInfoJson = JSONObject().apply {
        put("error", rootError.message ?: rootError.toString())
        put("operationType", operationType.value)
        put("path", path)
        put("authInfo", authInfoJson)
    }

    val jsonString = errorInfoJson.toString()
    Log.e("FirestoreError", "Firestore Error: $jsonString")
    return jsonString
}

@Keep
@IgnoreExtraProperties
data class VillageBoardDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val farmerName: String = "Petani",
    val gender: String = "BOY",
    val day: Long = 1L,
    val season: String = "SEMI",
    val gold: Long = 500L,
    val animalsCount: Long = 0L,
    val cropsHarvested: Long = 0L,
    val publicListing: Boolean = true,
    val houseLevel: Long = 1L,
    val barnLevel: Long = 1L,
    val furnitureCount: Long = 0L,
    val plantedCount: Long = 0L,
    val spouseName: String = "",
    val topCrops: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FarmVisitDoc(
    @DocumentId val id: String = "",
    val visitorUid: String = "",
    val visitorName: String = "Teman",
    val actionType: String = "WATER_HELP",
    val giftItemId: String = "",
    val giftQty: Long = 0L,
    val claimed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class LoadedFarmCloudData(
    val exists: Boolean,
    val farmerName: String = "Raka",
    val gender: Gender = Gender.BOY,
    val hairStyle: Int = 0,
    val hairColorIndex: Int = 0,
    val skinToneIndex: Int = 1,
    val outfitColorIndex: Int = 0,
    val hatStyle: Int = 0,
    val day: Int = 1,
    val season: Season = Season.SEMI,
    val minuteOfDay: Int = 420,
    val weather: WeatherType = WeatherType.CERAH,
    val gold: Int = 550,
    val energy: Int = 100,
    val maxEnergy: Int = 100,
    val waterLevel: Int = 100,
    val playerX: Float = 720f,
    val playerY: Float = 840f,
    val inventory: Map<String, Int> = emptyMap(),
    val plots: List<FarmPlotState> = emptyList(),
    val animals: List<LivestockState> = emptyList(),
    val npcHearts: Map<String, Int> = emptyMap(),
    val totalEarned: Int = 0,
    val cropsHarvested: Int = 0,
    val dishesCooked: Int = 0,
    val characterCreated: Boolean = false,
    val houseLevel: Int = 1,
    val barnLevel: Int = 1,
    val ownedFurniture: List<String> = emptyList(),
    val toolLevels: Map<String, Int> = mapOf("HOE" to 1, "WATERING_CAN" to 1, "AXE" to 1, "PICKAXE" to 1),
    val completedQuestIds: List<String> = emptyList(),
    val festivalWins: Int = 0,
    val lastFestivalDayAttended: Int = 0,
    val lastShrineDay: Int = 0,
    val spouseNpcId: String = "",
    val tomorrowWeather: WeatherType = WeatherType.CERAH,
    val dogName: String = "Pipo",
    val dogAffection: Int = 2,
    val dogPettedToday: Boolean = false,
    val todayEarned: Int = 0,
    val todayHarvested: Int = 0,
    val itemsCrafted: Int = 0,
    val claimedTrophyIds: List<String> = emptyList()
)

class FarmSaveRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Pengguna harus masuk dengan Google terlebih dahulu.")
    }

    suspend fun loadMainFarmSave(userId: String): Result<LoadedFarmCloudData> {
        val docPath = "users/$userId/farmSaves/main"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Sesi akun berubah." }
            val snap = db.collection("users").document(uid)
                .collection("farmSaves").document("main")
                .get()
                .await()
            if (!snap.exists()) {
                return Result.success(LoadedFarmCloudData(exists = false))
            }
            val data = snap.data ?: return Result.success(LoadedFarmCloudData(exists = false))

            val rawGender = data["gender"] as? String ?: "BOY"
            val gender = Gender.entries.firstOrNull { it.name == rawGender } ?: Gender.BOY

            val rawSeason = data["season"] as? String ?: "SEMI"
            val season = Season.entries.firstOrNull { it.name == rawSeason } ?: Season.SEMI

            val rawWeather = data["weather"] as? String ?: "CERAH"
            val weather = WeatherType.entries.firstOrNull { it.name == rawWeather } ?: WeatherType.CERAH

            val rawInv = data["inventory"] as? Map<*, *>
            val inventory = buildMap {
                rawInv?.forEach { (k, v) ->
                    val key = k as? String ?: return@forEach
                    val qty = (v as? Number)?.toInt() ?: 0
                    if (qty > 0) put(key, qty)
                }
            }

            val rawHearts = data["npcHearts"] as? Map<*, *>
            val npcHearts = buildMap {
                rawHearts?.forEach { (k, v) ->
                    val key = k as? String ?: return@forEach
                    put(key, ((v as? Number)?.toInt() ?: 0).coerceIn(0, 50))
                }
            }

            val rawPlots = data["plots"] as? List<*>
            val plots = rawPlots?.mapNotNull { entry ->
                val m = entry as? Map<*, *> ?: return@mapNotNull null
                FarmPlotState(
                    col = (m["col"] as? Number)?.toInt() ?: 0,
                    row = (m["row"] as? Number)?.toInt() ?: 0,
                    tilled = m["tilled"] as? Boolean ?: false,
                    moisture = ((m["moisture"] as? Number)?.toFloat() ?: 0.2f).coerceIn(0f, 1f),
                    compaction = ((m["compaction"] as? Number)?.toFloat() ?: 0.1f).coerceIn(0f, 1f),
                    puddleDepth = ((m["puddleDepth"] as? Number)?.toFloat() ?: 0f).coerceIn(0f, 1f),
                    sprinklerLevel = ((m["sprinklerLevel"] as? Number)?.toInt() ?: 0).coerceIn(0, 2),
                    cropId = m["cropId"] as? String ?: "",
                    stage = ((m["stage"] as? Number)?.toInt() ?: 0).coerceIn(0, 4),
                    growth = ((m["growth"] as? Number)?.toFloat() ?: 0f).coerceIn(0f, 1f),
                    health = ((m["health"] as? Number)?.toFloat() ?: 1f).coerceIn(0f, 1f),
                    hasWeed = m["hasWeed"] as? Boolean ?: false,
                    fertilized = m["fertilized"] as? Boolean ?: false
                )
            } ?: emptyList()

            val rawAnimals = data["animals"] as? List<*>
            val animals = rawAnimals?.mapNotNull { entry ->
                val m = entry as? Map<*, *> ?: return@mapNotNull null
                val rawType = m["type"] as? String ?: "CHICKEN"
                val type = AnimalType.entries.firstOrNull { it.name == rawType } ?: AnimalType.CHICKEN
                val rawBehavior = m["behavior"] as? String ?: "ROAMING"
                val behavior = AnimalBehavior.entries.firstOrNull { it.name == rawBehavior } ?: AnimalBehavior.ROAMING
                val ax = (m["x"] as? Number)?.toFloat() ?: 1520f
                val ay = (m["y"] as? Number)?.toFloat() ?: 920f
                LivestockState(
                    animalId = m["animalId"] as? String ?: "animal_${System.nanoTime()}",
                    type = type,
                    name = (m["name"] as? String ?: type.label).take(20),
                    x = ax,
                    y = ay,
                    hunger = ((m["hunger"] as? Number)?.toFloat() ?: 0.8f).coerceIn(0f, 1f),
                    affection = ((m["affection"] as? Number)?.toInt() ?: 1).coerceIn(0, 10),
                    fedToday = m["fedToday"] as? Boolean ?: false,
                    pettedToday = m["pettedToday"] as? Boolean ?: false,
                    hasProduct = m["hasProduct"] as? Boolean ?: false,
                    ageDays = ((m["ageDays"] as? Number)?.toInt() ?: 1).coerceAtLeast(1),
                    behavior = behavior,
                    wetness = ((m["wetness"] as? Number)?.toFloat() ?: 0f).coerceIn(0f, 1f),
                    mood = ((m["mood"] as? Number)?.toFloat() ?: 0.85f).coerceIn(0f, 1f)
                )
            } ?: emptyList()

            val ownedFurniture = (data["ownedFurniture"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
            val rawTools = data["toolLevels"] as? Map<*, *>
            val toolLevels = buildMap {
                put("HOE", 1)
                put("WATERING_CAN", 1)
                put("AXE", 1)
                put("PICKAXE", 1)
                rawTools?.forEach { (k, v) ->
                    val key = k as? String ?: return@forEach
                    put(key, ((v as? Number)?.toInt() ?: 1).coerceIn(1, 4))
                }
            }
            val completedQuests = (data["completedQuestIds"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
            val claimedTrophies = (data["claimedTrophyIds"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
            val rawTomorrow = data["tomorrowWeather"] as? String ?: "CERAH"
            val tomorrowWeather = WeatherType.entries.firstOrNull { it.name == rawTomorrow } ?: WeatherType.CERAH

            Result.success(
                LoadedFarmCloudData(
                    exists = true,
                    farmerName = (data["farmerName"] as? String ?: "Raka").take(24).ifBlank { "Raka" },
                    gender = gender,
                    hairStyle = ((data["hairStyle"] as? Number)?.toInt() ?: 0).coerceIn(0, 3),
                    hairColorIndex = ((data["hairColorIndex"] as? Number)?.toInt() ?: 0).coerceIn(0, 5),
                    skinToneIndex = ((data["skinToneIndex"] as? Number)?.toInt() ?: 1).coerceIn(0, 4),
                    outfitColorIndex = ((data["outfitColorIndex"] as? Number)?.toInt() ?: 0).coerceIn(0, 5),
                    hatStyle = ((data["hatStyle"] as? Number)?.toInt() ?: 0).coerceIn(0, 3),
                    day = ((data["day"] as? Number)?.toInt() ?: 1).coerceIn(1, 9999),
                    season = season,
                    minuteOfDay = ((data["minuteOfDay"] as? Number)?.toInt() ?: 420).coerceIn(360, 1440),
                    weather = weather,
                    gold = ((data["gold"] as? Number)?.toInt() ?: 550).coerceIn(0, 9999999),
                    energy = ((data["energy"] as? Number)?.toInt() ?: 100).coerceIn(0, 200),
                    maxEnergy = ((data["maxEnergy"] as? Number)?.toInt() ?: 100).coerceIn(50, 200),
                    waterLevel = ((data["waterLevel"] as? Number)?.toInt() ?: 100).coerceIn(0, 100),
                    playerX = ((data["playerX"] as? Number)?.toFloat() ?: 720f).coerceIn(80f, 6720f),
                    playerY = ((data["playerY"] as? Number)?.toFloat() ?: 840f).coerceIn(110f, 3720f),
                    inventory = inventory,
                    plots = plots,
                    animals = animals,
                    npcHearts = npcHearts,
                    totalEarned = ((data["totalEarned"] as? Number)?.toInt() ?: 0).coerceAtLeast(0),
                    cropsHarvested = ((data["cropsHarvested"] as? Number)?.toInt() ?: 0).coerceAtLeast(0),
                    dishesCooked = ((data["dishesCooked"] as? Number)?.toInt() ?: 0).coerceAtLeast(0),
                    characterCreated = data["characterCreated"] as? Boolean ?: true,
                    houseLevel = ((data["houseLevel"] as? Number)?.toInt() ?: 1).coerceIn(1, 3),
                    barnLevel = ((data["barnLevel"] as? Number)?.toInt() ?: 1).coerceIn(1, 3),
                    ownedFurniture = ownedFurniture,
                    toolLevels = toolLevels,
                    completedQuestIds = completedQuests,
                    festivalWins = ((data["festivalWins"] as? Number)?.toInt() ?: 0).coerceAtLeast(0),
                    lastFestivalDayAttended = ((data["lastFestivalDayAttended"] as? Number)?.toInt() ?: 0).coerceAtLeast(0),
                    lastShrineDay = ((data["lastShrineDay"] as? Number)?.toInt() ?: 0).coerceAtLeast(0),
                    spouseNpcId = (data["spouseNpcId"] as? String ?: "").take(32),
                    tomorrowWeather = tomorrowWeather,
                    dogName = (data["dogName"] as? String ?: "Pipo").take(20).ifBlank { "Pipo" },
                    dogAffection = ((data["dogAffection"] as? Number)?.toInt() ?: 2).coerceIn(0, 20),
                    dogPettedToday = data["dogPettedToday"] as? Boolean ?: false,
                    todayEarned = ((data["todayEarned"] as? Number)?.toInt() ?: 0).coerceAtLeast(0),
                    todayHarvested = ((data["todayHarvested"] as? Number)?.toInt() ?: 0).coerceAtLeast(0),
                    itemsCrafted = ((data["itemsCrafted"] as? Number)?.toInt() ?: 0).coerceAtLeast(0),
                    claimedTrophyIds = claimedTrophies
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveFarmToCloud(userId: String, state: GameWorldUiState): Result<Unit> {
        val docPath = "users/$userId/farmSaves/main"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Sesi akun berubah." }

            val safeName = state.appearance.farmerName.trim().ifBlank { "Petani" }.take(24)
            val invMap = state.inventory.entries
                .filter { it.value > 0 }
                .take(80)
                .associate { it.key to it.value.toLong() }

            val plotList = state.plots.take(120).map { p ->
                mapOf(
                    "col" to p.col,
                    "row" to p.row,
                    "tilled" to p.tilled,
                    "moisture" to p.moisture.toDouble(),
                    "compaction" to p.compaction.toDouble(),
                    "puddleDepth" to p.puddleDepth.toDouble(),
                    "sprinklerLevel" to p.sprinklerLevel,
                    "cropId" to p.cropId,
                    "stage" to p.stage,
                    "growth" to p.growth.toDouble(),
                    "health" to p.health.toDouble(),
                    "hasWeed" to p.hasWeed,
                    "fertilized" to p.fertilized
                )
            }

            val animalList = state.animals.take(40).map { a ->
                mapOf(
                    "animalId" to a.animalId.take(40),
                    "type" to a.type.name,
                    "name" to a.name.take(20),
                    "x" to a.x.toDouble(),
                    "y" to a.y.toDouble(),
                    "hunger" to a.hunger.toDouble(),
                    "affection" to a.affection,
                    "fedToday" to a.fedToday,
                    "pettedToday" to a.pettedToday,
                    "hasProduct" to a.hasProduct,
                    "ageDays" to a.ageDays,
                    "behavior" to a.behavior.name,
                    "wetness" to a.wetness.toDouble(),
                    "mood" to a.mood.toDouble()
                )
            }

            val heartsMap = state.npcHearts.entries
                .take(20)
                .associate { it.key to it.value.toLong() }

            val toolsMap = state.toolLevels.entries
                .take(10)
                .associate { it.key to it.value.coerceIn(1, 4).toLong() }

            val mutableFields = mapOf<String, Any>(
                "farmerName" to safeName,
                "gender" to state.appearance.gender.name,
                "hairStyle" to state.appearance.hairStyle.coerceIn(0, 3),
                "hairColorIndex" to state.appearance.hairColorIndex.coerceIn(0, 5),
                "skinToneIndex" to state.appearance.skinToneIndex.coerceIn(0, 4),
                "outfitColorIndex" to state.appearance.outfitColorIndex.coerceIn(0, 5),
                "hatStyle" to state.appearance.hatStyle.coerceIn(0, 3),
                "day" to state.day.coerceIn(1, 9999),
                "season" to state.season.name,
                "minuteOfDay" to state.minuteOfDay.coerceIn(360, 1440),
                "weather" to state.weather.name,
                "gold" to state.gold.coerceIn(0, 9999999),
                "energy" to state.energy.coerceIn(0, 200),
                "maxEnergy" to state.maxEnergy.coerceIn(50, 200),
                "waterLevel" to state.waterLevel.coerceIn(0, 100),
                "playerX" to (if (state.inHouseRoom) state.savedOutsideX else state.player.x).toDouble().coerceIn(0.0, 6800.0),
                "playerY" to (if (state.inHouseRoom) state.savedOutsideY else state.player.y).toDouble().coerceIn(0.0, 3800.0),
                "inventory" to invMap,
                "plots" to plotList,
                "animals" to animalList,
                "npcHearts" to heartsMap,
                "totalEarned" to state.totalEarned.coerceIn(0, 99999999),
                "cropsHarvested" to state.cropsHarvested.coerceIn(0, 999999),
                "dishesCooked" to state.dishesCooked.coerceIn(0, 999999),
                "characterCreated" to state.characterCreated,
                "houseLevel" to state.houseLevel.coerceIn(1, 3),
                "barnLevel" to state.barnLevel.coerceIn(1, 3),
                "ownedFurniture" to state.ownedFurniture.take(20),
                "toolLevels" to toolsMap,
                "completedQuestIds" to state.completedQuestIds.takeLast(60),
                "festivalWins" to state.festivalWins.coerceIn(0, 9999),
                "lastFestivalDayAttended" to state.lastFestivalDayAttended.coerceIn(0, 9999),
                "lastShrineDay" to state.lastShrineDay.coerceIn(0, 9999),
                "spouseNpcId" to state.spouseNpcId.take(32),
                "tomorrowWeather" to state.tomorrowWeather.name,
                "dogName" to state.dogName.take(20),
                "dogAffection" to state.dogAffection.coerceIn(0, 20),
                "dogPettedToday" to state.dogPettedToday,
                "todayEarned" to state.todayEarned.coerceIn(0, 9999999),
                "todayHarvested" to state.todayHarvested.coerceIn(0, 999999),
                "itemsCrafted" to state.itemsCrafted.coerceIn(0, 999999),
                "claimedTrophyIds" to state.claimedTrophyIds.take(30),
                "updatedAt" to FieldValue.serverTimestamp()
            )

            val docRef = db.collection("users").document(uid)
                .collection("farmSaves").document("main")
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(mutableFields).await()
            } else {
                val createPayload = mutableFields + mapOf(
                    "userId" to uid,
                    "createdAt" to FieldValue.serverTimestamp()
                )
                docRef.set(createPayload).await()
            }

            // Also update online village board showcase (for Online Co-op Farm Visits — zero PII!)
            val spouseName = state.npcs.firstOrNull { it.id == state.spouseNpcId }?.name?.take(24) ?: ""
            val plantedPlots = state.plots.filter { it.cropId.isNotEmpty() }
            val topCrops = plantedPlots.map { it.cropId }.distinct().take(10)

            val boardRef = db.collection("villageBoard").document(uid)
            val boardMutable = mapOf<String, Any>(
                "farmerName" to safeName,
                "gender" to state.appearance.gender.name,
                "day" to state.day.coerceIn(1, 9999),
                "season" to state.season.name,
                "gold" to state.gold.coerceIn(0, 9999999),
                "animalsCount" to state.animals.size.coerceIn(0, 40),
                "cropsHarvested" to state.cropsHarvested.coerceIn(0, 999999),
                "publicListing" to true,
                "houseLevel" to state.houseLevel.coerceIn(1, 3),
                "barnLevel" to state.barnLevel.coerceIn(1, 3),
                "furnitureCount" to state.ownedFurniture.size.coerceIn(0, 20),
                "plantedCount" to plantedPlots.size.coerceIn(0, 120),
                "spouseName" to spouseName,
                "topCrops" to topCrops,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val existingBoard = boardRef.get().await()
            if (existingBoard.exists()) {
                boardRef.update(boardMutable).await()
            } else {
                boardRef.set(
                    boardMutable + mapOf(
                        "userId" to uid,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    fun observeVillageBoard(): Flow<List<VillageBoardDoc>> = flow {
        val uid = requireUserId()
        val path = "villageBoard"
        emitAll(
            db.collection("villageBoard")
                .whereEqualTo("publicListing", true)
                .limit(20)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        VillageBoardDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.gold }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeIncomingVisits(userId: String): Flow<List<FarmVisitDoc>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Sesi akun berubah." }
        val path = "users/$uid/farmVisits"
        emitAll(
            db.collection("users").document(uid)
                .collection("farmVisits")
                .limit(20)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FarmVisitDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).filter { !it.claimed }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun sendFriendFarmVisit(
        hostUid: String,
        visitorName: String,
        actionType: String,
        giftItemId: String = "",
        giftQty: Int = 0
    ): Result<Unit> {
        val visitId = "v_${System.currentTimeMillis()}"
        val path = "users/$hostUid/farmVisits/$visitId"
        return try {
            val uid = requireUserId()
            require(uid != hostUid) { "Tidak bisa mengunjungi kebun sendiri." }
            val payload = mapOf<String, Any>(
                "visitorUid" to uid,
                "visitorName" to visitorName.trim().ifBlank { "Teman" }.take(24),
                "actionType" to actionType,
                "giftItemId" to giftItemId.take(40),
                "giftQty" to giftQty.coerceIn(0, 5),
                "claimed" to false,
                "createdAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(hostUid)
                .collection("farmVisits").document(visitId)
                .set(payload)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun markVisitClaimed(userId: String, visitId: String): Result<Unit> {
        val path = "users/$userId/farmVisits/$visitId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Sesi akun berubah." }
            db.collection("users").document(uid)
                .collection("farmVisits").document(visitId)
                .update(mapOf("claimed" to true))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }
}
