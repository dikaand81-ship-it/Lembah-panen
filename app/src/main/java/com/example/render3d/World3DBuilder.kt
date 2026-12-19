package com.example.render3d

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import com.example.data.*
import com.example.engine.WorldConfig
import kotlin.math.*

object World3DBuilder {

    private val skyPathScratch = Path()
    private val birdPathScratch = Path()
    private val waterRibbonScratch = Path()
    private val jetPathScratch = Path()
    private var heightRowPrev = FloatArray(64)
    private var heightRowCur = FloatArray(64)

    /**
     * Draws the 360° 3D Sky Dome, glowing moving Sun/Moon, drifting clouds, and panoramic misty mountains!
     */
    fun DrawScope.drawSkyDome3D(state: GameWorldUiState, camera: Camera3D) {
        val w = size.width
        val h = size.height
        val weather = state.weather
        val m = state.minuteOfDay
        val t = state.worldTime
        val isLowRam = state.graphicsQuality == GraphicsQuality.LOW_RAM
        val horizonY = if (camera.isFirstPerson) {
            camera.horizonScreenY().coerceIn(-h * 0.48f, h * 1.48f)
        } else {
            camera.horizonScreenY().coerceIn(h * 0.08f, h * 0.45f)
        }

        val (skyTop, skyMid, skyHorizon) = when {
            weather == WeatherType.BADAI -> Triple(Color(0xFF2B3A4C), Color(0xFF45576B), Color(0xFF6B7F94))
            weather == WeatherType.HUJAN -> Triple(Color(0xFF4A667E), Color(0xFF6E899E), Color(0xFF9EB5C4))
            m >= 1120 -> Triple(Color(0xFF121C38), Color(0xFF24355E), Color(0xFF4E5B80)) // Starry dusk/night
            m >= 970 -> Triple(Color(0xFF45649C), Color(0xFFE08358), Color(0xFFFFCA82))  // Golden sunset
            m < 450 -> Triple(Color(0xFF5A82B8), Color(0xFFE8A47C), Color(0xFFFFE0A8))   // Rose-gold dawn
            weather == WeatherType.BERAWAN -> Triple(Color(0xFF7CA4C2), Color(0xFFA7C6D9), Color(0xFFD6E6EE))
            else -> Triple(Color(0xFF3E9FE8), Color(0xFF7ECDF7), Color(0xFFD8F3FF))      // Crisp Harvest Moon sky
        }

        // Fill entire screen backdrop so horizon seamlessly blends with 3D terrain fog
        drawRect(
            brush = Brush.verticalGradient(
                colorStops = arrayOf(
                    0.0f to skyTop,
                    0.55f to skyMid,
                    1.0f to skyHorizon
                ),
                startY = 0f,
                endY = (horizonY + 120f).coerceAtLeast(140f)
            ),
            topLeft = Offset.Zero,
            size = Size(w, h)
        )

        // Subtle twinkling starfield + soft crescent starlight halo at dusk/night
        if (m >= 1090 && weather != WeatherType.BADAI && weather != WeatherType.HUJAN) {
            val starMax = if (isLowRam) 20 else 38
            for (i in 0..starMax) {
                val sx = ((i * 197f - camera.yawRad * 260f) % w + w) % w
                val sy = (i * 43f) % (horizonY * 0.88f).coerceAtLeast(30f)
                val tw = 0.35f + 0.65f * abs(sin(t * 2.4f + i * 0.9f))
                val r = 1.4f + (i % 3) * 0.65f
                if (!isLowRam && i % 7 == 0) {
                    drawCircle(Color(0x44FFF8D6).copy(alpha = tw * 0.45f), r * 3.2f, Offset(sx, sy))
                }
                drawCircle(Color(0xFFFFF8D6).copy(alpha = tw), r, Offset(sx, sy))
            }
        }

        // Glowing 3D Sun / Moon with multi-ring atmospheric corona positioned by time of day & camera orbit!
        val dayFrac = ((m - 360f) / 840f).coerceIn(0f, 1f)
        val sunAzimuth = -0.9f + dayFrac * 1.8f - camera.yawRad
        val sunX = w * 0.5f + sin(sunAzimuth) * w * 0.46f
        val sunY = horizonY - sin(dayFrac * PI.toFloat()) * (horizonY * 0.72f) - 14f
        if (weather != WeatherType.BADAI && cos(sunAzimuth) > -0.25f) {
            val isMoon = m >= 1130
            val orbColor = if (isMoon) Color(0xFFF5F8FF) else if (m >= 970) Color(0xFFFFAE52) else Color(0xFFFFF4B8)
            val outerCoronaR = if (isMoon) 98f else 148f
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(orbColor.copy(alpha = 0.44f), orbColor.copy(alpha = 0.14f), Color.Transparent),
                    Offset(sunX, sunY),
                    outerCoronaR
                ),
                radius = outerCoronaR,
                center = Offset(sunX, sunY)
            )
            drawCircle(
                brush = Brush.radialGradient(listOf(Color.White.copy(alpha = 0.82f), Color.Transparent), Offset(sunX, sunY), 52f),
                radius = 52f,
                center = Offset(sunX, sunY)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color.White, orbColor),
                    Offset(sunX - 4f, sunY - 4f),
                    if (isMoon) 20f else 26f
                ),
                radius = if (isMoon) 19f else 25f,
                center = Offset(sunX, sunY)
            )
            if (isMoon) {
                drawCircle(Color(0x66B0C4E8), 6f, Offset(sunX - 5f, sunY + 3f))
                drawCircle(Color(0x55B0C4E8), 4f, Offset(sunX + 6f, sunY - 4f))
                drawArc(
                    color = Color(0xAAFFFFFF),
                    startAngle = 210f,
                    sweepAngle = 115f,
                    useCenter = false,
                    topLeft = Offset(sunX - 18f, sunY - 18f),
                    size = Size(36f, 36f),
                    style = Stroke(width = 2.4f, cap = StrokeCap.Round)
                )
            } else {
                drawCircle(Color(0xFFFFFBE6), 17f, Offset(sunX, sunY))
            }
        }

        // Volumetric shaded multi-puff horizon clouds (soft shadow belly + sunlit crest)
        val cloudLitCol = when {
            weather == WeatherType.BADAI -> Color(0xCC6B7B8C)
            weather == WeatherType.HUJAN -> Color(0xD893A4B3)
            m >= 1120 -> Color(0xAA4D6085)
            m >= 970 -> Color(0xEEFFD3B6)
            m < 450 -> Color(0xEEFFE0CC)
            else -> Color(0xF5FFFDF9)
        }
        val cloudShadowCol = when {
            weather == WeatherType.BADAI -> Color(0xCC4A5866)
            weather == WeatherType.HUJAN -> Color(0xCC6D7E8C)
            m >= 1120 -> Color(0xAA2F3E5E)
            m >= 970 -> Color(0xDDE09575)
            m < 450 -> Color(0xDDD6A596)
            else -> Color(0xE0D4E8F5)
        }
        val cloudMidCol = lerp(cloudLitCol, cloudShadowCol, 0.25f)
        val cloudMax = if (isLowRam) 6 else 9
        for (i in 0..cloudMax) {
            val cx = (((i * 225f + t * (9f + state.windStrength * 14f) - camera.yawRad * 320f) % (w + 260f)) + (w + 260f)) % (w + 260f) - 130f
            val cy = (horizonY * 0.22f + (i % 3) * 28f).coerceAtLeast(22f)
            val sc = 0.85f + (i % 3) * 0.16f
            // Underside soft cloud shadow belly + lit cumulus puffs (zero per-cloud gradient shader allocation!)
            drawOval(cloudShadowCol, Offset(cx - 46f * sc, cy + 4f * sc), Size(92f * sc, 28f * sc))
            drawCircle(cloudMidCol, 22f * sc, Offset(cx - 26f * sc, cy + 4f * sc))
            drawCircle(cloudMidCol, 25f * sc, Offset(cx + 27f * sc, cy + 3f * sc))
            drawCircle(cloudLitCol, 31f * sc, Offset(cx, cy - 3f * sc))
            drawCircle(cloudLitCol.copy(alpha = 0.78f), 17f * sc, Offset(cx - 10f * sc, cy - 13f * sc))
        }

        // Peaceful soaring valley bird silhouettes in clear morning/day/sunset skies
        if (weather == WeatherType.CERAH && m in 400..1100) {
            val birdCol = if (m >= 970) Color(0x885C3A38) else Color(0x77365269)
            val birdMax = if (isLowRam) 2 else 4
            for (b in 0..birdMax) {
                val bx = (((b * 185f + t * 24f - camera.yawRad * 220f) % (w + 180f)) + (w + 180f)) % (w + 180f) - 90f
                val by = (horizonY * 0.36f + sin(t * 0.9f + b * 1.4f) * 14f + (b % 3) * 18f).coerceAtLeast(26f)
                val flap = sin(t * 7.5f + b * 1.9f) * 4.5f
                birdPathScratch.reset()
                birdPathScratch.moveTo(bx - 10f, by - flap)
                birdPathScratch.quadraticTo(bx - 4f, by - 4f, bx, by)
                birdPathScratch.quadraticTo(bx + 4f, by - 4f, bx + 10f, by - flap)
                drawPath(birdPathScratch, birdCol, style = Stroke(width = 1.9f, cap = StrokeCap.Round))
            }
        }

        // Multi-layered 360° distant misty Alpine mountain ranges surrounding all ends of the valley!
        val isNight = m >= 1120
        val isSunset = m in 970..1119
        val isDawn = m < 450
        val farMtnBase = when {
            isNight -> Color(0xFF202F4D)
            weather == WeatherType.BADAI -> Color(0xFF3F5164)
            weather == WeatherType.HUJAN -> Color(0xFF5D788C)
            state.season == Season.DINGIN -> Color(0xFF8AA8C2)
            isSunset -> Color(0xFF8F6B7A)
            isDawn -> Color(0xFF8D8AA8)
            else -> Color(0xFF6B9BB5)
        }
        val snowCapCol = when {
            isNight -> Color(0xFF647CA3)
            isSunset -> Color(0xFFFFD8BA)
            isDawn -> Color(0xFFFFEBD6)
            weather == WeatherType.BADAI -> Color(0xFF9FB2C2)
            else -> Color(0xFFF6FBFF)
        }
        val mtnStep = if (isLowRam) 20f else 11f

        // Layer 1: Towering Far Snow-Capped Alpine Peaks
        skyPathScratch.reset()
        skyPathScratch.moveTo(-20f, horizonY + 190f)
        run {
            var sx = -20f
            while (sx <= w + 48f) {
                val a = (sx / w) * 2.5f + camera.yawRad * 0.85f
                val ridge = sin(a * 2.7f) * 52f + cos(a * 5.9f + 0.6f) * 26f + sin(a * 11.3f) * 10f
                skyPathScratch.lineTo(sx, horizonY + 14f - ridge.coerceAtLeast(-24f))
                sx += mtnStep
            }
            skyPathScratch.lineTo(w + 48f, horizonY + 200f)
            skyPathScratch.close()
        }
        drawPath(
            skyPathScratch,
            brush = Brush.verticalGradient(
                colors = listOf(snowCapCol, farMtnBase, lerp(farMtnBase, skyHorizon, 0.55f)),
                startY = horizonY - 76f,
                endY = horizonY + 115f
            )
        )

        // Subtle drifting valley mist ribbon hugging mountain foothills
        if (!isLowRam) {
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.Transparent, skyHorizon.copy(alpha = 0.36f), Color.Transparent),
                    startY = horizonY - 12f,
                    endY = horizonY + 86f
                ),
                topLeft = Offset(0f, horizonY - 12f),
                size = Size(w, 98f)
            )
        }

        // Layer 2: Mid-ground Pine-Forested Ridges & Crags
        val midMtnCol = when {
            isNight -> Color(0xFF283C59)
            state.season == Season.DINGIN -> Color(0xFF7D9DB5)
            state.season == Season.GUGUR -> Color(0xFF798C6A)
            weather == WeatherType.BADAI -> Color(0xFF475C6B)
            else -> Color(0xFF56947E)
        }
        skyPathScratch.reset()
        skyPathScratch.moveTo(-20f, horizonY + 195f)
        run {
            var sx = -20f
            while (sx <= w + 48f) {
                val a = (sx / w) * 2.8f + camera.yawRad * 1.15f + 0.9f
                val peak = sin(a * 3.4f) * 34f + cos(a * 7.1f) * 16f + sin(a * 1.7f) * 20f
                skyPathScratch.lineTo(sx, horizonY + 40f - peak)
                sx += mtnStep + 2f
            }
            skyPathScratch.lineTo(w + 48f, horizonY + 210f)
            skyPathScratch.close()
        }
        drawPath(
            skyPathScratch,
            brush = Brush.verticalGradient(
                colors = listOf(midMtnCol, lerp(midMtnCol, skyHorizon, 0.42f)),
                startY = horizonY - 30f,
                endY = horizonY + 145f
            )
        )

        // Second gentle foothill mist veil separating mid ridges from near hills
        if (!isLowRam) {
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.Transparent, skyHorizon.copy(alpha = 0.24f), Color.Transparent),
                    startY = horizonY + 18f,
                    endY = horizonY + 104f
                ),
                topLeft = Offset(0f, horizonY + 18f),
                size = Size(w, 86f)
            )
        }

        // Layer 3: Near Rolling Valley Foothills blending seamlessly into 3D terrain fog
        val nearHillCol = when {
            isNight -> Color(0xFF2E4761)
            state.season == Season.DINGIN -> Color(0xFF9EB9CE)
            state.season == Season.GUGUR -> Color(0xFF8A9A58)
            weather == WeatherType.BADAI -> Color(0xFF516875)
            else -> Color(0xFF5AA16A)
        }
        skyPathScratch.reset()
        skyPathScratch.moveTo(-20f, horizonY + 210f)
        run {
            var sx = -20f
            while (sx <= w + 48f) {
                val a = (sx / w) * 3.2f + camera.yawRad * 1.45f + 2.1f
                val roll = sin(a * 2.9f) * 18f + cos(a * 5.2f) * 9f
                skyPathScratch.lineTo(sx, horizonY + 68f - roll)
                sx += mtnStep + 4f
            }
            skyPathScratch.lineTo(w + 48f, horizonY + 220f)
            skyPathScratch.close()
        }
        drawPath(
            skyPathScratch,
            brush = Brush.verticalGradient(
                colors = listOf(nearHillCol, lerp(nearHillCol, skyHorizon, 0.48f)),
                startY = horizonY + 25f,
                endY = horizonY + 170f
            )
        )

        // Post-rain & dewy morning translucent Rainbow Arch!
        if (weather == WeatherType.CERAH && m in 410..1010 && (state.riverFloodLevel > 0.08f || m in 420..560)) {
            val rbAlpha = if (state.riverFloodLevel > 0.08f) 0.24f else 0.14f
            val rbX = w * 0.5f - camera.yawRad * 240f
            val rbW = w * 0.62f
            val rbH = horizonY * 1.45f
            val rbCols = listOf(
                Color(0xFFFF6B6B), Color(0xFFFFB347), Color(0xFFFFF176),
                Color(0xFF81C784), Color(0xFF64B5F6), Color(0xFFB39DDB)
            )
            rbCols.forEachIndexed { idx, col ->
                val inset = idx * 4.5f
                drawArc(
                    color = col.copy(alpha = rbAlpha),
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = Offset(rbX - rbW * 0.5f + inset, horizonY - rbH * 0.5f + 22f + inset),
                    size = Size((rbW - inset * 2f).coerceAtLeast(20f), (rbH - inset * 2f).coerceAtLeast(20f)),
                    style = Stroke(width = 4.6f)
                )
            }
        }
    }

    /**
     * Smooth triangulated 3D Heightfield Terrain Mesh + Smooth Curved River, Lakes & Footpaths!
     */
    fun addTerrainMesh3D(scene: Scene3DCollector, state: GameWorldUiState) {
        val cam = scene.camera
        val weather = state.weather
        val season = state.season
        val isRaining = weather == WeatherType.HUJAN || weather == WeatherType.BADAI

        val grassBase = when (season) {
            Season.SEMI -> Color(0xFF6BB54E)
            Season.PANAS -> Color(0xFF5CA643)
            Season.GUGUR -> Color(0xFFA89E4A)
            Season.HUJAN -> Color(0xFF4E8C49)
            Season.DINGIN -> Color(0xFFDCEBF5)
        }
        val grassWet = if (isRaining && season != Season.DINGIN) lerp(grassBase, Color(0xFF396B3F), 0.25f) else grassBase
        val riverBedColor = Color(0xFF6E604B)
        val rockCliffColor = if (season == Season.DINGIN) Color(0xFF9EB2C2) else Color(0xFF7D857E)

        val step = when (scene.quality) {
            GraphicsQuality.LOW_RAM -> 82f
            GraphicsQuality.BALANCED -> 70f
            GraphicsQuality.HIGH -> 58f
        }
        val range = when (scene.quality) {
            GraphicsQuality.LOW_RAM -> 1120f
            GraphicsQuality.BALANCED -> 1280f
            GraphicsQuality.HIGH -> 1440f
        }
        val minX = (((cam.target.x - range) / step).toInt() * step).coerceAtLeast(-280f)
        val maxX = (((cam.target.x + range) / step).toInt() * step).coerceAtMost(WorldConfig.WORLD_W + 280f)
        val minZ = (((cam.target.z - range) / step).toInt() * step).coerceAtLeast(-240f)
        val maxZ = (((cam.target.z + range) / step).toInt() * step).coerceAtMost(WorldConfig.WORLD_H + 280f)

        val flood = state.riverFloodLevel.coerceIn(0f, 1f)
        val cols = (((maxX - minX) / step).toInt() + 2).coerceAtLeast(2)
        if (heightRowPrev.size < cols) {
            heightRowPrev = FloatArray(cols)
            heightRowCur = FloatArray(cols)
        }
        for (c in 0 until cols) {
            heightRowPrev[c] = ValleyHeightfield.heightAt(minX + c * step, minZ, weather, flood)
        }

        // Seamless distant valley meadow apron so zero sky-colored squares or edge gaps ever show underneath
        val apronCol = lerp(grassWet, scene.fogColor, 0.35f)
        val ax0 = cam.target.x - range * 1.9f
        val ax1 = cam.target.x + range * 1.9f
        val az0 = cam.target.z - range * 1.9f
        val az1 = cam.target.z + range * 1.9f
        scene.addQuad(
            Vec3(ax0, -34f, az1),
            Vec3(ax1, -34f, az1),
            Vec3(ax1, -34f, az0),
            Vec3(ax0, -34f, az0),
            color = apronCol,
            strokeColor = null,
            doubleSided = true,
            unlit = true,
            depthBias = 420f
        )

        var gz = minZ
        while (gz < maxZ) {
            val z1 = gz + step
            for (c in 0 until cols) {
                heightRowCur[c] = ValleyHeightfield.heightAt(minX + c * step, z1, weather, flood)
            }
            for (c in 0 until cols - 1) {
                val x0 = minX + c * step
                val x1 = x0 + step
                val mx = (x0 + x1) * 0.5f
                val mz = (gz + z1) * 0.5f
                val tdx = mx - cam.target.x
                val tdz = mz - cam.target.z
                // Always render tiles close to camera/player; generously margin outer tiles to eliminate unrendered squares!
                val alwaysNear = (tdx * tdx + tdz * tdz) <= 460f * 460f
                if (!alwaysNear && !cam.isVisibleXZ(mx, mz, range * 1.18f, step * 2.8f)) continue

                val h00 = heightRowPrev[c]
                val h10 = heightRowPrev[c + 1]
                val h11 = heightRowCur[c + 1]
                val h01 = heightRowCur[c]

                val cA = sampleSmoothGroundColor(
                    (x0 + x1 + x1) / 3f, (gz + z1 + z1) / 3f,
                    (h01 + h11 + h10) / 3f, season, grassWet, riverBedColor, rockCliffColor
                )
                val cB = sampleSmoothGroundColor(
                    (x0 + x0 + x1) / 3f, (gz + z1 + gz) / 3f,
                    (h01 + h10 + h00) / 3f, season, grassWet, riverBedColor, rockCliffColor
                )

                val v00 = Vec3(x0, h00, gz)
                val v10 = Vec3(x1, h10, gz)
                val v11 = Vec3(x1, h11, z1)
                val v01 = Vec3(x0, h01, z1)

                scene.addTri(v01, v11, v10, color = cA, strokeColor = null, doubleSided = true, depthBias = 132f)
                scene.addTri(v01, v10, v00, color = cB, strokeColor = null, doubleSided = true, depthBias = 132f)
            }
            val tmp = heightRowPrev
            heightRowPrev = heightRowCur
            heightRowCur = tmp
            gz = z1
        }

        // Smooth continuous Catmull-Rom spline roads, landscaped Bundaran plaza & organic mud wallow
        addSmoothPathsAndPlaza3D(scene, state)

        // Smooth curved spline River, South Pond, Eastern Mountain Lake + flowing highlights!
        addSmoothRiverAndLakes3D(scene, state)
        addWaterDetails3D(scene, state)
    }

    private fun sampleSmoothGroundColor(
        wx: Float,
        wz: Float,
        h: Float,
        season: Season,
        grassBase: Color,
        riverBedColor: Color,
        rockCliffColor: Color
    ): Color {
        // 1. Sunken river & pond beds blend smoothly through damp sand/pebble banks into riverbed
        if (h < 1.5f) {
            if (h < -5f) {
                val t = ((-5f - h) / 13f).coerceIn(0f, 1f)
                return lerp(Color(0xFFA8997A), riverBedColor, t)
            }
            val bankT = ((1.5f - h) / 6.5f).coerceIn(0f, 1f)
            return lerp(grassBase, Color(0xFFB4A582), bankT * 0.72f)
        }

        // 2. Soft harmonic valley meadow variation (cohesive, calm, never blotchy!)
        val n1 = sin(wx * 0.0026f + wz * 0.0012f) * 0.5f + 0.5f
        val n2 = cos(wz * 0.0031f - wx * 0.0014f) * 0.5f + 0.5f
        val blend = (n1 * 0.58f + n2 * 0.42f).coerceIn(0f, 1f)
        var col = if (season == Season.DINGIN) {
            lerp(Color(0xFFCEE0EE), Color(0xFFF3F9FF), blend)
        } else {
            lerp(lerp(grassBase, Color(0xFF47853C), 0.12f), lerp(grassBase, Color(0xFF96DB69), 0.16f), blend)
        }

        // Warm groomed lawn halo around the Farmhouse & Village Plaza
        val dPlaza = hypot(wx - WorldConfig.villageFountainPos.first, wz - WorldConfig.villageFountainPos.second)
        if (dPlaza < 420f && season != Season.DINGIN) {
            val pt = (1f - (dPlaza / 420f)).coerceIn(0f, 1f)
            col = lerp(col, Color(0xFF6BBF52), pt * 0.35f)
        }

        // 3. Mountain slopes blend grass -> granite cliff rock -> snow-capped alpine summit!
        if (h > 62f) {
            val rockT = ((h - 62f) / 118f).coerceIn(0f, 1f)
            col = lerp(col, rockCliffColor, rockT * 0.86f)
        }
        if (h > 192f) {
            val snowT = ((h - 192f) / 92f).coerceIn(0f, 1f)
            col = lerp(col, Color(0xFFF4FAFF), snowT)
        }
        return col
    }

    private fun sampleCatmullRomCurve(
        controlPts: List<Pair<Float, Float>>,
        samplesPerSeg: Int = 8
    ): List<Pair<Float, Float>> {
        if (controlPts.size < 2) return controlPts
        val out = ArrayList<Pair<Float, Float>>(controlPts.size * samplesPerSeg)
        for (i in 0 until controlPts.size - 1) {
            val p0 = controlPts[(i - 1).coerceAtLeast(0)]
            val p1 = controlPts[i]
            val p2 = controlPts[i + 1]
            val p3 = controlPts[(i + 2).coerceAtMost(controlPts.size - 1)]
            val steps = if (i == controlPts.size - 2) samplesPerSeg else samplesPerSeg - 1
            for (s in 0..steps) {
                val t = s.toFloat() / samplesPerSeg
                val t2 = t * t
                val t3 = t2 * t
                val x = 0.5f * ((2f * p1.first) +
                    (-p0.first + p2.first) * t +
                    (2f * p0.first - 5f * p1.first + 4f * p2.first - p3.first) * t2 +
                    (-p0.first + 3f * p1.first - 3f * p2.first + p3.first) * t3)
                val z = 0.5f * ((2f * p1.second) +
                    (-p0.second + p2.second) * t +
                    (2f * p0.second - 5f * p1.second + 4f * p2.second - p3.second) * t2 +
                    (-p0.second + 3f * p1.second - 3f * p2.second + p3.second) * t3)
                out.add(x to z)
            }
        }
        return out
    }

    private fun addSmoothPathsAndPlaza3D(scene: Scene3DCollector, state: GameWorldUiState) {
        val cam = scene.camera
        val weather = state.weather
        val season = state.season
        val isRaining = weather == WeatherType.HUJAN || weather == WeatherType.BADAI

        val pathCol = when {
            season == Season.DINGIN -> Color(0xFFD2DFE8)
            isRaining -> Color(0xFFB59467)
            else -> Color(0xFFE3C796)
        }
        val shoulderCol = when {
            season == Season.DINGIN -> Color(0xFFB5C7D6)
            isRaining -> Color(0xFF7D6342)
            else -> Color(0xFFAD8C5C)
        }
        val paverCol = when {
            season == Season.DINGIN -> Color(0xFFE3ECF2)
            isRaining -> Color(0xFF9C9386)
            else -> Color(0xFFD4C9B6)
        }

        val (plazaX, plazaZ) = WorldConfig.villageFountainPos
        val plazaJoinR = 254f

        val nbCx = WorldConfig.riverCenterX(1208f)
        val sbCx = WorldConfig.riverCenterX(2355f)

        // Smooth continuous Catmull-Rom road ribbons terminating cleanly at ALL building doors, bridges & Bundaran perimeter!
        val roadSplines: List<Pair<Float, List<Pair<Float, Float>>>> = listOf(
            // Homestead door -> South to Farm Terrace & East to Main Avenue
            36f to listOf(440f to 748f, 440f to 815f, 680f to 830f, 1020f to 855f, 1275f to 995f, 1345f to 1195f),
            // Red Barn Door & Chicken Coop Door -> Clean horizontal pasture spur down to Main Avenue
            28f to listOf(1555f to 760f, 1555f to 845f, 1730f to 855f, 1905f to 830f, 1905f to 755f),
            28f to listOf(1555f to 845f, 1555f to 1020f, 1565f to 1200f),
            // West Bridge Approach (Homestead/Pasture -> North Bridge West End)
            40f to listOf(1345f to 1195f, 1780f to 1205f, (nbCx - 390f) to 1208f, (nbCx - 168f) to 1208f),
            // Bridge East -> West Rim of Bundaran (stops cleanly at plaza perimeter!)
            40f to listOf((nbCx + 168f) to 1208f, 3040f to 1228f, (plazaX - plazaJoinR) to plazaZ),
            // East Rim of Bundaran -> East Gazebo -> Mountain Lake Shore
            38f to listOf((plazaX + plazaJoinR) to plazaZ, 3980f to 1245f, 4460f to 1235f, 4920f to 1295f, 5260f to 1405f, 5480f to 1455f),
            // Mountain Switchback Trail from Waterfall Lake up to Summit Shrine!
            32f to listOf(5580f to 1295f, 5770f to 1085f, 6020f to 875f, 6245f to 715f),
            // Village North Promenade connecting BOTH Pak Bima & Ibu Sari Doors to Bundaran North Rim!
            32f to listOf(3315f to 982f, 3315f to 1018f, plazaX to 1018f, 3735f to 1018f, 3735f to 982f),
            36f to listOf(plazaX to 1018f, plazaX to (plazaZ - plazaJoinR)),
            // Village South Spur (South Rim of Bundaran -> Pak Darma Door -> South Scenic Road)
            38f to listOf(plazaX to (plazaZ + plazaJoinR), 3525f to 1665f, 3555f to 1835f, 3545f to 2120f, 3480f to 2355f),
            30f to listOf(3555f to 1835f, 3695f to 1825f, 3760f to 1795f, 3760f to 1756f),
            // South Scenic Road East (South Bridge East -> South Road -> South Shrine)
            38f to listOf((sbCx + 168f) to 2355f, 3180f to 2355f, 3480f to 2355f, 3880f to 2365f, 4225f to 2378f),
            // South Scenic Road West (South Lily Pond -> South Bridge West)
            36f to listOf(1300f to 2360f, 1780f to 2355f, (sbCx - 390f) to 2355f, (sbCx - 168f) to 2355f),
            // Northern Hilltop Mine & Alpine Overlook Trail
            32f to listOf(1735f to 755f, 1965f to 580f, 2080f to 495f, 2320f to 360f, 2635f to 215f)
        )

        val roadRange = when (scene.quality) {
            GraphicsQuality.LOW_RAM -> 1080f
            GraphicsQuality.BALANCED -> 1320f
            GraphicsQuality.HIGH -> 1520f
        }
        val samplesPerSeg = when (scene.quality) {
            GraphicsQuality.LOW_RAM -> 4
            GraphicsQuality.BALANCED -> 5
            GraphicsQuality.HIGH -> 6
        }

        for ((roadHw, ctrl) in roadSplines) {
            val pts = sampleCatmullRomCurve(ctrl, samplesPerSeg = samplesPerSeg)
            if (pts.size < 2) continue

            // Skip spline completely if none of its points are within visible camera range
            var anyNear = false
            for (pt in pts) {
                if (cam.isVisibleXZ(pt.first, pt.second, roadRange, 160f)) {
                    anyNear = true
                    break
                }
            }
            if (!anyNear) continue

            // Compute shared smooth cross-section edge vertices along the spline -> ZERO gaps or corner spikes!
            val leftMain = ArrayList<Vec3>(pts.size)
            val rightMain = ArrayList<Vec3>(pts.size)
            val leftShoulder = ArrayList<Vec3>(pts.size)
            val rightShoulder = ArrayList<Vec3>(pts.size)
            val shoulderHw = roadHw + 10f

            for (i in pts.indices) {
                val prev = pts[(i - 1).coerceAtLeast(0)]
                val next = pts[(i + 1).coerceAtMost(pts.size - 1)]
                val tx = next.first - prev.first
                val tz = next.second - prev.second
                val len = hypot(tx, tz).coerceAtLeast(1f)
                val nx = -tz / len
                val nz = tx / len
                val (cx, cz) = pts[i]

                val yL = ValleyHeightfield.heightAt(cx + nx * roadHw, cz + nz * roadHw, weather, state.riverFloodLevel) + 2.3f
                val yR = ValleyHeightfield.heightAt(cx - nx * roadHw, cz - nz * roadHw, weather, state.riverFloodLevel) + 2.3f
                val ysL = ValleyHeightfield.heightAt(cx + nx * shoulderHw, cz + nz * shoulderHw, weather, state.riverFloodLevel) + 1.4f
                val ysR = ValleyHeightfield.heightAt(cx - nx * shoulderHw, cz - nz * shoulderHw, weather, state.riverFloodLevel) + 1.4f

                leftMain.add(Vec3(cx + nx * roadHw, yL, cz + nz * roadHw))
                rightMain.add(Vec3(cx - nx * roadHw, yR, cz - nz * roadHw))
                leftShoulder.add(Vec3(cx + nx * shoulderHw, ysL, cz + nz * shoulderHw))
                rightShoulder.add(Vec3(cx - nx * shoulderHw, ysR, cz - nz * shoulderHw))
            }

            // Rounded end-caps on road endpoints
            for (endIdx in listOf(0, pts.lastIndex)) {
                val (ex, ez) = pts[endIdx]
                if (cam.isVisibleXZ(ex, ez, roadRange, 80f) && !WorldConfig.isOnBridge(ex, ez)) {
                    val ey = ValleyHeightfield.heightAt(ex, ez, weather, state.riverFloodLevel)
                    scene.addDisk3D(ex, ey + 1.4f, ez, shoulderHw, shoulderHw, scene.lodSegs(12), shoulderCol, depthBias = 114f)
                    scene.addDisk3D(ex, ey + 2.3f, ez, roadHw, roadHw, scene.lodSegs(12), pathCol, depthBias = 109f)
                }
            }

            for (i in 0 until pts.size - 1) {
                val mx = (pts[i].first + pts[i + 1].first) * 0.5f
                val mz = (pts[i].second + pts[i + 1].second) * 0.5f
                if (!cam.isVisibleXZ(mx, mz, roadRange, 120f)) continue
                if (WorldConfig.isOnBridge(pts[i].first, pts[i].second) && WorldConfig.isOnBridge(pts[i + 1].first, pts[i + 1].second)) continue

                // Outer soft gravel shoulder
                scene.addQuad(
                    leftShoulder[i], rightShoulder[i], rightShoulder[i + 1], leftShoulder[i + 1],
                    color = shoulderCol, strokeColor = null, doubleSided = true, depthBias = 114f
                )
                // Clean main compacted sandy-earth road surface (zero cross-seams!)
                scene.addQuad(
                    leftMain[i], rightMain[i], rightMain[i + 1], leftMain[i + 1],
                    color = pathCol, strokeColor = null, doubleSided = true, depthBias = 109f
                )

                // Neat alternating stepping stones tucked cleanly down the center of the road
                if (i % 2 == 0 && cam.isVisibleXZ(mx, mz, if (scene.isLowRam) 520f else 780f, 30f)) {
                    val side = if ((i / 2) % 2 == 0) 0.28f else -0.28f
                    val sx = mx + (leftMain[i].x - rightMain[i].x) * 0.25f * side
                    val sz = mz + (leftMain[i].z - rightMain[i].z) * 0.25f * side
                    val sy = ValleyHeightfield.heightAt(sx, sz, weather, state.riverFloodLevel) + 2.8f
                    scene.addDisk3D(sx, sy, sz, 11f, 8.5f, scene.lodSegs(8), paverCol, depthBias = 104f)
                }
            }
        }

        // Grand Landscaped Cobblestone Bundaran / Town Plaza around Village Fountain!
        if (cam.isVisibleXZ(plazaX, plazaZ, roadRange + 160f, 300f)) {
            val fy = ValleyHeightfield.heightAt(plazaX, plazaZ, weather)
            val stoneA = if (season == Season.DINGIN) Color(0xFFE1EAF2) else Color(0xFFE5DCC9)
            val stoneB = if (season == Season.DINGIN) Color(0xFFCDE0EE) else Color(0xFFD2C6AE)
            val curbCol = if (season == Season.DINGIN) Color(0xFF9FB1C0) else Color(0xFF9E9484)
            val curbTop = if (season == Season.DINGIN) Color(0xFFC2D2DF) else Color(0xFFBEB3A2)

            // 1. Cut-stone outer curb ring wall framing the Bundaran cleanly against the grass!
            val outerSegs = when (scene.quality) {
                GraphicsQuality.LOW_RAM -> 20
                GraphicsQuality.BALANCED -> 24
                GraphicsQuality.HIGH -> 32
            }
            for (i in 0 until outerSegs) {
                val a0 = (i.toFloat() / outerSegs) * (2f * PI.toFloat())
                val a1 = ((i + 1).toFloat() / outerSegs) * (2f * PI.toFloat())
                val ca0 = cos(a0); val sa0 = sin(a0)
                val ca1 = cos(a1); val sa1 = sin(a1)

                // Alternating hand-laid radial cobblestone paver wedges
                val wedgeCol = if (i % 2 == 0) stoneA else stoneB
                val pIn0 = Vec3(plazaX + ca0 * 60f, fy + 2.6f, plazaZ + sa0 * 60f)
                val pIn1 = Vec3(plazaX + ca1 * 60f, fy + 2.6f, plazaZ + sa1 * 60f)
                val pOut1 = Vec3(plazaX + ca1 * 256f, fy + 2.6f, plazaZ + sa1 * 256f)
                val pOut0 = Vec3(plazaX + ca0 * 256f, fy + 2.6f, plazaZ + sa0 * 256f)
                scene.addQuad(pIn0, pOut0, pOut1, pIn1, wedgeCol, strokeColor = if (scene.isLowRam) null else Color(0x18685E4F), doubleSided = true, depthBias = 104f)

                // Raised perimeter stone curb (flush openings at the 4 road avenues!)
                val midDeg = ((i + 0.5f) / outerSegs) * 360f
                val isCardinalRoadEntry = (midDeg < 14f || midDeg > 346f) ||
                    (midDeg in 76f..104f) || (midDeg in 166f..194f) || (midDeg in 256f..284f)
                if (!isCardinalRoadEntry) {
                    val cIn0 = Vec3(plazaX + ca0 * 255f, fy + 5.8f, plazaZ + sa0 * 255f)
                    val cIn1 = Vec3(plazaX + ca1 * 255f, fy + 5.8f, plazaZ + sa1 * 255f)
                    val cOut1 = Vec3(plazaX + ca1 * 272f, fy + 5.8f, plazaZ + sa1 * 272f)
                    val cOut0 = Vec3(plazaX + ca0 * 272f, fy + 5.8f, plazaZ + sa0 * 272f)
                    scene.addQuad(cIn0, cOut0, cOut1, cIn1, curbTop, strokeColor = null, doubleSided = true, depthBias = 96f)
                    val cBase0 = Vec3(plazaX + ca0 * 272f, fy + 0.5f, plazaZ + sa0 * 272f)
                    val cBase1 = Vec3(plazaX + ca1 * 272f, fy + 0.5f, plazaZ + sa1 * 272f)
                    scene.addQuad(cBase0, cBase1, cOut1, cOut0, curbCol, strokeColor = null, doubleSided = true, depthBias = 95f)
                }
            }

            // 2. Inner mosaic cobblestone belt encircling the fountain walkway
            scene.addRing3D(plazaX, fy + 3.0f, plazaZ, 126f, 142f, outerSegs, curbTop, unlit = false, depthBias = 98f)
            scene.addRing3D(plazaX, fy + 3.1f, plazaZ, 64f, 84f, scene.lodSegs(24), curbCol, unlit = false, depthBias = 97f)

            // 3. 4 Diagonal Landscaped Flower Planters + Cozy Village Benches around the Bundaran!
            for (qIdx in 0 until 4) {
                val ang = (45f + qIdx * 90f) * PI.toFloat() / 180f
                val bx = plazaX + cos(ang) * 196f
                val bz = plazaZ + sin(ang) * 196f

                // Stone circular garden planter with bush dome & colorful blossoms
                scene.addCylinder(bx, fy + 2f, bz, 30f, 32f, 10f, scene.lodSegs(12), curbCol, Color(0xFF4F3824))
                val bushBase = if (season == Season.DINGIN) Color(0xFF9FBAC9) else Color(0xFF337836)
                val bushTop = if (season == Season.DINGIN) Color(0xFFE6F3FA) else Color(0xFF66BF58)
                scene.addSmoothDome3D(bx, fy + 11f, bz, 25f, 18f, 25f, 3, scene.lodSegs(10), bushBase, bushTop)
                if (season != Season.DINGIN) {
                    val flCol = if (qIdx % 2 == 0) Color(0xFFFF7AA2) else Color(0xFFFFD54F)
                    scene.addSmoothDome3D(bx - 9f, fy + 22f, bz + 6f, 5f, 5f, 5f, 2, 6, flCol, Color.White)
                    scene.addSmoothDome3D(bx + 9f, fy + 24f, bz - 5f, 5f, 5f, 5f, 2, 6, flCol, Color.White)
                }

                // Cozy wooden plaza bench facing the fountain
                val benchX = plazaX + cos(ang) * 116f
                val benchZ = plazaZ + sin(ang) * 116f
                scene.addCylinder(benchX, fy + 2f, benchZ, 18f, 18f, 8f, 8, Color(0xFF7D4B28), Color(0xFFB57C4A))
            }
        }

        // Soft organic oval mud pen inside pig pasture (zero rectangular corners!)
        val mudCx = WorldConfig.pigPenRect.center.x
        val mudCz = WorldConfig.pigPenRect.center.y
        if (cam.isVisibleXZ(mudCx, mudCz, roadRange, 180f)) {
            val my = ValleyHeightfield.heightAt(mudCx, mudCz, weather) + 1.2f
            val mudCol = if (isRaining) Color(0xFF5A3D26) else Color(0xFF7B573A)
            scene.addDisk3D(mudCx, my, mudCz, WorldConfig.pigPenRect.width * 0.45f, WorldConfig.pigPenRect.height * 0.43f, scene.lodSegs(20), mudCol, depthBias = 110f)
        }
    }

    /**
     * Smooth winding spline River Ribbon strictly contained inside the river canyon,
     * with curved bank normals, shallow-to-deep channel color grading, spring headwater & lakes!
     */
    private fun addSmoothRiverAndLakes3D(scene: Scene3DCollector, state: GameWorldUiState) {
        val cam = scene.camera
        val weather = state.weather
        val t = state.worldTime
        val flood = state.riverFloodLevel.coerceIn(0f, 1f)

        // Water level rises smoothly inside the canyon (-7.5f dry -> -1.5f storm flood, always below +4.5f bank rim!)
        val baseWaterY = -7.5f + flood * 6.0f
        val baseWaterCol = when (weather) {
            WeatherType.CERAH -> Color(0xD835B2DB)
            WeatherType.BERAWAN -> Color(0xD83A9EC4)
            WeatherType.BERANGIN -> Color(0xD82EA6D0)
            WeatherType.HUJAN -> Color(0xD8277EA1)
            WeatherType.BADAI -> Color(0xD81D5670)
        }
        val foamRimCol = lerp(baseWaterCol, Color(0xDDDCF8FF), 0.45f)
        val bankWaterCol = lerp(baseWaterCol, Color(0xCC7BE0FA), 0.28f)
        val midWaterCol = lerp(baseWaterCol, Color(0xDD2798C2), 0.18f)
        val deepWaterCol = lerp(baseWaterCol, Color(0xE6145C84), 0.34f)

        // 1. Winding Meander River Ribbon (adaptive cross-sections + frustum culling!)
        val segZ = when (scene.quality) {
            GraphicsQuality.LOW_RAM -> 48f
            GraphicsQuality.BALANCED -> 36f
            GraphicsQuality.HIGH -> 28f
        }
        val riverRange = when (scene.quality) {
            GraphicsQuality.LOW_RAM -> 980f
            GraphicsQuality.BALANCED -> 1140f
            GraphicsQuality.HIGH -> 1280f
        }
        val springZ = WorldConfig.VALLEY_TOP_Y - 52f
        val zMin = (((cam.target.z - riverRange) / segZ).toInt() * segZ).coerceAtLeast(springZ)
        val zMax = (cam.target.z + riverRange).coerceAtMost(WorldConfig.WORLD_H + 80f)

        fun riverCrossSection(z: Float): Array<Vec3> {
            val cx = WorldConfig.riverCenterX(z)
            val tx = WorldConfig.riverCenterX(z + 18f) - WorldConfig.riverCenterX(z - 18f)
            val tz = 36f
            val len = hypot(tx, tz).coerceAtLeast(1f)
            // Normal pointing across river bank (+X direction roughly)
            val nx = tz / len
            val nz = -tx / len
            val hw = WorldConfig.riverHalfWidth(z, weather, flood) + 12f
            val thalwegShift = sin(z * 0.0038f) * hw * 0.16f
            val wy = baseWaterY + sin(t * 2.9f + z * 0.024f) * 1.15f + cos(t * 1.8f + z * 0.041f) * 0.45f
            return arrayOf(
                Vec3(cx - nx * hw, wy, z - nz * hw),
                Vec3(cx - nx * hw * 0.72f, wy + 0.1f, z - nz * hw * 0.72f),
                Vec3(cx + nx * (-hw * 0.28f + thalwegShift), wy + 0.25f, z + nz * (-hw * 0.28f + thalwegShift)),
                Vec3(cx + nx * (hw * 0.28f + thalwegShift), wy + 0.25f, z + nz * (hw * 0.28f + thalwegShift)),
                Vec3(cx + nx * hw * 0.72f, wy + 0.1f, z + nz * hw * 0.72f),
                Vec3(cx + nx * hw, wy, z + nz * hw)
            )
        }

        // Northern mountain spring headwater pool + framing mossy spring boulders
        if (cam.isVisibleXZ(WorldConfig.riverCenterX(springZ), springZ, riverRange + 140f, 120f)) {
            val sx = WorldConfig.riverCenterX(springZ)
            scene.addDisk3D(sx, baseWaterY + 0.4f, springZ + 10f, 52f, 38f, scene.lodSegs(16), bankWaterCol, depthBias = 94f)
            scene.addSmoothDome3D(sx - 44f, -4f, springZ - 8f, 30f, 24f, 26f, 3, scene.lodSegs(8), Color(0xFF5E6D61), Color(0xFF7D9C66))
            scene.addSmoothDome3D(sx + 42f, -4f, springZ - 4f, 32f, 26f, 28f, 3, scene.lodSegs(8), Color(0xFF5E6D61), Color(0xFF8AA870))
        }

        val waterSpec = if (weather == WeatherType.CERAH) 0.72f else if (weather == WeatherType.BERAWAN) 0.35f else 0.18f

        var prevRing: Array<Vec3>? = null
        var rz = zMin
        while (rz <= zMax) {
            val cx = WorldConfig.riverCenterX(rz)
            if (cam.isVisibleXZ(cx, rz, riverRange + 80f, 160f)) {
                val curRing = riverCrossSection(rz)
                val pRing = prevRing
                if (pRing != null) {
                    scene.addQuad(pRing[0], pRing[1], curRing[1], curRing[0], foamRimCol, strokeColor = null, doubleSided = true, depthBias = 94f, specular = waterSpec * 0.55f)
                    scene.addQuad(pRing[1], pRing[2], curRing[2], curRing[1], bankWaterCol, strokeColor = null, doubleSided = true, depthBias = 94f, specular = waterSpec * 0.85f)
                    scene.addQuad(pRing[2], pRing[3], curRing[3], curRing[2], deepWaterCol, strokeColor = null, doubleSided = true, depthBias = 94f, specular = waterSpec)
                    scene.addQuad(pRing[3], pRing[4], curRing[4], curRing[3], midWaterCol, strokeColor = null, doubleSided = true, depthBias = 94f, specular = waterSpec * 0.9f)
                    scene.addQuad(pRing[4], pRing[5], curRing[5], curRing[4], foamRimCol, strokeColor = null, doubleSided = true, depthBias = 94f, specular = waterSpec * 0.55f)
                }
                prevRing = curRing
            } else {
                prevRing = null
            }
            rz += segZ
        }

        // 2. Smooth Elliptical South Lily Pond
        val (px, pz) = WorldConfig.pondCenter
        if (cam.isVisibleXZ(px, pz, riverRange + 200f, 220f)) {
            val rx = WorldConfig.POND_RX + 16f + flood * 12f
            val rzP = WorldConfig.POND_RY + 14f + flood * 9f
            scene.addDisk3D(px, baseWaterY + 0.5f, pz, rx, rzP, scene.lodSegs(28), bankWaterCol, depthBias = 94f, specular = waterSpec * 0.8f)
            scene.addDisk3D(px, baseWaterY + 0.8f, pz, rx * 0.68f, rzP * 0.68f, scene.lodSegs(24), deepWaterCol, depthBias = 92f, specular = waterSpec)
        }

        // 3. Smooth Alpine Mountain Crystal Spring Lake!
        val (mx, mz) = WorldConfig.mountainLakeCenter
        if (cam.isVisibleXZ(mx, mz, riverRange + 300f, 240f)) {
            val lakeY = 123.5f + sin(t * 2.5f) * 0.7f
            scene.addDisk3D(mx, lakeY, mz, WorldConfig.MOUNTAIN_LAKE_RX + 14f, WorldConfig.MOUNTAIN_LAKE_RY + 12f, scene.lodSegs(28), Color(0xD85AD2F0), depthBias = 94f, specular = waterSpec * 0.9f)
            scene.addDisk3D(mx, lakeY + 0.3f, mz, WorldConfig.MOUNTAIN_LAKE_RX * 0.65f, WorldConfig.MOUNTAIN_LAKE_RY * 0.65f, scene.lodSegs(24), Color(0xE0268FBF), depthBias = 92f, specular = waterSpec * 1.15f)
        }
    }

    private fun addWaterDetails3D(scene: Scene3DCollector, state: GameWorldUiState) {
        val cam = scene.camera
        val t = state.worldTime
        val weather = state.weather
        val flood = state.riverFloodLevel.coerceIn(0f, 1f)
        val waterSurfY = -6.0f + flood * 6.0f

        val flowStep = when (scene.quality) {
            GraphicsQuality.LOW_RAM -> 122f
            GraphicsQuality.BALANCED -> 90f
            GraphicsQuality.HIGH -> 72f
        }
        val detailRange = if (scene.isLowRam) 780f else 1020f
        val flowSpeed = (96f + flood * 58f) * weather.riverSpeed
        val flowShift = (t * flowSpeed) % flowStep
        val zMin = (cam.target.z - detailRange).coerceAtLeast(WorldConfig.VALLEY_TOP_Y - 30f)
        val zMax = (cam.target.z + detailRange).coerceAtMost(WorldConfig.WORLD_H - 20f)
        var rz = ((zMin / flowStep).toInt() * flowStep) + flowShift
        val lanes = if (scene.isLowRam) listOf(-0.22f, 0.24f) else listOf(-0.44f, -0.10f, 0.28f)

        while (rz < zMax) {
            val rcx = WorldConfig.riverCenterX(rz)
            if (cam.isVisibleXZ(rcx, rz, detailRange + 60f, 110f)) {
                val rcxNext = WorldConfig.riverCenterX(rz + 34f)
                val rcxFar = WorldConfig.riverCenterX(rz + 66f)
                val hw = WorldConfig.riverHalfWidth(rz, weather, flood)
                val hwNext = WorldConfig.riverHalfWidth(rz + 34f, weather, flood)

                // 1. Multi-lane curved downstream current ribbons & sparkling wave crests!
                for (lane in lanes) {
                    val waveSwing = sin(rz * 0.015f + lane * 4f + t * 1.4f) * 6f
                    val p0 = cam.project(rcx + hw * lane + waveSwing, waterSurfY + 0.5f, rz)
                    val p1 = cam.project(rcxNext + hwNext * lane + waveSwing * 0.7f, waterSurfY + 0.5f, rz + 34f)
                    val p2 = cam.project(rcxFar + hwNext * lane - waveSwing * 0.5f, waterSurfY + 0.5f, rz + 66f)
                    if (p0 != null && p1 != null && p2 != null) {
                        val ribbonAlpha = if (weather == WeatherType.BADAI) 0.56f else 0.38f
                        val col = if (lane < 0f) Color(0xFFD6F7FF).copy(alpha = ribbonAlpha) else Color.White.copy(alpha = ribbonAlpha * 0.85f)
                        scene.addCustom((p0.depth + p2.depth) * 0.5f + 70f) {
                            waterRibbonScratch.reset()
                            waterRibbonScratch.moveTo(p0.sx, p0.sy)
                            waterRibbonScratch.quadraticTo(p1.sx, p1.sy, p2.sx, p2.sy)
                            drawPath(
                                path = waterRibbonScratch,
                                color = col,
                                style = Stroke(
                                    width = ((2.8f + flood * 1.6f) * p0.perspScale).coerceIn(1.2f, 6.2f),
                                    cap = StrokeCap.Round
                                )
                            )
                            if (weather == WeatherType.CERAH && (lane == -0.10f || lane == -0.22f)) {
                                val sparkle = 0.3f + 0.7f * abs(sin(t * 5.2f + rz * 0.03f))
                                val cr = (4.2f * p1.perspScale).coerceIn(1.5f, 7.2f)
                                drawCircle(Color(0xCCFFFBD4).copy(alpha = sparkle * 0.82f), cr, Offset(p1.sx, p1.sy))
                                if (!scene.isLowRam && sparkle > 0.72f) {
                                    drawLine(Color.White.copy(alpha = sparkle * 0.75f), Offset(p1.sx - cr * 1.4f, p1.sy), Offset(p1.sx + cr * 1.4f, p1.sy), strokeWidth = 1.4f)
                                    drawLine(Color.White.copy(alpha = sparkle * 0.75f), Offset(p1.sx, p1.sy - cr * 1.4f), Offset(p1.sx, p1.sy + cr * 1.4f), strokeWidth = 1.4f)
                                }
                            }
                        }
                    }
                }
                // Translucent dancing water caustic oval in river channel (skip on LOW_RAM)
                if (!scene.isLowRam) {
                    val caustP = cam.project(rcx + sin(t * 1.1f + rz * 0.02f) * hw * 0.3f, waterSurfY + 0.6f, rz + 18f)
                    if (caustP != null) {
                        val cr = (16f + sin(t * 3.1f + rz) * 4f) * caustP.perspScale
                        scene.addCustom(caustP.depth + 71f) {
                            drawOval(Color(0x28D4F8FF), Offset(caustP.sx - cr, caustP.sy - cr * 0.45f), Size(cr * 2f, cr * 0.9f), style = Stroke(width = 1.6f))
                        }
                    }
                }

                // 2. Organic animated bank-hugging shoreline edge foam & riffles!
                for (side in listOf(-1f, 1f)) {
                    val f0 = cam.project(rcx + side * (hw - 3f), waterSurfY + 0.8f, rz)
                    val f1 = cam.project(rcxNext + side * (hwNext - 2f), waterSurfY + 0.8f, rz + 40f)
                    if (f0 != null && f1 != null) {
                        val foamAlpha = (0.28f + flood * 0.48f).coerceIn(0.22f, 0.78f)
                        scene.addCustom((f0.depth + f1.depth) * 0.5f + 68f) {
                            drawLine(
                                color = Color(0xDDF0FAFF).copy(alpha = foamAlpha),
                                start = Offset(f0.sx, f0.sy),
                                end = Offset(f1.sx, f1.sy),
                                strokeWidth = ((2.2f + flood * 1.8f) * f0.perspScale).coerceIn(1.0f, 5.2f),
                                cap = StrokeCap.Round
                            )
                        }
                    }
                }

                // 3. Downstream whitewater wakes behind arched bridge pilings!
                val nearNorthBridge = rz in (WorldConfig.NORTH_BRIDGE_BOTTOM - 10f)..(WorldConfig.NORTH_BRIDGE_BOTTOM + 115f)
                val nearSouthBridge = rz in (WorldConfig.SOUTH_BRIDGE_BOTTOM - 10f)..(WorldConfig.SOUTH_BRIDGE_BOTTOM + 115f)
                if (nearNorthBridge || nearSouthBridge) {
                    for (pxOff in listOf(-56f, 0f, 56f)) {
                        val wp0 = cam.project(rcx + pxOff, waterSurfY + 1f, rz)
                        val wp1 = cam.project(rcxNext + pxOff * 1.12f, waterSurfY + 1f, rz + 32f)
                        if (wp0 != null && wp1 != null) {
                            scene.addCustom(wp0.depth + 66f) {
                                drawLine(Color(0xBBFFFFFF), Offset(wp0.sx, wp0.sy), Offset(wp1.sx, wp1.sy), strokeWidth = (2.6f * wp0.perspScale).coerceIn(1f, 4.5f), cap = StrokeCap.Round)
                            }
                        }
                    }
                }

                // 4. Morning/Rain soft surface mist
                if (state.minuteOfDay < 520 || weather == WeatherType.HUJAN) {
                    val mistP = cam.project(rcx + sin(t * 0.5f + rz * 0.01f) * 28f, waterSurfY + 14f, rz + 20f)
                    if (mistP != null) {
                        val mr = 58f * mistP.perspScale
                        scene.addCustom(mistP.depth + 45f) {
                            drawOval(Color(0x28FFFFFF), Offset(mistP.sx - mr, mistP.sy - mr * 0.3f), Size(mr * 2f, mr * 0.6f))
                        }
                    }
                }
            }
            rz += flowStep
        }

        // Smooth mossy river pebbles & shallow stepping stones hugging scenic bends
        for (stoneZ in listOf(640f, 890f, 1480f, 1790f, 2060f, 2660f, 2980f)) {
            if (abs(stoneZ - cam.target.z) > 1100f) continue
            val side = if ((stoneZ.toInt() / 100) % 2 == 0) 1f else -1f
            val sx = WorldConfig.riverCenterX(stoneZ) + side * (WorldConfig.riverHalfWidth(stoneZ, weather, flood) - 10f)
            if (abs(sx - cam.target.x) < 1150f) {
                scene.addSmoothDome3D(sx, baseWaterYColLift(waterSurfY), stoneZ, 16f, 11f, 14f, 2, 7, Color(0xFF6B736B), Color(0xFF9EA69A), depthBias = 82f)
                scene.addRing3D(sx, waterSurfY + 0.6f, stoneZ, 15f, 19f + sin(t * 3.2f + stoneZ) * 2.5f, 12, Color(0x88E8FAFF), depthBias = 80f)
            }
        }

        // Floating 3D lily pads, pink lotus blossoms & gentle water ripples on South Pond!
        val (px, pz) = WorldConfig.pondCenter
        if (WorldConfig.dist(cam.target.x, cam.target.z, px, pz) < 1250f) {
            val rippleR = 32f + ((t * 22f) % 95f)
            val rippleAlpha = (1f - ((rippleR - 32f) / 95f)).coerceIn(0f, 1f) * 0.45f
            scene.addRing3D(px + 20f, waterSurfY + 0.9f, pz + 10f, rippleR, rippleR + 4f, 20, Color.White.copy(alpha = rippleAlpha), depthBias = 85f)

            val pads = listOf(
                Triple(px - 75f, pz - 45f, 22f),
                Triple(px + 85f, pz - 35f, 26f),
                Triple(px + 42f, pz + 58f, 24f),
                Triple(px - 45f, pz + 72f, 19f),
                Triple(px + 135f, pz + 22f, 21f)
            )
            pads.forEachIndexed { idx, (lx, lz, rad) ->
                val bob = waterSurfY + sin(t * 2.4f + idx) * 1.4f
                val proj = cam.project(lx, bob, lz)
                if (proj != null) {
                    val sr = rad * proj.perspScale
                    scene.addCustom(proj.depth + 65f) {
                        drawArc(Color(0xFF3FA348), 20f + idx * 40f, 320f, true, Offset(proj.sx - sr, proj.sy - sr * 0.55f), Size(sr * 2f, sr * 1.1f))
                        if (idx % 2 == 0) {
                            drawCircle(Color(0xFFFFB2CE), sr * 0.34f, Offset(proj.sx, proj.sy - sr * 0.12f))
                            drawCircle(Color(0xFFFFE066), sr * 0.14f, Offset(proj.sx, proj.sy - sr * 0.12f))
                        }
                    }
                }
            }
        }

        // Sparkling ripples on Alpine Mountain Crystal Lake!
        val (mlx, mlz) = WorldConfig.mountainLakeCenter
        if (WorldConfig.dist(cam.target.x, cam.target.z, mlx, mlz) < 1350f) {
            val lakeY = 123.5f + sin(t * 2.5f) * 0.7f
            val r1 = 26f + ((t * 18f) % 85f)
            val a1 = (1f - (r1 - 26f) / 85f).coerceIn(0f, 1f) * 0.55f
            scene.addRing3D(mlx - 18f, lakeY + 0.6f, mlz + 12f, r1, r1 + 3.5f, 20, Color(0xFFE8FAFF).copy(alpha = a1), depthBias = 85f)
        }

        // Swimming 3D Fish Silhouettes in the River, South Pond, and Mountain Lake!
        val fishCoords = mutableListOf<Triple<Float, Float, Float>>()
        for (i in 0..5) {
            val fz = (WorldConfig.VALLEY_TOP_Y + 180f + i * 510f + sin(t * 0.45f + i) * 75f)
                .coerceIn(WorldConfig.VALLEY_TOP_Y + 80f, WorldConfig.WORLD_H - 120f)
            val fx = WorldConfig.riverCenterX(fz) + cos(t * 0.8f + i * 1.7f) * 24f
            if (WorldConfig.dist(cam.target.x, cam.target.z, fx, fz) < 1100f) {
                fishCoords.add(Triple(fx, waterSurfY - 2.2f, fz))
            }
        }
        if (WorldConfig.dist(cam.target.x, cam.target.z, px, pz) < 1150f) {
            for (i in 0..2) {
                val ang = t * 0.65f + i * 2.1f
                fishCoords.add(Triple(px + cos(ang) * 78f, waterSurfY - 2.0f, pz + sin(ang) * 52f))
            }
        }
        if (WorldConfig.dist(cam.target.x, cam.target.z, mlx, mlz) < 1200f) {
            for (i in 0..1) {
                val ang = -t * 0.55f + i * 3.1f
                fishCoords.add(Triple(mlx + cos(ang) * 54f, 121.2f, mlz + sin(ang) * 38f))
            }
        }
        for ((idx, triple) in fishCoords.withIndex()) {
            val (fx, fy, fz) = triple
            val fp = cam.project(fx, fy, fz) ?: continue
            val s = fp.perspScale
            val yaw = t * 0.7f + idx * 1.9f
            val tailWiggle = sin(t * 9f + idx) * 3.5f * s
            scene.addCustom(fp.depth + 74f) {
                val dx = cos(yaw) * 10f * s
                val dy = sin(yaw) * 4.5f * s
                drawLine(Color(0x881A455C), Offset(fp.sx - dx, fp.sy - dy), Offset(fp.sx + dx, fp.sy + dy), strokeWidth = (5.2f * s).coerceIn(2f, 9f), cap = StrokeCap.Round)
                drawCircle(Color(0x661A455C), (2.6f * s).coerceIn(1.2f, 5f), Offset(fp.sx - dx * 1.15f + tailWiggle, fp.sy - dy * 1.15f))
            }
        }

        // Swaying 3D Riverbank Reeds & Cattails hugging scenic meander bends!
        for (reedZ in listOf(760f, 1040f, 1520f, 1980f, 2560f, 2940f)) {
            if (abs(reedZ - cam.target.z) > 1050f) continue
            val side = if ((reedZ.toInt() / 60) % 2 == 0) 1f else -1f
            val rx = WorldConfig.riverCenterX(reedZ) + side * (WorldConfig.riverHalfWidth(reedZ, weather, flood) + 18f)
            if (abs(rx - cam.target.x) > 1100f) continue
            val gy = ValleyHeightfield.heightAt(rx, reedZ, weather, flood)
            val sway = sin(t * 2.5f + reedZ * 0.02f) * (3f + state.windStrength * 5f)
            for (k in -1..1) {
                val bx = rx + k * 7f
                val bz = reedZ + abs(k) * 5f
                scene.addOrientedLimb(Vec3(bx, gy - 1f, bz), Vec3(bx + sway, gy + 24f + abs(k) * 4f, bz), 1.8f, 1.0f, 4, Color(0xFF4F8E3D), Color(0xFF7BC45A))
                if (k == 0) {
                    scene.addCylinder(bx + sway * 0.85f, gy + 18f, bz, 2.6f, 2.6f, 8f, 6, Color(0xFF6B3F22), Color(0xFF4E2B14))
                }
            }
        }
    }

    private fun baseWaterYColLift(waterSurfY: Float): Float = waterSurfY - 4.5f

    /**
     * Adds ALL detailed 3D Buildings, Alpine Mountain Peaks, Waterfall, Bridges, Windmills, Trees, Boulders & Lamps!
     */
    fun addAllWorldStructures3D(scene: Scene3DCollector, state: GameWorldUiState) {
        val cam = scene.camera
        val weather = state.weather
        val isEvening = state.minuteOfDay >= 1045

        val distScale = when (scene.quality) {
            GraphicsQuality.LOW_RAM -> 0.74f
            GraphicsQuality.BALANCED -> 0.88f
            GraphicsQuality.HIGH -> 1.0f
        }
        fun isWithin(wx: Float, wz: Float, maxDist: Float = 1580f, margin: Float = 160f): Boolean =
            cam.isVisibleXZ(wx, wz, maxDist * distScale, margin)

        // 0. Towering 3D Alpine Mountain Peaks, Cascading Waterfall & Summit Shrine!
        addMountainPeaksWaterfallAndShrine3D(scene, state)

        // 1. 3D Farmhouse + Chimney + Hearth + Shipping Bin + Firewood + Barrel + Mailbox
        if (isWithin(WorldConfig.farmhouseRect.center.x, WorldConfig.farmhouseRect.center.y, 1580f, 220f)) {
            addFarmhouse3DMesh(scene, weather, isEvening, state.worldTime, state.houseLevel)
        }

        // 1b. Sculpted Natural Rock Mine Cave Portal + Ore Cart Rails
        if (isWithin(WorldConfig.mineEntrancePos.first, WorldConfig.mineEntrancePos.second, 1800f, 180f)) {
            addMineEntrance3DMesh(scene, weather, isEvening)
        }

        // 2. 3D Red Barn + Riveted Cylindrical Silo + Coop + Hay Bales + Rounded Pasture Fences
        if (isWithin(WorldConfig.redBarnRect.center.x, WorldConfig.redBarnRect.center.y, 1650f, 240f)) {
            addBarnAndCoop3DMesh(scene, weather, state.barnLevel)
        }
        if (isWithin(WorldConfig.pastureBounds.center.x, WorldConfig.pastureBounds.center.y, 1650f, 320f)) {
            addPastureFences3DMesh(scene, weather)
        }

        // 3. 3D Village Market Stalls (Slanted Awnings + Display Baskets) + Fountain + Noticeboard
        if (isWithin(WorldConfig.bimaShopRect.center.x, WorldConfig.bimaShopRect.center.y, 1580f, 180f)) {
            addMarketStall3DMesh(scene, WorldConfig.bimaShopRect, Color(0xFF3E8C47), Color(0xFFFFF6DF), weather)
        }
        if (isWithin(WorldConfig.sariBakeryRect.center.x, WorldConfig.sariBakeryRect.center.y, 1580f, 180f)) {
            addMarketStall3DMesh(scene, WorldConfig.sariBakeryRect, Color(0xFFD14B3F), Color(0xFFFFF6DF), weather)
        }
        if (isWithin(WorldConfig.darmaRanchRect.center.x, WorldConfig.darmaRanchRect.center.y, 1580f, 180f)) {
            addMarketStall3DMesh(scene, WorldConfig.darmaRanchRect, Color(0xFFD18E2F), Color(0xFFFFF6DF), weather)
        }
        if (isWithin(WorldConfig.villageFountainPos.first, WorldConfig.villageFountainPos.second, 1580f, 160f)) {
            addVillageFountain3DMesh(scene, weather, state.worldTime)
        }
        if (isWithin(WorldConfig.noticeboardPos.first, WorldConfig.noticeboardPos.second, 1580f, 100f)) {
            addNoticeboard3DMesh(scene, weather)
        }

        // 4. East Pagoda Gazebo, Garden Well, Pond Dock & Scarecrow
        if (isWithin(WorldConfig.eastGazeboRect.center.x, WorldConfig.eastGazeboRect.center.y, 1580f, 180f)) {
            addEastGazebo3DMesh(scene, weather)
        }
        if (isWithin(WorldConfig.gardenWellPos.first, WorldConfig.gardenWellPos.second, 1580f, 100f)) {
            addGardenWell3DMesh(scene, weather)
        }
        if (isWithin(WorldConfig.pondDockRect.center.x, WorldConfig.pondDockRect.center.y, 1580f, 120f)) {
            addPondDock3DMesh(scene)
        }
        if (isWithin(WorldConfig.scarecrowPos.first, WorldConfig.scarecrowPos.second, 1580f, 80f)) {
            addScarecrow3DMesh(scene, weather, state.windStrength, state.worldTime)
        }

        // 5. Two Smooth 10-Segment Arched Wooden Bridges with Corner Lanterns
        addArchedBridge3DMesh(scene, WorldConfig.NORTH_BRIDGE_TOP, WorldConfig.NORTH_BRIDGE_BOTTOM, cam, isEvening, distScale)
        addArchedBridge3DMesh(scene, WorldConfig.SOUTH_BRIDGE_TOP, WorldConfig.SOUTH_BRIDGE_BOTTOM, cam, isEvening, distScale)

        // 6. Dual Hilltop Windmills
        if (isWithin(WorldConfig.windmillPos.first, WorldConfig.windmillPos.second, 2400f, 160f)) {
            addWindmill3DMesh(scene, WorldConfig.windmillPos.first, WorldConfig.windmillPos.second, weather, state.worldTime, state.windStrength)
        }
        if (isWithin(WorldConfig.windmillEastPos.first, WorldConfig.windmillEastPos.second, 2400f, 160f)) {
            addWindmill3DMesh(scene, WorldConfig.windmillEastPos.first, WorldConfig.windmillEastPos.second, weather, state.worldTime, state.windStrength)
        }

        // 7. Curved Hexagonal Street Lamps, Crossroads Signposts, Multi-Lobe Boulders & Volumetric Multi-Dome Trees!
        for (lamp in WorldConfig.lampPosts) {
            if (isWithin(lamp.x, lamp.y, 1350f, 90f)) {
                addLampPost3DMesh(scene, lamp, weather, isEvening)
            }
        }
        for ((sx, sz) in listOf(1355f to 1085f, 3130f to 1140f, 5185f to 1265f)) {
            if (isWithin(sx, sz, 1400f, 80f)) {
                addCrossroadsSignpost3DMesh(scene, sx, sz, weather)
            }
        }
        for (rock in WorldConfig.rocks) {
            if (isWithin(rock.x, rock.y, 1350f, 80f)) {
                addRock3DMesh(scene, rock, weather, state.hitShakeTimer, state.hitShakeX, state.hitShakeY, state.worldTime)
            }
        }
        for (tree in WorldConfig.trees) {
            if (isWithin(tree.x, tree.y, 1550f, 140f)) {
                addTree3DMesh(scene, tree, state.season, weather, state.windStrength, state.worldTime, state.hitShakeTimer, state.hitShakeX, state.hitShakeY)
            }
        }

        // 8. Drifting Terrain Cloud Shadows, Evening Lamp Pools & Festival Bundaran Arches!
        addCloudShadowsAndLampPools3D(scene, state, isEvening)
        if (GameCatalog.isFestivalDay(state.day) && isWithin(WorldConfig.villageFountainPos.first, WorldConfig.villageFountainPos.second, 1750f, 260f)) {
            addFestivalArches3DMesh(scene, weather, state.worldTime)
        }
    }

    private fun addMountainPeaksWaterfallAndShrine3D(scene: Scene3DCollector, state: GameWorldUiState) {
        val cam = scene.camera
        val weather = state.weather
        val t = state.worldTime
        val season = state.season

        // Dramatic Multi-Ridge 3D Alpine Mountain Massifs framing ALL four ends of the valley!
        val peaks = listOf(
            // Northern Alpine Wall
            Triple(340f, 30f, 330f),
            Triple(1120f, 55f, 310f),
            Triple(1920f, 45f, 300f),
            Triple(2640f, 95f, 355f),
            Triple(3580f, 35f, 325f),
            Triple(4480f, 50f, 345f),
            // Eastern Towering Alpine Range
            Triple(5620f, 440f, 370f),
            Triple(6260f, 470f, 430f),
            Triple(6580f, 1080f, 475f),
            Triple(6460f, 1980f, 405f),
            Triple(6520f, 2860f, 375f),
            // Western Valley Rim Mountains
            Triple(-190f, 520f, 340f),
            Triple(-210f, 1480f, 360f),
            Triple(-180f, 2520f, 350f),
            // Southern Valley Exit Rim (leaving center gorge for the winding river!)
            Triple(520f, 3740f, 340f),
            Triple(1540f, 3760f, 320f),
            Triple(3420f, 3750f, 330f),
            Triple(4720f, 3730f, 360f)
        )
        val peakMaxDist = if (scene.isLowRam) 2150f else 2750f
        for ((px, pz, rad) in peaks) {
            if (!cam.isVisibleXZ(px, pz, peakMaxDist, rad * 1.15f)) continue
            val py = ValleyHeightfield.heightAt(px, pz, weather) - 28f
            val h = rad * 0.96f
            val rockCol = if (season == Season.DINGIN) Color(0xFF7B94A8) else Color(0xFF6B7775)
            val foothillCol = if (season == Season.DINGIN) Color(0xFF9BB4C7) else if (season == Season.GUGUR) Color(0xFF7D8556) else Color(0xFF4D7B52)
            val mSegs = scene.lodSegs(10)
            // Main faceted alpine peak
            scene.addCone(px, py, pz, rad, h, mSegs, rockCol, stroke = if (scene.isLowRam) null else Color(0x2020262A))
            // Left & right sculpted rocky buttress ridges for realistic alpine silhouette
            scene.addCone(px - rad * 0.44f, py - 10f, pz + rad * 0.24f, rad * 0.65f, h * 0.68f, scene.lodSegs(9), foothillCol, stroke = null)
            scene.addCone(px + rad * 0.40f, py - 12f, pz - rad * 0.18f, rad * 0.56f, h * 0.58f, scene.lodSegs(8), lerp(rockCol, foothillCol, 0.45f), stroke = null)
            // Crisp snow-capped peak, snow-shelf skirt & secondary snow ridge
            scene.addCone(px, py + h * 0.60f, pz, rad * 0.42f, h * 0.41f, mSegs, Color(0xFFF3FAFF), stroke = null)
            scene.addCone(px - rad * 0.44f, py + h * 0.36f, pz + rad * 0.24f, rad * 0.24f, h * 0.24f, scene.lodSegs(8), Color(0xFFE9F4FC), stroke = null)
            if (!scene.isLowRam) {
                scene.addCone(px + rad * 0.40f, py + h * 0.34f, pz - rad * 0.18f, rad * 0.21f, h * 0.19f, scene.lodSegs(7), Color(0xFFDFEFFA), stroke = null)
            }
        }

        // 3D Mountain Waterfall cascading down rocky ledges into Mountain Crystal Lake!
        val (wx, wz) = WorldConfig.mountainWaterfallPos
        if (cam.isVisibleXZ(wx, wz, if (scene.isLowRam) 1550f else 2000f, 180f)) {
            val topY = ValleyHeightfield.heightAt(wx, wz, weather) + 75f
            val lakeY = 123.5f
            // Sculpted cliff rocks flanking the waterfall
            scene.addSmoothDome3D(wx - 78f, lakeY - 12f, wz + 20f, 65f, 105f, 55f, 3, scene.lodSegs(9), Color(0xFF5B6369), Color(0xFF7C8A78))
            scene.addSmoothDome3D(wx + 78f, lakeY - 12f, wz + 20f, 65f, 115f, 55f, 3, scene.lodSegs(9), Color(0xFF5B6369), Color(0xFF7C8A78))

            // Cascading translucent water curtain down toward Mountain Lake
            val l0 = Vec3(wx - 42f, topY, wz - 30f)
            val r0 = Vec3(wx + 42f, topY, wz - 30f)
            val r1 = Vec3(wx + 48f, lakeY, WorldConfig.mountainLakeCenter.second - 65f)
            val l1 = Vec3(wx - 48f, lakeY, WorldConfig.mountainLakeCenter.second - 65f)
            scene.addQuad(l1, r1, r0, l0, Color(0xDD4AC8F0), strokeColor = null, doubleSided = true, depthBias = 60f, specular = 0.75f)

            // Animated foaming whitewater streaks, plunge mist & sparkling spray droplets at waterfall base
            val pTop = cam.project(wx, topY - 10f, wz - 25f)
            val pBot = cam.project(wx, lakeY + 6f, WorldConfig.mountainLakeCenter.second - 65f)
            if (pTop != null && pBot != null) {
                val s = pBot.perspScale
                scene.addCustom(pBot.depth - 8f) {
                    for (k in -3..3) {
                        val ox = k * 12f * s
                        val phase = (t * 2.3f + k * 0.29f) % 1f
                        val sy = pTop.sy + (pBot.sy - pTop.sy) * phase
                        val ey = (sy + 26f * s).coerceAtMost(pBot.sy)
                        drawLine(Color(0xE8F6FDFF), Offset(pTop.sx + ox, sy), Offset(pBot.sx + ox, ey), strokeWidth = (3.4f * s).coerceIn(1.5f, 6.4f), cap = StrokeCap.Round)
                    }
                    // Layered misty plunge cloud & sparkling spray motes
                    val mistPulse = 1f + sin(t * 3.5f) * 0.14f
                    drawOval(Color(0x78ECFAFF), Offset(pBot.sx - 54f * s * mistPulse, pBot.sy - 18f * s), Size(108f * s * mistPulse, 36f * s))
                    drawOval(Color(0xB4F2FCFF), Offset(pBot.sx - 32f * s, pBot.sy - 11f * s), Size(64f * s, 22f * s))
                    for (d in 0..5) {
                        val dp = (t * 1.9f + d * 0.18f) % 1f
                        val dx = pBot.sx + sin(d * 2.2f + t) * 34f * s
                        val dy = pBot.sy - dp * 26f * s
                        drawCircle(Color.White.copy(alpha = (1f - dp) * 0.78f), (2.5f * s).coerceAtLeast(1.2f), Offset(dx, dy))
                    }
                }
            }
        }

        // Mountain Summit Shrine & Scenic Overlook Terrace (Puncak Gunung Timur)
        val (sx, sz) = WorldConfig.mountainSummitPos
        if (cam.isVisibleXZ(sx, sz, if (scene.isLowRam) 1400f else 1800f, 140f)) {
            val sy = ValleyHeightfield.heightAt(sx, sz, weather)
            scene.addDisk3D(sx, sy + 1.5f, sz, 95f, 95f, scene.lodSegs(18), Color(0xFFB3ACA0), depthBias = 90f)
            scene.addRing3D(sx, sy + 2.2f, sz, 86f, 98f, scene.lodSegs(18), Color(0xFF7D766D), unlit = false, depthBias = 88f)
            // Crimson Torii Summit Gate
            scene.addCylinder(sx - 34f, sy + 1f, sz - 10f, 7f, 6f, 76f, 8, Color(0xFFC93E30), Color(0xFFC93E30))
            scene.addCylinder(sx + 34f, sy + 1f, sz - 10f, 7f, 6f, 76f, 8, Color(0xFFC93E30), Color(0xFFC93E30))
            scene.addBox(sx, sy + 64f, sz - 10f, 92f, 7f, 9f, Color(0xFFC93E30), Color(0xFFC93E30))
            scene.addBox(sx, sy + 76f, sz - 10f, 112f, 10f, 14f, Color(0xFF2B2828), Color(0xFFC93E30))
            // Twin stone shrine lanterns flanking Torii Gate
            for (lx in listOf(sx - 58f, sx + 58f)) {
                scene.addCylinder(lx, sy + 1f, sz + 12f, 6f, 5f, 22f, 6, Color(0xFF8C877E), Color(0xFFB8B0A4))
                scene.addBox(lx, sy + 22f, sz + 12f, 12f, 12f, 12f, Color(0xFFFFE57F), Color(0xFFFFF5B8), unlit = true)
                scene.addCone(lx, sy + 34f, sz + 12f, 11f, 9f, 6, Color(0xFF7D766D))
            }
            // Glowing Valley Crystal Pedestal in center + floating mystic shimmer aura
            scene.addCylinder(sx, sy + 2f, sz + 22f, 18f, 14f, 22f, 8, Color(0xFF8C877E), Color(0xFFB8B0A4), specular = 0.28f)
            scene.addCone(sx, sy + 24f, sz + 22f, 11f, 24f, 6, Color(0xFF56CCF2), stroke = Color(0xFFE4FAFF), specular = 0.95f)
            val cryP = cam.project(sx, sy + 38f, sz + 22f)
            if (cryP != null) {
                val cs = cryP.perspScale
                val pulse = 0.72f + 0.28f * sin(t * 3.4f)
                scene.addCustom(cryP.depth - 6f) {
                    val glowR = 34f * cs * pulse
                    if (scene.isLowRam) {
                        drawCircle(Color(0x367AE6FF), glowR * 0.78f, Offset(cryP.sx, cryP.sy))
                    } else {
                        drawCircle(
                            brush = Brush.radialGradient(listOf(Color(0x667AE6FF), Color.Transparent), Offset(cryP.sx, cryP.sy), glowR),
                            radius = glowR,
                            center = Offset(cryP.sx, cryP.sy)
                        )
                    }
                }
            }
        }
    }

    private fun addFarmhouse3DMesh(
        scene: Scene3DCollector,
        weather: WeatherType,
        isEvening: Boolean,
        time: Float,
        houseLevel: Int
    ) {
        val r = WorldConfig.farmhouseRect
        val cx = r.center.x
        val cz = r.center.y
        val baseY = ValleyHeightfield.heightAt(cx, cz, weather)
        val sx = r.width - 20f
        val sz = r.height - 40f
        val wallH = if (houseLevel >= 3) 150f else if (houseLevel == 2) 138f else 126f
        val wallCol = if (houseLevel >= 3) Color(0xFFFFF3DF) else Color(0xFFF6E8CE)

        addGroundShadow(scene, cx, baseY + 1f, cz, sx * 0.56f, sz * 0.56f, wallH + 75f, weather, isEvening)

        // Stone rubble plinth + timber sill
        scene.addBeveledBed3D(cx, baseY, cz, sx + 14f, 22f, sz + 14f, 10f, Color(0xFF8C8478), Color(0xFFA69E92))
        // Cream plaster house body + timber corner beams + horizontal belt beam
        scene.addBox(cx, baseY + 22f, cz, sx, wallH, sz, wallCol, Color(0xFFEAD9BA))
        for (tx in listOf(cx - sx * 0.48f, cx + sx * 0.48f)) {
            scene.addBox(tx, baseY + 22f, cz + sz * 0.5f, 10f, wallH, 5f, Color(0xFF7D4B28), Color(0xFF7D4B28))
        }
        scene.addBox(cx, baseY + 22f + wallH * 0.52f, cz + sz * 0.5f + 1f, sx + 2f, 5f, 4f, Color(0xFF8C5A32), Color(0xFF8C5A32))

        // Front porch deck, two-step timber stairs, canopy awning, tall realistic doorway & glowing lantern
        val frontZ = cz + sz * 0.5f + 1f
        val porchW = if (houseLevel >= 2) 128f else 98f
        scene.addBeveledBed3D(cx, baseY + 1f, frontZ + 12f, porchW, 14f, 28f, 6f, Color(0xFF8C5A32), Color(0xFFB57C4A))
        scene.addBeveledBed3D(cx, baseY + 4f, frontZ + 27f, 56f, 7f, 12f, 3f, Color(0xFF7D4B28), Color(0xFFAAA094))
        scene.addBeveledBed3D(cx, baseY, frontZ + 34f, 60f, 4f, 10f, 2f, Color(0xFF7D7468), Color(0xFFB8AEA2))
        // Stone flowerbed curbs flanking the front stairs
        for (fx in listOf(cx - 46f, cx + 46f)) {
            scene.addBeveledBed3D(fx, baseY, frontZ + 27f, 24f, 7f, 14f, 3f, Color(0xFF7D7468), Color(0xFF4CA84A))
            scene.addSmoothDome3D(fx - 4f, baseY + 7f, frontZ + 27f, 4.5f, 4.5f, 4.5f, 2, 5, Color(0xFFE85370), Color(0xFFFFB2C2))
            scene.addSmoothDome3D(fx + 5f, baseY + 7f, frontZ + 27f, 4.5f, 4.5f, 4.5f, 2, 5, Color(0xFFF5C842), Color(0xFFFFEA8A))
        }
        // Realistic tall doorframe + oak door (56x86f!) + fanlight transom + brass knob + warm awning canopy
        scene.addBox(cx, baseY + 15f, frontZ, 64f, 92f, 7f, Color(0xFF543018), Color(0xFF6B3E20))
        scene.addBox(cx, baseY + 16f, frontZ + 1f, 54f, 84f, 7f, Color(0xFF7D4B28), Color(0xFF9C6338), specular = 0.16f)
        scene.addBox(cx, baseY + 80f, frontZ + 2.5f, 38f, 14f, 3f, if (isEvening) Color(0xFFFFDA73) else Color(0xFF9AD8F5), if (isEvening) Color(0xFFFFEA94) else Color(0xFFD6F3FF), unlit = isEvening, specular = 0.75f)
        scene.addCylinder(cx + 18f, baseY + 50f, frontZ + 5f, 3.2f, 3.2f, 3.2f, 6, SunGoldColor, SunGoldColor, specular = 0.85f)
        scene.addBox(cx, baseY + 106f, frontZ + 13f, porchW + 14f, 8f, 28f, Color(0xFF9C422E), Color(0xFFB85139), specular = 0.24f)
        for (px in listOf(cx - porchW * 0.44f, cx + porchW * 0.44f)) {
            scene.addCylinder(px, baseY + 15f, frontZ + 22f, 4.5f, 4f, 92f, 8, Color(0xFF7D4B28), Color(0xFFB37A48), specular = 0.14f)
            scene.addBox(px, baseY + 15f, frontZ + 22f, 12f, 7f, 12f, Color(0xFF6B3E20), Color(0xFF8C532A))
        }
        // Wall-mounted porch lantern
        scene.addCylinder(cx - 42f, baseY + 72f, frontZ + 6f, 4.8f, 5.8f, 11f, 6, if (isEvening) Color(0xFFFFE57F) else Color(0xFFD6EEF8), Color(0xFF332D2B), specular = 0.8f)

        // Multi-pane shuttered windows + mullions + flower boxes
        val winCol = if (isEvening) Color(0xFFFFDA73) else Color(0xFF7FD0F0)
        for (wx in listOf(cx - 66f, cx + 66f)) {
            scene.addBox(wx, baseY + 42f, frontZ, 34f, 30f, 5f, winCol, winCol, stroke = Color(0xFF5D341B), unlit = isEvening, specular = 0.82f)
            scene.addBox(wx, baseY + 42f, frontZ + 2.6f, 3f, 30f, 1.5f, Color(0xFF6B3E20), Color(0xFF6B3E20), stroke = null)
            scene.addBox(wx, baseY + 56f, frontZ + 2.6f, 34f, 3f, 1.5f, Color(0xFF6B3E20), Color(0xFF6B3E20), stroke = null)
            // Wooden shutters
            scene.addBox(wx - 21f, baseY + 42f, frontZ, 8f, 30f, 4f, Color(0xFF3E7848), Color(0xFF3E7848))
            scene.addBox(wx + 21f, baseY + 42f, frontZ, 8f, 30f, 4f, Color(0xFF3E7848), Color(0xFF3E7848))
            scene.addBox(wx, baseY + 34f, frontZ + 6f, 40f, 9f, 11f, Color(0xFF8C5630), Color(0xFF4CA84A))
            // Blossoms in window box
            scene.addSmoothDome3D(wx - 8f, baseY + 43f, frontZ + 6f, 5f, 5f, 5f, 2, 6, Color(0xFFE85370), Color(0xFFFF9DB2), specular = 0.35f)
            scene.addSmoothDome3D(wx + 8f, baseY + 43f, frontZ + 6f, 5f, 5f, 5f, 2, 6, Color(0xFFF5C842), Color(0xFFFFEA8A), specular = 0.35f)
        }
        scene.addBox(cx + sx * 0.5f + 1f, baseY + 44f, cz, 5f, 28f, 34f, winCol, winCol, stroke = Color(0xFF5D341B), unlit = isEvening, specular = 0.82f)
        scene.addBox(cx - sx * 0.5f - 1f, baseY + 44f, cz, 5f, 28f, 34f, winCol, winCol, stroke = Color(0xFF5D341B), unlit = isEvening, specular = 0.82f)

        // Iron-hooped oak water barrel & stacked split firewood rack beside porch
        scene.addCylinder(cx - 98f, baseY + 2f, frontZ + 10f, 13f, 11f, 24f, 10, Color(0xFF8C5A32), Color(0xFFB37A48))
        scene.addCylinder(cx - 98f, baseY + 10f, frontZ + 10f, 13.5f, 13.5f, 2.8f, 10, Color(0xFF4A4E54), null, stroke = null)
        scene.addCylinder(cx - 98f, baseY + 19f, frontZ + 10f, 12.2f, 12.2f, 2.5f, 10, Color(0xFF4A4E54), null, stroke = null)
        // Stacked firewood logs on west wall
        for (row in 0..1) {
            for (col in 0..2) {
                scene.addCylinder(cx - sx * 0.42f + col * 8f, baseY + 4f + row * 6f, frontZ + 6f, 3.8f, 3.8f, 14f, 6, Color(0xFF7D4B28), Color(0xFFD6B07A))
            }
        }
        // Little red farmhouse mailbox with white flag
        scene.addCylinder(cx + 68f, baseY + 2f, frontZ + 22f, 3.5f, 3.5f, 26f, 6, Color(0xFF6B4226), null)
        scene.addBox(cx + 68f, baseY + 27f, frontZ + 22f, 14f, 11f, 18f, Color(0xFFC94438), Color(0xFFE05A4E))

        if (houseLevel >= 2) {
            scene.addBox(cx, baseY + wallH + 14f, frontZ - 26f, 54f, 34f, 44f, wallCol, Color(0xFFE5D2B2))
            scene.addBox(cx, baseY + wallH + 28f, frontZ - 3f, 28f, 20f, 4f, winCol, winCol, unlit = isEvening)
            scene.addGableRoofX(cx, baseY + wallH + 46f, frontZ - 26f, 54f, 22f, 44f, 8f, Color(0xFFB84931), Color(0xFFEAD9BA))
        }
        if (houseLevel >= 3) {
            for (px in listOf(cx - sx * 0.5f, cx + sx * 0.5f)) {
                scene.addCylinder(px, baseY + 18f, frontZ, 8f, 7f, wallH, 8, Color(0xFFAAA094), Color(0xFFC7BEB2))
            }
            scene.addCylinder(cx, baseY + wallH + 80f, cz, 3f, 2f, 26f, 6, Color(0xFFF5C842), Color(0xFFFFE57F))
        }

        // Tall 3D Stone Chimney with mortar band trim + animated curling smoke + Stone Cap
        scene.addBox(cx + 68f, baseY + wallH + 2f, cz - 26f, 28f, 84f, 28f, Color(0xFF91887E), Color(0xFF544E48))
        for (by in listOf(22f, 52f)) {
            scene.addBox(cx + 68f, baseY + wallH + by, cz - 26f, 30f, 4f, 30f, Color(0xFF706961), Color(0xFFA69E92), stroke = null)
        }
        scene.addBox(cx + 68f, baseY + wallH + 86f, cz - 26f, 34f, 6f, 34f, Color(0xFF706961), Color(0xFFA69E92))
        // Animated curling woodsmoke puffs rising from the stone chimney
        for (sp in 0..3) {
            val phase = (time * 0.38f + sp * 0.25f) % 1f
            val smX = cx + 68f + sin(time * 1.4f + sp * 1.7f) * 9f * phase + phase * 12f
            val smY = baseY + wallH + 94f + phase * 58f
            val smZ = cz - 26f + cos(time * 1.1f + sp) * 5f * phase
            val smProj = scene.camera.project(smX, smY, smZ)
            if (smProj != null) {
                val r = ((7f + phase * 13f) * smProj.perspScale).coerceIn(2f, 28f)
                val alpha = ((1f - phase) * 0.42f).coerceIn(0f, 0.45f)
                scene.addCustom(smProj.depth - 5f) {
                    drawCircle(Color(0xFFF6F1E9).copy(alpha = alpha), r, Offset(smProj.sx, smProj.sy))
                }
            }
        }

        val roofColor = if (houseLevel >= 3) Color(0xFFB33928) else Color(0xFFC45238)
        scene.addGableRoofX(cx, baseY + wallH + 16f, cz, sx, 68f, sz, overhang = 18f, roofColor = roofColor, gableColor = Color(0xFFEBD9B8), specular = 0.28f)
        scene.addBox(cx, baseY + wallH + 84f, cz, sx + 38f, 6f, 8f, Color(0xFF7D3324), Color(0xFF9C422E), specular = 0.35f)

        // Warm evening glow halos outside farmhouse shuttered windows
        if (isEvening) {
            for (wx in listOf(cx - 66f, cx + 66f)) {
                val wp = scene.camera.project(wx, baseY + 56f, frontZ + 6f)
                if (wp != null) {
                    val gr = 42f * wp.perspScale
                    scene.addCustom(wp.depth - 4f) {
                        if (scene.isLowRam) {
                            drawCircle(Color(0x2EFFD970), gr * 0.76f, Offset(wp.sx, wp.sy))
                        } else {
                            drawCircle(
                                brush = Brush.radialGradient(listOf(Color(0x52FFD970), Color.Transparent), Offset(wp.sx, wp.sy), gr),
                                radius = gr,
                                center = Offset(wp.sx, wp.sy)
                            )
                        }
                    }
                }
            }
        }

        // Outdoor Brick Hearth & Iron Cauldron
        val (hx, hz) = WorldConfig.kitchenHearthPos
        val hy = ValleyHeightfield.heightAt(hx, hz, weather)
        scene.addBeveledBed3D(hx, hy, hz, 44f, 34f, 38f, 6f, Color(0xFFA85E44), Color(0xFF7D4330))
        val fireGlow = 0.85f + 0.15f * sin(time * 12f)
        scene.addBox(hx, hy + 6f, hz + 19f, 20f, 16f, 4f, Color(0xFFFF8C24).copy(alpha = fireGlow), Color(0xFFFFD059), unlit = true)
        scene.addCylinder(hx, hy + 34f, hz, 14f, 16f, 14f, 10, Color(0xFF33363B), Color(0xFF1F2124))

        // Wooden Shipping Bin (Rounded crate lid + iron strap + handles)
        val (bx, bz) = WorldConfig.shippingBinPos
        val by = ValleyHeightfield.heightAt(bx, bz, weather)
        scene.addBeveledBed3D(bx, by, bz, 46f, 30f, 36f, 6f, Color(0xFF8C5830), Color(0xFFA86F3F))
        scene.addBox(bx - 12f, by + 3f, bz + 18f, 4f, 26f, 2f, Color(0xFF42464D), Color(0xFF636970), stroke = null)
        scene.addBox(bx + 12f, by + 3f, bz + 18f, 4f, 26f, 2f, Color(0xFF42464D), Color(0xFF636970), stroke = null)
        scene.addBeveledBed3D(bx, by + 30f, bz, 52f, 9f, 42f, 6f, Color(0xFFB57C4A), Color(0xFFC9915E))
    }

    private fun addBarnAndCoop3DMesh(scene: Scene3DCollector, weather: WeatherType, barnLevel: Int) {
        val r = WorldConfig.redBarnRect
        val cx = r.center.x
        val cz = r.center.y
        val baseY = ValleyHeightfield.heightAt(cx, cz, weather)
        val sx = r.width - 18f
        val sz = r.height - 30f

        addGroundShadow(scene, r.left - 24f, baseY + 1f, cz - 14f, 32f, 32f, 180f, weather, scene.isEvening)
        addGroundShadow(scene, cx, baseY + 1f, cz, sx * 0.56f, sz * 0.56f, 165f, weather, scene.isEvening)

        // 16-Segment Cylindrical Silo with steel reinforcing bands, ladder & smooth domed cap!
        val siloH = if (barnLevel >= 3) 242f else 218f
        val siloX = r.left - 28f
        val siloZ = cz - 14f
        scene.addCylinder(siloX, baseY, siloZ, 30f, 28f, siloH, 16, Color(0xFFC44D3B), Color(0xFF9C3A2C))
        for (bandY in listOf(52f, 108f, 164f)) {
            scene.addCylinder(siloX, baseY + bandY, siloZ, 30.6f, 30.6f, 4.5f, 16, Color(0xFF5A636B), null, stroke = null)
        }
        // Silo vertical steel access ladder
        for (lx in listOf(siloX - 6f, siloX + 6f)) {
            scene.addCylinder(lx, baseY + 6f, siloZ + 30f, 1.8f, 1.8f, siloH - 10f, 6, Color(0xFF525A61), null, stroke = null)
        }
        scene.addSmoothDome3D(
            siloX, baseY + siloH, siloZ,
            31f, 32f, 31f, 3, 16,
            if (barnLevel >= 3) Color(0xFFD6A840) else Color(0xFF8C97A1),
            if (barnLevel >= 3) Color(0xFFFFE48A) else Color(0xFFC7D1DB)
        )
        scene.addCone(siloX, baseY + siloH + 30f, siloZ, 5f, 16f, 8, Color(0xFFD6A840))

        // Tall Realistic Red Harvest Moon 3D Barn body
        val barnWallH = 138f
        scene.addBeveledBed3D(cx, baseY, cz, sx + 14f, 16f, sz + 14f, 8f, Color(0xFF7A736A), Color(0xFF948D82))
        scene.addBox(cx, baseY + 16f, cz, sx, barnWallH, sz, Color(0xFFC93C30), Color(0xFFB33228))
        // Iconic red double barn door with crisp white framing & X-brace crossbeams!
        val doorZ = cz + sz * 0.5f + 2f
        scene.addBox(cx, baseY + 16f, doorZ, 92f, 98f, 6f, Color(0xFF9C2920), Color(0xFFF7F2E8), stroke = Color(0xFFF7F2E8))
        scene.addBox(cx, baseY + 64f, doorZ + 3f, 88f, 6f, 2f, Color(0xFFF7F2E8), Color(0xFFF7F2E8), stroke = null)
        scene.addBox(cx, baseY + 16f, doorZ + 3f, 6f, 98f, 2f, Color(0xFFF7F2E8), Color(0xFFF7F2E8), stroke = null)
        // Left & right barn door diagonal X-braces
        val braceZ = doorZ + 4.4f
        scene.addOrientedLimb(Vec3(cx - 42f, baseY + 20f, braceZ), Vec3(cx - 4f, baseY + 62f, braceZ), 2.1f, 2.1f, 4, Color(0xFFF7F2E8))
        scene.addOrientedLimb(Vec3(cx - 4f, baseY + 20f, braceZ), Vec3(cx - 42f, baseY + 62f, braceZ), 2.1f, 2.1f, 4, Color(0xFFF7F2E8))
        scene.addOrientedLimb(Vec3(cx + 4f, baseY + 20f, braceZ), Vec3(cx + 42f, baseY + 62f, braceZ), 2.1f, 2.1f, 4, Color(0xFFF7F2E8))
        scene.addOrientedLimb(Vec3(cx + 42f, baseY + 20f, braceZ), Vec3(cx + 4f, baseY + 62f, braceZ), 2.1f, 2.1f, 4, Color(0xFFF7F2E8))
        // Hayloft upper gable window + hoisting pulley beam
        scene.addBox(cx, baseY + 164f, doorZ, 34f, 30f, 4f, Color(0xFF422714), Color(0xFFF7F2E8), stroke = Color(0xFFF7F2E8))
        scene.addBox(cx, baseY + 210f, cz + sz * 0.5f + 12f, 9f, 9f, 28f, Color(0xFF6B3E20), Color(0xFF8C532A))

        scene.addBox(cx, baseY + 114f, cz + sz * 0.5f + 14f, sx + 14f, 9f, 28f, Color(0xFF8C532A), Color(0xFFA66637))
        // Iconic curved Dutch Gambrel Barn Roof with crisp white fascia trim & ridge cap!
        scene.addGambrelRoofX(cx, baseY + 152f, cz, sx, 88f, sz, overhang = 18f, roofColor = Color(0xFF7D482A), gableColor = Color(0xFFC93C30), trimColor = Color(0xFFF7F2E8))
        // Brass Barn Roof Weathervane spire
        scene.addCylinder(cx, baseY + 244f, cz, 2.2f, 1.6f, 22f, 6, Color(0xFFD6A840), Color(0xFFFFE57F))
        scene.addBox(cx, baseY + 260f, cz, 24f, 3f, 2.5f, Color(0xFFF5C842), Color(0xFFFFEA8A), stroke = null)

        // Livestock water trough beside barn
        scene.addBeveledBed3D(cx + sx * 0.5f + 26f, baseY + 1f, cz + 40f, 36f, 14f, 20f, 4f, Color(0xFF7D4B28), Color(0xFF4FB8E8))

        if (barnLevel >= 2) {
            scene.addBox(cx, baseY + 228f, cz, 38f, 28f, 38f, Color(0xFFF7F2E8), Color(0xFFE5DAC8))
            scene.addCone(cx, baseY + 256f, cz, 29f, 24f, 8, Color(0xFFC93C30))
        }
        if (barnLevel >= 3) {
            scene.addBox(cx + sx * 0.5f + 26f, baseY + 6f, cz, 52f, 84f, sz * 0.72f, Color(0xFFB83226), Color(0xFF96261C))
            scene.addGambrelRoofX(cx + sx * 0.5f + 26f, baseY + 90f, cz, 52f, 40f, sz * 0.72f, 10f, Color(0xFF7D482A), Color(0xFFB83226))
        }

        // Spacious Enterable Chicken Coop + Timber Ramp + Nesting Box
        val c = WorldConfig.chickenCoopRect
        val ccx = c.center.x
        val ccz = c.center.y
        val cby = ValleyHeightfield.heightAt(ccx, ccz, weather)
        scene.addBeveledBed3D(ccx, cby, ccz, c.width - 14f, 10f, c.height - 20f, 6f, Color(0xFF7D4B28), Color(0xFF9E6B40))
        scene.addBox(ccx, cby + 10f, ccz, c.width - 20f, 86f, c.height - 26f, Color(0xFFDEA96C), Color(0xFFC49055))
        scene.addBox(ccx + (c.width - 20f) * 0.5f + 10f, cby + 14f, ccz, 22f, 34f, 58f, Color(0xFFC99259), Color(0xFF9C5133))
        scene.addBox(ccx, cby + 74f, ccz + (c.height - 26f) * 0.5f + 12f, c.width - 8f, 7f, 24f, Color(0xFF8C532A), Color(0xFFA86B3B))
        // Tall cozy wooden coop entry door
        scene.addBox(ccx, cby + 10f, ccz + (c.height - 26f) * 0.5f + 2f, 46f, 62f, 5f, Color(0xFF472812), Color(0xFF6B3E20))
        scene.addGableRoofX(ccx, cby + 94f, ccz, c.width - 20f, 56f, c.height - 26f, 14f, Color(0xFF8C532A), Color(0xFFC9965C))

        // Rounded Golden 3D Hay Bales (smooth 12-segment cylinders!)
        for ((hx, hz) in listOf(1435f to 855f, 1485f to 885f, 2115f to 1085f)) {
            val hy = ValleyHeightfield.heightAt(hx, hz, weather)
            scene.addCylinder(hx, hy, hz, 20f, 20f, 26f, 12, Color(0xFFE5BA4C), Color(0xFFF5D478))
        }

        // 3D Artisan Craft Station (Cheese Press, Mayo Churn, Wool Loom & Green Tea Vat!)
        val (ax, az) = WorldConfig.artisanStationPos
        val ay = ValleyHeightfield.heightAt(ax, az, weather)
        scene.addBeveledBed3D(ax, ay, az, 74f, 6f, 44f, 4f, Color(0xFF7D756C), Color(0xFFA69E92))
        scene.addBox(ax - 22f, ay + 6f, az - 4f, 22f, 24f, 18f, Color(0xFF8C562C), Color(0xFFB37A48))
        scene.addCylinder(ax - 22f, ay + 30f, az - 4f, 8f, 8f, 7f, 10, Color(0xFFF7CA44), Color(0xFFFFE57F))
        scene.addBox(ax, ay + 6f, az + 6f, 22f, 34f, 16f, Color(0xFF754723), Color(0xFFA86F3F))
        scene.addCylinder(ax, ay + 18f, az + 15f, 6.5f, 6.5f, 12f, 8, Color(0xFFFFB7C5), Color(0xFFFFF2F5))
        scene.addCylinder(ax + 22f, ay + 6f, az - 4f, 11f, 12f, 24f, 10, Color(0xFF9C5E34), Color(0xFF56B85C))
    }

    private fun addPastureFences3DMesh(scene: Scene3DCollector, weather: WeatherType) {
        val b = WorldConfig.pastureBounds
        val postCol = Color(0xFF7D4E2B)
        val railCol = Color(0xFFA87244)
        var x = b.left
        while (x <= b.right) {
            for (z in listOf(b.top, b.bottom)) {
                // Leave clean central walkway opening on north/south pasture fence
                if (z == b.top && x in 1510f..1610f) { x += 110f; continue }
                val py = ValleyHeightfield.heightAt(x, z, weather)
                scene.addCylinder(x, py, z, 5.2f, 4.6f, 30f, 7, postCol, Color(0xFFC48B58))
                if (x + 110f <= b.right && !(z == b.top && x in 1410f..1610f)) {
                    val midX = x + 55f
                    scene.addBox(midX, py + 20f, z, 110f, 4.5f, 4f, railCol, railCol, stroke = null)
                    scene.addBox(midX, py + 10f, z, 110f, 4.5f, 4f, railCol, railCol, stroke = null)
                }
            }
            x += 110f
        }
        var z = b.top + 110f
        while (z < b.bottom) {
            for (sideX in listOf(b.left, b.right)) {
                if (z in 1130f..1270f) continue // Leave main village avenue clear!
                val py = ValleyHeightfield.heightAt(sideX, z, weather)
                scene.addCylinder(sideX, py, z, 5.2f, 4.6f, 30f, 7, postCol, Color(0xFFC48B58))
                if (z + 110f <= b.bottom && !(z + 55f in 1130f..1270f)) {
                    val midZ = z + 55f
                    scene.addBox(sideX, py + 20f, midZ, 4f, 4.5f, 110f, railCol, railCol, stroke = null)
                    scene.addBox(sideX, py + 10f, midZ, 4f, 4.5f, 110f, railCol, railCol, stroke = null)
                }
            }
            z += 110f
        }
    }

    private fun addMarketStall3DMesh(
        scene: Scene3DCollector,
        r: Rect,
        stripeA: Color,
        stripeB: Color,
        weather: WeatherType
    ) {
        val cx = r.center.x
        val cz = r.center.y
        val baseY = ValleyHeightfield.heightAt(cx, cz, weather)
        val sx = r.width - 18f
        val sz = r.height - 28f
        val wallH = 114f
        val frontZ = cz + sz * 0.5f + 1f

        addGroundShadow(scene, cx, baseY + 1f, cz, sx * 0.56f, sz * 0.56f, wallH + 62f, weather, scene.isEvening)
        // Cut-stone plinth foundation + full-height timber cottage walls + pitched gable roof
        scene.addBeveledBed3D(cx, baseY, cz, sx + 12f, 16f, sz + 12f, 8f, Color(0xFF8C8478), Color(0xFFA69E92))
        scene.addBox(cx, baseY + 16f, cz, sx, wallH, sz, Color(0xFFF6E7CC), Color(0xFFE5D2B2))
        // Timber corner posts
        for (tx in listOf(cx - sx * 0.48f, cx + sx * 0.48f)) {
            scene.addBox(tx, baseY + 16f, frontZ, 9f, wallH, 5f, Color(0xFF7D4B28), Color(0xFF7D4B28))
        }
        // Pitched terracotta/accent roof over shop
        scene.addGableRoofX(cx, baseY + 16f + wallH, cz, sx, 64f, sz, overhang = 16f, roofColor = lerp(stripeA, Color(0xFF6B3E20), 0.35f), gableColor = Color(0xFFEEDAB8), specular = 0.25f)

        // Centered tall enterable wooden shop door with brass knob & glowing transom window!
        scene.addBox(cx, baseY + 12f, frontZ, 56f, 84f, 6f, Color(0xFF543018), Color(0xFF6B3E20))
        scene.addBox(cx, baseY + 14f, frontZ + 1f, 46f, 76f, 6f, Color(0xFF8C532A), Color(0xFFA86B3B), specular = 0.16f)
        scene.addBox(cx, baseY + 72f, frontZ + 2.5f, 34f, 13f, 3f, if (scene.isEvening) Color(0xFFFFDA73) else Color(0xFF9AD8F5), if (scene.isEvening) Color(0xFFFFEA94) else Color(0xFFD6F3FF), unlit = scene.isEvening, specular = 0.72f)
        scene.addCylinder(cx + 15f, baseY + 46f, frontZ + 5f, 3f, 3f, 3f, 6, SunGoldColor, SunGoldColor, specular = 0.85f)
        // Entry stone step pad
        scene.addBeveledBed3D(cx, baseY, frontZ + 16f, 62f, 5f, 20f, 3f, Color(0xFF7D7468), Color(0xFFB8AEA2))

        // Side shop display windows
        val winCol = if (scene.isEvening) Color(0xFFFFDA73) else Color(0xFF8AD4F2)
        for (wx in listOf(cx - sx * 0.30f, cx + sx * 0.30f)) {
            scene.addBox(wx, baseY + 46f, frontZ, 36f, 34f, 5f, winCol, winCol, stroke = Color(0xFF5D341B), unlit = scene.isEvening, specular = 0.8f)
            scene.addBox(wx, baseY + 62f, frontZ + 2.5f, 36f, 3f, 1.5f, Color(0xFF6B3E20), Color(0xFF6B3E20), stroke = null)
        }

        // Slanted Striped Awning Canopy above the doorway & windows
        val frontEdgeZ = frontZ + 32f
        val backEdgeZ = frontZ - 2f
        val stripes = 6
        val sw = (sx + 16f) / stripes
        val startX = cx - (sx + 16f) * 0.5f
        for (i in 0 until stripes) {
            val col = if (i % 2 == 0) stripeA else stripeB
            val x0 = startX + i * sw
            val x1 = x0 + sw
            scene.addQuad(
                Vec3(x0, baseY + 96f, frontEdgeZ),
                Vec3(x1, baseY + 96f, frontEdgeZ),
                Vec3(x1, baseY + 118f, backEdgeZ),
                Vec3(x0, baseY + 118f, backEdgeZ),
                color = col,
                strokeColor = Color(0x33301808),
                doubleSided = true,
                specular = 0.24f
            )
        }
        // Timber awning poles positioned at outer corners (keeping front door completely open!)
        scene.addCylinder(cx - sx * 0.48f, baseY + 2f, frontEdgeZ - 5f, 4f, 3.6f, 94f, 6, Color(0xFF6B4121), null)
        scene.addCylinder(cx + sx * 0.48f, baseY + 2f, frontEdgeZ - 5f, 4f, 3.6f, 94f, 6, Color(0xFF6B4121), null)
        scene.addBox(cx, baseY + 93f, frontEdgeZ - 1f, sx + 14f, 6f, 3f, stripeA, stripeB, stroke = null)
        scene.addBox(cx, baseY + 122f, frontZ + 3f, 96f, 18f, 4f, Color(0xFF7D4B28), Color(0xFFEBD29D))
        scene.addCylinder(cx - 42f, baseY + 76f, frontZ + 6f, 4.5f, 5.5f, 10f, 6, if (scene.isEvening) Color(0xFFFFE57F) else Color(0xFFD6EEF8), Color(0xFF3E352E), specular = 0.8f)

        // Side produce display baskets flanking the door cleanly (never blocking entry!)
        for ((bx, domeCol, hiCol) in listOf(
            Triple(cx - sx * 0.34f, Color(0xFFE03E32), Color(0xFFFF8F82)),
            Triple(cx + sx * 0.34f, Color(0xFF4CA84A), Color(0xFF8BE075))
        )) {
            scene.addBeveledBed3D(bx, baseY + 2f, frontZ + 18f, 28f, 18f, 20f, 3f, Color(0xFF8C5831), Color(0xFFB37B4B))
            scene.addSmoothDome3D(bx, baseY + 20f, frontZ + 18f, 11f, 8f, 10f, 2, 7, domeCol, hiCol, specular = 0.45f)
        }
    }

    private fun addVillageFountain3DMesh(scene: Scene3DCollector, weather: WeatherType, time: Float) {
        val (fx, fz) = WorldConfig.villageFountainPos
        val fy = ValleyHeightfield.heightAt(fx, fz, weather)
        // Stepped octagonal marble plinth + double-rimmed carved fountain pool
        scene.addCylinder(fx, fy + 1f, fz, 68f, 66f, 8f, 16, Color(0xFF9E9689), Color(0xFFC2B9AA), specular = 0.25f)
        scene.addCylinder(fx, fy + 8f, fz, 58f, 61f, 20f, 16, Color(0xFFB8B0A4), Color(0xFF4EC2EA), specular = 0.72f)
        scene.addRing3D(fx, fy + 28.4f, fz, 52f, 62f, 16, Color(0xFFE3DACB), unlit = false, depthBias = 35f, specular = 0.35f)
        // Fluted marble center pedestal + second water tier + brass finial spire
        scene.addCylinder(fx, fy + 26f, fz, 16f, 12f, 38f, 12, Color(0xFFD8D0C2), Color(0xFFD8D0C2), specular = 0.32f)
        scene.addCylinder(fx, fy + 60f, fz, 28f, 31f, 11f, 14, Color(0xFFCEC6B8), Color(0xFF6DD6F7), specular = 0.85f)
        scene.addCylinder(fx, fy + 70f, fz, 8f, 5f, 18f, 10, Color(0xFFE0D8CA), Color(0xFFF2C94C), specular = 0.65f)
        scene.addCone(fx, fy + 88f, fz, 7f, 12f, 8, Color(0xFFF2C94C), specular = 0.88f)

        val topP = scene.camera.project(fx, fy + 94f, fz)
        if (topP != null) {
            val s = topP.perspScale
            val jetStep = if (scene.isLowRam) 2 else 1
            scene.addCustom(topP.depth - 8f) {
                for (a in 0..7 step jetStep) {
                    val rad = a * (PI.toFloat() * 0.25f) + 0.25f
                    val landP = scene.camera.project(fx + cos(rad) * 38f, fy + 27f, fz + sin(rad) * 38f)
                    val apexP = scene.camera.project(fx + cos(rad) * 18f, fy + 104f + sin(time * 8f + a) * 4.5f, fz + sin(rad) * 18f)
                    if (landP != null && apexP != null) {
                        jetPathScratch.reset()
                        jetPathScratch.moveTo(topP.sx, topP.sy)
                        jetPathScratch.quadraticTo(apexP.sx, apexP.sy, landP.sx, landP.sy)
                        drawPath(jetPathScratch, Color(0xDDE4F9FF), style = Stroke((3.0f * s).coerceIn(1.5f, 4.5f), cap = StrokeCap.Round))
                    }
                }
            }
        }
    }

    private fun addNoticeboard3DMesh(scene: Scene3DCollector, weather: WeatherType) {
        val (nx, nz) = WorldConfig.noticeboardPos
        val ny = ValleyHeightfield.heightAt(nx, nz, weather)
        scene.addCylinder(nx - 22f, ny, nz, 4.5f, 4.5f, 46f, 6, Color(0xFF633B1D), Color(0xFF633B1D))
        scene.addCylinder(nx + 22f, ny, nz, 4.5f, 4.5f, 46f, 6, Color(0xFF633B1D), Color(0xFF633B1D))
        scene.addBeveledBed3D(nx, ny + 26f, nz, 62f, 38f, 9f, 4f, Color(0xFF945E34), Color(0xFFB37A48))
        scene.addBox(nx, ny + 30f, nz + 5f, 50f, 28f, 2f, Color(0xFFEBD5A4), Color(0xFFEBD5A4))
        // Pinned village flyers & red seal tacks
        scene.addBox(nx - 14f, ny + 35f, nz + 6.5f, 12f, 14f, 1f, Color(0xFFFFF8E8), Color(0xFFFFF8E8))
        scene.addBox(nx + 2f, ny + 33f, nz + 6.5f, 12f, 12f, 1f, Color(0xFFFFE7B8), Color(0xFFFFE7B8))
        scene.addBox(nx + 16f, ny + 36f, nz + 6.5f, 10f, 13f, 1f, Color(0xFFD6F3FF), Color(0xFFD6F3FF))
        scene.addGableRoofX(nx, ny + 64f, nz, 64f, 14f, 16f, 5f, Color(0xFF7D482A), Color(0xFF945E34))
    }

    private fun addEastGazebo3DMesh(scene: Scene3DCollector, weather: WeatherType) {
        val r = WorldConfig.eastGazeboRect
        val cx = r.center.x
        val cz = r.center.y
        val baseY = ValleyHeightfield.heightAt(cx, cz, weather)
        addGroundShadow(scene, cx, baseY + 1f, cz, 94f, 94f, 150f, weather, scene.isEvening)
        // Stepped timber deck + decorative outer ring bench + 6 lacquered columns + double-tier pagoda roof!
        scene.addCylinder(cx, baseY, cz, 102f, 98f, 10f, 14, Color(0xFF6B3E20), Color(0xFF9C693D))
        scene.addCylinder(cx, baseY + 10f, cz, 92f, 92f, 10f, 14, Color(0xFF8C5A32), Color(0xFFC28A54))
        scene.addRing3D(cx, baseY + 34f, cz, 66f, 76f, 12, Color(0xFF6B3E20), unlit = false, depthBias = 32f)
        for (ang in listOf(30f, 90f, 150f, 210f, 270f, 330f)) {
            val rad = ang * PI.toFloat() / 180f
            scene.addCylinder(cx + cos(rad) * 72f, baseY + 20f, cz + sin(rad) * 72f, 5.5f, 5f, 74f, 8, Color(0xFF9C3828), Color(0xFF9C3828))
        }
        // Scalloped double-tier pagoda roofs with curled jade eaves, hanging lanterns & golden spire!
        scene.addCylinder(cx, baseY + 88f, cz, 126f, 114f, 6f, 14, Color(0xFF21523E), Color(0xFF2F6F54))
        scene.addCone(cx, baseY + 92f, cz, 118f, 38f, 14, Color(0xFF2F6F54))
        scene.addCylinder(cx, baseY + 122f, cz, 86f, 76f, 5f, 14, Color(0xFF2B6B50), Color(0xFF3E8B6A))
        scene.addCone(cx, baseY + 125f, cz, 80f, 40f, 14, Color(0xFF3E8B6A))
        scene.addEllipsoid3D(cx, baseY + 165f, cz, 10f, 10f, 10f, 2, 7, Color(0xFFF2C94C), Color(0xFFFFEE9C), specular = 0.85f)
        scene.addCone(cx, baseY + 169f, cz, 9f, 22f, 8, Color(0xFFF2C94C), specular = 0.85f)
        scene.addCylinder(cx, baseY + 72f, cz, 6f, 6f, 12f, 6, if (scene.isEvening) Color(0xFFFFE57F) else Color(0xFFFFD8A8), Color(0xFF3B281B))
        if (!scene.isLowRam) {
            for (ang in listOf(30f, 150f, 270f)) {
                val rad = ang * PI.toFloat() / 180f
                val lx = cx + cos(rad) * 96f
                val lz = cz + sin(rad) * 96f
                scene.addCylinder(lx, baseY + 78f, lz, 4.2f, 4.8f, 10f, 6, if (scene.isEvening) Color(0xFFFFE078) else Color(0xFFFFC285), Color(0xFFC93E36))
            }
        }
    }

    private fun addGardenWell3DMesh(scene: Scene3DCollector, weather: WeatherType) {
        val (wx, wz) = WorldConfig.gardenWellPos
        val wy = ValleyHeightfield.heightAt(wx, wz, weather)
        scene.addCylinder(wx, wy, wz, 31f, 30f, 28f, 14, Color(0xFF9B9387), Color(0xFF3FA0CF), specular = 0.72f)
        scene.addRing3D(wx, wy + 28.5f, wz, 22f, 32f, 14, Color(0xFFBDB4A6), unlit = false, depthBias = 35f, specular = 0.25f)
        scene.addCylinder(wx - 24f, wy + 24f, wz, 3.8f, 3.5f, 46f, 6, Color(0xFF6B4121), Color(0xFF6B4121))
        scene.addCylinder(wx + 24f, wy + 24f, wz, 3.8f, 3.5f, 46f, 6, Color(0xFF6B4121), Color(0xFF6B4121))
        // Crank roller axle + hanging rope + oak bucket
        scene.addBox(wx, wy + 48f, wz, 52f, 5f, 5f, Color(0xFF7D4B28), Color(0xFFA66E3E))
        scene.addCylinder(wx, wy + 34f, wz, 1.5f, 1.5f, 14f, 5, Color(0xFFD6BA8A), null, stroke = null)
        scene.addCylinder(wx, wy + 28f, wz, 7f, 8.5f, 9f, 8, Color(0xFF8C5A32), Color(0xFF3FA0CF), specular = 0.65f)
        scene.addGableRoofX(wx, wy + 68f, wz, 58f, 30f, 46f, 8f, Color(0xFFB34C34), Color(0xFF7D4B28), specular = 0.26f)
    }

    private fun addPondDock3DMesh(scene: Scene3DCollector) {
        val d = WorldConfig.pondDockRect
        val cx = d.center.x
        val cz = d.center.y
        for (px in listOf(d.left + 12f, d.right - 12f)) {
            for (pz in listOf(d.top + 8f, d.bottom - 8f)) {
                scene.addCylinder(px, -22f, pz, 5.5f, 5.5f, 32f, 8, Color(0xFF4F2F17), Color(0xFF6B4121))
            }
        }
        scene.addBeveledBed3D(cx, 2f, cz, d.width, 8f, d.height, 4f, Color(0xFF8C5A32), Color(0xFFB57C4A))
    }

    private fun addScarecrow3DMesh(scene: Scene3DCollector, weather: WeatherType, windStrength: Float, time: Float) {
        val (sx, sz) = WorldConfig.scarecrowPos
        val sy = ValleyHeightfield.heightAt(sx, sz, weather)
        val sway = sin(time * 2.8f) * (1.5f + windStrength * 3f)
        scene.addCylinder(sx, sy, sz, 3.8f, 3.0f, 52f, 6, Color(0xFF6B4121), Color(0xFF6B4121))
        scene.addBox(sx + sway, sy + 32f, sz, 44f, 5f, 5f, Color(0xFF6B4121), Color(0xFF6B4121))
        // Straw wrist tufts protruding from sleeves
        scene.addEllipsoid3D(sx + sway - 23f, sy + 34f, sz, 4.5f, 3.2f, 3.2f, 2, 5, Color(0xFFEBD075))
        scene.addEllipsoid3D(sx + sway + 23f, sy + 34f, sz, 4.5f, 3.2f, 3.2f, 2, 5, Color(0xFFEBD075))
        // Denim patch tunic + bright crimson kerchief scarf + sackcloth smiling head
        scene.addCylinder(sx + sway, sy + 23f, sz, 11.8f, 8.6f, 23f, 8, Color(0xFF4E7CA8), Color(0xFF6394C2))
        scene.addCylinder(sx + sway, sy + 42f, sz, 9.5f, 8.2f, 4.5f, 8, Color(0xFFC93E36), Color(0xFFE05A4E), stroke = null)
        scene.addSmoothDome3D(sx + sway, sy + 45f, sz, 9.8f, 14f, 9.8f, 2, 8, Color(0xFFEAD4A4), Color(0xFFFFEBC2))
        // Cute stitched button eyes on scarecrow
        scene.addEllipsoid3D(sx + sway - 3.6f, sy + 52f, sz + 8.6f, 1.3f, 1.3f, 1.0f, 2, 5, Color(0xFF2B2118))
        scene.addEllipsoid3D(sx + sway + 3.6f, sy + 52f, sz + 8.6f, 1.3f, 1.3f, 1.0f, 2, 5, Color(0xFF2B2118))
        // Wide floppy straw hat brim + pointed crown
        scene.addCylinder(sx + sway, sy + 58f, sz, 21f, 20f, 2.2f, 10, Color(0xFFD9AE55), Color(0xFFF0CB6C))
        scene.addCone(sx + sway, sy + 59.5f, sz, 14.5f, 17f, 10, Color(0xFFE5BD5C))
    }

    private fun addCrossroadsSignpost3DMesh(scene: Scene3DCollector, sx: Float, sz: Float, weather: WeatherType) {
        val sy = ValleyHeightfield.heightAt(sx, sz, weather)
        scene.addCylinder(sx, sy, sz, 5.5f, 4.5f, 50f, 8, Color(0xFF633B1D), Color(0xFF8C5B32))
        scene.addSmoothDome3D(sx, sy + 49f, sz, 5.2f, 4.2f, 5.2f, 2, 7, Color(0xFF7D4B28), Color(0xFFB37A48))
        scene.addArrowSignX(sx - 4f, sy + 36f, sz, 34f, 9.5f, pointRight = true, sideColor = Color(0xFF9C693D), faceColor = Color(0xFFE3BE85))
        scene.addArrowSignX(sx + 4f, sy + 24f, sz + 1.5f, 30f, 8.8f, pointRight = false, sideColor = Color(0xFF8C5B32), faceColor = Color(0xFFD4AC74))
    }

    /**
     * Smooth 12-segment 3D Arched Wooden Bridge with stone shore abutments, plank joints & glowing corner lanterns!
     */
    private fun addArchedBridge3DMesh(
        scene: Scene3DCollector,
        topZ: Float,
        bottomZ: Float,
        cam: Camera3D,
        isEvening: Boolean,
        distScale: Float = 1f
    ) {
        val midZ = (topZ + bottomZ) * 0.5f
        val rcx = WorldConfig.riverCenterX(midZ)
        if (!cam.isVisibleXZ(rcx, midZ, 1550f * distScale, 210f)) return

        val spanHalf = 172f
        val widthZ = bottomZ - topZ
        val segments = if (scene.isLowRam) 8 else 12
        val segW = (spanHalf * 2f) / segments

        // Cut-stone shore abutments anchoring both ends cleanly into the footpaths!
        scene.addBeveledBed3D(rcx - spanHalf - 6f, -8f, midZ, 26f, 14f, widthZ + 12f, 6f, Color(0xFF7D766D), Color(0xFFB3ACA0), depthBias = 36f)
        scene.addBeveledBed3D(rcx + spanHalf + 6f, -8f, midZ, 26f, 14f, widthZ + 12f, 6f, Color(0xFF7D766D), Color(0xFFB3ACA0), depthBias = 36f)

        for (i in 0 until segments) {
            val x0 = rcx - spanHalf + i * segW
            val x1 = x0 + segW
            val mx = (x0 + x1) * 0.5f
            val frac = (1f - (abs(mx - rcx) / spanHalf)).coerceIn(0f, 1f)
            val deckY = 2f + sin(frac * PI.toFloat() * 0.5f) * 22f
            val plankTop = if (i % 2 == 0) Color(0xFFB57C4A) else Color(0xFFA86F3F)

            scene.addBox(mx, deckY - 8f, midZ, segW + 1.5f, 10f, widthZ, Color(0xFF7D4D26), plankTop, depthBias = 30f)

            if (i == 3 || i == 6 || i == 9) {
                scene.addCylinder(x0, -28f, topZ + 8f, 6.5f, 6f, deckY + 28f, 8, Color(0xFF523017), Color(0xFF523017))
                scene.addCylinder(x0, -28f, bottomZ - 8f, 6.5f, 6f, deckY + 28f, 8, Color(0xFF523017), Color(0xFF523017))
            }

            for (rz in listOf(topZ + 6f, bottomZ - 6f)) {
                val isCorner = i == 0 || i == segments - 1
                val postH = if (isCorner) 34f else 24f
                scene.addCylinder(x0, deckY + 2f, rz, 4.5f, 4f, postH, 6, Color(0xFF5D3418), Color(0xFFB37A48))
                scene.addBox(mx, deckY + 20f, rz, segW + 2f, 5f, 5f, Color(0xFF7D4B26), Color(0xFF9C6638), stroke = null)
                if (isCorner) {
                    val orbCol = if (isEvening) Color(0xFFFFE57F) else Color(0xFFDCEEF8)
                    scene.addCone(x0, deckY + 34f, rz, 7f, 10f, 6, orbCol)
                }
            }
        }
    }

    private fun addWindmill3DMesh(
        scene: Scene3DCollector,
        wx: Float,
        wz: Float,
        weather: WeatherType,
        time: Float,
        windStrength: Float
    ) {
        val baseY = ValleyHeightfield.heightAt(wx, wz, weather)
        addGroundShadow(scene, wx, baseY + 1f, wz, 46f, 46f, 195f, weather, scene.isEvening)
        // Cut-stone base plinth & timber doorway
        scene.addCylinder(wx, baseY, wz, 46f, 42f, 26f, 12, Color(0xFF8C8479), Color(0xFFB5ADA0))
        scene.addCylinder(wx, baseY + 26f, wz, 39f, 24f, 124f, 12, Color(0xFFF4E6CC), Color(0xFFDCC9AA))
        scene.addBox(wx, baseY + 16f, wz + 41f, 18f, 28f, 6f, Color(0xFF6B3E20), Color(0xFF8C5630))
        // Upper loft window
        val winCol = if (scene.isEvening) Color(0xFFFFD86B) else Color(0xFF9ACCE8)
        scene.addBox(wx, baseY + 86f, wz + 31f, 14f, 16f, 5f, Color(0xFF5D3418), winCol)
        // Steep terracotta conical roof + golden spire finial
        scene.addCone(wx, baseY + 150f, wz, 35f, 46f, 12, Color(0xFFC44636))
        scene.addCylinder(wx, baseY + 194f, wz, 2.5f, 1.5f, 14f, 6, Color(0xFFE0B44A), Color(0xFFFFE07D))

        val hubY = baseY + 134f
        val hubZ = wz + 31f
        // Rotating rotor hub + timber beams + canvas sails
        scene.addCylinder(wx, hubY - 4f, hubZ - 3f, 8f, 7f, 10f, 8, Color(0xFF5A341A), Color(0xFF8A542E))
        val spinRad = time * (0.75f + windStrength * 1.4f)
        for (k in 0..3) {
            val a = spinRad + k * (PI.toFloat() * 0.5f)
            val dx = cos(a)
            val dy = sin(a)
            val px = -dy
            val py = dx
            val v0 = Vec3(wx + dx * 10f, hubY + dy * 10f, hubZ)
            val v1 = Vec3(wx + dx * 88f, hubY + dy * 88f, hubZ)
            val v2 = Vec3(wx + dx * 88f + px * 23f, hubY + dy * 88f + py * 23f, hubZ)
            val v3 = Vec3(wx + dx * 18f + px * 23f, hubY + dy * 18f + py * 23f, hubZ)
            scene.addQuad(v0, v1, v2, v3, Color(0xF4FFF7E6), Color(0xFF7D4E2B), doubleSided = true)
            // Handcrafted timber cross-battens along each canvas sail
            for (rib in listOf(34f, 56f, 76f)) {
                val r0 = Vec3(wx + dx * rib, hubY + dy * rib, hubZ + 0.4f)
                val r1 = Vec3(wx + dx * rib + px * 23f, hubY + dy * rib + py * 23f, hubZ + 0.4f)
                val r2 = Vec3(wx + dx * (rib + 2f) + px * 23f, hubY + dy * (rib + 2f) + py * 23f, hubZ + 0.4f)
                val r3 = Vec3(wx + dx * (rib + 2f), hubY + dy * (rib + 2f), hubZ + 0.4f)
                scene.addQuad(r0, r1, r2, r3, Color(0xFF8C5A32), strokeColor = null, doubleSided = true)
            }
            // Timber main spar rib
            val s0 = Vec3(wx + dx * 4f - px * 2f, hubY + dy * 4f - py * 2f, hubZ + 0.7f)
            val s1 = Vec3(wx + dx * 90f - px * 2f, hubY + dy * 90f - py * 2f, hubZ + 0.7f)
            val s2 = Vec3(wx + dx * 90f + px * 2f, hubY + dy * 90f + py * 2f, hubZ + 0.7f)
            val s3 = Vec3(wx + dx * 4f + px * 2f, hubY + dy * 4f + py * 2f, hubZ + 0.7f)
            scene.addQuad(s0, s1, s2, s3, Color(0xFF6B3E20), strokeColor = null, doubleSided = true)
        }
    }

    private fun addLampPost3DMesh(scene: Scene3DCollector, lamp: WorldConfig.LampPost, weather: WeatherType, isEvening: Boolean) {
        val ly = ValleyHeightfield.heightAt(lamp.x, lamp.y, weather)
        // Stepped stone plinth base + ornamental cast-iron post & collar ring
        scene.addCylinder(lamp.x, ly, lamp.y, 10.5f, 9.0f, 7f, 8, Color(0xFF7D766D), Color(0xFFB3ACA0))
        scene.addCylinder(lamp.x, ly + 7f, lamp.y, 5.8f, 3.2f, 57f, 8, Color(0xFF3E3B39), Color(0xFF595450))
        scene.addCylinder(lamp.x, ly + 42f, lamp.y, 5.2f, 5.2f, 3.5f, 8, Color(0xFF595450), Color(0xFF7D7770), stroke = null)
        // Lantern tray, glowing glass globe & scalloped iron cap with finial tip
        val bulbCol = if (isEvening) Color(0xFFFFE57F) else Color(0xFFDCEEF8)
        scene.addCylinder(lamp.x, ly + 60f, lamp.y, 8.8f, 6.2f, 4f, 6, Color(0xFF2B2928), Color(0xFF3E3B39))
        scene.addCylinder(lamp.x, ly + 64f, lamp.y, 6.8f, 9.6f, 14f, 6, bulbCol, Color(0xFFFFF6C7), specular = 0.85f)
        scene.addCone(lamp.x, ly + 78f, lamp.y, 13.5f, 10f, 6, Color(0xFF2B2928))
        scene.addEllipsoid3D(lamp.x, ly + 88.5f, lamp.y, 2.2f, 2.6f, 2.2f, 2, 5, Color(0xFFD6A840), specular = 0.85f)
        if (isEvening) {
            val proj = scene.camera.project(lamp.x, ly + 68f, lamp.y)
            if (proj != null) {
                val r = 75f * proj.perspScale
                scene.addCustom(proj.depth - 4f) {
                    if (scene.isLowRam) {
                        drawCircle(Color(0x2EFFD666), r * 0.72f, Offset(proj.sx, proj.sy))
                    } else {
                        drawCircle(
                            brush = Brush.radialGradient(listOf(Color(0x55FFD666), Color.Transparent), Offset(proj.sx, proj.sy), r),
                            radius = r,
                            center = Offset(proj.sx, proj.sy)
                        )
                    }
                }
            }
        }
    }

    /**
     * Multi-lobe sculpted 3D granite/mossy boulder cluster with impact shudder when struck by Pickaxe!
     */
    private fun addRock3DMesh(
        scene: Scene3DCollector,
        rock: WorldConfig.RockProp,
        weather: WeatherType,
        hitShakeTimer: Float,
        hitShakeX: Float,
        hitShakeY: Float,
        time: Float
    ) {
        val isShaking = hitShakeTimer > 0f && hypot(rock.x - hitShakeX, rock.y - hitShakeY) < rock.radius + 32f
        val shakeOx = if (isShaking) sin(time * 58f) * (hitShakeTimer * 24f) else 0f
        val rx = rock.x + shakeOx
        val ry = ValleyHeightfield.heightAt(rock.x, rock.y, weather)
        val r = rock.radius
        val baseCol = if (rock.mossy) Color(0xFF687A65) else Color(0xFF7D7870)
        val topCol = if (rock.mossy) Color(0xFF629C4E) else Color(0xFFB3ACA0)
        val rockSpec = if (rock.mossy) 0.16f else 0.34f
        scene.addSmoothDome3D(rx, ry - 2f, rock.y, r * 1.05f, r * 0.85f, r * 0.92f, 3, 10, baseCol, topCol, specular = rockSpec)
        scene.addSmoothDome3D(rx + r * 0.55f, ry - 2f, rock.y + r * 0.25f, r * 0.58f, r * 0.48f, r * 0.55f, 2, 8, baseCol, Color(0xFFA69E92), specular = rockSpec)
        scene.addSmoothDome3D(rx - r * 0.48f, ry - 2f, rock.y - r * 0.22f, r * 0.46f, r * 0.36f, r * 0.44f, 2, 8, baseCol, topCol, specular = rockSpec * 0.8f)
        if (rock.mossy && !scene.isLowRam) {
            scene.addSmoothDome3D(rx - r * 0.62f, ry - 1f, rock.y + r * 0.58f, r * 0.28f, r * 0.22f, r * 0.26f, 2, 6, Color(0xFF4CA84A), Color(0xFF8BE075))
        }
    }

    /**
     * High-Detail 3D Trees with tapered root-flared trunks, overlapping multi-dome foliage & Axe hit-shake!
     */
    private fun addTree3DMesh(
        scene: Scene3DCollector,
        tree: WorldConfig.TreeSpot,
        season: Season,
        weather: WeatherType,
        windStrength: Float,
        time: Float,
        hitShakeTimer: Float,
        hitShakeX: Float,
        hitShakeY: Float
    ) {
        val ty = ValleyHeightfield.heightAt(tree.x, tree.y, weather)
        val r = tree.canopyRadius
        val isShaking = hitShakeTimer > 0f && hypot(tree.x - hitShakeX, tree.y - hitShakeY) < 42f
        val chopSway = if (isShaking) sin(time * 52f) * (hitShakeTimer * 36f) else 0f
        val sway = sin(time * 2.1f + tree.x * 0.008f) * (3f + windStrength * 7.5f) + chopSway

        addGroundShadow(scene, tree.x + sway * 0.4f, ty + 0.8f, tree.y, r * 0.72f, r * 0.72f, 95f, weather, scene.isEvening)

        // Tapered 10-segment trunk + wide root flare base + organic branching roots
        scene.addCylinder(tree.x, ty - 2f, tree.y, 17f, 11f, 14f, 10, Color(0xFF563218), null, stroke = null)
        scene.addCylinder(tree.x, ty + 10f, tree.y, 11.5f, 8.5f, 36f, 10, Color(0xFF734828), Color(0xFF5C381D), stroke = null)
        if (!scene.isLowRam) {
            for (ra in listOf(0.3f, 2.4f, 4.5f)) {
                scene.addOrientedLimb(
                    Vec3(tree.x, ty + 9f, tree.y),
                    Vec3(tree.x + cos(ra) * 20f, ty - 1.5f, tree.y + sin(ra) * 20f),
                    5.2f, 2.6f, 5, Color(0xFF5C381D), Color(0xFF734828)
                )
            }
        }

        if (tree.kind == WorldConfig.TreeKind.PINE) {
            val pineCol = when (season) {
                Season.GUGUR -> Color(0xFF3A7348)
                Season.DINGIN -> Color(0xFF2B6148)
                else -> Color(0xFF2B6E3E)
            }
            val isSnowy = season == Season.DINGIN || ty > 140f
            scene.addCone(tree.x + sway * 0.35f, ty + 28f, tree.y, r * 0.94f, 48f, 10, pineCol, stroke = null, specular = 0.14f)
            scene.addCone(tree.x + sway * 0.60f, ty + 54f, tree.y, r * 0.76f, 44f, 10, lerp(pineCol, Color(0xFF4CA855), 0.18f), stroke = null, specular = 0.18f)
            scene.addCone(tree.x + sway * 0.82f, ty + 78f, tree.y, r * 0.56f, 40f, 10, lerp(pineCol, Color(0xFF66BD64), 0.30f), stroke = null, specular = 0.22f)
            val topCol = if (isSnowy) Color(0xFFF2F9FF) else lerp(pineCol, Color(0xFF7CD16B), 0.38f)
            scene.addCone(tree.x + sway, ty + 98f, tree.y, r * 0.36f, 34f, 10, topCol, stroke = null, specular = if (isSnowy) 0.45f else 0.28f)
            return
        }

        val (baseLeaf, topLeaf) = when {
            tree.kind == WorldConfig.TreeKind.SAKURA && season == Season.SEMI ->
                Pair(Color(0xFFE582A0), Color(0xFFFFD6E4))
            season == Season.GUGUR ->
                Pair(Color(0xFFCC5F26), Color(0xFFF7B94E))
            season == Season.DINGIN ->
                Pair(Color(0xFF9CBAD1), Color(0xFFF4FAFF))
            else ->
                Pair(Color(0xFF337D3B), Color(0xFF74C75C))
        }

        // Overlapping Smooth 3D Volumetric Canopy Domes with sunlit specular leaf sheen!
        scene.addSmoothDome3D(tree.x + sway * 0.5f, ty + 36f, tree.y, r * 0.94f, r * 0.72f, r * 0.90f, 3, 10, baseLeaf, topLeaf, specular = 0.18f)
        scene.addSmoothDome3D(tree.x - r * 0.38f + sway * 0.7f, ty + 48f, tree.y + r * 0.24f, r * 0.58f, r * 0.48f, r * 0.56f, 2, 8, baseLeaf, topLeaf, specular = 0.22f)
        scene.addSmoothDome3D(tree.x + r * 0.38f + sway * 0.7f, ty + 50f, tree.y - r * 0.18f, r * 0.56f, r * 0.48f, r * 0.56f, 2, 8, baseLeaf, topLeaf, specular = 0.22f)
        if (!scene.isLowRam) {
            scene.addSmoothDome3D(tree.x + sway * 0.8f, ty + 45f, tree.y - r * 0.36f, r * 0.52f, r * 0.44f, r * 0.50f, 2, 7, lerp(baseLeaf, Color.Black, 0.08f), topLeaf, specular = 0.18f)
        }
        scene.addSmoothDome3D(tree.x + sway * 0.95f, ty + 68f, tree.y, r * 0.60f, r * 0.48f, r * 0.58f, 2, 9, lerp(baseLeaf, topLeaf, 0.35f), topLeaf, specular = 0.28f)

        if (tree.kind == WorldConfig.TreeKind.ORCHARD && season != Season.DINGIN) {
            for (ang in listOf(20f, 105f, 195f, 285f)) {
                val rad = ang * PI.toFloat() / 180f
                val ap = scene.camera.project(tree.x + sway * 0.7f + cos(rad) * r * 0.78f, ty + 54f, tree.y + sin(rad) * r * 0.78f)
                if (ap != null) {
                    val ar = (5.5f * ap.perspScale).coerceIn(2f, 9f)
                    scene.addCustom(ap.depth - 6f) {
                        drawCircle(Color(0xFFE0352B), ar, Offset(ap.sx, ap.sy))
                        drawCircle(Color.White.copy(alpha = 0.78f), ar * 0.34f, Offset(ap.sx - ar * 0.28f, ap.sy - ar * 0.28f))
                    }
                }
            }
        }

        // Fallen blossom petals & gently drifting tree petals/leaves
        if ((tree.kind == WorldConfig.TreeKind.SAKURA && season == Season.SEMI) || season == Season.GUGUR) {
            val petalCol = if (tree.kind == WorldConfig.TreeKind.SAKURA && season == Season.SEMI) Color(0xCCFFB8CF) else Color(0xCCE68A2E)
            for (k in 0..3) {
                val pa = k * 1.55f + (tree.x * 0.03f)
                val px = tree.x + cos(pa) * r * 0.65f
                val pz = tree.y + sin(pa) * r * 0.55f
                val py = ValleyHeightfield.heightAt(px, pz, weather) + 1.2f
                scene.addDisk3D(px, py, pz, 5.5f, 4f, 6, petalCol, depthBias = 92f)
            }
            // Gently falling blossom/leaf mote beneath crown
            val driftP = (time * 0.35f + tree.x * 0.01f) % 1f
            val fp = scene.camera.project(
                tree.x + sin(time * 2.1f + tree.y) * r * 0.55f,
                ty + 54f - driftP * 44f,
                tree.y + cos(time * 1.6f + tree.x) * r * 0.4f
            )
            if (fp != null) {
                val pr = (3.4f * fp.perspScale).coerceIn(1.3f, 5.5f)
                scene.addCustom(fp.depth - 4f) {
                    drawOval(petalCol, Offset(fp.sx - pr, fp.sy - pr * 0.6f), Size(pr * 2f, pr * 1.2f))
                }
            }
        }
    }

    /**
     * Smooth Elliptical Directional Ground Shadow projected away from the 3D sun!
     */
    private fun addGroundShadow(
        scene: Scene3DCollector,
        cx: Float,
        baseY: Float,
        cz: Float,
        halfW: Float,
        halfD: Float,
        objHeight: Float,
        weather: WeatherType,
        isEvening: Boolean
    ) {
        val alpha = when {
            weather == WeatherType.BADAI -> 0.08f
            weather == WeatherType.HUJAN -> 0.14f
            isEvening -> 0.16f
            else -> 0.24f
        }
        val sd = scene.sunDir
        val stretch = (objHeight / sd.y.coerceAtLeast(0.28f)).coerceIn(24f, 150f) * 0.42f
        val ox = -sd.x * stretch * 0.55f
        val oz = -sd.z * stretch * 0.55f

        scene.addDisk3D(
            cx = cx + ox,
            y = baseY,
            cz = cz + oz,
            rx = halfW * 1.15f + abs(ox) * 0.4f,
            rz = halfD * 1.15f + abs(oz) * 0.4f,
            segments = 14,
            color = Color(0xFF1A2218).copy(alpha = alpha),
            unlit = true,
            depthBias = 82f
        )
    }

    /**
     * Sculpted Natural Granite Boulder Mine Cave Arch + Iron Ore Cart Rails!
     */
    private fun addMineEntrance3DMesh(scene: Scene3DCollector, weather: WeatherType, isEvening: Boolean) {
        val (mx, mz) = WorldConfig.mineEntrancePos
        val baseY = ValleyHeightfield.heightAt(mx, mz + 18f, weather)

        // Organic layered 3D granite boulder arch instead of sharp giant boxes!
        scene.addSmoothDome3D(mx, baseY - 6f, mz - 38f, 96f, 98f, 68f, 4, 12, Color(0xFF5D656B), Color(0xFF5E944B))
        scene.addSmoothDome3D(mx - 62f, baseY - 4f, mz - 14f, 48f, 74f, 44f, 3, 10, Color(0xFF6E777F), Color(0xFF7FA362))
        scene.addSmoothDome3D(mx + 62f, baseY - 4f, mz - 14f, 48f, 74f, 44f, 3, 10, Color(0xFF6E777F), Color(0xFF7FA362))

        // Dark shadowed mine cave portal interior
        scene.addBox(mx, baseY, mz - 14f, 74f, 62f, 26f, Color(0xFF1A1717), Color(0xFF24201E), unlit = true)

        // Heavy timber mine shaft frame
        scene.addCylinder(mx - 40f, baseY, mz + 6f, 7.5f, 7f, 70f, 8, Color(0xFF6B4222), Color(0xFF8C5B32))
        scene.addCylinder(mx + 40f, baseY, mz + 6f, 7.5f, 7f, 70f, 8, Color(0xFF6B4222), Color(0xFF8C5B32))
        scene.addBeveledBed3D(mx, baseY + 64f, mz + 6f, 104f, 13f, 18f, 5f, Color(0xFF7C4E28), Color(0xFF9C693D))

        // Glowing mine lantern
        scene.addCylinder(mx + 40f, baseY + 46f, mz + 16f, 5f, 6f, 12f, 6, Color(0xFFFFE07A), Color(0xFF3E352E))
        val lanternProj = scene.camera.project(mx + 40f, baseY + 52f, mz + 16f)
        if (lanternProj != null) {
            val glowR = (if (isEvening) 74f else 42f) * lanternProj.perspScale
            scene.addCustom(lanternProj.depth - 4f) {
                if (scene.isLowRam) {
                    drawCircle(Color(0x30FFCC55), glowR * 0.72f, Offset(lanternProj.sx, lanternProj.sy))
                } else {
                    drawCircle(
                        brush = Brush.radialGradient(listOf(Color(0x55FFCC55), Color.Transparent), Offset(lanternProj.sx, lanternProj.sy), glowR),
                        radius = glowR,
                        center = Offset(lanternProj.sx, lanternProj.sy)
                    )
                }
            }
        }

        // Steel minecart rails leading out of the cave + Ore Cart with wheels!
        scene.addBox(mx - 12f, baseY + 1f, mz + 24f, 3f, 2f, 76f, Color(0xFF5D666E), Color(0xFF87939E), stroke = null)
        scene.addBox(mx + 12f, baseY + 1f, mz + 24f, 3f, 2f, 76f, Color(0xFF5D666E), Color(0xFF87939E), stroke = null)
        for (tieZ in listOf(0f, 18f, 36f, 54f)) {
            scene.addBox(mx, baseY + 0.5f, mz + tieZ, 34f, 2f, 5f, Color(0xFF6B4222), Color(0xFF8C5B32), stroke = null)
        }
        scene.addBeveledBed3D(mx - 66f, baseY + 5f, mz + 32f, 34f, 20f, 24f, 5f, Color(0xFF5D4037), Color(0xFF7D584B))
        scene.addSmoothDome3D(mx - 66f, baseY + 25f, mz + 32f, 13f, 10f, 10f, 2, 8, Color(0xFFD67C43), Color(0xFFF5C842))
        for (wx in listOf(mx - 76f, mx - 56f)) {
            scene.addCylinder(wx, baseY + 1f, mz + 44f, 5f, 5f, 3f, 8, Color(0xFF2B2E33), Color(0xFF4F555E))
        }
    }

    private fun addCloudShadowsAndLampPools3D(scene: Scene3DCollector, state: GameWorldUiState, isEvening: Boolean) {
        val cam = scene.camera
        val t = state.worldTime
        val weather = state.weather

        // Soft drifting cloud shadows rolling over the sunny meadow! (Skip on LOW_RAM)
        if (!scene.isLowRam && !isEvening && weather != WeatherType.HUJAN && weather != WeatherType.BADAI) {
            val speed = 28f + state.windStrength * 34f
            for (i in 0..4) {
                val cx = ((cam.target.x - 950f) + ((i * 580f + t * speed) % 2100f))
                val cz = cam.target.z + ((i % 3) - 1) * 340f + sin(i * 2.1f) * 120f
                val gy = ValleyHeightfield.heightAt(cx, cz, weather, state.riverFloodLevel) + 1.5f
                scene.addDisk3D(
                    cx = cx,
                    y = gy,
                    cz = cz,
                    rx = 165f + (i % 2) * 45f,
                    rz = 105f + (i % 2) * 30f,
                    segments = scene.lodSegs(12),
                    color = Color(0x1C0E1D2B),
                    unlit = true,
                    depthBias = 88f
                )
            }
        }

        // Warm amber ground light pools under Street Lamps & Farmhouse Porch during dusk/night!
        if (isEvening) {
            val lampRange = if (scene.isLowRam) 980f else 1350f
            for (lamp in WorldConfig.lampPosts) {
                if (cam.isVisibleXZ(lamp.x, lamp.y, lampRange, 90f)) {
                    val ly = ValleyHeightfield.heightAt(lamp.x, lamp.y, weather) + 1.8f
                    scene.addDisk3D(lamp.x, ly, lamp.y, 76f, 76f, scene.lodSegs(12), Color(0x36FFD466), unlit = true, depthBias = 68f)
                }
            }
            val (fx, fz) = WorldConfig.farmhouseDoor
            if (cam.isVisibleXZ(fx, fz, lampRange, 100f)) {
                val fy = ValleyHeightfield.heightAt(fx, fz, weather) + 1.8f
                scene.addDisk3D(fx, fy, fz + 18f, 92f, 78f, scene.lodSegs(12), Color(0x38FFD466), unlit = true, depthBias = 68f)
            }
        }
    }

    private fun addFestivalArches3DMesh(scene: Scene3DCollector, weather: WeatherType, time: Float) {
        val (px, pz) = WorldConfig.villageFountainPos
        val fy = ValleyHeightfield.heightAt(px, pz, weather)
        val lanternCols = listOf(Color(0xFFE53935), Color(0xFFFFCA28), Color(0xFF43A047), Color(0xFF29B6F6))

        // Festive Bundaran lantern bunting ring around the plaza!
        val ringR = 232f
        val posts = 8
        for (i in 0 until posts) {
            val a0 = i * (2f * PI.toFloat() / posts) + 0.38f
            val a1 = (i + 1) * (2f * PI.toFloat() / posts) + 0.38f
            val x0 = px + cos(a0) * ringR
            val z0 = pz + sin(a0) * ringR
            val x1 = px + cos(a1) * ringR
            val z1 = pz + sin(a1) * ringR
            scene.addCylinder(x0, fy + 2f, z0, 4.5f, 4f, 68f, 6, Color(0xFFC93E30), Color(0xFFF5C842))
            scene.addEllipsoid3D(x0, fy + 74f, z0, 6.5f, 8.5f, 6.5f, 2, 6, lanternCols[i % lanternCols.size])

            // Hanging festive pennant triangle midway between posts
            val mx = (x0 + x1) * 0.5f
            val mz = (z0 + z1) * 0.5f
            val sway = sin(time * 3f + i) * 3f
            scene.addQuad(
                Vec3(x0, fy + 66f, z0),
                Vec3(x1, fy + 66f, z1),
                Vec3(x1, fy + 63f, z1),
                Vec3(x0, fy + 63f, z0),
                Color(0xFF6B3E20),
                doubleSided = true
            )
            scene.addTri(
                Vec3(mx - 12f, fy + 64f, mz),
                Vec3(mx + 12f, fy + 64f, mz),
                Vec3(mx + sway, fy + 48f, mz),
                lanternCols[(i + 1) % lanternCols.size],
                doubleSided = true
            )
        }
    }

    private val SunGoldColor = Color(0xFFF4C542)
}
