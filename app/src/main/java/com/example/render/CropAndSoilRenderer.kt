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
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.lerp
import com.example.data.*
import com.example.engine.WorldConfig
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

object CropAndSoilRenderer {

    /**
     * Computes dynamic 3D sunlight shadow vector from in-game time of day.
     * Morning casts long shadows to the left-down; noon is tight & vertical; late afternoon casts long right-down shadows.
     */
    fun sunShadowOffset(minuteOfDay: Int): Pair<Float, Float> {
        val dayFrac = ((minuteOfDay - 390f) / 750f).coerceIn(0f, 1f) // 06:30 -> 19:00
        val sx = lerpFloat(-13f, 15f, dayFrac)
        val sy = 5f + abs(dayFrac - 0.5f) * 8f
        return Pair(sx, sy)
    }

    private fun lerpFloat(a: Float, b: Float, t: Float): Float = a + (b - a) * t

    /**
     * Draws the 3D terraced farm garden frame and every richly textured, weather-reactive 3D soil plot.
     */
    fun DrawScope.drawFarmFieldArea3D(state: GameWorldUiState, viewBounds: Rect) {
        val ox = WorldConfig.FARM_ORIGIN_X
        val oy = WorldConfig.FARM_ORIGIN_Y
        val w = WorldConfig.PLOT_COLS * WorldConfig.PLOT_SIZE
        val h = WorldConfig.PLOT_ROWS * WorldConfig.PLOT_SIZE

        val fieldRect = Rect(ox - 40f, oy - 40f, ox + w + 40f, oy + h + 50f)
        if (!fieldRect.overlaps(viewBounds)) return

        val isRaining = state.weather == WeatherType.HUJAN || state.weather == WeatherType.BADAI
        val time = state.worldTime

        // 3D Raised Timber Garden Terrace: soft cast drop-shadow underneath
        drawRoundRect(
            color = Color(0x3E1D2E14),
            topLeft = Offset(ox - 16f, oy - 8f),
            size = Size(w + 42f, h + 46f),
            cornerRadius = CornerRadius(22f, 22f)
        )
        // 3D Extruded front & right wooden retaining wall (gives genuine 3D raised terrace depth!)
        drawRoundRect(
            color = Color(0xFF5D3A1F),
            topLeft = Offset(ox - 20f, oy - 12f),
            size = Size(w + 40f, h + 42f),
            cornerRadius = CornerRadius(20f, 20f)
        )
        drawRoundRect(
            color = Color(0xFF7D522F),
            topLeft = Offset(ox - 20f, oy - 18f),
            size = Size(w + 40f, h + 36f),
            cornerRadius = CornerRadius(20f, 20f)
        )
        // Rich dark loam garden bed base inside the timber border
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = if (isRaining) {
                    listOf(Color(0xFF476F38), Color(0xFF3A5C2E))
                } else {
                    listOf(Color(0xFF5B9142), Color(0xFF4C7C37))
                },
                startY = oy - 10f,
                endY = oy + h + 10f
            ),
            topLeft = Offset(ox - 12f, oy - 12f),
            size = Size(w + 24f, h + 24f),
            cornerRadius = CornerRadius(14f, 14f)
        )
        // Corner timber posts with sunlit top caps (3D pegs)
        for (px in listOf(ox - 18f, ox + w + 10f)) {
            for (py in listOf(oy - 18f, oy + h + 8f)) {
                drawRoundRect(Color(0xFF4E2F18), Offset(px, py), Size(12f, 18f), CornerRadius(3f, 3f))
                drawRoundRect(Color(0xFF9C6B42), Offset(px, py - 2f), Size(12f, 9f), CornerRadius(3f, 3f))
            }
        }

        // Target tile currently faced by player
        val (tx, ty) = Pair(
            state.player.x + when (state.player.facing) {
                FacingDir.LEFT -> -42f; FacingDir.RIGHT -> 42f; else -> 0f
            },
            state.player.y + when (state.player.facing) {
                FacingDir.UP -> -42f; FacingDir.DOWN -> 42f; else -> 0f
            }
        )
        val targetPlot = WorldConfig.findPlotAt(tx, ty)

        // Draw every visible soil plot with 3D raised furrows, specular wetness & organic texture!
        for (plot in state.plots) {
            val x = ox + plot.col * WorldConfig.PLOT_SIZE
            val y = oy + plot.row * WorldConfig.PLOT_SIZE
            if (x + WorldConfig.PLOT_SIZE < viewBounds.left || x > viewBounds.right ||
                y + WorldConfig.PLOT_SIZE < viewBounds.top || y > viewBounds.bottom
            ) continue

            val pad = 3.5f
            val innerSize = WorldConfig.PLOT_SIZE - pad * 2f
            val seedHash = (plot.col * 37 + plot.row * 73)

            if (plot.tilled) {
                val m = plot.moisture.coerceIn(0f, 1f)
                val dryTop = Color(0xFFC99762)
                val wetTop = Color(0xFF6B4223)
                val dryBody = Color(0xFFA97542)
                val wetBody = Color(0xFF4D2D16)
                val dryShadow = Color(0xFF7D5128)
                val wetShadow = Color(0xFF301A0B)

                val soilTop = lerp(dryTop, wetTop, m)
                val soilBody = lerp(dryBody, wetBody, m)
                val soilDeep = lerp(dryShadow, wetShadow, m)

                // 3D mound underside shadow & raised front lip thickness
                drawRoundRect(
                    color = Color(0x4A211206),
                    topLeft = Offset(x + pad + 1f, y + pad + 5f),
                    size = Size(innerSize, innerSize - 1f),
                    cornerRadius = CornerRadius(11f, 11f)
                )
                drawRoundRect(
                    color = soilDeep,
                    topLeft = Offset(x + pad, y + pad + 3f),
                    size = Size(innerSize, innerSize - 1f),
                    cornerRadius = CornerRadius(10f, 10f)
                )

                // Sculpted main soil bed with top-left sunlit gradient
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(soilTop, soilBody),
                        startY = y + pad,
                        endY = y + pad + innerSize
                    ),
                    topLeft = Offset(x + pad, y + pad),
                    size = Size(innerSize, innerSize - 2.5f),
                    cornerRadius = CornerRadius(10f, 10f)
                )

                // 3 sculpted 3D furrow ridges (each ridge has sunlit crest + shaded trough!)
                for (r in 0..2) {
                    val fy = y + pad + 11f + r * 16f
                    val startX = x + pad + 6.5f
                    val endX = x + pad + innerSize - 6.5f
                    // Deep trough shadow beneath ridge
                    drawLine(
                        color = soilDeep.copy(alpha = 0.82f),
                        start = Offset(startX, fy + 2.8f),
                        end = Offset(endX, fy + 2.8f),
                        strokeWidth = 4.2f,
                        cap = StrokeCap.Round
                    )
                    // Sunlit ridge crest on top
                    drawLine(
                        color = lerp(soilTop, Color(0xFFFFE4BE), if (m > 0.6f) 0.14f else 0.24f),
                        start = Offset(startX + 1f, fy - 1.2f),
                        end = Offset(endX - 1f, fy - 1.2f),
                        strokeWidth = 2.6f,
                        cap = StrokeCap.Round
                    )
                }

                // Rich organic soil crumbs & tiny river pebbles (deterministic per tile)
                for (k in 0..4) {
                    val px = x + pad + 9f + ((seedHash + k * 19) % 40)
                    val py = y + pad + 8f + ((seedHash + k * 29) % 38)
                    val colDot = if (k % 2 == 0) soilDeep.copy(alpha = 0.55f) else soilTop.copy(alpha = 0.6f)
                    drawCircle(colDot, 1.5f + (k % 2) * 0.7f, Offset(px, py))
                }

                // Dry polygonal cracks when soil needs water
                if (m < 0.24f) {
                    val crack = Color(0x66563216)
                    drawLine(crack, Offset(x + 15f, y + 18f), Offset(x + 27f, y + 29f), strokeWidth = 1.6f)
                    drawLine(crack, Offset(x + 27f, y + 29f), Offset(x + 44f, y + 24f), strokeWidth = 1.4f)
                    drawLine(crack, Offset(x + 27f, y + 29f), Offset(x + 22f, y + 44f), strokeWidth = 1.3f)
                }

                // Glossy wet moisture sheen & rain puddles when freshly watered / raining
                if (m > 0.72f) {
                    val sheenAlpha = ((m - 0.72f) / 0.28f) * (if (isRaining) 0.42f else 0.22f)
                    drawOval(
                        color = Color(0xFFB5E8FF).copy(alpha = sheenAlpha),
                        topLeft = Offset(x + 12f, y + 14f),
                        size = Size(24f, 8f)
                    )
                    if (isRaining && m > 0.85f) {
                        val rippleR = 5f + ((time * 12f + seedHash) % 11f)
                        drawOval(
                            color = Color(0x558BD9F7),
                            topLeft = Offset(x + 14f, y + 27f),
                            size = Size(34f, 15f)
                        )
                        drawOval(
                            color = Color.White.copy(alpha = (1f - (rippleR - 5f) / 11f) * 0.45f),
                            topLeft = Offset(x + 31f - rippleR, y + 34f - rippleR * 0.45f),
                            size = Size(rippleR * 2f, rippleR * 0.9f),
                            style = Stroke(1.3f)
                        )
                    }
                }
            } else {
                // Lush organic untilled clover & grass meadow tile (soft, varied, non-blocky!)
                val turfTop = if (isRaining) Color(0xFF5A9447) else Color(0xFF72B454)
                val turfBottom = if (isRaining) Color(0xFF4C803D) else Color(0xFF609E46)
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(turfTop, turfBottom), y + pad, y + pad + innerSize),
                    topLeft = Offset(x + pad, y + pad),
                    size = Size(innerSize, innerSize),
                    cornerRadius = CornerRadius(11f, 11f)
                )
                // Soft grass blade & clover accents
                val gx = x + 16f + (seedHash % 24)
                val gy = y + 26f + ((seedHash * 3) % 22)
                drawLine(Color(0xFF478336), Offset(gx, gy), Offset(gx - 3f, gy - 7f), strokeWidth = 1.8f, cap = StrokeCap.Round)
                drawLine(Color(0xFF8BD068), Offset(gx + 2f, gy), Offset(gx + 5f, gy - 8f), strokeWidth = 1.8f, cap = StrokeCap.Round)
                if (seedHash % 5 == 0) {
                    drawCircle(Color(0xFFFFF8C4), 2.3f, Offset(gx + 10f, gy - 4f))
                    drawCircle(Color(0xFFF5B72F), 1.1f, Offset(gx + 10f, gy - 4f))
                }
            }

            // Soft glowing golden 3D frame around targeted plot
            if (targetPlot != null && targetPlot.first == plot.col && targetPlot.second == plot.row) {
                val pulse = 0.72f + 0.25f * sin(time * 6f)
                drawRoundRect(
                    color = Color(0xFFFFF5B8).copy(alpha = pulse),
                    topLeft = Offset(x + 2.5f, y + 2.5f),
                    size = Size(WorldConfig.PLOT_SIZE - 5f, WorldConfig.PLOT_SIZE - 5f),
                    cornerRadius = CornerRadius(11f, 11f),
                    style = Stroke(width = 3.2f)
                )
            }
        }
    }

    /**
     * Draws an ultra-detailed botanical 3D-shaded crop or weed with Hooke's law wind & player-brush physics sway!
     */
    fun DrawScope.drawPlotCrop3D(
        plot: FarmPlotState,
        time: Float,
        minuteOfDay: Int
    ) {
        val (cx, cy) = WorldConfig.plotCenter(plot.col, plot.row)
        val baseY = cy + 16f
        val swayDeg = plot.swayAngle * 54f
        val (shX, shY) = sunShadowOffset(minuteOfDay)
        val bScale = plot.bounceScale.coerceIn(0.9f, 1.25f)

        if (plot.hasWeed) {
            // Directional ground shadow
            drawOval(Color(0x33000000), Offset(cx - 14f + shX * 0.25f, baseY - 3f + shY * 0.15f), Size(28f, 10f))
            rotate(degrees = swayDeg, pivot = Offset(cx, baseY)) {
                for (i in -2..2) {
                    val dir = i * 0.55f
                    val blade = Path().apply {
                        moveTo(cx + i * 2f, baseY)
                        quadraticTo(
                            cx + dir * 13f,
                            baseY - 15f,
                            cx + dir * 19f,
                            baseY - 24f + abs(i) * 2.5f
                        )
                    }
                    val c = if (i % 2 == 0) Color(0xFF3E8E3A) else Color(0xFF63B34E)
                    drawPath(blade, c, style = Stroke(3.6f, cap = StrokeCap.Round))
                }
                // Tiny lilac wildflower on weed tuft
                drawCircle(Color(0xFFEBD6FF), 3.4f, Offset(cx + 5f, baseY - 22f))
                drawCircle(Color(0xFFFFE066), 1.6f, Offset(cx + 5f, baseY - 22f))
            }
            return
        }

        if (plot.cropId.isEmpty()) return
        val crop = GameCatalog.cropById[plot.cropId] ?: return
        val stage = plot.stage
        val wiltFrac = ((0.75f - plot.health) / 0.6f).coerceIn(0f, 1f)
        val leafBase = lerp(crop.leafColor, Color(0xFFA89942), wiltFrac * 0.72f)
        val darkLeaf = lerp(leafBase, Color(0xFF14381A), 0.36f)
        val lightLeaf = lerp(leafBase, Color(0xFFE7FF9E), 0.34f * (1f - wiltFrac * 0.6f))

        // Dynamic directional 3D sunlight shadow on the soil beneath the plant
        val shadowW = 18f + stage * 5.5f
        val shadowH = 7f + stage * 1.8f
        drawOval(
            color = Color(0x3D1C0F06),
            topLeft = Offset(cx - shadowW * 0.5f + shX * (0.22f + stage * 0.08f), baseY - shadowH * 0.45f + shY * 0.15f),
            size = Size(shadowW, shadowH)
        )

        val healthScaleY = bScale * (1f - wiltFrac * 0.18f)
        scale(scaleX = bScale, scaleY = healthScaleY, pivot = Offset(cx, baseY)) {
            rotate(degrees = swayDeg + wiltFrac * 11f, pivot = Offset(cx, baseY)) {
                when (stage) {
                    0 -> {
                        // Plump planted seeds nestled in tiny 3D soil dimples
                        for ((dx, dy) in listOf(-9f to -6f, 7f to -9f, 1f to -2f, -4f to -11f)) {
                            drawOval(Color(0x44321D0E), Offset(cx + dx - 4f, baseY + dy - 2f), Size(8f, 4.5f))
                            drawOval(Color(0xFFF0D488), Offset(cx + dx - 3f, baseY + dy - 3.5f), Size(6f, 4.2f))
                            drawCircle(Color.White.copy(alpha = 0.6f), 1.1f, Offset(cx + dx - 1f, baseY + dy - 2.2f))
                        }
                    }

                    1 -> {
                        // Fresh twin-cotyledon sprout with bright dewdrop
                        drawLine(darkLeaf, Offset(cx, baseY), Offset(cx, baseY - 14f), strokeWidth = 3.4f, cap = StrokeCap.Round)
                        drawLeafBlade(cx, baseY - 12f, -13f, -19f, crop.leafColor, lightLeaf)
                        drawLeafBlade(cx, baseY - 12f, 13f, -19f, crop.leafColor, lightLeaf)
                        if (plot.moisture > 0.55f) {
                            drawCircle(Color(0xCCE0F7FF), 2.1f, Offset(cx + 8f, baseY - 18f))
                        }
                    }

                    2 -> {
                        // Layered 3D leafy young plant with depth leaves
                        drawLine(darkLeaf, Offset(cx, baseY), Offset(cx, baseY - 22f), strokeWidth = 4.2f, cap = StrokeCap.Round)
                        // Back dark leaves
                        drawLeafBlade(cx - 2f, baseY - 12f, -20f, -17f, darkLeaf, crop.leafColor)
                        drawLeafBlade(cx + 2f, baseY - 12f, 20f, -17f, darkLeaf, crop.leafColor)
                        // Front bright leaves
                        drawLeafBlade(cx, baseY - 18f, -16f, -29f, crop.leafColor, lightLeaf)
                        drawLeafBlade(cx, baseY - 18f, 16f, -29f, crop.leafColor, lightLeaf)
                        drawOval(lightLeaf, Offset(cx - 6f, baseY - 30f), Size(12f, 8f))
                    }

                    3 -> {
                        // Full lush budding foliage with delicate blossoms hinting the fruit!
                        drawLine(darkLeaf, Offset(cx, baseY), Offset(cx, baseY - 28f), strokeWidth = 4.8f, cap = StrokeCap.Round)
                        drawCircle(darkLeaf, 14f, Offset(cx - 10f, baseY - 18f))
                        drawCircle(darkLeaf, 14f, Offset(cx + 10f, baseY - 18f))
                        drawCircle(crop.leafColor, 14f, Offset(cx - 7f, baseY - 25f))
                        drawCircle(crop.leafColor, 14f, Offset(cx + 8f, baseY - 25f))
                        drawCircle(lightLeaf, 11f, Offset(cx, baseY - 31f))
                        // Delicate tiny flowers / early fruit buds
                        for ((bx, by) in listOf(-8f to -24f, 9f to -22f, 1f to -32f)) {
                            drawCircle(Color(0xFFFFF8E8), 4.2f, Offset(cx + bx, baseY + by))
                            drawCircle(crop.accentColor, 2.4f, Offset(cx + bx, baseY + by))
                        }
                    }

                    else -> {
                        // Stage 4: Lush, ultra-detailed 3D mature vegetable ready to harvest!
                        drawMatureCrop3D(crop, cx, baseY, darkLeaf, lightLeaf)
                        // Floating warm golden harvest star-glint!
                        val pulse = 0.45f + 0.55f * sin(time * 5.2f + plot.col * 1.3f + plot.row)
                        val gx = cx + 15f
                        val gy = baseY - 38f - sin(time * 3.2f + plot.col) * 3f
                        drawLine(Color(0xFFFFF7A6).copy(alpha = pulse), Offset(gx - 5f, gy), Offset(gx + 5f, gy), strokeWidth = 2f, cap = StrokeCap.Round)
                        drawLine(Color(0xFFFFF7A6).copy(alpha = pulse), Offset(gx, gy - 5f), Offset(gx, gy + 5f), strokeWidth = 2f, cap = StrokeCap.Round)
                        drawCircle(Color.White.copy(alpha = pulse), 2.2f, Offset(gx, gy))
                    }
                }
            }
        }
    }

    private fun DrawScope.drawLeafBlade(
        ox: Float,
        oy: Float,
        dx: Float,
        dy: Float,
        baseColor: Color,
        hiColor: Color
    ) {
        val tipX = ox + dx
        val tipY = oy + dy
        val midX = ox + dx * 0.55f
        val midY = oy + dy * 0.45f
        val perpX = -dy * 0.26f
        val perpY = dx * 0.26f
        val leaf = Path().apply {
            moveTo(ox, oy)
            quadraticTo(midX + perpX, midY + perpY, tipX, tipY)
            quadraticTo(midX - perpX, midY - perpY, ox, oy)
            close()
        }
        drawPath(leaf, baseColor)
        drawLine(hiColor.copy(alpha = 0.7f), Offset(ox, oy), Offset(tipX * 0.85f + ox * 0.15f, tipY * 0.85f + oy * 0.15f), strokeWidth = 1.4f, cap = StrokeCap.Round)
    }

    private fun DrawScope.drawMatureCrop3D(
        crop: CropType,
        cx: Float,
        baseY: Float,
        darkLeaf: Color,
        lightLeaf: Color
    ) {
        when (crop.id) {
            "turnip" -> {
                // Lush fanning green turnip leaves with sunlit veins
                drawLeafBlade(cx, baseY - 14f, -20f, -24f, darkLeaf, crop.leafColor)
                drawLeafBlade(cx, baseY - 14f, 20f, -24f, darkLeaf, crop.leafColor)
                drawLeafBlade(cx, baseY - 16f, -11f, -30f, crop.leafColor, lightLeaf)
                drawLeafBlade(cx, baseY - 16f, 11f, -30f, crop.leafColor, lightLeaf)
                drawLeafBlade(cx, baseY - 17f, 0f, -34f, lightLeaf, Color(0xFFE6FFB8))
                // 3D glossy porcelain-white & lavender-crown plump turnip bulb
                drawOval(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFFFFFFF), Color(0xFFF3ECE0), Color(0xFFD6C9B8)),
                        center = Offset(cx - 5f, baseY - 12f),
                        radius = 22f
                    ),
                    topLeft = Offset(cx - 15f, baseY - 21f),
                    size = Size(30f, 23f)
                )
                // Royal purple-magenta crown blush
                drawArc(
                    brush = Brush.verticalGradient(listOf(Color(0xFFB36ED6), Color(0xFFE0B4F0)), baseY - 21f, baseY - 8f),
                    startAngle = 185f,
                    sweepAngle = 170f,
                    useCenter = true,
                    topLeft = Offset(cx - 15f, baseY - 21f),
                    size = Size(30f, 16f)
                )
                drawOval(Color(0x3340204C), Offset(cx - 15f, baseY - 21f), Size(30f, 23f), style = Stroke(1.3f))
                // Crisp specular sheen
                drawOval(Color.White.copy(alpha = 0.8f), Offset(cx - 9f, baseY - 14f), Size(7f, 4.5f))
            }

            "carrot" -> {
                // Airy feathery fern carrot tops swaying overhead
                for (dx in listOf(-15f, -7f, 0f, 7f, 15f)) {
                    val col = if (abs(dx) > 10f) darkLeaf else if (dx == 0f) lightLeaf else crop.leafColor
                    drawLine(col, Offset(cx, baseY - 14f), Offset(cx + dx, baseY - 40f + abs(dx) * 0.4f), strokeWidth = 3.2f, cap = StrokeCap.Round)
                    drawCircle(col, 4.2f, Offset(cx + dx, baseY - 40f + abs(dx) * 0.4f))
                    drawCircle(lightLeaf, 2.8f, Offset(cx + dx * 0.7f, baseY - 31f))
                }
                // Plump 3D bright orange carrot peeking proudly from soil mound
                val root = Path().apply {
                    moveTo(cx - 13f, baseY - 17f)
                    quadraticTo(cx, baseY - 21f, cx + 13f, baseY - 17f)
                    lineTo(cx + 3f, baseY + 4f)
                    quadraticTo(cx, baseY + 6f, cx - 3f, baseY + 4f)
                    close()
                }
                drawPath(
                    root,
                    brush = Brush.horizontalGradient(
                        colors = listOf(Color(0xFFFF9C42), Color(0xFFF27318), Color(0xFFC44D0B)),
                        startX = cx - 13f,
                        endX = cx + 13f
                    )
                )
                drawLine(Color(0xB39E3B08), Offset(cx - 8f, baseY - 12f), Offset(cx + 4f, baseY - 12f), strokeWidth = 1.6f, cap = StrokeCap.Round)
                drawLine(Color(0xB39E3B08), Offset(cx - 5f, baseY - 6f), Offset(cx + 6f, baseY - 6f), strokeWidth = 1.5f, cap = StrokeCap.Round)
                drawOval(Color(0x99FFF2C2), Offset(cx - 8f, baseY - 16f), Size(5f, 8f))
            }

            "tomato" -> {
                // Cross-tied 3D bamboo trellis stake
                drawLine(Color(0xFF8C6432), Offset(cx + 2f, baseY), Offset(cx + 2f, baseY - 52f), strokeWidth = 4.6f, cap = StrokeCap.Round)
                drawLine(Color(0xFFC89D5C), Offset(cx + 1f, baseY - 2f), Offset(cx + 1f, baseY - 51f), strokeWidth = 1.8f, cap = StrokeCap.Round)
                drawLine(Color(0xFF9C723A), Offset(cx - 14f, baseY - 34f), Offset(cx + 16f, baseY - 34f), strokeWidth = 3f, cap = StrokeCap.Round)
                // Lush layered vine bush
                drawCircle(darkLeaf, 16f, Offset(cx - 9f, baseY - 24f))
                drawCircle(darkLeaf, 16f, Offset(cx + 10f, baseY - 26f))
                drawCircle(crop.leafColor, 15f, Offset(cx - 5f, baseY - 34f))
                drawCircle(crop.leafColor, 14f, Offset(cx + 8f, baseY - 36f))
                drawCircle(lightLeaf, 12f, Offset(cx, baseY - 43f))
                // 4 glossy 3D heirloom ruby tomatoes with green calyx star caps!
                val fruits = listOf(
                    Offset(cx - 11f, baseY - 21f) to 8.2f,
                    Offset(cx + 10f, baseY - 24f) to 8.0f,
                    Offset(cx - 2f, baseY - 35f) to 7.4f,
                    Offset(cx + 8f, baseY - 40f) to 6.5f
                )
                for ((pos, r) in fruits) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFFFF6E5C), Color(0xFFE03126), Color(0xFF9E1912)),
                            center = Offset(pos.x - r * 0.3f, pos.y - r * 0.3f),
                            radius = r * 1.4f
                        ),
                        radius = r,
                        center = pos
                    )
                    // Green star calyx cap
                    drawCircle(Color(0xFF2B6E2A), r * 0.34f, Offset(pos.x, pos.y - r * 0.72f))
                    // Crisp white specular dot
                    drawCircle(Color.White.copy(alpha = 0.85f), r * 0.28f, Offset(pos.x - r * 0.32f, pos.y - r * 0.3f))
                }
            }

            "corn" -> {
                // Architectural tall 3D golden-stalk corn with graceful arching leaves & plump golden cobs!
                drawLine(darkLeaf, Offset(cx + 1f, baseY), Offset(cx + 1f, baseY - 56f), strokeWidth = 7f, cap = StrokeCap.Round)
                drawLine(crop.leafColor, Offset(cx - 1f, baseY), Offset(cx - 1f, baseY - 56f), strokeWidth = 3.5f, cap = StrokeCap.Round)
                // Arching ribbon leaves
                val l1 = Path().apply { moveTo(cx, baseY - 14f); quadraticTo(cx - 25f, baseY - 28f, cx - 23f, baseY - 8f) }
                val l2 = Path().apply { moveTo(cx, baseY - 24f); quadraticTo(cx + 26f, baseY - 38f, cx + 23f, baseY - 14f) }
                val l3 = Path().apply { moveTo(cx, baseY - 36f); quadraticTo(cx - 22f, baseY - 48f, cx - 19f, baseY - 30f) }
                drawPath(l1, darkLeaf, style = Stroke(5.5f, cap = StrokeCap.Round))
                drawPath(l2, crop.leafColor, style = Stroke(5.5f, cap = StrokeCap.Round))
                drawPath(l3, lightLeaf, style = Stroke(4.5f, cap = StrokeCap.Round))
                // Two plump golden ears with kernel shading & husks
                for ((ex, ey) in listOf(-13f to -38f, 3f to -45f)) {
                    drawOval(
                        brush = Brush.horizontalGradient(
                            colors = listOf(Color(0xFFFFEA78), Color(0xFFF5C12C), Color(0xFFC98B14)),
                            startX = cx + ex,
                            endX = cx + ex + 11f
                        ),
                        topLeft = Offset(cx + ex, baseY + ey),
                        size = Size(11f, 20f)
                    )
                    // Subtle kernel rows
                    for (ky in 0..3) {
                        drawLine(
                            Color(0x559E6808),
                            Offset(cx + ex + 2f, baseY + ey + 4f + ky * 4f),
                            Offset(cx + ex + 9f, baseY + ey + 4f + ky * 4f),
                            strokeWidth = 1.1f
                        )
                    }
                    // Husk cradle
                    drawArc(lightLeaf, 15f, 150f, true, Offset(cx + ex - 1f, baseY + ey + 10f), Size(13f, 12f))
                }
                // Feather tassel plume at peak
                for (tx in listOf(-6f, 0f, 6f)) {
                    drawLine(Color(0xFFEBD071), Offset(cx, baseY - 54f), Offset(cx + tx, baseY - 64f), strokeWidth = 2.2f, cap = StrokeCap.Round)
                }
            }

            "strawberry" -> {
                // Lush serrated berry bush + white blossoms + glossy ruby heart berries!
                drawCircle(darkLeaf, 15f, Offset(cx - 11f, baseY - 14f))
                drawCircle(darkLeaf, 15f, Offset(cx + 11f, baseY - 14f))
                drawCircle(crop.leafColor, 15f, Offset(cx - 6f, baseY - 21f))
                drawCircle(crop.leafColor, 15f, Offset(cx + 7f, baseY - 21f))
                drawCircle(lightLeaf, 12f, Offset(cx, baseY - 26f))
                // 4 heart-shaped ruby strawberries with golden seed speckles & green leaf caps
                val berries = listOf(
                    Offset(cx - 12f, baseY - 11f),
                    Offset(cx + 11f, baseY - 12f),
                    Offset(cx - 1f, baseY - 21f),
                    Offset(cx + 7f, baseY - 26f)
                )
                for (pos in berries) {
                    val berry = Path().apply {
                        moveTo(pos.x - 6f, pos.y - 4f)
                        quadraticTo(pos.x, pos.y - 8f, pos.x + 6f, pos.y - 4f)
                        quadraticTo(pos.x + 6f, pos.y + 5f, pos.x, pos.y + 8f)
                        quadraticTo(pos.x - 6f, pos.y + 5f, pos.x - 6f, pos.y - 4f)
                        close()
                    }
                    drawPath(
                        berry,
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFFFF5978), Color(0xFFE02446), Color(0xFF9C122D)),
                            center = Offset(pos.x - 2f, pos.y - 2f),
                            radius = 10f
                        )
                    )
                    drawCircle(Color(0xFF2D7D32), 2.8f, Offset(pos.x, pos.y - 5.5f))
                    drawCircle(Color(0xFFFFEE99), 1.1f, Offset(pos.x - 2f, pos.y))
                    drawCircle(Color(0xFFFFEE99), 1.1f, Offset(pos.x + 2f, pos.y + 1.5f))
                    drawCircle(Color(0xFFFFEE99), 1.0f, Offset(pos.x, pos.y + 4f))
                }
                // Delicate 5-petal white strawberry blossom
                val fx = cx - 9f
                val fy = baseY - 27f
                for (a in 0..4) {
                    val rad = a * (2f * PI.toFloat() / 5f)
                    drawCircle(Color.White, 2.4f, Offset(fx + cos(rad) * 3f, fy + sin(rad) * 3f))
                }
                drawCircle(Color(0xFFFFD54F), 2f, Offset(fx, fy))
            }

            "cabbage" -> {
                // Sculptural layered 3D cabbage rosette with ruffled outer leaves & dewy core!
                for (ang in listOf(0f, 60f, 120f, 180f, 240f, 300f)) {
                    val rad = ang * PI.toFloat() / 180f
                    drawCircle(darkLeaf, 11.5f, Offset(cx + cos(rad) * 12f, baseY - 15f + sin(rad) * 8f))
                }
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFBDF296), Color(0xFF66C458), Color(0xFF2F7A35)),
                        center = Offset(cx - 5f, baseY - 21f),
                        radius = 22f
                    ),
                    radius = 17.5f,
                    center = Offset(cx, baseY - 16f)
                )
                // Overlapping curly inner leaf arcs
                drawArc(Color(0xFFE4FAD4), 195f, 130f, false, Offset(cx - 12f, baseY - 27f), Size(24f, 18f), style = Stroke(2.4f, cap = StrokeCap.Round))
                drawArc(Color(0xFF3E8E40), 25f, 130f, false, Offset(cx - 11f, baseY - 23f), Size(22f, 16f), style = Stroke(2.2f, cap = StrokeCap.Round))
                drawCircle(Color(0xFFDFFAC8), 7.5f, Offset(cx - 1f, baseY - 17f))
                // Morning dewdrop
                drawCircle(Color(0xDDE0F7FF), 2.3f, Offset(cx + 7f, baseY - 23f))
            }

            "pumpkin" -> {
                // Sprawling broad scalloped leaves & curly vine tendrils
                drawLeafBlade(cx - 10f, baseY - 10f, -18f, -14f, darkLeaf, crop.leafColor)
                drawLeafBlade(cx + 10f, baseY - 10f, 18f, -14f, darkLeaf, crop.leafColor)
                drawArc(crop.leafColor, 180f, 240f, false, Offset(cx + 16f, baseY - 22f), Size(10f, 10f), style = Stroke(2f, cap = StrokeCap.Round))
                // Big heavily-ribbed 3D pumpkin (back lobes -> side lobes -> sunlit front lobe!)
                drawOval(Color(0xFFB84E0A), Offset(cx - 21f, baseY - 26f), Size(42f, 28f))
                drawOval(
                    brush = Brush.verticalGradient(listOf(Color(0xFFF5821F), Color(0xFFC8560C)), baseY - 27f, baseY + 2f),
                    topLeft = Offset(cx - 16f, baseY - 27f),
                    size = Size(32f, 29f)
                )
                drawOval(
                    brush = Brush.verticalGradient(listOf(Color(0xFFFFA53B), Color(0xFFE66B14)), baseY - 28f, baseY + 2f),
                    topLeft = Offset(cx - 9f, baseY - 28f),
                    size = Size(18f, 30f)
                )
                // Glossy sunlit shoulder highlight
                drawOval(Color(0x88FFE7B3), Offset(cx - 6f, baseY - 23f), Size(6f, 11f))
                // Twisted sturdy woody green stem
                val stem = Path().apply {
                    moveTo(cx - 2f, baseY - 26f)
                    quadraticTo(cx, baseY - 35f, cx + 6f, baseY - 36f)
                }
                drawPath(stem, Color(0xFF477832), style = Stroke(5f, cap = StrokeCap.Round))
                drawPath(stem, Color(0xFF72AA4C), style = Stroke(2f, cap = StrokeCap.Round))
            }

            else -> {
                // Potato: lush bushy top with white-gold flowers + 3D russet tubers resting in soil!
                drawCircle(darkLeaf, 14f, Offset(cx - 10f, baseY - 22f))
                drawCircle(darkLeaf, 14f, Offset(cx + 10f, baseY - 22f))
                drawCircle(crop.leafColor, 13f, Offset(cx, baseY - 29f))
                drawCircle(lightLeaf, 9f, Offset(cx - 4f, baseY - 33f))
                // Star potato blossoms
                for ((fx, fy) in listOf(-6f to -30f, 7f to -25f)) {
                    drawCircle(Color.White, 3.6f, Offset(cx + fx, baseY + fy))
                    drawCircle(Color(0xFFFFD54F), 1.6f, Offset(cx + fx, baseY + fy))
                }
                // Plump 3D golden-russet potato tubers peeking out of soil
                drawOval(
                    brush = Brush.radialGradient(
                        listOf(Color(0xFFE8C187), Color(0xFFC49257), Color(0xFF8C6233)),
                        Offset(cx - 9f, baseY - 10f),
                        16f
                    ),
                    topLeft = Offset(cx - 16f, baseY - 13f),
                    size = Size(17f, 12f)
                )
                drawOval(
                    brush = Brush.radialGradient(
                        listOf(Color(0xFFE0B578), Color(0xFFB88449), Color(0xFF7D562A)),
                        Offset(cx + 5f, baseY - 8f),
                        14f
                    ),
                    topLeft = Offset(cx, baseY - 11f),
                    size = Size(16f, 11f)
                )
                drawCircle(Color(0xFF6B4622), 1.2f, Offset(cx - 8f, baseY - 7f))
                drawCircle(Color(0xFF6B4622), 1.2f, Offset(cx + 8f, baseY - 6f))
            }
        }
    }
}
