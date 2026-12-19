package com.example.render3d

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import com.example.data.GameCatalog
import com.example.data.GameWorldUiState
import com.example.data.ToolType
import com.example.ui.drawItemArtwork
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * First-Person Foreground Viewmodel Renderer!
 * Renders the farmer's articulated forearm, stitched cuff, knuckles & HD forged/crafted tools in
 * first-person perspective with natural walk head-bob, idle breathing, tier metals & dynamic swing arcs.
 */
object FirstPersonViewmodelRenderer {

    fun drawFirstPersonHandsAndTool(scope: DrawScope, state: GameWorldUiState) {
        val w = scope.size.width
        val h = scope.size.height
        val ap = state.appearance

        val skinTone = GameCatalog.skinTones.getOrElse(ap.skinToneIndex) { GameCatalog.skinTones[1] }
        val skinShadow = lerp(skinTone, Color(0xFF6B3E28), 0.28f)
        val skinHi = lerp(skinTone, Color.White, 0.22f)
        val outfitCol = GameCatalog.outfitColors.getOrElse(ap.outfitColorIndex) { GameCatalog.outfitColors[0] }
        val sleeveCol = Color(0xFFFFF8EC)
        val sleeveShadow = Color(0xFFDDCBB0)
        val outline = Color(0xFF2B180C)

        val t = state.worldTime
        val walkAmp = if (state.player.walkPhase > 0.01f) 1f else 0f
        val walkBobX = cos(state.player.walkPhase) * 14f * walkAmp
        val walkBobY = abs(sin(state.player.walkPhase)) * 16f * walkAmp
        val idleBreath = sin(t * 2.4f) * 4.2f

        val swingSin = if (state.player.toolSwingProgress > 0f) {
            sin(state.player.toolSwingProgress * PI.toFloat())
        } else 0f

        val scale = (h / 560f).coerceIn(0.75f, 1.45f)
        val baseX = w * 0.80f + walkBobX - swingSin * 48f * scale
        val baseY = h * 0.90f + walkBobY + idleBreath + swingSin * 28f * scale
        val swingRot = -18f - swingSin * 50f

        val tool = if (state.inHouseRoom) ToolType.HAND else state.selectedTool
        val toolLv = state.toolLevels[tool.name] ?: 1

        // Metallic head color reflecting blacksmith upgrade tier!
        val metalCol = when (toolLv) {
            4 -> Color(0xFFFFD54F) // Gold tier
            3 -> Color(0xFFE4EEF5) // Silver tier
            2 -> Color(0xFFD97D45) // Copper tier
            else -> Color(0xFF9AA8B5) // Iron tier
        }
        val metalShine = lerp(metalCol, Color.White, 0.62f)
        val metalEdge = lerp(metalCol, Color(0xFF1F272E), 0.42f)

        // Subtle curved motion-blur swing trail when swinging an active tool!
        if (swingSin > 0.18f && tool != ToolType.HAND) {
            val trailAlpha = (swingSin * 0.42f).coerceIn(0f, 0.42f)
            val trailCol = if (tool == ToolType.WATERING_CAN) Color(0xFF8BE2FF) else metalShine
            scope.drawArc(
                color = trailCol.copy(alpha = trailAlpha),
                startAngle = 195f,
                sweepAngle = 72f,
                useCenter = false,
                topLeft = Offset(baseX - 185f * scale, baseY - 265f * scale),
                size = Size(230f * scale, 220f * scale),
                style = Stroke(width = 14f * scale * swingSin, cap = StrokeCap.Round)
            )
        }

        scope.rotate(degrees = swingRot, pivot = Offset(baseX, baseY)) {
            when (tool) {
                ToolType.HOE -> {
                    drawAshHandle(baseX, baseY, 212f, 258f, scale, outline)
                    // Curved forged hoe blade + double bevel edge + specular gleam
                    val blade = Path().apply {
                        moveTo(baseX - 6f * scale, baseY - 210f * scale)
                        lineTo(baseX - 92f * scale, baseY - 172f * scale)
                        lineTo(baseX - 76f * scale, baseY - 142f * scale)
                        lineTo(baseX + 10f * scale, baseY - 176f * scale)
                        close()
                    }
                    drawPath(blade, Brush.linearGradient(listOf(metalShine, metalCol, metalEdge)))
                    // Sharp honed lower cutting bevel
                    drawLine(
                        color = metalShine,
                        start = Offset(baseX - 88f * scale, baseY - 168f * scale),
                        end = Offset(baseX - 73f * scale, baseY - 145f * scale),
                        strokeWidth = 4.2f * scale,
                        cap = StrokeCap.Round
                    )
                    drawPath(blade, outline, style = Stroke(2.4f * scale, join = StrokeJoin.Round))
                    drawBrassCollar(baseX, baseY - 214f * scale, scale, outline)
                }

                ToolType.AXE -> {
                    drawAshHandle(baseX, baseY, 208f, 252f, scale, outline)
                    val axeHead = Path().apply {
                        moveTo(baseX - 6f * scale, baseY - 208f * scale)
                        lineTo(baseX - 82f * scale, baseY - 226f * scale)
                        quadraticTo(baseX - 98f * scale, baseY - 180f * scale, baseX - 78f * scale, baseY - 135f * scale)
                        lineTo(baseX - 4f * scale, baseY - 155f * scale)
                        close()
                    }
                    drawPath(axeHead, Brush.linearGradient(listOf(metalEdge, metalCol, metalShine)))
                    // Razor outer crescent edge gleam
                    val edgeArc = Path().apply {
                        moveTo(baseX - 80f * scale, baseY - 224f * scale)
                        quadraticTo(baseX - 95f * scale, baseY - 180f * scale, baseX - 76f * scale, baseY - 137f * scale)
                    }
                    drawPath(edgeArc, metalShine, style = Stroke(4.5f * scale, cap = StrokeCap.Round))
                    drawPath(axeHead, outline, style = Stroke(2.4f * scale, join = StrokeJoin.Round))
                    drawBrassCollar(baseX, baseY - 210f * scale, scale, outline)
                }

                ToolType.PICKAXE -> {
                    drawAshHandle(baseX, baseY, 206f, 250f, scale, outline)
                    val pickBar = Path().apply {
                        moveTo(baseX - 98f * scale, baseY - 156f * scale)
                        quadraticTo(baseX, baseY - 226f * scale, baseX + 90f * scale, baseY - 156f * scale)
                        quadraticTo(baseX, baseY - 196f * scale, baseX - 98f * scale, baseY - 156f * scale)
                        close()
                    }
                    drawPath(pickBar, Brush.horizontalGradient(listOf(metalEdge, metalShine, metalCol, metalShine)))
                    drawPath(pickBar, outline, style = Stroke(2.4f * scale, join = StrokeJoin.Round))
                    // Central socket lug & brass rivet
                    drawRoundRect(
                        color = Color(0xFFD6A438),
                        topLeft = Offset(baseX - 13f * scale, baseY - 212f * scale),
                        size = Size(26f * scale, 20f * scale),
                        cornerRadius = CornerRadius(5f * scale, 5f * scale)
                    )
                    drawCircle(outline, 3.2f * scale, Offset(baseX, baseY - 202f * scale))
                }

                ToolType.SICKLE -> {
                    drawRoundRect(
                        brush = Brush.horizontalGradient(listOf(Color(0xFF6B3E1F), Color(0xFFA87142), Color(0xFF7D4B28))),
                        topLeft = Offset(baseX - 9f * scale, baseY - 114f * scale),
                        size = Size(18f * scale, 144f * scale),
                        cornerRadius = CornerRadius(8f * scale, 8f * scale)
                    )
                    drawRoundRect(
                        color = outline,
                        topLeft = Offset(baseX - 9f * scale, baseY - 114f * scale),
                        size = Size(18f * scale, 144f * scale),
                        cornerRadius = CornerRadius(8f * scale, 8f * scale),
                        style = Stroke(2.2f * scale)
                    )
                    val crescent = Path().apply {
                        moveTo(baseX, baseY - 110f * scale)
                        cubicTo(
                            baseX + 28f * scale, baseY - 196f * scale,
                            baseX - 68f * scale, baseY - 230f * scale,
                            baseX - 96f * scale, baseY - 152f * scale
                        )
                        cubicTo(
                            baseX - 56f * scale, baseY - 190f * scale,
                            baseX - 4f * scale, baseY - 166f * scale,
                            baseX - 10f * scale, baseY - 110f * scale
                        )
                        close()
                    }
                    drawPath(crescent, Brush.linearGradient(listOf(metalShine, metalCol, metalEdge)))
                    drawPath(crescent, outline, style = Stroke(2.3f * scale, join = StrokeJoin.Round))
                    drawBrassCollar(baseX, baseY - 114f * scale, scale, outline)
                }

                ToolType.WATERING_CAN -> {
                    val canCol = when (toolLv) {
                        4 -> Color(0xFFF5C842)
                        3 -> Color(0xFFCFDDE8)
                        2 -> Color(0xFFD9824C)
                        else -> Color(0xFF3E95CC)
                    }
                    val canHi = lerp(canCol, Color.White, 0.48f)
                    val canDark = lerp(canCol, Color(0xFF1A2836), 0.30f)

                    // Top arched carry handle
                    drawArc(
                        color = canDark,
                        startAngle = 190f,
                        sweepAngle = 160f,
                        useCenter = false,
                        topLeft = Offset(baseX - 48f * scale, baseY - 146f * scale),
                        size = Size(68f * scale, 54f * scale),
                        style = Stroke(width = 8f * scale, cap = StrokeCap.Round)
                    )
                    // Spout & brass rose sprinkler head
                    drawLine(
                        brush = Brush.linearGradient(listOf(canHi, canCol)),
                        start = Offset(baseX - 46f * scale, baseY - 72f * scale),
                        end = Offset(baseX - 120f * scale, baseY - 150f * scale),
                        strokeWidth = 14f * scale,
                        cap = StrokeCap.Round
                    )
                    drawCircle(Color(0xFFE0B44A), 16f * scale, Offset(baseX - 124f * scale, baseY - 154f * scale))
                    drawCircle(Color(0xFFFFEE9E), 9f * scale, Offset(baseX - 126f * scale, baseY - 156f * scale))
                    drawCircle(outline, 16f * scale, Offset(baseX - 124f * scale, baseY - 154f * scale), style = Stroke(2.2f * scale))

                    // Animated pouring water droplets when swinging watering can!
                    if (swingSin > 0.22f && state.waterLevel > 0) {
                        for (d in 0..4) {
                            val dropOff = ((t * 7f + d * 0.22f) % 1f)
                            val dx = baseX - (132f + d * 8f + dropOff * 34f) * scale
                            val dy = baseY - (142f - dropOff * 58f) * scale
                            drawCircle(Color(0xCC99EAFF), (3.5f * scale), Offset(dx, dy))
                        }
                    }

                    // Can cylindrical body + specular streak
                    drawRoundRect(
                        brush = Brush.horizontalGradient(listOf(canHi, canCol, canDark)),
                        topLeft = Offset(baseX - 58f * scale, baseY - 118f * scale),
                        size = Size(86f * scale, 92f * scale),
                        cornerRadius = CornerRadius(16f * scale, 16f * scale)
                    )
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.28f),
                        topLeft = Offset(baseX - 50f * scale, baseY - 108f * scale),
                        size = Size(12f * scale, 70f * scale),
                        cornerRadius = CornerRadius(6f * scale, 6f * scale)
                    )
                    drawRoundRect(
                        color = outline,
                        topLeft = Offset(baseX - 58f * scale, baseY - 118f * scale),
                        size = Size(86f * scale, 92f * scale),
                        cornerRadius = CornerRadius(16f * scale, 16f * scale),
                        style = Stroke(2.4f * scale)
                    )
                    // Visible water fill gauge window
                    val fillFrac = (state.waterLevel / 100f).coerceIn(0f, 1f)
                    drawRoundRect(
                        color = Color(0x99244559),
                        topLeft = Offset(baseX - 24f * scale, baseY - 96f * scale),
                        size = Size(15f * scale, 52f * scale),
                        cornerRadius = CornerRadius(6f * scale, 6f * scale)
                    )
                    if (fillFrac > 0.02f) {
                        val fh = 52f * scale * fillFrac
                        drawRoundRect(
                            brush = Brush.verticalGradient(listOf(Color(0xFFA6F2FF), Color(0xFF47B8E8))),
                            topLeft = Offset(baseX - 24f * scale, baseY - 44f * scale - fh),
                            size = Size(15f * scale, fh),
                            cornerRadius = CornerRadius(6f * scale, 6f * scale)
                        )
                    }
                }

                ToolType.SEEDS, ToolType.FERTILIZER, ToolType.FEED -> {
                    val isFert = tool == ToolType.FERTILIZER
                    val isFeed = tool == ToolType.FEED
                    val pouchCol = when {
                        isFert -> Color(0xFF56A84C)
                        isFeed -> Color(0xFFDDB05B)
                        else -> Color(0xFFF3DB9E)
                    }
                    val bandCol = when {
                        isFert -> Color(0xFFF5C842)
                        isFeed -> Color(0xFF8C5328)
                        else -> Color(0xFF56A84C)
                    }
                    drawRoundRect(
                        brush = Brush.verticalGradient(listOf(lerp(pouchCol, Color.White, 0.28f), pouchCol, lerp(pouchCol, Color(0xFF6B421D), 0.18f))),
                        topLeft = Offset(baseX - 50f * scale, baseY - 146f * scale),
                        size = Size(96f * scale, 122f * scale),
                        cornerRadius = CornerRadius(18f * scale, 18f * scale)
                    )
                    drawRoundRect(
                        color = bandCol,
                        topLeft = Offset(baseX - 46f * scale, baseY - 142f * scale),
                        size = Size(88f * scale, 26f * scale),
                        cornerRadius = CornerRadius(10f * scale, 10f * scale)
                    )
                    drawRoundRect(
                        color = outline,
                        topLeft = Offset(baseX - 50f * scale, baseY - 146f * scale),
                        size = Size(96f * scale, 122f * scale),
                        cornerRadius = CornerRadius(18f * scale, 18f * scale),
                        style = Stroke(2.4f * scale)
                    )
                    // Cream emblem medallion with the ACTUAL selected crop / feed / fertilizer icon!
                    val medalCx = baseX - 2f * scale
                    val medalCy = baseY - 72f * scale
                    drawCircle(Color(0xFFFFF8E8), 28f * scale, Offset(medalCx, medalCy))
                    drawCircle(bandCol, 28f * scale, Offset(medalCx, medalCy), style = Stroke(2.2f * scale))
                    val emblemId = when {
                        isFert -> "fertilizer"
                        isFeed -> "feed"
                        else -> state.selectedSeedId.removePrefix("seed_")
                    }
                    val emblemAccent = GameCatalog.items[emblemId]?.accentColor ?: bandCol
                    drawItemArtwork(emblemId, medalCx, medalCy, 20f * scale, emblemAccent)
                }

                ToolType.FISHING_ROD -> {
                    val castTilt = if (state.fishing.active) -14f else 0f
                    rotate(degrees = castTilt, pivot = Offset(baseX, baseY)) {
                        // Cork grip + bamboo shaft + carbon tip + chrome eyelets
                        drawLine(
                            color = Color(0xFFD6A86E),
                            start = Offset(baseX, baseY),
                            end = Offset(baseX - 32f * scale, baseY - 72f * scale),
                            strokeWidth = 14f * scale,
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = Color(0xFF8C5E2D),
                            start = Offset(baseX - 30f * scale, baseY - 68f * scale),
                            end = Offset(baseX - 116f * scale, baseY - 262f * scale),
                            strokeWidth = 9.5f * scale,
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = Color(0xFFE0B86B),
                            start = Offset(baseX - 114f * scale, baseY - 258f * scale),
                            end = Offset(baseX - 142f * scale, baseY - 316f * scale),
                            strokeWidth = 4.8f * scale,
                            cap = StrokeCap.Round
                        )
                        // Chrome guide eyelets along shaft
                        for (g in listOf(0.45f, 0.72f, 0.96f)) {
                            val gx = baseX - 142f * scale * g
                            val gy = baseY - 316f * scale * g
                            drawCircle(Color(0xFFE4EEF5), 4.5f * scale, Offset(gx - 3f * scale, gy), style = Stroke(2f * scale))
                        }
                        // Brass & steel spinning reel
                        drawCircle(Color(0xFF7D8C96), 15f * scale, Offset(baseX - 20f * scale, baseY - 54f * scale))
                        drawCircle(Color(0xFFD9AE5F), 6.5f * scale, Offset(baseX - 20f * scale, baseY - 54f * scale))
                        drawCircle(outline, 15f * scale, Offset(baseX - 20f * scale, baseY - 54f * scale), style = Stroke(2f * scale))
                    }
                }

                ToolType.HAND -> Unit
            }

            // Foreground Farmer Forearm + Stitched Outfit Cuff + Articulated Knuckles!
            drawRoundRect(
                brush = Brush.horizontalGradient(listOf(sleeveCol, lerp(sleeveCol, sleeveShadow, 0.5f), sleeveShadow)),
                topLeft = Offset(baseX - 24f * scale, baseY + 12f * scale),
                size = Size(58f * scale, 130f * scale),
                cornerRadius = CornerRadius(22f * scale, 22f * scale)
            )
            drawRoundRect(
                color = outline,
                topLeft = Offset(baseX - 24f * scale, baseY + 12f * scale),
                size = Size(58f * scale, 130f * scale),
                cornerRadius = CornerRadius(22f * scale, 22f * scale),
                style = Stroke(2.2f * scale)
            )
            // Outfit wrist cuff band + stitched seam
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(lerp(outfitCol, Color.White, 0.2f), outfitCol)),
                topLeft = Offset(baseX - 26f * scale, baseY + 7f * scale),
                size = Size(62f * scale, 18f * scale),
                cornerRadius = CornerRadius(8f * scale, 8f * scale)
            )
            drawRoundRect(
                color = outline,
                topLeft = Offset(baseX - 26f * scale, baseY + 7f * scale),
                size = Size(62f * scale, 18f * scale),
                cornerRadius = CornerRadius(8f * scale, 8f * scale),
                style = Stroke(2f * scale)
            )
            // Palm
            drawOval(
                brush = Brush.radialGradient(listOf(skinHi, skinTone, skinShadow), Offset(baseX - 4f * scale, baseY - 14f * scale), 42f * scale),
                topLeft = Offset(baseX - 26f * scale, baseY - 38f * scale),
                size = Size(58f * scale, 56f * scale)
            )
            drawOval(
                color = outline,
                topLeft = Offset(baseX - 26f * scale, baseY - 38f * scale),
                size = Size(58f * scale, 56f * scale),
                style = Stroke(2.2f * scale)
            )
            // 4 articulated finger knuckles
            for (k in 0..3) {
                val ky = baseY - (34f - k * 10f) * scale
                val kx = baseX - (26f - k * 1.5f) * scale
                drawOval(
                    brush = Brush.verticalGradient(listOf(skinHi, skinTone)),
                    topLeft = Offset(kx, ky),
                    size = Size(21f * scale, 12f * scale)
                )
                drawOval(
                    color = outline,
                    topLeft = Offset(kx, ky),
                    size = Size(21f * scale, 12f * scale),
                    style = Stroke(1.6f * scale)
                )
            }
        }
    }

    private fun DrawScope.drawAshHandle(
        baseX: Float,
        baseY: Float,
        topOff: Float,
        height: Float,
        scale: Float,
        outline: Color
    ) {
        drawRoundRect(
            brush = Brush.horizontalGradient(listOf(Color(0xFF5C3419), Color(0xFFA66C3E), Color(0xFF7D4B28))),
            topLeft = Offset(baseX - 10f * scale, baseY - topOff * scale),
            size = Size(20f * scale, height * scale),
            cornerRadius = CornerRadius(9f * scale, 9f * scale)
        )
        // Leather grip cross-wraps near bottom of handle
        for (i in 0..3) {
            val gy = baseY - (56f - i * 15f) * scale
            drawRoundRect(
                color = Color(0xFF543018),
                topLeft = Offset(baseX - 10.5f * scale, gy),
                size = Size(21f * scale, 7f * scale),
                cornerRadius = CornerRadius(3f * scale, 3f * scale)
            )
        }
        drawRoundRect(
            color = outline,
            topLeft = Offset(baseX - 10f * scale, baseY - topOff * scale),
            size = Size(20f * scale, height * scale),
            cornerRadius = CornerRadius(9f * scale, 9f * scale),
            style = Stroke(2.4f * scale)
        )
    }

    private fun DrawScope.drawBrassCollar(x: Float, y: Float, scale: Float, outline: Color) {
        drawRoundRect(
            brush = Brush.horizontalGradient(listOf(Color(0xFFB38122), Color(0xFFFFDE73), Color(0xFFD6A438))),
            topLeft = Offset(x - 13f * scale, y),
            size = Size(26f * scale, 18f * scale),
            cornerRadius = CornerRadius(4f * scale, 4f * scale)
        )
        drawRoundRect(
            color = outline,
            topLeft = Offset(x - 13f * scale, y),
            size = Size(26f * scale, 18f * scale),
            cornerRadius = CornerRadius(4f * scale, 4f * scale),
            style = Stroke(1.8f * scale)
        )
    }
}
