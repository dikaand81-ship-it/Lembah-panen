package com.example.render

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import com.example.data.*
import com.example.engine.WorldConfig
import com.example.render.CropAndSoilRenderer.drawFarmFieldArea3D
import com.example.render.CropAndSoilRenderer.sunShadowOffset
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

object TerrainAndSceneryRenderer {

    fun DrawScope.drawWorldGround(state: GameWorldUiState, viewBounds: Rect) {
        val season = state.season
        val weather = state.weather
        val t = state.worldTime

        val grassBase = when (season) {
            Season.SEMI -> Color(0xFF6FB552)
            Season.PANAS -> Color(0xFF5FA846)
            Season.GUGUR -> Color(0xFFA89E4A)
            Season.HUJAN -> Color(0xFF4F8E4A)
            Season.DINGIN -> Color(0xFFDDEBF5)
        }
        val grassLight = when (season) {
            Season.SEMI -> Color(0xFF8CD166)
            Season.PANAS -> Color(0xFF7BC259)
            Season.GUGUR -> Color(0xFFC7B55B)
            Season.HUJAN -> Color(0xFF67A85C)
            Season.DINGIN -> Color(0xFFF2F8FC)
        }
        val grassWetTint = if (weather == WeatherType.HUJAN || weather == WeatherType.BADAI) {
            lerp(grassBase, Color(0xFF396B40), 0.28f)
        } else grassBase

        // Base valley meadow gradient across visible viewport
        val groundTop = maxOf(WorldConfig.VALLEY_TOP_Y - 30f, viewBounds.top)
        val groundBottom = minOf(WorldConfig.WORLD_H + 100f, viewBounds.bottom)
        if (groundBottom > groundTop) {
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(grassLight, grassWetTint, lerp(grassWetTint, Color(0xFF437D36), 0.26f)),
                    startY = WorldConfig.VALLEY_TOP_Y,
                    endY = WorldConfig.WORLD_H
                ),
                topLeft = Offset(viewBounds.left, groundTop),
                size = Size(viewBounds.width, groundBottom - groundTop)
            )
        }

        // Scenic Northern Rolling 3D Hills, Sky Horizon & Dual Windmills
        if (viewBounds.top < WorldConfig.VALLEY_TOP_Y + 60f) {
            drawScenicHills3D(season, weather, t, state.windStrength, viewBounds)
        }

        // Dappled sunlit meadow glades (frustum culled across the huge 5200x3200 world)
        for (i in 0..84) {
            val px = ((i * 397 + 130) % 4960) + 120f
            val py = ((i * 271 + 480) % 2560) + 460f
            if (px + 140f < viewBounds.left || px - 140f > viewBounds.right ||
                py + 90f < viewBounds.top || py - 90f > viewBounds.bottom
            ) continue
            drawOval(
                color = grassLight.copy(alpha = 0.26f),
                topLeft = Offset(px - 115f, py - 56f),
                size = Size(230f, 112f)
            )
        }

        // Organic sandy & stone footpaths connecting all biomes across the valley
        drawFootpaths3D(weather)

        // Cobblestone Village Plaza & 3D Fountain
        drawVillagePlaza3D(t, viewBounds)

        // Grand Pasture Fence & Gleaming Mud Wallow Pen
        drawPastureAndPigMud3D(weather, t, viewBounds)

        // South-West Tranquil Lily-Pad Pond & Wooden Fishing Dock
        drawLilyPondAndDock3D(weather, t, viewBounds)

        // Sweeping 3D Canyon River + Two 3D Arched Wooden Bridges
        drawDynamicRiver3D(weather, t, viewBounds)
        drawWoodenBridge3D(WorldConfig.NORTH_BRIDGE_TOP, WorldConfig.NORTH_BRIDGE_BOTTOM, t, viewBounds)
        drawWoodenBridge3D(WorldConfig.SOUTH_BRIDGE_TOP, WorldConfig.SOUTH_BRIDGE_BOTTOM, t, viewBounds)

        // 3D Terraced Farm Field & Rich Sculpted Soil Plots
        drawFarmFieldArea3D(state, viewBounds)

        // Wind-animated grass tufts, clover, wildflowers & sunny butterflies!
        drawMeadowFloraAndButterflies(season, weather, t, viewBounds)
    }

    private fun DrawScope.drawScenicHills3D(
        season: Season,
        weather: WeatherType,
        time: Float,
        windStrength: Float,
        viewBounds: Rect
    ) {
        val skyTop = when (weather) {
            WeatherType.CERAH -> Color(0xFF5EBDF0)
            WeatherType.BERAWAN -> Color(0xFF8AAEC4)
            WeatherType.BERANGIN -> Color(0xFF6FB6E0)
            WeatherType.HUJAN -> Color(0xFF5A748A)
            WeatherType.BADAI -> Color(0xFF39495C)
        }
        val skyBottom = when (weather) {
            WeatherType.CERAH -> Color(0xFFD5F2FF)
            WeatherType.BERAWAN -> Color(0xFFC4D6E0)
            WeatherType.BERANGIN -> Color(0xFFD9F2FC)
            WeatherType.HUJAN -> Color(0xFF91A8B8)
            WeatherType.BADAI -> Color(0xFF607184)
        }

        drawRect(
            brush = Brush.verticalGradient(listOf(skyTop, skyBottom), 0f, 290f),
            topLeft = Offset(viewBounds.left, -40f),
            size = Size(viewBounds.width, 340f)
        )

        // Fluffy layered clouds drifting across the huge sky
        val cloudColor = if (weather == WeatherType.BADAI || weather == WeatherType.HUJAN) {
            Color(0xFF8C9BA8)
        } else Color(0xF0FFFDF8)
        for (i in 0..16) {
            val cx = ((i * 340f + time * (12f + windStrength * 16f)) % (WorldConfig.WORLD_W + 240f)) - 120f
            if (cx + 90f < viewBounds.left || cx - 90f > viewBounds.right) continue
            val cy = 54f + (i % 3) * 32f
            drawCircle(Color(0x223A5A78), 32f, Offset(cx + 4f, cy + 8f))
            drawCircle(cloudColor, 36f, Offset(cx, cy))
            drawCircle(cloudColor, 28f, Offset(cx - 32f, cy + 8f))
            drawCircle(cloudColor, 30f, Offset(cx + 34f, cy + 6f))
        }

        val startX = (viewBounds.left - 80f).coerceAtLeast(0f)
        val endX = (viewBounds.right + 80f).coerceAtMost(WorldConfig.WORLD_W)

        // Far misty blue-emerald mountain peaks (atmospheric perspective!)
        val farHill = Path().apply {
            moveTo(startX, 340f)
            var x = startX
            while (x <= endX + 60f) {
                val h = 185f - sin(x * 0.0021f) * 68f - cos(x * 0.0049f) * 28f
                lineTo(x, h)
                x += 60f
            }
            lineTo(endX + 60f, 360f)
            lineTo(startX, 360f)
            close()
        }
        drawPath(
            farHill,
            brush = Brush.verticalGradient(
                colors = if (season == Season.GUGUR) listOf(Color(0xFF8FA882), Color(0xFF6B855E))
                else listOf(Color(0xFF72B096), Color(0xFF4F8871)),
                startY = 90f,
                endY = 340f
            )
        )

        // Mid 3D rolling sunlit foothills
        val midHill = Path().apply {
            moveTo(startX, 415f)
            var x = startX
            while (x <= endX + 50f) {
                val h = 278f - sin(x * 0.0033f + 1.1f) * 56f - sin(x * 0.0078f) * 18f
                lineTo(x, h)
                x += 50f
            }
            lineTo(endX + 50f, 420f)
            lineTo(startX, 420f)
            close()
        }
        val midTop = when (season) {
            Season.GUGUR -> Color(0xFFA7B354)
            Season.HUJAN -> Color(0xFF569458)
            Season.DINGIN -> Color(0xFFEAF4FA)
            else -> Color(0xFF70BA57)
        }
        val midBot = when (season) {
            Season.GUGUR -> Color(0xFF7D8C3B)
            Season.HUJAN -> Color(0xFF3D7043)
            Season.DINGIN -> Color(0xFFB5CDE0)
            else -> Color(0xFF498B3E)
        }
        drawPath(midHill, brush = Brush.verticalGradient(listOf(midTop, midBot), 210f, 415f))

        // 3D Stone Cliff Retaining Wall separating hillside from playable valley (y = 378..422)
        drawRect(
            brush = Brush.verticalGradient(listOf(Color(0xFF9C9385), Color(0xFF6B6357)), 382f, 422f),
            topLeft = Offset(startX, 382f),
            size = Size(endX - startX + 40f, 40f)
        )
        // Shadow cast by retaining wall onto valley grass below
        drawRect(Color(0x361B2E14), Offset(startX, 420f), Size(endX - startX + 40f, 12f))
        var sx = ((startX / 42f).toInt() * 42f)
        while (sx < endX + 42f) {
            val isEven = (sx.toInt() / 42) % 2 == 0
            drawRoundRect(
                color = if (isEven) Color(0xFFB3AA9A) else Color(0xFF9E9687),
                topLeft = Offset(sx, 386f),
                size = Size(35f, 16f),
                cornerRadius = CornerRadius(4f, 4f)
            )
            drawRoundRect(
                color = if (isEven) Color(0xFF8C8476) else Color(0xFF9A9182),
                topLeft = Offset(sx + 16f, 404f),
                size = Size(34f, 14f),
                cornerRadius = CornerRadius(4f, 4f)
            )
            sx += 42f
        }
        // Overhanging 3D emerald turf lip on top of stone cliff
        drawRect(Color(0xFF5B9E45), Offset(startX, 376f), Size(endX - startX + 40f, 11f))
        drawRect(Color(0xFF84C85F), Offset(startX, 372f), Size(endX - startX + 40f, 6f))

        // Dual 3D Hilltop Windmills!
        drawWindmill3D(WorldConfig.windmillPos.first, WorldConfig.windmillPos.second, time, windStrength, viewBounds)
        drawWindmill3D(WorldConfig.windmillEastPos.first, WorldConfig.windmillEastPos.second, time, windStrength, viewBounds)
    }

    private fun DrawScope.drawWindmill3D(wx: Float, wy: Float, time: Float, windStrength: Float, viewBounds: Rect) {
        if (wx + 100f < viewBounds.left || wx - 100f > viewBounds.right) return
        // Tapered 3D cylindrical tower (sunlit left -> shaded right)
        val tower = Path().apply {
            moveTo(wx - 32f, wy + 104f)
            lineTo(wx - 19f, wy - 8f)
            lineTo(wx + 19f, wy - 8f)
            lineTo(wx + 32f, wy + 104f)
            close()
        }
        drawPath(
            tower,
            brush = Brush.horizontalGradient(listOf(Color(0xFFFFF5E2), Color(0xFFEAD9BA), Color(0xFFC4AF8C)), wx - 32f, wx + 32f)
        )
        drawPath(tower, Color(0xFF7D5434), style = Stroke(3f))
        // 3D Conical tiled roof
        val cap = Path().apply {
            moveTo(wx - 26f, wy - 6f)
            lineTo(wx, wy - 42f)
            lineTo(wx + 26f, wy - 6f)
            close()
        }
        drawPath(cap, brush = Brush.horizontalGradient(listOf(Color(0xFFD95843), Color(0xFFB53E2F), Color(0xFF82281D)), wx - 26f, wx + 26f))
        // Rotating sails driven by real wind speed!
        val sailAngle = (time * (34f + windStrength * 74f)) % 360f
        rotate(degrees = sailAngle, pivot = Offset(wx, wy - 2f)) {
            for (k in 0..3) {
                rotate(degrees = k * 90f, pivot = Offset(wx, wy - 2f)) {
                    drawLine(Color(0xFF5D3A21), Offset(wx, wy - 2f), Offset(wx, wy - 74f), strokeWidth = 5f)
                    drawRoundRect(Color(0xF0FFF7E6), Offset(wx + 4f, wy - 70f), Size(18f, 52f), CornerRadius(3f, 3f))
                    drawRoundRect(Color(0xFF8C5B36), Offset(wx + 4f, wy - 70f), Size(18f, 52f), CornerRadius(3f, 3f), style = Stroke(1.8f))
                }
            }
        }
        drawCircle(Color(0xFF4E2F1A), 7.5f, Offset(wx, wy - 2f))
    }

    private fun DrawScope.drawFootpaths3D(weather: WeatherType) {
        val isWet = weather == WeatherType.HUJAN || weather == WeatherType.BADAI
        val pathEdge = if (isWet) Color(0xFF735B3D) else Color(0xFFB38E5D)
        val pathOuter = if (isWet) Color(0xFF8E7250) else Color(0xFFCBA976)
        val pathInner = if (isWet) Color(0xFFA3865F) else Color(0xFFE3C899)

        // Main Grand Valley Road: Farmhouse -> Pasture -> North Bridge -> Village Plaza -> East Gazebo
        val mainRoad = Path().apply {
            moveTo(440f, 760f)
            cubicTo(860f, 790f, 1180f, 845f, 1340f, 990f)
            cubicTo(1550f, 1175f, 2240f, 1205f, 3520f, 1215f)
            cubicTo(3950f, 1215f, 4240f, 1255f, 4490f, 1245f)
        }
        drawPath(mainRoad, pathEdge, style = Stroke(width = 80f, cap = StrokeCap.Round))
        drawPath(mainRoad, pathOuter, style = Stroke(width = 70f, cap = StrokeCap.Round))
        drawPath(mainRoad, pathInner, style = Stroke(width = 52f, cap = StrokeCap.Round))

        // Vertical road from Farmhouse down to Farm Field & South Sakura Pond
        val westTrail = Path().apply {
            moveTo(440f, 745f)
            lineTo(440f, 955f)
            moveTo(1160f, 1210f)
            cubicTo(1235f, 1680f, 835f, 1980f, 965f, 2395f)
        }
        drawPath(westTrail, pathOuter, style = Stroke(width = 62f, cap = StrokeCap.Round))
        drawPath(westTrail, pathInner, style = Stroke(width = 44f, cap = StrokeCap.Round))

        // Southern Valley Road: Pond Dock -> South Bridge -> South Shrine -> Village Ranch
        val southRoad = Path().apply {
            moveTo(1465f, 2410f)
            cubicTo(1920f, 2365f, 2440f, 2355f, 3150f, 2355f)
            cubicTo(3620f, 2355f, 3860f, 2380f, 4220f, 2380f)
        }
        drawPath(southRoad, pathOuter, style = Stroke(width = 66f, cap = StrokeCap.Round))
        drawPath(southRoad, pathInner, style = Stroke(width = 48f, cap = StrokeCap.Round))

        // Village North-South Market Avenue
        val villageAve = Path().apply {
            moveTo(3520f, 945f)
            lineTo(3520f, 2350f)
        }
        drawPath(villageAve, pathOuter, style = Stroke(width = 68f, cap = StrokeCap.Round))
        drawPath(villageAve, pathInner, style = Stroke(width = 50f, cap = StrokeCap.Round))
    }

    private fun DrawScope.drawVillagePlaza3D(time: Float, viewBounds: Rect) {
        val (fx, fy) = WorldConfig.villageFountainPos
        if (!Rect(fx - 290f, fy - 290f, fx + 290f, fy + 290f).overlaps(viewBounds)) return

        // 3D beveled cobblestone plaza rim
        drawCircle(Color(0xFF968A78), 252f, Offset(fx, fy + 6f))
        drawCircle(Color(0xFFC4B8A3), 248f, Offset(fx, fy))
        drawCircle(Color(0xFFD8CEBC), 234f, Offset(fx, fy))
        drawCircle(Color(0xFFA89C89), 186f, Offset(fx, fy), style = Stroke(3.5f))
        drawCircle(Color(0xFFA89C89), 124f, Offset(fx, fy), style = Stroke(3f))

        // Cobblestone radial pavers
        for (a in 0..11) {
            val rad = a * (2f * PI.toFloat() / 12f)
            drawLine(
                Color(0x558B7E6B),
                Offset(fx + cos(rad) * 124f, fy + sin(rad) * 124f),
                Offset(fx + cos(rad) * 234f, fy + sin(rad) * 234f),
                strokeWidth = 2.2f
            )
        }

        // 3D Tiered Stone Fountain with cast shadow & glistening water jets!
        drawOval(Color(0x44000000), Offset(fx - 56f, fy - 24f), Size(118f, 76f))
        // Lower stone basin wall (3D height)
        drawOval(Color(0xFF8C8478), Offset(fx - 54f, fy - 32f), Size(108f, 76f))
        drawOval(Color(0xFFBDB5A8), Offset(fx - 54f, fy - 42f), Size(108f, 72f))
        // Shimmering turquoise water basin
        drawOval(
            brush = Brush.radialGradient(listOf(Color(0xFF7CE0FA), Color(0xFF3EA3CE)), Offset(fx - 10f, fy - 14f), 55f),
            topLeft = Offset(fx - 45f, fy - 33f),
            size = Size(90f, 56f)
        )
        val r = 16f + (time * 20f) % 24f
        drawOval(
            color = Color.White.copy(alpha = (1f - (r - 16f) / 24f) * 0.65f),
            topLeft = Offset(fx - r, fy - 5f - r * 0.6f),
            size = Size(r * 2f, r * 1.2f),
            style = Stroke(2.2f)
        )
        // Center sculpted 3D pedestal + upper bowl
        drawRoundRect(
            brush = Brush.horizontalGradient(listOf(Color(0xFFE0D9CC), Color(0xFFABA396)), fx - 11f, fx + 11f),
            topLeft = Offset(fx - 11f, fy - 46f),
            size = Size(22f, 40f),
            cornerRadius = CornerRadius(6f, 6f)
        )
        drawOval(Color(0xFFCFC7B8), Offset(fx - 22f, fy - 52f), Size(44f, 18f))
        drawOval(Color(0xFF69D4F0), Offset(fx - 17f, fy - 49f), Size(34f, 12f))
        // Cascading water arcs
        for (dir in listOf(-1f, 1f)) {
            val jet = Path().apply {
                moveTo(fx, fy - 50f)
                quadraticTo(fx + dir * 20f, fy - 72f - sin(time * 8f) * 3.5f, fx + dir * 32f, fy - 8f)
            }
            drawPath(jet, Color(0xDDE4F9FF), style = Stroke(3.4f, cap = StrokeCap.Round))
        }
    }

    private fun DrawScope.drawPastureAndPigMud3D(weather: WeatherType, time: Float, viewBounds: Rect) {
        val b = WorldConfig.pastureBounds
        if (!Rect(b.left - 30f, b.top - 30f, b.right + 30f, b.bottom + 30f).overlaps(viewBounds)) return

        // Soft 3D fence shadows & double-rail timber fencing
        val postDark = Color(0xFF5D381E)
        val postTop = Color(0xFF9C6940)
        val railColor = Color(0xFFAD7749)

        drawLine(Color(0x28000000), Offset(b.left, b.top + 8f), Offset(b.right, b.top + 8f), strokeWidth = 8f)
        drawLine(Color(0x28000000), Offset(b.left, b.bottom + 8f), Offset(b.right, b.bottom + 8f), strokeWidth = 8f)
        drawLine(railColor, Offset(b.left, b.top - 4f), Offset(b.right, b.top - 4f), strokeWidth = 5.5f)
        drawLine(railColor, Offset(b.left, b.top + 4f), Offset(b.right, b.top + 4f), strokeWidth = 5.5f)
        drawLine(railColor, Offset(b.left, b.bottom - 4f), Offset(b.right, b.bottom - 4f), strokeWidth = 5.5f)
        drawLine(railColor, Offset(b.left, b.bottom + 4f), Offset(b.right, b.bottom + 4f), strokeWidth = 5.5f)
        var x = b.left
        while (x <= b.right) {
            for (py in listOf(b.top, b.bottom)) {
                drawRoundRect(postDark, Offset(x - 4.5f, py - 12f), Size(9f, 24f), CornerRadius(3f, 3f))
                drawRoundRect(postTop, Offset(x - 4.5f, py - 14f), Size(9f, 8f), CornerRadius(3f, 3f))
            }
            x += 68f
        }

        // Golden cylindrical 3D hay bales in the pasture!
        for ((hx, hy) in listOf(1435f to 855f, 1480f to 880f, 2115f to 1085f)) {
            drawOval(Color(0x33000000), Offset(hx - 20f, hy + 4f), Size(44f, 16f))
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(Color(0xFFF2CF68), Color(0xFFC49431)), hy - 18f, hy + 12f),
                topLeft = Offset(hx - 20f, hy - 18f),
                size = Size(38f, 28f),
                cornerRadius = CornerRadius(10f, 10f)
            )
            drawOval(Color(0xFFDDA940), Offset(hx + 8f, hy - 18f), Size(14f, 28f))
            drawOval(Color(0xFF9C701C), Offset(hx + 11f, hy - 13f), Size(8f, 18f), style = Stroke(1.8f))
        }

        // Expanded glossy Pig Mud Wallow (grows during rain!)
        val mudExtra = if (weather == WeatherType.HUJAN || weather == WeatherType.BADAI) 20f else 0f
        val pr = WorldConfig.pigPenRect
        val mx = pr.center.x
        val my = pr.center.y
        drawOval(
            color = Color(0xFF7D5A3D),
            topLeft = Offset(mx - 120f - mudExtra, my - 66f - mudExtra * 0.5f),
            size = Size(240f + mudExtra * 2f, 132f + mudExtra)
        )
        drawOval(
            brush = Brush.radialGradient(listOf(Color(0xFF6B4B30), Color(0xFF4C321E)), Offset(mx - 18f, my - 12f), 115f),
            topLeft = Offset(mx - 94f - mudExtra * 0.6f, my - 48f - mudExtra * 0.3f),
            size = Size(188f + mudExtra * 1.2f, 96f + mudExtra * 0.6f)
        )
        val gleam = 0.28f + 0.16f * sin(time * 3f)
        drawOval(Color(0xFFB59A82).copy(alpha = gleam), Offset(mx - 48f, my - 20f), Size(56f, 18f))
    }

    private fun DrawScope.drawLilyPondAndDock3D(weather: WeatherType, time: Float, viewBounds: Rect) {
        val (px, py) = WorldConfig.pondCenter
        val rx = WorldConfig.POND_RX
        val ry = WorldConfig.POND_RY
        if (!Rect(px - rx - 80f, py - ry - 60f, px + rx + 60f, py + ry + 60f).overlaps(viewBounds)) return

        // Recessed 3D earthen pond rim
        drawOval(Color(0xFF7A664C), Offset(px - rx - 14f, py - ry - 10f), Size((rx + 14f) * 2f, (ry + 12f) * 2f))
        drawOval(Color(0xFF4D3F2E), Offset(px - rx, py - ry - 4f), Size(rx * 2f, ry * 2f))
        // Translucent layered emerald-cerulean pond water
        val waterOuter = if (weather == WeatherType.BADAI) Color(0xFF2B677E) else Color(0xFF56C9DF)
        val waterInner = if (weather == WeatherType.BADAI) Color(0xFF194456) else Color(0xFF2386A8)
        drawOval(
            brush = Brush.radialGradient(listOf(waterInner, waterOuter), Offset(px, py + 12f), rx),
            topLeft = Offset(px - rx, py - ry + 6f),
            size = Size(rx * 2f, (ry - 4f) * 2f)
        )
        // Sparkling water ripple
        val rip = 28f + (time * 16f) % 45f
        drawOval(
            Color.White.copy(alpha = (1f - (rip - 28f) / 45f) * 0.45f),
            Offset(px + 25f - rip, py - rip * 0.55f),
            Size(rip * 2f, rip * 1.1f),
            style = Stroke(2f)
        )
        // Floating green lily pads & blooming pink lotus flowers!
        val pads = listOf(
            Triple(px - 75f, py - 42f, 22f),
            Triple(px + 85f, py - 35f, 26f),
            Triple(px + 42f, py + 58f, 24f),
            Triple(px - 45f, py + 72f, 18f),
            Triple(px + 135f, py + 22f, 20f)
        )
        pads.forEachIndexed { idx, (lx, ly, r) ->
            val bob = sin(time * 2.4f + idx) * 2.5f
            drawCircle(Color(0x28002530), r, Offset(lx + 3f, ly + 5f + bob))
            drawArc(Color(0xFF3E9E47), 22f + idx * 35f, 320f, true, Offset(lx - r, ly - r * 0.72f + bob), Size(r * 2f, r * 1.44f))
            if (idx % 2 == 0) {
                // Blooming pink lotus blossom
                drawCircle(Color(0xFFFFB2CE), 6.5f, Offset(lx, ly - 3f + bob))
                drawCircle(Color(0xFFFFE5F0), 4f, Offset(lx, ly - 4f + bob))
                drawCircle(Color(0xFFFFD84D), 2f, Offset(lx, ly - 4f + bob))
            }
        }

        // 3D Wooden Fishing Dock jutting over the west edge of the pond
        val d = WorldConfig.pondDockRect
        drawRoundRect(Color(0x3D0B2838), Offset(d.left + 8f, d.top + 14f), Size(d.width, d.height), CornerRadius(6f, 6f))
        // Vertical 3D support pilings under dock
        for (pilX in listOf(d.left + 12f, d.right - 16f)) {
            drawRect(Color(0xFF4F2F17), Offset(pilX, d.bottom - 2f), Size(10f, 18f))
        }
        drawRoundRect(Color(0xFF6B4223), Offset(d.left, d.top + 6f), Size(d.width, d.height), CornerRadius(6f, 6f))
        drawRoundRect(Color(0xFFA97142), Offset(d.left, d.top), Size(d.width, d.height - 4f), CornerRadius(6f, 6f))
        var dx = d.left + 14f
        while (dx < d.right - 8f) {
            drawLine(Color(0xFF704523), Offset(dx, d.top + 3f), Offset(dx, d.bottom - 7f), strokeWidth = 2.2f)
            dx += 16f
        }
    }

    private fun DrawScope.drawDynamicRiver3D(weather: WeatherType, time: Float, viewBounds: Rect) {
        val bankGrassShadow = Color(0xFF5B4A35)
        val bankWall = Color(0xFF8C7254)
        val shallowColor = when (weather) {
            WeatherType.CERAH -> Color(0xFF68D6F2)
            WeatherType.BERAWAN -> Color(0xFF60B4D1)
            WeatherType.BERANGIN -> Color(0xFF59C4E3)
            WeatherType.HUJAN -> Color(0xFF438CA8)
            WeatherType.BADAI -> Color(0xFF2D637D)
        }
        val deepColor = when (weather) {
            WeatherType.CERAH -> Color(0xFF268EC0)
            WeatherType.BERAWAN -> Color(0xFF2E789E)
            WeatherType.BERANGIN -> Color(0xFF2480B0)
            WeatherType.HUJAN -> Color(0xFF205B7A)
            WeatherType.BADAI -> Color(0xFF173F54)
        }

        val yStart = maxOf(WorldConfig.VALLEY_TOP_Y - 10f, viewBounds.top - 96f)
        val yEnd = minOf(WorldConfig.WORLD_H + 60f, viewBounds.bottom + 96f)
        if (yEnd <= yStart) return
        // Quick horizontal cull check
        val midRiverX = WorldConfig.riverCenterX((yStart + yEnd) * 0.5f)
        if (midRiverX + 320f < viewBounds.left || midRiverX - 320f > viewBounds.right) return

        fun buildRiverPolygon(widthScale: Float, extraWidth: Float, yShift: Float = 0f): Path {
            val leftPts = mutableListOf<Offset>()
            val rightPts = mutableListOf<Offset>()
            var y = yStart
            while (y <= yEnd) {
                val cx = WorldConfig.riverCenterX(y)
                val hw = WorldConfig.riverHalfWidth(y, weather) * widthScale + extraWidth
                leftPts.add(Offset(cx - hw, y + yShift))
                rightPts.add(Offset(cx + hw, y + yShift))
                y += 38f
            }
            return Path().apply {
                if (leftPts.isNotEmpty()) {
                    moveTo(leftPts.first().x, leftPts.first().y)
                    leftPts.forEach { lineTo(it.x, it.y) }
                    rightPts.reversed().forEach { lineTo(it.x, it.y) }
                    close()
                }
            }
        }

        // 3D Recessed Riverbank Canyon: outer grass lip -> steep earthen cliff wall -> shadowed water edge -> deep channel!
        drawPath(buildRiverPolygon(1f, 22f), bankGrassShadow)
        drawPath(buildRiverPolygon(1f, 12f, 4f), bankWall)
        drawPath(buildRiverPolygon(1f, 0f, 8f), shallowColor)
        drawPath(buildRiverPolygon(0.7f, 0f, 10f), deepColor)

        // Flowing dynamic current streaks & sparkling caustics driven by weather.riverSpeed!
        val flowOffset = (time * 74f * weather.riverSpeed) % 96f
        val waveAmp = when (weather) {
            WeatherType.CERAH -> 3.5f
            WeatherType.BERAWAN -> 5f
            WeatherType.BERANGIN -> 8f
            WeatherType.HUJAN -> 10f
            WeatherType.BADAI -> 15f
        }
        var y = ((yStart / 96f).toInt() * 96f) + flowOffset
        while (y < yEnd) {
            val cx = WorldConfig.riverCenterX(y)
            val hw = WorldConfig.riverHalfWidth(y, weather) * 0.58f
            val waveShift = sin(time * 4f + y * 0.035f) * waveAmp
            drawLine(
                color = Color.White.copy(alpha = if (weather == WeatherType.BADAI) 0.58f else 0.38f),
                start = Offset(cx - hw * 0.48f + waveShift, y),
                end = Offset(cx - hw * 0.38f + waveShift, y + 30f),
                strokeWidth = if (weather == WeatherType.BADAI) 4.4f else 2.8f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color.White.copy(alpha = if (weather == WeatherType.CERAH) 0.52f else 0.34f),
                start = Offset(cx + hw * 0.42f - waveShift * 0.6f, y + 20f),
                end = Offset(cx + hw * 0.52f - waveShift * 0.6f, y + 48f),
                strokeWidth = 2.6f,
                cap = StrokeCap.Round
            )
            if (weather == WeatherType.BERANGIN || weather == WeatherType.BADAI) {
                drawArc(
                    color = Color.White.copy(alpha = 0.48f),
                    startAngle = 200f,
                    sweepAngle = 140f,
                    useCenter = false,
                    topLeft = Offset(cx - 22f + waveShift, y + 10f),
                    size = Size(44f, 14f),
                    style = Stroke(2.6f, cap = StrokeCap.Round)
                )
            }
            y += 96f
        }
    }

    private fun DrawScope.drawWoodenBridge3D(top: Float, bottom: Float, time: Float, viewBounds: Rect) {
        val midY = (top + bottom) * 0.5f
        val cx = WorldConfig.riverCenterX(midY)
        val left = cx - 166f
        val right = cx + 166f
        val height = bottom - top
        if (!Rect(left - 20f, top - 30f, right + 20f, bottom + 40f).overlaps(viewBounds)) return

        // Bridge cast shadow on flowing water below
        drawRoundRect(
            color = Color(0x450E2A3A),
            topLeft = Offset(left + 8f, top + 20f),
            size = Size(right - left, height),
            cornerRadius = CornerRadius(12f, 12f)
        )
        // 3D Vertical timber pilings descending into the water with white foam rings!
        for (i in 1..3) {
            val pilX = left + i * ((right - left) / 4f)
            drawRect(Color(0xFF4D2B14), Offset(pilX - 7f, bottom - 4f), Size(14f, 24f))
            val foam = 11f + sin(time * 4f + i) * 2.5f
            drawOval(Color(0x88FFFFFF), Offset(pilX - foam, bottom + 15f), Size(foam * 2f, 6f))
        }
        // 3D Arched side thickness beam (creates unmistakable elevated bridge arch!)
        drawRoundRect(
            color = Color(0xFF6B4120),
            topLeft = Offset(left, top + 8f),
            size = Size(right - left, height),
            cornerRadius = CornerRadius(10f, 10f)
        )
        // Sunlit wooden bridge deck
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color(0xFFC28751), Color(0xFFA26A39)), top, bottom),
            topLeft = Offset(left, top - 2f),
            size = Size(right - left, height),
            cornerRadius = CornerRadius(10f, 10f)
        )
        // Individual 3D plank grooves
        var px = left + 12f
        while (px < right - 12f) {
            drawLine(Color(0xFF6B4120), Offset(px, top + 2f), Offset(px, bottom - 6f), strokeWidth = 2.6f)
            px += 20f
        }
        // 3D Handrails & posts with sunlit caps
        drawLine(Color(0xFF5D3418), Offset(left, top + 2f), Offset(right, top + 2f), strokeWidth = 8f, cap = StrokeCap.Round)
        drawLine(Color(0xFF9C6638), Offset(left, top), Offset(right, top), strokeWidth = 4f, cap = StrokeCap.Round)
        drawLine(Color(0xFF5D3418), Offset(left, bottom - 6f), Offset(right, bottom - 6f), strokeWidth = 8f, cap = StrokeCap.Round)
        drawLine(Color(0xFF9C6638), Offset(left, bottom - 8f), Offset(right, bottom - 8f), strokeWidth = 4f, cap = StrokeCap.Round)
        for (i in 0..5) {
            val postX = left + i * ((right - left) / 5f)
            for (py in listOf(top - 16f, bottom - 16f)) {
                drawRoundRect(Color(0xFF4F2C13), Offset(postX - 5.5f, py), Size(11f, 24f), CornerRadius(3f, 3f))
                drawRoundRect(Color(0xFFB57C48), Offset(postX - 5.5f, py - 2f), Size(11f, 8f), CornerRadius(3f, 3f))
            }
        }
    }

    private fun DrawScope.drawMeadowFloraAndButterflies(
        season: Season,
        weather: WeatherType,
        time: Float,
        viewBounds: Rect
    ) {
        val flowerA = if (season == Season.GUGUR) Color(0xFFF5A738) else Color(0xFFFFF59D)
        val flowerB = if (season == Season.SEMI) Color(0xFFFFA8C5) else Color(0xFF9CD9FF)
        val flowerC = if (season == Season.SEMI) Color(0xFFD9B8FF) else Color(0xFFFFFBF2)

        for (i in 0..175) {
            val gx = ((i * 337 + 95) % 4960) + 100f
            val gy = ((i * 223 + 465) % 2620) + 450f
            if (gx < viewBounds.left - 24f || gx > viewBounds.right + 24f ||
                gy < viewBounds.top - 24f || gy > viewBounds.bottom + 24f
            ) continue
            if (WorldConfig.isInsideRiver(gx, gy, weather)) continue
            if (WorldConfig.findPlotAt(gx, gy) != null) continue

            val sway = WorldConfig.windField(gx, gy, time, weather) * 6.5f
            drawLine(Color(0xFF428536), Offset(gx, gy), Offset(gx - 5f + sway, gy - 11f), strokeWidth = 2.2f, cap = StrokeCap.Round)
            drawLine(Color(0xFF5CA849), Offset(gx + 3f, gy), Offset(gx + 6f + sway, gy - 13f), strokeWidth = 2.2f, cap = StrokeCap.Round)
            drawLine(Color(0xFF77C45B), Offset(gx - 2f, gy + 1f), Offset(gx + 1f + sway * 0.8f, gy - 9f), strokeWidth = 1.8f, cap = StrokeCap.Round)
            if (i % 2 == 0) {
                val col = when (i % 6) {
                    0 -> flowerA
                    2 -> flowerB
                    else -> flowerC
                }
                val fx = gx + 6f + sway
                val fy = gy - 14f
                drawCircle(col, 3.8f, Offset(fx, fy))
                drawCircle(Color(0xFFF5C438), 1.6f, Offset(fx, fy))
            }
        }

        // Fluttering sunny-day butterflies across the valley!
        if (weather == WeatherType.CERAH || weather == WeatherType.BERAWAN) {
            for (b in 0..15) {
                val baseX = ((b * 613 + 300) % 4600) + 250f
                val baseY = ((b * 419 + 620) % 2300) + 550f
                val bx = baseX + sin(time * 1.1f + b * 1.7f) * 65f
                val by = baseY + cos(time * 1.5f + b * 2.1f) * 36f
                if (bx < viewBounds.left - 20f || bx > viewBounds.right + 20f ||
                    by < viewBounds.top - 20f || by > viewBounds.bottom + 20f
                ) continue
                val wing = abs(sin(time * 14f + b * 2f)) * 5.5f + 1.5f
                val col = if (b % 2 == 0) Color(0xFFFFE57F) else Color(0xFFFFB5D8)
                drawOval(col, Offset(bx - wing, by - 4f), Size(wing, 6f))
                drawOval(col, Offset(bx, by - 4f), Size(wing, 6f))
            }
        }
    }

    /**
     * 3D Extruded Farmhouse with shaded side wall, stone plinth, pitched roof thickness, chimney, porch, hearth & shipping bin!
     */
    fun DrawScope.drawFarmhouse3D(isEvening: Boolean, time: Float, minuteOfDay: Int) {
        val r = WorldConfig.farmhouseRect
        val (shX, _) = sunShadowOffset(minuteOfDay)
        val depthX = 28f // 3D oblique side wall extrusion!

        // Dynamic 3D ground cast shadow
        drawRoundRect(
            Color(0x3D181008),
            Offset(r.left + 8f + shX * 0.55f, r.bottom - 18f),
            Size(r.width + depthX, 38f),
            CornerRadius(16f, 16f)
        )

        // 3D Shaded Right Side Wall (extruded depth face!)
        val sideWall = Path().apply {
            moveTo(r.right - 14f, r.top + 82f)
            lineTo(r.right + depthX - 10f, r.top + 66f)
            lineTo(r.right + depthX - 10f, r.bottom - 14f)
            lineTo(r.right - 14f, r.bottom)
            close()
        }
        drawPath(sideWall, Color(0xFFD4C1A3))
        drawPath(sideWall, Color(0xFF7D5836), style = Stroke(2.2f))
        // Side stone plinth
        val sidePlinth = Path().apply {
            moveTo(r.right - 14f, r.bottom - 24f)
            lineTo(r.right + depthX - 10f, r.bottom - 36f)
            lineTo(r.right + depthX - 10f, r.bottom - 14f)
            lineTo(r.right - 14f, r.bottom)
            close()
        }
        drawPath(sidePlinth, Color(0xFF6F685E))

        // Front sunlit cream plaster & timber facade
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color(0xFFFAF0DC), Color(0xFFEAD9BA)), r.top + 80f, r.bottom),
            topLeft = Offset(r.left + 12f, r.top + 80f),
            size = Size(r.width - 26f, r.height - 80f),
            cornerRadius = CornerRadius(5f, 5f)
        )
        // Eaves cast shadow across top of front wall
        drawRect(Color(0x333B2210), Offset(r.left + 12f, r.top + 80f), Size(r.width - 26f, 14f))
        // Stone base foundation
        drawRect(Color(0xFF8C8478), Offset(r.left + 12f, r.bottom - 24f), Size(r.width - 26f, 24f))
        // Heavy timber beams
        drawRect(Color(0xFF6E4326), Offset(r.left + 12f, r.top + 80f), Size(11f, r.height - 80f))
        drawRect(Color(0xFF6E4326), Offset(r.right - 25f, r.top + 80f), Size(11f, r.height - 80f))

        // 3D Stone Chimney with shaded right face
        drawRoundRect(Color(0xFF9C9389), Offset(r.right - 56f, r.top + 4f), Size(28f, 68f), CornerRadius(4f, 4f))
        drawRect(Color(0xFF787067), Offset(r.right - 34f, r.top + 6f), Size(10f, 64f))

        // 3D Pitched Shingled Roof (shaded right roof slope + sunlit front gable!)
        val roofSide = Path().apply {
            moveTo(r.center.x, r.top + 2f)
            lineTo(r.center.x + depthX, r.top - 10f)
            lineTo(r.right + depthX + 2f, r.top + 74f)
            lineTo(r.right + 8f, r.top + 90f)
            close()
        }
        drawPath(roofSide, Color(0xFF8F3824))
        drawPath(roofSide, Color(0xFF632113), style = Stroke(3f))

        val roofFront = Path().apply {
            moveTo(r.left - 10f, r.top + 90f)
            lineTo(r.center.x, r.top + 2f)
            lineTo(r.right + 10f, r.top + 90f)
            close()
        }
        drawPath(
            roofFront,
            brush = Brush.verticalGradient(listOf(Color(0xFFD15B3E), Color(0xFFA8422A)), r.top, r.top + 90f)
        )
        drawPath(roofFront, Color(0xFF752A19), style = Stroke(4f))
        // Roof shingle lines
        for (k in 1..4) {
            val ry = r.top + 18f + k * 15f
            val halfW = k * 29f
            drawLine(Color(0x555E2114), Offset(r.center.x - halfW, ry), Offset(r.center.x + halfW, ry), strokeWidth = 2.2f)
        }

        // 3D Wooden Porch Steps & Arched Door
        val doorX = r.center.x - 20f
        val doorY = r.bottom - 66f
        drawRoundRect(Color(0xFF7D4B28), Offset(doorX - 10f, r.bottom - 6f), Size(60f, 14f), CornerRadius(4f, 4f))
        drawRoundRect(Color(0xFF9C6338), Offset(doorX - 10f, r.bottom - 10f), Size(60f, 9f), CornerRadius(4f, 4f))
        drawRoundRect(Color(0xFF6B3E20), Offset(doorX, doorY), Size(40f, 62f), CornerRadius(16f, 16f))
        drawCircle(Color(0xFFEEC050), 4f, Offset(doorX + 30f, doorY + 34f))

        // Recessed 3D Windows with Flower Boxes & Evening Lantern Glow
        val winColor = if (isEvening) Color(0xFFFFDA75) else Color(0xFF89D4F2)
        for (wx in listOf(r.left + 38f, r.right - 84f)) {
            drawRoundRect(Color(0xFF5D341B), Offset(wx - 4f, r.bottom - 68f), Size(42f, 38f), CornerRadius(6f, 6f))
            drawRoundRect(winColor, Offset(wx, r.bottom - 64f), Size(34f, 30f), CornerRadius(4f, 4f))
            drawLine(Color(0xFF5D341B), Offset(wx + 17f, r.bottom - 64f), Offset(wx + 17f, r.bottom - 34f), strokeWidth = 2.5f)
            drawLine(Color(0xFF5D341B), Offset(wx, r.bottom - 49f), Offset(wx + 34f, r.bottom - 49f), strokeWidth = 2.5f)
            // 3D Flower box
            drawRoundRect(Color(0xFF8C5630), Offset(wx - 3f, r.bottom - 34f), Size(40f, 10f), CornerRadius(3f, 3f))
            drawCircle(Color(0xFFFF7A96), 4f, Offset(wx + 8f, r.bottom - 35f))
            drawCircle(Color(0xFFFFE066), 4f, Offset(wx + 18f, r.bottom - 35f))
            drawCircle(Color(0xFFFF7A96), 4f, Offset(wx + 28f, r.bottom - 35f))
        }
        if (isEvening) {
            drawCircle(
                brush = Brush.radialGradient(listOf(Color(0x48FFCF66), Color.Transparent), Offset(r.center.x, r.bottom - 30f), 145f),
                radius = 145f,
                center = Offset(r.center.x, r.bottom - 30f)
            )
        }

        // Outdoor 3D Brick Cooking Hearth & Iron Pot
        val (hx, hy) = WorldConfig.kitchenHearthPos
        drawOval(Color(0x36000000), Offset(hx - 28f, hy + 8f), Size(60f, 18f))
        drawRoundRect(Color(0xFF7D4430), Offset(hx - 18f, hy - 18f), Size(48f, 34f), CornerRadius(6f, 6f))
        drawRoundRect(Color(0xFFB3664A), Offset(hx - 24f, hy - 16f), Size(46f, 32f), CornerRadius(6f, 6f))
        val fireGlow = 0.85f + 0.15f * sin(time * 12f)
        drawRoundRect(Color(0xFFFF8C24).copy(alpha = fireGlow), Offset(hx - 11f, hy - 2f), Size(22f, 16f), CornerRadius(8f, 8f))
        drawOval(Color(0xFF2E3136), Offset(hx - 16f, hy - 25f), Size(32f, 15f))

        // 3D Wooden Shipping Bin (Sell-Only!)
        val (sx, sy) = WorldConfig.shippingBinPos
        drawOval(Color(0x36000000), Offset(sx - 26f, sy + 10f), Size(58f, 16f))
        drawRoundRect(Color(0xFF6B4122), Offset(sx - 18f, sy - 16f), Size(48f, 34f), CornerRadius(6f, 6f))
        drawRoundRect(Color(0xFF945E34), Offset(sx - 24f, sy - 14f), Size(46f, 32f), CornerRadius(6f, 6f))
        drawRoundRect(Color(0xFFB57B4A), Offset(sx - 27f, sy - 22f), Size(54f, 12f), CornerRadius(4f, 4f))
        drawLine(Color(0xFF5A361A), Offset(sx - 12f, sy - 14f), Offset(sx - 12f, sy + 18f), strokeWidth = 2.2f)
        drawLine(Color(0xFF5A361A), Offset(sx + 10f, sy - 14f), Offset(sx + 10f, sy + 18f), strokeWidth = 2.2f)
    }

    /**
     * 3D Red Harvest Moon Barn + Cylindrical Shaded Silo + 3D Chicken Coop!
     */
    fun DrawScope.drawRedBarnAndCoop3D(minuteOfDay: Int) {
        val r = WorldConfig.redBarnRect
        val (shX, _) = sunShadowOffset(minuteOfDay)
        val depthX = 32f

        // Barn cast shadow
        drawRoundRect(Color(0x3D181008), Offset(r.left + 6f + shX * 0.55f, r.bottom - 16f), Size(r.width + depthX, 34f), CornerRadius(14f, 14f))

        // 3D Cylindrical Silo beside barn with curved specular shading
        drawRoundRect(
            brush = Brush.horizontalGradient(listOf(Color(0xFFE06952), Color(0xFFB84534), Color(0xFF7D2A1F)), r.left - 44f, r.left + 4f),
            topLeft = Offset(r.left - 44f, r.top + 16f),
            size = Size(48f, r.height - 18f),
            cornerRadius = CornerRadius(10f, 10f)
        )
        drawArc(
            brush = Brush.horizontalGradient(listOf(Color(0xFFB3BCC4), Color(0xFF7D868E), Color(0xFF555D63)), r.left - 46f, r.left + 6f),
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = true,
            topLeft = Offset(r.left - 46f, r.top - 6f),
            size = Size(52f, 44f)
        )

        // 3D Shaded Right Barn Side Wall
        val sideWall = Path().apply {
            moveTo(r.right - 12f, r.top + 72f)
            lineTo(r.right + depthX - 8f, r.top + 56f)
            lineTo(r.right + depthX - 8f, r.bottom - 14f)
            lineTo(r.right - 12f, r.bottom)
            close()
        }
        drawPath(sideWall, Color(0xFF8F2921))

        // Front Barn Red Facade
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color(0xFFD64538), Color(0xFFB33228)), r.top + 70f, r.bottom),
            topLeft = Offset(r.left + 10f, r.top + 70f),
            size = Size(r.width - 22f, r.height - 70f),
            cornerRadius = CornerRadius(5f, 5f)
        )
        // 3D Gambrel Roof Side Slope + Front Gable
        val roofSide = Path().apply {
            moveTo(r.center.x, r.top + 2f)
            lineTo(r.center.x + depthX, r.top - 12f)
            lineTo(r.right + depthX - 2f, r.top + 60f)
            lineTo(r.right + 8f, r.top + 78f)
            close()
        }
        drawPath(roofSide, Color(0xFF5D341C))
        val roof = Path().apply {
            moveTo(r.left - 8f, r.top + 78f)
            lineTo(r.left + 38f, r.top + 24f)
            lineTo(r.center.x, r.top + 2f)
            lineTo(r.right - 38f, r.top + 24f)
            lineTo(r.right + 8f, r.top + 78f)
            close()
        }
        drawPath(roof, Color(0xFF854D2E))
        drawPath(roof, Color(0xFFF7F2E8), style = Stroke(4f))

        // Classic white X-braced double barn doors
        val dx = r.center.x - 34f
        val dy = r.bottom - 68f
        drawRect(Color(0xFF9C2920), Offset(dx, dy), Size(68f, 66f))
        drawRect(Color(0xFFF7F2E8), Offset(dx, dy), Size(68f, 66f), style = Stroke(4.5f))
        drawLine(Color(0xFFF7F2E8), Offset(dx, dy), Offset(dx + 68f, dy + 66f), strokeWidth = 3.8f)
        drawLine(Color(0xFFF7F2E8), Offset(dx + 68f, dy), Offset(dx, dy + 66f), strokeWidth = 3.8f)
        // Hayloft window
        drawRect(Color(0xFF472515), Offset(r.center.x - 16f, r.top + 38f), Size(32f, 24f))
        drawRect(Color(0xFFF7F2E8), Offset(r.center.x - 16f, r.top + 38f), Size(32f, 24f), style = Stroke(3.2f))

        // 3D Cozy Chicken Coop
        val c = WorldConfig.chickenCoopRect
        val cd = 22f
        drawRoundRect(Color(0x36000000), Offset(c.left + 6f + shX * 0.4f, c.bottom - 12f), Size(c.width + cd, 26f), CornerRadius(10f, 10f))
        val cSide = Path().apply {
            moveTo(c.right - 12f, c.top + 56f)
            lineTo(c.right + cd - 8f, c.top + 44f)
            lineTo(c.right + cd - 8f, c.bottom - 12f)
            lineTo(c.right - 12f, c.bottom)
            close()
        }
        drawPath(cSide, Color(0xFFB3824B))
        drawRoundRect(Color(0xFFDEA96C), Offset(c.left + 12f, c.top + 54f), Size(c.width - 24f, c.height - 54f), CornerRadius(6f, 6f))
        val cRoofSide = Path().apply {
            moveTo(c.center.x, c.top + 6f)
            lineTo(c.center.x + cd, c.top - 4f)
            lineTo(c.right + cd, c.top + 48f)
            lineTo(c.right + 6f, c.top + 62f)
            close()
        }
        drawPath(cRoofSide, Color(0xFF693B1B))
        val cRoof = Path().apply {
            moveTo(c.left - 6f, c.top + 62f)
            lineTo(c.center.x, c.top + 6f)
            lineTo(c.right + 6f, c.top + 62f)
            close()
        }
        drawPath(cRoof, Color(0xFF94582D))
        drawRoundRect(Color(0xFF472812), Offset(c.center.x - 16f, c.bottom - 42f), Size(32f, 40f), CornerRadius(14f, 14f))
    }

    /**
     * 3D Village Market Stalls (Pak Bima Seed Shop, Ibu Sari Bakery, Pak Darma Ranch) + Noticeboard
     */
    fun DrawScope.drawMarketStall3D(r: Rect, stripeA: Color, stripeB: Color, minuteOfDay: Int) {
        val (shX, _) = sunShadowOffset(minuteOfDay)
        val depth = 24f
        drawRoundRect(Color(0x38000000), Offset(r.left + 8f + shX * 0.45f, r.bottom - 14f), Size(r.width + depth, 30f), CornerRadius(12f, 12f))
        // 3D Shaded Right Wall
        val side = Path().apply {
            moveTo(r.right - 10f, r.top + 60f)
            lineTo(r.right + depth - 6f, r.top + 46f)
            lineTo(r.right + depth - 6f, r.bottom - 12f)
            lineTo(r.right - 10f, r.bottom)
            close()
        }
        drawPath(side, Color(0xFFD2BE9E))
        // Timber shop body
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color(0xFFF8EBD2), Color(0xFFE7D4B1)), r.top + 56f, r.bottom),
            topLeft = Offset(r.left + 10f, r.top + 56f),
            size = Size(r.width - 20f, r.height - 56f),
            cornerRadius = CornerRadius(6f, 6f)
        )
        // 3D Counter shelf
        drawRoundRect(Color(0xFF6B4121), Offset(r.left + 14f, r.bottom - 38f), Size(r.width - 28f, 24f), CornerRadius(4f, 4f))
        drawRoundRect(Color(0xFF9C663A), Offset(r.left + 14f, r.bottom - 42f), Size(r.width - 28f, 14f), CornerRadius(4f, 4f))
        // 3D Striped cloth awning with pitched top depth!
        val stripeCount = 6
        val sw = r.width / stripeCount
        for (i in 0 until stripeCount) {
            val col = if (i % 2 == 0) stripeA else stripeB
            val darkCol = lerp(col, Color.Black, 0.22f)
            // Back sloped canopy depth
            drawRoundRect(darkCol, Offset(r.left + i * sw + 8f, r.top + 8f), Size(sw + 1f, 38f), CornerRadius(5f, 5f))
            // Front scalloped drape
            drawRoundRect(col, Offset(r.left + i * sw, r.top + 20f), Size(sw + 1f, 48f), CornerRadius(7f, 7f))
        }
        // Colorful produce crates & sacks displayed on counter
        drawCircle(Color(0xFFE03E32), 7.5f, Offset(r.left + 48f, r.bottom - 36f))
        drawCircle(Color(0xFFF5C83B), 7.5f, Offset(r.left + 72f, r.bottom - 36f))
        drawCircle(Color(0xFF5FB54D), 7.5f, Offset(r.right - 56f, r.bottom - 36f))
    }

    fun DrawScope.drawNoticeboard3D() {
        val (nx, ny) = WorldConfig.noticeboardPos
        drawOval(Color(0x36000000), Offset(nx - 28f, ny + 14f), Size(58f, 16f))
        drawRect(Color(0xFF5E371B), Offset(nx - 20f, ny - 18f), Size(7f, 38f))
        drawRect(Color(0xFF5E371B), Offset(nx + 13f, ny - 18f), Size(7f, 38f))
        drawRoundRect(Color(0xFF6B4121), Offset(nx - 26f, ny - 40f), Size(60f, 38f), CornerRadius(6f, 6f))
        drawRoundRect(Color(0xFF945E34), Offset(nx - 30f, ny - 38f), Size(58f, 36f), CornerRadius(6f, 6f))
        drawRoundRect(Color(0xFFEAD4A4), Offset(nx - 25f, ny - 33f), Size(48f, 26f), CornerRadius(3f, 3f))
        drawRect(Color.White, Offset(nx - 19f, ny - 29f), Size(15f, 18f))
        drawRect(Color(0xFFFFF0A8), Offset(nx + 2f, ny - 27f), Size(17f, 16f))
    }

    /**
     * 3D Far-East Scenic Sakura Gazebo!
     */
    fun DrawScope.drawEastGazebo3D(minuteOfDay: Int) {
        val r = WorldConfig.eastGazeboRect
        val (shX, _) = sunShadowOffset(minuteOfDay)
        drawOval(Color(0x3A16100A), Offset(r.left + shX * 0.45f, r.bottom - 26f), Size(r.width + 24f, 44f))
        // 3D Octagonal raised timber platform
        drawRoundRect(Color(0xFF693F20), Offset(r.left + 12f, r.bottom - 30f), Size(r.width - 24f, 32f), CornerRadius(12f, 12f))
        drawRoundRect(Color(0xFFA87042), Offset(r.left + 12f, r.bottom - 38f), Size(r.width - 24f, 26f), CornerRadius(12f, 12f))
        // 4 Wooden pillars
        for (px in listOf(r.left + 26f, r.left + 74f, r.right - 84f, r.right - 36f)) {
            drawRect(Color(0xFF7D4924), Offset(px, r.top + 64f), Size(11f, r.height - 96f))
        }
        // Pagoda-style double-tiered 3D terracotta/jade roof
        val roof = Path().apply {
            moveTo(r.left - 14f, r.top + 78f)
            quadraticTo(r.center.x, r.top + 38f, r.center.x, r.top + 2f)
            quadraticTo(r.center.x, r.top + 38f, r.right + 14f, r.top + 78f)
            close()
        }
        drawPath(roof, brush = Brush.verticalGradient(listOf(Color(0xFF478A6B), Color(0xFF2C634B)), r.top, r.top + 78f))
        drawPath(roof, Color(0xFFEAD4A4), style = Stroke(3.2f))
        drawCircle(Color(0xFFEBC564), 7f, Offset(r.center.x, r.top + 2f))
    }

    fun DrawScope.drawGardenWell3D() {
        val (wx, wy) = WorldConfig.gardenWellPos
        drawOval(Color(0x36000000), Offset(wx - 28f, wy + 4f), Size(58f, 20f))
        // 3D Stone cylindrical wall
        drawOval(Color(0xFF7A7368), Offset(wx - 26f, wy - 10f), Size(52f, 28f))
        drawOval(Color(0xFFA69E91), Offset(wx - 26f, wy - 18f), Size(52f, 24f))
        drawOval(Color(0xFF3E98C4), Offset(wx - 19f, wy - 13f), Size(38f, 15f))
        // Wooden A-frame roof posts
        drawRect(Color(0xFF6B4121), Offset(wx - 24f, wy - 50f), Size(6f, 40f))
        drawRect(Color(0xFF6B4121), Offset(wx + 18f, wy - 50f), Size(6f, 40f))
        val cap = Path().apply {
            moveTo(wx - 34f, wy - 44f)
            lineTo(wx, wy - 70f)
            lineTo(wx + 34f, wy - 44f)
            close()
        }
        drawPath(cap, Color(0xFFA84832))
    }

    fun DrawScope.drawScarecrow3D(windStrength: Float, time: Float) {
        val (sx, sy) = WorldConfig.scarecrowPos
        val sway = sin(time * 2.8f) * (2f + windStrength * 5f)
        drawOval(Color(0x33000000), Offset(sx - 15f, sy + 2f), Size(30f, 10f))
        rotate(degrees = sway, pivot = Offset(sx, sy + 4f)) {
            drawLine(Color(0xFF6B4121), Offset(sx, sy + 6f), Offset(sx, sy - 42f), strokeWidth = 5f, cap = StrokeCap.Round)
            drawLine(Color(0xFF6B4121), Offset(sx - 22f, sy - 26f), Offset(sx + 22f, sy - 26f), strokeWidth = 4.5f, cap = StrokeCap.Round)
            drawRoundRect(Color(0xFF4E7CA8), Offset(sx - 11f, sy - 30f), Size(22f, 20f), CornerRadius(4f, 4f))
            drawCircle(Color(0xFFEAD4A4), 10f, Offset(sx, sy - 44f))
            // Straw hat
            drawOval(Color(0xFFD9AE55), Offset(sx - 17f, sy - 54f), Size(34f, 9f))
            drawArc(Color(0xFFEBC56E), 180f, 180f, true, Offset(sx - 10f, sy - 62f), Size(20f, 16f))
        }
    }

    fun DrawScope.drawLampPost3D(lamp: WorldConfig.LampPost, isEvening: Boolean) {
        val lx = lamp.x
        val ly = lamp.y
        drawOval(Color(0x33000000), Offset(lx - 10f, ly + 2f), Size(22f, 8f))
        drawRect(Color(0xFF3E3B39), Offset(lx - 3f, ly - 52f), Size(6f, 56f))
        drawRoundRect(Color(0xFF2E2C2A), Offset(lx - 9f, ly - 64f), Size(18f, 15f), CornerRadius(4f, 4f))
        drawCircle(if (isEvening) Color(0xFFFFE57F) else Color(0xFFE3F2FD), 5.5f, Offset(lx, ly - 56f))
        if (isEvening) {
            drawCircle(
                brush = Brush.radialGradient(listOf(Color(0x55FFD566), Color.Transparent), Offset(lx, ly - 52f), 92f),
                radius = 92f,
                center = Offset(lx, ly - 52f)
            )
        }
    }

    fun DrawScope.drawRock3D(rock: WorldConfig.RockProp, minuteOfDay: Int) {
        val (shX, _) = sunShadowOffset(minuteOfDay)
        val r = rock.radius
        drawOval(Color(0x36000000), Offset(rock.x - r + shX * 0.3f, rock.y + r * 0.12f), Size(r * 2.1f, r * 0.72f))
        drawOval(
            brush = Brush.radialGradient(listOf(Color(0xFFB5AEA3), Color(0xFF8C8479), Color(0xFF635D54)), Offset(rock.x - r * 0.3f, rock.y - r * 0.4f), r * 1.4f),
            topLeft = Offset(rock.x - r, rock.y - r * 0.75f),
            size = Size(r * 2f, r * 1.35f)
        )
        if (rock.mossy) {
            drawArc(Color(0xFF569C44), 190f, 145f, true, Offset(rock.x - r * 0.85f, rock.y - r * 0.72f), Size(r * 1.5f, r * 0.7f))
        }
    }

    /**
     * Volumetric 3D Trees (Oak, Sakura, Pine, Orchard Apple Tree) with sun-lit highlights & cast shadows!
     */
    fun DrawScope.drawTree3D(
        tree: WorldConfig.TreeSpot,
        season: Season,
        windStrength: Float,
        time: Float,
        minuteOfDay: Int
    ) {
        val x = tree.x
        val y = tree.y
        val r = tree.canopyRadius
        val sway = sin(time * 2.1f + x * 0.008f) * (3f + windStrength * 7.5f)
        val (shX, _) = sunShadowOffset(minuteOfDay)

        // Dynamic directional 3D canopy shadow
        drawOval(
            Color(0x3614240D),
            Offset(x - r * 0.88f + shX * 0.8f, y + 8f),
            Size(r * 1.78f, r * 0.68f)
        )

        // Sturdy 3D flared trunk with sunlit left bark & shaded right bark
        drawRoundRect(
            brush = Brush.horizontalGradient(listOf(Color(0xFF8C5D38), Color(0xFF694224), Color(0xFF472B16)), x - 13f, x + 13f),
            topLeft = Offset(x - 12f, y - 20f),
            size = Size(24f, 48f),
            cornerRadius = CornerRadius(7f, 7f)
        )

        if (tree.kind == WorldConfig.TreeKind.PINE) {
            // Layered 3D Conical Pine Tree!
            val darkPine = if (season == Season.GUGUR) Color(0xFF2E5C3E) else Color(0xFF1F5432)
            val midPine = if (season == Season.GUGUR) Color(0xFF3F784F) else Color(0xFF2E7342)
            val hiPine = Color(0xFF499655)
            for (tier in 0..2) {
                val ty = y - 16f - tier * 24f
                val tw = r * (0.95f - tier * 0.22f)
                val th = 44f - tier * 4f
                val sx = sway * (0.5f + tier * 0.35f)
                val tri = Path().apply {
                    moveTo(x - tw + sx, ty)
                    lineTo(x + sx, ty - th)
                    lineTo(x + tw + sx, ty)
                    close()
                }
                drawPath(tri, brush = Brush.horizontalGradient(listOf(hiPine, midPine, darkPine), x - tw + sx, x + tw + sx))
            }
            return
        }

        val (deepLeaf, baseLeaf, midLeaf, hiLeaf) = when {
            tree.kind == WorldConfig.TreeKind.SAKURA && season == Season.SEMI ->
                QuadColor(Color(0xFFC46D8A), Color(0xFFE58DA9), Color(0xFFF9B8CC), Color(0xFFFFDCE8))
            season == Season.GUGUR ->
                QuadColor(Color(0xFF8F3818), Color(0xFFC45C27), Color(0xFFE38534), Color(0xFFF7B952))
            season == Season.DINGIN ->
                QuadColor(Color(0xFF7D9CB0), Color(0xFFB3CFE0), Color(0xFFDFEFFA), Color(0xFFFFFFFF))
            else ->
                QuadColor(Color(0xFF1E5428), Color(0xFF2F7538), Color(0xFF4B9C4B), Color(0xFF79C963))
        }

        // Volumetric 3D foliage cluster (deep shaded base -> mid lobes -> sunlit crown highlight)
        drawCircle(deepLeaf, r * 0.72f, Offset(x + r * 0.22f + sway * 0.6f, y - 24f))
        drawCircle(baseLeaf, r * 0.74f, Offset(x - r * 0.34f + sway * 0.7f, y - 30f))
        drawCircle(baseLeaf, r * 0.72f, Offset(x + r * 0.34f + sway * 0.7f, y - 30f))
        drawCircle(midLeaf, r * 0.80f, Offset(x + sway, y - 46f))
        drawCircle(hiLeaf, r * 0.46f, Offset(x - r * 0.22f + sway * 1.15f, y - 58f))

        // Glossy hanging apples on Orchard trees!
        if (tree.kind == WorldConfig.TreeKind.ORCHARD) {
            for ((ax, ay) in listOf(-18f to -34f, 16f to -38f, -4f to -54f, 22f to -24f)) {
                drawCircle(Color(0xFFE0352B), 5.2f, Offset(x + ax + sway, y + ay))
                drawCircle(Color.White.copy(alpha = 0.7f), 1.6f, Offset(x + ax - 1.5f + sway, y + ay - 1.5f))
            }
        }
    }

    private data class QuadColor(val a: Color, val b: Color, val c: Color, val d: Color)
}
