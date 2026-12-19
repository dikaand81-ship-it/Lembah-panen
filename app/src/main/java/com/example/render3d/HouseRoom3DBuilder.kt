package com.example.render3d

import android.graphics.Paint
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import com.example.data.*
import kotlin.math.*

/**
 * True-3D Walkable Farmhouse Interior Room!
 * Features 360-degree camera-aware cutaway walls (backface culled so camera never blocks the farmer),
 * cozy timber planks, weather-reactive back window, interactive 3D bed, kitchen hearth, wardrobe,
 * decor/upgrade ledger desk, pendulum clock, exit doormat, all 6 owned furniture meshes, and 3D spouse!
 */
object HouseRoom3DBuilder {

    const val ROOM_MIN_X = 60f
    const val ROOM_MAX_X = 620f
    const val ROOM_MIN_Z = 60f
    const val ROOM_MAX_Z = 480f
    const val WALL_HEIGHT = 210f

    val BED_POS = Pair(136f, 148f)
    val KITCHEN_POS = Pair(530f, 138f)
    val WARDROBE_POS = Pair(104f, 304f)
    val DESK_POS = Pair(576f, 304f)
    val TV_POS = Pair(118f, 418f)
    val EXIT_MAT_POS = Pair(340f, 452f)
    val SPOUSE_HOME_POS = Pair(390f, 232f)

    fun drawHouseBackdrop(scope: DrawScope, state: GameWorldUiState) {
        val m = state.minuteOfDay
        val isNight = m >= 1120 || m < 340
        val topCol = if (isNight) Color(0xFF17131D) else Color(0xFF2B1C14)
        val botCol = if (isNight) Color(0xFF261E2B) else Color(0xFF473021)
        scope.drawRect(
            brush = Brush.verticalGradient(listOf(topCol, botCol))
        )
    }

    fun addHouseRoom3D(
        scene: Scene3DCollector,
        state: GameWorldUiState,
        labelPaint: Paint,
        floatPaint: Paint
    ) {
        val time = state.worldTime
        val m = state.minuteOfDay
        val isNight = m >= 1100 || m < 350
        val isEvening = m in 980..1099
        val isRaining = state.weather == WeatherType.HUJAN || state.weather == WeatherType.BADAI

        val x0 = ROOM_MIN_X
        val x1 = ROOM_MAX_X
        val z0 = ROOM_MIN_Z
        val z1 = ROOM_MAX_Z
        val h = WALL_HEIGHT
        val cx = (x0 + x1) * 0.5f
        val cz = (z0 + z1) * 0.5f
        val roomW = x1 - x0
        val roomD = z1 - z0

        // 1. Exterior foundation skirt & cozy wood plank floor
        scene.addBox(
            cx = cx,
            baseY = -14f,
            cz = cz,
            sx = roomW + 24f,
            sy = 14f,
            sz = roomD + 24f,
            color = Color(0xFF4A2E1B),
            topColor = Color(0xFFAA7345),
            stroke = Color(0x33241206),
            depthBias = 80f
        )

        val plankStrips = 14
        val plankW = roomW / plankStrips
        for (i in 0 until plankStrips) {
            val px0 = x0 + i * plankW
            val px1 = px0 + plankW
            val col = when {
                state.houseLevel >= 3 -> if (i % 2 == 0) Color(0xFFC58A52) else Color(0xFFB77B44)
                state.houseLevel == 2 -> if (i % 2 == 0) Color(0xFFB97E49) else Color(0xFFA9703E)
                else -> if (i % 2 == 0) Color(0xFFA66E3E) else Color(0xFF996234)
            }
            scene.addQuad(
                Vec3(px0, 0.2f, z1),
                Vec3(px1, 0.2f, z1),
                Vec3(px1, 0.2f, z0),
                Vec3(px0, 0.2f, z0),
                color = col,
                strokeColor = Color(0x42522E14),
                doubleSided = true,
                depthBias = 65f,
                specular = if (state.houseLevel >= 2) 0.25f else 0.12f
            )
        }

        // 2. Smart One-Way Inward Cutaway Walls (Backface culling hides whichever wall is in front of camera!)
        val upperWallCol = when (state.houseLevel) {
            3 -> Color(0xFFFFF4DC)
            2 -> Color(0xFFF9EAD0)
            else -> Color(0xFFF2DEC0)
        }
        val wainscotCol = Color(0xFF8C5832)
        val trimCol = Color(0xFF613B1E)
        val wainH = 44f

        // Back wall (-Z side, faces +Z inward) + Baseboard molding
        scene.addQuad(Vec3(x0, 0f, z0), Vec3(x1, 0f, z0), Vec3(x1, wainH, z0), Vec3(x0, wainH, z0), wainscotCol, Color(0x33301A0A), depthBias = 30f)
        scene.addQuad(Vec3(x0, wainH, z0), Vec3(x1, wainH, z0), Vec3(x1, h, z0), Vec3(x0, h, z0), upperWallCol, Color(0x28301A0A), depthBias = 30f)
        scene.addQuad(Vec3(x0, wainH - 2f, z0 + 1f), Vec3(x1, wainH - 2f, z0 + 1f), Vec3(x1, wainH + 3f, z0 + 1f), Vec3(x0, wainH + 3f, z0 + 1f), trimCol, depthBias = 26f)
        scene.addQuad(Vec3(x0, 0.2f, z0 + 1f), Vec3(x1, 0.2f, z0 + 1f), Vec3(x1, 7f, z0 + 1f), Vec3(x0, 7f, z0 + 1f), trimCol, depthBias = 25f)

        // Left wall (-X side, faces +X inward) + Baseboard
        scene.addQuad(Vec3(x0, 0f, z1), Vec3(x0, 0f, z0), Vec3(x0, wainH, z0), Vec3(x0, wainH, z1), wainscotCol, Color(0x33301A0A), depthBias = 30f)
        scene.addQuad(Vec3(x0, wainH, z1), Vec3(x0, wainH, z0), Vec3(x0, h, z0), Vec3(x0, h, z1), upperWallCol, Color(0x28301A0A), depthBias = 30f)
        scene.addQuad(Vec3(x0 + 1f, wainH - 2f, z1), Vec3(x0 + 1f, wainH - 2f, z0), Vec3(x0 + 1f, wainH + 3f, z0), Vec3(x0 + 1f, wainH + 3f, z1), trimCol, depthBias = 26f)
        scene.addQuad(Vec3(x0 + 1f, 0.2f, z1), Vec3(x0 + 1f, 0.2f, z0), Vec3(x0 + 1f, 7f, z0), Vec3(x0 + 1f, 7f, z1), trimCol, depthBias = 25f)

        // Right wall (+X side, faces -X inward) + Baseboard
        scene.addQuad(Vec3(x1, 0f, z0), Vec3(x1, 0f, z1), Vec3(x1, wainH, z1), Vec3(x1, wainH, z0), wainscotCol, Color(0x33301A0A), depthBias = 30f)
        scene.addQuad(Vec3(x1, wainH, z0), Vec3(x1, wainH, z1), Vec3(x1, h, z1), Vec3(x1, h, z0), upperWallCol, Color(0x28301A0A), depthBias = 30f)
        scene.addQuad(Vec3(x1 - 1f, wainH - 2f, z0), Vec3(x1 - 1f, wainH - 2f, z1), Vec3(x1 - 1f, wainH + 3f, z1), Vec3(x1 - 1f, wainH + 3f, z0), trimCol, depthBias = 26f)
        scene.addQuad(Vec3(x1 - 1f, 0.2f, z0), Vec3(x1 - 1f, 0.2f, z1), Vec3(x1 - 1f, 7f, z1), Vec3(x1 - 1f, 7f, z0), trimCol, depthBias = 25f)

        // Front wall (+Z side, faces -Z inward -> invisible from south default angle, visible when orbiting!)
        scene.addQuad(Vec3(x1, 0f, z1), Vec3(x0, 0f, z1), Vec3(x0, wainH, z1), Vec3(x1, wainH, z1), wainscotCol, Color(0x33301A0A), depthBias = 30f)
        scene.addQuad(Vec3(x1, wainH, z1), Vec3(x0, wainH, z1), Vec3(x0, h, z1), Vec3(x1, h, z1), upperWallCol, Color(0x28301A0A), depthBias = 30f)

        // Wooden corner timber pillars (ground-to-ceiling framing)
        for (px in listOf(x0 + 4f, x1 - 4f)) {
            for (pz in listOf(z0 + 4f, z1 - 4f)) {
                scene.addBox(px, 0f, pz, 9f, h, 9f, trimCol, Color(0xFF82522B))
            }
        }

        // Cozy downward-facing ceiling & timber rafters (single-sided -Y so invisible from above in 3rd-person, visible in FPS!)
        scene.addQuad(
            Vec3(x0, h, z0),
            Vec3(x0, h, z1),
            Vec3(x1, h, z1),
            Vec3(x1, h, z0),
            color = Color(0xFFB5804E),
            strokeColor = Color(0x30472812),
            doubleSided = false,
            depthBias = 40f
        )
        for (rx in listOf(160f, 280f, 400f, 520f)) {
            scene.addBox(rx, h - 7f, cz, 12f, 7f, roomD - 8f, Color(0xFF6B3E20), Color(0xFF8C532A))
        }
        // Warm center hanging brass ceiling lantern
        scene.addCylinder(cx, h - 22f, cz, 2.2f, 2.2f, 22f, 6, Color(0xFF4F3219), null, stroke = null, specular = 0.65f)
        scene.addCylinder(cx, h - 34f, cz, 11f, 7f, 12f, 8, if (isNight || isEvening) Color(0xFFFFE57F) else Color(0xFFFFF4CC), Color(0xFF7D542B), specular = 0.7f)

        // 3. Weather & Time-of-Day Live Window on Back Wall!
        val winX0 = 285f
        val winX1 = 395f
        val winY0 = 84f
        val winY1 = 152f
        val winZ = z0 + 1.8f
        val skyColor = when {
            isNight -> Color(0xFF1A294E)
            isEvening -> Color(0xFFE6834D)
            isRaining -> Color(0xFF6B8599)
            else -> Color(0xFF7FD2FA)
        }
        // Frame
        scene.addQuad(Vec3(winX0 - 6f, winY0 - 6f, winZ - 0.3f), Vec3(winX1 + 6f, winY0 - 6f, winZ - 0.3f), Vec3(winX1 + 6f, winY1 + 6f, winZ - 0.3f), Vec3(winX0 - 6f, winY1 + 6f, winZ - 0.3f), Color(0xFF6E4322), Color(0xFF3E220D), depthBias = 20f)
        // Sky pane
        scene.addQuad(Vec3(winX0, winY0, winZ), Vec3(winX1, winY0, winZ), Vec3(winX1, winY1, winZ), Vec3(winX0, winY1, winZ), skyColor, unlit = true, depthBias = 16f)
        // Distant mountain silhouette inside window
        scene.addTri(Vec3(winX0 + 4f, winY0, winZ + 0.4f), Vec3(winX0 + 56f, winY0, winZ + 0.4f), Vec3(winX0 + 30f, winY0 + 24f, winZ + 0.4f), Color(0xFF4B7558), unlit = true, depthBias = 15f)
        scene.addTri(Vec3(winX0 + 42f, winY0, winZ + 0.4f), Vec3(winX1 - 4f, winY0, winZ + 0.4f), Vec3(winX1 - 26f, winY0 + 30f, winZ + 0.4f), Color(0xFF3C634B), unlit = true, depthBias = 15f)
        // Window mullions
        scene.addQuad(Vec3(338f, winY0, winZ + 0.8f), Vec3(342f, winY0, winZ + 0.8f), Vec3(342f, winY1, winZ + 0.8f), Vec3(338f, winY1, winZ + 0.8f), Color(0xFF7A4B26), depthBias = 14f)
        scene.addQuad(Vec3(winX0, 116f, winZ + 0.8f), Vec3(winX1, 116f, winZ + 0.8f), Vec3(winX1, 120f, winZ + 0.8f), Vec3(winX0, 120f, winZ + 0.8f), Color(0xFF7A4B26), depthBias = 14f)
        // Warm sunbeam / moonlight patch cast onto floor + floating sunlit dust motes!
        if (!isRaining) {
            val beamCol = if (isNight) Color(0x2899C2FF) else if (isEvening) Color(0x38FFB86B) else Color(0x35FFF4BD)
            scene.addQuad(
                Vec3(275f, 0.5f, 185f),
                Vec3(365f, 0.5f, 185f),
                Vec3(358f, 0.5f, 95f),
                Vec3(282f, 0.5f, 95f),
                beamCol,
                doubleSided = true,
                unlit = true,
                depthBias = 50f
            )
            val moteCol = if (isNight) Color(0x99C4DFFF) else Color(0xCCFFF6C4)
            for (d in 0..7) {
                val mx = 288f + ((d * 17 + sin(time * 0.7f + d) * 14f) % 66f)
                val mz = 104f + ((d * 23 + cos(time * 0.6f + d) * 18f) % 72f)
                val my = 22f + ((time * 9f + d * 15f) % 68f)
                val mp = scene.camera.project(mx, my, mz)
                if (mp != null) {
                    val mr = (1.8f * mp.perspScale).coerceIn(1f, 3.4f)
                    scene.addCustom(mp.depth - 2f) {
                        drawCircle(moteCol.copy(alpha = 0.45f + 0.35f * sin(time * 2.2f + d)), mr, Offset(mp.sx, mp.sy))
                    }
                }
            }
        }

        // 4. Owned Furniture Item #1: Karpet Bunga Lembah ("rug_flower") — rendered early on floor
        if (state.ownedFurniture.contains("rug_flower")) {
            scene.addDisk3D(340f, 0.6f, 275f, 96f, 70f, 16, Color(0xFFD65E76), unlit = false, depthBias = 42f)
            scene.addDisk3D(340f, 0.8f, 275f, 76f, 54f, 16, Color(0xFFFFF0D4), unlit = false, depthBias = 40f)
            scene.addDisk3D(340f, 1.0f, 275f, 38f, 27f, 12, Color(0xFFF2B642), unlit = false, depthBias = 38f)
        }

        // 5. Exit Front Doormat & Doorway Marker
        val matCol = Color(0xFFC8874A)
        scene.addBeveledBed3D(EXIT_MAT_POS.first, 0.3f, EXIT_MAT_POS.second, 80f, 2.5f, 40f, 6f, Color(0xFF8C5324), matCol, depthBias = 35f)
        // Inside Front Door panel visible when camera orbits north looking south
        scene.addQuad(Vec3(372f, 0f, z1 - 1.2f), Vec3(308f, 0f, z1 - 1.2f), Vec3(308f, 108f, z1 - 1.2f), Vec3(372f, 108f, z1 - 1.2f), Color(0xFF6E3F1E), Color(0xFF3E220D), depthBias = 22f)

        // 6. Cozy 3D Bed (Sleep Station)
        val (bx, bz) = BED_POS
        val blanketCol = when (state.houseLevel) {
            3 -> Color(0xFF7B5799)
            2 -> Color(0xFFC94B4B)
            else -> Color(0xFF4985B8)
        }
        // Timber frame + legs + headboard
        scene.addBox(bx, 0f, bz, 68f, 14f, 94f, Color(0xFF784925), Color(0xFF9C6639))
        scene.addBox(bx, 14f, bz - 43f, 70f, 28f, 8f, Color(0xFF633A1C), Color(0xFF8C562C))
        // Mattress + Quilted Patch Blanket + Folded Duvet Cuff + Plump Pillows
        scene.addBeveledBed3D(bx, 14f, bz - 6f, 60f, 9f, 76f, 6f, Color(0xFFEAE3D2), Color(0xFFFFFCF2))
        scene.addBeveledBed3D(bx, 15.5f, bz + 12f, 62f, 10f, 54f, 6f, lerp(blanketCol, Color.Black, 0.2f), blanketCol)
        // Quilted contrast patch stripe & crisp folded white top cuff
        scene.addBeveledBed3D(bx, 16.5f, bz - 12f, 60f, 9.5f, 8f, 4f, Color(0xFFEBE4D4), Color.White)
        scene.addBox(bx, 25.2f, bz + 14f, 34f, 1.5f, 26f, lerp(blanketCol, Color(0xFFFFE4A8), 0.35f), lerp(blanketCol, Color(0xFFFFE4A8), 0.48f), stroke = null)
        scene.addBeveledBed3D(bx - 13f, 22.5f, bz - 27f, 24f, 7f, 20f, 5f, Color(0xFFE6DFCF), Color.White)
        scene.addBeveledBed3D(bx + 13f, 22.5f, bz - 27f, 24f, 7f, 20f, 5f, Color(0xFFE6DFCF), Color.White)
        // Braided cozy bedside woven mat
        scene.addDisk3D(bx + 44f, 0.55f, bz + 8f, 22f, 34f, 12, Color(0xFFD99A5B), unlit = false, depthBias = 40f)
        scene.addDisk3D(bx + 44f, 0.7f, bz + 8f, 14f, 24f, 10, Color(0xFFFFF1D0), unlit = false, depthBias = 39f)
        // Nightstand + Warm Bedside Lamp + Floor Light Pool
        scene.addBox(bx + 49f, 0f, bz - 31f, 26f, 24f, 26f, Color(0xFF704220), Color(0xFF9C6639))
        scene.addCylinder(bx + 49f, 24f, bz - 31f, 5f, 3.5f, 12f, 7, Color(0xFF8A653A), Color(0xFFE5B552), specular = 0.65f)
        val lampCol = if (isNight || isEvening) Color(0xFFFFEA8A) else Color(0xFFF5D88C)
        scene.addCone(bx + 49f, 34f, bz - 31f, 11f, 13f, 8, lampCol)
        if (isNight || isEvening) {
            scene.addDisk3D(bx + 49f, 0.9f, bz - 22f, 56f, 52f, 14, Color(0x36FFD46E), unlit = true, depthBias = 36f)
        }

        // 7. Brick & Copper Kitchen Hearth (Cooking Station) + Wall Spice Shelf & Hanging Brass Pots!
        val (kx, kz) = KITCHEN_POS
        scene.addBox(kx, 0f, kz, 98f, 34f, 48f, Color(0xFF8C5332), Color(0xFFD1B797))
        // Warm floor hearth glow & wall wooden spice shelf + hanging copper pan
        scene.addDisk3D(kx + 18f, 0.9f, kz + 26f, 46f, 34f, 12, Color(0x28FFA84C), unlit = true, depthBias = 36f)
        scene.addBox(kx - 20f, 84f, z0 + 5f, 42f, 4f, 12f, Color(0xFF7D4B28), Color(0xFFA66E3E))
        scene.addCylinder(kx - 30f, 88f, z0 + 5f, 4f, 3.5f, 9f, 6, Color(0xFFE8E0D0), Color(0xFFC94B4B), specular = 0.55f)
        scene.addCylinder(kx - 18f, 88f, z0 + 5f, 4f, 3.5f, 11f, 6, Color(0xFF56A84C), Color(0xFF78C96B), specular = 0.55f)
        scene.addCylinder(kx - 6f, 88f, z0 + 5f, 4f, 3.5f, 8f, 6, Color(0xFFF2B642), Color(0xFF7D4B28), specular = 0.7f)
        // Hanging copper skillet & brass ladle under shelf
        scene.addCylinder(kx - 26f, 70f, z0 + 5f, 7f, 7f, 3f, 8, Color(0xFFD97D45), Color(0xFFFFB282), specular = 0.8f)
        scene.addBox(kx - 26f, 73f, z0 + 5f, 2f, 11f, 2f, Color(0xFF3A3634), Color(0xFF5A5450), stroke = null)
        scene.addBox(kx - 10f, 72f, z0 + 5f, 2.5f, 12f, 2f, Color(0xFFE0B44A), Color(0xFFFFE57F), stroke = null, specular = 0.8f)
        // Stone stove chimney hood
        scene.addBox(kx + 24f, 34f, kz - 10f, 38f, 68f, 28f, Color(0xFF7D7B78), Color(0xFF999591))
        // Simmering Iron Pot + Flame Glow + Rising Cooking Steam!
        scene.addCylinder(kx + 22f, 34f, kz + 6f, 13f, 14f, 14f, 10, Color(0xFF2D3136), Color(0xFF525861), specular = 0.5f)
        scene.addDisk3D(kx + 22f, 48.2f, kz + 6f, 11f, 11f, 10, Color(0xFFE89B38), unlit = true)
        for (st in 0..2) {
            val sp = (time * 0.55f + st * 0.33f) % 1f
            val stP = scene.camera.project(kx + 22f + sin(time * 2.1f + st) * 4f, 52f + sp * 22f, kz + 6f)
            if (stP != null) {
                val sr = (4.2f * stP.perspScale).coerceIn(1.5f, 9f)
                scene.addCustom(stP.depth - 3f) {
                    drawCircle(Color.White.copy(alpha = (1f - sp) * 0.45f), sr, Offset(stP.sx, stP.sy))
                }
            }
        }
        // Wooden cutting board + fresh veggies on counter left
        scene.addBox(kx - 20f, 34f, kz + 6f, 26f, 3f, 18f, Color(0xFFB37B48), Color(0xFFD8A068))
        scene.addEllipsoid3D(kx - 24f, 39f, kz + 6f, 5f, 4.5f, 5f, 2, 6, Color(0xFFE03E32), Color(0xFFFF7A6E), specular = 0.6f)
        scene.addEllipsoid3D(kx - 14f, 38.5f, kz + 8f, 4.5f, 3.8f, 4.5f, 2, 6, Color(0xFF56A84C), Color(0xFF8BE075), specular = 0.45f)

        // 8. Oak Wardrobe & Mirror (Wardrobe Station) with glossy mirror sheen!
        val (wx, wz) = WARDROBE_POS
        scene.addBox(wx, 0f, wz, 42f, 94f, 76f, Color(0xFF6B4120), Color(0xFF915C33))
        // Door seam & full-length mirror glass on +X face
        scene.addQuad(
            Vec3(wx + 21.5f, 14f, wz - 24f),
            Vec3(wx + 21.5f, 14f, wz + 24f),
            Vec3(wx + 21.5f, 82f, wz + 24f),
            Vec3(wx + 21.5f, 82f, wz - 24f),
            Color(0xFFCDE9F5),
            Color(0xFF523015),
            depthBias = 12f,
            specular = 0.85f
        )

        // 9. Carpenter Ledger & Decor Desk (House Upgrade & Furniture Station)
        val (dx, dz) = DESK_POS
        scene.addBox(dx, 0f, dz, 44f, 32f, 72f, Color(0xFF754723), Color(0xFFA66F3E))
        // Rolled blue house blueprint & coin pouch on top
        scene.addBox(dx - 2f, 32f, dz - 8f, 22f, 2.5f, 30f, Color(0xFF3E7CB8), Color(0xFF6CB2F0))
        scene.addEllipsoid3D(dx + 4f, 36f, dz + 16f, 6f, 5f, 6f, 2, 6, Color(0xFFE8B43C))

        // 9b. Retro Wooden TV & Tomorrow Weather Forecast Station!
        val (tx, tz) = TV_POS
        scene.addBox(tx, 0f, tz, 46f, 18f, 34f, Color(0xFF6B4120), Color(0xFF915C33))
        scene.addBox(tx, 18f, tz, 36f, 28f, 28f, Color(0xFF543218), Color(0xFF7D4B26))
        val tvScreenCol = when (state.tomorrowWeather) {
            WeatherType.HUJAN, WeatherType.BADAI -> Color(0xFF52A8E8)
            WeatherType.BERANGIN -> Color(0xFF7CE8D6)
            WeatherType.BERAWAN -> Color(0xFFA8D0E6)
            WeatherType.CERAH -> Color(0xFFFFE57F)
        }
        // Glowing screen panel on inward +X side + rabbit-ear antennas!
        scene.addBox(tx + 17f, 22f, tz - 2f, 3.5f, 18f, 16f, tvScreenCol, tvScreenCol, unlit = true)
        scene.addCylinder(tx + 17.5f, 23f, tz + 10f, 2f, 2f, 2f, 6, Color(0xFFE6C27A), Color(0xFFE6C27A))
        scene.addCylinder(tx + 17.5f, 29f, tz + 10f, 2f, 2f, 2f, 6, Color(0xFFE6C27A), Color(0xFFE6C27A))
        scene.addOrientedLimb(Vec3(tx, 46f, tz), Vec3(tx - 6f, 60f, tz - 10f), 1.4f, 0.8f, 4, Color(0xFFB5BFC7))
        scene.addOrientedLimb(Vec3(tx, 46f, tz), Vec3(tx - 6f, 60f, tz + 10f), 1.4f, 0.8f, 4, Color(0xFFB5BFC7))

        // 10. Live 3D Pendulum Wall Clock (Back Wall right of window)
        val clkX = 442f
        val clkZ = z0 + 3.2f
        scene.addBox(clkX, 92f, clkZ, 24f, 44f, 7f, Color(0xFF6B3E1E), Color(0xFF945D34))
        scene.addDisk3D(clkX, 120f, clkZ + 3.8f, 8f, 8f, 10, Color(0xFFFFF8E8), unlit = true)
        val clkProj = scene.camera.project(clkX, 120f, clkZ + 4.5f)
        if (clkProj != null) {
            val s = clkProj.perspScale
            val swing = sin(time * 3.1f) * 6f * s
            val hrAng = ((m % 720) / 720f) * 2f * PI.toFloat() - PI.toFloat() * 0.5f
            scene.addCustom(clkProj.depth - 4f) {
                drawCircle(Color(0xFFFFF8E8), 7.5f * s, Offset(clkProj.sx, clkProj.sy))
                drawCircle(Color(0xFF523015), 7.5f * s, Offset(clkProj.sx, clkProj.sy), style = Stroke((1.5f * s).coerceAtLeast(1f)))
                drawLine(Color(0xFF3B2414), Offset(clkProj.sx, clkProj.sy), Offset(clkProj.sx + cos(hrAng) * 4.8f * s, clkProj.sy + sin(hrAng) * 4.8f * s), strokeWidth = 1.6f, cap = StrokeCap.Round)
                drawLine(Color(0xFFC49835), Offset(clkProj.sx, clkProj.sy + 10f * s), Offset(clkProj.sx + swing, clkProj.sy + 23f * s), strokeWidth = 1.5f)
                drawCircle(Color(0xFFF2C84B), (2.4f * s).coerceAtLeast(1.2f), Offset(clkProj.sx + swing, clkProj.sy + 23f * s))
            }
        }

        // 11. Owned Furniture 3D Models!
        if (state.ownedFurniture.contains("fireplace_stone")) {
            val fx = 236f; val fz = z0 + 18f
            scene.addBox(fx, 0f, fz, 54f, 44f, 28f, Color(0xFF7B7671), Color(0xFF9E9892))
            scene.addBox(fx, 42f, fz + 2f, 60f, 5f, 32f, Color(0xFF633B1D), Color(0xFF8C5A32))
            scene.addBox(fx, 44f, fz - 4f, 34f, h - 44f, 20f, Color(0xFF6E6A66), Color(0xFF8C8782))
            scene.addBox(fx, 4f, fz + 8f, 30f, 22f, 14f, Color(0xFF261914), Color(0xFF38261E), unlit = true)
            // Split firewood logs inside hearth
            scene.addCylinder(fx - 7f, 4f, fz + 10f, 3.2f, 3.2f, 12f, 6, Color(0xFF543018), Color(0xFFD6B07A))
            scene.addCylinder(fx + 6f, 4f, fz + 10f, 3.2f, 3.2f, 12f, 6, Color(0xFF543018), Color(0xFFD6B07A))
            val flicker = sin(time * 9f) * 2.5f
            scene.addCone(fx - 4f, 8f, fz + 10f, 6.5f, 15f + flicker, 6, Color(0xFFFF6E24))
            scene.addCone(fx + 5f, 8f, fz + 10f, 5.5f, 12f - flicker * 0.6f, 6, Color(0xFFFFC93C))
            scene.addDisk3D(fx, 0.9f, fz + 36f, 76f, 58f, 14, Color(0x42FF9D3D), unlit = true, depthBias = 36f)
        }

        if (state.ownedFurniture.contains("bookshelf_oak")) {
            val bsx = 434f; val bsz = z0 + 16f
            scene.addBox(bsx, 0f, bsz, 48f, 76f, 22f, Color(0xFF734522), Color(0xFF9E6638))
            val bookCols = listOf(Color(0xFFC94B4B), Color(0xFF3E6FA8), Color(0xFF4D8E52), Color(0xFFD99B2B), Color(0xFF7B5799))
            for (row in 0..1) {
                val ry = 20f + row * 26f
                for (b in 0..4) {
                    scene.addBox(bsx - 15f + b * 7.5f, ry, bsz + 5f, 5.5f, 15f, 12f, bookCols[(b + row) % bookCols.size])
                }
            }
        }

        if (state.ownedFurniture.contains("indoor_plant")) {
            val px = 582f; val pz = 216f
            scene.addCylinder(px, 0f, pz, 11f, 14f, 22f, 9, Color(0xFFB55D38), Color(0xFF5C3A21), specular = 0.25f)
            scene.addSmoothDome3D(px, 22f, pz, 16f, 18f, 16f, 3, 9, Color(0xFF3A823F), Color(0xFF66BA55), specular = 0.28f)
            scene.addSmoothDome3D(px - 6f, 32f, pz + 4f, 10f, 12f, 10f, 2, 7, Color(0xFF4BA049), Color(0xFF83D46C), specular = 0.35f)
        }

        if (state.ownedFurniture.contains("tea_table")) {
            val tx = 340f; val tz = 275f
            scene.addCylinder(tx, 0f, tz, 6f, 5f, 22f, 8, Color(0xFF6B3E1E), Color(0xFF6B3E1E))
            scene.addCylinder(tx, 21f, tz, 28f, 28f, 4f, 12, Color(0xFF8C562C), Color(0xFFBF834D), specular = 0.35f)
            // Porcelains teapot, steaming spout & 2 cups
            scene.addEllipsoid3D(tx - 6f, 29f, tz, 6.5f, 5.5f, 6.5f, 3, 7, Color(0xFFEBF5FA), Color.White, specular = 0.78f)
            scene.addCylinder(tx + 9f, 25f, tz - 5f, 3.2f, 3.6f, 5f, 7, Color(0xFFFFE4B5), Color(0xFF9C5E34), specular = 0.6f)
            scene.addCylinder(tx + 8f, 25f, tz + 7f, 3.2f, 3.6f, 5f, 7, Color(0xFFFFE4B5), Color(0xFF9C5E34), specular = 0.6f)
            val steamP = (time * 0.6f) % 1f
            val tsp = scene.camera.project(tx - 6f, 35f + steamP * 14f, tz)
            if (tsp != null) {
                scene.addCustom(tsp.depth - 3f) {
                    drawCircle(Color.White.copy(alpha = (1f - steamP) * 0.45f), (3.2f * tsp.perspScale).coerceIn(1.2f, 6f), Offset(tsp.sx, tsp.sy))
                }
            }
        }

        if (state.ownedFurniture.contains("harvest_painting")) {
            val px = 508f; val pz = z0 + 2.2f
            scene.addQuad(Vec3(px - 22f, 92f, pz), Vec3(px + 22f, 92f, pz), Vec3(px + 22f, 126f, pz), Vec3(px - 22f, 126f, pz), Color(0xFFD9A638), Color(0xFF704810), depthBias = 18f, specular = 0.55f)
            scene.addQuad(Vec3(px - 18f, 96f, pz + 0.5f), Vec3(px + 18f, 96f, pz + 0.5f), Vec3(px + 18f, 122f, pz + 0.5f), Vec3(px - 18f, 122f, pz + 0.5f), Color(0xFF7ECBF2), unlit = true, depthBias = 15f)
            scene.addTri(Vec3(px - 18f, 96f, pz + 0.9f), Vec3(px + 18f, 96f, pz + 0.9f), Vec3(px, 113f, pz + 0.9f), Color(0xFF53A84B), unlit = true, depthBias = 13f)
        }

        // Lv 3 Crystal Chandelier overhead charm!
        if (state.houseLevel >= 3) {
            scene.addCylinder(cx, h - 22f, cz, 2f, 2f, 22f, 6, Color(0xFFD6A83A), Color(0xFFF5C842), specular = 0.85f)
            scene.addCylinder(cx, h - 26f, cz, 18f, 14f, 4f, 10, Color(0xFFF5C842), Color(0xFFFFF3B0), specular = 0.85f)
            scene.addEllipsoid3D(cx, h - 29f, cz, 8f, 8f, 8f, 3, 7, Color(0xFFB3EEFF), Color.White, specular = 0.95f)
        }

        // 12. 3D Spouse inside the cozy living room (if married!)
        val spouseNpc = if (state.spouseNpcId.isNotBlank()) state.npcs.find { it.id == state.spouseNpcId } else null
        if (spouseNpc != null) {
            val sx = SPOUSE_HOME_POS.first
            val sz = SPOUSE_HOME_POS.second
            val lookYaw = atan2(state.player.x - sx, state.player.y - sz)
            val sHop = abs(sin(time * 2.8f)) * 2.2f
            Character3DMeshBuilder.addCharacter3D(
                scene = scene,
                wx = sx,
                gy = 0.2f,
                wz = sz,
                yawRad = lookYaw,
                gender = spouseNpc.gender,
                hairStyle = spouseNpc.hairStyle,
                hairColor = spouseNpc.hairColor,
                skinTone = spouseNpc.skinTone,
                outfitColor = spouseNpc.outfitColor,
                accentColor = spouseNpc.accentColor,
                hatStyle = spouseNpc.hatStyle,
                walkPhase = 0f,
                hopZ = sHop,
                isBlinking = (sin(time * 1.4f + 2f) > 0.96f),
                time = time,
                expression = NpcExpression.LOVE
            )
            drawStationLabel(scene, sx, 76f, sz, "❤ ${spouseNpc.name}", labelPaint)
        }

        // 13. True-3D Player Farmer walking inside the room (hidden in FPS mode!)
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
                time = time,
                expression = NpcExpression.HAPPY
            )
        }

        // 14. Clear Floating Station Labels & Floating Feedback Texts!
        drawStationLabel(scene, bx, 58f, bz, "Kasur (Tidur)", labelPaint)
        drawStationLabel(scene, kx, 82f, kz, "Tungku Masak", labelPaint)
        drawStationLabel(scene, wx, 106f, wz, "Lemari Kostum", labelPaint)
        drawStationLabel(scene, tx, 68f, tz, "TV Ramalan Cuaca", labelPaint)
        drawStationLabel(scene, dx, 64f, dz, "Meja Dekor", labelPaint)
        drawStationLabel(scene, EXIT_MAT_POS.first, 24f, EXIT_MAT_POS.second, "Pintu Keluar", labelPaint)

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

    private fun drawStationLabel(scene: Scene3DCollector, x: Float, y: Float, z: Float, label: String, paint: Paint) {
        val proj = scene.camera.project(x, y, z) ?: return
        val s = proj.perspScale.coerceIn(0.65f, 1.35f)
        scene.addCustom(proj.depth - 12f) {
            paint.textSize = (18f * s).coerceIn(12f, 24f)
            drawContext.canvas.nativeCanvas.drawText(label, proj.sx, proj.sy, paint)
        }
    }
}
