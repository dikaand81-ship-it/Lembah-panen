package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Agriculture
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Landscape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlin.math.hypot
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.*
import com.example.ui.*
import com.example.ui.theme.CreamParchment
import com.example.ui.theme.InkBrown
import com.example.ui.theme.LembahPanenTheme
import com.example.ui.theme.MeadowGreen
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent before any UI or Firebase calls
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            LembahPanenTheme {
                LembahPanenApp()
            }
        }
    }
}

@Composable
private fun LembahPanenApp() {
    val context = LocalContext.current
    val firebaseAvailable = remember(context) { FirebaseApp.getApps(context).isNotEmpty() }
    val currentUser by if (firebaseAvailable) {
        val auth = Firebase.auth
        auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    } else {
        remember { mutableStateOf(null) }
    }
    val user = currentUser

    var playOffline by rememberSaveable { mutableStateOf(false) }
    val hasOfflineSave = remember(playOffline, user) { LocalFarmSaveStore(context).hasOfflineSave() }

    when {
        user != null -> {
            // Online authenticated session (Firestore Cloud Save + Village Board + Gemini NPC Chat)
            key(user.uid) {
                FarmGameHost(
                    sessionKey = user.uid,
                    currentUserId = user.uid,
                    isOfflineMode = false,
                    onExitOffline = {}
                )
            }
        }
        playOffline -> {
            // Purely local Offline session (zero Firestore calls or listeners!)
            key("offline_local") {
                FarmGameHost(
                    sessionKey = "offline_local",
                    currentUserId = null,
                    isOfflineMode = true,
                    onExitOffline = { playOffline = false }
                )
            }
        }
        else -> {
            AuthScreen(
                hasOfflineSave = hasOfflineSave,
                onAuthSuccess = { playOffline = false },
                onPlayOffline = { playOffline = true }
            )
        }
    }
}

@Composable
private fun FarmGameHost(
    sessionKey: String,
    currentUserId: String?,
    isOfflineMode: Boolean,
    onExitOffline: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: GameViewModel = viewModel(
        key = sessionKey,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val localStore = LocalFarmSaveStore(app)
                val repo = if (!isOfflineMode && currentUserId != null) {
                    val databaseId = app.getString(R.string.firestore_database_id)
                    val db = FirebaseFirestore.getInstance(databaseId)
                    FarmSaveRepository(db)
                } else {
                    null
                }
                val defaultQuality = DevicePerformance.detectDefaultGraphicsQuality(app)
                GameViewModel(
                    repository = repo,
                    localStore = localStore,
                    currentUserId = currentUserId,
                    defaultGraphicsQuality = defaultQuality
                )
            }
        }
    )

    val state by viewModel.state.collectAsStateWithLifecycle()
    val boardState by viewModel.villageBoardState.collectAsStateWithLifecycle()
    val incomingVisits by viewModel.incomingVisitsState.collectAsStateWithLifecycle()

    // Pause procedural BGM/SFX cleanly when app goes to background
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> viewModel.pauseAudio()
                Lifecycle.Event.ON_RESUME -> viewModel.resumeAudio()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    if (!state.loaded) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(CreamParchment),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                color = CreamParchment,
                shape = RoundedCornerShape(20.dp),
                shadowElevation = 8.dp,
                modifier = Modifier.padding(24.dp)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 28.dp, vertical = 22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CircularProgressIndicator(color = MeadowGreen)
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = if (isOfflineMode) "Membuka gerbang kebun…" else "Memuat kebun lembah…",
                        style = MaterialTheme.typography.titleMedium,
                        color = InkBrown
                    )
                }
            }
        }
        return
    }

    if (!state.characterCreated) {
        CharacterCreatorScreen(
            initialAppearance = state.appearance,
            isEditingExisting = false,
            onConfirm = { viewModel.completeCharacterCreation(it) }
        )
        return
    }

    // Smooth Harvest Moon-style doorway iris transition for House Room, Barn, and Mine Cave!
    var renderedOverlay by remember { mutableStateOf(state.activeOverlay) }
    var prevInterior by remember { mutableStateOf(state.currentInterior) }
    var doorTransitionLabel by remember { mutableStateOf("Memasuki Rumah Petani…") }
    var doorTransitionIcon by remember { mutableStateOf(Icons.Rounded.Home) }
    val doorCurtain = remember { Animatable(0f) }

    LaunchedEffect(state.currentInterior) {
        if (state.currentInterior != prevInterior) {
            val entering = state.currentInterior != InteriorRoomType.NONE
            val targetRoom = if (entering) state.currentInterior else prevInterior
            doorTransitionIcon = when (targetRoom) {
                InteriorRoomType.RED_BARN, InteriorRoomType.CHICKEN_COOP -> Icons.Rounded.Agriculture
                else -> Icons.Rounded.Home
            }
            doorTransitionLabel = if (entering) {
                "Masuk ke ${targetRoom.displayTitle}…"
            } else {
                "Keluar ke Lembah Panen…"
            }
            prevInterior = state.currentInterior
            doorCurtain.snapTo(0.95f)
            doorCurtain.animateTo(0f, animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing))
        }
    }

    LaunchedEffect(state.activeOverlay) {
        val target = state.activeOverlay
        val enteringBarn = target == ActiveOverlay.BARN_INTERIOR && renderedOverlay == ActiveOverlay.NONE
        val exitingBarn = renderedOverlay == ActiveOverlay.BARN_INTERIOR && target == ActiveOverlay.NONE
        val enteringMine = target == ActiveOverlay.MINE && renderedOverlay == ActiveOverlay.NONE
        val exitingMine = renderedOverlay == ActiveOverlay.MINE && target == ActiveOverlay.NONE
        when {
            enteringBarn || exitingBarn -> {
                doorTransitionIcon = Icons.Rounded.Agriculture
                doorTransitionLabel = if (enteringBarn) "Masuk ke Kandang Ternak…" else "Keluar ke Padang Ternak…"
                doorCurtain.animateTo(1f, animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing))
                renderedOverlay = target
                doorCurtain.animateTo(0f, animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing))
            }
            enteringMine || exitingMine -> {
                doorTransitionIcon = Icons.Rounded.Landscape
                doorTransitionLabel = if (enteringMine) "Memasuki Gua Tambang…" else "Kembali ke Lereng Lembah…"
                doorCurtain.animateTo(1f, animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing))
                renderedOverlay = target
                doorCurtain.animateTo(0f, animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing))
            }
            else -> {
                renderedOverlay = target
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        GameCanvasView(
            state = state,
            onOrbitCamera = { dYaw, dPitch -> viewModel.orbitCamera(dYaw, dPitch) },
            onZoomCamera = { factor -> viewModel.zoomCamera(factor) }
        )

        if (renderedOverlay == ActiveOverlay.NONE && doorCurtain.value < 0.7f) {
            GameHud(
                state = state,
                isOfflineMode = isOfflineMode,
                incomingVisitsCount = incomingVisits.size,
                onJoystickMove = { dx, dy -> viewModel.updateJoystick(dx, dy) },
                onPrimaryAction = { viewModel.onPrimaryAction() },
                onSelectTool = { viewModel.selectTool(it) },
                onSelectSeed = { viewModel.selectSeed(it) },
                onOpenOverlay = { viewModel.openOverlay(it) },
                onToggleSprinkler = { viewModel.placeSprinklerOnTargetPlot() },
                onJump = { viewModel.triggerJump() },
                onToggleSprint = { viewModel.toggleSprint() },
                onDismissBanner = { viewModel.clearBanner() }
            )
        }

        when (renderedOverlay) {
            ActiveOverlay.BAG -> BagOverlay(
                state = state,
                onEat = { viewModel.eatItem(it) },
                onSelectSeed = { viewModel.selectSeed(it) },
                onPlaceSprinkler = { isGold -> viewModel.placeSprinklerOnTargetPlot(preferGold = isGold) },
                onClose = { viewModel.closeOverlay() }
            )
            ActiveOverlay.SHOP -> ShopOverlay(
                state = state,
                onBuyItem = { id, qty -> viewModel.buyItem(id, qty) },
                onBuyAnimal = { type, name -> viewModel.buyAnimal(type, name) },
                onSellItem = { id, qty -> viewModel.sellItem(id, qty) },
                onClose = { viewModel.closeOverlay() }
            )
            ActiveOverlay.KITCHEN -> KitchenOverlay(
                state = state,
                onCook = { viewModel.cookRecipe(it) },
                onClose = { viewModel.closeOverlay() }
            )
            ActiveOverlay.WARDROBE -> CharacterCreatorScreen(
                initialAppearance = state.appearance,
                isEditingExisting = true,
                onDismiss = { viewModel.closeOverlay() },
                onConfirm = { viewModel.updateAppearanceInGame(it) }
            )
            ActiveOverlay.HOUSE_INTERIOR -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val s = 1f - doorCurtain.value * 0.05f
                        scaleX = s
                        scaleY = s
                        alpha = (1f - doorCurtain.value * 0.35f).coerceIn(0f, 1f)
                    }
            ) {
                HouseInteriorOverlay(
                    state = state,
                    onSleep = { viewModel.sleepNextDay() },
                    onOpenKitchen = { viewModel.openOverlay(ActiveOverlay.KITCHEN) },
                    onOpenWardrobe = { viewModel.openOverlay(ActiveOverlay.WARDROBE) },
                    onBuyFurniture = { viewModel.buyFurniture(it) },
                    onUpgradeHouse = { viewModel.upgradeHouse() },
                    onClose = { viewModel.closeOverlay() }
                )
            }
            ActiveOverlay.BARN_INTERIOR -> BarnInteriorOverlay(
                state = state,
                onCareAll = { viewModel.careAllAnimalsInBarn() },
                onUpgradeBarn = { viewModel.upgradeBarn() },
                onClose = { viewModel.closeOverlay() }
            )
            ActiveOverlay.MINE -> MineAndBlacksmithOverlay(
                state = state,
                onHitCell = { viewModel.hitMineCell(it) },
                onDescend = { viewModel.descendMineFloor() },
                onResetFloor = { viewModel.resetMineToFloorOne() },
                onUpgradeTool = { viewModel.upgradeTool(it) },
                onCraftSprinkler = { viewModel.craftSprinkler(it) },
                onClose = { viewModel.closeOverlay() }
            )
            ActiveOverlay.QUESTS_FESTIVAL -> QuestsAndFestivalOverlay(
                state = state,
                onCompleteQuest = { viewModel.completeDailyQuest(it) },
                onJoinFestival = { viewModel.participateInFestival(it) },
                onClose = { viewModel.closeOverlay() }
            )
            ActiveOverlay.FRIEND_FARM -> FriendFarmVisitOverlay(
                state = state,
                currentUserId = currentUserId,
                isOfflineMode = isOfflineMode,
                onWaterFriend = { viewModel.helpWaterFriendFarm() },
                onSendGift = { viewModel.sendGiftToFriendFarm(it) },
                onClose = { viewModel.openOverlay(ActiveOverlay.VILLAGE_BOARD) }
            )
            ActiveOverlay.DIALOG -> {
                val dialog = state.activeDialog
                if (dialog != null) {
                    NpcDialogOverlay(
                        dialog = dialog,
                        isOfflineMode = isOfflineMode,
                        inventory = state.inventory,
                        spouseNpcId = state.spouseNpcId,
                        houseLevel = state.houseLevel,
                        onAskGemini = { q -> viewModel.askCurrentNpcWithGemini(q) },
                        onGift = { viewModel.giftItemToCurrentNpc(it) },
                        onPropose = { viewModel.proposeToNpc(dialog.npc) },
                        onOpenShop = { viewModel.openNpcShop(dialog.npc) },
                        onClose = { viewModel.closeOverlay() }
                    )
                }
            }
            ActiveOverlay.VILLAGE_BOARD -> VillageBoardOverlay(
                state = state,
                currentUserId = currentUserId,
                isOfflineMode = isOfflineMode,
                boardState = boardState,
                incomingVisits = incomingVisits,
                onSaveNow = { viewModel.saveNowToCloud() },
                onClaimVisit = { viewModel.claimIncomingVisit(it) },
                onVisitFriend = { viewModel.openFriendFarm(it) },
                onUpgradeToOnline = {
                    viewModel.saveNowToCloud()
                    onGoogleSignInClicked(
                        context = context,
                        credentialManager = credentialManager,
                        onAuthSuccess = { /* AuthStateFlow transitions automatically to Online mode & imports local save */ },
                        onAuthError = { /* Handled cleanly */ },
                        scope = scope
                    )
                },
                onSignOutOrExit = {
                    if (isOfflineMode) {
                        viewModel.saveNowToCloud()
                        onExitOffline()
                    } else {
                        signOutGoogle(credentialManager, scope)
                    }
                },
                onClose = { viewModel.closeOverlay() }
            )
            ActiveOverlay.MENU -> MenuOverlay(
                state = state,
                isOfflineMode = isOfflineMode,
                incomingVisitsCount = incomingVisits.size,
                onToggleCamera = { viewModel.toggleFirstPersonMode() },
                onToggleAudio = { viewModel.toggleAudioMute() },
                onCycleGraphicsQuality = { viewModel.cycleGraphicsQuality() },
                onSaveNow = { viewModel.saveNowToCloud() },
                onSleepNextDay = { viewModel.sleepNextDay() },
                onOpenOverlay = { viewModel.openOverlay(it) },
                onSignOutOrExit = {
                    if (isOfflineMode) {
                        viewModel.saveNowToCloud()
                        onExitOffline()
                    } else {
                        signOutGoogle(credentialManager, scope)
                    }
                },
                onClose = { viewModel.closeOverlay() }
            )
            ActiveOverlay.WORLD_MAP -> WorldMapOverlay(
                state = state,
                onFastTravel = { tx, ty, label -> viewModel.fastTravelTo(tx, ty, label) },
                onClose = { viewModel.closeOverlay() }
            )
            ActiveOverlay.GUIDE -> FarmGuideOverlay(
                onClose = { viewModel.closeOverlay() }
            )
            ActiveOverlay.DAILY_SUMMARY -> {
                val report = state.dailySummary
                if (report != null) {
                    DailySummaryOverlay(
                        report = report,
                        onClose = { viewModel.closeOverlay() }
                    )
                }
            }
            ActiveOverlay.TV_FORECAST -> TvForecastOverlay(
                state = state,
                onClose = { viewModel.closeOverlay() }
            )
            ActiveOverlay.ARTISAN_MAKER -> ArtisanMakerOverlay(
                state = state,
                onCraft = { viewModel.craftArtisanItem(it) },
                onClose = { viewModel.closeOverlay() }
            )
            ActiveOverlay.TROPHIES -> TrophiesOverlay(
                state = state,
                onClaimTrophy = { viewModel.claimTrophy(it) },
                onClose = { viewModel.closeOverlay() }
            )
            ActiveOverlay.NONE -> Unit
        }

        if (doorCurtain.value > 0.01f) {
            val curtain = doorCurtain.value
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val maxR = hypot(size.width, size.height) * 0.56f
                    val holeR = maxR * (1f - curtain).coerceIn(0f, 1f)
                    val irisPath = Path().apply {
                        fillType = PathFillType.EvenOdd
                        addRect(Rect(0f, 0f, size.width, size.height))
                        if (holeR > 1f) {
                            addOval(
                                Rect(
                                    size.width * 0.5f - holeR,
                                    size.height * 0.5f - holeR,
                                    size.width * 0.5f + holeR,
                                    size.height * 0.5f + holeR
                                )
                            )
                        }
                    }
                    drawPath(irisPath, Color(0xFF1F140D).copy(alpha = (0.78f + curtain * 0.22f).coerceIn(0f, 1f)))
                }
                if (curtain > 0.55f) {
                    val emblemAlpha = ((curtain - 0.55f) / 0.45f).coerceIn(0f, 1f)
                    Surface(
                        color = Color(0xFF4B2F1B).copy(alpha = 0.94f * emblemAlpha),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .padding(16.dp)
                            .graphicsLayer { alpha = emblemAlpha }
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 24.dp, vertical = 14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = doorTransitionIcon,
                                contentDescription = null,
                                tint = Color(0xFFFFE082),
                                modifier = Modifier.size(34.dp)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = doorTransitionLabel,
                                style = MaterialTheme.typography.titleMedium,
                                color = Color(0xFFFFF5E1)
                            )
                        }
                    }
                }
            }
        }
    }
}
