package com.example.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.*
import com.example.render.CharacterAndAnimalRenderer.drawHarvestMoonCharacter
import com.example.render.CharacterAndAnimalRenderer.drawLivestock
import com.example.ui.theme.*

@Composable
fun HouseInteriorOverlay(
    state: GameWorldUiState,
    onSleep: () -> Unit,
    onOpenKitchen: () -> Unit,
    onOpenWardrobe: () -> Unit,
    onBuyFurniture: (FurnitureDef) -> Unit,
    onUpgradeHouse: () -> Unit,
    onClose: () -> Unit
) {
    val spouse = state.npcs.firstOrNull { it.id == state.spouseNpcId }
    val wood = state.inventory["wood"] ?: 0
    val stone = state.inventory["stone"] ?: 0

    RusticOverlayShell(
        title = "Dalam Rumah Petani (Lv ${state.houseLevel})",
        subtitle = "Tenaga Maks: ${state.maxEnergy} • Kayu: $wood • Batu: $stone • Gold: ${state.gold} G" +
            if (spouse != null) " • Pasangan: ${spouse.name} ♥" else "",
        onClose = onClose
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Left: Live cozy farmhouse interior scene + quick home actions
            Column(
                modifier = Modifier
                    .weight(0.95f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .border(2.dp, WarmTimber, RoundedCornerShape(16.dp))
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height
                        // Warm timber wall
                        drawRect(
                            brush = Brush.verticalGradient(listOf(Color(0xFFF3DEC0), Color(0xFFE6C89F))),
                            size = Size(w, h * 0.48f)
                        )
                        // Wooden plank floor
                        drawRect(
                            brush = Brush.verticalGradient(listOf(Color(0xFFB87F4B), Color(0xFF9C6638))),
                            topLeft = Offset(0f, h * 0.48f),
                            size = Size(w, h * 0.52f)
                        )
                        // Floor plank seams
                        for (i in 1..4) {
                            val py = h * (0.48f + i * 0.11f)
                            drawLine(Color(0x555E3A1B), Offset(0f, py), Offset(w, py), 2f)
                        }
                        // Window showing sky/weather
                        val skyCol = when (state.weather) {
                            WeatherType.BADAI -> Color(0xFF475B70)
                            WeatherType.HUJAN -> Color(0xFF6A8EA8)
                            WeatherType.BERAWAN -> Color(0xFF9BBCD1)
                            else -> Color(0xFF7FD0F5)
                        }
                        drawRoundRect(
                            color = Color(0xFF6B4226),
                            topLeft = Offset(w * 0.36f, h * 0.08f),
                            size = Size(w * 0.28f, h * 0.28f),
                            cornerRadius = CornerRadius(8f, 8f)
                        )
                        drawRect(
                            color = skyCol,
                            topLeft = Offset(w * 0.38f, h * 0.10f),
                            size = Size(w * 0.24f, h * 0.24f)
                        )
                        drawLine(Color(0xFF6B4226), Offset(w * 0.50f, h * 0.10f), Offset(w * 0.50f, h * 0.34f), 4f)
                        drawLine(Color(0xFF6B4226), Offset(w * 0.38f, h * 0.22f), Offset(w * 0.62f, h * 0.22f), 4f)

                        // Owned wall painting
                        if ("harvest_painting" in state.ownedFurniture) {
                            drawRoundRect(Color(0xFF7C4D25), Offset(w * 0.72f, h * 0.10f), Size(w * 0.20f, h * 0.22f), CornerRadius(6f, 6f))
                            drawRect(Color(0xFFF4CE6A), Offset(w * 0.74f, h * 0.12f), Size(w * 0.16f, h * 0.10f))
                            drawRect(Color(0xFF5FA64E), Offset(w * 0.74f, h * 0.22f), Size(w * 0.16f, h * 0.08f))
                        }

                        // Owned oak bookshelf
                        if ("bookshelf_oak" in state.ownedFurniture) {
                            drawRoundRect(Color(0xFF7A4E29), Offset(w * 0.06f, h * 0.14f), Size(w * 0.18f, h * 0.36f), CornerRadius(6f, 6f))
                            drawRect(Color(0xFFC94B4B), Offset(w * 0.08f, h * 0.19f), Size(w * 0.05f, h * 0.08f))
                            drawRect(Color(0xFF3E6FA8), Offset(w * 0.14f, h * 0.19f), Size(w * 0.07f, h * 0.08f))
                            drawRect(Color(0xFF4D8E52), Offset(w * 0.08f, h * 0.32f), Size(w * 0.13f, h * 0.08f))
                        }

                        // Owned stone fireplace
                        if ("fireplace_stone" in state.ownedFurniture) {
                            drawRoundRect(Color(0xFF7A7F85), Offset(w * 0.74f, h * 0.34f), Size(w * 0.20f, h * 0.26f), CornerRadius(6f, 6f))
                            drawRoundRect(Color(0xFF2B1B12), Offset(w * 0.78f, h * 0.43f), Size(w * 0.12f, h * 0.17f), CornerRadius(6f, 6f))
                            drawCircle(Color(0xFFFF8A33), radius = w * 0.045f, center = Offset(w * 0.84f, h * 0.53f))
                            drawCircle(Color(0xFFFFE066), radius = w * 0.025f, center = Offset(w * 0.84f, h * 0.54f))
                        }

                        // Cozy Harvest Moon Bed on left
                        drawRoundRect(Color(0xFF6E4427), Offset(w * 0.06f, h * 0.58f), Size(w * 0.28f, h * 0.28f), CornerRadius(10f, 10f))
                        drawRoundRect(Color(0xFFFFF7E8), Offset(w * 0.08f, h * 0.60f), Size(w * 0.10f, h * 0.10f), CornerRadius(6f, 6f))
                        drawRoundRect(
                            color = if (state.houseLevel >= 2) Color(0xFFD9534F) else Color(0xFF4D8E52),
                            topLeft = Offset(w * 0.15f, h * 0.60f),
                            size = Size(w * 0.18f, h * 0.23f),
                            cornerRadius = CornerRadius(8f, 8f)
                        )

                        // Owned flower rug in center
                        if ("rug_flower" in state.ownedFurniture) {
                            drawOval(Color(0xFFE87A90), Offset(w * 0.36f, h * 0.64f), Size(w * 0.32f, h * 0.20f))
                            drawOval(Color(0xFFFFE4EA), Offset(w * 0.41f, h * 0.68f), Size(w * 0.22f, h * 0.12f))
                        }

                        // Owned tea table
                        if ("tea_table" in state.ownedFurniture) {
                            drawRoundRect(Color(0xFF8C5A32), Offset(w * 0.44f, h * 0.66f), Size(w * 0.16f, h * 0.10f), CornerRadius(6f, 6f))
                            drawCircle(Color(0xFFFFF8EC), radius = 6f, center = Offset(w * 0.49f, h * 0.70f))
                            drawCircle(Color(0xFF56B870), radius = 6f, center = Offset(w * 0.55f, h * 0.70f))
                        }

                        // Owned potted indoor plant
                        if ("indoor_plant" in state.ownedFurniture) {
                            drawRoundRect(Color(0xFFB55D3B), Offset(w * 0.82f, h * 0.72f), Size(w * 0.09f, h * 0.13f), CornerRadius(6f, 6f))
                            drawCircle(Color(0xFF3E9440), radius = w * 0.055f, center = Offset(w * 0.865f, h * 0.68f))
                            drawCircle(Color(0xFF61BD5A), radius = w * 0.038f, center = Offset(w * 0.89f, h * 0.65f))
                        }

                        // Draw farmer inside home
                        val app = state.appearance
                        drawHarvestMoonCharacter(
                            cx = if (spouse != null) w * 0.44f else w * 0.52f,
                            cy = h * 0.86f,
                            scale = 1.15f,
                            gender = app.gender,
                            hairStyle = app.hairStyle,
                            hairColor = GameCatalog.hairColors.getOrElse(app.hairColorIndex) { Color(0xFF4A2E1B) },
                            skinTone = GameCatalog.skinTones.getOrElse(app.skinToneIndex) { Color(0xFFF6C8A4) },
                            outfitColor = GameCatalog.outfitColors.getOrElse(app.outfitColorIndex) { Color(0xFF3E6FA8) },
                            accentColor = SunGold,
                            hatStyle = app.hatStyle,
                            facing = FacingDir.DOWN,
                            walkPhase = 0f,
                            hopZ = 0f,
                            isBlinking = false
                        )

                        // Draw spouse beside farmer if married!
                        if (spouse != null) {
                            drawHarvestMoonCharacter(
                                cx = w * 0.60f,
                                cy = h * 0.86f,
                                scale = 1.15f,
                                gender = spouse.gender,
                                hairStyle = spouse.hairStyle,
                                hairColor = spouse.hairColor,
                                skinTone = spouse.skinTone,
                                outfitColor = spouse.outfitColor,
                                accentColor = spouse.accentColor,
                                hatStyle = spouse.hatStyle,
                                facing = FacingDir.DOWN,
                                walkPhase = 0f,
                                hopZ = 0f,
                                isBlinking = false
                            )
                        }
                    }
                }

                // Quick Home Actions Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Button(
                        onClick = {
                            onClose()
                            onSleep()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MeadowGreen),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("house_sleep_button")
                    ) {
                        Icon(Icons.Rounded.Bedtime, null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Tidur")
                    }
                    OutlinedButton(
                        onClick = onOpenKitchen,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Rounded.SoupKitchen, null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Masak")
                    }
                    OutlinedButton(
                        onClick = onOpenWardrobe,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Rounded.Checkroom, null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Kostum")
                    }
                }
            }

            // Right: House Expansion & Furniture Crafting List
            Column(
                modifier = Modifier
                    .weight(1.1f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Upgrade House Card
                Surface(
                    color = WarmParchment,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(2.dp, SunGold, RoundedCornerShape(14.dp))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            if (state.houseLevel < 3) {
                                val nextLv = state.houseLevel + 1
                                val reqText = if (state.houseLevel == 1) "900 G • 15 Kayu • 10 Batu (Tenaga 130 & bisa menikah!)"
                                else "1800 G • 30 Kayu • 20 Batu (Tenaga 160)"
                                Text("Perluas Rumah ke Lv $nextLv", style = MaterialTheme.typography.titleMedium, color = InkBrown)
                                Text(reqText, style = MaterialTheme.typography.bodySmall, color = MutedInk)
                            } else {
                                Text("Rumah Mewah Lv 3 (Maksimal)", style = MaterialTheme.typography.titleMedium, color = MeadowGreen)
                                Text("Tenaga maksimal 160 aktif setiap pagi!", style = MaterialTheme.typography.bodySmall, color = MutedInk)
                            }
                        }
                        if (state.houseLevel < 3) {
                            Button(
                                onClick = onUpgradeHouse,
                                colors = ButtonDefaults.buttonColors(containerColor = WarmTimber),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("upgrade_house_button")
                            ) {
                                Text("Perluas")
                            }
                        }
                    }
                }

                Text("Dekorasi & Furnitur Rumah", style = MaterialTheme.typography.titleMedium, color = InkBrown)
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(GameCatalog.furniture, key = { it.id }) { furn ->
                        val owned = furn.id in state.ownedFurniture
                        Surface(
                            color = WarmParchment,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, if (owned) MeadowGreen else DividerWood, RoundedCornerShape(12.dp))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(furn.accentColor)
                                            .border(2.dp, WarmTimber, CircleShape)
                                    )
                                    Column {
                                        Text(furn.name, style = MaterialTheme.typography.titleSmall, color = InkBrown)
                                        Text(
                                            "${furn.goldCost}G • ${furn.woodCost} Kayu" +
                                                if (furn.stoneCost > 0) " • ${furn.stoneCost} Batu" else "",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MutedInk
                                        )
                                    }
                                }
                                if (owned) {
                                    Text("Terpasang ✓", style = MaterialTheme.typography.labelLarge, color = MeadowGreen)
                                } else {
                                    Button(
                                        onClick = { onBuyFurniture(furn) },
                                        colors = ButtonDefaults.buttonColors(containerColor = MeadowGreen),
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Text("Buat")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BarnInteriorOverlay(
    state: GameWorldUiState,
    onCareAll: () -> Unit,
    onUpgradeBarn: () -> Unit,
    onClose: () -> Unit
) {
    val maxAnimals = when (state.barnLevel) {
        3 -> 36
        2 -> 24
        else -> 12
    }
    val feedCount = state.inventory["feed"] ?: 0
    val readyCount = state.animals.count { it.hasProduct }

    RusticOverlayShell(
        title = "Dalam Kandang Ternak (Lv ${state.barnLevel})",
        subtitle = "Ternak: ${state.animals.size}/$maxAnimals • Siap Panen: $readyCount • Pakan: $feedCount" +
            if (state.barnLevel >= 3) " • Bonus Lv 3: Panen 2x!" else "",
        onClose = onClose
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Left: Live Cozy Wooden Barn Interior Diorama + Care/Upgrade actions
            Column(
                modifier = Modifier
                    .weight(0.92f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .border(2.dp, WarmTimber, RoundedCornerShape(16.dp))
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height

                        // Warm rustic barn timber plank wall
                        drawRect(
                            brush = Brush.verticalGradient(listOf(Color(0xFF9C5E36), Color(0xFF7D4827))),
                            size = Size(w, h * 0.50f)
                        )
                        // Vertical barn board seams
                        for (i in 1..6) {
                            val lx = w * (i / 7f)
                            drawLine(Color(0x44422210), Offset(lx, 0f), Offset(lx, h * 0.50f), 2f)
                        }
                        // Pitched roof beams
                        drawLine(Color(0xFF5A3118), Offset(0f, h * 0.14f), Offset(w * 0.50f, 0f), 8f)
                        drawLine(Color(0xFF5A3118), Offset(w, h * 0.14f), Offset(w * 0.50f, 0f), 8f)
                        drawLine(Color(0xFF6B3C1E), Offset(0f, h * 0.16f), Offset(w, h * 0.16f), 5f)

                        // Loft window showing live weather & season sky
                        val skyCol = when {
                            state.weather == WeatherType.BADAI -> Color(0xFF475B70)
                            state.weather == WeatherType.HUJAN -> Color(0xFF6A8EA8)
                            state.season == Season.DINGIN -> Color(0xFFCDE6F5)
                            state.season == Season.GUGUR -> Color(0xFFE6B57E)
                            else -> Color(0xFF81D2F7)
                        }
                        drawRoundRect(Color(0xFF543018), Offset(w * 0.39f, h * 0.17f), Size(w * 0.22f, h * 0.21f), CornerRadius(8f, 8f))
                        drawRect(skyCol, Offset(w * 0.41f, h * 0.19f), Size(w * 0.18f, h * 0.17f))
                        drawLine(Color(0xFF543018), Offset(w * 0.50f, h * 0.19f), Offset(w * 0.50f, h * 0.36f), 3f)
                        drawLine(Color(0xFF543018), Offset(w * 0.41f, h * 0.275f), Offset(w * 0.59f, h * 0.275f), 3f)

                        // Earth & golden straw barn floor
                        drawRect(
                            brush = Brush.verticalGradient(listOf(Color(0xFFBA894B), Color(0xFF9C6E38))),
                            topLeft = Offset(0f, h * 0.50f),
                            size = Size(w, h * 0.50f)
                        )
                        // Wooden stall dividers
                        for (sx in listOf(0.32f, 0.68f)) {
                            drawRoundRect(Color(0xFF6B3E20), Offset(w * sx, h * 0.41f), Size(w * 0.025f, h * 0.18f), CornerRadius(4f, 4f))
                        }
                        drawRoundRect(Color(0xFF7D4B28), Offset(w * 0.04f, h * 0.46f), Size(w * 0.92f, h * 0.03f), CornerRadius(4f, 4f))

                        // Stacked golden hay bales in left corner
                        drawRoundRect(Color(0xFFE8BE55), Offset(w * 0.05f, h * 0.39f), Size(w * 0.18f, h * 0.11f), CornerRadius(6f, 6f))
                        drawRoundRect(Color(0xFFD6A840), Offset(w * 0.09f, h * 0.31f), Size(w * 0.14f, h * 0.09f), CornerRadius(6f, 6f))
                        drawLine(Color(0xFF9E6B24), Offset(w * 0.10f, h * 0.39f), Offset(w * 0.10f, h * 0.50f), 2f)
                        drawLine(Color(0xFF9E6B24), Offset(w * 0.18f, h * 0.39f), Offset(w * 0.18f, h * 0.50f), 2f)

                        // Feeding & water troughs in right corner
                        drawRoundRect(Color(0xFF5D381E), Offset(w * 0.72f, h * 0.48f), Size(w * 0.22f, h * 0.09f), CornerRadius(5f, 5f))
                        if (feedCount > 0) {
                            drawOval(Color(0xFFF2C957), Offset(w * 0.74f, h * 0.485f), Size(w * 0.18f, h * 0.045f))
                        }
                        drawRoundRect(Color(0xFF5D381E), Offset(w * 0.74f, h * 0.60f), Size(w * 0.20f, h * 0.08f), CornerRadius(5f, 5f))
                        drawOval(Color(0xFF4FB6E6), Offset(w * 0.76f, h * 0.61f), Size(w * 0.16f, h * 0.045f))

                        // Render up to 6 owned livestock inside the diorama using their live behavior/mood
                        val showcase = state.animals.take(6)
                        val slots = listOf(
                            w * 0.22f to h * 0.73f,
                            w * 0.44f to h * 0.69f,
                            w * 0.62f to h * 0.78f,
                            w * 0.30f to h * 0.87f,
                            w * 0.54f to h * 0.88f,
                            w * 0.78f to h * 0.84f
                        )
                        showcase.forEachIndexed { idx, animal ->
                            val (ax, ay) = slots[idx]
                            val staged = animal.copy(
                                x = ax,
                                y = ay,
                                hopZ = 0f,
                                facingLeft = idx % 2 == 1
                            )
                            drawLivestock(staged, state.worldTime)
                            if (animal.hasProduct) {
                                drawCircle(SunGold, 6f, Offset(ax, ay - 36f))
                            }
                        }
                    }

                    if (state.animals.isNotEmpty()) {
                        Surface(
                            color = DarkTimber.copy(alpha = 0.78f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(8.dp)
                        ) {
                            Text(
                                text = if (state.animals.size > 6) "Menampilkan 6/${state.animals.size} Ternak" else "${state.animals.size} Ternak di Kandang",
                                style = MaterialTheme.typography.labelSmall,
                                color = CreamParchment,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Button(
                        onClick = onCareAll,
                        colors = ButtonDefaults.buttonColors(containerColor = MeadowGreen),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("barn_care_all_button")
                    ) {
                        Icon(Icons.Rounded.Pets, null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Rawat, Elus & Panen Semua")
                    }

                    if (state.barnLevel < 3) {
                        val costDesc = if (state.barnLevel == 1) "850G • 15 Kayu • 10 Batu (Maks 24)" else "1650G • 28 Kayu • 18 Batu (Maks 36 & 2x Hasil)"
                        OutlinedButton(
                            onClick = onUpgradeBarn,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("upgrade_barn_button")
                        ) {
                            Text("Perluas Lv ${state.barnLevel + 1} ($costDesc)", maxLines = 1)
                        }
                    } else {
                        Surface(
                            color = WarmParchment,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, MeadowGreen, RoundedCornerShape(10.dp))
                        ) {
                            Text(
                                text = "Kandang Megah Lv 3 Aktif (Panen 2x) ✓",
                                style = MaterialTheme.typography.labelLarge,
                                color = MeadowGreen,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            )
                        }
                    }
                }
            }

            // Right: Detailed Animal Cards with Product Artwork & Mood Bar
            Column(
                modifier = Modifier
                    .weight(1.08f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (state.animals.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = "Belum ada ternak. Kunjungi Pak Darma di Desa Timur untuk membeli Ayam, Sapi, atau Babi!",
                            color = MutedInk
                        )
                    }
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(state.animals, key = { it.animalId }) { animal ->
                            val prodItemId = when (animal.type) {
                                AnimalType.CHICKEN -> "egg"
                                AnimalType.COW -> "milk"
                                AnimalType.PIG -> "truffle"
                            }
                            val prodAccent = GameCatalog.items[prodItemId]?.accentColor ?: SunGold
                            val moodPct = (animal.mood * 100).toInt().coerceIn(0, 100)
                            val wetText = if (animal.wetness > 0.18f) " • Basah ${(animal.wetness * 100).toInt()}%" else ""

                            Surface(
                                color = WarmParchment,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, if (animal.hasProduct) SunGold else DividerWood, RoundedCornerShape(14.dp))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    ItemArtworkIcon(
                                        itemId = prodItemId,
                                        accentColor = prodAccent,
                                        modifier = Modifier.size(36.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text("${animal.name} (${animal.type.label})", style = MaterialTheme.typography.titleMedium, color = InkBrown)
                                        Text(
                                            "Perilaku: ${animal.behavior.label}$wetText",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (animal.behavior == AnimalBehavior.HUDDLING_SHELTER) Color(0xFF2B6F9E) else MeadowGreen
                                        )
                                        // Mood bar + affection
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .width(68.dp)
                                                    .height(7.dp)
                                                    .clip(RoundedCornerShape(4.dp))
                                                    .background(DividerWood)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxHeight()
                                                        .fillMaxWidth(animal.mood.coerceIn(0f, 1f))
                                                        .background(if (moodPct < 45) BerryRed else MeadowGreen)
                                                )
                                            }
                                            Text(
                                                "Mood $moodPct% • ♥ ${animal.affection}/10 • ${if (animal.fedToday) "Kenyang" else "Lapar"}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MutedInk
                                            )
                                        }
                                    }
                                    if (animal.hasProduct) {
                                        Surface(
                                            color = SunGold,
                                            shape = RoundedCornerShape(10.dp)
                                        ) {
                                            Text(
                                                text = "${animal.type.productName} Siap!",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = InkBrown,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MineAndBlacksmithOverlay(
    state: GameWorldUiState,
    onHitCell: (Int) -> Unit,
    onDescend: () -> Unit,
    onResetFloor: () -> Unit,
    onUpgradeTool: (String) -> Unit,
    onCraftSprinkler: (Int) -> Unit = {},
    onClose: () -> Unit
) {
    var tab by remember { mutableIntStateOf(0) } // 0 = Gua Tambang, 1 = Pandai Besi
    val floor = state.mineFloor
    val pickLv = state.toolLevels["PICKAXE"] ?: 1

    RusticOverlayShell(
        title = "Gua Tambang Utara & Pandai Besi",
        subtitle = "Tenaga: ${state.energy}/${state.maxEnergy} • Gold: ${state.gold} G • Beliung ${GameCatalog.toolTierName(pickLv)} (Lv $pickLv)",
        onClose = onClose
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            listOf(0 to "Gua Tambang (Lantai ${floor.floor}/5)", 1 to "Pandai Besi & Irigasi").forEach { (idx, label) ->
                val active = tab == idx
                Surface(
                    onClick = { tab = idx },
                    color = if (active) WarmTimber else WarmParchment,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("mine_tab_$idx")
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp)) {
                        Text(label, style = MaterialTheme.typography.labelLarge, color = if (active) CreamParchment else InkBrown)
                    }
                }
            }
            Spacer(modifier = Modifier.weight(1f))
            // Live ore counts strip
            val oreSummary = listOf(
                "Batu" to (state.inventory["stone"] ?: 0),
                "Tembaga" to (state.inventory["copper_ore"] ?: 0),
                "Perak" to (state.inventory["silver_ore"] ?: 0),
                "Emas" to (state.inventory["gold_ore"] ?: 0),
                "Kristal" to (state.inventory["valley_crystal"] ?: 0)
            ).joinToString(" • ") { "${it.first}: ${it.second}" }
            Text(oreSummary, style = MaterialTheme.typography.labelMedium, color = InkBrown)
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (tab == 0) {
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 5x3 Interactive Mine Grid wrapped inside rocky Cavern Arch & glowing crystal lanterns
                Box(
                    modifier = Modifier
                        .weight(1.35f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(16.dp))
                        .border(2.5.dp, Color(0xFF4A3B31), RoundedCornerShape(16.dp))
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height
                        drawRect(
                            brush = Brush.verticalGradient(
                                listOf(Color(0xFF1F1A1C), Color(0xFF2F2623), Color(0xFF241D1B))
                            )
                        )
                        // Cavern stone ceiling stalactites
                        for (i in 0..8) {
                            val sx = w * (0.08f + i * 0.105f)
                            val st = Path().apply {
                                moveTo(sx - 16f, 0f)
                                lineTo(sx, 20f + (i % 3) * 8f)
                                lineTo(sx + 16f, 0f)
                                close()
                            }
                            drawPath(st, Color(0xFF3E3532))
                        }
                        // Warm mining lantern halos & glowing crystal veins
                        drawCircle(Color(0x33FFB74D), w * 0.18f, Offset(w * 0.12f, h * 0.15f))
                        drawCircle(Color(0x3356CCF2), w * 0.16f, Offset(w * 0.90f, h * 0.85f))
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        for (r in 0 until 3) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                for (c in 0 until 5) {
                                    val idx = r * 5 + c
                                    val cell = floor.cells.getOrNull(idx)
                                    val kind = cell?.kind ?: MineRockKind.EMPTY
                                    Surface(
                                        onClick = { onHitCell(idx) },
                                        color = if (kind == MineRockKind.EMPTY) Color(0xAA251F1C) else kind.color.copy(alpha = 0.25f),
                                        shape = RoundedCornerShape(12.dp),
                                        shadowElevation = if (kind == MineRockKind.EMPTY) 0.dp else 4.dp,
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                            .heightIn(min = 48.dp)
                                            .border(
                                                width = if (kind == MineRockKind.LADDER) 2.5.dp else 1.5.dp,
                                                color = if (kind == MineRockKind.LADDER) SunGold else if (kind == MineRockKind.EMPTY) Color(0x44FFFFFF) else kind.color,
                                                shape = RoundedCornerShape(12.dp)
                                            )
                                            .testTag("mine_cell_$idx")
                                    ) {
                                        Column(
                                            modifier = Modifier.fillMaxSize().padding(4.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center
                                        ) {
                                            when (kind) {
                                                MineRockKind.EMPTY -> {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(16.dp)
                                                            .clip(CircleShape)
                                                            .background(Color(0x22FFFFFF))
                                                    )
                                                }
                                                MineRockKind.LADDER -> {
                                                    Canvas(modifier = Modifier.size(30.dp)) {
                                                        val railCol = Color(0xFFD99A4E)
                                                        drawLine(railCol, Offset(size.width * 0.26f, 2f), Offset(size.width * 0.26f, size.height - 2f), 5f, StrokeCap.Round)
                                                        drawLine(railCol, Offset(size.width * 0.74f, 2f), Offset(size.width * 0.74f, size.height - 2f), 5f, StrokeCap.Round)
                                                        for (step in 1..3) {
                                                            val ry = size.height * (step / 4f)
                                                            drawLine(Color(0xFFF3C677), Offset(size.width * 0.24f, ry), Offset(size.width * 0.76f, ry), 4f, StrokeCap.Round)
                                                        }
                                                    }
                                                }
                                                else -> {
                                                    ItemArtworkIcon(
                                                        itemId = kind.dropItemId,
                                                        accentColor = kind.color,
                                                        modifier = Modifier.size(30.dp)
                                                    )
                                                }
                                            }
                                            if (kind != MineRockKind.EMPTY) {
                                                Text(
                                                    text = kind.label,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = CreamParchment,
                                                    maxLines = 1
                                                )
                                            }
                                            if (cell != null && cell.hp > 1 && kind != MineRockKind.EMPTY && kind != MineRockKind.LADDER) {
                                                Text("HP ${cell.hp}", style = MaterialTheme.typography.labelSmall, color = Color(0xFFFFE082))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Right Mine Guide & Floor Controls
                Surface(
                    color = WarmParchment,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(0.65f)
                        .fillMaxHeight()
                        .border(1.dp, DividerWood, RoundedCornerShape(14.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Lantai ${floor.floor} / 5", style = MaterialTheme.typography.titleMedium, color = InkBrown)
                        Text(
                            text = when (floor.floor) {
                                1 -> "Banyak Batu & Bijih Tembaga. Pukul batu untuk menemukan tangga turun!"
                                2 -> "Bijih Tembaga & mulai ada Bijih Perak berkilau."
                                3 -> "Kaya Bijih Perak & sesekali muncul Bijih Emas."
                                4 -> "Bijih Emas melimpah & peluang Kristal Lembah!"
                                else -> "Dasar Gua Kristal! Sumber Bijih Emas & Kristal Lembah paling langka."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedInk
                        )
                        Spacer(modifier = Modifier.weight(1f))
                        if (floor.ladderFound && floor.floor < 5) {
                            Button(
                                onClick = onDescend,
                                colors = ButtonDefaults.buttonColors(containerColor = MeadowGreen),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("mine_descend_button")
                            ) {
                                Text("Turun ke Lantai ${floor.floor + 1}")
                            }
                        }
                        OutlinedButton(
                            onClick = onResetFloor,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                        ) {
                            Text("Segarkan Lantai 1")
                        }
                    }
                }
            }
        } else {
            // Blacksmith Forge Header + Tool Upgrades & Automatic Sprinklers
            val upgradableTools = listOf(
                Triple("HOE", "Cangkul", "Mencangkul lebih banyak petak sekaligus"),
                Triple("WATERING_CAN", "Gembor", "Menyiram banyak petak sekaligus secara efisien"),
                Triple("AXE", "Kapak", "Menebang pohon lebih cepat & hasil Kayu melimpah"),
                Triple("PICKAXE", "Beliung", "Memecah batu keras di Gua Tambang 2x lebih cepat")
            )
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                item(key = "blacksmith_forge_banner") {
                    Surface(
                        color = Color(0xFF332622),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(68.dp)
                            .border(2.dp, WarmTimber, RoundedCornerShape(14.dp))
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Canvas(modifier = Modifier.size(width = 74.dp, height = 52.dp)) {
                                // Glowing stone forge hearth
                                drawRoundRect(Color(0xFF5A5250), Offset(4f, 6f), Size(38f, 40f), CornerRadius(6f, 6f))
                                drawCircle(Color(0xFFFF6E24), 11f, Offset(23f, 32f))
                                drawCircle(Color(0xFFFFD54F), 6f, Offset(23f, 33f))
                                // Heavy iron anvil
                                drawRoundRect(Color(0xFF7B858E), Offset(44f, 24f), Size(26f, 10f), CornerRadius(3f, 3f))
                                drawRect(Color(0xFF586068), Offset(50f, 34f), Size(14f, 12f))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Tungku Pandai Besi & Bengkel Irigasi", style = MaterialTheme.typography.titleMedium, color = CreamParchment)
                                Text("Tempa alat bertani & rakit sprinkler otomatis dari bijih gua.", style = MaterialTheme.typography.bodySmall, color = Color(0xFFE6C89F))
                            }
                        }
                    }
                }

                items(upgradableTools, key = { it.first }) { (key, title, desc) ->
                    val lv = (state.toolLevels[key] ?: 1).coerceIn(1, 4)
                    val nextCost = GameCatalog.toolUpgradeCost(lv)
                    val oreItemId = nextCost?.oreId ?: "gold_ore"
                    val oreColor = GameCatalog.items[oreItemId]?.accentColor ?: SunGold
                    Surface(
                        color = WarmParchment,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, DividerWood, RoundedCornerShape(14.dp))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ItemArtworkIcon(
                                itemId = oreItemId,
                                accentColor = oreColor,
                                modifier = Modifier.size(34.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "$title ${GameCatalog.toolTierName(lv)} (Lv $lv/4)",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = InkBrown
                                )
                                Text(
                                    text = nextCost?.let {
                                        val oreName = GameCatalog.items[it.oreId]?.name ?: it.oreId
                                        "Berikutnya (${it.tierName}): ${it.benefit} • Butuh ${it.goldCost}G + ${it.oreQty}x $oreName"
                                    } ?: "Tingkat Emas Maksimal! $desc",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MutedInk
                                )
                            }
                            if (nextCost != null) {
                                val hasGold = state.gold >= nextCost.goldCost
                                val hasOre = (state.inventory[nextCost.oreId] ?: 0) >= nextCost.oreQty
                                Button(
                                    onClick = { onUpgradeTool(key) },
                                    enabled = hasGold && hasOre,
                                    colors = ButtonDefaults.buttonColors(containerColor = MeadowGreen),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("upgrade_tool_${key.lowercase()}")
                                ) {
                                    Text("Tempa Lv ${nextCost.nextLevel}")
                                }
                            } else {
                                Text("Maksimal ★", style = MaterialTheme.typography.labelLarge, color = SunGold)
                            }
                        }
                    }
                }

                item(key = "sprinkler_craft_header") {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Rakit Irigasi Sprinkler Otomatis",
                        style = MaterialTheme.typography.titleMedium,
                        color = InkBrown
                    )
                }

                item(key = "craft_sprinkler_1") {
                    val hasRes = state.gold >= 120 && (state.inventory["wood"] ?: 0) >= 4 && (state.inventory["copper_ore"] ?: 0) >= 3
                    val ownedCount = state.inventory["sprinkler_basic"] ?: 0
                    Surface(
                        color = WarmParchment,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, DividerWood, RoundedCornerShape(14.dp))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ItemArtworkIcon(
                                itemId = "sprinkler_basic",
                                accentColor = Color(0xFFD67C43),
                                modifier = Modifier.size(36.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "Sprinkler Otomatis Lv1 (Di Tas: $ownedCount)",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = InkBrown
                                )
                                Text(
                                    "Menyiram 4 petak sekitar otomatis tanpa genangan • Butuh 120G + 4x Kayu + 3x Bijih Tembaga",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MutedInk
                                )
                            }
                            Button(
                                onClick = { onCraftSprinkler(1) },
                                enabled = hasRes,
                                colors = ButtonDefaults.buttonColors(containerColor = MeadowGreen),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("craft_sprinkler_1")
                            ) {
                                Text("Rakit Lv1")
                            }
                        }
                    }
                }

                item(key = "craft_sprinkler_2") {
                    val hasRes = state.gold >= 280 && (state.inventory["wood"] ?: 0) >= 6 && (state.inventory["gold_ore"] ?: 0) >= 2
                    val ownedCount = state.inventory["sprinkler_gold"] ?: 0
                    Surface(
                        color = WarmParchment,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, SunGold, RoundedCornerShape(14.dp))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ItemArtworkIcon(
                                itemId = "sprinkler_gold",
                                accentColor = SunGold,
                                modifier = Modifier.size(36.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "Sprinkler Emas 3x3 (Di Tas: $ownedCount)",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = InkBrown
                                )
                                Text(
                                    "Menyiram area penuh 3x3 (8 petak) otomatis • Butuh 280G + 6x Kayu + 2x Bijih Emas",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MutedInk
                                )
                            }
                            Button(
                                onClick = { onCraftSprinkler(2) },
                                enabled = hasRes,
                                colors = ButtonDefaults.buttonColors(containerColor = WarmTimber),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("craft_sprinkler_2")
                            ) {
                                Text("Rakit 3x3")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun QuestsAndFestivalOverlay(
    state: GameWorldUiState,
    onCompleteQuest: (DailyQuestDef) -> Unit,
    onJoinFestival: (String?) -> Unit,
    onClose: () -> Unit
) {
    val isFestDay = GameCatalog.isFestivalDay(state.day)
    var tab by remember(isFestDay) { mutableIntStateOf(if (isFestDay) 1 else 0) }
    val quests = remember(state.day, state.season) { GameCatalog.dailyQuestsForDay(state.day, state.season) }
    val fest = remember(state.season) { GameCatalog.festivalForSeason(state.season) }
    val nextFestIn = if (isFestDay) 0 else (5 - (state.day % 5))

    RusticOverlayShell(
        title = "Misi Harian & Festival Musiman",
        subtitle = "Hari ${state.day} (${state.season.label}) • Piala Festival: ${state.festivalWins} 🏆",
        onClose = onClose
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(0 to "Misi Harian Warga (3)", 1 to if (isFestDay) "Festival Hari Ini! ★" else "Festival Musiman").forEach { (idx, label) ->
                val active = tab == idx
                Surface(
                    onClick = { tab = idx },
                    color = if (active) MeadowGreen else WarmParchment,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp)) {
                        Text(label, style = MaterialTheme.typography.labelLarge, color = if (active) Color.White else InkBrown)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (tab == 0) {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(quests, key = { it.id }) { q ->
                    val done = q.id in state.completedQuestIds
                    val owned = state.inventory[q.requiredItemId] ?: 0
                    val reqName = GameCatalog.items[q.requiredItemId]?.name ?: q.requiredItemId
                    val rewardName = GameCatalog.items[q.rewardItemId]?.name ?: q.rewardItemId

                    Surface(
                        color = WarmParchment,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, if (done) MeadowGreen else DividerWood, RoundedCornerShape(14.dp))
                    ) {
                        val reqAccent = GameCatalog.items[q.requiredItemId]?.accentColor ?: MeadowGreen
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ItemArtworkIcon(
                                itemId = q.requiredItemId,
                                accentColor = reqAccent,
                                modifier = Modifier.size(34.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${q.title} — ${q.npcName}", style = MaterialTheme.typography.titleMedium, color = InkBrown)
                                Text(
                                    "Minta: ${q.requiredQty}x $reqName (Punya: $owned) • Hadiah: +${q.rewardGold}G, ${q.rewardItemQty}x $rewardName & +3 Hati ♥",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MutedInk
                                )
                            }
                            if (done) {
                                Text("Selesai ✓", style = MaterialTheme.typography.labelLarge, color = MeadowGreen)
                            } else {
                                Button(
                                    onClick = { onCompleteQuest(q) },
                                    enabled = owned >= q.requiredQty,
                                    colors = ButtonDefaults.buttonColors(containerColor = MeadowGreen),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text("Serahkan")
                                }
                            }
                        }
                    }
                }
            }
        } else {
            val attended = state.lastFestivalDayAttended == state.day
            val eligibleItems = remember(state.inventory, fest.requiredCategory) {
                val cat = fest.requiredCategory
                if (cat == null) emptyList()
                else state.inventory.entries
                    .filter { it.value > 0 }
                    .mapNotNull { (id, qty) -> GameCatalog.items[id]?.let { it to qty } }
                    .filter { (def, _) -> def.category == cat }
            }
            var selectedItemId by remember(eligibleItems) { mutableStateOf(eligibleItems.firstOrNull()?.first?.id) }

            Surface(
                color = WarmParchment,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(2.dp, SunGold, RoundedCornerShape(16.dp))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Alun-Alun Festival Stage Canvas Banner
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(82.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .border(1.5.dp, WarmTimber, RoundedCornerShape(12.dp))
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val w = size.width
                            val h = size.height
                            val skyCols = when (state.season) {
                                Season.SEMI -> listOf(Color(0xFF81D4FA), Color(0xFFFFE4EC))
                                Season.PANAS -> listOf(Color(0xFF42A5F5), Color(0xFFFFECB3))
                                Season.GUGUR -> listOf(Color(0xFFE58A4E), Color(0xFFFFD59E))
                                Season.HUJAN -> listOf(Color(0xFF283E56), Color(0xFF4E6B8A))
                                Season.DINGIN -> listOf(Color(0xFF3E6385), Color(0xFFD6EEF8))
                            }
                            drawRect(Brush.verticalGradient(skyCols))
                            // Wooden plaza stage base
                            drawRect(Color(0xFF7D4B28), Offset(0f, h * 0.68f), Size(w, h * 0.32f))
                            drawRect(Color(0xFFB37A48), Offset(0f, h * 0.64f), Size(w, h * 0.08f))
                            // Stage posts & festival pennant bunting
                            drawRect(Color(0xFF5A3118), Offset(w * 0.06f, 0f), Size(10f, h * 0.72f))
                            drawRect(Color(0xFF5A3118), Offset(w * 0.94f - 10f, 0f), Size(10f, h * 0.72f))
                            val flags = listOf(BerryRed, SunGold, MeadowGreen, SkyCerulean, BerryRed, SunGold, MeadowGreen, SkyCerulean, BerryRed, SunGold)
                            for (i in flags.indices) {
                                val fx = w * (0.09f + i * 0.085f)
                                val fy = h * 0.12f + kotlin.math.sin(i * 0.45f) * 6f
                                val pen = Path().apply {
                                    moveTo(fx, fy)
                                    lineTo(fx + w * 0.07f, fy)
                                    lineTo(fx + w * 0.035f, fy + 20f)
                                    close()
                                }
                                drawPath(pen, flags[i])
                            }
                            // Glowing paper lanterns on stage
                            for (lx in listOf(0.16f, 0.36f, 0.64f, 0.84f)) {
                                drawCircle(Color(0x44FFD54F), 15f, Offset(w * lx, h * 0.46f))
                                drawOval(Color(0xFFFFB74D), Offset(w * lx - 7f, h * 0.38f), Size(14f, 16f))
                            }
                            // Golden festival trophy pedestal center
                            drawRoundRect(Color(0xFFF4CE6A), Offset(w * 0.47f, h * 0.44f), Size(w * 0.06f, h * 0.22f), CornerRadius(6f, 6f))
                        }
                        Surface(
                            color = DarkTimber.copy(alpha = 0.78f),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(8.dp)
                        ) {
                            Text(
                                text = "Panggung Alun-Alun • ${state.season.label}",
                                style = MaterialTheme.typography.labelSmall,
                                color = CreamParchment,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Text(fest.title, style = MaterialTheme.typography.titleLarge, color = InkBrown)
                    Text(fest.description, style = MaterialTheme.typography.bodyMedium, color = MutedInk)
                    val prizeName = GameCatalog.items[fest.prizeItemId]?.name ?: fest.prizeItemId
                    val prizeColor = GameCatalog.items[fest.prizeItemId]?.accentColor ?: SunGold
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ItemArtworkIcon(itemId = fest.prizeItemId, accentColor = prizeColor, modifier = Modifier.size(28.dp))
                        Text(
                            "Hadiah Utama: +${fest.prizeGold} G • ${fest.prizeItemQty}x $prizeName • Tenaga Penuh • +2 Hati Semua Warga",
                            style = MaterialTheme.typography.labelLarge,
                            color = WarmTimber
                        )
                    }

                    if (!isFestDay) {
                        Text(
                            "Festival berikutnya diadakan $nextFestIn hari lagi (setiap Hari ke-5, 10, 15...). Siapkan hasil terbaikmu!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MeadowGreen
                        )
                    } else if (attended) {
                        Text("Kamu sudah merayakan ${fest.title} hari ini! 🏆", style = MaterialTheme.typography.titleMedium, color = MeadowGreen)
                    } else {
                        if (fest.requiredCategory != null) {
                            if (eligibleItems.isEmpty()) {
                                Text(
                                    "Bawa minimal 1 item kategori ${fest.requiredCategory.label} di tas untuk ikut lomba!",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = BerryRed
                                )
                            } else {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(eligibleItems, key = { it.first.id }) { (def, qty) ->
                                        val chosen = selectedItemId == def.id
                                        Surface(
                                            onClick = { selectedItemId = def.id },
                                            color = if (chosen) SunGold else CreamParchment,
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .border(1.dp, WarmTimber, RoundedCornerShape(10.dp))
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                modifier = Modifier.padding(horizontal = 10.dp)
                                            ) {
                                                ItemArtworkIcon(def.id, def.accentColor, modifier = Modifier.size(26.dp))
                                                Text("${def.name} (x$qty)", color = InkBrown, style = MaterialTheme.typography.labelLarge)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Button(
                            onClick = { onJoinFestival(selectedItemId) },
                            enabled = fest.requiredCategory == null || selectedItemId != null,
                            colors = ButtonDefaults.buttonColors(containerColor = MeadowGreen),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("join_festival_button")
                        ) {
                            Icon(Icons.Rounded.EmojiEvents, null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Ikut ${fest.title} Sekarang!")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FriendFarmVisitOverlay(
    state: GameWorldUiState,
    currentUserId: String?,
    isOfflineMode: Boolean,
    onWaterFriend: () -> Unit,
    onSendGift: (String) -> Unit,
    onClose: () -> Unit
) {
    val friend = state.visitingFriend ?: return
    val isSelf = friend.userId == currentUserId
    val giftables = state.inventory.entries
        .filter { it.value > 0 && !it.key.startsWith("seed_") && it.key != "feed" && it.key != "blue_feather" }
        .mapNotNull { (id, qty) -> GameCatalog.items[id]?.let { it to qty } }

    RusticOverlayShell(
        title = "Kunjungan Kebun ${friend.farmerName}",
        subtitle = "Hari ${friend.day} • Musim ${friend.season} • Rumah Lv ${friend.houseLevel} • Kandang Lv ${friend.barnLevel} • Ternak ${friend.animalsCount}" +
            if (friend.spouseName.isNotBlank()) " • Pasangan: ${friend.spouseName} ♥" else "",
        onClose = onClose
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Live 3D-style Friend Farm Postcard
            Box(
                modifier = Modifier
                    .weight(1.1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(16.dp))
                    .border(2.dp, WarmTimber, RoundedCornerShape(16.dp))
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    // Sky gradient by friend's season
                    val skyTop = when (friend.season) {
                        "PANAS" -> Color(0xFF4CAEE3)
                        "GUGUR" -> Color(0xFFE0A463)
                        "HUJAN" -> Color(0xFF6B8599)
                        else -> Color(0xFF72C6F2)
                    }
                    drawRect(Brush.verticalGradient(listOf(skyTop, Color(0xFFD8F0FF))), size = Size(w, h * 0.45f))
                    // Hills
                    drawOval(Color(0xFF5FA657), Offset(-w * 0.1f, h * 0.30f), Size(w * 0.7f, h * 0.35f))
                    drawOval(Color(0xFF4D9146), Offset(w * 0.35f, h * 0.28f), Size(w * 0.75f, h * 0.38f))
                    // Meadow ground
                    drawRect(Color(0xFF78BC5A), Offset(0f, h * 0.45f), Size(w, h * 0.55f))

                    // Friend's Farmhouse scaled by houseLevel
                    val houseW = w * (0.24f + friend.houseLevel * 0.03f)
                    val houseH = h * (0.22f + friend.houseLevel * 0.02f)
                    drawRoundRect(Color(0xFFF5E6CA), Offset(w * 0.12f, h * 0.36f), Size(houseW, houseH), CornerRadius(8f, 8f))
                    drawRoundRect(Color(0xFFC44D34), Offset(w * 0.09f, h * 0.28f), Size(houseW + w * 0.06f, h * 0.11f), CornerRadius(8f, 8f))

                    // Friend's Barn
                    drawRoundRect(Color(0xFFB33B2E), Offset(w * 0.64f, h * 0.38f), Size(w * 0.24f, h * 0.20f), CornerRadius(8f, 8f))

                    // Friend's Planted Crop Plots
                    val plotCount = friend.plantedCount.toInt().coerceIn(3, 12)
                    for (i in 0 until plotCount) {
                        val col = i % 6
                        val row = i / 6
                        val px = w * 0.14f + col * (w * 0.11f)
                        val py = h * 0.66f + row * (h * 0.13f)
                        drawRoundRect(Color(0xFF7E512A), Offset(px, py), Size(w * 0.09f, h * 0.09f), CornerRadius(6f, 6f))
                        drawCircle(Color(0xFF49A847), radius = 8f, center = Offset(px + w * 0.045f, py + h * 0.04f))
                    }
                }

                // Bottom info ribbon on postcard
                Surface(
                    color = DarkTimber.copy(alpha = 0.80f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(10.dp)
                ) {
                    Text(
                        text = "Furnitur: ${friend.furnitureCount} • Tanaman Aktif: ${friend.plantedCount} • Gold: ${friend.gold} G",
                        style = MaterialTheme.typography.labelMedium,
                        color = CreamParchment,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            // Co-op Actions Panel
            Column(
                modifier = Modifier
                    .weight(0.95f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Bantu Kebun Teman (Co-op Online)", style = MaterialTheme.typography.titleMedium, color = InkBrown)
                Text(
                    text = if (isSelf) "Ini adalah tampilan kebunmu yang dilihat petani lain di Papan Desa Online."
                    else "Bantu menyiram seluruh tanaman ${friend.farmerName} atau kirimkan hadiah hasil panen langsung ke kotak masuknya!",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MutedInk
                )

                Button(
                    onClick = onWaterFriend,
                    enabled = !isSelf && !isOfflineMode,
                    colors = ButtonDefaults.buttonColors(containerColor = SkyCerulean),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("friend_water_help_button")
                ) {
                    Icon(Icons.Rounded.WaterDrop, null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Siram Kebun Teman (+35 G)")
                }

                HorizontalDivider(color = DividerWood)
                Text("Kirim Hadiah Hasil Panen (+25 G):", style = MaterialTheme.typography.labelLarge, color = InkBrown)

                if (isSelf || isOfflineMode) {
                    Text("Kunjungi kebun petani lain saat Online untuk mengirim hadiah.", style = MaterialTheme.typography.bodySmall, color = MutedInk)
                } else if (giftables.isEmpty()) {
                    Text("Belum ada hasil panen atau masakan di tasmu untuk dikirim.", style = MaterialTheme.typography.bodySmall, color = MutedInk)
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(giftables.take(10), key = { it.first.id }) { (def, qty) ->
                            Surface(
                                color = WarmParchment,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, DividerWood, RoundedCornerShape(10.dp))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        ItemArtworkIcon(def.id, def.accentColor, modifier = Modifier.size(28.dp))
                                        Text("${def.name} (x$qty)", style = MaterialTheme.typography.bodyMedium, color = InkBrown)
                                    }
                                    Button(
                                        onClick = { onSendGift(def.id) },
                                        colors = ButtonDefaults.buttonColors(containerColor = MeadowGreen),
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Text("Kirim 1")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
