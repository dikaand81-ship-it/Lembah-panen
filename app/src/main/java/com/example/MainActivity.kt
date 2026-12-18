package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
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
                GameViewModel(
                    repository = repo,
                    localStore = localStore,
                    currentUserId = currentUserId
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
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                CircularProgressIndicator(color = MeadowGreen)
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = if (isOfflineMode) "Memuat kebun lokal…" else "Memuat kebun dari cloud…",
                    style = MaterialTheme.typography.titleMedium,
                    color = InkBrown
                )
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

    Box(modifier = Modifier.fillMaxSize()) {
        GameCanvasView(
            state = state,
            onOrbitCamera = { dYaw, dPitch -> viewModel.orbitCamera(dYaw, dPitch) },
            onZoomCamera = { factor -> viewModel.zoomCamera(factor) }
        )

        if (state.activeOverlay == ActiveOverlay.NONE) {
            GameHud(
                state = state,
                isOfflineMode = isOfflineMode,
                incomingVisitsCount = incomingVisits.size,
                onJoystickMove = { dx, dy -> viewModel.updateJoystick(dx, dy) },
                onPrimaryAction = { viewModel.onPrimaryAction() },
                onSelectTool = { viewModel.selectTool(it) },
                onSelectSeed = { viewModel.selectSeed(it) },
                onOpenOverlay = { viewModel.openOverlay(it) },
                onSleepNextDay = { viewModel.sleepNextDay() },
                onSaveCloud = { viewModel.saveNowToCloud() },
                onToggleAudio = { viewModel.toggleAudioMute() },
                onOrbitCamera = { dYaw, dPitch -> viewModel.orbitCamera(dYaw, dPitch) },
                onToggleCameraAngle = { viewModel.toggleCameraPitchPreset() },
                onZoomCamera = { factor -> viewModel.zoomCamera(factor) },
                onToggleSprinkler = { viewModel.placeSprinklerOnTargetPlot() },
                onDismissBanner = { viewModel.clearBanner() }
            )
        }

        when (state.activeOverlay) {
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
            ActiveOverlay.HOUSE_INTERIOR -> HouseInteriorOverlay(
                state = state,
                onSleep = { viewModel.sleepNextDay() },
                onOpenKitchen = { viewModel.openOverlay(ActiveOverlay.KITCHEN) },
                onOpenWardrobe = { viewModel.openOverlay(ActiveOverlay.WARDROBE) },
                onBuyFurniture = { viewModel.buyFurniture(it) },
                onUpgradeHouse = { viewModel.upgradeHouse() },
                onClose = { viewModel.closeOverlay() }
            )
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
                onOpenWardrobe = { viewModel.openOverlay(ActiveOverlay.WARDROBE) },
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
            ActiveOverlay.WORLD_MAP -> WorldMapOverlay(
                state = state,
                onClose = { viewModel.closeOverlay() }
            )
            ActiveOverlay.GUIDE -> FarmGuideOverlay(
                onClose = { viewModel.closeOverlay() }
            )
            ActiveOverlay.NONE -> Unit
        }
    }
}
