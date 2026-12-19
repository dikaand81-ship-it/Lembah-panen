package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.*
import com.example.engine.WorldConfig
import com.example.ui.theme.*
import kotlin.math.hypot

@Composable
fun GameHud(
    state: GameWorldUiState,
    isOfflineMode: Boolean,
    incomingVisitsCount: Int = 0,
    onJoystickMove: (Float, Float) -> Unit,
    onPrimaryAction: () -> Unit,
    onSelectTool: (ToolType) -> Unit,
    onSelectSeed: (String) -> Unit,
    onOpenOverlay: (ActiveOverlay) -> Unit,
    onToggleSprinkler: () -> Unit = {},
    onJump: () -> Unit = {},
    onToggleSprint: () -> Unit = {},
    onDismissBanner: () -> Unit
) {
    // Auto-dismiss transient toast banner
    LaunchedEffect(state.statusBanner) {
        if (state.statusBanner != null) {
            kotlinx.coroutines.delay(2600L)
            onDismissBanner()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        // Subtle First-Person center aiming reticle
        if (state.isFirstPerson) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(12.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .border(1.5.dp, Color(0x991C120B), CircleShape)
                )
                Box(
                    modifier = Modifier
                        .size(4.5.dp)
                        .clip(CircleShape)
                        .background(CreamParchment.copy(alpha = 0.92f))
                )
            }
        }

        // TOP-LEFT: Compact Harvest Moon Status Bar & Weather Badges
        Column(
            modifier = Modifier.align(Alignment.TopStart),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(
                color = CreamParchment.copy(alpha = 0.93f),
                shape = RoundedCornerShape(16.dp),
                shadowElevation = 6.dp,
                modifier = Modifier.border(2.dp, WarmTimber, RoundedCornerShape(16.dp))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Weather icon + Day/Clock
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = weatherIcon(state.weather),
                            contentDescription = state.weather.label,
                            tint = weatherIconColor(state.weather),
                            modifier = Modifier.size(22.dp)
                        )
                        Column {
                            Text(
                                text = "Hari ${state.day} • ${state.season.label}",
                                style = MaterialTheme.typography.labelLarge,
                                color = InkBrown
                            )
                            val hh = (state.minuteOfDay / 60).toString().padStart(2, '0')
                            val mm = (state.minuteOfDay % 60).toString().padStart(2, '0')
                            val modeTag = if (isOfflineMode) " • Offline" else ""
                            Text(
                                text = "$hh:$mm • ${state.weather.label}$modeTag",
                                style = MaterialTheme.typography.labelSmall,
                                color = MutedInk
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .width(1.5.dp)
                            .height(28.dp)
                            .background(DividerWood)
                    )

                    // Gold & Energy
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MonetizationOn,
                                contentDescription = "Gold",
                                tint = SunGold,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "${state.gold} G",
                                style = MaterialTheme.typography.labelLarge,
                                color = WarmTimber
                            )
                        }
                        // Slim tactile energy bar
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Bolt,
                                contentDescription = "Tenaga",
                                tint = MeadowGreen,
                                modifier = Modifier.size(14.dp)
                            )
                            Box(
                                modifier = Modifier
                                    .width(72.dp)
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(DividerWood)
                            ) {
                                val frac = (state.energy.toFloat() / state.maxEnergy.coerceAtLeast(1)).coerceIn(0f, 1f)
                                Box(
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .fillMaxWidth(frac)
                                        .background(if (frac < 0.25f) BerryRed else MeadowGreen)
                                )
                            }
                        }
                    }
                }
            }

            // Environmental River Flood & High Wind Telemetry Badges
            if (state.riverFloodLevel > 0.30f || state.windStrength > 0.72f) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (state.riverFloodLevel > 0.30f) {
                        val floodPct = (state.riverFloodLevel * 100).toInt().coerceIn(0, 100)
                        val isSevere = state.riverFloodLevel >= 0.72f
                        Surface(
                            color = (if (isSevere) Color(0xFF1F5D8C) else Color(0xFF2D7AA8)).copy(alpha = 0.90f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .border(1.5.dp, Color(0xFF9DE6FF), RoundedCornerShape(12.dp))
                                .testTag("hud_flood_badge")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Waves,
                                    contentDescription = "Luapan Sungai",
                                    tint = Color(0xFFD6F7FF),
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = if (isSevere) "Banjir Tepian! $floodPct%" else "Sungai Meluap $floodPct%",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }
                    }
                    if (state.windStrength > 0.72f) {
                        Surface(
                            color = Color(0xFF3E6375).copy(alpha = 0.88f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .border(1.5.dp, Color(0xFFC8EBF5), RoundedCornerShape(12.dp))
                                .testTag("hud_wind_badge")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Air,
                                    contentDescription = "Angin Kencang",
                                    tint = Color(0xFFE0F7FF),
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "Angin Kencang",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }
        }

        // TOP-CENTER: Live Fishing Bite Gauge OR Friendly Banner/Hint
        val topNotice = state.statusBanner ?: state.nearbyHint.takeIf { it.isNotBlank() }
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (state.fishing.active) {
                val isBiting = state.fishing.biting
                val gaugeFrac = if (isBiting) {
                    (state.fishing.biteTimer / 1.8f).coerceIn(0f, 1f)
                } else {
                    (1f - (state.fishing.waitTimer / 6f).coerceIn(0f, 1f))
                }
                Surface(
                    color = if (isBiting) Color(0xFFB72B24) else Color(0xFF1F5D8C),
                    shape = RoundedCornerShape(14.dp),
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .border(2.dp, if (isBiting) SunGold else Color(0xFF9DE6FF), RoundedCornerShape(14.dp))
                        .testTag("hud_fishing_alert")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Phishing,
                            contentDescription = "Memancing",
                            tint = if (isBiting) SunGold else Color(0xFFD6F7FF),
                            modifier = Modifier.size(18.dp)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = if (isBiting) "SAMBAR! TARIK SEKARANG!" else "Kail di air • Menunggu ikan…",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Box(
                                modifier = Modifier
                                    .width(148.dp)
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(Color(0x44000000))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .fillMaxWidth(gaugeFrac)
                                        .background(if (isBiting) SunGold else Color(0xFF7CE0FF))
                                )
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = topNotice != null,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                if (topNotice != null) {
                    Surface(
                        color = DarkTimber.copy(alpha = 0.86f),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(
                            text = topNotice,
                            style = MaterialTheme.typography.labelLarge,
                            color = CreamParchment,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        // TOP-RIGHT: Streamlined Quests + Unified Menu Button + Valley Mini-Map
        Column(
            modifier = Modifier.align(Alignment.TopEnd),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val isFestivalToday = GameCatalog.isFestivalDay(state.day)
            val hasUnclaimedTrophy = remember(state.claimedTrophyIds, state.cropsHarvested, state.dishesCooked, state.itemsCrafted, state.animals.size, state.dogAffection, state.npcHearts, state.toolLevels, state.festivalWins, state.houseLevel, state.ownedFurniture.size) {
                GameCatalog.trophies.any { it.id !in state.claimedTrophyIds && isTrophyUnlocked(it.id, state) }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                HudCircleButton(
                    icon = Icons.Rounded.EmojiEvents,
                    contentDescription = "Misi Harian & Festival",
                    tint = if (isFestivalToday) SunGold else WarmTimber,
                    tag = "hud_quests_festival_button",
                    onClick = { onOpenOverlay(ActiveOverlay.QUESTS_FESTIVAL) }
                )
                Box {
                    HudCircleButton(
                        icon = Icons.Rounded.Menu,
                        contentDescription = "Menu Permainan",
                        tint = WarmTimber,
                        tag = "hud_menu_button",
                        onClick = { onOpenOverlay(ActiveOverlay.MENU) }
                    )
                    if (hasUnclaimedTrophy || incomingVisitsCount > 0) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .size(13.dp)
                                .clip(CircleShape)
                                .background(if (incomingVisitsCount > 0) BerryRed else SunGold)
                                .border(1.5.dp, CreamParchment, CircleShape)
                        )
                    }
                }
            }

            ValleyMiniMap(
                state = state,
                onClick = { onOpenOverlay(ActiveOverlay.WORLD_MAP) }
            )
        }

        // BOTTOM-LEFT: Smooth Virtual Analog Joystick
        VirtualJoystick(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 6.dp, bottom = 4.dp),
            onMove = onJoystickMove
        )

        // BOTTOM-CENTER: Soil Physics Telemetry + Seed selector strip + Compact Tool Belt
        val targetPlot = remember(state.player.x, state.player.y, state.player.facing, state.cameraYaw, state.isFirstPerson, state.plots) {
            val reach = 46f
            val tx = state.player.x + if (state.isFirstPerson) {
                -kotlin.math.sin(state.cameraYaw) * reach
            } else {
                when (state.player.facing) {
                    FacingDir.LEFT -> -reach
                    FacingDir.RIGHT -> reach
                    else -> 0f
                }
            }
            val ty = state.player.y + if (state.isFirstPerson) {
                -kotlin.math.cos(state.cameraYaw) * reach
            } else {
                when (state.player.facing) {
                    FacingDir.UP -> -reach
                    FacingDir.DOWN -> reach
                    else -> 0f
                }
            }
            val coord = WorldConfig.findPlotAt(tx, ty) ?: WorldConfig.findPlotAt(state.player.x, state.player.y)
            coord?.let { (c, r) -> state.plots.firstOrNull { it.col == c && it.row == r } }
        }
        val ownsAnySprinkler = ((state.inventory["sprinkler_basic"] ?: 0) + (state.inventory["sprinkler_gold"] ?: 0)) > 0

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (targetPlot != null) {
                val moistPct = (targetPlot.moisture * 100).toInt().coerceIn(0, 100)
                val compPct = (targetPlot.compaction * 100).toInt().coerceIn(0, 100)
                val puddlePct = (targetPlot.puddleDepth * 100).toInt().coerceIn(0, 100)
                val healthPct = (targetPlot.health * 100).toInt().coerceIn(0, 100)
                val canPlaceSprinkler = ownsAnySprinkler && targetPlot.cropId.isEmpty() && targetPlot.sprinklerLevel == 0
                val canRemoveSprinkler = targetPlot.sprinklerLevel > 0

                Surface(
                    color = CreamParchment.copy(alpha = 0.94f),
                    shape = RoundedCornerShape(14.dp),
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .widthIn(max = 500.dp)
                        .border(1.5.dp, WarmTimber, RoundedCornerShape(14.dp))
                        .testTag("soil_telemetry_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (targetPlot.sprinklerLevel > 0) {
                            Icon(Icons.Rounded.WaterDrop, contentDescription = "Sprinkler", tint = Color(0xFF2B8CBE), modifier = Modifier.size(16.dp))
                            Text(
                                text = "Sprinkler Lv${targetPlot.sprinklerLevel}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MeadowGreen
                            )
                            SoilMiniMeter(
                                icon = Icons.Rounded.WaterDrop,
                                label = "Lembap",
                                fraction = targetPlot.moisture,
                                barColor = Color(0xFF2B8CBE),
                                pctText = "$moistPct%"
                            )
                        } else if (!targetPlot.tilled) {
                            Text(
                                text = "Tanah Liar",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MutedInk
                            )
                            if (puddlePct > 10) {
                                SoilMiniMeter(
                                    icon = Icons.Rounded.Water,
                                    label = "Genangan",
                                    fraction = targetPlot.puddleDepth,
                                    barColor = Color(0xFF2A6F9E),
                                    pctText = "$puddlePct%"
                                )
                            }
                            if (compPct > 35) {
                                SoilMiniMeter(
                                    icon = Icons.Rounded.Layers,
                                    label = "Padat",
                                    fraction = targetPlot.compaction,
                                    barColor = BerryRed,
                                    pctText = "$compPct%"
                                )
                            }
                        } else {
                            SoilMiniMeter(
                                icon = Icons.Rounded.WaterDrop,
                                label = "Lembap",
                                fraction = targetPlot.moisture,
                                barColor = if (moistPct < 22) BerryRed else Color(0xFF2B78A8),
                                pctText = "$moistPct%"
                            )
                            SoilMiniMeter(
                                icon = Icons.Rounded.Layers,
                                label = "Padat",
                                fraction = targetPlot.compaction,
                                barColor = if (compPct > 65) BerryRed else WarmTimber,
                                pctText = "$compPct%"
                            )
                            if (puddlePct > 5) {
                                SoilMiniMeter(
                                    icon = Icons.Rounded.Water,
                                    label = "Genangan",
                                    fraction = targetPlot.puddleDepth,
                                    barColor = if (puddlePct > 55) BerryRed else Color(0xFF2A6F9E),
                                    pctText = "$puddlePct%"
                                )
                            }
                            if (targetPlot.cropId.isNotEmpty()) {
                                val cropDef = GameCatalog.crops.firstOrNull { it.id == targetPlot.cropId }
                                SoilMiniMeter(
                                    icon = Icons.Rounded.Spa,
                                    label = cropDef?.name ?: "Tanaman",
                                    fraction = targetPlot.health,
                                    barColor = if (healthPct < 55) BerryRed else MeadowGreen,
                                    pctText = "$healthPct%"
                                )
                            }
                        }

                        if (canPlaceSprinkler || canRemoveSprinkler) {
                            Surface(
                                onClick = onToggleSprinkler,
                                color = if (canRemoveSprinkler) WarmTimber else MeadowGreen,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("hud_sprinkler_button")
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 10.dp)
                                ) {
                                    Text(
                                        text = if (canRemoveSprinkler) "Lepas Sprinkler" else "Pasang Sprinkler",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (state.selectedTool == ToolType.SEEDS) {
                val ownedSeeds = GameCatalog.crops.filter { (state.inventory[it.seedId] ?: 0) > 0 }
                if (ownedSeeds.isNotEmpty()) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .widthIn(max = 390.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(DarkTimber.copy(alpha = 0.80f))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        items(ownedSeeds, key = { it.seedId }) { crop ->
                            val qty = state.inventory[crop.seedId] ?: 0
                            val chosen = state.selectedSeedId == crop.seedId
                            Surface(
                                onClick = { onSelectSeed(crop.seedId) },
                                color = if (chosen) SunGold else CreamParchment,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    ItemArtworkIcon(
                                        itemId = crop.seedId,
                                        accentColor = crop.accentColor,
                                        modifier = Modifier.size(24.dp)
                                    )
                                    Text(
                                        text = "${crop.name} ($qty)",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (chosen) FontWeight.Bold else FontWeight.Medium,
                                        color = InkBrown
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 9-Slot Wooden Tool Belt (horizontally scrollable for compact screens, >=48dp touch targets)
            Surface(
                color = CreamParchment.copy(alpha = 0.94f),
                shape = RoundedCornerShape(16.dp),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .widthIn(max = 468.dp)
                    .border(2.dp, WarmTimber, RoundedCornerShape(16.dp))
            ) {
                LazyRow(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(ToolType.entries, key = { it.name }) { tool ->
                        val active = state.selectedTool == tool
                        val toolLv = state.toolLevels[tool.name] ?: 1
                        val badgeText = when (tool) {
                            ToolType.WATERING_CAN -> if (toolLv > 1) "L$toolLv ${state.waterLevel}%" else "${state.waterLevel}%"
                            ToolType.SEEDS -> "${state.inventory[state.selectedSeedId] ?: 0}"
                            ToolType.FERTILIZER -> "${state.inventory["fertilizer"] ?: 0}"
                            ToolType.FEED -> "${state.inventory["feed"] ?: 0}"
                            ToolType.HOE, ToolType.AXE, ToolType.PICKAXE -> if (toolLv > 1) "${tool.shortLabel.take(3)} L$toolLv" else null
                            else -> null
                        }
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(width = 48.dp, height = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (active) MeadowGreen else WarmParchment)
                                .border(
                                    width = if (active) 2.dp else 1.dp,
                                    color = if (active) DeepForest else DividerWood,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clickable { onSelectTool(tool) }
                                .testTag("tool_${tool.name.lowercase()}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = toolIcon(tool),
                                    contentDescription = tool.label,
                                    tint = if (active) Color.White else WarmTimber,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = badgeText ?: tool.shortLabel.take(6),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (active) Color.White else InkBrown,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }

        // BOTTOM-RIGHT: Tas, Lari (Sprint + Stamina), Lompat (Jump) & Tactile Context Action Button
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 4.dp, bottom = 4.dp),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Sprint toggle with slim stamina gauge (>= 48.dp touch target)
                Surface(
                    onClick = onToggleSprint,
                    color = if (state.isSprinting) SunGold else CreamParchment.copy(alpha = 0.94f),
                    shape = RoundedCornerShape(14.dp),
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .size(width = 52.dp, height = 48.dp)
                        .border(
                            width = if (state.isSprinting) 2.dp else 1.5.dp,
                            color = if (state.isSprinting) DeepForest else WarmTimber,
                            shape = RoundedCornerShape(14.dp)
                        )
                        .testTag("sprint_button")
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DirectionsRun,
                            contentDescription = "Lari",
                            tint = if (state.isSprinting) InkBrown else WarmTimber,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Lari",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (state.isSprinting) FontWeight.Bold else FontWeight.Medium,
                            color = InkBrown,
                            maxLines = 1
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(3.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(DividerWood)
                        ) {
                            val stamFrac = (state.stamina / 100f).coerceIn(0f, 1f)
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(stamFrac)
                                    .background(if (stamFrac < 0.25f) BerryRed else MeadowGreen)
                            )
                        }
                    }
                }
                HudMiniShortcut(Icons.Rounded.Backpack, "Tas", "hud_bag_button") {
                    onOpenOverlay(ActiveOverlay.BAG)
                }
            }

            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Jump button (>= 48.dp touch target)
                Surface(
                    onClick = onJump,
                    color = CreamParchment.copy(alpha = 0.94f),
                    shape = CircleShape,
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .size(54.dp)
                        .border(2.dp, WarmTimber, CircleShape)
                        .testTag("jump_button")
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ArrowUpward,
                            contentDescription = "Lompat",
                            tint = WarmTimber,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Lompat",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = InkBrown,
                            maxLines = 1
                        )
                    }
                }

                // Big tactile Primary Action Button
                Surface(
                    onClick = onPrimaryAction,
                    color = MeadowGreen,
                    shape = CircleShape,
                    shadowElevation = 10.dp,
                    modifier = Modifier
                        .size(78.dp)
                        .border(3.dp, CreamParchment, CircleShape)
                        .border(1.dp, DeepForest.copy(alpha = 0.55f), CircleShape)
                        .testTag("primary_action_button")
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color(0xFF6BC95B), MeadowGreen, DeepForest)
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.TouchApp,
                                contentDescription = state.contextActionLabel,
                                tint = Color.White,
                                modifier = Modifier.size(26.dp)
                            )
                            Text(
                                text = state.contextActionLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HudCircleButton(
    icon: ImageVector,
    contentDescription: String,
    tint: Color,
    tag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = CreamParchment.copy(alpha = 0.94f),
        shape = CircleShape,
        shadowElevation = 5.dp,
        modifier = Modifier
            .size(48.dp)
            .border(2.dp, WarmTimber, CircleShape)
            .testTag(tag)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
private fun ValleyMiniMap(
    state: GameWorldUiState,
    onClick: () -> Unit
) {
    val region = if (state.currentInterior != InteriorRoomType.NONE) {
        state.currentInterior.displayTitle
    } else WorldConfig.regionNameAt(state.player.x, state.player.y)
    val riverCache = remember {
        object {
            var w = -1f
            var h = -1f
            val path = androidx.compose.ui.graphics.Path()
        }
    }
    Surface(
        onClick = onClick,
        color = CreamParchment.copy(alpha = 0.94f),
        shape = RoundedCornerShape(12.dp),
        shadowElevation = 5.dp,
        modifier = Modifier
            .width(138.dp)
            .heightIn(min = 48.dp)
            .border(2.dp, WarmTimber, RoundedCornerShape(12.dp))
            .testTag("valley_minimap_button")
    ) {
        Column(
            modifier = Modifier.padding(4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(74.dp)
                    .clip(RoundedCornerShape(8.dp))
            ) {
                val sx = size.width / WorldConfig.WORLD_W
                val sy = size.height / WorldConfig.WORLD_H

                // Valley meadow, northern hill strip & Eastern Mountain Range
                drawRect(Color(0xFF79BC5B))
                drawRect(Color(0xFF6BA687), Offset.Zero, androidx.compose.ui.geometry.Size(size.width, WorldConfig.VALLEY_TOP_Y * sy))
                drawRect(
                    color = Color(0xFF648C78),
                    topLeft = Offset(5050f * sx, 0f),
                    size = androidx.compose.ui.geometry.Size((WorldConfig.WORLD_W - 5050f) * sx, size.height)
                )

                // Farm field patch
                drawRect(
                    color = Color(0xFF9C693A),
                    topLeft = Offset(WorldConfig.FARM_ORIGIN_X * sx, WorldConfig.FARM_ORIGIN_Y * sy),
                    size = androidx.compose.ui.geometry.Size(
                        WorldConfig.PLOT_COLS * WorldConfig.PLOT_SIZE * sx,
                        WorldConfig.PLOT_ROWS * WorldConfig.PLOT_SIZE * sy
                    )
                )

                // Pasture zone
                drawRect(
                    color = Color(0xFF91C96B),
                    topLeft = Offset(WorldConfig.pastureBounds.left * sx, WorldConfig.pastureBounds.top * sy),
                    size = androidx.compose.ui.geometry.Size(WorldConfig.pastureBounds.width * sx, WorldConfig.pastureBounds.height * sy)
                )

                // South lily pond & Eastern Mountain Spring Lake
                drawOval(
                    color = Color(0xFF47B5D9),
                    topLeft = Offset((WorldConfig.pondCenter.first - WorldConfig.POND_RX) * sx, (WorldConfig.pondCenter.second - WorldConfig.POND_RY) * sy),
                    size = androidx.compose.ui.geometry.Size(WorldConfig.POND_RX * 2f * sx, WorldConfig.POND_RY * 2f * sy)
                )
                drawOval(
                    color = Color(0xFF47C5E8),
                    topLeft = Offset((WorldConfig.mountainLakeCenter.first - WorldConfig.MOUNTAIN_LAKE_RX) * sx, (WorldConfig.mountainLakeCenter.second - WorldConfig.MOUNTAIN_LAKE_RY) * sy),
                    size = androidx.compose.ui.geometry.Size(WorldConfig.MOUNTAIN_LAKE_RX * 2f * sx, WorldConfig.MOUNTAIN_LAKE_RY * 2f * sy)
                )

                // Smooth curved winding river path cached per minimap size
                if (riverCache.w != size.width || riverCache.h != size.height) {
                    riverCache.w = size.width
                    riverCache.h = size.height
                    riverCache.path.reset()
                    var ry = WorldConfig.VALLEY_TOP_Y
                    riverCache.path.moveTo(WorldConfig.riverCenterX(ry) * sx, ry * sy)
                    while (ry <= WorldConfig.WORLD_H) {
                        riverCache.path.lineTo(WorldConfig.riverCenterX(ry) * sx, ry * sy)
                        ry += 90f
                    }
                }
                drawPath(
                    riverCache.path,
                    color = Color(0xFF3E9FD1),
                    style = androidx.compose.ui.graphics.drawscope.Stroke(
                        width = 5.5f,
                        cap = androidx.compose.ui.graphics.StrokeCap.Round
                    )
                )

                // Two wooden bridges
                for (by in listOf(
                    (WorldConfig.NORTH_BRIDGE_TOP + WorldConfig.NORTH_BRIDGE_BOTTOM) * 0.5f,
                    (WorldConfig.SOUTH_BRIDGE_TOP + WorldConfig.SOUTH_BRIDGE_BOTTOM) * 0.5f
                )) {
                    val bcx = WorldConfig.riverCenterX(by) * sx
                    drawRect(Color(0xFFA86F3B), Offset(bcx - 6f, by * sy - 2f), androidx.compose.ui.geometry.Size(12f, 4f))
                }

                // Village cobblestone plaza
                drawCircle(
                    color = Color(0xFFD6CCB8),
                    radius = 240f * sx,
                    center = Offset(WorldConfig.villageFountainPos.first * sx, WorldConfig.villageFountainPos.second * sy)
                )

                // Northern Mine Entrance & Mountain Summit markers
                drawCircle(
                    color = Color(0xFF56CCF2),
                    radius = 3.8f,
                    center = Offset(WorldConfig.mineEntrancePos.first * sx, WorldConfig.mineEntrancePos.second * sy)
                )
                drawCircle(
                    color = Color(0xFFF4CE6A),
                    radius = 3.8f,
                    center = Offset(WorldConfig.mountainSummitPos.first * sx, WorldConfig.mountainSummitPos.second * sy)
                )

                // NPCs (Gold dots for Shopkeepers Pak Bima & Pak Darma so player finds shops easily!)
                for (npc in state.npcs) {
                    val isMerchant = npc.opensShop || npc.opensLivestockShop
                    drawCircle(
                        color = if (isMerchant) Color(0xFFFFC107) else Color(0xFF6B8EBF),
                        radius = if (isMerchant) 3.8f else 2.6f,
                        center = Offset(npc.x * sx, npc.y * sy)
                    )
                }

                // Player live marker + 3D camera facing ray
                val doorPin = if (state.currentInterior != InteriorRoomType.NONE) {
                    WorldConfig.doorPosFor(state.currentInterior)
                } else null
                val mapPx = doorPin?.first ?: state.player.x
                val mapPy = doorPin?.second ?: state.player.y
                val px = mapPx * sx
                val py = mapPy * sy
                val dirX = -kotlin.math.sin(state.cameraYaw)
                val dirY = -kotlin.math.cos(state.cameraYaw)
                drawLine(
                    color = Color(0xCCFFF8D6),
                    start = Offset(px, py),
                    end = Offset(px + dirX * 14f, py + dirY * 14f),
                    strokeWidth = 2.4f
                )
                drawCircle(Color.White, 4.6f, Offset(px, py))
                drawCircle(BerryRed, 3.1f, Offset(px, py))
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Map,
                    contentDescription = "Buka Peta Lembah",
                    tint = WarmTimber,
                    modifier = Modifier.size(12.dp)
                )
                Text(
                    text = region,
                    style = MaterialTheme.typography.labelSmall,
                    color = InkBrown,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun HudMiniShortcut(
    icon: ImageVector,
    label: String,
    tag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = CreamParchment.copy(alpha = 0.94f),
        shape = RoundedCornerShape(14.dp),
        shadowElevation = 4.dp,
        modifier = Modifier
            .size(width = 50.dp, height = 48.dp)
            .border(1.5.dp, WarmTimber, RoundedCornerShape(14.dp))
            .testTag(tag)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = WarmTimber,
                modifier = Modifier.size(19.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = InkBrown,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun VirtualJoystick(
    modifier: Modifier = Modifier,
    onMove: (Float, Float) -> Unit
) {
    val outerRadiusPx = 128f
    var knobOffset by remember { mutableStateOf(Offset.Zero) }

    Box(
        modifier = modifier
            .size(126.dp)
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragEnd = {
                        knobOffset = Offset.Zero
                        onMove(0f, 0f)
                    },
                    onDragCancel = {
                        knobOffset = Offset.Zero
                        onMove(0f, 0f)
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        val next = knobOffset + dragAmount
                        val dist = hypot(next.x, next.y)
                        val maxR = size.width * 0.36f
                        val clamped = if (dist > maxR) {
                            Offset(next.x / dist * maxR, next.y / dist * maxR)
                        } else next
                        knobOffset = clamped
                        onMove((clamped.x / maxR).coerceIn(-1f, 1f), (clamped.y / maxR).coerceIn(-1f, 1f))
                    }
                )
            }
            .testTag("virtual_joystick"),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val baseR = size.minDimension * 0.46f
            // Soft outer ring with subtle radial cushion
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color(0x66FFF8E8), Color(0x38D9C3A3)),
                    center = center,
                    radius = baseR
                ),
                radius = baseR,
                center = center
            )
            drawCircle(
                color = Color(0xAA6E4427),
                radius = baseR,
                center = center,
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 4.2f)
            )
            // Subtle directional pips on outer rim
            for (angDeg in listOf(0f, 90f, 180f, 270f)) {
                val rad = angDeg * kotlin.math.PI.toFloat() / 180f
                val pipPos = Offset(
                    center.x + kotlin.math.cos(rad) * baseR * 0.78f,
                    center.y + kotlin.math.sin(rad) * baseR * 0.78f
                )
                drawCircle(Color(0x776E4427), 2.8f, pipPos)
            }
            // Tactile thumb knob with soft drop shadow & glossy cap
            val knobCenter = center + knobOffset
            drawCircle(
                color = Color(0x38241408),
                radius = baseR * 0.46f,
                center = knobCenter + Offset(0f, 3f)
            )
            drawCircle(
                color = Color(0xEE6E4427),
                radius = baseR * 0.44f,
                center = knobCenter
            )
            drawCircle(
                brush = Brush.verticalGradient(
                    listOf(Color(0xFFFFFCF2), Color(0xFFEBD9BA))
                ),
                radius = baseR * 0.33f,
                center = knobCenter
            )
        }
    }
}

private fun toolIcon(tool: ToolType): ImageVector = when (tool) {
    ToolType.HOE -> Icons.Rounded.Agriculture
    ToolType.WATERING_CAN -> Icons.Rounded.WaterDrop
    ToolType.SEEDS -> Icons.Rounded.Grass
    ToolType.FERTILIZER -> Icons.Rounded.Eco
    ToolType.HAND -> Icons.Rounded.PanTool
    ToolType.SICKLE -> Icons.Rounded.ContentCut
    ToolType.AXE -> Icons.Rounded.Forest
    ToolType.PICKAXE -> Icons.Rounded.Hardware
    ToolType.FEED -> Icons.Rounded.Pets
    ToolType.FISHING_ROD -> Icons.Rounded.Phishing
}

@Composable
private fun SoilMiniMeter(
    icon: ImageVector,
    label: String,
    fraction: Float,
    barColor: Color,
    pctText: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = barColor,
            modifier = Modifier.size(13.dp)
        )
        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                text = "$label $pctText",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = InkBrown,
                maxLines = 1
            )
            Box(
                modifier = Modifier
                    .width(42.dp)
                    .height(5.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(DividerWood)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(fraction.coerceIn(0.05f, 1f))
                        .background(barColor)
                )
            }
        }
    }
}

private fun weatherIcon(weather: WeatherType): ImageVector = when (weather) {
    WeatherType.CERAH -> Icons.Rounded.WbSunny
    WeatherType.BERAWAN -> Icons.Rounded.Cloud
    WeatherType.BERANGIN -> Icons.Rounded.Air
    WeatherType.HUJAN -> Icons.Rounded.Grain
    WeatherType.BADAI -> Icons.Rounded.Thunderstorm
}

private fun weatherIconColor(weather: WeatherType): Color = when (weather) {
    WeatherType.CERAH -> SunGold
    WeatherType.BERAWAN -> Color(0xFF7B8E9C)
    WeatherType.BERANGIN -> SkyCerulean
    WeatherType.HUJAN -> Color(0xFF3E7CB1)
    WeatherType.BADAI -> Color(0xFF475569)
}
