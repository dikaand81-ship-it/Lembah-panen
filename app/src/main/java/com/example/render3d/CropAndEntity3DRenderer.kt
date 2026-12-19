package com.example.render3d

import android.graphics.Paint
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import com.example.data.*
import com.example.engine.WorldConfig
import com.example.ui.drawItemArtwork
import com.example.ui.theme.SunGold
import kotlin.math.*

/**
 * Projects and depth-sorts all 3D raised soil mounds, timber garden beds, botanical crops,
 * Harvest Moon chibi characters, livestock, fishing lines, 3D particles, and floating labels
 * into the true-perspective Scene3DCollector!
 */
object CropAndEntity3DRenderer {

    private val fishingLineScratch = Path()
    private val heartPathScratch = Path()

    fun addFarmFieldAndPlots3D(scene: Scene3DCollector, state: GameWorldUiState) {
        val cam = scene.camera
        val ox = WorldConfig.FARM_ORIGIN_X
        val oz = WorldConfig.FARM_ORIGIN_Y
        val fw = WorldConfig.PLOT_COLS * WorldConfig.PLOT_SIZE
        val fh = WorldConfig.PLOT_ROWS * WorldConfig.PLOT_SIZE
        val fcx = ox + fw * 0.5f
        val fcz = oz + fh * 0.5f

        // Skip entire farm terrace if camera is far or looking away
        val farmRange = if (scene.isLowRam) 1420f else 1850f
        if (!cam.isVisibleXZ(fcx, fcz, farmRange, 360f)) return

        val baseH = 7f
        val isRaining = state.weather == WeatherType.HUJAN || state.weather == WeatherType.BADAI
        val time = state.worldTime

        // 1. Rounded & Chamfered 3D Timber Retaining Frame encircling all 96 plots
        val beamH = 12f
        val beamThick = 14f
        val woodWall = Color(0xFF7D512D)
        val woodTop = Color(0xFF9E6B40)
        // North & South retaining timbers
        scene.addBeveledBed3D(fcx, baseH - 4f, oz - 14f, fw + 34f, beamH, beamThick, 5f, woodWall, woodTop, depthBias = 14f)
        scene.addBeveledBed3D(fcx, baseH - 4f, oz + fh + 14f, fw + 34f, beamH, beamThick, 5f, woodWall, woodTop, depthBias = 14f)
        // West & East retaining timbers
        scene.addBeveledBed3D(ox - 14f, baseH - 4f, fcz, beamThick, beamH, fh + 24f, 5f, woodWall, woodTop, depthBias = 14f)
        scene.addBeveledBed3D(ox + fw + 14f, baseH - 4f, fcz, beamThick, beamH, fh + 24f, 5f, woodWall, woodTop, depthBias = 14f)

        // 4 Corner Turned Cylindrical Timber Fence Posts with rounded sunlit finial caps
        for (px in listOf(ox - 16f, ox + fw + 16f)) {
            for (pz in listOf(oz - 16f, oz + fh + 16f)) {
                scene.addCylinder(px, baseH - 4f, pz, 9.5f, 8.5f, 22f, 10, Color(0xFF633E20), Color(0xFFAD794B))
                scene.addSmoothDome3D(px, baseH + 17.5f, pz, 9.5f, 6.5f, 9.5f, 3, 10, Color(0xFF8C5A32), Color(0xFFC9925D))
            }
        }

        // Rich chamfered terraced loam floor inside the timber border
        val bedColor = if (isRaining) Color(0xFF3E6330) else Color(0xFF53863C)
        scene.addBeveledBed3D(
            cx = fcx,
            baseY = baseH - 0.8f,
            cz = fcz,
            sx = fw + 18f,
            sy = 1.4f,
            sz = fh + 18f,
            bevel = 14f,
            sideColor = Color(0xFF3A5B2A),
            topColor = bedColor,
            stroke = null,
            depthBias = 40f
        )

        // Player's currently faced target plot (aligned to continuous camera look in FPS!)
        val tx = if (state.isFirstPerson) {
            state.player.x - sin(state.cameraYaw) * 46f
        } else {
            state.player.x + when (state.player.facing) {
                FacingDir.LEFT -> -42f
                FacingDir.RIGHT -> 42f
                else -> 0f
            }
        }
        val tz = if (state.isFirstPerson) {
            state.player.y - cos(state.cameraYaw) * 46f
        } else {
            state.player.y + when (state.player.facing) {
                FacingDir.UP -> -42f
                FacingDir.DOWN -> 42f
                else -> 0f
            }
        }
        val targetPlot = WorldConfig.findPlotAt(tx, tz) ?: WorldConfig.findPlotAt(state.player.x, state.player.y)

        // 2. Render each visible 3D Soil Bed Mound Prism!
        val plotMaxDist = if (scene.isLowRam) 920f else if (scene.quality == GraphicsQuality.BALANCED) 1140f else 1340f
        val furrowDepthLimit = if (scene.isLowRam) 480f else 740f
        for (plot in state.plots) {
            val (cx, cz) = WorldConfig.plotCenter(plot.col, plot.row)
            if (!cam.isVisibleXZ(cx, cz, plotMaxDist, 60f)) continue

            val half = WorldConfig.PLOT_SIZE * 0.5f - 4.5f
            val isTarget = targetPlot != null && targetPlot.first == plot.col && targetPlot.second == plot.row
            val hash = plot.col * 31 + plot.row * 17

            if (plot.tilled) {
                val m = plot.moisture.coerceIn(0f, 1f)
                val comp = plot.compaction.coerceIn(0f, 1f)
                val puddle = plot.puddleDepth.coerceIn(0f, 1f)
                val baseTopSoil = lerp(Color(0xFFC29058), Color(0xFF543118), m)
                val baseSideSoil = lerp(Color(0xFF8C5D32), Color(0xFF3A2110), m)
                // Compacted soil looks noticeably denser/slate-brown
                val topSoil = lerp(baseTopSoil, Color(0xFF7D7062), comp * 0.42f)
                val sideSoil = lerp(baseSideSoil, Color(0xFF52483E), comp * 0.35f)
                val moundH = 6.5f - comp * 2.2f

                // Smooth Beveled 3D Raised Soil Mound (soft chamfered corners, zero blocky edges!)
                scene.addBeveledBed3D(
                    cx = cx,
                    baseY = baseH + 0.6f,
                    cz = cz,
                    sx = half * 2f,
                    sy = moundH,
                    sz = half * 2f,
                    bevel = 9.5f,
                    sideColor = sideSoil,
                    topColor = topSoil,
                    stroke = if (scene.isLowRam) null else Color(0x28241408),
                    depthBias = 16f
                )

                // Project 3D furrow ridges, compaction tracks, moisture sheen, rain puddles & dry cracks onto top face!
                val topY = baseH + 0.6f + moundH + 0.3f
                val pCenter = cam.project(cx, topY, cz)
                if (pCenter != null && (pCenter.depth < furrowDepthLimit || puddle > 0.06f || plot.fertilized)) {
                    val furrowL0 = cam.project(cx - half + 6f, topY, cz - 14f)
                    val furrowR0 = cam.project(cx + half - 6f, topY, cz - 14f)
                    val furrowL1 = cam.project(cx - half + 6f, topY, cz)
                    val furrowR1 = cam.project(cx + half - 6f, topY, cz)
                    val furrowL2 = cam.project(cx - half + 6f, topY, cz + 14f)
                    val furrowR2 = cam.project(cx + half - 6f, topY, cz + 14f)

                    if (furrowL0 != null && furrowR0 != null && furrowL1 != null && furrowR1 != null && furrowL2 != null && furrowR2 != null) {
                        val ridgeDark = lerp(Color(0xFF8C5C30), Color(0xFF2D190C), m)
                        val ridgeLight = lerp(Color(0xFFD9AA74), Color(0xFF7B4E2D), m)
                        val strokeW = (2.6f * pCenter.perspScale * (1f - comp * 0.45f)).coerceIn(0.9f, 4.2f)
                        scene.addCustom(pCenter.depth + 8f) {
                            // 3D Soil Furrow Grooves & Sunlit Crests (flatten when soil gets compacted!)
                            if (comp < 0.75f) {
                                drawLine(ridgeDark, Offset(furrowL0.sx, furrowL0.sy), Offset(furrowR0.sx, furrowR0.sy), strokeWidth = strokeW, cap = StrokeCap.Round)
                                drawLine(ridgeLight, Offset(furrowL0.sx, furrowL0.sy - strokeW * 0.55f), Offset(furrowR0.sx, furrowR0.sy - strokeW * 0.55f), strokeWidth = strokeW * 0.65f, cap = StrokeCap.Round)

                                drawLine(ridgeDark, Offset(furrowL1.sx, furrowL1.sy), Offset(furrowR1.sx, furrowR1.sy), strokeWidth = strokeW, cap = StrokeCap.Round)
                                drawLine(ridgeLight, Offset(furrowL1.sx, furrowL1.sy - strokeW * 0.55f), Offset(furrowR1.sx, furrowR1.sy - strokeW * 0.55f), strokeWidth = strokeW * 0.65f, cap = StrokeCap.Round)

                                drawLine(ridgeDark, Offset(furrowL2.sx, furrowL2.sy), Offset(furrowR2.sx, furrowR2.sy), strokeWidth = strokeW, cap = StrokeCap.Round)
                                drawLine(ridgeLight, Offset(furrowL2.sx, furrowL2.sy - strokeW * 0.55f), Offset(furrowR2.sx, furrowR2.sy - strokeW * 0.55f), strokeWidth = strokeW * 0.65f, cap = StrokeCap.Round)
                            }

                            // Compaction trampled crust marks
                            if (comp > 0.42f) {
                                val cr = 9f * pCenter.perspScale
                                val cAlpha = ((comp - 0.42f) * 0.85f).coerceIn(0f, 0.55f)
                                drawLine(Color(0xFF42362B).copy(alpha = cAlpha), Offset(pCenter.sx - cr, pCenter.sy - cr * 0.35f), Offset(pCenter.sx + cr * 0.7f, pCenter.sy + cr * 0.25f), strokeWidth = 1.6f)
                                drawLine(Color(0xFF42362B).copy(alpha = cAlpha), Offset(pCenter.sx - cr * 0.4f, pCenter.sy + cr * 0.4f), Offset(pCenter.sx + cr, pCenter.sy - cr * 0.25f), strokeWidth = 1.5f)
                            }

                            // Physical standing rain puddle scaled smoothly by puddleDepth!
                            if (puddle > 0.06f) {
                                val pr = (8f + puddle * 14f) * pCenter.perspScale
                                val puddleCol = if (state.weather == WeatherType.BADAI) Color(0xAA4D8DAE) else Color(0xAA6BC9ED)
                                drawOval(
                                    puddleCol.copy(alpha = (0.35f + puddle * 0.45f).coerceIn(0f, 0.82f)),
                                    Offset(pCenter.sx - pr, pCenter.sy - pr * 0.45f),
                                    Size(pr * 2f, pr * 0.9f)
                                )
                                drawOval(
                                    Color(0x88E8FAFF),
                                    Offset(pCenter.sx - pr * 0.6f, pCenter.sy - pr * 0.28f),
                                    Size(pr * 0.75f, pr * 0.32f)
                                )
                                if (isRaining && hash % 2 == 0) {
                                    val rip = ((time * 2.4f + hash) % 1f) * pr
                                    drawOval(
                                        Color(0x99E3F8FF),
                                        Offset(pCenter.sx - rip, pCenter.sy - rip * 0.45f),
                                        Size(rip * 2f, rip * 0.9f),
                                        style = Stroke(width = 1.3f)
                                    )
                                }
                            } else if (m > 0.62f) {
                                val sheenA = ((m - 0.62f) * 0.65f).coerceIn(0f, 0.28f)
                                val r = 10f * pCenter.perspScale
                                drawOval(
                                    Color(0xFF8CE0FF).copy(alpha = sheenA),
                                    Offset(pCenter.sx - r, pCenter.sy - r * 0.42f),
                                    Size(r * 2f, r * 0.84f)
                                )
                            } else if (m < 0.22f) {
                                // Dry soil fissure crack
                                val cr = 7f * pCenter.perspScale
                                drawLine(Color(0x887A4F2A), Offset(pCenter.sx - cr, pCenter.sy - cr * 0.3f), Offset(pCenter.sx + cr * 0.4f, pCenter.sy + cr * 0.2f), strokeWidth = 1.4f)
                            }

                            // Golden-emerald nutrient speckles on fertilized soil
                            if (plot.fertilized) {
                                val sp = pCenter.perspScale
                                val pulse = 0.6f + 0.4f * sin(time * 4f + hash)
                                drawCircle(Color(0xFF8BE075).copy(alpha = 0.85f * pulse), (2.4f * sp).coerceAtLeast(1f), Offset(pCenter.sx - 8f * sp, pCenter.sy - 2f * sp))
                                drawCircle(Color(0xFFFFE066).copy(alpha = 0.90f * pulse), (2.2f * sp).coerceAtLeast(1f), Offset(pCenter.sx + 7f * sp, pCenter.sy + 2f * sp))
                                drawCircle(Color(0xFF8BE075).copy(alpha = 0.78f * pulse), (2.0f * sp).coerceAtLeast(1f), Offset(pCenter.sx + 1f * sp, pCenter.sy - 5f * sp))
                            }
                        }
                    }
                }
            } else {
                // Untilled garden plot patch (soft circular clover turf or frosty snow in winter)
                val patchColor = when {
                    state.season == Season.DINGIN -> if ((plot.col + plot.row) % 2 == 0) Color(0xFFD6E6F2) else Color(0xFFC8DBE9)
                    (plot.col + plot.row) % 2 == 0 -> if (isRaining) Color(0xFF4F7B3C) else Color(0xFF69A84B)
                    else -> if (isRaining) Color(0xFF477236) else Color(0xFF5FA043)
                }
                scene.addDisk3D(
                    cx = cx,
                    y = baseH + 1.0f,
                    cz = cz,
                    rx = half * 0.94f,
                    rz = half * 0.94f,
                    segments = scene.lodSegs(12),
                    color = patchColor,
                    stroke = null,
                    depthBias = 26f
                )
            }

            // 3D Automatic Irrigation Sprinkler Mesh & Rotating Water Spray Arcs!
            if (plot.sprinklerLevel > 0) {
                val baseSprinkY = baseH + (if (plot.tilled) 7.1f else 1.2f)
                val isGold = plot.sprinklerLevel >= 2
                val bodyCol = if (isGold) Color(0xFFF5C842) else Color(0xFFD67C43)
                val rimCol = if (isGold) Color(0xFFFFF099) else Color(0xFF7D92A0)
                scene.addCylinder(cx, baseSprinkY, cz, 8f, 5.5f, 14f, 8, bodyCol, rimCol)
                scene.addCylinder(cx, baseSprinkY + 14f, cz, 3.5f, 3.5f, 7f, 6, rimCol, Color(0xFF66C7FF))

                val nozzleProj = cam.project(cx, baseSprinkY + 20f, cz)
                if (nozzleProj != null) {
                    val spin = time * (if (isGold) 4.8f else 3.4f) + hash
                    val sprayR = (if (isGold) 28f else 19f) * nozzleProj.perspScale
                    scene.addCustom(nozzleProj.depth - 5f) {
                        val arms = if (isGold) 4 else 2
                        for (a in 0 until arms) {
                            val ang = spin + a * (2f * PI.toFloat() / arms)
                            val ex = nozzleProj.sx + cos(ang) * sprayR
                            val ey = nozzleProj.sy + sin(ang) * sprayR * 0.55f
                            drawLine(
                                Color(0xAA8FE8FF),
                                Offset(nozzleProj.sx, nozzleProj.sy),
                                Offset(ex, ey),
                                strokeWidth = (2.1f * nozzleProj.perspScale).coerceIn(1f, 3.5f),
                                cap = StrokeCap.Round
                            )
                            drawCircle(Color(0xCCE0F8FF), (2.2f * nozzleProj.perspScale).coerceAtLeast(1.2f), Offset(ex, ey))
                        }
                        val pulseMist = 0.22f + 0.14f * sin(time * 4f + hash)
                        drawOval(
                            color = Color(0xFF9DE8FF).copy(alpha = pulseMist),
                            topLeft = Offset(nozzleProj.sx - sprayR * 1.15f, nozzleProj.sy - sprayR * 0.52f),
                            size = Size(sprayR * 2.3f, sprayR * 1.04f),
                            style = Stroke(width = (1.8f * nozzleProj.perspScale).coerceAtLeast(1f))
                        )
                    }
                }
            }

            // Glowing Smooth 3D Golden Selection Ring on the plot currently targeted by the player!
            if (isTarget) {
                val selY = baseH + (if (plot.tilled) 7.9f else 2.2f)
                val pulse = 0.72f + 0.28f * sin(time * 6.5f)
                scene.addDisk3D(
                    cx = cx,
                    y = selY - 0.1f,
                    cz = cz,
                    rx = half * 0.86f,
                    rz = half * 0.86f,
                    segments = 16,
                    color = Color(0xFFFFF4A3).copy(alpha = 0.22f * pulse),
                    stroke = null,
                    unlit = true,
                    depthBias = 9f
                )
                scene.addRing3D(
                    cx = cx,
                    y = selY,
                    cz = cz,
                    innerR = half * 0.86f,
                    outerR = half * 0.99f,
                    segments = 16,
                    color = Color(0xFFFFF4A3).copy(alpha = pulse),
                    unlit = true,
                    depthBias = 8f
                )
            }
        }
    }

    /**
     * Adds swaying 3D wildflowers, lush grass blades & fluttering butterflies around the camera!
     */
    fun addMeadowFloraAndButterflies3D(scene: Scene3DCollector, state: GameWorldUiState) {
        val cam = scene.camera
        val t = state.worldTime
        val weather = state.weather
        val spacing = when (scene.quality) {
            GraphicsQuality.LOW_RAM -> 265f
            GraphicsQuality.BALANCED -> 215f
            GraphicsQuality.HIGH -> 190f
        }
        val range = when (scene.quality) {
            GraphicsQuality.LOW_RAM -> 620f
            GraphicsQuality.BALANCED -> 760f
            GraphicsQuality.HIGH -> 860f
        }
        val startX = ((cam.target.x - range) / spacing).toInt() * spacing
        val endX = cam.target.x + range
        val startZ = ((cam.target.z - range) / spacing).toInt() * spacing
        val endZ = cam.target.z + range

        var gx = startX.coerceAtLeast(120f)
        while (gx <= endX.coerceAtMost(WorldConfig.WORLD_W - 120f)) {
            var gz = startZ.coerceAtLeast(WorldConfig.MOUNTAIN_MIN_Y + 25f)
            while (gz <= endZ.coerceAtMost(WorldConfig.WORLD_H - 120f)) {
                val hash = abs((gx.toInt() * 73856093) xor (gz.toInt() * 19349663))
                val wx = gx + ((hash % 110) - 55)
                val wz = gz + (((hash / 113) % 110) - 55)
                if (!cam.isVisibleXZ(wx, wz, range + 40f, 70f)) {
                    gz += spacing
                    continue
                }

                // Keep meadow wildflowers off river, pond, mountain lake, farm plots, and plaza cobblestones
                val inFarm = wx in (WorldConfig.FARM_ORIGIN_X - 40f)..(WorldConfig.FARM_ORIGIN_X + WorldConfig.PLOT_COLS * WorldConfig.PLOT_SIZE + 40f) &&
                    wz in (WorldConfig.FARM_ORIGIN_Y - 40f)..(WorldConfig.FARM_ORIGIN_Y + WorldConfig.PLOT_ROWS * WorldConfig.PLOT_SIZE + 40f)
                val inPlaza = hypot(wx - WorldConfig.villageFountainPos.first, wz - WorldConfig.villageFountainPos.second) < 315f
                val onMainRoad = (wz in 1140f..1290f && wx in 1290f..4820f) ||
                    (wz in 2300f..2425f && wx in 1280f..4260f) ||
                    (wz in 750f..880f && wx in 400f..1120f) ||
                    (abs(wx - WorldConfig.villageFountainPos.first) < 90f && wz in 950f..2380f)
                if (!inFarm && !inPlaza && !onMainRoad &&
                    !WorldConfig.isInsideRiver(wx, wz, weather, state.riverFloodLevel) &&
                    !WorldConfig.isInsideMountainLake(wx, wz) &&
                    !WorldConfig.isOnBridge(wx, wz)
                ) {
                    val wy = ValleyHeightfield.heightAt(wx, wz, weather, state.riverFloodLevel)
                    if (wy in -4f..195f) {
                        // Volumetric 3D Rounded Meadow Shrubs scattered naturally off pathways
                        if (hash % 11 == 0 && wy in 0f..145f) {
                            val bushBase = if (state.season == Season.DINGIN) Color(0xFF9EBAC9) else if (state.season == Season.GUGUR) Color(0xFF996A2E) else Color(0xFF2D6E33)
                            val bushTop = if (state.season == Season.DINGIN) Color(0xFFD8EDF8) else if (state.season == Season.GUGUR) Color(0xFFD8973C) else Color(0xFF61B854)
                            val r = 13f + (hash % 7)
                            scene.addSmoothDome3D(wx, wy - 1f, wz, r, r * 0.85f, r, 3, 8, bushBase, bushTop)
                            scene.addSmoothDome3D(wx + r * 0.45f, wy - 1f, wz + r * 0.2f, r * 0.68f, r * 0.62f, r * 0.68f, 2, 7, bushBase, bushTop)
                        }

                        val proj = cam.project(wx, wy, wz)
                        if (proj != null && proj.sx in -40f..(cam.screenW + 40f) && proj.sy in -40f..(cam.screenH + 40f)) {
                            val s = proj.perspScale
                            val sway = sin(t * 2.6f + hash * 0.01f) * (3.5f + state.windStrength * 5f) * s
                            val flowerCol = when (hash % 4) {
                                0 -> Color(0xFFFFF4A8)
                                1 -> Color(0xFFFFB5CE)
                                2 -> Color(0xFFB3E5FC)
                                else -> Color(0xFFFFFFFF)
                            }
                            scene.addCustom(proj.depth) {
                                drawLine(Color(0xFF3E7B31), Offset(proj.sx - 4f * s, proj.sy), Offset(proj.sx - 7f * s + sway * 0.85f, proj.sy - 10f * s), strokeWidth = (2.0f * s).coerceAtLeast(1f), cap = StrokeCap.Round)
                                drawLine(Color(0xFF478838), Offset(proj.sx - 1f * s, proj.sy), Offset(proj.sx - 2f * s + sway, proj.sy - 13f * s), strokeWidth = (2.2f * s).coerceAtLeast(1f), cap = StrokeCap.Round)
                                drawLine(Color(0xFF69B54E), Offset(proj.sx + 2f * s, proj.sy), Offset(proj.sx + 5f * s + sway * 1.1f, proj.sy - 15f * s), strokeWidth = (2.2f * s).coerceAtLeast(1f), cap = StrokeCap.Round)
                                if (hash % 2 == 0) {
                                    val fx = proj.sx + 5f * s + sway * 1.1f
                                    val fy = proj.sy - 15.5f * s
                                    val petR = (2.3f * s).coerceAtLeast(1.1f)
                                    for (p in 0..3) {
                                        val pa = p * (PI.toFloat() * 0.5f) + 0.4f
                                        drawCircle(flowerCol, petR, Offset(fx + cos(pa) * petR * 0.85f, fy + sin(pa) * petR * 0.85f))
                                    }
                                    drawCircle(Color(0xFFF5B72F), (1.7f * s).coerceAtLeast(0.8f), Offset(fx, fy))
                                }
                            }
                        }
                    }
                }
                gz += spacing
            }
            gx += spacing
        }

        // Drifting golden meadow sunbeam pollen motes on clear sunny days
        if (weather == WeatherType.CERAH && state.minuteOfDay in 410..1040) {
            val moteMax = if (scene.isLowRam) 5 else 11
            for (mIdx in 0..moteMax) {
                val mx = cam.target.x + sin(t * 0.42f + mIdx * 1.7f) * 380f
                val mz = cam.target.z + cos(t * 0.38f + mIdx * 2.3f) * 340f
                val gy = ValleyHeightfield.heightAt(mx, mz, weather)
                val my = gy + 18f + ((t * 14f + mIdx * 19f) % 48f)
                val mp = cam.project(mx, my, mz) ?: continue
                val ms = mp.perspScale
                val alpha = 0.35f + 0.45f * abs(sin(t * 2.6f + mIdx))
                scene.addCustom(mp.depth - 3f) {
                    drawCircle(Color(0xFFFFF4A8).copy(alpha = alpha), (2.2f * ms).coerceIn(1.1f, 4.2f), Offset(mp.sx, mp.sy))
                }
            }
        }

        // Fluttering 3D Butterflies on clear/cloudy sunny days!
        if (weather != WeatherType.HUJAN && weather != WeatherType.BADAI && state.minuteOfDay < 1090) {
            val bflyMax = if (scene.isLowRam) 3 else 7
            for (i in 0..bflyMax) {
                val bx = cam.target.x + sin(t * 0.55f + i * 2.1f) * 420f + cos(i * 4.3f) * 180f
                val bz = cam.target.z + cos(t * 0.48f + i * 1.7f) * 340f + sin(i * 3.1f) * 140f
                val gy = ValleyHeightfield.heightAt(bx, bz, weather)
                val by = gy + 28f + sin(t * 5.2f + i * 1.3f) * 11f
                val proj = cam.project(bx, by, bz) ?: continue
                val s = proj.perspScale
                val flap = abs(sin(t * 14f + i * 2f))
                val wingCol = if (i % 2 == 0) Color(0xFFFFE066) else Color(0xFFFFB5D8)
                scene.addCustom(proj.depth) {
                    drawOval(wingCol, Offset(proj.sx - 6f * s * flap, proj.sy - 4f * s), Size(6f * s * flap.coerceAtLeast(0.25f), 6f * s))
                    drawOval(wingCol, Offset(proj.sx, proj.sy - 4f * s), Size(6f * s * flap.coerceAtLeast(0.25f), 6f * s))
                }
            }
        }
    }

    /**
     * Projects & depth-sorts all botanical 3D crops, livestock, Harvest Moon villagers & farmer,
     * 3D fishing line/bobber, bouncing drops, 3D particles, and floating labels!
     */
    fun addCropsAnimalsCharactersAndFx3D(
        scene: Scene3DCollector,
        state: GameWorldUiState,
        labelPaint: Paint,
        shopTagPaint: Paint,
        floatPaint: Paint
    ) {
        val cam = scene.camera
        val weather = state.weather
        val t = state.worldTime

        val entityMaxDist = if (scene.isLowRam) 1050f else if (scene.quality == GraphicsQuality.BALANCED) 1280f else 1520f

        // 1. True-3D Botanical Crops & Weeds anchored onto the top of each 3D raised soil mound!
        val cropMaxDist = if (scene.isLowRam) 920f else 1320f
        for (plot in state.plots) {
            if (plot.cropId.isEmpty() && !plot.hasWeed) continue
            val (cx, cz) = WorldConfig.plotCenter(plot.col, plot.row)
            if (!cam.isVisibleXZ(cx, cz, cropMaxDist, 60f)) continue

            val soilTopY = 7f + (if (plot.tilled) 7.1f else 1.2f)
            Crop3DMeshBuilder.addCropOrWeed3D(
                scene = scene,
                plot = plot,
                cx = cx,
                soilTopY = soilTopY,
                cz = cz,
                time = t
            )
        }

        // 1a. Wild 3D Forageables (Jamur Hutan, Beri Liar, Herbal Gunung) with soft glow aura!
        for (forage in state.forageItems) {
            if (!cam.isVisibleXZ(forage.x, forage.y, entityMaxDist, 50f)) continue
            val gy = ValleyHeightfield.heightAt(forage.x, forage.y, weather, state.riverFloodLevel)
            val bob = sin(t * 2.8f + forage.x * 0.02f) * 2.6f
            val shadow = cam.project(forage.x, gy + 0.6f, forage.y)
            val body = cam.project(forage.x, gy + 11f + bob, forage.y) ?: continue
            val s = body.perspScale
            val col = GameCatalog.items[forage.itemId]?.accentColor ?: Color(0xFF7AD064)
            scene.addCustom(body.depth - 6f) {
                if (shadow != null) {
                    drawOval(Color(0x36000000), Offset(shadow.sx - 9f * s, shadow.sy - 3.5f * s), Size(18f * s, 7f * s))
                }
                drawCircle(col.copy(alpha = 0.24f), 14f * s, Offset(body.sx, body.sy))
                drawItemArtwork(forage.itemId, body.sx, body.sy, (11f * s).coerceAtLeast(4f), col)
            }
        }

        // 1b. Pig mud wallow puddle pool inside Pig Pen during rain!
        if (state.weather == WeatherType.HUJAN || state.weather == WeatherType.BADAI) {
            val mudCx = WorldConfig.pigPenRect.center.x
            val mudCz = WorldConfig.pigPenRect.center.y
            if (cam.isVisibleXZ(mudCx, mudCz, entityMaxDist, 140f)) {
                val mgy = ValleyHeightfield.heightAt(mudCx, mudCz, weather, state.riverFloodLevel) + 0.8f
                val mProj = cam.project(mudCx, mgy, mudCz)
                if (mProj != null) {
                    val ms = mProj.perspScale
                    scene.addCustom(mProj.depth + 22f) {
                        drawOval(Color(0xAA4D331E), Offset(mProj.sx - 68f * ms, mProj.sy - 26f * ms), Size(136f * ms, 52f * ms))
                        drawOval(Color(0x66806147), Offset(mProj.sx - 50f * ms, mProj.sy - 16f * ms), Size(92f * ms, 30f * ms))
                    }
                }
            }
        }

        // 2. True-3D Articulated Livestock (Chickens, Cows, Pigs) + Emote Bubbles!
        for (animal in state.animals) {
            if (!cam.isVisibleXZ(animal.x, animal.y, entityMaxDist, 80f)) continue
            val gy = ValleyHeightfield.heightAt(animal.x, animal.y, weather, state.riverFloodLevel)
            val proj = cam.project(animal.x, gy, animal.y) ?: continue
            if (proj.sx < -100f || proj.sx > cam.screenW + 100f || proj.sy < -120f || proj.sy > cam.screenH + 120f) continue

            Character3DMeshBuilder.addLivestock3D(
                scene = scene,
                animal = animal,
                gy = gy,
                time = t
            )

            if (animal.emoteTimer > 0f && animal.emoteKind.isNotBlank()) {
                val emoteY = gy + animal.hopZ + if (animal.type == AnimalType.CHICKEN) 36f else 54f
                val ep = cam.project(animal.x, emoteY, animal.y)
                if (ep != null) {
                    val s = ep.perspScale.coerceIn(0.6f, 1.4f)
                    val symbol = when (animal.emoteKind) {
                        "HEART" -> "♥"
                        "EAT" -> "♪"
                        "TRUFFLE" -> "★"
                        else -> "!"
                    }
                    val symCol = when (animal.emoteKind) {
                        "HEART" -> Color(0xFFFF5E7E)
                        "TRUFFLE" -> Color(0xFFFFD54F)
                        else -> Color(0xFF4CAF50)
                    }
                    scene.addCustom(ep.depth - 16f) {
                        drawCircle(Color(0xF5FFF9EB), 14f * s, Offset(ep.sx, ep.sy - 6f * s))
                        drawCircle(Color(0xFF7D4E2B), 14f * s, Offset(ep.sx, ep.sy - 6f * s), style = Stroke(2f * s))
                        floatPaint.textSize = (20f * s).coerceIn(12f, 28f)
                        floatPaint.color = symCol.toArgb()
                        drawContext.canvas.nativeCanvas.drawText(symbol, ep.sx, ep.sy, floatPaint)
                    }
                }
            }
        }

        // 2b. Loyal 3D Pet Dog Companion ("Pipo") + Nameplate!
        if (cam.isVisibleXZ(state.dogX, state.dogY, entityMaxDist + 100f, 80f)) {
            val dogGy = ValleyHeightfield.heightAt(state.dogX, state.dogY, weather, state.riverFloodLevel)
            val dogProj = cam.project(state.dogX, dogGy, state.dogY)
            if (dogProj != null && dogProj.sx in -100f..(cam.screenW + 100f)) {
                Character3DMeshBuilder.addPetDog3D(
                    scene = scene,
                    x = state.dogX,
                    gy = dogGy,
                    z = state.dogY,
                    vx = state.dogVx,
                    vy = state.dogVy,
                    facingLeft = state.dogFacingLeft,
                    walkPhase = state.dogWalkPhase,
                    hopZ = state.dogHopZ,
                    time = t
                )
                val headP = cam.project(state.dogX, dogGy + state.dogHopZ + 38f, state.dogY) ?: dogProj
                val ds = headP.perspScale.coerceIn(0.65f, 1.3f)
                val dogTag = if (state.dogPettedToday) "${state.dogName} ♥" else state.dogName
                scene.addCustom(headP.depth - 14f) {
                    labelPaint.textSize = (18f * ds).coerceIn(12f, 24f)
                    drawContext.canvas.nativeCanvas.drawText(dogTag, headP.sx, headP.sy, labelPaint)
                }
            }
        }

        // 3. True-3D Articulated Villager NPCs + Floating Shopkeeper Sign Badges & Nameplates!
        for (npc in state.npcs) {
            if (!cam.isVisibleXZ(npc.x, npc.y, entityMaxDist + 180f, 90f)) continue
            val gy = ValleyHeightfield.heightAt(npc.x, npc.y, weather, state.riverFloodLevel)
            val proj = cam.project(npc.x, gy, npc.y) ?: continue
            if (proj.sx < -120f || proj.sx > cam.screenW + 120f || proj.sy < -160f || proj.sy > cam.screenH + 120f) continue

            val npcYaw = Character3DMeshBuilder.resolveYaw(npc.vx, npc.vy, npc.facing)
            Character3DMeshBuilder.addCharacter3D(
                scene = scene,
                wx = npc.x,
                gy = gy,
                wz = npc.y,
                yawRad = npcYaw,
                gender = npc.gender,
                hairStyle = npc.hairStyle,
                hairColor = npc.hairColor,
                skinTone = npc.skinTone,
                outfitColor = npc.outfitColor,
                accentColor = npc.accentColor,
                hatStyle = npc.hatStyle,
                walkPhase = npc.walkPhase,
                hopZ = npc.hopZ,
                isBlinking = false,
                windStrength = state.windStrength,
                time = t,
                scaleFactor = 1.06f
            )

            val cScale = proj.perspScale * 1.08f
            val nameHeadProj = cam.project(npc.x, gy + npc.hopZ + 76f, npc.y) ?: proj
            scene.addCustom(nameHeadProj.depth - 18f) {
                if (npc.opensShop || npc.opensLivestockShop) {
                    val badge = if (npc.opensShop) "TOKO BENIH" else "LAPAK TERNAK"
                    val bw = 116f * cScale.coerceIn(0.65f, 1.35f)
                    val bh = 24f * cScale.coerceIn(0.65f, 1.35f)
                    val bx = nameHeadProj.sx - bw * 0.5f
                    val by = nameHeadProj.sy - 34f * cScale
                    drawRoundRect(
                        color = if (npc.opensShop) Color(0xFFF5D061) else Color(0xFFFFCC80),
                        topLeft = Offset(bx, by),
                        size = Size(bw, bh),
                        cornerRadius = CornerRadius(10f * cScale, 10f * cScale)
                    )
                    shopTagPaint.textSize = (17.5f * cScale).coerceIn(11f, 24f)
                    drawContext.canvas.nativeCanvas.drawText(badge, nameHeadProj.sx, by + bh * 0.75f, shopTagPaint)
                }
                labelPaint.textSize = (21f * cScale).coerceIn(13f, 28f)
                drawContext.canvas.nativeCanvas.drawText(npc.name, nameHeadProj.sx, nameHeadProj.sy - 4f * cScale, labelPaint)
            }
        }

        // 4. True-3D Articulated Player Farmer (shown in 3rd-Person mode; hidden in FPS!)
        if (!state.isFirstPerson) {
            val p = state.player
            val app = state.appearance
            val gy = ValleyHeightfield.heightAt(p.x, p.y, weather, state.riverFloodLevel)
            val playerYaw = Character3DMeshBuilder.resolveYaw(p.vx, p.vy, p.facing)
            Character3DMeshBuilder.addCharacter3D(
                scene = scene,
                wx = p.x,
                gy = gy,
                wz = p.y,
                yawRad = playerYaw,
                gender = app.gender,
                hairStyle = app.hairStyle,
                hairColor = GameCatalog.hairColors[app.hairColorIndex],
                skinTone = GameCatalog.skinTones[app.skinToneIndex],
                outfitColor = GameCatalog.outfitColors[app.outfitColorIndex],
                accentColor = SunGold,
                hatStyle = app.hatStyle,
                walkPhase = p.walkPhase,
                hopZ = p.stepHopZ,
                isBlinking = p.blinkTimer < 0f,
                equippedTool = state.selectedTool,
                toolSwingProgress = p.toolSwingProgress,
                windStrength = state.windStrength,
                time = t,
                scaleFactor = 1.12f
            )
        }

        // 5. Active 3D Fishing Line & Floating Bobber on 3D Water Surface
        if (state.fishing.active) {
            val p = state.player
            val pGy = ValleyHeightfield.heightAt(p.x, p.y, weather, state.riverFloodLevel)
            val rodTip = cam.project(p.x + 12f, pGy + 40f, p.y)
            val bobDip = if (state.fishing.biting) sin(t * 24f) * 5f else sin(t * 4f) * 2f
            val waterY = if (WorldConfig.isInsideMountainLake(state.fishing.bobberX, state.fishing.bobberY)) {
                123.5f
            } else {
                -7.0f + state.riverFloodLevel * 6.0f
            }
            val bobProj = cam.project(state.fishing.bobberX, waterY + bobDip, state.fishing.bobberY)
            if (rodTip != null && bobProj != null) {
                scene.addCustom(minOf(rodTip.depth, bobProj.depth) - 10f) {
                    val midX = (rodTip.sx + bobProj.sx) * 0.5f
                    val midY = (rodTip.sy + bobProj.sy) * 0.5f + 16f
                    fishingLineScratch.reset()
                    fishingLineScratch.moveTo(rodTip.sx, rodTip.sy)
                    fishingLineScratch.quadraticTo(midX, midY, bobProj.sx, bobProj.sy)
                    drawPath(fishingLineScratch, Color(0xEEFFFFFF), style = Stroke(width = 1.8f))
                    val bs = bobProj.perspScale
                    drawCircle(Color(0xFFE53935), 7f * bs, Offset(bobProj.sx, bobProj.sy - 2f * bs))
                    drawCircle(Color.White, 5f * bs, Offset(bobProj.sx, bobProj.sy + 2f * bs))
                }
            }
        }

        // 6. Bouncing 3D Feed Pellets with ground contact shadows
        for (pellet in state.feedPellets) {
            if (!cam.isVisibleXZ(pellet.x, pellet.y, entityMaxDist, 40f)) continue
            val gy = ValleyHeightfield.heightAt(pellet.x, pellet.y, weather, state.riverFloodLevel)
            val shadow = cam.project(pellet.x, gy + 0.5f, pellet.y)
            val body = cam.project(pellet.x, gy + pellet.z + 3f, pellet.y) ?: continue
            val s = body.perspScale
            scene.addCustom(body.depth - 4f) {
                if (shadow != null) {
                    drawOval(Color(0x35000000), Offset(shadow.sx - 4f * s, shadow.sy - 2f * s), Size(8f * s, 4f * s))
                }
                drawCircle(Color(0xFFE8B949), (4.5f * s).coerceAtLeast(2f), Offset(body.sx, body.sy))
                drawCircle(Color(0xFFFFE599), (2.2f * s).coerceAtLeast(1f), Offset(body.sx - s, body.sy - s))
            }
        }

        // 7. Bouncing 3D Harvest Drops swooping toward the farmer!
        for (drop in state.droppedItems) {
            if (!cam.isVisibleXZ(drop.x, drop.y, entityMaxDist, 50f)) continue
            val gy = ValleyHeightfield.heightAt(drop.x, drop.y, weather, state.riverFloodLevel)
            val shadow = cam.project(drop.x, gy + 0.5f, drop.y)
            val body = cam.project(drop.x, gy + drop.z + 10f, drop.y) ?: continue
            val s = body.perspScale
            val col = GameCatalog.items[drop.itemId]?.accentColor ?: Color(0xFFFFD54F)
            scene.addCustom(body.depth - 6f) {
                if (shadow != null) {
                    drawOval(Color(0x38000000), Offset(shadow.sx - 8f * s, shadow.sy - 3f * s), Size(16f * s, 6f * s))
                }
                drawCircle(Color(0x66FFF8D1), 13.5f * s, Offset(body.sx, body.sy))
                drawItemArtwork(drop.itemId, body.sx, body.sy, (10.5f * s).coerceAtLeast(4f), col)
            }
        }

        // 8. True 3D Physics Particles (chimney smoke, soil clods, water arcs, hearts, petals, splash rings)
        for (pt in state.particles) {
            if (!cam.isVisibleXZ(pt.x, pt.y, entityMaxDist, 50f)) continue
            val gy = if (pt.kind == ParticleKind.SPLASH_RING) {
                if (WorldConfig.isInsideMountainLake(pt.x, pt.y)) 123.5f else -7.0f + state.riverFloodLevel * 6.0f
            } else {
                ValleyHeightfield.heightAt(pt.x, pt.y, weather, state.riverFloodLevel)
            }
            val extraY = if (pt.kind == ParticleKind.SMOKE) 138f + pt.z else if (pt.kind == ParticleKind.HEART) 46f + pt.z else pt.z
            val proj = cam.project(pt.x, gy + extraY, pt.y) ?: continue
            if (proj.sx < -50f || proj.sx > cam.screenW + 50f || proj.sy < -50f || proj.sy > cam.screenH + 50f) continue

            val alpha = (pt.life / pt.maxLife).coerceIn(0f, 1f)
            val r = (pt.size * proj.perspScale).coerceAtLeast(1.4f)
            scene.addCustom(proj.depth - 8f) {
                when (pt.kind) {
                    ParticleKind.SPLASH_RING -> {
                        drawOval(
                            color = pt.color.copy(alpha = alpha * 0.75f),
                            topLeft = Offset(proj.sx - r, proj.sy - r * 0.45f),
                            size = Size(r * 2f, r * 0.9f),
                            style = Stroke(width = 1.8f)
                        )
                    }
                    ParticleKind.HEART -> {
                        val c = pt.color.copy(alpha = alpha)
                        drawCircle(c, r * 0.55f, Offset(proj.sx - r * 0.35f, proj.sy - r * 0.2f))
                        drawCircle(c, r * 0.55f, Offset(proj.sx + r * 0.35f, proj.sy - r * 0.2f))
                        heartPathScratch.reset()
                        heartPathScratch.moveTo(proj.sx - r * 0.85f, proj.sy)
                        heartPathScratch.lineTo(proj.sx, proj.sy + r * 0.95f)
                        heartPathScratch.lineTo(proj.sx + r * 0.85f, proj.sy)
                        heartPathScratch.close()
                        drawPath(heartPathScratch, c)
                    }
                    ParticleKind.LEAF_BLOSSOM -> {
                        drawOval(
                            color = pt.color.copy(alpha = alpha * 0.9f),
                            topLeft = Offset(proj.sx - r, proj.sy - r * 0.55f),
                            size = Size(r * 2f, r * 1.1f)
                        )
                    }
                    else -> {
                        drawCircle(pt.color.copy(alpha = alpha * 0.88f), r, Offset(proj.sx, proj.sy))
                    }
                }
            }
        }

        // 9. Floating 3D Feedback Texts
        for (ft in state.floatingTexts) {
            val gy = ValleyHeightfield.heightAt(ft.x, ft.y, weather, state.riverFloodLevel)
            val rise = (1f - (ft.life / ft.maxLife).coerceIn(0f, 1f)) * 42f
            val proj = cam.project(ft.x, gy + 56f + rise, ft.y) ?: continue
            val alpha = (ft.life / ft.maxLife).coerceIn(0f, 1f)
            scene.addCustom(proj.depth - 20f) {
                floatPaint.textSize = (24f * proj.perspScale).coerceIn(15f, 32f)
                floatPaint.color = ft.color.copy(alpha = alpha).toArgb()
                drawContext.canvas.nativeCanvas.drawText(ft.text, proj.sx, proj.sy, floatPaint)
            }
        }

        // 10. 3D Rain Ground Splashes across the valley during rain & storms!
        if (weather == WeatherType.HUJAN || weather == WeatherType.BADAI) {
            val count = if (scene.isLowRam) {
                if (weather == WeatherType.BADAI) 10 else 6
            } else {
                if (weather == WeatherType.BADAI) 22 else 14
            }
            for (i in 0 until count) {
                val seed = i * 97 + ((t * 3.2f).toInt()) * 31
                val rx = cam.target.x + (((seed * 73856093) % 1100) - 550)
                val rz = cam.target.z + (((seed * 19349663) % 900) - 450)
                val gy = ValleyHeightfield.heightAt(rx, rz, weather, state.riverFloodLevel) + 1.2f
                val life = ((t * 3.2f + i * 0.19f) % 1f)
                val rad = 3f + life * 13f
                val alpha = (1f - life) * 0.55f
                scene.addRing3D(
                    cx = rx,
                    y = gy,
                    cz = rz,
                    innerR = rad,
                    outerR = rad + 2.5f,
                    segments = scene.lodSegs(8),
                    color = Color(0xFFD6F4FF).copy(alpha = alpha),
                    unlit = true,
                    depthBias = 4f
                )
            }
        }

        // 11. Glowing Evening 3D Fireflies floating gently across the valley!
        if (state.minuteOfDay >= 1020 && weather != WeatherType.BADAI) {
            val duskAlpha = ((state.minuteOfDay - 1020) / 80f).coerceIn(0.25f, 1f)
            val fireflyMax = if (scene.isLowRam) 6 else 13
            for (i in 0..fireflyMax) {
                val fx = cam.target.x + sin(t * 0.42f + i * 1.9f) * 440f + cos(i * 3.1f) * 210f
                val fz = cam.target.z + cos(t * 0.36f + i * 2.3f) * 340f + sin(i * 2.7f) * 180f
                val gy = ValleyHeightfield.heightAt(fx, fz, weather, state.riverFloodLevel)
                val fy = gy + 22f + sin(t * 2.7f + i * 1.4f) * 12f
                val fProj = cam.project(fx, fy, fz) ?: continue
                val fs = fProj.perspScale
                val pulse = (0.45f + 0.55f * abs(sin(t * 3.8f + i * 1.7f))) * duskAlpha
                scene.addCustom(fProj.depth - 12f) {
                    drawCircle(Color(0xFFD8FF78).copy(alpha = 0.24f * pulse), (11f * fs).coerceAtLeast(3f), Offset(fProj.sx, fProj.sy))
                    drawCircle(Color(0xFFF3FF99).copy(alpha = 0.92f * pulse), (3.4f * fs).coerceAtLeast(1.4f), Offset(fProj.sx, fProj.sy))
                }
            }
        }

        // 12. Subtle 3D Label on Artisan Craft Station near Barn
        val (ax, az) = WorldConfig.artisanStationPos
        if (cam.isVisibleXZ(ax, az, 950f, 80f)) {
            val aGy = ValleyHeightfield.heightAt(ax, az, weather, state.riverFloodLevel)
            val ap = cam.project(ax, aGy + 54f, az)
            if (ap != null) {
                val s = ap.perspScale.coerceIn(0.65f, 1.25f)
                scene.addCustom(ap.depth - 14f) {
                    labelPaint.textSize = (17f * s).coerceIn(11f, 22f)
                    drawContext.canvas.nativeCanvas.drawText("Mesin Olahan", ap.sx, ap.sy, labelPaint)
                }
            }
        }
    }

}
