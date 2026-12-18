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
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * First-Person Foreground Viewmodel Renderer!
 * Renders the farmer's detailed forearm, cuff, hand & active equipped tool in first-person
 * perspective with natural walk head-bob, idle breathing, tool upgrade tier metals & swing arcs.
 */
object FirstPersonViewmodelRenderer {

    fun drawFirstPersonHandsAndTool(scope: DrawScope, state: GameWorldUiState) {
        val w = scope.size.width
        val h = scope.size.height
        val ap = state.appearance

        val skinTone = GameCatalog.skinTones.getOrElse(ap.skinToneIndex) { GameCatalog.skinTones[1] }
        val skinShadow = lerp(skinTone, Color(0xFF6B3E28), 0.25f)
        val outfitCol = GameCatalog.outfitColors.getOrElse(ap.outfitColorIndex) { GameCatalog.outfitColors[0] }
        val sleeveCol = Color(0xFFFFF8EC)
        val sleeveShadow = Color(0xFFE0D1B8)
        val outline = Color(0xFF2E1B0F)

        val t = state.worldTime
        val walkAmp = if (state.player.walkPhase > 0.01f) 1f else 0f
        val walkBobX = cos(state.player.walkPhase) * 14f * walkAmp
        val walkBobY = abs(sin(state.player.walkPhase)) * 16f * walkAmp
        val idleBreath = sin(t * 2.4f) * 4.5f

        val swingSin = if (state.player.toolSwingProgress > 0f) {
            sin(state.player.toolSwingProgress * PI.toFloat())
        } else 0f

        val scale = (h / 560f).coerceIn(0.75f, 1.45f)
        val baseX = w * 0.80f + walkBobX - swingSin * 46f * scale
        val baseY = h * 0.90f + walkBobY + idleBreath + swingSin * 28f * scale
        val swingRot = -18f - swingSin * 48f

        val tool = if (state.inHouseRoom) ToolType.HAND else state.selectedTool
        val toolLv = state.toolLevels[tool.name] ?: 1

        // Metallic head color reflecting blacksmith upgrade tier!
        val metalCol = when (toolLv) {
            4 -> Color(0xFFFFD54F) // Gold tier
            3 -> Color(0xFFE4EEF5) // Silver tier
            2 -> Color(0xFFD97D45) // Copper tier
            else -> Color(0xFF9AA8B5) // Iron tier
        }
        val metalShine = lerp(metalCol, Color.White, 0.55f)
        val metalEdge = lerp(metalCol, Color(0xFF263038), 0.35f)

        scope.rotate(degrees = swingRot, pivot = Offset(baseX, baseY)) {
            when (tool) {
                ToolType.HOE -> {
                    // Long ash wood handle
                    drawRoundRect(
                        brush = Brush.horizontalGradient(listOf(Color(0xFF6B3E1F), Color(0xFFA66C3E), Color(0xFF7D4B28))),
                        topLeft = Offset(baseX - 10f * scale, baseY - 210f * scale),
                        size = Size(20f * scale, 255f * scale),
                        cornerRadius = CornerRadius(9f * scale, 9f * scale)
                    )
                    drawRoundRect(
                        color = outline,
                        topLeft = Offset(baseX - 10f * scale, baseY - 210f * scale),
                        size = Size(20f * scale, 255f * scale),
                        cornerRadius = CornerRadius(9f * scale, 9f * scale),
                        style = Stroke(2.4f * scale)
                    )
                    // Curved forged hoe blade
                    val blade = Path().apply {
                        moveTo(baseX - 6f * scale, baseY - 208f * scale)
                        lineTo(baseX - 88f * scale, baseY - 172f * scale)
                        lineTo(baseX - 74f * scale, baseY - 144f * scale)
                        lineTo(baseX + 8f * scale, baseY - 176f * scale)
                        close()
                    }
                    drawPath(blade, Brush.linearGradient(listOf(metalShine, metalCol, metalEdge)))
                    drawPath(blade, outline, style = Stroke(2.5f * scale, join = StrokeJoin.Round))
                    // Brass collar ferrule
                    drawRoundRect(
                        color = Color(0xFFD6A438),
                        topLeft = Offset(baseX - 13f * scale, baseY - 212f * scale),
                        size = Size(26f * scale, 18f * scale),
                        cornerRadius = CornerRadius(4f * scale, 4f * scale)
                    )
                }

                ToolType.AXE -> {
                    drawRoundRect(
                        brush = Brush.horizontalGradient(listOf(Color(0xFF6B3E1F), Color(0xFFA66C3E), Color(0xFF7D4B28))),
                        topLeft = Offset(baseX - 10f * scale, baseY - 205f * scale),
                        size = Size(20f * scale, 250f * scale),
                        cornerRadius = CornerRadius(9f * scale, 9f * scale)
                    )
                    val axeHead = Path().apply {
                        moveTo(baseX - 6f * scale, baseY - 205f * scale)
                        lineTo(baseX - 78f * scale, baseY - 222f * scale)
                        quadraticTo(baseX - 92f * scale, baseY - 180f * scale, baseX - 74f * scale, baseY - 138f * scale)
                        lineTo(baseX - 4f * scale, baseY - 156f * scale)
                        close()
                    }
                    drawPath(axeHead, Brush.linearGradient(listOf(metalShine, metalCol, metalEdge)))
                    drawPath(axeHead, outline, style = Stroke(2.5f * scale, join = StrokeJoin.Round))
                }

                ToolType.PICKAXE -> {
                    drawRoundRect(
                        brush = Brush.horizontalGradient(listOf(Color(0xFF6B3E1F), Color(0xFFA66C3E), Color(0xFF7D4B28))),
                        topLeft = Offset(baseX - 10f * scale, baseY - 202f * scale),
                        size = Size(20f * scale, 248f * scale),
                        cornerRadius = CornerRadius(9f * scale, 9f * scale)
                    )
                    val pickBar = Path().apply {
                        moveTo(baseX - 94f * scale, baseY - 158f * scale)
                        quadraticTo(baseX, baseY - 222f * scale, baseX + 86f * scale, baseY - 158f * scale)
                        quadraticTo(baseX, baseY - 196f * scale, baseX - 94f * scale, baseY - 158f * scale)
                        close()
                    }
                    drawPath(pickBar, Brush.horizontalGradient(listOf(metalEdge, metalShine, metalCol)))
                    drawPath(pickBar, outline, style = Stroke(2.4f * scale, join = StrokeJoin.Round))
                }

                ToolType.SICKLE -> {
                    drawRoundRect(
                        color = Color(0xFF8C562C),
                        topLeft = Offset(baseX - 9f * scale, baseY - 110f * scale),
                        size = Size(18f * scale, 140f * scale),
                        cornerRadius = CornerRadius(8f * scale, 8f * scale)
                    )
                    val crescent = Path().apply {
                        moveTo(baseX, baseY - 108f * scale)
                        cubicTo(
                            baseX + 26f * scale, baseY - 192f * scale,
                            baseX - 66f * scale, baseY - 225f * scale,
                            baseX - 92f * scale, baseY - 152f * scale
                        )
                        cubicTo(
                            baseX - 54f * scale, baseY - 188f * scale,
                            baseX - 4f * scale, baseY - 165f * scale,
                            baseX - 10f * scale, baseY - 108f * scale
                        )
                        close()
                    }
                    drawPath(crescent, Brush.linearGradient(listOf(metalShine, metalCol, metalEdge)))
                    drawPath(crescent, outline, style = Stroke(2.3f * scale, join = StrokeJoin.Round))
                }

                ToolType.WATERING_CAN -> {
                    val canCol = when (toolLv) {
                        4 -> Color(0xFFF5C842)
                        3 -> Color(0xFFCFDDE8)
                        2 -> Color(0xFFD9824C)
                        else -> Color(0xFF3E95CC)
                    }
                    val canHi = lerp(canCol, Color.White, 0.35f)
                    // Spout & rose sprinkler head
                    drawLine(
                        color = canCol,
                        start = Offset(baseX - 46f * scale, baseY - 72f * scale),
                        end = Offset(baseX - 118f * scale, baseY - 148f * scale),
                        strokeWidth = 14f * scale,
                        cap = StrokeCap.Round
                    )
                    drawCircle(canHi, 15f * scale, Offset(baseX - 122f * scale, baseY - 152f * scale))
                    drawCircle(outline, 15f * scale, Offset(baseX - 122f * scale, baseY - 152f * scale), style = Stroke(2.2f * scale))
                    // Can body
                    drawRoundRect(
                        brush = Brush.verticalGradient(listOf(canHi, canCol)),
                        topLeft = Offset(baseX - 58f * scale, baseY - 118f * scale),
                        size = Size(86f * scale, 92f * scale),
                        cornerRadius = CornerRadius(16f * scale, 16f * scale)
                    )
                    drawRoundRect(
                        color = outline,
                        topLeft = Offset(baseX - 58f * scale, baseY - 118f * scale),
                        size = Size(86f * scale, 92f * scale),
                        cornerRadius = CornerRadius(16f * scale, 16f * scale),
                        style = Stroke(2.4f * scale)
                    )
                    // Visible water fill window
                    val fillFrac = (state.waterLevel / 100f).coerceIn(0f, 1f)
                    drawRoundRect(
                        color = Color(0x8838627A),
                        topLeft = Offset(baseX - 42f * scale, baseY - 96f * scale),
                        size = Size(14f * scale, 52f * scale),
                        cornerRadius = CornerRadius(6f * scale, 6f * scale)
                    )
                    if (fillFrac > 0.02f) {
                        val fh = 52f * scale * fillFrac
                        drawRoundRect(
                            color = Color(0xFF7BE0FF),
                            topLeft = Offset(baseX - 42f * scale, baseY - 44f * scale - fh),
                            size = Size(14f * scale, fh),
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
                        else -> Color(0xFFF0D497)
                    }
                    val bandCol = when {
                        isFert -> Color(0xFFF5C842)
                        isFeed -> Color(0xFF8C5328)
                        else -> Color(0xFF56A84C)
                    }
                    drawRoundRect(
                        brush = Brush.verticalGradient(listOf(lerp(pouchCol, Color.White, 0.2f), pouchCol)),
                        topLeft = Offset(baseX - 48f * scale, baseY - 142f * scale),
                        size = Size(92f * scale, 118f * scale),
                        cornerRadius = CornerRadius(18f * scale, 18f * scale)
                    )
                    drawRoundRect(
                        color = bandCol,
                        topLeft = Offset(baseX - 44f * scale, baseY - 138f * scale),
                        size = Size(84f * scale, 26f * scale),
                        cornerRadius = CornerRadius(10f * scale, 10f * scale)
                    )
                    drawRoundRect(
                        color = outline,
                        topLeft = Offset(baseX - 48f * scale, baseY - 142f * scale),
                        size = Size(92f * scale, 118f * scale),
                        cornerRadius = CornerRadius(18f * scale, 18f * scale),
                        style = Stroke(2.4f * scale)
                    )
                }

                ToolType.FISHING_ROD -> {
                    val castTilt = if (state.fishing.active) -14f else 0f
                    rotate(degrees = castTilt, pivot = Offset(baseX, baseY)) {
                        drawLine(
                            color = Color(0xFF8C5E2D),
                            start = Offset(baseX, baseY),
                            end = Offset(baseX - 115f * scale, baseY - 260f * scale),
                            strokeWidth = 10f * scale,
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = Color(0xFFD9AE5F),
                            start = Offset(baseX - 60f * scale, baseY - 135f * scale),
                            end = Offset(baseX - 138f * scale, baseY - 310f * scale),
                            strokeWidth = 5f * scale,
                            cap = StrokeCap.Round
                        )
                        drawCircle(Color(0xFF7D8C96), 14f * scale, Offset(baseX - 18f * scale, baseY - 52f * scale))
                        drawCircle(outline, 14f * scale, Offset(baseX - 18f * scale, baseY - 52f * scale), style = Stroke(2f * scale))
                    }
                }

                ToolType.HAND -> Unit
            }

            // Foreground Farmer Forearm + Sleeve Cuff + Articulated Fingers gripping tool (or open hand)
            // Sleeve cuff
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(sleeveCol, sleeveShadow)),
                topLeft = Offset(baseX - 24f * scale, baseY + 12f * scale),
                size = Size(58f * scale, 130f * scale),
                cornerRadius = CornerRadius(22f * scale, 22f * scale)
            )
            // Outfit wrist cuff band
            drawRoundRect(
                color = outfitCol,
                topLeft = Offset(baseX - 26f * scale, baseY + 8f * scale),
                size = Size(62f * scale, 16f * scale),
                cornerRadius = CornerRadius(8f * scale, 8f * scale)
            )
            // Palm & wrapped fingers
            drawOval(
                brush = Brush.radialGradient(listOf(skinTone, skinShadow), Offset(baseX, baseY - 8f * scale), 42f * scale),
                topLeft = Offset(baseX - 26f * scale, baseY - 38f * scale),
                size = Size(58f * scale, 56f * scale)
            )
            drawOval(
                color = outline,
                topLeft = Offset(baseX - 26f * scale, baseY - 38f * scale),
                size = Size(58f * scale, 56f * scale),
                style = Stroke(2.2f * scale)
            )
            // Thumb knuckle
            drawOval(
                color = skinTone,
                topLeft = Offset(baseX - 32f * scale, baseY - 30f * scale),
                size = Size(24f * scale, 18f * scale)
            )
            drawOval(
                color = outline,
                topLeft = Offset(baseX - 32f * scale, baseY - 30f * scale),
                size = Size(24f * scale, 18f * scale),
                style = Stroke(1.8f * scale)
            )
        }
    }
}
