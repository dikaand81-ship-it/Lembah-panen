package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Female
import androidx.compose.material.icons.rounded.Male
import androidx.compose.material.icons.rounded.RotateRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.*
import com.example.render3d.Camera3D
import com.example.render3d.Character3DMeshBuilder
import com.example.render3d.Scene3DCollector
import com.example.render3d.Vec3
import com.example.ui.theme.*
import kotlin.math.abs
import kotlin.math.sin

@Composable
fun CharacterCreatorScreen(
    initialAppearance: CharacterAppearance,
    isEditingExisting: Boolean = false,
    onDismiss: (() -> Unit)? = null,
    onConfirm: (CharacterAppearance) -> Unit
) {
    var name by remember { mutableStateOf(initialAppearance.farmerName) }
    var gender by remember { mutableStateOf(initialAppearance.gender) }
    var hairStyle by remember { mutableIntStateOf(initialAppearance.hairStyle) }
    var hairColorIndex by remember { mutableIntStateOf(initialAppearance.hairColorIndex) }
    var skinToneIndex by remember { mutableIntStateOf(initialAppearance.skinToneIndex) }
    var outfitColorIndex by remember { mutableIntStateOf(initialAppearance.outfitColorIndex) }
    var hatStyle by remember { mutableIntStateOf(initialAppearance.hatStyle) }
    var previewYaw by remember { mutableFloatStateOf(0.28f) }

    if (onDismiss != null) {
        BackHandler(onBack = onDismiss)
    }

    val anim = rememberInfiniteTransition(label = "preview_anim")
    val walkCycle by anim.animateFloat(
        initialValue = 0f,
        targetValue = 6.283f,
        animationSpec = infiniteRepeatable(tween(1500, easing = LinearEasing), RepeatMode.Restart),
        label = "walk"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xDD281B11))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 18.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = CreamParchment,
            shape = RoundedCornerShape(22.dp),
            shadowElevation = 12.dp,
            modifier = Modifier
                .fillMaxSize()
                .border(3.dp, WarmTimber, RoundedCornerShape(22.dp))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                // LEFT: Interactive 360° Rotatable True-3D Harvest Moon Farmer Stage
                Box(
                    modifier = Modifier
                        .weight(0.85f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(16.dp))
                        .border(2.dp, DividerWood, RoundedCornerShape(16.dp))
                        .pointerInput(Unit) {
                            detectHorizontalDragGestures { _, dragAmount ->
                                previewYaw -= dragAmount * 0.012f
                            }
                        }
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        // Sky + sunlit valley backdrop
                        drawRect(
                            brush = Brush.verticalGradient(
                                listOf(Color(0xFF79CDF5), Color(0xFFD8F3FF), Color(0xFF7BC45A), Color(0xFF5DA344))
                            )
                        )
                        drawCircle(Color(0xFFFFE57F), 30f, Offset(size.width * 0.18f, size.height * 0.18f))

                        val cam = Camera3D(
                            target = Vec3(0f, 36f, 0f),
                            yawRad = previewYaw,
                            pitchRad = 0.28f,
                            distance = 175f,
                            screenW = size.width,
                            screenH = size.height
                        )
                        val scene = Scene3DCollector(
                            camera = cam,
                            sunDir = Vec3(0.45f, 0.78f, 0.42f).normalized(),
                            ambientSky = Color(0xFFA8E2FF),
                            fogColor = Color(0xFFD8F3FF),
                            isEvening = false
                        )
                        // 3D Meadow Mound Pedestal
                        scene.addCylinder(0f, -10f, 0f, 44f, 40f, 10f, 16, Color(0xFF8C5A32), Color(0xFF6BB74D))
                        scene.addDisk3D(0f, 0.2f, 0f, 38f, 38f, 16, Color(0xFF78C958), depthBias = 26f)

                        Character3DMeshBuilder.addCharacter3D(
                            scene = scene,
                            wx = 0f,
                            gy = 0.2f,
                            wz = 0f,
                            yawRad = 0f,
                            gender = gender,
                            hairStyle = hairStyle,
                            hairColor = GameCatalog.hairColors[hairColorIndex],
                            skinTone = GameCatalog.skinTones[skinToneIndex],
                            outfitColor = GameCatalog.outfitColors[outfitColorIndex],
                            accentColor = SunGold,
                            hatStyle = hatStyle,
                            walkPhase = walkCycle,
                            hopZ = abs(sin(walkCycle)) * 2.2f,
                            isBlinking = walkCycle > 5.95f,
                            equippedTool = ToolType.WATERING_CAN,
                            windStrength = 0.45f,
                            time = walkCycle,
                            expression = NpcExpression.HAPPY,
                            scaleFactor = 1.15f
                        )
                        scene.flushTo(this)
                    }

                    // Top subtle 360° orbit hint
                    Surface(
                        color = DarkTimber.copy(alpha = 0.74f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Icon(Icons.Rounded.RotateRight, null, tint = SunGold, modifier = Modifier.size(15.dp))
                            Text("Geser untuk putar 3D", style = MaterialTheme.typography.labelSmall, color = CreamParchment)
                        }
                    }

                    // Character badge at bottom of preview
                    Surface(
                        color = WarmTimber.copy(alpha = 0.9f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(10.dp)
                    ) {
                        Text(
                            text = "${name.ifBlank { "Petani" }} • ${gender.label}",
                            style = MaterialTheme.typography.labelLarge,
                            color = CreamParchment,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }
                }

                // RIGHT: Simple, Clean Customization Controls
                Column(
                    modifier = Modifier
                        .weight(1.25f)
                        .fillMaxHeight()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isEditingExisting) "Ganti Kostum & Tampilan" else stringResource(R.string.create_farmer_title),
                            style = MaterialTheme.typography.titleLarge,
                            color = InkBrown
                        )
                        if (onDismiss != null) {
                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier.testTag("close_creator_button")
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Tutup", tint = WarmTimber)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Name + Gender row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = name,
                                onValueChange = { if (it.length <= 20) name = it },
                                label = { Text("Nama Petani") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("farmer_name_input")
                            )
                            GenderChip(
                                label = "Cowo",
                                selected = gender == Gender.BOY,
                                icon = Icons.Rounded.Male,
                                tag = "gender_boy_chip",
                                onClick = {
                                    gender = Gender.BOY
                                    if (name == "Nadia") name = "Raka"
                                }
                            )
                            GenderChip(
                                label = "Cewe",
                                selected = gender == Gender.GIRL,
                                icon = Icons.Rounded.Female,
                                tag = "gender_girl_chip",
                                onClick = {
                                    gender = Gender.GIRL
                                    if (name == "Raka") name = "Nadia"
                                }
                            )
                        }

                        // Hair Style selector
                        val hairNames = if (gender == Gender.BOY) GameCatalog.boyHairNames else GameCatalog.girlHairNames
                        OptionChipRow(
                            title = "Gaya Rambut",
                            labels = hairNames,
                            selectedIndex = hairStyle,
                            onSelect = { hairStyle = it }
                        )

                        // Hat / Accessory selector
                        OptionChipRow(
                            title = "Topi & Aksesori",
                            labels = GameCatalog.hatNames,
                            selectedIndex = hatStyle,
                            onSelect = { hatStyle = it }
                        )

                        // Color Swatch Rows
                        ColorSwatchRow(
                            title = "Warna Rambut",
                            colors = GameCatalog.hairColors,
                            selectedIndex = hairColorIndex,
                            onSelect = { hairColorIndex = it }
                        )
                        ColorSwatchRow(
                            title = "Warna Kulit",
                            colors = GameCatalog.skinTones,
                            selectedIndex = skinToneIndex,
                            onSelect = { skinToneIndex = it }
                        )
                        ColorSwatchRow(
                            title = "Warna Baju",
                            colors = GameCatalog.outfitColors,
                            selectedIndex = outfitColorIndex,
                            onSelect = { outfitColorIndex = it }
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Button(
                        onClick = {
                            onConfirm(
                                CharacterAppearance(
                                    farmerName = name,
                                    gender = gender,
                                    hairStyle = hairStyle,
                                    hairColorIndex = hairColorIndex,
                                    skinToneIndex = skinToneIndex,
                                    outfitColorIndex = outfitColorIndex,
                                    hatStyle = hatStyle
                                )
                            )
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MeadowGreen, contentColor = Color.White),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("confirm_character_button")
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isEditingExisting) "Simpan Kostum" else stringResource(R.string.start_farming),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GenderChip(
    label: String,
    selected: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = if (selected) MeadowGreen else WarmParchment,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .height(48.dp)
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) DeepForest else DividerWood,
                shape = RoundedCornerShape(12.dp)
            )
            .testTag(tag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) Color.White else InkBrown,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) Color.White else InkBrown
            )
        }
    }
}

@Composable
private fun OptionChipRow(
    title: String,
    labels: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(text = title, style = MaterialTheme.typography.labelSmall, color = MutedInk)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            labels.forEachIndexed { idx, label ->
                val active = idx == selectedIndex
                Surface(
                    onClick = { onSelect(idx) },
                    color = if (active) WarmTimber else WarmParchment,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .border(1.dp, if (active) DarkTimber else DividerWood, RoundedCornerShape(10.dp))
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (active) CreamParchment else InkBrown,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ColorSwatchRow(
    title: String,
    colors: List<Color>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = title, style = MaterialTheme.typography.labelSmall, color = MutedInk)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            colors.forEachIndexed { idx, col ->
                val active = idx == selectedIndex
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(col)
                        .border(
                            width = if (active) 3.dp else 1.5.dp,
                            color = if (active) InkBrown else DividerWood,
                            shape = CircleShape
                        )
                        .clickable { onSelect(idx) },
                    contentAlignment = Alignment.Center
                ) {
                    if (active) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Dipilih",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}
