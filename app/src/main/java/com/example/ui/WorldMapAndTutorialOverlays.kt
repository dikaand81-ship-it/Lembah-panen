package com.example.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.*
import com.example.engine.WorldConfig
import com.example.ui.theme.*
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun WorldMapOverlay(
    state: GameWorldUiState,
    onFastTravel: (Float, Float, String) -> Unit = { _, _, _ -> },
    onClose: () -> Unit
) {
    val region = WorldConfig.regionNameAt(state.player.x, state.player.y)
    val sprinklerCount = state.plots.count { it.sprinklerLevel > 0 }
    val cropCount = state.plots.count { it.cropId.isNotEmpty() }
    val floodPct = (state.riverFloodLevel * 100).toInt().coerceIn(0, 100)

    RusticOverlayShell(
        title = "Peta Lengkap Lembah Panen",
        subtitle = "Lokasi: $region • ${state.season.label} (Hari ${state.day}) • Tanaman: $cropCount • Sprinkler: $sprinklerCount",
        onClose = onClose
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .testTag("world_map_overlay"),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Left: Full-Valley Interactive Vector Map
            Box(
                modifier = Modifier
                    .weight(1.45f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(16.dp))
                    .border(2.5.dp, WarmTimber, RoundedCornerShape(16.dp))
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val sx = size.width / WorldConfig.WORLD_W
                    val sy = size.height / WorldConfig.WORLD_H

                    val meadowCol = when (state.season) {
                        Season.SEMI -> Color(0xFF77BD5C)
                        Season.PANAS -> Color(0xFF5FA648)
                        Season.GUGUR -> Color(0xFFC2994A)
                        Season.HUJAN -> Color(0xFF538E63)
                        Season.DINGIN -> Color(0xFFDCEEF7)
                    }
                    val hillCol = when (state.season) {
                        Season.DINGIN -> Color(0xFFC2DCEB)
                        Season.GUGUR -> Color(0xFF9C7B48)
                        else -> Color(0xFF5C9674)
                    }

                    // Meadow, northern alpine ridge & towering Eastern Mountain Range
                    drawRect(meadowCol)
                    drawRect(hillCol, Offset.Zero, Size(size.width, WorldConfig.VALLEY_TOP_Y * sy))
                    drawRect(
                        color = if (state.season == Season.DINGIN) Color(0xFFB3CFE0) else Color(0xFF5E876D),
                        topLeft = Offset(5050f * sx, 0f),
                        size = Size((WorldConfig.WORLD_W - 5050f) * sx, size.height)
                    )
                    // Snow-capped mountain peak triangles on East Summit & North Ridge
                    for ((px, py, pw) in listOf(
                        Triple(WorldConfig.mountainSummitPos.first, WorldConfig.mountainSummitPos.second, 460f),
                        Triple(6350f, 1850f, 420f),
                        Triple(5560f, 620f, 380f),
                        Triple(WorldConfig.mountainNorthPeakPos.first, WorldConfig.mountainNorthPeakPos.second, 360f)
                    )) {
                        val peak = Path().apply {
                            moveTo((px - pw * 0.5f) * sx, (py + pw * 0.25f) * sy)
                            lineTo(px * sx, (py - pw * 0.25f) * sy)
                            lineTo((px + pw * 0.5f) * sx, (py + pw * 0.25f) * sy)
                            close()
                        }
                        drawPath(peak, Color(0xFF7D908C))
                        val cap = Path().apply {
                            moveTo((px - pw * 0.22f) * sx, (py - pw * 0.03f) * sy)
                            lineTo(px * sx, (py - pw * 0.25f) * sy)
                            lineTo((px + pw * 0.22f) * sx, (py - pw * 0.03f) * sy)
                            close()
                        }
                        drawPath(cap, Color(0xFFF3FAFF))
                    }

                    // Dirt roads connecting Farm -> Bridges -> Village -> Gazebo
                    val roadCol = if (state.season == Season.DINGIN) Color(0xFFB8C7D1) else Color(0xFFD8BA8B)
                    drawRoundRect(
                        roadCol,
                        Offset(380f * sx, 740f * sy),
                        Size(950f * sx, 160f * sy),
                        CornerRadius(8f, 8f)
                    )
                    drawRoundRect(
                        roadCol,
                        Offset(1300f * sx, 1140f * sy),
                        Size(3300f * sx, 130f * sy),
                        CornerRadius(8f, 8f)
                    )
                    drawRoundRect(
                        roadCol,
                        Offset(1220f * sx, 2290f * sy),
                        Size(2980f * sx, 120f * sy),
                        CornerRadius(8f, 8f)
                    )

                    // Pasture meadow & Mud Pen
                    drawRoundRect(
                        color = if (state.season == Season.DINGIN) Color(0xFFC9E2EC) else Color(0xFF8EC768),
                        topLeft = Offset(WorldConfig.pastureBounds.left * sx, WorldConfig.pastureBounds.top * sy),
                        size = Size(WorldConfig.pastureBounds.width * sx, WorldConfig.pastureBounds.height * sy),
                        cornerRadius = CornerRadius(10f, 10f)
                    )
                    drawRoundRect(
                        color = Color(0xFF7D5333),
                        topLeft = Offset(WorldConfig.pigPenRect.left * sx, WorldConfig.pigPenRect.top * sy),
                        size = Size(WorldConfig.pigPenRect.width * sx, WorldConfig.pigPenRect.height * sy),
                        cornerRadius = CornerRadius(6f, 6f)
                    )

                    // Farm 96 plots live status
                    for (plot in state.plots) {
                        val px = (WorldConfig.FARM_ORIGIN_X + plot.col * WorldConfig.PLOT_SIZE) * sx
                        val py = (WorldConfig.FARM_ORIGIN_Y + plot.row * WorldConfig.PLOT_SIZE) * sy
                        val pw = WorldConfig.PLOT_SIZE * sx
                        val ph = WorldConfig.PLOT_SIZE * sy
                        val col = when {
                            plot.puddleDepth > 0.28f -> Color(0xFF429AD4)
                            plot.tilled -> if (plot.moisture > 0.45f) Color(0xFF5D3A1F) else Color(0xFF8C5A32)
                            else -> Color(0xFF9F845D)
                        }
                        drawRect(col, Offset(px + 0.5f, py + 0.5f), Size((pw - 1f).coerceAtLeast(2f), (ph - 1f).coerceAtLeast(2f)))
                        if (plot.cropId.isNotEmpty()) {
                            drawCircle(
                                color = if (plot.stage >= 4) SunGold else Color(0xFF56CC4E),
                                radius = (pw * 0.28f).coerceAtLeast(2f),
                                center = Offset(px + pw * 0.5f, py + ph * 0.5f)
                            )
                        }
                        if (plot.sprinklerLevel > 0) {
                            drawCircle(
                                color = if (plot.sprinklerLevel >= 2) SunGold else Color(0xFF56CCF2),
                                radius = (pw * 0.36f).coerceAtLeast(3f),
                                center = Offset(px + pw * 0.5f, py + ph * 0.5f)
                            )
                        }
                    }

                    // Smooth curved winding river ribbon (zero boxy squares!)
                    val riverPath = Path().apply {
                        var ry = WorldConfig.VALLEY_TOP_Y
                        moveTo(WorldConfig.riverCenterX(ry) * sx, ry * sy)
                        while (ry <= WorldConfig.WORLD_H) {
                            lineTo(WorldConfig.riverCenterX(ry) * sx, ry * sy)
                            ry += 70f
                        }
                    }
                    val avgHalfPx = WorldConfig.riverHalfWidth(1400f, state.weather, state.riverFloodLevel) * sx * 2f
                    if (state.riverFloodLevel > 0.25f) {
                        drawPath(
                            riverPath,
                            color = Color(0x5573D2FA),
                            style = Stroke(width = avgHalfPx + 5f, cap = androidx.compose.ui.graphics.StrokeCap.Round)
                        )
                    }
                    drawPath(
                        riverPath,
                        color = Color(0xFF3A9BD4),
                        style = Stroke(width = avgHalfPx.coerceAtLeast(10f), cap = androidx.compose.ui.graphics.StrokeCap.Round)
                    )

                    // South Lily Pond & Mountain Crystal Spring Lake + Waterfall stream
                    drawOval(
                        color = Color(0xFF3A9BD4),
                        topLeft = Offset((WorldConfig.pondCenter.first - WorldConfig.POND_RX) * sx, (WorldConfig.pondCenter.second - WorldConfig.POND_RY) * sy),
                        size = Size(WorldConfig.POND_RX * 2f * sx, WorldConfig.POND_RY * 2f * sy)
                    )
                    drawOval(
                        color = Color(0xFF42C2E8),
                        topLeft = Offset((WorldConfig.mountainLakeCenter.first - WorldConfig.MOUNTAIN_LAKE_RX) * sx, (WorldConfig.mountainLakeCenter.second - WorldConfig.MOUNTAIN_LAKE_RY) * sy),
                        size = Size(WorldConfig.MOUNTAIN_LAKE_RX * 2f * sx, WorldConfig.MOUNTAIN_LAKE_RY * 2f * sy)
                    )
                    drawLine(
                        color = Color(0xFFA8F0FF),
                        start = Offset(WorldConfig.mountainWaterfallPos.first * sx, WorldConfig.mountainWaterfallPos.second * sy),
                        end = Offset(WorldConfig.mountainLakeCenter.first * sx, WorldConfig.mountainLakeCenter.second * sy),
                        strokeWidth = 6f,
                        cap = androidx.compose.ui.graphics.StrokeCap.Round
                    )

                    // Wooden Bridges
                    for (by in listOf(
                        (WorldConfig.NORTH_BRIDGE_TOP + WorldConfig.NORTH_BRIDGE_BOTTOM) * 0.5f,
                        (WorldConfig.SOUTH_BRIDGE_TOP + WorldConfig.SOUTH_BRIDGE_BOTTOM) * 0.5f
                    )) {
                        val bcx = WorldConfig.riverCenterX(by) * sx
                        drawRoundRect(Color(0xFFA86F3B), Offset(bcx - 16f, by * sy - 5f), Size(32f, 10f), CornerRadius(3f, 3f))
                    }

                    // Cobblestone Village Plaza
                    drawCircle(
                        color = if (state.season == Season.DINGIN) Color(0xFFDCE4EB) else Color(0xFFD6CCB8),
                        radius = 285f * sx,
                        center = Offset(WorldConfig.villageFountainPos.first * sx, WorldConfig.villageFountainPos.second * sy)
                    )
                    drawCircle(
                        color = Color(0xFF4FB8E6),
                        radius = 65f * sx,
                        center = Offset(WorldConfig.villageFountainPos.first * sx, WorldConfig.villageFountainPos.second * sy)
                    )

                    // Buildings as detailed footprints
                    fun drawBuildingPin(rect: androidx.compose.ui.geometry.Rect, roof: Color) {
                        drawRoundRect(
                            color = roof,
                            topLeft = Offset(rect.left * sx, rect.top * sy),
                            size = Size((rect.width * sx).coerceAtLeast(10f), (rect.height * sy).coerceAtLeast(8f)),
                            cornerRadius = CornerRadius(4f, 4f)
                        )
                        drawRoundRect(
                            color = DarkTimber,
                            topLeft = Offset(rect.left * sx, rect.top * sy),
                            size = Size((rect.width * sx).coerceAtLeast(10f), (rect.height * sy).coerceAtLeast(8f)),
                            cornerRadius = CornerRadius(4f, 4f),
                            style = Stroke(1.5f)
                        )
                    }
                    drawBuildingPin(WorldConfig.farmhouseRect, Color(0xFFC84E36))
                    drawBuildingPin(WorldConfig.redBarnRect, Color(0xFFB3382C))
                    drawBuildingPin(WorldConfig.chickenCoopRect, Color(0xFFD9873E))
                    drawBuildingPin(WorldConfig.bimaShopRect, Color(0xFF3E8C44))
                    drawBuildingPin(WorldConfig.sariBakeryRect, Color(0xFFE07A5F))
                    drawBuildingPin(WorldConfig.darmaRanchRect, Color(0xFFD49A3A))
                    drawBuildingPin(WorldConfig.eastGazeboRect, Color(0xFFE87A90))

                    // Mine Entrance & South Shrine pins
                    drawCircle(Color(0xFF282224), 10f, Offset(WorldConfig.mineEntrancePos.first * sx, WorldConfig.mineEntrancePos.second * sy))
                    drawCircle(Color(0xFF56CCF2), 6f, Offset(WorldConfig.mineEntrancePos.first * sx, WorldConfig.mineEntrancePos.second * sy))
                    drawCircle(Color(0xFFF4CE6A), 6f, Offset(WorldConfig.southShrinePos.first * sx, WorldConfig.southShrinePos.second * sy))

                    // Livestock dots
                    for (a in state.animals) {
                        val aCol = when (a.type) {
                            AnimalType.CHICKEN -> Color(0xFFFFF7D6)
                            AnimalType.COW -> Color.White
                            AnimalType.PIG -> Color(0xFFF7A3B5)
                            AnimalType.SHEEP -> Color(0xFFFFFDF0)
                        }
                        drawCircle(aCol, 3.2f, Offset(a.x * sx, a.y * sy))
                    }

                    // Pet Dog live dot
                    drawCircle(Color.White, 5.2f, Offset(state.dogX * sx, state.dogY * sy))
                    drawCircle(Color(0xFFE88D38), 3.6f, Offset(state.dogX * sx, state.dogY * sy))

                    // NPCs with Gold halos for Shopkeepers
                    for (npc in state.npcs) {
                        val isMerchant = npc.opensShop || npc.opensLivestockShop
                        val nx = npc.x * sx
                        val ny = npc.y * sy
                        if (isMerchant) {
                            drawCircle(SunGold, 8.5f, Offset(nx, ny))
                        }
                        drawCircle(npc.outfitColor, 5.5f, Offset(nx, ny))
                        drawCircle(Color.White, 5.5f, Offset(nx, ny), style = Stroke(1.5f))
                    }

                    // Farmer Live Marker + Camera View Cone
                    val px = state.player.x * sx
                    val py = state.player.y * sy
                    val dirX = -sin(state.cameraYaw)
                    val dirY = -cos(state.cameraYaw)
                    val cone = Path().apply {
                        moveTo(px, py)
                        lineTo(px + dirX * 26f - dirY * 12f, py + dirY * 26f + dirX * 12f)
                        lineTo(px + dirX * 26f + dirY * 12f, py + dirY * 26f - dirX * 12f)
                        close()
                    }
                    drawPath(cone, Color(0x66FFF4B8))
                    drawCircle(Color.White, 7.5f, Offset(px, py))
                    drawCircle(BerryRed, 5.2f, Offset(px, py))
                }

                if (state.riverFloodLevel > 0.30f) {
                    Surface(
                        color = Color(0xDD1F5D8C),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(10.dp)
                    ) {
                        Text(
                            text = "Peringatan: Sungai Meluap $floodPct%",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            // Right: Clear Map Legend & Landmark Finder
            Surface(
                color = WarmParchment,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(0.75f)
                    .fillMaxHeight()
                    .border(1.5.dp, DividerWood, RoundedCornerShape(14.dp))
            ) {
                val bima = state.npcs.firstOrNull { it.id == "bima" }
                val darma = state.npcs.firstOrNull { it.id == "darma" }
                val entries = listOf(
                    Triple(BerryRed, "Posisi Petanimu", "Saat ini di: $region"),
                    Triple(Color(0xFFE88D38), "${state.dogName} (Anjing Setia)", "Mengikuti di sekitar kebun"),
                    Triple(SunGold, "Toko Benih (Pak Bima)", bima?.let { WorldConfig.regionNameAt(it.x, it.y) } ?: "Alun-Alun Desa"),
                    Triple(Color(0xFFD49A3A), "Lapak Ternak (Pak Darma)", darma?.let { WorldConfig.regionNameAt(it.x, it.y) } ?: "Desa Timur"),
                    Triple(Color(0xFF56CCF2), "Gua Tambang & Bukit Utara", "Bukit Utara tengah — tempa alat & daki jalur puncak"),
                    Triple(Color(0xFF7FD9F5), "Pegunungan Timur & Air Terjun", "Timur jauh — daki gunung, memancing di Danau Gunung!"),
                    Triple(Color(0xFFC84E36), "Rumah & Kandang Ternak", "Barat-Utara — tidur, masak, rawat hewan"),
                    Triple(Color(0xFF56CC4E), "Lahan 96 Petak ($cropCount ditanam)", "$sprinklerCount petak dipasangi Sprinkler otomatis"),
                    Triple(Color(0xFF3A9BD4), "Sungai & Kolam Selatan", "Status aliran: " + if (state.riverFloodLevel > 0.30f) "Meluap $floodPct%" else "Tenang")
                )

                val destinations = listOf(
                    Triple("Kebun & Rumah", WorldConfig.farmhouseDoor.first, WorldConfig.farmhouseDoor.second + 35f),
                    Triple("Padang & Mesin Olahan", WorldConfig.artisanStationPos.first - 36f, WorldConfig.artisanStationPos.second + 38f),
                    Triple("Gua Tambang Utara", WorldConfig.mineEntrancePos.first, WorldConfig.mineEntrancePos.second + 54f),
                    Triple("Alun-Alun Desa", WorldConfig.villageFountainPos.first - 95f, WorldConfig.villageFountainPos.second + 85f),
                    Triple("Kolam Selatan", WorldConfig.pondCenter.first - 140f, WorldConfig.pondCenter.second - 95f),
                    Triple("Danau Gunung Timur", WorldConfig.mountainLakeCenter.first - 180f, WorldConfig.mountainLakeCenter.second + 90f)
                )

                LazyColumn(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item(key = "fast_travel_header") {
                        Text("Teleport Cepat", style = MaterialTheme.typography.titleMedium, color = InkBrown)
                    }
                    items(destinations, key = { "tp_${it.first}" }) { (label, tx, ty) ->
                        Button(
                            onClick = { onFastTravel(tx, ty, label) },
                            colors = ButtonDefaults.buttonColors(containerColor = WarmTimber),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("fast_travel_${label.lowercase().replace(" ", "_")}")
                        ) {
                            Icon(Icons.Rounded.Place, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(label, style = MaterialTheme.typography.labelLarge, color = CreamParchment)
                        }
                    }
                    item(key = "legend_title") {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("Legenda & Penunjuk Arah", style = MaterialTheme.typography.titleMedium, color = InkBrown)
                    }
                    items(entries, key = { it.second }) { (dotCol, title, desc) ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(CreamParchment)
                                .border(1.dp, DividerWood, RoundedCornerShape(10.dp))
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .clip(CircleShape)
                                    .background(dotCol)
                                    .border(1.5.dp, DarkTimber, CircleShape)
                            )
                            Column {
                                Text(title, style = MaterialTheme.typography.labelLarge, color = InkBrown)
                                Text(desc, style = MaterialTheme.typography.bodySmall, color = MutedInk)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FarmGuideOverlay(
    onClose: () -> Unit
) {
    val topics = listOf(
        Triple(
            "turnip",
            "1. Fisika Tanah, Hujan & Kelembapan",
            "Cangkul tanah sebelum menanam. Hari cerah mengeringkan tanah sehingga butuh Gembor/Sprinkler. Hujan deras menimbulkan genangan dan memadatkan tanah—sering menginjak petak juga memadatkan tanah (cangkul ulang agar gembur!)."
        ),
        Triple(
            "sprinkler_gold",
            "2. Irigasi Sprinkler Otomatis",
            "Masuk ke Gua Tambang Utara → tab Pandai Besi & Irigasi untuk merakit Sprinkler Lv1 (siram 4 petak) atau Sprinkler Emas 3×3 (siram 8 petak) agar tanaman selalu lembap tanpa genangan."
        ),
        Triple(
            "truffle",
            "3. Simulasi Ternak & Cuaca",
            "Ayam berjemur saat cerah, Sapi merumput & minum, dan Babi berkubang lumpur serta menggali Jamur Truffle bernilai tinggi! Saat hujan/badai, ternak berteduh di kandang."
        ),
        Triple(
            "fish_catfish",
            "4. Luapan Sungai & Memancing",
            "Hujan deras membuat sungai meluap ke tepian lembah dan meningkatkan peluang memancing Ikan Lele Lembah. Lempar kail di sungai/kolam, lalu tekan aksi segera saat pelampung tersambar!"
        ),
        Triple(
            "blue_feather",
            "5. Toko NPC, Gua Tambang & Pernikahan",
            "Benih hanya dibeli di Pak Bima dan ternak di Pak Darma. Gali bijih gua untuk menempa alat Lv4, masak masakan di dapur, ikut Festival tiap Hari ke-5, dan lamar pasangan dengan Bulu Biru di Rumah Lv2+!"
        ),
        Triple(
            "cheese",
            "6. Mesin Olahan, Pipo, Domba, TV & Piala",
            "Pelihara Domba untuk wol, olah Susu/Telur/Wol/Truffle/Daun Teh di Mesin Olahan samping kandang! Elus anjing setiamu Pipo setiap hari, tonton TV di rumah untuk prakiraan cuaca besok, dan klaim Piala Pencapaian!"
        )
    )

    RusticOverlayShell(
        title = "Buku Panduan Petani Lembah Panen",
        subtitle = "Ringkasan mekanik bertani realistis, ternak, irigasi & petualangan lembah",
        onClose = onClose
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("farm_guide_overlay"),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(topics, key = { it.first }) { (itemId, title, body) ->
                val accent = GameCatalog.items[itemId]?.accentColor ?: MeadowGreen
                Surface(
                    color = WarmParchment,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.5.dp, DividerWood, RoundedCornerShape(14.dp))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            color = CreamParchment,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .size(50.dp)
                                .border(1.5.dp, WarmTimber, RoundedCornerShape(12.dp))
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                ItemArtworkIcon(
                                    itemId = itemId,
                                    accentColor = accent,
                                    modifier = Modifier.size(38.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(title, style = MaterialTheme.typography.titleMedium, color = InkBrown)
                            Text(body, style = MaterialTheme.typography.bodySmall, color = MutedInk)
                        }
                    }
                }
            }
        }
    }
}
