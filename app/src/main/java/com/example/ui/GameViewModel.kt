package com.example.ui

import android.util.Log
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.FarmAudioEngine
import com.example.audio.FarmSfx
import com.example.data.*
import com.example.engine.PhysicsEngine
import com.example.engine.WorldConfig
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.random.Random

sealed interface BoardUiState {
    data object Loading : BoardUiState
    data class Success(val entries: List<VillageBoardDoc>) : BoardUiState
    data class Error(val message: String) : BoardUiState
}

class GameViewModel(
    private val repository: FarmSaveRepository?,
    private val localStore: LocalFarmSaveStore,
    private val currentUserId: String?,
    defaultGraphicsQuality: GraphicsQuality = GraphicsQuality.BALANCED
) : ViewModel() {

    val isOfflineMode: Boolean = repository == null || currentUserId.isNullOrBlank()

    private val physics = PhysicsEngine()
    private val audioEngine = FarmAudioEngine()

    private val _state = MutableStateFlow(
        GameWorldUiState(
            plots = WorldConfig.createInitialPlots(),
            animals = WorldConfig.createInitialAnimals(),
            npcs = WorldConfig.createInitialNpcs(),
            inventory = WorldConfig.createInitialInventory(),
            forageItems = WorldConfig.createDailyForageItems(1),
            cloudSyncStatus = CloudSyncStatus.LOADING,
            graphicsQuality = defaultGraphicsQuality
        )
    )
    val state: StateFlow<GameWorldUiState> = _state.asStateFlow()

    val villageBoardState: StateFlow<BoardUiState> = if (!isOfflineMode && repository != null) {
        repository.observeVillageBoard()
            .map<List<VillageBoardDoc>, BoardUiState> { BoardUiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing village board", rootError)
                emit(BoardUiState.Error(rootError.message ?: "Gagal memuat papan desa"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = BoardUiState.Loading
            )
    } else {
        MutableStateFlow<BoardUiState>(BoardUiState.Success(emptyList())).asStateFlow()
    }

    val incomingVisitsState: StateFlow<List<FarmVisitDoc>> = if (!isOfflineMode && repository != null && currentUserId != null) {
        repository.observeIncomingVisits(currentUserId)
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                Log.w(TAG, "Error observing incoming visits", firestoreError ?: error)
                emit(emptyList())
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = emptyList()
            )
    } else {
        MutableStateFlow<List<FarmVisitDoc>>(emptyList()).asStateFlow()
    }

    @Volatile
    private var joyX = 0f

    @Volatile
    private var joyY = 0f

    private var saveDebounceJob: Job? = null

    init {
        audioEngine.start()
        loadInitialSave()
        startSimulationLoop()
    }

    fun pauseAudio() = audioEngine.pause()
    fun resumeAudio() = audioEngine.resume()

    fun toggleAudioMute() {
        val nextMuted = !_state.value.audioMuted
        audioEngine.setMuted(nextMuted)
        _state.update {
            it.copy(
                audioMuted = nextMuted,
                statusBanner = if (nextMuted) "Suara & Musik Dimatikan" else "Musik Lembah Aktif ♪"
            )
        }
        if (!nextMuted) audioEngine.playSfx(FarmSfx.UI_TAP)
    }

    fun cycleGraphicsQuality() {
        audioEngine.playSfx(FarmSfx.UI_TAP)
        _state.update { cur ->
            val nextQ = cur.graphicsQuality.next()
            cur.copy(
                graphicsQuality = nextQ,
                statusBanner = "Mode Grafis: ${nextQ.label}"
            )
        }
    }

    override fun onCleared() {
        super.onCleared()
        audioEngine.release()
    }

    private fun applyLoadedData(saved: LoadedFarmCloudData, syncStatus: CloudSyncStatus, banner: String? = null) {
        val plots = if (saved.plots.size == WorldConfig.PLOT_COLS * WorldConfig.PLOT_ROWS) {
            saved.plots
        } else {
            // Merge any saved plots from older smaller grid into the expanded 12x8 field!
            val byKey = saved.plots.associateBy { Pair(it.col, it.row) }
            WorldConfig.createInitialPlots().map { fresh ->
                byKey[Pair(fresh.col, fresh.row)] ?: fresh
            }
        }
        val animals = if (saved.animals.isNotEmpty()) {
            saved.animals.map { a ->
                // Clamp into expanded grand pasture if migrated from older smaller map
                val ax = a.x.coerceIn(WorldConfig.pastureBounds.left + 30f, WorldConfig.pastureBounds.right - 30f)
                val ay = a.y.coerceIn(WorldConfig.pastureBounds.top + 30f, WorldConfig.pastureBounds.bottom - 30f)
                a.copy(x = ax, y = ay)
            }
        } else {
            WorldConfig.createInitialAnimals()
        }
        val safePlayerX = saved.playerX.coerceIn(100f, WorldConfig.WORLD_W - 100f)
        val safePlayerY = saved.playerY.coerceIn(WorldConfig.MOUNTAIN_MIN_Y + 10f, WorldConfig.WORLD_H - 100f)
        val firstSeed = saved.inventory.keys.firstOrNull { it.startsWith("seed_") } ?: "seed_turnip"
        _state.update { cur ->
            cur.copy(
                loaded = true,
                characterCreated = saved.characterCreated,
                appearance = CharacterAppearance(
                    farmerName = saved.farmerName,
                    gender = saved.gender,
                    hairStyle = saved.hairStyle,
                    hairColorIndex = saved.hairColorIndex,
                    skinToneIndex = saved.skinToneIndex,
                    outfitColorIndex = saved.outfitColorIndex,
                    hatStyle = saved.hatStyle
                ),
                day = saved.day,
                season = saved.season,
                minuteOfDay = saved.minuteOfDay,
                weather = saved.weather,
                tomorrowWeather = saved.tomorrowWeather,
                riverFloodLevel = when (saved.weather) {
                    WeatherType.BADAI -> 0.72f
                    WeatherType.HUJAN -> 0.42f
                    WeatherType.BERAWAN -> 0.10f
                    else -> 0f
                },
                gold = saved.gold,
                energy = saved.energy,
                maxEnergy = saved.maxEnergy,
                waterLevel = saved.waterLevel,
                player = cur.player.copy(x = safePlayerX, y = safePlayerY),
                dogX = (safePlayerX - 45f).coerceIn(100f, WorldConfig.WORLD_W - 100f),
                dogY = safePlayerY,
                dogName = saved.dogName,
                dogAffection = saved.dogAffection,
                dogPettedToday = saved.dogPettedToday,
                cameraX = safePlayerX,
                cameraY = safePlayerY,
                inventory = saved.inventory,
                selectedSeedId = firstSeed,
                plots = plots,
                animals = animals,
                npcHearts = saved.npcHearts,
                totalEarned = saved.totalEarned,
                todayEarned = saved.todayEarned,
                todayHarvested = saved.todayHarvested,
                cropsHarvested = saved.cropsHarvested,
                dishesCooked = saved.dishesCooked,
                itemsCrafted = saved.itemsCrafted,
                claimedTrophyIds = saved.claimedTrophyIds,
                houseLevel = saved.houseLevel,
                barnLevel = saved.barnLevel,
                ownedFurniture = saved.ownedFurniture,
                toolLevels = saved.toolLevels,
                completedQuestIds = saved.completedQuestIds,
                festivalWins = saved.festivalWins,
                lastFestivalDayAttended = saved.lastFestivalDayAttended,
                lastShrineDay = saved.lastShrineDay,
                forageItems = WorldConfig.createDailyForageItems(saved.day),
                spouseNpcId = saved.spouseNpcId,
                mineFloor = physics.generateMineFloor(1),
                cloudSyncStatus = syncStatus,
                statusBanner = banner ?: cur.statusBanner
            )
        }
        audioEngine.updateAmbience(saved.season, saved.weather)
    }

    private fun loadInitialSave() {
        viewModelScope.launch {
            _state.update { it.copy(cloudSyncStatus = CloudSyncStatus.LOADING) }
            if (isOfflineMode || repository == null || currentUserId == null) {
                val local = localStore.load()
                if (local.exists) {
                    applyLoadedData(local, CloudSyncStatus.SAVED, "Mode Offline: Kebun lokal dimuat!")
                } else {
                    _state.update {
                        it.copy(
                            loaded = true,
                            characterCreated = false,
                            cloudSyncStatus = CloudSyncStatus.IDLE
                        )
                    }
                }
                return@launch
            }

            val result = repository.loadMainFarmSave(currentUserId)
            result.onSuccess { cloud ->
                if (cloud.exists) {
                    applyLoadedData(cloud, CloudSyncStatus.SAVED)
                    localStore.save(_state.value)
                } else {
                    // If the player played offline earlier, seamlessly import & sync to cloud!
                    val local = localStore.load()
                    if (local.exists && local.characterCreated) {
                        applyLoadedData(local, CloudSyncStatus.SAVING, "Kebun offline disinkronkan ke cloud!")
                        saveNowToCloud()
                    } else {
                        _state.update {
                            it.copy(
                                loaded = true,
                                characterCreated = false,
                                cloudSyncStatus = CloudSyncStatus.IDLE
                            )
                        }
                    }
                }
            }.onFailure {
                // Network unavailable while signed in -> fallback gracefully to local save
                val local = localStore.load()
                if (local.exists) {
                    applyLoadedData(local, CloudSyncStatus.ERROR, "Koneksi terbatas — memuat cadangan lokal.")
                } else {
                    _state.update {
                        it.copy(
                            loaded = true,
                            characterCreated = false,
                            cloudSyncStatus = CloudSyncStatus.ERROR,
                            statusBanner = "Mode lokal sementara — cek koneksi untuk sinkron cloud."
                        )
                    }
                }
            }
        }
    }

    private fun startSimulationLoop() {
        viewModelScope.launch {
            var lastNs = System.nanoTime()
            while (isActive) {
                val snap = _state.value
                val loopDelayMs = when {
                    snap.activeOverlay != ActiveOverlay.NONE -> 120L
                    snap.graphicsQuality == GraphicsQuality.LOW_RAM -> 32L
                    snap.graphicsQuality == GraphicsQuality.BALANCED -> 24L
                    else -> 16L
                }
                delay(loopDelayMs)
                val now = System.nanoTime()
                val dt = ((now - lastNs) / 1_000_000_000f).coerceIn(0.005f, 0.05f)
                lastNs = now

                val cur = _state.value
                if (cur.loaded && cur.characterCreated) {
                    val next = physics.step(cur, dt, joyX, joyY)
                    if (cur.currentInterior != next.currentInterior) {
                        joyX = 0f
                        joyY = 0f
                        audioEngine.playSfx(if (next.currentInterior == InteriorRoomType.RED_BARN || next.currentInterior == InteriorRoomType.CHICKEN_COOP) FarmSfx.ANIMAL else FarmSfx.UI_TAP)
                    }
                    _state.value = next
                    if (next.minuteOfDay >= 1440 && cur.activeOverlay == ActiveOverlay.NONE && !next.fishing.active) {
                        joyX = 0f
                        joyY = 0f
                        sleepNextDay(faintedAtMidnight = true)
                    }
                }
            }
        }
    }

    fun updateJoystick(dx: Float, dy: Float) {
        joyX = dx.coerceIn(-1f, 1f)
        joyY = dy.coerceIn(-1f, 1f)
    }

    fun orbitCamera(deltaYaw: Float, deltaPitch: Float = 0f) {
        _state.update { cur ->
            val nextYaw = ((cur.cameraYaw + deltaYaw + Math.PI.toFloat()) % (2f * Math.PI.toFloat()) + (2f * Math.PI.toFloat())) % (2f * Math.PI.toFloat()) - Math.PI.toFloat()
            val minPitch = if (cur.isFirstPerson) -0.58f else 0.32f
            val maxPitch = if (cur.isFirstPerson) 0.88f else 0.98f
            val nextPitch = (cur.cameraPitch + deltaPitch).coerceIn(minPitch, maxPitch)
            cur.copy(cameraYaw = nextYaw, cameraPitch = nextPitch)
        }
    }

    fun zoomCamera(scaleMultiplier: Float) {
        _state.update { cur ->
            val nextZoom = (cur.cameraZoom * scaleMultiplier).coerceIn(0.68f, 1.48f)
            cur.copy(cameraZoom = nextZoom)
        }
    }

    fun toggleFirstPersonMode() {
        audioEngine.playSfx(FarmSfx.UI_TAP)
        _state.update { cur ->
            val nextFps = !cur.isFirstPerson
            cur.copy(
                isFirstPerson = nextFps,
                cameraPitch = if (nextFps) 0.16f else 0.62f,
                statusBanner = if (nextFps) "Kamera Orang Pertama (FPS)" else "Kamera 3D Orang Ketiga"
            )
        }
    }

    fun toggleCameraPitchPreset() {
        toggleFirstPersonMode()
    }

    fun triggerJump() {
        val cur = _state.value
        val jumped = physics.triggerJump(cur)
        if (jumped !== cur) {
            audioEngine.playSfx(FarmSfx.UI_TAP)
            _state.value = jumped
        }
    }

    fun toggleSprint() {
        audioEngine.playSfx(FarmSfx.UI_TAP)
        _state.update { cur ->
            val next = !cur.isSprinting && cur.stamina > 5f
            cur.copy(isSprinting = next)
        }
    }

    fun onPrimaryAction() {
        val outcome = physics.performPrimaryAction(_state.value)
        if (outcome.shouldSleep) {
            sleepNextDay()
            return
        }
        val finalState = if (outcome.state.activeOverlay == ActiveOverlay.MINE && outcome.state.mineFloor.cells.isEmpty()) {
            outcome.state.copy(mineFloor = physics.generateMineFloor(1))
        } else {
            outcome.state
        }
        _state.value = finalState
        outcome.sfx?.let { audioEngine.playSfx(it) }
        if (outcome.shouldSave) {
            scheduleCloudSave()
        }
    }

    fun selectTool(tool: ToolType) {
        audioEngine.playSfx(FarmSfx.UI_TAP)
        _state.update { cur ->
            val seedId = if (tool == ToolType.SEEDS && (cur.inventory[cur.selectedSeedId] ?: 0) <= 0) {
                cur.inventory.entries.firstOrNull { it.key.startsWith("seed_") && it.value > 0 }?.key ?: cur.selectedSeedId
            } else cur.selectedSeedId
            cur.copy(selectedTool = tool, selectedSeedId = seedId)
        }
    }

    fun selectSeed(seedId: String) {
        _state.update { it.copy(selectedSeedId = seedId, selectedTool = ToolType.SEEDS) }
    }

    fun openOverlay(overlay: ActiveOverlay) {
        joyX = 0f
        joyY = 0f
        // Prevent opening buy shop directly without an NPC!
        if (overlay == ActiveOverlay.SHOP) return
        if (overlay == ActiveOverlay.MINE) {
            openMineOverlay()
            return
        }
        audioEngine.playSfx(FarmSfx.UI_TAP)
        _state.update { it.copy(activeOverlay = overlay) }
    }

    fun openNpcShop(npc: NpcState) {
        joyX = 0f
        joyY = 0f
        val (mode, title) = when {
            npc.opensShop -> Pair(ShopMode.SEED_SHOP, "Toko Benih ${npc.name}")
            npc.opensLivestockShop -> Pair(ShopMode.LIVESTOCK_SHOP, "Lapak Ternak ${npc.name}")
            else -> Pair(ShopMode.SELL_ONLY, "Warung ${npc.name}")
        }
        _state.update {
            it.copy(
                activeOverlay = ActiveOverlay.SHOP,
                activeShopMode = mode,
                activeShopTitle = title,
                activeDialog = null
            )
        }
    }

    fun closeOverlay() {
        joyX = 0f
        joyY = 0f
        val wasHouse = _state.value.activeOverlay == ActiveOverlay.HOUSE_INTERIOR && !_state.value.inHouseRoom
        if (wasHouse) {
            physics.resetHouseDoorCooldown(1.8f)
            audioEngine.playSfx(FarmSfx.UI_TAP)
        }
        _state.update { cur ->
            val nextPlayer = if (wasHouse) {
                cur.player.copy(
                    x = WorldConfig.farmhouseDoor.first,
                    y = WorldConfig.farmhouseDoor.second + 22f,
                    vx = 0f,
                    vy = 0f,
                    facing = FacingDir.DOWN,
                    walkPhase = 0f,
                    stepHopZ = 0f
                )
            } else cur.player
            cur.copy(
                player = nextPlayer,
                activeOverlay = ActiveOverlay.NONE,
                activeDialog = null,
                dailySummary = null
            )
        }
    }

    fun clearBanner() {
        _state.update { it.copy(statusBanner = null) }
    }

    fun completeCharacterCreation(appearance: CharacterAppearance) {
        val cleanName = appearance.farmerName.trim().ifBlank {
            if (appearance.gender == Gender.BOY) "Raka" else "Nadia"
        }.take(24)
        _state.update {
            it.copy(
                appearance = appearance.copy(farmerName = cleanName),
                characterCreated = true,
                activeOverlay = ActiveOverlay.NONE,
                statusBanner = "Selamat datang di Lembah Panen, $cleanName!"
            )
        }
        saveNowToCloud()
    }

    fun updateAppearanceInGame(appearance: CharacterAppearance) {
        val cleanName = appearance.farmerName.trim().ifBlank { _state.value.appearance.farmerName }.take(24)
        _state.update {
            it.copy(
                appearance = appearance.copy(farmerName = cleanName),
                activeOverlay = ActiveOverlay.NONE,
                statusBanner = "Kostum & tampilan karakter diperbarui!"
            )
        }
        scheduleCloudSave()
    }

    fun eatItem(itemId: String) {
        val def = GameCatalog.items[itemId] ?: return
        if (def.staminaRestore <= 0) return
        val qty = _state.value.inventory[itemId] ?: 0
        if (qty <= 0) return

        val newInv = if (qty <= 1) _state.value.inventory - itemId else _state.value.inventory + (itemId to (qty - 1))
        val newEnergy = (_state.value.energy + def.staminaRestore).coerceAtMost(_state.value.maxEnergy)
        _state.update { cur ->
            cur.copy(
                inventory = newInv,
                energy = newEnergy,
                floatingTexts = cur.floatingTexts + FloatingText("+${def.staminaRestore} Tenaga", cur.player.x, cur.player.y - 48f, Color(0xFF8EF59A)),
                statusBanner = "Memakan ${def.name} (+${def.staminaRestore} tenaga)"
            )
        }
        scheduleCloudSave()
    }

    fun sellItem(itemId: String, qty: Int = 1) {
        val def = GameCatalog.items[itemId] ?: return
        val owned = _state.value.inventory[itemId] ?: 0
        val count = qty.coerceIn(1, owned)
        if (owned <= 0) return

        // Rainy/stormy days give a small +15% fresh village demand bonus!
        val weatherBonus = if (_state.value.weather == WeatherType.HUJAN || _state.value.weather == WeatherType.BADAI) 1.15f else 1f
        val earned = (def.sellPrice * count * weatherBonus).toInt()
        val newInv = if (owned <= count) _state.value.inventory - itemId else _state.value.inventory + (itemId to (owned - count))

        _state.update { cur ->
            cur.copy(
                inventory = newInv,
                gold = (cur.gold + earned).coerceAtMost(9999999),
                totalEarned = cur.totalEarned + earned,
                todayEarned = cur.todayEarned + earned,
                statusBanner = "Terjual ${count}x ${def.name} (+${earned} G)"
            )
        }
        scheduleCloudSave()
    }

    fun buyItem(itemId: String, qty: Int = 1) {
        val def = GameCatalog.items[itemId] ?: return
        if (def.buyPrice <= 0) return
        val totalCost = def.buyPrice * qty
        if (_state.value.gold < totalCost) {
            _state.update { it.copy(statusBanner = "Gold tidak cukup (butuh $totalCost G)") }
            return
        }
        val currentQty = _state.value.inventory[itemId] ?: 0
        _state.update { cur ->
            cur.copy(
                gold = cur.gold - totalCost,
                inventory = cur.inventory + (itemId to (currentQty + qty)),
                selectedSeedId = if (itemId.startsWith("seed_")) itemId else cur.selectedSeedId,
                statusBanner = "Membeli ${qty}x ${def.name} (-${totalCost} G)"
            )
        }
        scheduleCloudSave()
    }

    fun buyAnimal(type: AnimalType, customName: String) {
        val cur = _state.value
        val maxAnimals = when (cur.barnLevel) {
            3 -> 36
            2 -> 24
            else -> 12
        }
        if (cur.animals.size >= maxAnimals) {
            _state.update { it.copy(statusBanner = "Kandang Lv ${cur.barnLevel} penuh (maks $maxAnimals). Perluas kandang dulu!") }
            return
        }
        if (cur.gold < type.buyPrice) {
            _state.update { it.copy(statusBanner = "Gold tidak cukup untuk membeli ${type.label} (${type.buyPrice} G).") }
            return
        }
        val defaultNames = when (type) {
            AnimalType.CHICKEN -> listOf("Cici", "Lulu", "Tutu", "Piko", "Nana")
            AnimalType.COW -> listOf("Bella", "Susu", "Momo", "Lola", "Karo")
            AnimalType.PIG -> listOf("Poko", "Bobi", "Mimi", "Toto", "Roro")
            AnimalType.SHEEP -> listOf("Bulu", "Kapas", "Milo", "Dori", "Salju")
        }
        val name = customName.trim().ifBlank { defaultNames.random() }.take(18)
        val (sx, sy) = when (type) {
            AnimalType.CHICKEN -> Pair(1820f + Random.nextFloat() * 180f, 840f + Random.nextFloat() * 120f)
            AnimalType.COW -> Pair(1490f + Random.nextFloat() * 190f, 920f + Random.nextFloat() * 140f)
            AnimalType.PIG -> Pair(1530f + Random.nextFloat() * 150f, 1420f + Random.nextFloat() * 100f)
            AnimalType.SHEEP -> Pair(1620f + Random.nextFloat() * 170f, 940f + Random.nextFloat() * 160f)
        }
        val newAnimal = LivestockState(
            animalId = "${type.name.lowercase()}_${System.currentTimeMillis() % 100000}",
            type = type,
            name = name,
            x = sx,
            y = sy,
            affection = 1
        )
        _state.update {
            it.copy(
                gold = it.gold - type.buyPrice,
                animals = it.animals + newAnimal,
                statusBanner = "$name (${type.label}) kini tinggal di padang ternakmu!"
            )
        }
        scheduleCloudSave()
    }

    fun cookRecipe(recipe: RecipeDef) {
        val cur = _state.value
        val hasAll = recipe.ingredients.all { (itemId, req) -> (cur.inventory[itemId] ?: 0) >= req }
        if (!hasAll) {
            _state.update { it.copy(statusBanner = "Bahan belum lengkap untuk ${recipe.name}.") }
            return
        }
        val updatedInv = cur.inventory.toMutableMap()
        recipe.ingredients.forEach { (itemId, req) ->
            val rem = (updatedInv[itemId] ?: 0) - req
            if (rem <= 0) updatedInv.remove(itemId) else updatedInv[itemId] = rem
        }
        updatedInv[recipe.resultItemId] = (updatedInv[recipe.resultItemId] ?: 0) + 1

        // Cooking steam celebration particles at hearth!
        val (hx, hy) = WorldConfig.kitchenHearthPos
        val steamBurst = List(12) {
            Particle(
                x = hx + (Random.nextFloat() - 0.5f) * 26f,
                y = hy - 14f,
                z = 10f,
                vx = (Random.nextFloat() - 0.5f) * 35f,
                vy = -30f - Random.nextFloat() * 25f,
                vz = 25f,
                size = 8f,
                color = Color(0xDDFFF8EC),
                life = 1.6f,
                maxLife = 1.6f,
                kind = ParticleKind.STEAM
            )
        }

        _state.update {
            it.copy(
                inventory = updatedInv,
                dishesCooked = it.dishesCooked + 1,
                particles = it.particles + steamBurst,
                statusBanner = "Berhasil memasak ${recipe.name}! Masuk ke tas."
            )
        }
        scheduleCloudSave()
    }

    fun giftItemToCurrentNpc(itemId: String) {
        val dialog = _state.value.activeDialog ?: return
        val npc = dialog.npc
        val qty = _state.value.inventory[itemId] ?: 0
        if (qty <= 0) return

        val def = GameCatalog.items[itemId] ?: return
        val isFav = itemId in npc.favoriteItems
        val bonus = if (isFav) 3 else 1
        val newHearts = ((_state.value.npcHearts[npc.id] ?: 0) + bonus).coerceAtMost(50)
        val newInv = if (qty <= 1) _state.value.inventory - itemId else _state.value.inventory + (itemId to (qty - 1))
        val reaction = if (isFav) {
            "Wah!! ${def.name} ini kesukaanku sekali! Terima kasih banyak, ${_state.value.appearance.farmerName}! ♥"
        } else {
            "Terima kasih ya sudah membawakan ${def.name}, baik sekali kamu!"
        }
        _state.update { cur ->
            cur.copy(
                inventory = newInv,
                npcHearts = cur.npcHearts + (npc.id to newHearts),
                activeDialog = dialog.copy(
                    message = reaction,
                    hearts = newHearts,
                    expression = if (isFav) NpcExpression.LOVE else NpcExpression.HAPPY
                ),
                npcs = cur.npcs.map { if (it.id == npc.id) it.copy(hopVz = 175f) else it }
            )
        }
        scheduleCloudSave()
    }

    private val geminiService = VillageGeminiService()
    private var npcChatJob: Job? = null

    fun askCurrentNpcWithGemini(playerQuestion: String) {
        val dialog = _state.value.activeDialog ?: return
        if (isOfflineMode) {
            _state.update { cur ->
                cur.copy(
                    activeDialog = dialog.copy(
                        aiLoading = false,
                        aiError = "Mode Offline aktif. Masuk dengan Google (Online) untuk mengobrol bebas dengan warga."
                    )
                )
            }
            return
        }
        npcChatJob?.cancel()
        npcChatJob = viewModelScope.launch {
            _state.update { cur ->
                val active = cur.activeDialog ?: return@update cur
                cur.copy(activeDialog = active.copy(aiLoading = true, aiError = null))
            }
            try {
                val snapshot = _state.value
                val fullReply = geminiService.streamNpcReply(
                    npc = dialog.npc,
                    worldState = snapshot,
                    hearts = dialog.hearts,
                    playerQuestion = playerQuestion.trim(),
                    onChunk = { streamed ->
                        _state.update { cur ->
                            val active = cur.activeDialog ?: return@update cur
                            if (active.npc.id != dialog.npc.id) cur
                            else cur.copy(activeDialog = active.copy(message = streamed, aiLoading = true, aiError = null))
                        }
                    }
                )
                if (fullReply.isNotBlank()) {
                    _state.update { cur ->
                        val active = cur.activeDialog ?: return@update cur
                        if (active.npc.id != dialog.npc.id) cur
                        else cur.copy(
                            activeDialog = active.copy(message = fullReply, aiLoading = false, aiError = null),
                            npcs = cur.npcs.map { if (it.id == dialog.npc.id) it.copy(hopVz = 140f) else it }
                        )
                    }
                } else {
                    _state.update { cur ->
                        val active = cur.activeDialog ?: return@update cur
                        cur.copy(activeDialog = active.copy(aiLoading = false, aiError = "Warga tidak merespons. Coba lagi."))
                    }
                }
            } catch (e: kotlinx.coroutines.TimeoutCancellationException) {
                Log.e(TAG, "Gemini NPC dialogue timed out", e)
                _state.update { cur ->
                    val active = cur.activeDialog ?: return@update cur
                    cur.copy(activeDialog = active.copy(aiLoading = false, aiError = "Waktu permintaan habis. Coba lagi sebentar."))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Gemini NPC dialogue failed", e)
                _state.update { cur ->
                    val active = cur.activeDialog ?: return@update cur
                    cur.copy(activeDialog = active.copy(aiLoading = false, aiError = e.localizedMessage ?: "Gagal terhubung ke Gemini."))
                }
            }
        }
    }

    fun sleepNextDay(faintedAtMidnight: Boolean = false) {
        val next = physics.advanceToNextDay(_state.value, faintedAtMidnight)
        _state.value = next
        audioEngine.updateAmbience(next.season, next.weather)
        audioEngine.playSfx(if (GameCatalog.isFestivalDay(next.day)) FarmSfx.FESTIVAL else FarmSfx.HEART)
        saveNowToCloud()
    }

    fun craftArtisanItem(recipe: ArtisanRecipeDef) {
        val cur = _state.value
        val owned = cur.inventory[recipe.inputItemId] ?: 0
        val inName = GameCatalog.items[recipe.inputItemId]?.name ?: recipe.inputItemId
        val outName = GameCatalog.items[recipe.outputItemId]?.name ?: recipe.outputItemId
        if (owned < recipe.inputQty) {
            _state.update { it.copy(statusBanner = "Butuh ${recipe.inputQty}x $inName untuk memproses $outName!") }
            return
        }
        val nextInv = cur.inventory.toMutableMap()
        val rem = owned - recipe.inputQty
        if (rem <= 0) nextInv.remove(recipe.inputItemId) else nextInv[recipe.inputItemId] = rem
        nextInv[recipe.outputItemId] = (nextInv[recipe.outputItemId] ?: 0) + 1
        audioEngine.playSfx(FarmSfx.CRAFT)
        val (ax, ay) = WorldConfig.artisanStationPos
        val sparkle = List(10) {
            Particle(
                x = ax + (Random.nextFloat() - 0.5f) * 24f,
                y = ay - 10f,
                z = 12f,
                vx = (Random.nextFloat() - 0.5f) * 40f,
                vy = -25f - Random.nextFloat() * 24f,
                vz = 40f,
                size = 5.5f,
                color = Color(0xFFFFE082),
                life = 1.2f,
                maxLife = 1.2f,
                kind = ParticleKind.SLASH_SPARK
            )
        }
        _state.update {
            it.copy(
                inventory = nextInv,
                itemsCrafted = it.itemsCrafted + 1,
                particles = it.particles + sparkle,
                statusBanner = "Berhasil mengolah $outName! Masuk ke tas."
            )
        }
        scheduleCloudSave()
    }

    fun claimTrophy(trophy: TrophyDef) {
        val cur = _state.value
        if (trophy.id in cur.claimedTrophyIds) return
        if (!isTrophyUnlocked(trophy.id, cur)) {
            _state.update { it.copy(statusBanner = "Syarat piala \"${trophy.title}\" belum terpenuhi.") }
            return
        }
        val nextInv = cur.inventory.toMutableMap()
        if (trophy.rewardItemId.isNotEmpty() && trophy.rewardItemQty > 0) {
            nextInv[trophy.rewardItemId] = (nextInv[trophy.rewardItemId] ?: 0) + trophy.rewardItemQty
        }
        audioEngine.playSfx(FarmSfx.FESTIVAL)
        _state.update {
            it.copy(
                gold = (it.gold + trophy.rewardGold).coerceAtMost(9999999),
                totalEarned = it.totalEarned + trophy.rewardGold,
                todayEarned = it.todayEarned + trophy.rewardGold,
                inventory = nextInv,
                claimedTrophyIds = it.claimedTrophyIds + trophy.id,
                statusBanner = "Piala \"${trophy.title}\" diklaim! Hadiah +${trophy.rewardGold} G!"
            )
        }
        scheduleCloudSave()
    }

    fun fastTravelTo(x: Float, y: Float, label: String) {
        joyX = 0f
        joyY = 0f
        audioEngine.playSfx(FarmSfx.UI_TAP)
        val safeX = x.coerceIn(100f, WorldConfig.WORLD_W - 100f)
        val safeY = y.coerceIn(WorldConfig.MOUNTAIN_MIN_Y + 12f, WorldConfig.WORLD_H - 100f)
        val dogTargetX = (safeX - 42f).coerceIn(100f, WorldConfig.WORLD_W - 100f)
        val dogTargetY = (safeY + 18f).coerceIn(WorldConfig.MOUNTAIN_MIN_Y + 12f, WorldConfig.WORLD_H - 100f)
        _state.update { cur ->
            cur.copy(
                currentInterior = InteriorRoomType.NONE,
                activeOverlay = ActiveOverlay.NONE,
                activeDialog = null,
                fishing = FishingState(active = false),
                player = cur.player.copy(x = safeX, y = safeY, vx = 0f, vy = 0f, facing = FacingDir.DOWN),
                dogX = dogTargetX,
                dogY = dogTargetY,
                dogVx = 0f,
                dogVy = 0f,
                cameraX = safeX,
                cameraY = safeY,
                statusBanner = "Berpindah ke $label"
            )
        }
    }

    // ==================== 5-PILLAR EXPANSION ACTIONS ====================

    fun buyFurniture(item: FurnitureDef) {
        val cur = _state.value
        if (item.id in cur.ownedFurniture) return
        val wood = cur.inventory["wood"] ?: 0
        val stone = cur.inventory["stone"] ?: 0
        if (cur.gold < item.goldCost || wood < item.woodCost || stone < item.stoneCost) {
            _state.update { it.copy(statusBanner = "Butuh ${item.goldCost}G, ${item.woodCost} Kayu, ${item.stoneCost} Batu!") }
            return
        }
        val nextInv = cur.inventory.toMutableMap()
        if (item.woodCost > 0) {
            val rem = wood - item.woodCost
            if (rem <= 0) nextInv.remove("wood") else nextInv["wood"] = rem
        }
        if (item.stoneCost > 0) {
            val rem = stone - item.stoneCost
            if (rem <= 0) nextInv.remove("stone") else nextInv["stone"] = rem
        }
        audioEngine.playSfx(FarmSfx.COIN)
        _state.update {
            it.copy(
                gold = it.gold - item.goldCost,
                inventory = nextInv,
                ownedFurniture = it.ownedFurniture + item.id,
                statusBanner = "${item.name} kini menghiasi rumahmu!"
            )
        }
        scheduleCloudSave()
    }

    fun upgradeHouse() {
        val cur = _state.value
        if (cur.houseLevel >= 3) return
        val (goldCost, woodCost, stoneCost, nextMaxEnergy) = when (cur.houseLevel) {
            1 -> listOf(900, 15, 10, 130)
            else -> listOf(1800, 30, 20, 160)
        }
        val wood = cur.inventory["wood"] ?: 0
        val stone = cur.inventory["stone"] ?: 0
        if (cur.gold < goldCost || wood < woodCost || stone < stoneCost) {
            _state.update { it.copy(statusBanner = "Butuh ${goldCost}G, $woodCost Kayu & $stoneCost Batu untuk perluas rumah!") }
            return
        }
        val nextInv = cur.inventory.toMutableMap()
        val remW = wood - woodCost; if (remW <= 0) nextInv.remove("wood") else nextInv["wood"] = remW
        val remS = stone - stoneCost; if (remS <= 0) nextInv.remove("stone") else nextInv["stone"] = remS
        audioEngine.playSfx(FarmSfx.FESTIVAL)
        _state.update {
            it.copy(
                gold = it.gold - goldCost,
                inventory = nextInv,
                houseLevel = it.houseLevel + 1,
                maxEnergy = nextMaxEnergy,
                energy = nextMaxEnergy,
                statusBanner = "Rumah diperluas ke Lv ${it.houseLevel + 1}! Tenaga maks: $nextMaxEnergy"
            )
        }
        scheduleCloudSave()
    }

    fun upgradeBarn() {
        val cur = _state.value
        if (cur.barnLevel >= 3) return
        val (goldCost, woodCost, stoneCost) = when (cur.barnLevel) {
            1 -> Triple(850, 15, 10)
            else -> Triple(1650, 28, 18)
        }
        val wood = cur.inventory["wood"] ?: 0
        val stone = cur.inventory["stone"] ?: 0
        if (cur.gold < goldCost || wood < woodCost || stone < stoneCost) {
            _state.update { it.copy(statusBanner = "Butuh ${goldCost}G, $woodCost Kayu & $stoneCost Batu untuk perluas kandang!") }
            return
        }
        val nextInv = cur.inventory.toMutableMap()
        val remW = wood - woodCost; if (remW <= 0) nextInv.remove("wood") else nextInv["wood"] = remW
        val remS = stone - stoneCost; if (remS <= 0) nextInv.remove("stone") else nextInv["stone"] = remS
        audioEngine.playSfx(FarmSfx.FESTIVAL)
        _state.update {
            it.copy(
                gold = it.gold - goldCost,
                inventory = nextInv,
                barnLevel = it.barnLevel + 1,
                statusBanner = "Kandang diperluas ke Lv ${it.barnLevel + 1}! Kapasitas ternak bertambah!"
            )
        }
        scheduleCloudSave()
    }

    fun careAllAnimalsInBarn() {
        val cur = _state.value
        val nextInv = cur.inventory.toMutableMap()
        var feedLeft = nextInv["feed"] ?: 0
        var collectedCount = 0
        var fedCount = 0
        val updated = cur.animals.map { a ->
            var hasProd = a.hasProduct
            if (hasProd) {
                hasProd = false
                collectedCount++
                val bonusQty = if (cur.barnLevel >= 3) 2 else 1
                nextInv[a.type.productId] = (nextInv[a.type.productId] ?: 0) + bonusQty
            }
            var fed = a.fedToday
            var hunger = a.hunger
            if (!fed && feedLeft > 0) {
                feedLeft--
                fed = true
                hunger = 1f
                fedCount++
            }
            val aff = if (!a.pettedToday) (a.affection + 1).coerceAtMost(10) else a.affection
            a.copy(hasProduct = hasProd, fedToday = fed, hunger = hunger, pettedToday = true, affection = aff)
        }
        if (feedLeft <= 0) nextInv.remove("feed") else nextInv["feed"] = feedLeft
        audioEngine.playSfx(FarmSfx.ANIMAL)
        _state.update {
            it.copy(
                animals = updated,
                inventory = nextInv,
                statusBanner = "Semua ternak dielus! Panen: $collectedCount • Diberi makan: $fedCount"
            )
        }
        scheduleCloudSave()
    }

    fun openMineOverlay() {
        joyX = 0f
        joyY = 0f
        _state.update { cur ->
            val floor = if (cur.mineFloor.cells.isEmpty()) physics.generateMineFloor(1) else cur.mineFloor
            cur.copy(activeOverlay = ActiveOverlay.MINE, mineFloor = floor)
        }
        audioEngine.playSfx(FarmSfx.PICKAXE_MINE)
    }

    fun hitMineCell(cellIndex: Int) {
        val cur = _state.value
        val floor = cur.mineFloor
        val cell = floor.cells.getOrNull(cellIndex) ?: return
        if (cell.kind == MineRockKind.EMPTY) return
        if (cell.kind == MineRockKind.LADDER) {
            descendMineFloor()
            return
        }
        val pickLv = (cur.toolLevels["PICKAXE"] ?: 1).coerceIn(1, 4)
        val cost = (4 - pickLv / 2).coerceAtLeast(1)
        if (cur.energy < cost) {
            _state.update { it.copy(statusBanner = "Tenaga habis di gua! Makan dulu atau keluar istirahat.") }
            return
        }
        audioEngine.playSfx(FarmSfx.PICKAXE_MINE)
        val damage = if (pickLv >= 3) 2 else 1
        val remHp = (cell.hp - damage).coerceAtLeast(0)
        val nextInv = cur.inventory.toMutableMap()
        var ladderFound = floor.ladderFound
        var msg = "Retak! Pukul sekali lagi…"

        val nextCells = floor.cells.toMutableList()
        if (remHp <= 0) {
            val dropId = cell.kind.dropItemId
            val yieldQty = if (pickLv >= 4 && cell.kind != MineRockKind.CRYSTAL) 2 else 1
            if (dropId.isNotEmpty()) {
                nextInv[dropId] = (nextInv[dropId] ?: 0) + yieldQty
                val itemName = GameCatalog.items[dropId]?.name ?: dropId
                msg = "Dapat +$yieldQty $itemName!"
            }
            // Chance to uncover downward ladder on floors 1..4
            val remainingRocks = nextCells.count { it.kind != MineRockKind.EMPTY && it.kind != MineRockKind.LADDER && it.index != cellIndex }
            val spawnLadder = !ladderFound && floor.floor < 5 && (remainingRocks == 0 || Random.nextFloat() < 0.24f)
            if (spawnLadder) {
                ladderFound = true
                nextCells[cellIndex] = cell.copy(kind = MineRockKind.LADDER, hp = 0, revealedLadder = true)
                msg = "$msg Tangga ke Lantai ${floor.floor + 1} ditemukan!"
                audioEngine.playSfx(FarmSfx.HARVEST)
            } else {
                nextCells[cellIndex] = cell.copy(kind = MineRockKind.EMPTY, hp = 0)
            }
        } else {
            nextCells[cellIndex] = cell.copy(hp = remHp)
        }

        _state.update {
            it.copy(
                energy = (it.energy - cost).coerceAtLeast(0),
                inventory = nextInv,
                mineFloor = floor.copy(cells = nextCells, ladderFound = ladderFound),
                statusBanner = msg
            )
        }
        scheduleCloudSave()
    }

    fun descendMineFloor() {
        val cur = _state.value
        if (cur.mineFloor.floor >= 5) return
        val nextF = cur.mineFloor.floor + 1
        audioEngine.playSfx(FarmSfx.UI_TAP)
        _state.update {
            it.copy(
                mineFloor = physics.generateMineFloor(nextF),
                statusBanner = "Turun ke Gua Tambang Lantai $nextF!"
            )
        }
    }

    fun resetMineToFloorOne() {
        audioEngine.playSfx(FarmSfx.UI_TAP)
        _state.update {
            it.copy(
                mineFloor = physics.generateMineFloor(1),
                statusBanner = "Kembali ke Lantai 1 Gua Tambang"
            )
        }
    }

    fun upgradeTool(toolKey: String) {
        val cur = _state.value
        val curLv = (cur.toolLevels[toolKey] ?: 1).coerceIn(1, 4)
        val cost = GameCatalog.toolUpgradeCost(curLv) ?: return
        val ownedOre = cur.inventory[cost.oreId] ?: 0
        val oreName = GameCatalog.items[cost.oreId]?.name ?: cost.oreId
        if (cur.gold < cost.goldCost || ownedOre < cost.oreQty) {
            _state.update { it.copy(statusBanner = "Butuh ${cost.goldCost}G & ${cost.oreQty}x $oreName!") }
            return
        }
        val nextInv = cur.inventory.toMutableMap()
        val remOre = ownedOre - cost.oreQty
        if (remOre <= 0) nextInv.remove(cost.oreId) else nextInv[cost.oreId] = remOre
        audioEngine.playSfx(FarmSfx.FESTIVAL)
        _state.update {
            it.copy(
                gold = it.gold - cost.goldCost,
                inventory = nextInv,
                toolLevels = it.toolLevels + (toolKey to cost.nextLevel),
                statusBanner = "Alat berhasil di-upgrade ke ${cost.tierName} (Lv ${cost.nextLevel})!"
            )
        }
        scheduleCloudSave()
    }

    fun craftSprinkler(level: Int) {
        val cur = _state.value
        val itemId = if (level >= 2) "sprinkler_gold" else "sprinkler_basic"
        val goldCost = if (level >= 2) 280 else 120
        val woodNeed = if (level >= 2) 6 else 4
        val oreId = if (level >= 2) "gold_ore" else "copper_ore"
        val oreNeed = if (level >= 2) 2 else 3
        val ownedWood = cur.inventory["wood"] ?: 0
        val ownedOre = cur.inventory[oreId] ?: 0
        val oreName = GameCatalog.items[oreId]?.name ?: oreId
        if (cur.gold < goldCost || ownedWood < woodNeed || ownedOre < oreNeed) {
            _state.update { it.copy(statusBanner = "Butuh ${goldCost}G, ${woodNeed}x Kayu & ${oreNeed}x $oreName!") }
            return
        }
        val nextInv = cur.inventory.toMutableMap()
        val remW = ownedWood - woodNeed; if (remW <= 0) nextInv.remove("wood") else nextInv["wood"] = remW
        val remO = ownedOre - oreNeed; if (remO <= 0) nextInv.remove(oreId) else nextInv[oreId] = remO
        nextInv[itemId] = (nextInv[itemId] ?: 0) + 1
        audioEngine.playSfx(FarmSfx.HARVEST)
        val itemName = GameCatalog.items[itemId]?.name ?: "Sprinkler"
        _state.update {
            it.copy(
                gold = it.gold - goldCost,
                inventory = nextInv,
                statusBanner = "Berhasil merakit 1x $itemName! Pasang di ladang dari HUD atau Tas."
            )
        }
        scheduleCloudSave()
    }

    fun placeSprinklerOnTargetPlot(preferGold: Boolean? = null) {
        val cur = _state.value
        val goldQty = cur.inventory["sprinkler_gold"] ?: 0
        val basicQty = cur.inventory["sprinkler_basic"] ?: 0
        val chosenTier = when {
            preferGold == true && goldQty > 0 -> 2
            preferGold == false && basicQty > 0 -> 1
            goldQty > 0 -> 2
            basicQty > 0 -> 1
            else -> 0
        }
        val (tx, ty) = physics.getFacingTilePoint(cur)
        val coord = WorldConfig.findPlotAt(tx, ty) ?: WorldConfig.findPlotAt(cur.player.x, cur.player.y)
        if (coord == null) {
            _state.update { it.copy(statusBanner = "Berdiri di atas petak kebun untuk memasang Sprinkler!") }
            return
        }
        val idx = cur.plots.indexOfFirst { it.col == coord.first && it.row == coord.second }
        if (idx == -1) return
        val plot = cur.plots[idx]

        // If plot already has a sprinkler and player has no higher tier to replace it, pick it up back into inventory
        if (plot.sprinklerLevel > 0 && (chosenTier == 0 || chosenTier <= plot.sprinklerLevel)) {
            val returnId = if (plot.sprinklerLevel >= 2) "sprinkler_gold" else "sprinkler_basic"
            val nextInv = cur.inventory + (returnId to ((cur.inventory[returnId] ?: 0) + 1))
            val nextPlots = cur.plots.toMutableList()
            nextPlots[idx] = plot.copy(sprinklerLevel = 0)
            audioEngine.playSfx(FarmSfx.UI_TAP)
            _state.update {
                it.copy(
                    inventory = nextInv,
                    plots = nextPlots,
                    activeOverlay = ActiveOverlay.NONE,
                    statusBanner = "Sprinkler dilepas kembali ke Tas."
                )
            }
            scheduleCloudSave()
            return
        }

        if (chosenTier == 0) {
            _state.update { it.copy(statusBanner = "Belum punya Sprinkler! Beli di Pak Bima atau rakit di Pandai Besi.") }
            return
        }
        if (plot.cropId.isNotEmpty()) {
            _state.update { it.copy(statusBanner = "Petak ini berisi tanaman! Pasang Sprinkler di petak kosong.") }
            return
        }

        val useId = if (chosenTier >= 2) "sprinkler_gold" else "sprinkler_basic"
        val nextInv = cur.inventory.toMutableMap()
        val rem = (nextInv[useId] ?: 0) - 1
        if (rem <= 0) nextInv.remove(useId) else nextInv[useId] = rem
        if (plot.sprinklerLevel > 0) {
            val oldId = if (plot.sprinklerLevel >= 2) "sprinkler_gold" else "sprinkler_basic"
            nextInv[oldId] = (nextInv[oldId] ?: 0) + 1
        }
        val nextPlots = cur.plots.toMutableList()
        nextPlots[idx] = plot.copy(tilled = true, hasWeed = false, sprinklerLevel = chosenTier, bounceScale = 1.15f)
        audioEngine.playSfx(FarmSfx.WATER)
        val (pcx, pcy) = WorldConfig.plotCenter(plot.col, plot.row)
        _state.update {
            it.copy(
                inventory = nextInv,
                plots = nextPlots,
                activeOverlay = ActiveOverlay.NONE,
                floatingTexts = it.floatingTexts + FloatingText(
                    if (chosenTier >= 2) "Sprinkler Emas 3x3 Terpasang!" else "Sprinkler Lv1 Terpasang!",
                    pcx, pcy - 28f, Color(0xFF8BE8FF)
                ),
                statusBanner = if (chosenTier >= 2) "Sprinkler Emas aktif menyiram area 3x3!" else "Sprinkler Lv1 aktif menyiram 4 petak!"
            )
        }
        scheduleCloudSave()
    }

    fun completeDailyQuest(quest: DailyQuestDef) {
        val cur = _state.value
        if (quest.id in cur.completedQuestIds) return
        val owned = cur.inventory[quest.requiredItemId] ?: 0
        if (owned < quest.requiredQty) {
            val reqName = GameCatalog.items[quest.requiredItemId]?.name ?: quest.requiredItemId
            _state.update { it.copy(statusBanner = "Butuh ${quest.requiredQty}x $reqName untuk menyelesaikan misi!") }
            return
        }
        val nextInv = cur.inventory.toMutableMap()
        val rem = owned - quest.requiredQty
        if (rem <= 0) nextInv.remove(quest.requiredItemId) else nextInv[quest.requiredItemId] = rem
        nextInv[quest.rewardItemId] = (nextInv[quest.rewardItemId] ?: 0) + quest.rewardItemQty
        val nextHearts = ((cur.npcHearts[quest.npcId] ?: 0) + 3).coerceAtMost(50)
        audioEngine.playSfx(FarmSfx.COIN)
        _state.update {
            it.copy(
                gold = (it.gold + quest.rewardGold).coerceAtMost(9999999),
                totalEarned = it.totalEarned + quest.rewardGold,
                todayEarned = it.todayEarned + quest.rewardGold,
                inventory = nextInv,
                npcHearts = it.npcHearts + (quest.npcId to nextHearts),
                completedQuestIds = (it.completedQuestIds + quest.id).takeLast(60),
                statusBanner = "Misi ${quest.npcName} selesai! +${quest.rewardGold}G & +3 Hati ♥"
            )
        }
        scheduleCloudSave()
    }

    fun participateInFestival(submittedItemId: String?) {
        val cur = _state.value
        if (!GameCatalog.isFestivalDay(cur.day)) {
            _state.update { it.copy(statusBanner = "Festival diadakan setiap kelipatan Hari ke-5!") }
            return
        }
        if (cur.lastFestivalDayAttended == cur.day) {
            _state.update { it.copy(statusBanner = "Kamu sudah mengikuti festival hari ini!") }
            return
        }
        val fest = GameCatalog.festivalForSeason(cur.season)
        val nextInv = cur.inventory.toMutableMap()
        if (fest.requiredCategory != null) {
            if (submittedItemId.isNullOrBlank() || (nextInv[submittedItemId] ?: 0) <= 0) {
                _state.update { it.copy(statusBanner = "Pilih 1 item ${fest.requiredCategory.label} dari tas untuk ikut lomba!") }
                return
            }
            val rem = (nextInv[submittedItemId] ?: 0) - 1
            if (rem <= 0) nextInv.remove(submittedItemId) else nextInv[submittedItemId] = rem
        }
        nextInv[fest.prizeItemId] = (nextInv[fest.prizeItemId] ?: 0) + fest.prizeItemQty
        val boostedHearts = cur.npcs.associate { npc ->
            npc.id to ((cur.npcHearts[npc.id] ?: 0) + 2).coerceAtMost(50)
        }
        audioEngine.playSfx(FarmSfx.FESTIVAL)
        _state.update {
            it.copy(
                gold = (it.gold + fest.prizeGold).coerceAtMost(9999999),
                totalEarned = it.totalEarned + fest.prizeGold,
                todayEarned = it.todayEarned + fest.prizeGold,
                energy = it.maxEnergy,
                inventory = nextInv,
                npcHearts = it.npcHearts + boostedHearts,
                festivalWins = it.festivalWins + 1,
                lastFestivalDayAttended = it.day,
                statusBanner = "Selamat! Juara ${fest.title}! +${fest.prizeGold}G & semua warga bahagia!"
            )
        }
        scheduleCloudSave()
    }

    fun proposeToNpc(npc: NpcState) {
        val cur = _state.value
        if (cur.spouseNpcId.isNotBlank()) {
            _state.update { it.copy(statusBanner = "Kamu sudah menikah!") }
            return
        }
        if (cur.houseLevel < 2) {
            _state.update { it.copy(statusBanner = "Perluas rumah ke Lv 2 terlebih dahulu sebelum melamar!") }
            return
        }
        val hearts = cur.npcHearts[npc.id] ?: 0
        if (hearts < 40) {
            _state.update { it.copy(statusBanner = "Tingkatkan kedekatan dengan ${npc.name} hingga 8 Hati dulu!") }
            return
        }
        val feathers = cur.inventory["blue_feather"] ?: 0
        if (feathers <= 0) {
            _state.update { it.copy(statusBanner = "Beli Bulu Biru di Toko Pak Bima untuk melamar!") }
            return
        }
        val nextInv = if (feathers <= 1) cur.inventory - "blue_feather" else cur.inventory + ("blue_feather" to (feathers - 1))
        audioEngine.playSfx(FarmSfx.FESTIVAL)
        _state.update {
            val activeD = it.activeDialog
            it.copy(
                inventory = nextInv,
                spouseNpcId = npc.id,
                npcHearts = it.npcHearts + (npc.id to 50),
                activeDialog = activeD?.copy(
                    message = "Ya!! Aku mau menikah denganmu, ${it.appearance.farmerName}! Mari kita bangun Lembah Panen bersama selamanya! ♥💍",
                    hearts = 50,
                    expression = NpcExpression.LOVE
                ),
                statusBanner = "Selamat Menikah dengan ${npc.name}! ♥ Setiap pagi akan ada sarapan spesial!"
            )
        }
        scheduleCloudSave()
    }

    // ==================== ONLINE CO-OP FRIEND FARM VISITS ====================

    fun openFriendFarm(friend: VillageBoardDoc) {
        audioEngine.playSfx(FarmSfx.UI_TAP)
        _state.update {
            it.copy(visitingFriend = friend, activeOverlay = ActiveOverlay.FRIEND_FARM)
        }
    }

    fun helpWaterFriendFarm() {
        val friend = _state.value.visitingFriend ?: return
        val repo = repository ?: return
        if (isOfflineMode || friend.userId == currentUserId) {
            _state.update { it.copy(statusBanner = "Masuk online & kunjungi kebun pemain lain untuk membantu menyiram!") }
            return
        }
        viewModelScope.launch {
            val res = repo.sendFriendFarmVisit(
                hostUid = friend.userId,
                visitorName = _state.value.appearance.farmerName,
                actionType = "WATER_HELP"
            )
            res.onSuccess {
                audioEngine.playSfx(FarmSfx.WATER)
                _state.update {
                    it.copy(
                        gold = it.gold + 35,
                        totalEarned = it.totalEarned + 35,
                        todayEarned = it.todayEarned + 35,
                        statusBanner = "Berhasil menyiram kebun ${friend.farmerName}! Bonus persahabatan +35 G 💧"
                    )
                }
                scheduleCloudSave()
            }.onFailure {
                _state.update { it.copy(statusBanner = "Gagal mengirim bantuan siram. Coba lagi.") }
            }
        }
    }

    fun sendGiftToFriendFarm(itemId: String) {
        val friend = _state.value.visitingFriend ?: return
        val repo = repository ?: return
        val owned = _state.value.inventory[itemId] ?: 0
        if (isOfflineMode || friend.userId == currentUserId || owned <= 0) return
        val itemName = GameCatalog.items[itemId]?.name ?: itemId
        viewModelScope.launch {
            val res = repo.sendFriendFarmVisit(
                hostUid = friend.userId,
                visitorName = _state.value.appearance.farmerName,
                actionType = "GIFT",
                giftItemId = itemId,
                giftQty = 1
            )
            res.onSuccess {
                audioEngine.playSfx(FarmSfx.HEART)
                _state.update { cur ->
                    val qty = cur.inventory[itemId] ?: 0
                    val nextInv = if (qty <= 1) cur.inventory - itemId else cur.inventory + (itemId to (qty - 1))
                    cur.copy(
                        inventory = nextInv,
                        gold = cur.gold + 25,
                        totalEarned = cur.totalEarned + 25,
                        todayEarned = cur.todayEarned + 25,
                        statusBanner = "Mengirim 1x $itemName ke ${friend.farmerName}! (+25 G persahabatan)"
                    )
                }
                scheduleCloudSave()
            }.onFailure {
                _state.update { it.copy(statusBanner = "Gagal mengirim hadiah ke teman.") }
            }
        }
    }

    fun claimIncomingVisit(visit: FarmVisitDoc) {
        val repo = repository ?: return
        val uid = currentUserId ?: return
        viewModelScope.launch {
            val res = repo.markVisitClaimed(uid, visit.id)
            res.onSuccess {
                if (visit.actionType == "WATER_HELP") {
                    audioEngine.playSfx(FarmSfx.WATER)
                    _state.update { cur ->
                        cur.copy(
                            plots = cur.plots.map { p -> if (p.tilled) p.copy(moisture = 1f) else p },
                            statusBanner = "${visit.visitorName} membantu menyiram seluruh kebunmu! 💧"
                        )
                    }
                } else {
                    audioEngine.playSfx(FarmSfx.HARVEST)
                    val itemId = visit.giftItemId
                    val qty = visit.giftQty.toInt().coerceAtLeast(1)
                    val itemName = GameCatalog.items[itemId]?.name ?: itemId
                    _state.update { cur ->
                        val nextInv = if (itemId.isNotBlank() && GameCatalog.items.containsKey(itemId)) {
                            cur.inventory + (itemId to ((cur.inventory[itemId] ?: 0) + qty))
                        } else cur.inventory
                        cur.copy(
                            inventory = nextInv,
                            statusBanner = "Menerima hadiah ${qty}x $itemName dari ${visit.visitorName}! 🎁"
                        )
                    }
                }
                scheduleCloudSave()
            }
        }
    }

    fun scheduleCloudSave() {
        saveDebounceJob?.cancel()
        saveDebounceJob = viewModelScope.launch {
            delay(1800L)
            saveNowToCloud()
        }
    }

    fun saveNowToCloud() {
        viewModelScope.launch {
            val snapshot = _state.value
            if (!snapshot.loaded || !snapshot.characterCreated) return@launch
            _state.update { it.copy(cloudSyncStatus = CloudSyncStatus.SAVING) }

            // Always persist locally so both Offline Mode and offline-resilient Online Mode never lose data
            val localOk = localStore.save(snapshot)

            if (isOfflineMode || repository == null || currentUserId == null) {
                _state.update {
                    it.copy(
                        cloudSyncStatus = if (localOk) CloudSyncStatus.SAVED else CloudSyncStatus.ERROR,
                        statusBanner = if (localOk) "Progres tersimpan di perangkat (Offline)" else "Gagal menyimpan lokal"
                    )
                }
                return@launch
            }

            val result = repository.saveFarmToCloud(currentUserId, snapshot)
            result.onSuccess {
                _state.update { it.copy(cloudSyncStatus = CloudSyncStatus.SAVED) }
            }.onFailure {
                _state.update {
                    it.copy(
                        cloudSyncStatus = CloudSyncStatus.ERROR,
                        statusBanner = if (localOk) "Tersimpan lokal; sinkron cloud tertunda." else "Gagal menyimpan."
                    )
                }
            }
        }
    }

    private companion object {
        const val TAG = "GameViewModel"
    }
}
