package com.example.render3d

import android.graphics.Paint
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import com.example.data.*
import kotlin.math.*

/**
 * Dedicated walkable True-3D interiors for all non-farmhouse enterable buildings:
 * RED_BARN, CHICKEN_COOP, BIMA_SHOP, SARI_BAKERY, and DARMA_RANCH.
 * Uses inward one-way cutaway walls and downward ceiling so 3rd-person never occludes
 * while FPS shows rafters, hanging lanterns, and cozy skylights.
 */
object BuildingInteriors3DBuilder {

    // --- Shared Room Bounds (referenced directly by PhysicsEngine for zero desync!) ---
    const val BARN_MIN_X = 60f
    const val BARN_MAX_X = 700f
    const val BARN_MIN_Z = 60f
    const val BARN_MAX_Z = 520f
    const val BARN_H = 220f
    val BARN_SPAWN = Pair(380f, 442f)
    val BARN_EXIT_MAT = Pair(380f, 492f)
    val BARN_BOARD_POS = Pair(380f, 128f)

    const val COOP_MIN_X = 80f
    const val COOP_MAX_X = 560f
    const val COOP_MIN_Z = 80f
    const val COOP_MAX_Z = 440f
    const val COOP_H = 185f
    val COOP_SPAWN = Pair(320f, 376f)
    val COOP_EXIT_MAT = Pair(320f, 414f)
    val COOP_BOARD_POS = Pair(320f, 132f)

    const val SHOP_MIN_X = 80f
    const val SHOP_MAX_X = 600f
    const val SHOP_MIN_Z = 80f
    const val SHOP_MAX_Z = 460f
    const val SHOP_H = 198f
    val SHOP_SPAWN = Pair(340f, 392f)
    val SHOP_EXIT_MAT = Pair(340f, 434f)
    val SHOP_NPC_POS = Pair(340f, 152f)
    val SHOP_COUNTER_FRONT = Pair(340f, 238f)

    fun boundsFor(room: InteriorRoomType): FloatArray = when (room) {
        InteriorRoomType.FARMHOUSE -> floatArrayOf(
            HouseRoom3DBuilder.ROOM_MIN_X, HouseRoom3DBuilder.ROOM_MAX_X,
            HouseRoom3DBuilder.ROOM_MIN_Z, HouseRoom3DBuilder.ROOM_MAX_Z
        )
        InteriorRoomType.RED_BARN -> floatArrayOf(BARN_MIN_X, BARN_MAX_X, BARN_MIN_Z, BARN_MAX_Z)
        InteriorRoomType.CHICKEN_COOP -> floatArrayOf(COOP_MIN_X, COOP_MAX_X, COOP_MIN_Z, COOP_MAX_Z)
        InteriorRoomType.BIMA_SHOP, InteriorRoomType.SARI_BAKERY, InteriorRoomType.DARMA_RANCH ->
            floatArrayOf(SHOP_MIN_X, SHOP_MAX_X, SHOP_MIN_Z, SHOP_MAX_Z)
        InteriorRoomType.NONE -> floatArrayOf(0f, 0f, 0f, 0f)
    }

    fun spawnPosFor(room: InteriorRoomType): Pair<Float, Float> = when (room) {
        InteriorRoomType.FARMHOUSE -> Pair(340f, 405f)
        InteriorRoomType.RED_BARN -> BARN_SPAWN
        InteriorRoomType.CHICKEN_COOP -> COOP_SPAWN
        InteriorRoomType.BIMA_SHOP, InteriorRoomType.SARI_BAKERY, InteriorRoomType.DARMA_RANCH -> SHOP_SPAWN
        InteriorRoomType.NONE -> Pair(0f, 0f)
    }

    fun exitMatFor(room: InteriorRoomType): Pair<Float, Float> = when (room) {
        InteriorRoomType.FARMHOUSE -> HouseRoom3DBuilder.EXIT_MAT_POS
        InteriorRoomType.RED_BARN -> BARN_EXIT_MAT
        InteriorRoomType.CHICKEN_COOP -> COOP_EXIT_MAT
        InteriorRoomType.BIMA_SHOP, InteriorRoomType.SARI_BAKERY, InteriorRoomType.DARMA_RANCH -> SHOP_EXIT_MAT
        InteriorRoomType.NONE -> Pair(0f, 0f)
    }

    fun drawBackdrop(scope: DrawScope, room: InteriorRoomType, state: GameWorldUiState) {
        val m = state.minuteOfDay
        val isNight = m >= 1120 || m < 340
        val (topCol, botCol) = when (room) {
            InteriorRoomType.RED_BARN -> if (isNight) Color(0xFF1D1111) to Color(0xFF331C19) else Color(0xFF3A1D18) to Color(0xFF5C3126)
            InteriorRoomType.CHICKEN_COOP -> if (isNight) Color(0xFF1E1812) to Color(0xFF382A1A) else Color(0xFF42301C) to Color(0xFF6B4F2B)
            InteriorRoomType.SARI_BAKERY -> if (isNight) Color(0xFF211414) to Color(0xFF3C251F) else Color(0xFF42261E) to Color(0xFF6E4332)
            InteriorRoomType.BIMA_SHOP -> if (isNight) Color(0xFF141B19) to Color(0xFF223029) else Color(0xFF233329) to Color(0xFF3E5242)
            else -> if (isNight) Color(0xFF1B1612) to Color(0xFF31261D) else Color(0xFF3B2C1F) to Color(0xFF5E4731)
        }
        scope.drawRect(brush = Brush.verticalGradient(listOf(topCol, botCol)))
    }

    fun addInterior3D(
        scene: Scene3DCollector,
        state: GameWorldUiState,
        labelPaint: Paint,
        floatPaint: Paint
    ) {
        when (state.currentInterior) {
            InteriorRoomType.RED_BARN -> addBarnInterior(scene, state, labelPaint)
            InteriorRoomType.CHICKEN_COOP -> addCoopInterior(scene, state, labelPaint)
            InteriorRoomType.BIMA_SHOP -> addShopInterior(scene, state, "bima", "Toko Benih Bima", Color(0xFF3D7A4F), Color(0xFFD9C398), labelPaint)
            InteriorRoomType.SARI_BAKERY -> addShopInterior(scene, state, "sari", "Toko Roti Sari", Color(0xFFC85D53), Color(0xFFFFE6CC), labelPaint)
            InteriorRoomType.DARMA_RANCH -> addShopInterior(scene, state, "darma", "Lapak Ternak Darma", Color(0xFF8C5332), Color(0xFFE8D3B0), labelPaint)
            else -> Unit
        }

        // Player 3D mesh inside interior (hidden in FPS mode!)
        if (!state.isFirstPerson) {
            val pYaw = Character3DMeshBuilder.resolveYaw(state.player.vx, state.player.vy, state.player.facing)
            val ap = state.appearance
            val hairCol = GameCatalog.hairColors.getOrElse(ap.hairColorIndex) { GameCatalog.hairColors[0] }
            val skinCol = GameCatalog.skinTones.getOrElse(ap.skinToneIndex) { GameCatalog.skinTones[1] }
            val outfitCol = GameCatalog.outfitColors.getOrElse(ap.outfitColorIndex) { GameCatalog.outfitColors[0] }
            Character3DMeshBuilder.addCharacter3D(
                scene = scene,
                wx = state.player.x,
                gy = 0.2f,
                wz = state.player.y,
                yawRad = pYaw,
                gender = ap.gender,
                hairStyle = ap.hairStyle,
                hairColor = hairCol,
                skinTone = skinCol,
                outfitColor = outfitCol,
                accentColor = Color(0xFFF2C84B),
                hatStyle = ap.hatStyle,
                walkPhase = state.player.walkPhase,
                hopZ = state.player.stepHopZ,
                isBlinking = state.player.blinkTimer < 0.14f,
                equippedTool = null,
                toolSwingProgress = 0f,
                windStrength = 0f,
                time = state.worldTime,
                expression = NpcExpression.HAPPY
            )
        }

        // Floating feedback texts
        for (ft in state.floatingTexts) {
            val fProg = 1f - (ft.life / ft.maxLife)
            val proj = scene.camera.project(ft.x, 42f + fProg * 36f, ft.y) ?: continue
            val alpha = (ft.life / ft.maxLife).coerceIn(0f, 1f)
            scene.addCustom(proj.depth - 20f) {
                floatPaint.color = ft.color.copy(alpha = alpha).toArgb()
                floatPaint.textSize = (24f * proj.perspScale).coerceIn(14f, 34f)
                drawContext.canvas.nativeCanvas.drawText(ft.text, proj.sx, proj.sy, floatPaint)
            }
        }
    }

    private fun addShell(
        scene: Scene3DCollector,
        x0: Float, x1: Float, z0: Float, z1: Float, h: Float,
        floorA: Color, floorB: Color,
        wainscotCol: Color, upperWallCol: Color, trimCol: Color, ceilingCol: Color,
        plankCount: Int,
        exitPos: Pair<Float, Float>,
        isNight: Boolean
    ) {
        val cx = (x0 + x1) * 0.5f
        val cz = (z0 + z1) * 0.5f
        val roomW = x1 - x0
        val roomD = z1 - z0

        scene.addBox(cx, -14f, cz, roomW + 24f, 14f, roomD + 24f, Color(0xFF422818), floorA, stroke = Color(0x33241206), depthBias = 80f)
        val strips = if (scene.isLowRam) (plankCount / 2).coerceAtLeast(6) else plankCount
        val pw = roomW / strips
        for (i in 0 until strips) {
            val px0 = x0 + i * pw
            scene.addQuad(
                Vec3(px0, 0.25f, z1), Vec3(px0 + pw, 0.25f, z1),
                Vec3(px0 + pw, 0.25f, z0), Vec3(px0, 0.25f, z0),
                color = if (i % 2 == 0) floorA else floorB,
                strokeColor = Color(0x33402410),
                doubleSided = true,
                depthBias = 65f
            )
        }

        val wainH = 48f
        // Inward one-way cutaway walls (backface culled automatically!)
        scene.addQuad(Vec3(x0, 0f, z0), Vec3(x1, 0f, z0), Vec3(x1, wainH, z0), Vec3(x0, wainH, z0), wainscotCol, Color(0x2A301A0A), depthBias = 30f)
        scene.addQuad(Vec3(x0, wainH, z0), Vec3(x1, wainH, z0), Vec3(x1, h, z0), Vec3(x0, h, z0), upperWallCol, Color(0x22301A0A), depthBias = 30f)
        scene.addQuad(Vec3(x0, wainH - 2f, z0 + 1f), Vec3(x1, wainH - 2f, z0 + 1f), Vec3(x1, wainH + 3f, z0 + 1f), Vec3(x0, wainH + 3f, z0 + 1f), trimCol, depthBias = 26f)

        scene.addQuad(Vec3(x0, 0f, z1), Vec3(x0, 0f, z0), Vec3(x0, wainH, z0), Vec3(x0, wainH, z1), wainscotCol, Color(0x2A301A0A), depthBias = 30f)
        scene.addQuad(Vec3(x0, wainH, z1), Vec3(x0, wainH, z0), Vec3(x0, h, z0), Vec3(x0, h, z1), upperWallCol, Color(0x22301A0A), depthBias = 30f)

        scene.addQuad(Vec3(x1, 0f, z0), Vec3(x1, 0f, z1), Vec3(x1, wainH, z1), Vec3(x1, wainH, z0), wainscotCol, Color(0x2A301A0A), depthBias = 30f)
        scene.addQuad(Vec3(x1, wainH, z0), Vec3(x1, wainH, z1), Vec3(x1, h, z1), Vec3(x1, h, z0), upperWallCol, Color(0x22301A0A), depthBias = 30f)

        scene.addQuad(Vec3(x1, 0f, z1), Vec3(x0, 0f, z1), Vec3(x0, wainH, z1), Vec3(x1, wainH, z1), wainscotCol, Color(0x2A301A0A), depthBias = 30f)
        scene.addQuad(Vec3(x1, wainH, z1), Vec3(x0, wainH, z1), Vec3(x0, h, z1), Vec3(x1, h, z1), upperWallCol, Color(0x22301A0A), depthBias = 30f)

        // Corner timber pillars
        for (px in listOf(x0 + 5f, x1 - 5f)) {
            for (pz in listOf(z0 + 5f, z1 - 5f)) {
                scene.addBox(px, 0f, pz, 11f, h, 11f, trimCol, trimCol)
            }
        }

        // Ceiling (faces -Y only so invisible from above in 3rd-person, cozy overhead in FPS!)
        scene.addQuad(Vec3(x0, h, z0), Vec3(x0, h, z1), Vec3(x1, h, z1), Vec3(x1, h, z0), ceilingCol, Color(0x28402010), doubleSided = false, depthBias = 40f)
        for (i in 1..3) {
            val rx = x0 + roomW * (i / 4f)
            scene.addBox(rx, h - 8f, cz, 12f, 8f, roomD - 10f, trimCol, trimCol)
        }

        // Overhead hanging lantern
        scene.addCylinder(cx, h - 22f, cz, 2.2f, 2.2f, 22f, 6, Color(0xFF473222), null, stroke = null)
        scene.addCylinder(cx, h - 36f, cz, 12f, 8f, 14f, scene.lodSegs(8), if (isNight) Color(0xFFFFE57F) else Color(0xFFFFF3C4), Color(0xFF7D542B), specular = 0.65f)

        // Exit mat & inside door panel
        scene.addBeveledBed3D(exitPos.first, 0.35f, exitPos.second, 82f, 2.5f, 38f, 6f, Color(0xFF8C5324), Color(0xFFC8874A), depthBias = 35f)
        scene.addQuad(
            Vec3(exitPos.first + 34f, 0f, z1 - 1.5f), Vec3(exitPos.first - 34f, 0f, z1 - 1.5f),
            Vec3(exitPos.first - 34f, 108f, z1 - 1.5f), Vec3(exitPos.first + 34f, 108f, z1 - 1.5f),
            Color(0xFF63371A), Color(0xFF3A1E0C), depthBias = 22f
        )

        // High back window pane
        val skyCol = if (isNight) Color(0xFF1A294E) else Color(0xFF84D4F7)
        scene.addQuad(Vec3(cx - 56f, 118f, z0 + 1.5f), Vec3(cx + 56f, 118f, z0 + 1.5f), Vec3(cx + 56f, 166f, z0 + 1.5f), Vec3(cx - 56f, 166f, z0 + 1.5f), skyCol, Color(0xFF5C3A21), unlit = true, depthBias = 18f)
        scene.addQuad(Vec3(cx - 2f, 118f, z0 + 2.2f), Vec3(cx + 2f, 118f, z0 + 2.2f), Vec3(cx + 2f, 166f, z0 + 2.2f), Vec3(cx - 2f, 166f, z0 + 2.2f), trimCol, depthBias = 14f)
    }

    private fun addBarnInterior(scene: Scene3DCollector, state: GameWorldUiState, labelPaint: Paint) {
        val isNight = state.minuteOfDay >= 1100 || state.minuteOfDay < 350
        addShell(
            scene, BARN_MIN_X, BARN_MAX_X, BARN_MIN_Z, BARN_MAX_Z, BARN_H,
            floorA = Color(0xFF9E7043), floorB = Color(0xFF8D6137),
            wainscotCol = Color(0xFF753028), upperWallCol = Color(0xFFAE463A),
            trimCol = Color(0xFF5E371B), ceilingCol = Color(0xFF734729),
            plankCount = 16, exitPos = BARN_EXIT_MAT, isNight = isNight
        )

        // Wooden livestock stalls along Left & Right walls
        for (sz in listOf(185f, 315f)) {
            scene.addBox(160f, 0f, sz, 180f, 44f, 9f, Color(0xFF8C5A2E), Color(0xFFB37B48))
            scene.addBox(600f, 0f, sz, 180f, 44f, 9f, Color(0xFF8C5A2E), Color(0xFFB37B48))
            // Straw bedding inside stalls
            scene.addDisk3D(145f, 0.6f, sz - 56f, 62f, 42f, scene.lodSegs(10), Color(0xFFDDB75A), depthBias = 40f)
            scene.addDisk3D(615f, 0.6f, sz - 56f, 62f, 42f, scene.lodSegs(10), Color(0xFFDDB75A), depthBias = 40f)
        }

        // Stacked golden hay bales in corners
        for ((hx, hz) in listOf(115f to 105f, 155f to 105f, 645f to 105f, 605f to 105f)) {
            scene.addBox(hx, 0f, hz, 38f, 26f, 30f, Color(0xFFD4A73D), Color(0xFFF0C95A))
        }
        scene.addBox(115f, 26f, 105f, 34f, 24f, 26f, Color(0xFFE0B446), Color(0xFFF5D46B))

        // Long feeding troughs
        scene.addBox(245f, 0f, 250f, 16f, 20f, 92f, Color(0xFF6B4120), Color(0xFF9C6639))
        scene.addBox(515f, 0f, 250f, 16f, 20f, 92f, Color(0xFF6B4120), Color(0xFF9C6639))

        // Management Noticeboard ("Papan Kelola Kandang")
        val (bx, bz) = BARN_BOARD_POS
        scene.addBox(bx, 0f, bz - 16f, 88f, 76f, 12f, Color(0xFF6B3E1E), Color(0xFF965E32))
        scene.addBox(bx, 22f, bz - 9f, 72f, 44f, 3f, Color(0xFFF4E4C1), Color(0xFFFFF5DE))

        // Place actual barn animals (Cows, Sheep, Pigs) inside the stalls!
        val barnAnimals = state.animals.filter { it.type != AnimalType.CHICKEN }
        val spots = listOf(148f to 145f, 148f to 265f, 610f to 145f, 610f to 265f, 155f to 378f, 605f to 378f)
        barnAnimals.take(spots.size).forEachIndexed { idx, animal ->
            val (ax, az) = spots[idx]
            Character3DMeshBuilder.addLivestock3D(
                scene = scene,
                animal = animal.copy(x = ax, y = az, vx = if (idx % 2 == 0) 1f else -1f, vy = 0.2f),
                gy = 0.5f,
                time = state.worldTime
            )
        }

        drawStationLabel(scene, bx, 92f, bz, "Papan Kelola Ternak", labelPaint)
        drawStationLabel(scene, BARN_EXIT_MAT.first, 26f, BARN_EXIT_MAT.second, "Pintu Keluar", labelPaint)
    }

    private fun addCoopInterior(scene: Scene3DCollector, state: GameWorldUiState, labelPaint: Paint) {
        val isNight = state.minuteOfDay >= 1100 || state.minuteOfDay < 350
        addShell(
            scene, COOP_MIN_X, COOP_MAX_X, COOP_MIN_Z, COOP_MAX_Z, COOP_H,
            floorA = Color(0xFFCFA555), floorB = Color(0xFFB99043),
            wainscotCol = Color(0xFF8C5B32), upperWallCol = Color(0xFFEBD3A7),
            trimCol = Color(0xFF6B4221), ceilingCol = Color(0xFFA07243),
            plankCount = 12, exitPos = COOP_EXIT_MAT, isNight = isNight
        )

        // Cozy wooden nesting boxes along Left wall with eggs!
        for (nz in listOf(165f, 225f, 285f)) {
            scene.addBox(122f, 0f, nz, 44f, 28f, 44f, Color(0xFF8A5830), Color(0xFFD9AE58))
            scene.addEllipsoid3D(124f, 30f, nz - 6f, 6f, 8f, 6f, 2, 6, Color(0xFFFFFCF2), Color.White)
            scene.addEllipsoid3D(118f, 30f, nz + 8f, 5.5f, 7.5f, 5.5f, 2, 6, Color(0xFFFFF4DE), Color.White)
        }

        // Perch bar & grain feeder along Right wall
        scene.addBox(515f, 26f, 235f, 18f, 6f, 150f, Color(0xFF7D4E28), Color(0xFFA66F3E))
        scene.addCylinder(460f, 0f, 235f, 16f, 14f, 22f, 8, Color(0xFFB54D3E), Color(0xFFF2C84B))

        // Management board
        val (bx, bz) = COOP_BOARD_POS
        scene.addBox(bx, 0f, bz - 16f, 82f, 66f, 12f, Color(0xFF6B3E1E), Color(0xFF965E32))
        scene.addBox(bx, 20f, bz - 9f, 66f, 36f, 3f, Color(0xFFF4E4C1), Color(0xFFFFF5DE))

        // Place actual chickens pecking inside!
        val chickens = state.animals.filter { it.type == AnimalType.CHICKEN }
        val spots = listOf(225f to 225f, 285f to 285f, 375f to 255f, 415f to 195f, 240f to 335f, 405f to 330f)
        chickens.take(spots.size).forEachIndexed { idx, ch ->
            val (cx, cz) = spots[idx]
            Character3DMeshBuilder.addLivestock3D(
                scene = scene,
                animal = ch.copy(x = cx, y = cz, vx = sin(state.worldTime * 0.8f + idx), vy = cos(state.worldTime * 0.7f + idx)),
                gy = 0.5f,
                time = state.worldTime
            )
        }

        drawStationLabel(scene, bx, 82f, bz, "Papan Kandang Ayam", labelPaint)
        drawStationLabel(scene, COOP_EXIT_MAT.first, 26f, COOP_EXIT_MAT.second, "Pintu Keluar", labelPaint)
    }

    private fun addShopInterior(
        scene: Scene3DCollector,
        state: GameWorldUiState,
        npcId: String,
        title: String,
        accentCol: Color,
        wallCol: Color,
        labelPaint: Paint
    ) {
        val isNight = state.minuteOfDay >= 1100 || state.minuteOfDay < 350
        val isBakery = npcId == "sari"
        addShell(
            scene, SHOP_MIN_X, SHOP_MAX_X, SHOP_MIN_Z, SHOP_MAX_Z, SHOP_H,
            floorA = if (isBakery) Color(0xFFEBD9C0) else Color(0xFFB5804E),
            floorB = if (isBakery) Color(0xFFD1B392) else Color(0xFFA06E3E),
            wainscotCol = accentCol, upperWallCol = wallCol,
            trimCol = Color(0xFF5D381C), ceilingCol = Color(0xFF8C5B32),
            plankCount = 14, exitPos = SHOP_EXIT_MAT, isNight = isNight
        )

        // Wall Display Shelves behind counter
        for (sx in listOf(185f, 340f, 495f)) {
            scene.addBox(sx, 0f, SHOP_MIN_Z + 18f, 92f, 110f, 26f, Color(0xFF6B3F1E), Color(0xFF9C6639))
            val cols = when (npcId) {
                "bima" -> listOf(Color(0xFF56A84C), Color(0xFFE8B43C), Color(0xFFC94B4B))
                "sari" -> listOf(Color(0xFFE09A48), Color(0xFFD97252), Color(0xFFF5D87A))
                else -> listOf(Color(0xFFD4A73D), Color(0xFFB57242), Color(0xFFEAE3D2))
            }
            for (r in 0..1) {
                val ry = 46f + r * 30f
                for (b in 0..2) {
                    scene.addBox(sx - 24f + b * 24f, ry, SHOP_MIN_Z + 24f, 16f, 18f, 12f, cols[b % cols.size])
                }
            }
        }

        // Cozy themed side crates / baskets
        if (npcId == "bima") {
            scene.addCylinder(132f, 0f, 305f, 18f, 15f, 30f, 8, Color(0xFFC7A46B), Color(0xFF56A84C))
            scene.addCylinder(548f, 0f, 305f, 18f, 15f, 30f, 8, Color(0xFFB85D3B), Color(0xFF78C96B))
        } else if (npcId == "sari") {
            // Warm glowing stone bread oven on left wall
            scene.addBox(128f, 0f, 305f, 52f, 82f, 68f, Color(0xFF8C7A70), Color(0xFFA69388))
            scene.addBox(152f, 26f, 305f, 8f, 26f, 34f, Color(0xFFFF7A26), Color(0xFFFFC93C), unlit = true)
        } else {
            // Stacked hay bales & feed barrel
            scene.addBox(132f, 0f, 305f, 44f, 32f, 36f, Color(0xFFD9B048), Color(0xFFF0C95A))
            scene.addCylinder(548f, 0f, 305f, 20f, 20f, 34f, 8, Color(0xFF784A24), Color(0xFFD4A73D))
        }

        // Long Timber Shop Counter
        scene.addBox(340f, 0f, 198f, 250f, 38f, 38f, Color(0xFF734522), Color(0xFFCE9A64))
        scene.addBox(425f, 38f, 198f, 30f, 18f, 24f, Color(0xFF42362C), Color(0xFFE0B44A)) // Cash register box

        // Shopkeeper NPC standing behind the counter!
        val npc = state.npcs.find { it.id == npcId }
        if (npc != null) {
            val lookYaw = atan2(state.player.x - SHOP_NPC_POS.first, state.player.y - SHOP_NPC_POS.second)
            Character3DMeshBuilder.addCharacter3D(
                scene = scene,
                wx = SHOP_NPC_POS.first,
                gy = 0.2f,
                wz = SHOP_NPC_POS.second,
                yawRad = lookYaw,
                gender = npc.gender,
                hairStyle = npc.hairStyle,
                hairColor = npc.hairColor,
                skinTone = npc.skinTone,
                outfitColor = npc.outfitColor,
                accentColor = npc.accentColor,
                hatStyle = npc.hatStyle,
                walkPhase = 0f,
                hopZ = abs(sin(state.worldTime * 2.2f)) * 1.4f,
                isBlinking = (sin(state.worldTime * 1.5f) > 0.96f),
                time = state.worldTime,
                expression = NpcExpression.HAPPY
            )
            drawStationLabel(scene, SHOP_NPC_POS.first, 84f, SHOP_NPC_POS.second, npc.name, labelPaint)
        }

        drawStationLabel(scene, 340f, 128f, SHOP_MIN_Z + 20f, title, labelPaint)
        drawStationLabel(scene, SHOP_COUNTER_FRONT.first, 56f, 200f, "Meja Kasir (Bicara/Toko)", labelPaint)
        drawStationLabel(scene, SHOP_EXIT_MAT.first, 26f, SHOP_EXIT_MAT.second, "Pintu Keluar", labelPaint)
    }

    private fun drawStationLabel(scene: Scene3DCollector, x: Float, y: Float, z: Float, label: String, paint: Paint) {
        val proj = scene.camera.project(x, y, z) ?: return
        val s = proj.perspScale.coerceIn(0.65f, 1.35f)
        scene.addCustom(proj.depth - 12f) {
            paint.textSize = (18f * s).coerceIn(12f, 24f)
            drawContext.canvas.nativeCanvas.drawText(label, proj.sx, proj.sy, paint)
        }
    }
}
