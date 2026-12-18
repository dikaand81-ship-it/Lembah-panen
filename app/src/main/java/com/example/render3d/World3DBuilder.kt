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

    /**
     * Draws the 360° 3D Sky Dome, glowing moving Sun/Moon, drifting clouds, and panoramic misty mountains!
     */
    fun DrawScope.drawSkyDome3D(state: GameWorldUiState, camera: Camera3D) {
        val w = size.width
        val h = size.height
        val weather = state.weather
        val m = state.minuteOfDay
        val t = state.worldTime
        val horizonY = camera.horizonScreenY().coerceIn(h * 0.08f, h * 0.45f)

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

        // Subtle twinkling stars at dusk/night
        if (m >= 1090 && weather != WeatherType.BADAI && weather != WeatherType.HUJAN) {
            for (i in 0..28) {
                val sx = ((i * 197f - camera.yawRad * 260f) % w + w) % w
                val sy = (i * 47f) % (horizonY * 0.85f).coerceAtLeast(30f)
                val tw = 0.4f + 0.6f * abs(sin(t * 2.5f + i))
                drawCircle(Color(0xFFFFF8D6).copy(alpha = tw), 1.8f + (i % 2) * 0.8f, Offset(sx, sy))
            }
        }

        // Glowing 3D Sun / Moon positioned accurately by time of day & camera orbit yaw!
        val dayFrac = ((m - 360f) / 840f).coerceIn(0f, 1f)
        val sunAzimuth = -0.9f + dayFrac * 1.8f - camera.yawRad
        val sunX = w * 0.5f + sin(sunAzimuth) * w * 0.46f
        val sunY = horizonY - sin(dayFrac * PI.toFloat()) * (horizonY * 0.72f) - 14f
        if (weather != WeatherType.BADAI && cos(sunAzimuth) > -0.25f) {
            val isMoon = m >= 1130
            val orbColor = if (isMoon) Color(0xFFF5F8FF) else if (m >= 970) Color(0xFFFFB259) else Color(0xFFFFF3B0)
            drawCircle(
                brush = Brush.radialGradient(listOf(orbColor.copy(alpha = 0.55f), Color.Transparent), Offset(sunX, sunY), 76f),
                radius = 76f,
                center = Offset(sunX, sunY)
            )
            drawCircle(orbColor, if (isMoon) 19f else 24f, Offset(sunX, sunY))
        }

        // Drifting 3D volumetric horizon clouds rotating cleanly with camera yaw!
        val cloudCol = if (weather == WeatherType.BADAI || weather == WeatherType.HUJAN) Color(0xBB7F90A0) else Color(0xE8FFFDF8)
        for (i in 0..9) {
            val cx = (((i * 215f + t * (10f + state.windStrength * 14f) - camera.yawRad * 320f) % (w + 220f)) + (w + 220f)) % (w + 220f) - 110f
            val cy = (horizonY * 0.25f + (i % 3) * 26f).coerceAtLeast(22f)
            drawCircle(cloudCol, 30f, Offset(cx, cy))
            drawCircle(cloudCol, 22f, Offset(cx - 26f, cy + 7f))
            drawCircle(cloudCol, 24f, Offset(cx + 28f, cy + 6f))
        }

        // Panoramic 360° distant misty mountain silhouette ring behind the 3D terrain!
        val mountainPath = Path().apply {
            moveTo(0f, horizonY + 180f)
            var sx = 0f
            while (sx <= w + 40f) {
                val angle = (sx / w) * 2.2f + camera.yawRad * 1.15f
                val peak = sin(angle * 3.1f) * 38f + cos(angle * 6.7f) * 18f + sin(angle * 1.5f) * 24f
                lineTo(sx, horizonY + 34f - peak)
                sx += 28f
            }
            lineTo(w + 40f, horizonY + 200f)
            close()
        }
        val mtnColor = when {
            m >= 1120 -> Color(0xFF283A56)
            state.season == Season.DINGIN -> Color(0xFF89A8BF)
            state.season == Season.GUGUR -> Color(0xFF7D9372)
            weather == WeatherType.BADAI -> Color(0xFF475C6B)
            else -> Color(0xFF63A189)
        }
        drawPath(
            mountainPath,
            brush = Brush.verticalGradient(
                colors = if (state.season == Season.DINGIN && m < 1120) {
                    listOf(Color(0xFFF2F9FF), mtnColor, lerp(mtnColor, skyHorizon, 0.45f))
                } else {
                    listOf(mtnColor, lerp(mtnColor, skyHorizon, 0.45f))
                },
                startY = horizonY - 40f,
                endY = horizonY + 140f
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

        val step = 88f
        val range = 1420f
        val minX = (((cam.target.x - range) / step).toInt() * step).coerceAtLeast(-220f)
        val maxX = (((cam.target.x + range) / step).toInt() * step).coerceAtMost(WorldConfig.WORLD_W + 220f)
        val minZ = (((cam.target.z - range) / step).toInt() * step).coerceAtLeast(-180f)
        val maxZ = (((cam.target.z + range) / step).toInt() * step).coerceAtMost(WorldConfig.WORLD_H + 220f)

        val flood = state.riverFloodLevel.coerceIn(0f, 1f)

        var gz = minZ
        while (gz < maxZ) {
            var gx = minX
            while (gx < maxX) {
                val x0 = gx
                val x1 = gx + step
                val z0 = gz
                val z1 = gz + step
                val mx = (x0 + x1) * 0.5f
                val mz = (z0 + z1) * 0.5f

                val dCam = hypot(mx - cam.target.x, mz - cam.target.z)
                if (dCam <= range * 1.15f) {
                    val h00 = ValleyHeightfield.heightAt(x0, z0, weather, flood)
                    val h10 = ValleyHeightfield.heightAt(x1, z0, weather, flood)
                    val h11 = ValleyHeightfield.heightAt(x1, z1, weather, flood)
                    val h01 = ValleyHeightfield.heightAt(x0, z1, weather, flood)

                    val cA = sampleSmoothGroundColor(
                        (x0 + x1 + x1) / 3f, (z0 + z1 + z1) / 3f,
                        (h01 + h11 + h10) / 3f, season, grassWet, riverBedColor, rockCliffColor
                    )
                    val cB = sampleSmoothGroundColor(
                        (x0 + x0 + x1) / 3f, (z0 + z1 + z0) / 3f,
                        (h01 + h10 + h00) / 3f, season, grassWet, riverBedColor, rockCliffColor
                    )

                    val v00 = Vec3(x0, h00, z0)
                    val v10 = Vec3(x1, h10, z0)
                    val v11 = Vec3(x1, h11, z1)
                    val v01 = Vec3(x0, h01, z1)

                    // Smooth triangulated terrain with ZERO wireframe grid lines!
                    scene.addTri(v01, v11, v10, color = cA, strokeColor = null, depthBias = 128f)
                    scene.addTri(v01, v10, v00, color = cB, strokeColor = null, depthBias = 128f)
                }
                gx += step
            }
            gz += step
        }

        // Smooth organic roads, cobblestone plaza & mud wallow overlays (never blocky squares!)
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
        // 1. Sunken river & pond beds blend smoothly into sandy earth
        if (h < -6f) {
            val t = ((-6f - h) / 14f).coerceIn(0f, 1f)
            return lerp(grassBase, riverBedColor, t)
        }

        // 2. Smooth multi-octave natural meadow color variation (no abrupt threshold edges!)
        val n1 = sin(wx * 0.0038f + wz * 0.0015f) * 0.5f + 0.5f
        val n2 = cos(wz * 0.0046f - wx * 0.0019f) * 0.5f + 0.5f
        val blend = (n1 * 0.6f + n2 * 0.4f).coerceIn(0f, 1f)
        var col = if (season == Season.DINGIN) {
            lerp(Color(0xFFC2D7E8), Color(0xFFF5FAFF), blend)
        } else {
            lerp(lerp(grassBase, Color(0xFF3E7835), 0.18f), lerp(grassBase, Color(0xFFA0E072), 0.25f), blend)
        }

        // 3. Mountain slopes blend grass -> granite cliff rock -> snow-capped alpine summit!
        if (h > 65f) {
            val rockT = ((h - 65f) / 115f).coerceIn(0f, 1f)
            col = lerp(col, rockCliffColor, rockT * 0.85f)
        }
        if (h > 195f) {
            val snowT = ((h - 195f) / 95f).coerceIn(0f, 1f)
            col = lerp(col, Color(0xFFF2F9FF), snowT)
        }
        return col
    }

    private fun addSmoothPathsAndPlaza3D(scene: Scene3DCollector, state: GameWorldUiState) {
        val cam = scene.camera
        val weather = state.weather
        val season = state.season
        val isRaining = weather == WeatherType.HUJAN || weather == WeatherType.BADAI

        val pathCol = when {
            season == Season.DINGIN -> Color(0xFFC7D4DF)
            isRaining -> Color(0xFF9C7F58)
            else -> Color(0xFFD8BC8A)
        }
        val pathEdgeCol = lerp(pathCol, Color(0xFF8C6B42), 0.28f)

        // Smooth curved spline ribbons for Harvest Moon village footpaths
        val roadSplines = listOf(
            // Homestead door -> South to Farm & East to Main Avenue
            listOf(440f to 735f, 440f to 790f, 650f to 805f, 1020f to 830f, 1265f to 1010f, 1340f to 1190f),
            // Main East-West Valley Avenue across North Bridge -> Village Fountain -> East Gazebo
            listOf(
                1340f to 1195f, 1950f to 1205f, 2460f to 1208f, 2870f to 1208f,
                3260f to 1225f, 3520f to 1260f, 3980f to 1235f, 4460f to 1230f
            ),
            // East Gazebo trail curving up toward Mountain Lake & Waterfall!
            listOf(4680f to 1230f, 5040f to 1320f, 5360f to 1430f, 5490f to 1465f),
            // Mountain Switchback Trail from Waterfall Lake up to Summit Shrine!
            listOf(5580f to 1290f, 5760f to 1080f, 6010f to 880f, 6240f to 705f),
            // Village North-South Avenue (Pak Bima -> Fountain -> Pak Darma -> South Road)
            listOf(3380f to 985f, 3520f to 1120f, 3520f to 1560f, 3720f to 1760f, 3550f to 2120f, 3480f to 2350f),
            // South Scenic Road (South Lily Pond -> South Bridge -> South Shrine)
            listOf(1280f to 2360f, 1950f to 2355f, 2450f to 2355f, 2940f to 2355f, 3500f to 2355f, 4220f to 2375f),
            // Northern Hilltop Mine & Windmill Trail
            listOf(1650f to 720f, 1920f to 580f, 2080f to 495f, 2320f to 360f, 2640f to 205f)
        )

        for (pts in roadSplines) {
            for (i in 0 until pts.size - 1) {
                val (ax, az) = pts[i]
                val (bx, bz) = pts[i + 1]
                val segLen = hypot(bx - ax, bz - az)
                val subSteps = (segLen / 95f).toInt().coerceAtLeast(2)
                for (s in 0 until subSteps) {
                    val t0 = s.toFloat() / subSteps
                    val t1 = (s + 1).toFloat() / subSteps
                    val x0 = ax + (bx - ax) * t0
                    val z0 = az + (bz - az) * t0
                    val x1 = ax + (bx - ax) * t1
                    val z1 = az + (bz - az) * t1
                    if (hypot((x0 + x1) * 0.5f - cam.target.x, (z0 + z1) * 0.5f - cam.target.z) > 1520f) continue
                    // Skip bridge center span so wooden bridge deck sits on top cleanly
                    if (WorldConfig.isOnBridge(x0, z0) && WorldConfig.isOnBridge(x1, z1)) continue

                    val dx = x1 - x0
                    val dz = z1 - z0
                    val len = hypot(dx, dz).coerceAtLeast(1f)
                    val nx = -dz / len
                    val nz = dx / len
                    val hw = 46f

                    val y0L = ValleyHeightfield.heightAt(x0 + nx * hw, z0 + nz * hw, weather, state.riverFloodLevel) + 1.0f
                    val y0R = ValleyHeightfield.heightAt(x0 - nx * hw, z0 - nz * hw, weather, state.riverFloodLevel) + 1.0f
                    val y1L = ValleyHeightfield.heightAt(x1 + nx * hw, z1 + nz * hw, weather, state.riverFloodLevel) + 1.0f
                    val y1R = ValleyHeightfield.heightAt(x1 - nx * hw, z1 - nz * hw, weather, state.riverFloodLevel) + 1.0f

                    val p0L = Vec3(x0 + nx * hw, y0L, z0 + nz * hw)
                    val p0R = Vec3(x0 - nx * hw, y0R, z0 - nz * hw)
                    val p1R = Vec3(x1 - nx * hw, y1R, z1 - nz * hw)
                    val p1L = Vec3(x1 + nx * hw, y1L, z1 + nz * hw)

                    scene.addQuad(p0L, p0R, p1R, p1L, pathCol, strokeColor = pathEdgeCol.copy(alpha = 0.25f), doubleSided = true, depthBias = 112f)
                }
            }
        }

        // Smooth 24-segment circular Village Cobblestone Plaza around Fountain!
        val (fx, fz) = WorldConfig.villageFountainPos
        if (hypot(fx - cam.target.x, fz - cam.target.z) < 1600f) {
            val fy = ValleyHeightfield.heightAt(fx, fz, weather) + 1.2f
            val plazaCol = if (season == Season.DINGIN) Color(0xFFDCE4EC) else Color(0xFFD5CBB7)
            val rimCol = if (season == Season.DINGIN) Color(0xFFB5C2CE) else Color(0xFFAFA28E)
            scene.addDisk3D(fx, fy, fz, 265f, 265f, 24, plazaCol, depthBias = 108f)
            scene.addRing3D(fx, fy + 0.5f, fz, 255f, 272f, 24, rimCol, unlit = false, depthBias = 105f)
            scene.addRing3D(fx, fy + 0.6f, fz, 130f, 144f, 20, rimCol, unlit = false, depthBias = 104f)
        }

        // Soft organic oval mud pen inside pig pasture (zero rectangular corners!)
        val mudCx = WorldConfig.pigPenRect.center.x
        val mudCz = WorldConfig.pigPenRect.center.y
        if (hypot(mudCx - cam.target.x, mudCz - cam.target.z) < 1550f) {
            val my = ValleyHeightfield.heightAt(mudCx, mudCz, weather) + 0.9f
            val mudCol = if (isRaining) Color(0xFF5A3D26) else Color(0xFF7B573A)
            scene.addDisk3D(mudCx, my, mudCz, WorldConfig.pigPenRect.width * 0.46f, WorldConfig.pigPenRect.height * 0.44f, 18, mudCol, depthBias = 108f)
        }
    }

    /**
     * Smooth spline-based 3D Water Surface strictly contained inside the river canyon + elliptical Pond & Mountain Lake!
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
        val bankWaterCol = lerp(baseWaterCol, Color(0xCC8EE6FF), 0.25f)
        val deepWaterCol = lerp(baseWaterCol, Color(0xE01A6C94), 0.28f)

        // 1. Winding Spline River Ribbon (38f curved segments — ZERO square stairs!)
        val segZ = 38f
        val zMin = (((cam.target.z - 1250f) / segZ).toInt() * segZ).coerceAtLeast(WorldConfig.VALLEY_TOP_Y + 4f)
        val zMax = (cam.target.z + 1250f).coerceAtMost(WorldConfig.WORLD_H - 16f)

        var rz = zMin
        while (rz < zMax) {
            val z1 = (rz + segZ).coerceAtMost(WorldConfig.WORLD_H)
            val cx0 = WorldConfig.riverCenterX(rz)
            val cx1 = WorldConfig.riverCenterX(z1)
            if (abs(cx0 - cam.target.x) < 1350f) {
                val hw0 = WorldConfig.riverHalfWidth(rz, weather, flood) + 12f
                val hw1 = WorldConfig.riverHalfWidth(z1, weather, flood) + 12f
                val wWave0 = baseWaterY + sin(t * 2.8f + rz * 0.024f) * 1.1f
                val wWave1 = baseWaterY + sin(t * 2.8f + z1 * 0.024f) * 1.1f

                // Outer left shallow bank strip
                scene.addQuad(
                    Vec3(cx0 - hw0, wWave0, rz),
                    Vec3(cx0 - hw0 * 0.45f, wWave0, rz),
                    Vec3(cx1 - hw1 * 0.45f, wWave1, z1),
                    Vec3(cx1 - hw1, wWave1, z1),
                    color = bankWaterCol, strokeColor = null, doubleSided = true, depthBias = 94f
                )
                // Deep center river channel
                scene.addQuad(
                    Vec3(cx0 - hw0 * 0.45f, wWave0, rz),
                    Vec3(cx0 + hw0 * 0.45f, wWave0, rz),
                    Vec3(cx1 + hw1 * 0.45f, wWave1, z1),
                    Vec3(cx1 - hw1 * 0.45f, wWave1, z1),
                    color = deepWaterCol, strokeColor = null, doubleSided = true, depthBias = 94f
                )
                // Outer right shallow bank strip
                scene.addQuad(
                    Vec3(cx0 + hw0 * 0.45f, wWave0, rz),
                    Vec3(cx0 + hw0, wWave0, rz),
                    Vec3(cx1 + hw1, wWave1, z1),
                    Vec3(cx1 + hw1 * 0.45f, wWave1, z1),
                    color = bankWaterCol, strokeColor = null, doubleSided = true, depthBias = 94f
                )
            }
            rz += segZ
        }

        // 2. Smooth 28-segment Elliptical South Lily Pond
        val (px, pz) = WorldConfig.pondCenter
        if (WorldConfig.dist(cam.target.x, cam.target.z, px, pz) < 1450f) {
            val rx = WorldConfig.POND_RX + 16f + flood * 12f
            val rzP = WorldConfig.POND_RY + 14f + flood * 9f
            scene.addDisk3D(px, baseWaterY + 0.5f, pz, rx, rzP, 28, bankWaterCol, depthBias = 94f)
            scene.addDisk3D(px, baseWaterY + 0.8f, pz, rx * 0.68f, rzP * 0.68f, 24, deepWaterCol, depthBias = 92f)
        }

        // 3. Smooth 28-segment Alpine Mountain Crystal Spring Lake!
        val (mx, mz) = WorldConfig.mountainLakeCenter
        if (WorldConfig.dist(cam.target.x, cam.target.z, mx, mz) < 1550f) {
            val lakeY = 123.5f + sin(t * 2.5f) * 0.7f
            scene.addDisk3D(mx, lakeY, mz, WorldConfig.MOUNTAIN_LAKE_RX + 14f, WorldConfig.MOUNTAIN_LAKE_RY + 12f, 28, Color(0xD85AD2F0), depthBias = 94f)
            scene.addDisk3D(mx, lakeY + 0.3f, mz, WorldConfig.MOUNTAIN_LAKE_RX * 0.65f, WorldConfig.MOUNTAIN_LAKE_RY * 0.65f, 24, Color(0xE0268FBF), depthBias = 92f)
        }
    }

    private fun addWaterDetails3D(scene: Scene3DCollector, state: GameWorldUiState) {
        val cam = scene.camera
        val t = state.worldTime
        val weather = state.weather
        val flood = state.riverFloodLevel.coerceIn(0f, 1f)
        val waterSurfY = -6.0f + flood * 6.0f

        val flowShift = (t * (78f + flood * 42f) * weather.riverSpeed) % 105f
        val zMin = (cam.target.z - 950f).coerceAtLeast(WorldConfig.VALLEY_TOP_Y + 20f)
        val zMax = (cam.target.z + 950f).coerceAtMost(WorldConfig.WORLD_H - 40f)
        var rz = ((zMin / 105f).toInt() * 105f) + flowShift
        while (rz < zMax) {
            val rcx = WorldConfig.riverCenterX(rz)
            if (abs(rcx - cam.target.x) < 1050f) {
                val p0 = cam.project(rcx - 24f, waterSurfY, rz)
                val p1 = cam.project(rcx - 16f, waterSurfY, rz + 38f)
                if (p0 != null && p1 != null) {
                    scene.addCustom((p0.depth + p1.depth) * 0.5f + 70f) {
                        drawLine(
                            color = Color.White.copy(alpha = if (weather == WeatherType.BADAI) 0.72f else 0.48f),
                            start = Offset(p0.sx, p0.sy),
                            end = Offset(p1.sx, p1.sy),
                            strokeWidth = ((3.4f + flood * 2f) * p0.perspScale).coerceIn(1.5f, 7.5f),
                            cap = StrokeCap.Round
                        )
                        val sparkles = 0.35f + 0.65f * abs(sin(t * 4.5f + rz * 0.02f))
                        if (weather == WeatherType.CERAH) {
                            drawCircle(Color(0xBBFFF9D6).copy(alpha = sparkles * 0.7f), (4.2f * p0.perspScale).coerceIn(1.5f, 7f), Offset(p0.sx + 10f * p0.perspScale, p0.sy))
                        }
                    }
                }
                if (flood > 0.25f) {
                    val hw = WorldConfig.riverHalfWidth(rz, weather, flood)
                    for (side in listOf(-1f, 1f)) {
                        val bx = rcx + side * (hw - 4f)
                        val f0 = cam.project(bx, waterSurfY + 0.8f, rz)
                        val f1 = cam.project(bx + side * 5f, waterSurfY + 0.8f, rz + 46f)
                        if (f0 != null && f1 != null) {
                            scene.addCustom((f0.depth + f1.depth) * 0.5f + 68f) {
                                drawLine(
                                    color = Color(0xCCEEF9FF).copy(alpha = flood * 0.7f),
                                    start = Offset(f0.sx, f0.sy),
                                    end = Offset(f1.sx, f1.sy),
                                    strokeWidth = (2.8f * f0.perspScale).coerceIn(1.2f, 5f),
                                    cap = StrokeCap.Round
                                )
                            }
                        }
                    }
                }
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
            rz += 105f
        }

        // Floating 3D lily pads & pink lotus blossoms rising cleanly with pond level!
        val (px, pz) = WorldConfig.pondCenter
        if (WorldConfig.dist(cam.target.x, cam.target.z, px, pz) < 1250f) {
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
    }

    /**
     * Adds ALL detailed 3D Buildings, Alpine Mountain Peaks, Waterfall, Bridges, Windmills, Trees, Boulders & Lamps!
     */
    fun addAllWorldStructures3D(scene: Scene3DCollector, state: GameWorldUiState) {
        val cam = scene.camera
        val weather = state.weather
        val isEvening = state.minuteOfDay >= 1045

        fun isWithin(wx: Float, wz: Float, maxDist: Float = 1580f): Boolean =
            WorldConfig.dist(cam.target.x, cam.target.z, wx, wz) <= maxDist

        // 0. Towering 3D Alpine Mountain Peaks, Cascading Waterfall & Summit Shrine!
        addMountainPeaksWaterfallAndShrine3D(scene, state)

        // 1. 3D Farmhouse + Chimney + Hearth + Shipping Bin + Firewood + Barrel + Mailbox
        if (isWithin(WorldConfig.farmhouseRect.center.x, WorldConfig.farmhouseRect.center.y)) {
            addFarmhouse3DMesh(scene, weather, isEvening, state.worldTime, state.houseLevel)
        }

        // 1b. Sculpted Natural Rock Mine Cave Portal + Ore Cart Rails
        if (isWithin(WorldConfig.mineEntrancePos.first, WorldConfig.mineEntrancePos.second, 1800f)) {
            addMineEntrance3DMesh(scene, weather, isEvening)
        }

        // 2. 3D Red Barn + Riveted Cylindrical Silo + Coop + Hay Bales + Rounded Pasture Fences
        if (isWithin(WorldConfig.redBarnRect.center.x, WorldConfig.redBarnRect.center.y, 1650f)) {
            addBarnAndCoop3DMesh(scene, weather, state.barnLevel)
        }
        if (isWithin(WorldConfig.pastureBounds.center.x, WorldConfig.pastureBounds.center.y, 1650f)) {
            addPastureFences3DMesh(scene, weather)
        }

        // 3. 3D Village Market Stalls (Slanted Awnings + Display Baskets) + Fountain + Noticeboard
        if (isWithin(WorldConfig.bimaShopRect.center.x, WorldConfig.bimaShopRect.center.y)) {
            addMarketStall3DMesh(scene, WorldConfig.bimaShopRect, Color(0xFF3E8C47), Color(0xFFFFF6DF), weather)
        }
        if (isWithin(WorldConfig.sariBakeryRect.center.x, WorldConfig.sariBakeryRect.center.y)) {
            addMarketStall3DMesh(scene, WorldConfig.sariBakeryRect, Color(0xFFD14B3F), Color(0xFFFFF6DF), weather)
        }
        if (isWithin(WorldConfig.darmaRanchRect.center.x, WorldConfig.darmaRanchRect.center.y)) {
            addMarketStall3DMesh(scene, WorldConfig.darmaRanchRect, Color(0xFFD18E2F), Color(0xFFFFF6DF), weather)
        }
        if (isWithin(WorldConfig.villageFountainPos.first, WorldConfig.villageFountainPos.second)) {
            addVillageFountain3DMesh(scene, weather, state.worldTime)
        }
        if (isWithin(WorldConfig.noticeboardPos.first, WorldConfig.noticeboardPos.second)) {
            addNoticeboard3DMesh(scene, weather)
        }

        // 4. East Pagoda Gazebo, Garden Well, Pond Dock & Scarecrow
        if (isWithin(WorldConfig.eastGazeboRect.center.x, WorldConfig.eastGazeboRect.center.y)) {
            addEastGazebo3DMesh(scene, weather)
        }
        if (isWithin(WorldConfig.gardenWellPos.first, WorldConfig.gardenWellPos.second)) {
            addGardenWell3DMesh(scene, weather)
        }
        if (isWithin(WorldConfig.pondDockRect.center.x, WorldConfig.pondDockRect.center.y)) {
            addPondDock3DMesh(scene)
        }
        if (isWithin(WorldConfig.scarecrowPos.first, WorldConfig.scarecrowPos.second)) {
            addScarecrow3DMesh(scene, weather, state.windStrength, state.worldTime)
        }

        // 5. Two Smooth 10-Segment Arched Wooden Bridges with Corner Lanterns
        addArchedBridge3DMesh(scene, WorldConfig.NORTH_BRIDGE_TOP, WorldConfig.NORTH_BRIDGE_BOTTOM, cam, isEvening)
        addArchedBridge3DMesh(scene, WorldConfig.SOUTH_BRIDGE_TOP, WorldConfig.SOUTH_BRIDGE_BOTTOM, cam, isEvening)

        // 6. Dual Hilltop Windmills
        if (isWithin(WorldConfig.windmillPos.first, WorldConfig.windmillPos.second, 2400f)) {
            addWindmill3DMesh(scene, WorldConfig.windmillPos.first, WorldConfig.windmillPos.second, weather, state.worldTime, state.windStrength)
        }
        if (isWithin(WorldConfig.windmillEastPos.first, WorldConfig.windmillEastPos.second, 2400f)) {
            addWindmill3DMesh(scene, WorldConfig.windmillEastPos.first, WorldConfig.windmillEastPos.second, weather, state.worldTime, state.windStrength)
        }

        // 7. Curved Hexagonal Street Lamps, Multi-Lobe Boulders & Volumetric Multi-Dome Trees!
        for (lamp in WorldConfig.lampPosts) {
            if (isWithin(lamp.x, lamp.y, 1350f)) {
                addLampPost3DMesh(scene, lamp, weather, isEvening)
            }
        }
        for (rock in WorldConfig.rocks) {
            if (isWithin(rock.x, rock.y, 1350f)) {
                addRock3DMesh(scene, rock, weather)
            }
        }
        for (tree in WorldConfig.trees) {
            if (isWithin(tree.x, tree.y, 1550f)) {
                addTree3DMesh(scene, tree, state.season, weather, state.windStrength, state.worldTime)
            }
        }
    }

    private fun addMountainPeaksWaterfallAndShrine3D(scene: Scene3DCollector, state: GameWorldUiState) {
        val cam = scene.camera
        val weather = state.weather
        val t = state.worldTime
        val season = state.season

        // Dramatic sculpted 3D Mountain Peaks along Northern Summit & Eastern Alpine Range
        val peaks = listOf(
            Triple(2640f, 110f, 340f),
            Triple(5620f, 440f, 360f),
            Triple(6260f, 470f, 420f),
            Triple(6580f, 1080f, 460f),
            Triple(6460f, 1980f, 380f),
            Triple(6520f, 2860f, 350f)
        )
        for ((px, pz, rad) in peaks) {
            if (WorldConfig.dist(cam.target.x, cam.target.z, px, pz) > 2500f) continue
            val py = ValleyHeightfield.heightAt(px, pz, weather) - 25f
            val h = rad * 0.92f
            val rockCol = if (season == Season.DINGIN) Color(0xFF7B94A8) else Color(0xFF6B7775)
            scene.addCone(px, py, pz, rad, h, 10, rockCol, stroke = Color(0x2220262A))
            // Secondary shoulder crag
            scene.addCone(px - rad * 0.42f, py - 10f, pz + rad * 0.25f, rad * 0.65f, h * 0.68f, 9, Color(0xFF5D6C66), stroke = null)
            // Snow-capped peak cone
            scene.addCone(px, py + h * 0.62f, pz, rad * 0.40f, h * 0.39f, 10, Color(0xFFF3FAFF), stroke = null)
        }

        // 3D Mountain Waterfall cascading down rocky ledges into Mountain Crystal Lake!
        val (wx, wz) = WorldConfig.mountainWaterfallPos
        if (WorldConfig.dist(cam.target.x, cam.target.z, wx, wz) < 2000f) {
            val topY = ValleyHeightfield.heightAt(wx, wz, weather) + 75f
            val lakeY = 123.5f
            // Sculpted cliff rocks flanking the waterfall
            scene.addSmoothDome3D(wx - 78f, lakeY - 12f, wz + 20f, 65f, 105f, 55f, 3, 9, Color(0xFF5B6369), Color(0xFF7C8A78))
            scene.addSmoothDome3D(wx + 78f, lakeY - 12f, wz + 20f, 65f, 115f, 55f, 3, 9, Color(0xFF5B6369), Color(0xFF7C8A78))

            // Cascading translucent water curtain down toward Mountain Lake
            val l0 = Vec3(wx - 42f, topY, wz - 30f)
            val r0 = Vec3(wx + 42f, topY, wz - 30f)
            val r1 = Vec3(wx + 48f, lakeY, WorldConfig.mountainLakeCenter.second - 65f)
            val l1 = Vec3(wx - 48f, lakeY, WorldConfig.mountainLakeCenter.second - 65f)
            scene.addQuad(l1, r1, r0, l0, Color(0xDD4AC8F0), strokeColor = null, doubleSided = true, depthBias = 60f)

            // Animated foaming whitewater streaks & splash cloud at waterfall base
            val pTop = cam.project(wx, topY - 10f, wz - 25f)
            val pBot = cam.project(wx, lakeY + 6f, WorldConfig.mountainLakeCenter.second - 65f)
            if (pTop != null && pBot != null) {
                val s = pBot.perspScale
                scene.addCustom(pBot.depth - 8f) {
                    for (k in -2..2) {
                        val ox = k * 15f * s
                        val phase = (t * 2.2f + k * 0.37f) % 1f
                        val sy = pTop.sy + (pBot.sy - pTop.sy) * phase
                        val ey = (sy + 24f * s).coerceAtMost(pBot.sy)
                        drawLine(Color(0xDDF4FCFF), Offset(pTop.sx + ox, sy), Offset(pBot.sx + ox, ey), strokeWidth = (3.4f * s).coerceIn(1.5f, 6f), cap = StrokeCap.Round)
                    }
                    // Misty white plunge cloud
                    val mistPulse = 1f + sin(t * 3.5f) * 0.12f
                    drawOval(Color(0x88ECFAFF), Offset(pBot.sx - 44f * s * mistPulse, pBot.sy - 14f * s), Size(88f * s * mistPulse, 28f * s))
                    drawOval(Color(0xAAEFFFFF), Offset(pBot.sx - 28f * s, pBot.sy - 10f * s), Size(56f * s, 20f * s))
                }
            }
        }

        // Mountain Summit Shrine & Scenic Overlook Terrace (Puncak Gunung Timur)
        val (sx, sz) = WorldConfig.mountainSummitPos
        if (WorldConfig.dist(cam.target.x, cam.target.z, sx, sz) < 1800f) {
            val sy = ValleyHeightfield.heightAt(sx, sz, weather)
            scene.addDisk3D(sx, sy + 1.5f, sz, 95f, 95f, 18, Color(0xFFB3ACA0), depthBias = 90f)
            scene.addRing3D(sx, sy + 2.2f, sz, 86f, 98f, 18, Color(0xFF7D766D), unlit = false, depthBias = 88f)
            // Crimson Torii Summit Gate
            scene.addCylinder(sx - 34f, sy + 1f, sz - 10f, 7f, 6f, 76f, 8, Color(0xFFC93E30), Color(0xFFC93E30))
            scene.addCylinder(sx + 34f, sy + 1f, sz - 10f, 7f, 6f, 76f, 8, Color(0xFFC93E30), Color(0xFFC93E30))
            scene.addBox(sx, sy + 64f, sz - 10f, 92f, 7f, 9f, Color(0xFFC93E30), Color(0xFFC93E30))
            scene.addBox(sx, sy + 76f, sz - 10f, 112f, 10f, 14f, Color(0xFF2B2828), Color(0xFFC93E30))
            // Glowing Valley Crystal Pedestal in center
            scene.addCylinder(sx, sy + 2f, sz + 22f, 18f, 14f, 22f, 8, Color(0xFF8C877E), Color(0xFFB8B0A4))
            scene.addCone(sx, sy + 24f, sz + 22f, 11f, 24f, 6, Color(0xFF56CCF2), stroke = Color(0xFFE4FAFF))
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
        val wallH = if (houseLevel >= 3) 96f else if (houseLevel == 2) 90f else 84f
        val wallCol = if (houseLevel >= 3) Color(0xFFFFF3DF) else Color(0xFFF6E8CE)

        addGroundShadow(scene, cx, baseY + 1f, cz, sx * 0.56f, sz * 0.56f, wallH + 65f, weather, isEvening)

        // Stone rubble plinth + timber sill
        scene.addBeveledBed3D(cx, baseY, cz, sx + 14f, 18f, sz + 14f, 10f, Color(0xFF8C8478), Color(0xFFA69E92))
        // Cream plaster house body + timber corner beams + horizontal belt beam
        scene.addBox(cx, baseY + 18f, cz, sx, wallH, sz, wallCol, Color(0xFFEAD9BA))
        for (tx in listOf(cx - sx * 0.48f, cx + sx * 0.48f)) {
            scene.addBox(tx, baseY + 18f, cz + sz * 0.5f, 9f, wallH, 5f, Color(0xFF7D4B28), Color(0xFF7D4B28))
        }
        scene.addBox(cx, baseY + 18f + wallH * 0.55f, cz + sz * 0.5f + 1f, sx + 2f, 5f, 4f, Color(0xFF8C5A32), Color(0xFF8C5A32))

        // Front porch steps + paneled arched wooden door + brass knob
        val frontZ = cz + sz * 0.5f + 1f
        val porchW = if (houseLevel >= 2) 98f else 68f
        scene.addBeveledBed3D(cx, baseY + 1f, frontZ + 12f, porchW, 12f, 24f, 6f, Color(0xFF8C5A32), Color(0xFFB57C4A))
        scene.addBox(cx, baseY + 13f, frontZ, 42f, 58f, 6f, Color(0xFF6B3E20), Color(0xFF8C532A))
        scene.addCylinder(cx + 12f, baseY + 38f, frontZ + 4f, 3f, 3f, 3f, 6, SunGoldColor, SunGoldColor)

        // Multi-pane shuttered windows + flower boxes
        val winCol = if (isEvening) Color(0xFFFFDA73) else Color(0xFF7FD0F0)
        for (wx in listOf(cx - 66f, cx + 66f)) {
            scene.addBox(wx, baseY + 42f, frontZ, 34f, 30f, 5f, winCol, winCol, stroke = Color(0xFF5D341B), unlit = isEvening)
            scene.addBox(wx, baseY + 34f, frontZ + 6f, 40f, 9f, 11f, Color(0xFF8C5630), Color(0xFF4CA84A))
            // Tiny blossoms in window box
            scene.addSmoothDome3D(wx - 8f, baseY + 43f, frontZ + 6f, 5f, 5f, 5f, 2, 6, Color(0xFFE85370), Color(0xFFFF9DB2))
            scene.addSmoothDome3D(wx + 8f, baseY + 43f, frontZ + 6f, 5f, 5f, 5f, 2, 6, Color(0xFFF5C842), Color(0xFFFFEA8A))
        }
        scene.addBox(cx + sx * 0.5f + 1f, baseY + 44f, cz, 5f, 28f, 34f, winCol, winCol, stroke = Color(0xFF5D341B), unlit = isEvening)
        scene.addBox(cx - sx * 0.5f - 1f, baseY + 44f, cz, 5f, 28f, 34f, winCol, winCol, stroke = Color(0xFF5D341B), unlit = isEvening)

        // Wooden barrel & stacked firewood beside porch
        scene.addCylinder(cx - 98f, baseY + 2f, frontZ + 10f, 13f, 11f, 24f, 10, Color(0xFF8C5A32), Color(0xFFB37A48))
        scene.addCylinder(cx - 98f, baseY + 12f, frontZ + 10f, 13.5f, 13.5f, 3f, 10, Color(0xFF4A4E54), null, stroke = null)
        // Little red farmhouse mailbox
        scene.addCylinder(cx + 68f, baseY + 2f, frontZ + 22f, 3.5f, 3.5f, 26f, 6, Color(0xFF6B4226), null)
        scene.addBox(cx + 68f, baseY + 27f, frontZ + 22f, 14f, 11f, 18f, Color(0xFFC94438), Color(0xFFE05A4E))

        if (houseLevel >= 2) {
            scene.addBox(cx, baseY + 74f, frontZ + 13f, porchW + 10f, 8f, 26f, Color(0xFF9C422E), Color(0xFFB85139))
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

        // Tall 3D Stone Chimney with Stone Cap
        scene.addBox(cx + 68f, baseY + wallH + 2f, cz - 26f, 28f, 84f, 28f, Color(0xFF91887E), Color(0xFF544E48))
        scene.addBox(cx + 68f, baseY + wallH + 86f, cz - 26f, 34f, 6f, 34f, Color(0xFF706961), Color(0xFFA69E92))

        val roofColor = if (houseLevel >= 3) Color(0xFFB33928) else Color(0xFFC45238)
        scene.addGableRoofX(cx, baseY + wallH + 16f, cz, sx, 68f, sz, overhang = 18f, roofColor = roofColor, gableColor = Color(0xFFEBD9B8))
        scene.addBox(cx, baseY + wallH + 84f, cz, sx + 38f, 6f, 8f, Color(0xFF7D3324), Color(0xFF9C422E))

        // Outdoor Brick Hearth & Iron Cauldron
        val (hx, hz) = WorldConfig.kitchenHearthPos
        val hy = ValleyHeightfield.heightAt(hx, hz, weather)
        scene.addBeveledBed3D(hx, hy, hz, 44f, 34f, 38f, 6f, Color(0xFFA85E44), Color(0xFF7D4330))
        val fireGlow = 0.85f + 0.15f * sin(time * 12f)
        scene.addBox(hx, hy + 6f, hz + 19f, 20f, 16f, 4f, Color(0xFFFF8C24).copy(alpha = fireGlow), Color(0xFFFFD059), unlit = true)
        scene.addCylinder(hx, hy + 34f, hz, 14f, 16f, 14f, 10, Color(0xFF33363B), Color(0xFF1F2124))

        // Wooden Shipping Bin (Rounded crate lid)
        val (bx, bz) = WorldConfig.shippingBinPos
        val by = ValleyHeightfield.heightAt(bx, bz, weather)
        scene.addBeveledBed3D(bx, by, bz, 46f, 30f, 36f, 6f, Color(0xFF8C5830), Color(0xFFA86F3F))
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

        // 14-Segment Cylindrical Silo with steel reinforcing bands & smooth domed cap!
        val siloH = if (barnLevel >= 3) 186f else 162f
        val siloX = r.left - 24f
        val siloZ = cz - 14f
        scene.addCylinder(siloX, baseY, siloZ, 28f, 26f, siloH, 14, Color(0xFFC44D3B), Color(0xFF9C3A2C))
        for (bandY in listOf(45f, 95f, 142f)) {
            scene.addCylinder(siloX, baseY + bandY, siloZ, 28.5f, 28.5f, 4f, 14, Color(0xFF5A636B), null, stroke = null)
        }
        scene.addSmoothDome3D(
            siloX, baseY + siloH, siloZ,
            29f, 30f, 29f, 3, 14,
            if (barnLevel >= 3) Color(0xFFD6A840) else Color(0xFF8C97A1),
            if (barnLevel >= 3) Color(0xFFFFE48A) else Color(0xFFC7D1DB)
        )

        // Classic Red Harvest Moon 3D Barn body
        scene.addBeveledBed3D(cx, baseY, cz, sx + 12f, 14f, sz + 12f, 8f, Color(0xFF7A736A), Color(0xFF948D82))
        scene.addBox(cx, baseY + 14f, cz, sx, 92f, sz, Color(0xFFC93C30), Color(0xFFB33228))
        scene.addBox(cx, baseY + 14f, cz + sz * 0.5f + 2f, 70f, 66f, 6f, Color(0xFF9C2920), Color(0xFFF7F2E8), stroke = Color(0xFFF7F2E8))
        scene.addBox(cx, baseY + 46f, cz + sz * 0.5f + 5f, 66f, 5f, 2f, Color(0xFFF7F2E8), Color(0xFFF7F2E8), stroke = null)
        scene.addBox(cx, baseY + 14f, cz + sz * 0.5f + 5f, 5f, 66f, 2f, Color(0xFFF7F2E8), Color(0xFFF7F2E8), stroke = null)
        // Hayloft upper gable window
        scene.addBox(cx, baseY + 116f, cz + sz * 0.5f + 2f, 28f, 26f, 4f, Color(0xFF422714), Color(0xFFF7F2E8), stroke = Color(0xFFF7F2E8))

        scene.addBox(cx, baseY + 78f, cz + sz * 0.5f + 14f, sx + 12f, 8f, 28f, Color(0xFF8C532A), Color(0xFFA66637))
        scene.addGableRoofX(cx, baseY + 104f, cz, sx, 76f, sz, overhang = 16f, roofColor = Color(0xFF7D482A), gableColor = Color(0xFFC93C30))
        scene.addBox(cx, baseY + 180f, cz, sx + 34f, 6f, 8f, Color(0xFFF7F2E8), Color(0xFFF7F2E8), stroke = null)

        if (barnLevel >= 2) {
            scene.addBox(cx, baseY + 168f, cz, 34f, 26f, 34f, Color(0xFFF7F2E8), Color(0xFFE5DAC8))
            scene.addCone(cx, baseY + 194f, cz, 26f, 22f, 8, Color(0xFFC93C30))
        }
        if (barnLevel >= 3) {
            scene.addBox(cx + sx * 0.5f + 26f, baseY + 6f, cz, 52f, 64f, sz * 0.72f, Color(0xFFB83226), Color(0xFF96261C))
            scene.addGableRoofX(cx + sx * 0.5f + 26f, baseY + 70f, cz, 52f, 34f, sz * 0.72f, 10f, Color(0xFF7D482A), Color(0xFFB83226))
        }

        // Chicken Coop + Timber Ramp
        val c = WorldConfig.chickenCoopRect
        val ccx = c.center.x
        val ccz = c.center.y
        val cby = ValleyHeightfield.heightAt(ccx, ccz, weather)
        scene.addBeveledBed3D(ccx, cby, ccz, c.width - 14f, 8f, c.height - 20f, 6f, Color(0xFF7D4B28), Color(0xFF9E6B40))
        scene.addBox(ccx, cby + 8f, ccz, c.width - 20f, 56f, c.height - 26f, Color(0xFFDEA96C), Color(0xFFC49055))
        scene.addBox(ccx, cby + 52f, ccz + (c.height - 26f) * 0.5f + 12f, c.width - 10f, 6f, 24f, Color(0xFF8C532A), Color(0xFFA86B3B))
        scene.addBox(ccx, cby + 8f, ccz + (c.height - 26f) * 0.5f + 2f, 30f, 38f, 5f, Color(0xFF472812), Color(0xFF472812))
        scene.addGableRoofX(ccx, cby + 62f, ccz, c.width - 20f, 48f, c.height - 26f, 12f, Color(0xFF8C532A), Color(0xFFC9965C))

        // Rounded Golden 3D Hay Bales (smooth 12-segment cylinders!)
        for ((hx, hz) in listOf(1435f to 855f, 1485f to 885f, 2115f to 1085f)) {
            val hy = ValleyHeightfield.heightAt(hx, hz, weather)
            scene.addCylinder(hx, hy, hz, 20f, 20f, 26f, 12, Color(0xFFE5BA4C), Color(0xFFF5D478))
        }
    }

    private fun addPastureFences3DMesh(scene: Scene3DCollector, weather: WeatherType) {
        val b = WorldConfig.pastureBounds
        val postCol = Color(0xFF7D4E2B)
        val railCol = Color(0xFFA87244)
        var x = b.left
        while (x <= b.right) {
            for (z in listOf(b.top, b.bottom)) {
                val py = ValleyHeightfield.heightAt(x, z, weather)
                scene.addCylinder(x, py, z, 5f, 4.5f, 28f, 6, postCol, Color(0xFFB58052))
                if (x + 110f <= b.right) {
                    val midX = x + 55f
                    scene.addBox(midX, py + 18f, z, 110f, 4.5f, 4f, railCol, railCol, stroke = null)
                    scene.addBox(midX, py + 9f, z, 110f, 4.5f, 4f, railCol, railCol, stroke = null)
                }
            }
            x += 110f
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
        val sx = r.width - 16f
        val sz = r.height - 24f

        addGroundShadow(scene, cx, baseY + 1f, cz, sx * 0.54f, sz * 0.54f, 105f, weather, scene.isEvening)
        scene.addBeveledBed3D(cx, baseY, cz, sx + 8f, 10f, sz + 8f, 7f, Color(0xFF8C8478), Color(0xFFA69E92))
        scene.addBox(cx, baseY + 10f, cz, sx, 68f, sz, Color(0xFFF4E4C6), Color(0xFFE2CEAB))
        scene.addBeveledBed3D(cx, baseY + 2f, cz + sz * 0.5f + 16f, sx + 4f, 28f, 28f, 5f, Color(0xFF8C5831), Color(0xFFB37B4B))

        // Slanted Striped Awning Canopy + wooden support poles!
        val frontEdgeZ = cz + sz * 0.5f + 36f
        val backEdgeZ = cz - sz * 0.5f - 8f
        val stripes = 6
        val sw = (sx + 22f) / stripes
        val startX = cx - (sx + 22f) * 0.5f
        for (i in 0 until stripes) {
            val col = if (i % 2 == 0) stripeA else stripeB
            val x0 = startX + i * sw
            val x1 = x0 + sw
            scene.addQuad(
                Vec3(x0, baseY + 68f, frontEdgeZ),
                Vec3(x1, baseY + 68f, frontEdgeZ),
                Vec3(x1, baseY + 94f, backEdgeZ),
                Vec3(x0, baseY + 94f, backEdgeZ),
                color = col,
                strokeColor = Color(0x33301808),
                doubleSided = true
            )
        }
        // Timber awning poles
        scene.addCylinder(cx - sx * 0.48f, baseY + 28f, frontEdgeZ - 6f, 4f, 3.5f, 42f, 6, Color(0xFF6B4121), null)
        scene.addCylinder(cx + sx * 0.48f, baseY + 28f, frontEdgeZ - 6f, 4f, 3.5f, 42f, 6, Color(0xFF6B4121), null)

        // Rounded 3D Produce Display Baskets with mounded crops!
        for ((bx, domeCol, hiCol) in listOf(
            Triple(cx - 56f, Color(0xFFE03E32), Color(0xFFFF8F82)),
            Triple(cx, Color(0xFFF5C83B), Color(0xFFFFEA8A)),
            Triple(cx + 56f, Color(0xFF4CA84A), Color(0xFF8BE075))
        )) {
            scene.addCylinder(bx, baseY + 30f, cz + sz * 0.5f + 16f, 13f, 15f, 11f, 8, Color(0xFFB37A48), Color(0xFFD6A46B))
            scene.addSmoothDome3D(bx, baseY + 41f, cz + sz * 0.5f + 16f, 13f, 9f, 13f, 2, 8, domeCol, hiCol)
        }
    }

    private fun addVillageFountain3DMesh(scene: Scene3DCollector, weather: WeatherType, time: Float) {
        val (fx, fz) = WorldConfig.villageFountainPos
        val fy = ValleyHeightfield.heightAt(fx, fz, weather)
        scene.addCylinder(fx, fy, fz, 58f, 60f, 24f, 14, Color(0xFFB3ABA0), Color(0xFF56C5E8))
        scene.addCylinder(fx, fy + 24f, fz, 15f, 12f, 38f, 10, Color(0xFFCFC7B8), Color(0xFFCFC7B8))
        scene.addCylinder(fx, fy + 58f, fz, 26f, 28f, 10f, 12, Color(0xFFC4BCB0), Color(0xFF72DAFA))
        val topP = scene.camera.project(fx, fy + 68f, fz)
        if (topP != null) {
            scene.addCustom(topP.depth - 8f) {
                for (a in 0..3) {
                    val rad = a * (PI.toFloat() * 0.5f) + 0.4f
                    val landP = scene.camera.project(fx + cos(rad) * 34f, fy + 24f, fz + sin(rad) * 34f)
                    val apexP = scene.camera.project(fx + cos(rad) * 16f, fy + 86f + sin(time * 8f + a) * 4f, fz + sin(rad) * 16f)
                    if (landP != null && apexP != null) {
                        val jet = Path().apply {
                            moveTo(topP.sx, topP.sy)
                            quadraticTo(apexP.sx, apexP.sy, landP.sx, landP.sy)
                        }
                        drawPath(jet, Color(0xDDE4F9FF), style = Stroke(3.2f, cap = StrokeCap.Round))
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
        scene.addGableRoofX(nx, ny + 64f, nz, 64f, 14f, 16f, 5f, Color(0xFF7D482A), Color(0xFF945E34))
    }

    private fun addEastGazebo3DMesh(scene: Scene3DCollector, weather: WeatherType) {
        val r = WorldConfig.eastGazeboRect
        val cx = r.center.x
        val cz = r.center.y
        val baseY = ValleyHeightfield.heightAt(cx, cz, weather)
        addGroundShadow(scene, cx, baseY + 1f, cz, 94f, 94f, 150f, weather, scene.isEvening)
        scene.addCylinder(cx, baseY, cz, 96f, 96f, 18f, 12, Color(0xFF7D4C27), Color(0xFFB37A48))
        for (ang in listOf(30f, 90f, 150f, 210f, 270f, 330f)) {
            val rad = ang * PI.toFloat() / 180f
            scene.addCylinder(cx + cos(rad) * 72f, baseY + 18f, cz + sin(rad) * 72f, 5.5f, 5f, 76f, 8, Color(0xFF7D4924), Color(0xFF7D4924))
        }
        scene.addCone(cx, baseY + 92f, cz, 118f, 64f, 12, Color(0xFF397D5F))
        scene.addCone(cx, baseY + 150f, cz, 12f, 22f, 8, Color(0xFFF2C94C))
    }

    private fun addGardenWell3DMesh(scene: Scene3DCollector, weather: WeatherType) {
        val (wx, wz) = WorldConfig.gardenWellPos
        val wy = ValleyHeightfield.heightAt(wx, wz, weather)
        scene.addCylinder(wx, wy, wz, 29f, 29f, 28f, 12, Color(0xFF9B9387), Color(0xFF3FA0CF))
        scene.addCylinder(wx - 24f, wy + 24f, wz, 3.5f, 3.5f, 44f, 6, Color(0xFF6B4121), Color(0xFF6B4121))
        scene.addCylinder(wx + 24f, wy + 24f, wz, 3.5f, 3.5f, 44f, 6, Color(0xFF6B4121), Color(0xFF6B4121))
        scene.addGableRoofX(wx, wy + 66f, wz, 56f, 30f, 44f, 8f, Color(0xFFB34C34), Color(0xFF7D4B28))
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
        scene.addCylinder(sx, sy, sz, 3.5f, 3f, 52f, 6, Color(0xFF6B4121), Color(0xFF6B4121))
        scene.addBox(sx + sway, sy + 32f, sz, 44f, 5f, 5f, Color(0xFF6B4121), Color(0xFF6B4121))
        scene.addCylinder(sx + sway, sy + 24f, sz, 11f, 8f, 22f, 8, Color(0xFF4E7CA8), Color(0xFF4E7CA8))
        scene.addSmoothDome3D(sx + sway, sy + 44f, sz, 9.5f, 14f, 9.5f, 2, 8, Color(0xFFEAD4A4), Color(0xFFFFEBC2))
        scene.addCone(sx + sway, sy + 58f, sz, 19f, 15f, 10, Color(0xFFE5BD5C))
    }

    /**
     * Smooth 10-segment 3D Arched Wooden Bridge with corner bridge lanterns & stone abutments!
     */
    private fun addArchedBridge3DMesh(
        scene: Scene3DCollector,
        topZ: Float,
        bottomZ: Float,
        cam: Camera3D,
        isEvening: Boolean
    ) {
        val midZ = (topZ + bottomZ) * 0.5f
        val rcx = WorldConfig.riverCenterX(midZ)
        if (WorldConfig.dist(cam.target.x, cam.target.z, rcx, midZ) > 1550f) return

        val spanHalf = 172f
        val widthZ = bottomZ - topZ
        val segments = 10
        val segW = (spanHalf * 2f) / segments

        for (i in 0 until segments) {
            val x0 = rcx - spanHalf + i * segW
            val x1 = x0 + segW
            val mx = (x0 + x1) * 0.5f
            val frac = (1f - (abs(mx - rcx) / spanHalf)).coerceIn(0f, 1f)
            val deckY = 2f + sin(frac * PI.toFloat() * 0.5f) * 22f

            scene.addBox(mx, deckY - 8f, midZ, segW + 2f, 10f, widthZ, Color(0xFF7D4D26), Color(0xFFB57C4A), depthBias = 30f)

            if (i == 2 || i == 5 || i == 8) {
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
        addGroundShadow(scene, wx, baseY + 1f, wz, 42f, 42f, 190f, weather, scene.isEvening)
        scene.addCylinder(wx, baseY, wz, 40f, 24f, 148f, 12, Color(0xFFF4E6CC), Color(0xFFDCC9AA))
        scene.addCone(wx, baseY + 148f, wz, 34f, 44f, 12, Color(0xFFC44636))

        val hubY = baseY + 132f
        val hubZ = wz + 30f
        val spinRad = time * (0.75f + windStrength * 1.4f)
        for (k in 0..3) {
            val a = spinRad + k * (PI.toFloat() * 0.5f)
            val dx = cos(a)
            val dy = sin(a)
            val px = -dy
            val py = dx
            val v0 = Vec3(wx + dx * 10f, hubY + dy * 10f, hubZ)
            val v1 = Vec3(wx + dx * 86f, hubY + dy * 86f, hubZ)
            val v2 = Vec3(wx + dx * 86f + px * 22f, hubY + dy * 86f + py * 22f, hubZ)
            val v3 = Vec3(wx + dx * 16f + px * 22f, hubY + dy * 16f + py * 22f, hubZ)
            scene.addQuad(v0, v1, v2, v3, Color(0xF0FFF6E4), Color(0xFF7D4E2B), doubleSided = true)
        }
    }

    private fun addLampPost3DMesh(scene: Scene3DCollector, lamp: WorldConfig.LampPost, weather: WeatherType, isEvening: Boolean) {
        val ly = ValleyHeightfield.heightAt(lamp.x, lamp.y, weather)
        scene.addCylinder(lamp.x, ly, lamp.y, 5.5f, 3.2f, 64f, 8, Color(0xFF3E3B39), Color(0xFF524F4D))
        val bulbCol = if (isEvening) Color(0xFFFFE57F) else Color(0xFFDCEEF8)
        scene.addCylinder(lamp.x, ly + 62f, lamp.y, 7f, 9.5f, 15f, 6, bulbCol, Color(0xFF2B2928))
        scene.addCone(lamp.x, ly + 77f, lamp.y, 12f, 10f, 6, Color(0xFF2B2928))
        if (isEvening) {
            val proj = scene.camera.project(lamp.x, ly + 68f, lamp.y)
            if (proj != null) {
                val r = 75f * proj.perspScale
                scene.addCustom(proj.depth - 4f) {
                    drawCircle(
                        brush = Brush.radialGradient(listOf(Color(0x55FFD666), Color.Transparent), Offset(proj.sx, proj.sy), r),
                        radius = r,
                        center = Offset(proj.sx, proj.sy)
                    )
                }
            }
        }
    }

    /**
     * Multi-lobe sculpted 3D granite/mossy boulder cluster (replaces boxy/single-cylinder rocks!).
     */
    private fun addRock3DMesh(scene: Scene3DCollector, rock: WorldConfig.RockProp, weather: WeatherType) {
        val ry = ValleyHeightfield.heightAt(rock.x, rock.y, weather)
        val r = rock.radius
        val baseCol = if (rock.mossy) Color(0xFF687A65) else Color(0xFF7D7870)
        val topCol = if (rock.mossy) Color(0xFF629C4E) else Color(0xFFB3ACA0)
        scene.addSmoothDome3D(rock.x, ry - 2f, rock.y, r * 1.05f, r * 0.85f, r * 0.92f, 3, 10, baseCol, topCol)
        scene.addSmoothDome3D(rock.x + r * 0.55f, ry - 2f, rock.y + r * 0.25f, r * 0.58f, r * 0.48f, r * 0.55f, 2, 8, baseCol, Color(0xFFA69E92))
        scene.addSmoothDome3D(rock.x - r * 0.48f, ry - 2f, rock.y - r * 0.22f, r * 0.46f, r * 0.36f, r * 0.44f, 2, 8, baseCol, topCol)
    }

    /**
     * High-Detail 3D Trees with tapered root-flared trunks and overlapping smooth multi-dome foliage clusters!
     */
    private fun addTree3DMesh(
        scene: Scene3DCollector,
        tree: WorldConfig.TreeSpot,
        season: Season,
        weather: WeatherType,
        windStrength: Float,
        time: Float
    ) {
        val ty = ValleyHeightfield.heightAt(tree.x, tree.y, weather)
        val r = tree.canopyRadius
        val sway = sin(time * 2.1f + tree.x * 0.008f) * (3f + windStrength * 7.5f)

        addGroundShadow(scene, tree.x + sway * 0.4f, ty + 0.8f, tree.y, r * 0.72f, r * 0.72f, 95f, weather, scene.isEvening)

        // Tapered 10-segment trunk + wide root flare base
        scene.addCylinder(tree.x, ty - 2f, tree.y, 17f, 11f, 14f, 10, Color(0xFF633B1E), null, stroke = null)
        scene.addCylinder(tree.x, ty + 10f, tree.y, 11.5f, 8.5f, 36f, 10, Color(0xFF734828), Color(0xFF5C381D), stroke = null)

        if (tree.kind == WorldConfig.TreeKind.PINE) {
            val pineCol = when (season) {
                Season.GUGUR -> Color(0xFF3A7348)
                Season.DINGIN -> Color(0xFF2B6148)
                else -> Color(0xFF2B6E3E)
            }
            val isSnowy = season == Season.DINGIN || ty > 140f
            scene.addCone(tree.x + sway * 0.35f, ty + 28f, tree.y, r * 0.94f, 48f, 10, pineCol, stroke = null)
            scene.addCone(tree.x + sway * 0.60f, ty + 54f, tree.y, r * 0.76f, 44f, 10, lerp(pineCol, Color(0xFF4CA855), 0.18f), stroke = null)
            scene.addCone(tree.x + sway * 0.82f, ty + 78f, tree.y, r * 0.56f, 40f, 10, lerp(pineCol, Color(0xFF66BD64), 0.30f), stroke = null)
            val topCol = if (isSnowy) Color(0xFFF2F9FF) else lerp(pineCol, Color(0xFF7CD16B), 0.38f)
            scene.addCone(tree.x + sway, ty + 98f, tree.y, r * 0.36f, 34f, 10, topCol, stroke = null)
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

        // Overlapping Smooth 3D Volumetric Canopy Domes (natural rounded organic silhouette!)
        scene.addSmoothDome3D(tree.x + sway * 0.5f, ty + 36f, tree.y, r * 0.92f, r * 0.72f, r * 0.88f, 3, 10, baseLeaf, topLeaf)
        scene.addSmoothDome3D(tree.x - r * 0.36f + sway * 0.7f, ty + 48f, tree.y + r * 0.24f, r * 0.56f, r * 0.48f, r * 0.56f, 2, 8, baseLeaf, topLeaf)
        scene.addSmoothDome3D(tree.x + r * 0.38f + sway * 0.7f, ty + 50f, tree.y - r * 0.18f, r * 0.54f, r * 0.48f, r * 0.54f, 2, 8, baseLeaf, topLeaf)
        scene.addSmoothDome3D(tree.x + sway * 0.95f, ty + 68f, tree.y, r * 0.58f, r * 0.46f, r * 0.56f, 2, 9, lerp(baseLeaf, topLeaf, 0.35f), topLeaf)

        if (tree.kind == WorldConfig.TreeKind.ORCHARD && season != Season.DINGIN) {
            for (ang in listOf(30f, 150f, 260f)) {
                val rad = ang * PI.toFloat() / 180f
                val ap = scene.camera.project(tree.x + sway * 0.7f + cos(rad) * r * 0.78f, ty + 54f, tree.y + sin(rad) * r * 0.78f)
                if (ap != null) {
                    val ar = (5.5f * ap.perspScale).coerceIn(2f, 9f)
                    scene.addCustom(ap.depth - 6f) {
                        drawCircle(Color(0xFFE0352B), ar, Offset(ap.sx, ap.sy))
                        drawCircle(Color.White.copy(alpha = 0.7f), ar * 0.32f, Offset(ap.sx - ar * 0.28f, ap.sy - ar * 0.28f))
                    }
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
                drawCircle(
                    brush = Brush.radialGradient(listOf(Color(0x55FFCC55), Color.Transparent), Offset(lanternProj.sx, lanternProj.sy), glowR),
                    radius = glowR,
                    center = Offset(lanternProj.sx, lanternProj.sy)
                )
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

    private val SunGoldColor = Color(0xFFF4C542)
}
