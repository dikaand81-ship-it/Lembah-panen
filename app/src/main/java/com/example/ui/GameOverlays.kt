package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.*
import com.example.render.CharacterAndAnimalRenderer.drawHarvestMoonCharacter
import com.example.ui.theme.*

@Composable
fun RusticOverlayShell(
    title: String,
    subtitle: String? = null,
    onClose: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    BackHandler(onBack = onClose)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xA820140B))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 24.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = CreamParchment,
            shape = RoundedCornerShape(20.dp),
            shadowElevation = 12.dp,
            modifier = Modifier
                .fillMaxSize()
                .border(3.dp, WarmTimber, RoundedCornerShape(20.dp))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(text = title, style = MaterialTheme.typography.titleLarge, color = InkBrown)
                        if (subtitle != null) {
                            Text(text = subtitle, style = MaterialTheme.typography.bodyMedium, color = MutedInk)
                        }
                    }
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.testTag("overlay_close_button")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Tutup", tint = WarmTimber)
                    }
                }
                HorizontalDivider(color = DividerWood, modifier = Modifier.padding(vertical = 8.dp))
                content()
            }
        }
    }
}

@Composable
fun BagOverlay(
    state: GameWorldUiState,
    onEat: (String) -> Unit,
    onSelectSeed: (String) -> Unit,
    onPlaceSprinkler: (Boolean) -> Unit = {},
    onClose: () -> Unit
) {
    var selectedCategory by remember { mutableStateOf(ItemCategory.ALL) }

    RusticOverlayShell(
        title = "Tas Penyimpanan",
        subtitle = "Tenaga: ${state.energy}/${state.maxEnergy} • Gold: ${state.gold} G",
        onClose = onClose
    ) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(ItemCategory.entries) { cat ->
                val active = cat == selectedCategory
                Surface(
                    onClick = { selectedCategory = cat },
                    color = if (active) WarmTimber else WarmParchment,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                        Text(
                            text = cat.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (active) CreamParchment else InkBrown
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(10.dp))

        val entries = state.inventory.entries
            .filter { it.value > 0 }
            .mapNotNull { (id, qty) -> GameCatalog.items[id]?.let { it to qty } }
            .filter { (def, _) -> selectedCategory == ItemCategory.ALL || def.category == selectedCategory }

        if (entries.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = "Tas masih kosong di kategori ini. Panen kebun atau kunjungi Pak Bima di Desa untuk beli benih!",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MutedInk
                )
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(entries, key = { it.first.id }) { (def, qty) ->
                    Surface(
                        color = WarmParchment,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, DividerWood, RoundedCornerShape(14.dp))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                ItemArtworkIcon(
                                    itemId = def.id,
                                    accentColor = def.accentColor,
                                    modifier = Modifier.size(38.dp)
                                )
                                Column {
                                    Text("${def.name}  x$qty", style = MaterialTheme.typography.titleMedium, color = InkBrown)
                                    Text(
                                        "${def.description} (Jual: ${def.sellPrice} G)",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MutedInk
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (def.category == ItemCategory.SEED) {
                                    Button(
                                        onClick = {
                                            onSelectSeed(def.id)
                                            onClose()
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = MeadowGreen),
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Text("Pakai")
                                    }
                                }
                                if (def.id == "sprinkler_basic" || def.id == "sprinkler_gold") {
                                    Button(
                                        onClick = { onPlaceSprinkler(def.id == "sprinkler_gold") },
                                        colors = ButtonDefaults.buttonColors(containerColor = MeadowGreen),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("bag_place_${def.id}")
                                    ) {
                                        Text("Pasang di Ladang")
                                    }
                                }
                                if (def.staminaRestore > 0) {
                                    Button(
                                        onClick = { onEat(def.id) },
                                        colors = ButtonDefaults.buttonColors(containerColor = SunGold, contentColor = InkBrown),
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Text("Makan (+${def.staminaRestore})")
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
fun ShopOverlay(
    state: GameWorldUiState,
    onBuyItem: (String, Int) -> Unit,
    onBuyAnimal: (AnimalType, String) -> Unit,
    onSellItem: (String, Int) -> Unit,
    onClose: () -> Unit
) {
    val mode = state.activeShopMode
    // Allowed tabs depend strictly on which NPC or station opened the overlay:
    // - Pak Bima (SEED_SHOP): 0 = Benih & Pakan, 2 = Jual Hasil
    // - Pak Darma (LIVESTOCK_SHOP): 1 = Beli Ternak, 3 = Beli Pakan, 2 = Jual Hasil
    // - Shipping Bin (SELL_ONLY): 2 = Jual Hasil ONLY!
    val availableTabs: List<Pair<Int, String>> = when (mode) {
        ShopMode.SEED_SHOP -> listOf(0 to "Benih, Pakan & Irigasi", 2 to "Jual Hasil Panen")
        ShopMode.LIVESTOCK_SHOP -> listOf(1 to "Beli Ternak", 3 to "Beli Pakan", 2 to "Jual Hasil")
        ShopMode.SELL_ONLY -> listOf(2 to "Jual Hasil Panen")
    }
    var tab by remember(mode) { mutableIntStateOf(availableTabs.first().first) }
    val isRainBonus = state.weather == WeatherType.HUJAN || state.weather == WeatherType.BADAI

    RusticOverlayShell(
        title = state.activeShopTitle,
        subtitle = "Gold: ${state.gold} G" + if (isRainBonus) " • Bonus Hujan +15% harga jual!" else "",
        onClose = onClose
    ) {
        if (mode == ShopMode.SELL_ONLY) {
            Surface(
                color = WarmParchment,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, SunGold, RoundedCornerShape(12.dp))
            ) {
                Text(
                    text = "Peti Kirim hanya untuk menjual hasil panen. Untuk membeli benih atau ternak, kunjungi Pak Bima atau Pak Darma di Desa Timur (titik kuning di peta mini)!",
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkBrown,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                availableTabs.forEach { (tabKey, label) ->
                    val active = tab == tabKey
                    Surface(
                        onClick = { tab = tabKey },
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
            Spacer(modifier = Modifier.height(8.dp))
        }

        // Cozy Shopkeeper Counter Banner with live animated Merchant Portrait!
        val shopkeeperNpc = remember(mode, state.npcs) {
            when (mode) {
                ShopMode.SEED_SHOP -> state.npcs.firstOrNull { it.opensShop }
                ShopMode.LIVESTOCK_SHOP -> state.npcs.firstOrNull { it.opensLivestockShop }
                ShopMode.SELL_ONLY -> state.npcs.firstOrNull { it.id == "sari" }
            }
        }
        if (mode != ShopMode.SELL_ONLY && shopkeeperNpc != null) {
            Surface(
                color = WarmParchment,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.5.dp, SunGold, RoundedCornerShape(14.dp))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFFDFC8A2))
                            .border(1.5.dp, WarmTimber, RoundedCornerShape(12.dp))
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawHarvestMoonCharacter(
                                cx = size.width * 0.5f,
                                cy = size.height * 0.94f,
                                scale = 0.88f,
                                gender = shopkeeperNpc.gender,
                                hairStyle = shopkeeperNpc.hairStyle,
                                hairColor = shopkeeperNpc.hairColor,
                                skinTone = shopkeeperNpc.skinTone,
                                outfitColor = shopkeeperNpc.outfitColor,
                                accentColor = shopkeeperNpc.accentColor,
                                hatStyle = shopkeeperNpc.hatStyle,
                                facing = FacingDir.DOWN,
                                walkPhase = 0f,
                                hopZ = 0f,
                                isBlinking = false,
                                expression = NpcExpression.HAPPY
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${shopkeeperNpc.name} — ${shopkeeperNpc.role}",
                            style = MaterialTheme.typography.titleSmall,
                            color = InkBrown
                        )
                        Text(
                            text = if (mode == ShopMode.SEED_SHOP)
                                "\"Benih segar, pakan ternak, & sprinkler irigasi siap dipakai berkebun!\""
                            else
                                "\"Ayam, sapi perah, babi truffle, & domba wol sehat siap menghuni kandangmu!\"",
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedInk
                        )
                    }
                    val bannerBmp = rememberSampledDrawableBitmap(R.drawable.img_valley_market_banner, reqWidth = 256, reqHeight = 160)
                    if (bannerBmp != null) {
                        Image(
                            bitmap = bannerBmp,
                            contentDescription = "Ilustrasi Pasar Lembah Panen",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .width(84.dp)
                                .height(52.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .border(1.dp, WarmTimber, RoundedCornerShape(10.dp))
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }

        when (tab) {
            0, 3 -> {
                val buyables = GameCatalog.items.values.filter { item ->
                    item.buyPrice > 0 && (tab == 0 || item.id == "feed")
                }
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(buyables, key = { it.id }) { item ->
                        Surface(
                            color = WarmParchment,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, DividerWood, RoundedCornerShape(14.dp))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    ItemArtworkIcon(
                                        itemId = item.id,
                                        accentColor = item.accentColor,
                                        modifier = Modifier.size(36.dp)
                                    )
                                    Column {
                                        Text("${item.name} (${item.buyPrice} G)", style = MaterialTheme.typography.titleMedium, color = InkBrown)
                                        Text(item.description, style = MaterialTheme.typography.bodyMedium, color = MutedInk)
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Button(
                                        onClick = { onBuyItem(item.id, 1) },
                                        enabled = state.gold >= item.buyPrice,
                                        colors = ButtonDefaults.buttonColors(containerColor = MeadowGreen),
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) { Text("Beli 1") }
                                    OutlinedButton(
                                        onClick = { onBuyItem(item.id, 5) },
                                        enabled = state.gold >= item.buyPrice * 5,
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) { Text("x5") }
                                }
                            }
                        }
                    }
                }
            }
            1 -> {
                var animalName by remember { mutableStateOf("") }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = animalName,
                        onValueChange = { if (it.length <= 16) animalName = it },
                        label = { Text("Nama ternak baru (opsional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(AnimalType.entries) { type ->
                            val count = state.animals.count { it.type == type }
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
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${type.label} (${type.buyPrice} G) • Dimiliki: $count", style = MaterialTheme.typography.titleMedium, color = InkBrown)
                                        Text("Menghasilkan ${type.productName} setiap hari bila diberi makan.", style = MaterialTheme.typography.bodyMedium, color = MutedInk)
                                    }
                                    Button(
                                        onClick = {
                                            onBuyAnimal(type, animalName)
                                            animalName = ""
                                        },
                                        enabled = state.gold >= type.buyPrice,
                                        colors = ButtonDefaults.buttonColors(containerColor = WarmTimber),
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Text("Beli ${type.label}")
                                    }
                                }
                            }
                        }
                    }
                }
            }
            else -> {
                val sellables = state.inventory.entries
                    .filter { it.value > 0 }
                    .mapNotNull { (id, qty) -> GameCatalog.items[id]?.let { it to qty } }
                    .filter { (def, _) -> def.sellPrice > 0 }

                if (sellables.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("Belum ada barang untuk dijual di tasmu.", style = MaterialTheme.typography.bodyLarge, color = MutedInk)
                    }
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(sellables, key = { it.first.id }) { (def, qty) ->
                            val unitPrice = if (isRainBonus) (def.sellPrice * 1.15f).toInt() else def.sellPrice
                            Surface(
                                color = WarmParchment,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, DividerWood, RoundedCornerShape(14.dp))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        ItemArtworkIcon(
                                            itemId = def.id,
                                            accentColor = def.accentColor,
                                            modifier = Modifier.size(36.dp)
                                        )
                                        Column {
                                            Text("${def.name}  x$qty", style = MaterialTheme.typography.titleMedium, color = InkBrown)
                                            Text("Harga jual: $unitPrice G / buah", style = MaterialTheme.typography.bodyMedium, color = MutedInk)
                                        }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Button(
                                            onClick = { onSellItem(def.id, 1) },
                                            colors = ButtonDefaults.buttonColors(containerColor = SunGold, contentColor = InkBrown),
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) { Text("Jual 1") }
                                        if (qty > 1) {
                                            Button(
                                                onClick = { onSellItem(def.id, qty) },
                                                colors = ButtonDefaults.buttonColors(containerColor = MeadowGreen),
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            ) { Text("Semua (${unitPrice * qty} G)") }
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
fun KitchenOverlay(
    state: GameWorldUiState,
    onCook: (RecipeDef) -> Unit,
    onClose: () -> Unit
) {
    RusticOverlayShell(
        title = "Dapur Lembah",
        subtitle = "Masak hasil kebun & ternak menjadi hidangan lezat penambah tenaga!",
        onClose = onClose
    ) {
        // Cozy Brick Hearth & Simmering Cauldron Header
        Surface(
            color = Color(0xFF472F22),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .border(2.dp, WarmTimber, RoundedCornerShape(14.dp))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Canvas(modifier = Modifier.size(44.dp)) {
                    val w = size.width
                    val h = size.height
                    drawOval(Color(0xFFFF8C24), Offset(w * 0.25f, h * 0.62f), Size(w * 0.50f, h * 0.30f))
                    drawOval(Color(0xFFFFE066), Offset(w * 0.34f, h * 0.68f), Size(w * 0.32f, h * 0.20f))
                    drawOval(Color(0xFF2B2E33), Offset(w * 0.14f, h * 0.28f), Size(w * 0.72f, h * 0.44f))
                    drawOval(Color(0xFFE88524), Offset(w * 0.24f, h * 0.33f), Size(w * 0.52f, h * 0.16f))
                    drawLine(Color(0xAAFFFFFF), Offset(w * 0.38f, h * 0.22f), Offset(w * 0.34f, h * 0.06f), 2.5f)
                    drawLine(Color(0xAAFFFFFF), Offset(w * 0.60f, h * 0.22f), Offset(w * 0.64f, h * 0.06f), 2.5f)
                }
                Column {
                    Text(
                        text = "Tungku Dapur Hangat • Masakan dibuat: ${state.dishesCooked}",
                        style = MaterialTheme.typography.titleSmall,
                        color = CreamParchment
                    )
                    Text(
                        text = "Kombinasikan hasil panen & produk ternak untuk memulihkan tenaga maksimal!",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFEAD4B4)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))

        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(GameCatalog.recipes, key = { it.id }) { recipe ->
                val canCook = recipe.ingredients.all { (id, req) -> (state.inventory[id] ?: 0) >= req }
                Surface(
                    color = WarmParchment,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, if (canCook) MeadowGreen else DividerWood, RoundedCornerShape(14.dp))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            ItemArtworkIcon(
                                itemId = recipe.resultItemId,
                                accentColor = recipe.accentColor,
                                modifier = Modifier.size(40.dp)
                            )
                            Column {
                                Text(
                                    text = "${recipe.name} (+${recipe.staminaRestore} Tenaga • Jual ${recipe.sellPrice} G)",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = InkBrown
                                )
                                Text(recipe.description, style = MaterialTheme.typography.bodyMedium, color = MutedInk)
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                recipe.ingredients.forEach { (itemId, req) ->
                                    val owned = state.inventory[itemId] ?: 0
                                    val name = GameCatalog.items[itemId]?.name ?: itemId
                                    Text(
                                        text = "$name: $owned/$req",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (owned >= req) MeadowGreen else BerryRed
                                    )
                                }
                            }
                        }
                        }
                        Button(
                            onClick = { onCook(recipe) },
                            enabled = canCook,
                            colors = ButtonDefaults.buttonColors(containerColor = MeadowGreen),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Masak")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun NpcDialogOverlay(
    dialog: ActiveDialog,
    isOfflineMode: Boolean,
    inventory: Map<String, Int>,
    spouseNpcId: String,
    houseLevel: Int,
    onAskGemini: (String) -> Unit,
    onGift: (String) -> Unit,
    onPropose: () -> Unit,
    onOpenShop: () -> Unit,
    onClose: () -> Unit
) {
    BackHandler(onBack = onClose)
    val npc = dialog.npc
    val isSpouse = spouseNpcId == npc.id
    val heartCount = (dialog.hearts / 5).coerceIn(0, 10)
    val hasBlueFeather = (inventory["blue_feather"] ?: 0) > 0
    val canShowPropose = spouseNpcId.isBlank() && (hasBlueFeather || dialog.hearts >= 35)
    var chatInput by remember { mutableStateOf("") }
    val giftableItems = inventory.entries
        .filter { it.value > 0 && !it.key.startsWith("seed_") && it.key != "feed" && it.key != "blue_feather" }
        .mapNotNull { (id, qty) -> GameCatalog.items[id]?.let { it to qty } }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x55181008))
            .clickable { onClose() }
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 24.dp, vertical = 14.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        Surface(
            color = CreamParchment,
            shape = RoundedCornerShape(20.dp),
            shadowElevation = 12.dp,
            modifier = Modifier
                .fillMaxWidth()
                .border(3.dp, WarmTimber, RoundedCornerShape(20.dp))
                .clickable(enabled = false) {}
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Live Harvest Moon chibi NPC portrait box
                Box(
                    modifier = Modifier
                        .size(92.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(WarmParchment)
                        .border(2.dp, if (isSpouse) BerryRed else DividerWood, RoundedCornerShape(16.dp))
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawHarvestMoonCharacter(
                            cx = size.width * 0.5f,
                            cy = size.height * 0.92f,
                            scale = 1.45f,
                            gender = npc.gender,
                            hairStyle = npc.hairStyle,
                            hairColor = npc.hairColor,
                            skinTone = npc.skinTone,
                            outfitColor = npc.outfitColor,
                            accentColor = npc.accentColor,
                            hatStyle = npc.hatStyle,
                            facing = FacingDir.DOWN,
                            walkPhase = 0f,
                            hopZ = 0f,
                            isBlinking = false,
                            expression = dialog.expression
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "${npc.name} • ${npc.role}" + if (isSpouse) " (Pasanganmu ♥)" else "",
                                style = MaterialTheme.typography.titleMedium,
                                color = if (isSpouse) BerryRed else InkBrown
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                repeat(10) { idx ->
                                    Icon(
                                        imageVector = Icons.Rounded.Favorite,
                                        contentDescription = null,
                                        tint = if (idx < heartCount) BerryRed else DividerWood,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "$heartCount/10",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MutedInk
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (canShowPropose) {
                                Button(
                                    onClick = onPropose,
                                    colors = ButtonDefaults.buttonColors(containerColor = BerryRed),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("npc_propose_button")
                                ) {
                                    Icon(Icons.Rounded.Favorite, null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(if (houseLevel >= 2 && hasBlueFeather) "Lamar" else "Lamar (Lv2)")
                                }
                            }
                            if (npc.opensShop || npc.opensLivestockShop) {
                                Button(
                                    onClick = onOpenShop,
                                    colors = ButtonDefaults.buttonColors(containerColor = MeadowGreen),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("npc_open_shop_button")
                                ) {
                                    Text(if (npc.opensShop) "Beli Benih" else "Beli Ternak")
                                }
                            }
                            TextButton(onClick = onClose, modifier = Modifier.heightIn(min = 48.dp)) {
                                Text("Tutup")
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))
                    Text(dialog.message, style = MaterialTheme.typography.bodyLarge, color = InkBrown)

                    if (dialog.aiError != null) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(dialog.aiError, style = MaterialTheme.typography.bodyMedium, color = BerryRed)
                    }

                    if (!isOfflineMode) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = chatInput,
                                onValueChange = { if (it.length <= 120) chatInput = it },
                                placeholder = { Text("Tanya ${npc.name} tentang kebun, cuaca, atau resep…") },
                                singleLine = true,
                                enabled = !dialog.aiLoading,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("npc_chat_input")
                            )
                            Button(
                                onClick = {
                                    val q = chatInput
                                    chatInput = ""
                                    onAskGemini(q)
                                },
                                enabled = !dialog.aiLoading,
                                colors = ButtonDefaults.buttonColors(containerColor = WarmTimber),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("npc_chat_send_button")
                            ) {
                                if (dialog.aiLoading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        color = Color.White,
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Text("Ngobrol")
                                }
                            }
                        }
                    }

                    if (giftableItems.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(giftableItems.take(6), key = { it.first.id }) { (def, _) ->
                                AssistChip(
                                    onClick = { onGift(def.id) },
                                    label = { Text("Hadiah: ${def.name}") },
                                    leadingIcon = { ItemArtworkIcon(def.id, def.accentColor, Modifier.size(20.dp)) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun VillageBoardOverlay(
    state: GameWorldUiState,
    currentUserId: String?,
    isOfflineMode: Boolean,
    boardState: BoardUiState,
    incomingVisits: List<FarmVisitDoc>,
    onSaveNow: () -> Unit,
    onClaimVisit: (FarmVisitDoc) -> Unit,
    onVisitFriend: (VillageBoardDoc) -> Unit,
    onUpgradeToOnline: () -> Unit,
    onSignOutOrExit: () -> Unit,
    onClose: () -> Unit
) {
    RusticOverlayShell(
        title = if (isOfflineMode) "Simpanan Lokal (Mode Offline)" else "Papan Petani Online & Co-op Kebun",
        subtitle = "Petani: ${state.appearance.farmerName} • Hari ${state.day} (${state.season.label}) • Rumah Lv ${state.houseLevel} • Panen: ${state.cropsHarvested}",
        onClose = onClose
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onSaveNow,
                colors = ButtonDefaults.buttonColors(containerColor = MeadowGreen),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("manual_cloud_save_button")
            ) {
                Icon(
                    imageVector = if (isOfflineMode) Icons.Rounded.Save else Icons.Rounded.CloudUpload,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (isOfflineMode) "Simpan Lokal" else "Simpan ke Cloud")
            }
            if (isOfflineMode) {
                Button(
                    onClick = onUpgradeToOnline,
                    colors = ButtonDefaults.buttonColors(containerColor = WarmTimber),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("upgrade_online_button")
                ) {
                    Icon(Icons.Rounded.CloudDone, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Sinkron Cloud")
                }
            }
            Spacer(modifier = Modifier.weight(1f))
            OutlinedButton(
                onClick = onSignOutOrExit,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = BerryRed),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("sign_out_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (isOfflineMode) "Layar Awal" else "Keluar")
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (isOfflineMode) {
            Surface(
                color = WarmParchment,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, DividerWood, RoundedCornerShape(14.dp))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("Sedang Bermain di Mode Offline", style = MaterialTheme.typography.titleMedium, color = InkBrown)
                    Text(
                        text = "Semua kebun, ternak, gua tambang, rumah, dan progres harimu disimpan langsung di perangkat tanpa internet. Kapan pun kamu ingin menyimpan ke cloud, mengunjungi kebun teman online, atau mengobrol bebas dengan warga, tekan tombol \"Sinkron Cloud\" untuk masuk dengan Google.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedInk
                    )
                }
            }
            return@RusticOverlayShell
        }

        // Incoming Co-op Visits / Gifts Mailbox
        if (incomingVisits.isNotEmpty()) {
            Text("Kotak Masuk Kunjungan & Hadiah Teman (${incomingVisits.size})", style = MaterialTheme.typography.titleSmall, color = MeadowGreen)
            Spacer(modifier = Modifier.height(4.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(incomingVisits, key = { it.id }) { visit ->
                    Surface(
                        color = WarmParchment,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.border(1.5.dp, SunGold, RoundedCornerShape(12.dp))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val desc = if (visit.actionType == "WATER_HELP") {
                                "${visit.visitorName} menyiram kebunmu!"
                            } else {
                                val itemName = GameCatalog.items[visit.giftItemId]?.name ?: visit.giftItemId
                                "${visit.visitorName} kirim ${visit.giftQty}x $itemName"
                            }
                            Text(desc, style = MaterialTheme.typography.bodySmall, color = InkBrown)
                            Button(
                                onClick = { onClaimVisit(visit) },
                                colors = ButtonDefaults.buttonColors(containerColor = MeadowGreen),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text("Klaim")
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }

        Text("Komunitas Petani Lembah Panen (Ketuk Kunjungi untuk Co-op!)", style = MaterialTheme.typography.titleMedium, color = InkBrown)
        Spacer(modifier = Modifier.height(6.dp))

        when (boardState) {
            is BoardUiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = MeadowGreen)
                }
            }
            is BoardUiState.Error -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(boardState.message, color = BerryRed, style = MaterialTheme.typography.bodyLarge)
                }
            }
            is BoardUiState.Success -> {
                if (boardState.entries.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("Simpan progresmu ke cloud agar muncul di Papan Petani Desa!", color = MutedInk)
                    }
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(boardState.entries, key = { it.id.ifBlank { it.userId } }) { entry ->
                            val isSelf = entry.userId == currentUserId
                            Surface(
                                color = WarmParchment,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, if (isSelf) MeadowGreen else DividerWood, RoundedCornerShape(12.dp))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${entry.farmerName} (${if (entry.gender == "GIRL") "Cewe" else "Cowo"})" +
                                                if (isSelf) " • Kebunmu" else "",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = InkBrown
                                        )
                                        Text(
                                            text = "Hari ${entry.day} • ${entry.season} • Rumah Lv${entry.houseLevel} • Ternak ${entry.animalsCount} • ${entry.gold} G",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MutedInk
                                        )
                                    }
                                    Button(
                                        onClick = { onVisitFriend(entry) },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (isSelf) WarmTimber else MeadowGreen
                                        ),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("visit_friend_${entry.userId}")
                                    ) {
                                        Icon(Icons.Rounded.Home, null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(if (isSelf) "Lihat" else "Kunjungi")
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
fun MenuOverlay(
    state: GameWorldUiState,
    isOfflineMode: Boolean,
    incomingVisitsCount: Int,
    onToggleCamera: () -> Unit,
    onToggleAudio: () -> Unit,
    onCycleGraphicsQuality: () -> Unit = {},
    onSaveNow: () -> Unit,
    onSleepNextDay: () -> Unit,
    onOpenOverlay: (ActiveOverlay) -> Unit,
    onSignOutOrExit: () -> Unit,
    onClose: () -> Unit
) {
    val hasUnclaimedTrophy = remember(state.claimedTrophyIds, state.cropsHarvested, state.dishesCooked, state.itemsCrafted, state.animals.size, state.dogAffection, state.npcHearts, state.toolLevels, state.festivalWins, state.houseLevel, state.ownedFurniture.size) {
        GameCatalog.trophies.any { it.id !in state.claimedTrophyIds && isTrophyUnlocked(it.id, state) }
    }
    RusticOverlayShell(
        title = "Menu Permainan",
        subtitle = "Petani ${state.appearance.farmerName} • Hari ${state.day} (${state.season.label}) • ${state.gold} G",
        onClose = onClose
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    MenuActionTile(
                        icon = if (state.isFirstPerson) Icons.Rounded.Visibility else Icons.Rounded.ViewInAr,
                        title = if (state.isFirstPerson) "Kamera: Orang Pertama (FPS)" else "Kamera: Orang Ketiga (3D)",
                        subtitle = "Ketuk untuk mengganti sudut pandang",
                        accent = MeadowGreen,
                        tag = "menu_toggle_camera_button",
                        onClick = onToggleCamera
                    )
                }
                item {
                    MenuActionTile(
                        icon = if (state.audioMuted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
                        title = if (state.audioMuted) "Musik & Suara: Mati" else "Musik & Suara: Aktif",
                        subtitle = "Atur suara latar lembah",
                        accent = WarmTimber,
                        tag = "hud_audio_toggle_button",
                        onClick = onToggleAudio
                    )
                }
                item {
                    MenuActionTile(
                        icon = Icons.Rounded.Speed,
                        title = "Grafis: ${state.graphicsQuality.label}",
                        subtitle = state.graphicsQuality.subtitle,
                        accent = if (state.graphicsQuality == GraphicsQuality.LOW_RAM) MeadowGreen else WarmTimber,
                        tag = "menu_graphics_quality_button",
                        onClick = onCycleGraphicsQuality
                    )
                }
                item {
                    MenuActionTile(
                        icon = if (isOfflineMode) Icons.Rounded.Save else Icons.Rounded.CloudUpload,
                        title = if (isOfflineMode) "Simpan Lokal" else "Simpan ke Cloud",
                        subtitle = when (state.cloudSyncStatus) {
                            CloudSyncStatus.SAVING -> "Sedang menyimpan…"
                            CloudSyncStatus.ERROR -> "Gagal sinkron, ketuk untuk coba lagi"
                            else -> "Simpan progres kebunmu sekarang"
                        },
                        accent = MeadowGreen,
                        tag = "hud_cloud_save_button",
                        onClick = {
                            onSaveNow()
                            onClose()
                        }
                    )
                }
                item {
                    MenuActionTile(
                        icon = Icons.Rounded.Bedtime,
                        title = "Istirahat & Hari Berikutnya",
                        subtitle = "Akhiri hari ini & segarkan kebun esok pagi",
                        accent = WarmTimber,
                        tag = "hud_sleep_button",
                        onClick = onSleepNextDay
                    )
                }
                item {
                    MenuActionTile(
                        icon = Icons.AutoMirrored.Rounded.Logout,
                        title = if (isOfflineMode) "Kembali ke Layar Awal" else "Keluar Akun",
                        subtitle = "Simpan otomatis lalu kembali ke layar pembuka",
                        accent = BerryRed,
                        tag = "menu_sign_out_button",
                        onClick = onSignOutOrExit
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    MenuActionTile(
                        icon = Icons.Rounded.Groups,
                        title = if (incomingVisitsCount > 0) "Papan Desa & Co-op ($incomingVisitsCount)" else "Papan Desa & Co-op",
                        subtitle = "Kunjungi kebun teman & kelola mode online",
                        accent = if (incomingVisitsCount > 0) BerryRed else WarmTimber,
                        tag = "hud_village_board_button",
                        onClick = { onOpenOverlay(ActiveOverlay.VILLAGE_BOARD) }
                    )
                }
                item {
                    MenuActionTile(
                        icon = Icons.Rounded.WorkspacePremium,
                        title = if (hasUnclaimedTrophy) "Galeri Piala (Baru!)" else "Galeri Piala",
                        subtitle = "Klaim hadiah pencapaian bertani",
                        accent = if (hasUnclaimedTrophy) SunGold else WarmTimber,
                        tag = "hud_trophies_button",
                        onClick = { onOpenOverlay(ActiveOverlay.TROPHIES) }
                    )
                }
                item {
                    MenuActionTile(
                        icon = Icons.Rounded.Checkroom,
                        title = "Kostum & Penampilan",
                        subtitle = "Ubah topi, baju, dan warna rambut",
                        accent = WarmTimber,
                        tag = "hud_wardrobe_button",
                        onClick = { onOpenOverlay(ActiveOverlay.WARDROBE) }
                    )
                }
                item {
                    MenuActionTile(
                        icon = Icons.Rounded.SoupKitchen,
                        title = "Dapur & Resep",
                        subtitle = "Masak hidangan penambah tenaga",
                        accent = WarmTimber,
                        tag = "hud_kitchen_button",
                        onClick = { onOpenOverlay(ActiveOverlay.KITCHEN) }
                    )
                }
                item {
                    MenuActionTile(
                        icon = Icons.Rounded.MenuBook,
                        title = "Buku Panduan Lembah",
                        subtitle = "Tips bertani, tambang, dan musim",
                        accent = WarmTimber,
                        tag = "hud_guide_button",
                        onClick = { onOpenOverlay(ActiveOverlay.GUIDE) }
                    )
                }
            }
        }
    }
}

@Composable
private fun MenuActionTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    tag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = WarmParchment,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 54.dp)
            .border(1.5.dp, DividerWood, RoundedCornerShape(14.dp))
            .testTag(tag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = InkBrown)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MutedInk, maxLines = 1)
            }
        }
    }
}
