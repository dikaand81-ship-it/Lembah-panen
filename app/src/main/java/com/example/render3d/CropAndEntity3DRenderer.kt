package com.example.render3d

import android.graphics.Paint
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import com.example.data.*
import com.example.engine.WorldConfig
import com.example.render.CharacterAndAnimalRenderer.drawHarvestMoonCharacter
import com.example.render.CharacterAndAnimalRenderer.drawLivestock
import com.example.render.CropAndSoilRenderer.drawPlotCrop3D
import com.example.ui.drawItemArtwork
import com.example.ui.theme.SunGold
import kotlin.math.*

/**
 * Projects and depth-sorts all 3D raised soil mounds, timber garden beds, botanical crops,
 * Harvest Moon chibi characters, livestock, fishing lines, 3D particles, and floating labels
 * into the true-perspective Scene3DCollector!
 */
object CropAndEntity3DRenderer {

    fun addFarmFieldAndPlots3D(scene: Scene3DCollector, state: GameWorldUiState) {
        val cam = scene.camera
        val ox = WorldConfig.FARM_ORIGIN_X
        val oz = WorldConfig.FARM_ORIGIN_Y
        val fw = WorldConfig.PLOT_COLS * WorldConfig.PLOT_SIZE
        val fh = WorldConfig.PLOT_ROWS * WorldConfig.PLOT_SIZE
        val fcx = ox + fw * 0.5f
        val fcz = oz + fh * 0.5f

        // Skip entire farm terrace if camera is far across the valley
        if (hypot(fcx - cam.target.x, fcz - cam.target.z) > 1950f) return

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

        // Player's currently faced target plot
        val tx = state.player.x + when (state.player.facing) {
            FacingDir.LEFT -> -42f
            FacingDir.RIGHT -> 42f
            else -> 0f
        }
        val tz = state.player.y + when (state.player.facing) {
            FacingDir.UP -> -42f
            FacingDir.DOWN -> 42f
            else -> 0f
        }
        val targetPlot = WorldConfig.findPlotAt(tx, tz) ?: WorldConfig.findPlotAt(state.player.x, state.player.y)

        // 2. Render each visible 3D Soil Bed Mound Prism!
        for (plot in state.plots) {
            val (cx, cz) = WorldConfig.plotCenter(plot.col, plot.row)
            if (hypot(cx - cam.target.x, cz - cam.target.z) > 1380f) continue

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
                    stroke = Color(0x28241408),
                    depthBias = 16f
                )

                // Project 3D furrow ridges, compaction tracks, moisture sheen, rain puddles & dry cracks onto top face!
                val topY = baseH + 0.6f + moundH + 0.3f
                val pCenter = cam.project(cx, topY, cz)
                if (pCenter != null) {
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
                    segments = 12,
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
        val spacing = 190f
        val startX = ((cam.target.x - 860f) / spacing).toInt() * spacing
        val endX = cam.target.x + 860f
        val startZ = ((cam.target.z - 860f) / spacing).toInt() * spacing
        val endZ = cam.target.z + 860f

        var gx = startX.coerceAtLeast(120f)
        while (gx <= endX.coerceAtMost(WorldConfig.WORLD_W - 120f)) {
            var gz = startZ.coerceAtLeast(WorldConfig.MOUNTAIN_MIN_Y + 25f)
            while (gz <= endZ.coerceAtMost(WorldConfig.WORLD_H - 120f)) {
                val hash = abs((gx.toInt() * 73856093) xor (gz.toInt() * 19349663))
                val wx = gx + ((hash % 110) - 55)
                val wz = gz + (((hash / 113) % 110) - 55)

                // Keep meadow wildflowers off river, pond, mountain lake, farm plots, and plaza cobblestones
                val inFarm = wx in (WorldConfig.FARM_ORIGIN_X - 40f)..(WorldConfig.FARM_ORIGIN_X + WorldConfig.PLOT_COLS * WorldConfig.PLOT_SIZE + 40f) &&
                    wz in (WorldConfig.FARM_ORIGIN_Y - 40f)..(WorldConfig.FARM_ORIGIN_Y + WorldConfig.PLOT_ROWS * WorldConfig.PLOT_SIZE + 40f)
                val inPlaza = hypot(wx - WorldConfig.villageFountainPos.first, wz - WorldConfig.villageFountainPos.second) < 280f
                if (!inFarm && !inPlaza &&
                    !WorldConfig.isInsideRiver(wx, wz, weather, state.riverFloodLevel) &&
                    !WorldConfig.isInsideMountainLake(wx, wz) &&
                    !WorldConfig.isOnBridge(wx, wz)
                ) {
                    val wy = ValleyHeightfield.heightAt(wx, wz, weather, state.riverFloodLevel)
                    if (wy in -4f..195f) {
                        // Volumetric 3D Rounded Meadow Shrubs scattered naturally off pathways
                        if (hash % 11 == 0 && wy in 0f..145f && abs(wz - 1205f) > 95f && abs(wz - 2355f) > 95f) {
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
                                drawLine(Color(0xFF478838), Offset(proj.sx - 3f * s, proj.sy), Offset(proj.sx - 5f * s + sway, proj.sy - 11f * s), strokeWidth = (2.1f * s).coerceAtLeast(1f), cap = StrokeCap.Round)
                                drawLine(Color(0xFF69B54E), Offset(proj.sx + 1f * s, proj.sy), Offset(proj.sx + 4f * s + sway, proj.sy - 13f * s), strokeWidth = (2.1f * s).coerceAtLeast(1f), cap = StrokeCap.Round)
                                if (hash % 2 == 0) {
                                    drawCircle(flowerCol, (3.2f * s).coerceAtLeast(1.5f), Offset(proj.sx + 4f * s + sway, proj.sy - 13.5f * s))
                                    drawCircle(Color(0xFFF5B72F), (1.4f * s).coerceAtLeast(0.8f), Offset(proj.sx + 4f * s + sway, proj.sy - 13.5f * s))
                                }
                            }
                        }
                    }
                }
                gz += spacing
            }
            gx += spacing
        }

        // Fluttering 3D Butterflies on clear/cloudy sunny days!
        if (weather != WeatherType.HUJAN && weather != WeatherType.BADAI && state.minuteOfDay < 1090) {
            for (i in 0..7) {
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

        // 1. Botanical 3D Crops & Weeds anchored onto the top of each 3D raised soil mound!
        for (plot in state.plots) {
            if (plot.cropId.isEmpty() && !plot.hasWeed) continue
            val (cx, cz) = WorldConfig.plotCenter(plot.col, plot.row)
            if (hypot(cx - cam.target.x, cz - cam.target.z) > 1350f) continue

            val soilTopY = 7f + (if (plot.tilled) 7.1f else 1.2f)
            val proj = cam.project(cx, soilTopY, cz) ?: continue
            if (proj.sx < -90f || proj.sx > cam.screenW + 90f || proj.sy < -120f || proj.sy > cam.screenH + 100f) continue

            val cropScale = proj.perspScale * 1.12f
            scene.addCustom(proj.depth - 7f) {
                withTransform({
                    translate(proj.sx, proj.sy)
                    scale(cropScale, cropScale, pivot = Offset.Zero)
                    translate(-cx, -(cz + 16f))
                }) {
                    drawPlotCrop3D(plot, t, state.minuteOfDay)
                }
            }
        }

        // 1b. Pig mud wallow puddle pool inside Pig Pen during rain!
        if (state.weather == WeatherType.HUJAN || state.weather == WeatherType.BADAI) {
            val mudCx = WorldConfig.pigPenRect.center.x
            val mudCz = WorldConfig.pigPenRect.center.y
            if (hypot(mudCx - cam.target.x, mudCz - cam.target.z) < 1600f) {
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

        // 2. Livestock (Chickens, Cows, Pigs) standing on true 3D pasture elevation with camera-relative orientation
        for (animal in state.animals) {
            if (hypot(animal.x - cam.target.x, animal.y - cam.target.z) > 1600f) continue
            val gy = ValleyHeightfield.heightAt(animal.x, animal.y, weather, state.riverFloodLevel)
            val proj = cam.project(animal.x, gy, animal.y) ?: continue
            if (proj.sx < -100f || proj.sx > cam.screenW + 100f || proj.sy < -120f || proj.sy > cam.screenH + 120f) continue

            val relLeft = cameraRelativeLeft(animal.facingLeft, cam)
            val renderAnimal = if (relLeft == animal.facingLeft) animal else animal.copy(facingLeft = relLeft)
            val aScale = proj.perspScale * 1.08f
            scene.addCustom(proj.depth - 5f) {
                withTransform({
                    translate(proj.sx, proj.sy)
                    scale(aScale, aScale, pivot = Offset.Zero)
                    translate(-animal.x, -animal.y)
                }) {
                    drawLivestock(renderAnimal, t)
                }
            }
        }

        // 3. Villager NPCs + Floating Shopkeeper Sign Badges + Nameplates (Camera-relative 3D rotation!)
        for (npc in state.npcs) {
            if (hypot(npc.x - cam.target.x, npc.y - cam.target.z) > 1750f) continue
            val gy = ValleyHeightfield.heightAt(npc.x, npc.y, weather, state.riverFloodLevel)
            val proj = cam.project(npc.x, gy, npc.y) ?: continue
            if (proj.sx < -120f || proj.sx > cam.screenW + 120f || proj.sy < -160f || proj.sy > cam.screenH + 120f) continue

            val cScale = proj.perspScale * 1.08f
            val relFacing = cameraRelativeFacing(npc.facing, cam.yawRad)
            scene.addCustom(proj.depth - 6f) {
                drawHarvestMoonCharacter(
                    cx = proj.sx,
                    cy = proj.sy,
                    scale = cScale,
                    gender = npc.gender,
                    hairStyle = npc.hairStyle,
                    hairColor = npc.hairColor,
                    skinTone = npc.skinTone,
                    outfitColor = npc.outfitColor,
                    accentColor = npc.accentColor,
                    hatStyle = npc.hatStyle,
                    facing = relFacing,
                    walkPhase = npc.walkPhase,
                    hopZ = npc.hopZ,
                    isBlinking = false,
                    windStrength = state.windStrength,
                    time = t
                )
                // Crisp perspective-scaled shopkeeper badge for Pak Bima & Pak Darma!
                if (npc.opensShop || npc.opensLivestockShop) {
                    val badge = if (npc.opensShop) "TOKO BENIH" else "LAPAK TERNAK"
                    val bw = 116f * cScale.coerceIn(0.65f, 1.35f)
                    val bh = 24f * cScale.coerceIn(0.65f, 1.35f)
                    val bx = proj.sx - bw * 0.5f
                    val by = proj.sy - 108f * cScale
                    drawRoundRect(
                        color = if (npc.opensShop) Color(0xFFF5D061) else Color(0xFFFFCC80),
                        topLeft = Offset(bx, by),
                        size = Size(bw, bh),
                        cornerRadius = CornerRadius(10f * cScale, 10f * cScale)
                    )
                    shopTagPaint.textSize = (17.5f * cScale).coerceIn(11f, 24f)
                    drawContext.canvas.nativeCanvas.drawText(badge, proj.sx, by + bh * 0.75f, shopTagPaint)
                }
                labelPaint.textSize = (21f * cScale).coerceIn(13f, 28f)
                drawContext.canvas.nativeCanvas.drawText(npc.name, proj.sx, proj.sy - 72f * cScale, labelPaint)
            }
        }

        // 4. Player Character standing on true 3D elevation (climbs 3D arched bridges & turns cleanly with 3D camera orbit!)
        run {
            val p = state.player
            val app = state.appearance
            val gy = ValleyHeightfield.heightAt(p.x, p.y, weather, state.riverFloodLevel)
            val proj = cam.project(p.x, gy, p.y)
            if (proj != null) {
                val pScale = proj.perspScale * 1.14f
                val relFacing = cameraRelativeFacing(p.facing, cam.yawRad)
                scene.addCustom(proj.depth - 8f) {
                    drawHarvestMoonCharacter(
                        cx = proj.sx,
                        cy = proj.sy,
                        scale = pScale,
                        gender = app.gender,
                        hairStyle = app.hairStyle,
                        hairColor = GameCatalog.hairColors[app.hairColorIndex],
                        skinTone = GameCatalog.skinTones[app.skinToneIndex],
                        outfitColor = GameCatalog.outfitColors[app.outfitColorIndex],
                        accentColor = SunGold,
                        hatStyle = app.hatStyle,
                        facing = relFacing,
                        walkPhase = p.walkPhase,
                        hopZ = p.stepHopZ,
                        isBlinking = p.blinkTimer < 0f,
                        equippedTool = state.selectedTool,
                        toolSwingProgress = p.toolSwingProgress,
                        windStrength = state.windStrength,
                        time = t
                    )
                }
            }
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
                    val mid = Offset((rodTip.sx + bobProj.sx) * 0.5f, (rodTip.sy + bobProj.sy) * 0.5f + 16f)
                    val line = Path().apply {
                        moveTo(rodTip.sx, rodTip.sy)
                        quadraticTo(mid.x, mid.y, bobProj.sx, bobProj.sy)
                    }
                    drawPath(line, Color(0xEEFFFFFF), style = Stroke(width = 1.8f))
                    val bs = bobProj.perspScale
                    drawCircle(Color(0xFFE53935), 7f * bs, Offset(bobProj.sx, bobProj.sy - 2f * bs))
                    drawCircle(Color.White, 5f * bs, Offset(bobProj.sx, bobProj.sy + 2f * bs))
                }
            }
        }

        // 6. Bouncing 3D Feed Pellets with ground contact shadows
        for (pellet in state.feedPellets) {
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
                        val hp = Path().apply {
                            moveTo(proj.sx - r * 0.85f, proj.sy)
                            lineTo(proj.sx, proj.sy + r * 0.95f)
                            lineTo(proj.sx + r * 0.85f, proj.sy)
                            close()
                        }
                        drawPath(hp, c)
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
    }

    private fun cameraRelativeFacing(worldFacing: FacingDir, yawRad: Float): FacingDir {
        val (fx, fz) = when (worldFacing) {
            FacingDir.DOWN -> 0f to 1f
            FacingDir.UP -> 0f to -1f
            FacingDir.RIGHT -> 1f to 0f
            FacingDir.LEFT -> -1f to 0f
        }
        val cosY = cos(yawRad)
        val sinY = sin(yawRad)
        val rx = fx * cosY - fz * sinY
        val rz = fx * sinY + fz * cosY
        return if (abs(rx) > abs(rz)) {
            if (rx >= 0f) FacingDir.RIGHT else FacingDir.LEFT
        } else {
            if (rz >= 0f) FacingDir.DOWN else FacingDir.UP
        }
    }

    private fun cameraRelativeLeft(facingLeft: Boolean, cam: Camera3D): Boolean {
        val fx = if (facingLeft) -1f else 1f
        val rx = fx * cam.rightXZ().first
        return rx < 0f
    }
}
