package com.example.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin

/**
 * Custom Harvest Moon-style illustrated HD artwork for EVERY item, seed, crop, fish, ore, dish & sprinkler!
 * Shared cleanly between UI overlays (Bag, Shop, Kitchen, Quests) and 3D world harvest drops!
 */
@Composable
fun ItemArtworkIcon(
    itemId: String,
    accentColor: Color,
    modifier: Modifier = Modifier.size(38.dp)
) {
    Canvas(modifier = modifier) {
        val r = size.minDimension * 0.45f
        drawItemArtwork(itemId, size.width * 0.5f, size.height * 0.5f, r, accentColor)
    }
}

fun DrawScope.drawItemArtwork(
    itemId: String,
    cx: Float,
    cy: Float,
    r: Float,
    accentColor: Color
) {
    val outline = Color(0xFF3A2416)
    // Soft ambient ground/surface shadow underneath item for tactile HD depth
    if (!itemId.startsWith("seed_")) {
        drawOval(
            color = Color(0x2824140A),
            topLeft = Offset(cx - r * 0.64f, cy + r * 0.60f),
            size = Size(r * 1.28f, r * 0.30f)
        )
    }

    when {
        // Seed Packets: Kraft paper pouch + stitched seal + mini colored emblem
        itemId.startsWith("seed_") -> {
            val cropKey = itemId.removePrefix("seed_")
            drawRoundRect(
                brush = Brush.verticalGradient(
                    listOf(Color(0xFFFBEBC7), Color(0xFFE7CA95)),
                    startY = cy - r * 0.84f,
                    endY = cy + r * 0.84f
                ),
                topLeft = Offset(cx - r * 0.72f, cy - r * 0.84f),
                size = Size(r * 1.44f, r * 1.68f),
                cornerRadius = CornerRadius(r * 0.22f, r * 0.22f)
            )
            // Green top fold band
            drawRect(
                brush = Brush.verticalGradient(
                    listOf(Color(0xFF6BC25D), Color(0xFF428E3A)),
                    startY = cy - r * 0.80f,
                    endY = cy - r * 0.46f
                ),
                topLeft = Offset(cx - r * 0.68f, cy - r * 0.80f),
                size = Size(r * 1.36f, r * 0.34f)
            )
            drawRoundRect(
                color = Color(0xFF8C5A32),
                topLeft = Offset(cx - r * 0.72f, cy - r * 0.84f),
                size = Size(r * 1.44f, r * 1.68f),
                cornerRadius = CornerRadius(r * 0.22f, r * 0.22f),
                style = Stroke(width = (r * 0.12f).coerceAtLeast(1.3f))
            )
            // Inner parchment emblem vignette + miniature produce badge
            drawCircle(
                color = Color(0x70FFFDF8),
                radius = r * 0.50f,
                center = Offset(cx, cy + r * 0.18f)
            )
            drawItemArtwork(cropKey, cx, cy + r * 0.20f, r * 0.44f, accentColor)
        }

        // Crops
        itemId == "turnip" -> {
            drawLeafPlume(cx, cy - r * 0.48f, r * 0.64f, Color(0xFF4CA84A))
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color(0xFFFFFFFF), Color(0xFFF6ECD8), Color(0xFFD6C9B0)),
                    center = Offset(cx - r * 0.22f, cy - r * 0.02f),
                    radius = r * 0.85f
                ),
                radius = r * 0.62f,
                center = Offset(cx, cy + r * 0.18f)
            )
            drawArc(
                brush = Brush.verticalGradient(
                    listOf(Color(0xFFB56BD0), Color(0xFFE1B7EC)),
                    startY = cy - r * 0.44f,
                    endY = cy + r * 0.22f
                ),
                startAngle = 195f,
                sweepAngle = 150f,
                useCenter = true,
                topLeft = Offset(cx - r * 0.62f, cy - r * 0.44f),
                size = Size(r * 1.24f, r * 0.75f)
            )
            drawCircle(outline, r * 0.62f, Offset(cx, cy + r * 0.18f), style = Stroke((r * 0.11f).coerceAtLeast(1.2f)))
            drawCircle(Color.White.copy(alpha = 0.88f), r * 0.17f, Offset(cx - r * 0.22f, cy + r * 0.04f))
        }

        itemId == "carrot" -> {
            drawLeafPlume(cx + r * 0.26f, cy - r * 0.48f, r * 0.58f, Color(0xFF3E9C47))
            val cone = Path().apply {
                moveTo(cx - r * 0.15f, cy - r * 0.42f)
                lineTo(cx + r * 0.44f, cy - r * 0.06f)
                lineTo(cx - r * 0.64f, cy + r * 0.78f)
                close()
            }
            drawPath(
                cone,
                brush = Brush.linearGradient(
                    listOf(Color(0xFFFF9C42), Color(0xFFE86314)),
                    start = Offset(cx - r * 0.2f, cy - r * 0.4f),
                    end = Offset(cx - r * 0.5f, cy + r * 0.7f)
                )
            )
            drawPath(cone, outline, style = Stroke((r * 0.11f).coerceAtLeast(1.2f)))
            drawLine(Color(0xFFFFCE8A), Offset(cx - r * 0.05f, cy - r * 0.15f), Offset(cx + r * 0.15f, cy + r * 0.02f), strokeWidth = (r * 0.11f).coerceAtLeast(1.2f), cap = StrokeCap.Round)
            drawLine(Color(0xFFBA470B), Offset(cx - r * 0.28f, cy + r * 0.22f), Offset(cx - r * 0.12f, cy + r * 0.34f), strokeWidth = (r * 0.08f).coerceAtLeast(1f), cap = StrokeCap.Round)
        }

        itemId == "potato" -> {
            drawOval(
                brush = Brush.radialGradient(
                    listOf(Color(0xFFE6BE86), Color(0xFFC49052), Color(0xFF966633)),
                    center = Offset(cx - r * 0.24f, cy - r * 0.16f),
                    radius = r * 1.1f
                ),
                topLeft = Offset(cx - r * 0.74f, cy - r * 0.46f),
                size = Size(r * 1.48f, r * 0.98f)
            )
            drawOval(outline, Offset(cx - r * 0.74f, cy - r * 0.46f), Size(r * 1.48f, r * 0.98f), style = Stroke((r * 0.11f).coerceAtLeast(1.2f)))
            drawCircle(Color(0xFF8C5D30), r * 0.08f, Offset(cx - r * 0.25f, cy - r * 0.05f))
            drawCircle(Color(0xFF8C5D30), r * 0.07f, Offset(cx + r * 0.28f, cy + r * 0.12f))
            drawCircle(Color(0xFFF7DEB3), r * 0.18f, Offset(cx - r * 0.28f, cy - r * 0.22f))
        }

        itemId == "cabbage" -> {
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color(0xFF66C25A), Color(0xFF2D7535)),
                    center = Offset(cx - r * 0.20f, cy - r * 0.15f),
                    radius = r * 0.95f
                ),
                radius = r * 0.72f,
                center = Offset(cx, cy + r * 0.05f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color(0xFFB7F4A0), Color(0xFF68C254)),
                    center = Offset(cx - r * 0.14f, cy - r * 0.14f),
                    radius = r * 0.7f
                ),
                radius = r * 0.56f,
                center = Offset(cx, cy)
            )
            drawCircle(Color(0xFFC4FAAD), r * 0.28f, Offset(cx - r * 0.12f, cy - r * 0.12f))
            drawArc(Color(0xFF2B6930), 20f, 160f, false, Offset(cx - r * 0.52f, cy - r * 0.42f), Size(r * 1.04f, r * 0.88f), style = Stroke((r * 0.10f).coerceAtLeast(1f)))
            drawCircle(outline, r * 0.72f, Offset(cx, cy + r * 0.05f), style = Stroke((r * 0.11f).coerceAtLeast(1.2f)))
        }

        itemId == "tomato" -> {
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color(0xFFFF6D5C), Color(0xFFD93126), Color(0xFF961D15)),
                    center = Offset(cx - r * 0.22f, cy - r * 0.08f),
                    radius = r * 0.92f
                ),
                radius = r * 0.68f,
                center = Offset(cx, cy + r * 0.10f)
            )
            drawCircle(outline, r * 0.68f, Offset(cx, cy + r * 0.10f), style = Stroke((r * 0.11f).coerceAtLeast(1.2f)))
            drawCircle(Color(0xFFFFC7C0), r * 0.19f, Offset(cx - r * 0.24f, cy - r * 0.10f))
            drawCircle(Color.White.copy(alpha = 0.85f), r * 0.08f, Offset(cx - r * 0.28f, cy - r * 0.14f))
            drawLeafPlume(cx, cy - r * 0.52f, r * 0.44f, Color(0xFF3B8C40))
        }

        itemId == "corn" -> {
            drawOval(
                brush = Brush.linearGradient(
                    listOf(Color(0xFFFFEA80), Color(0xFFF0B829), Color(0xFFC98B14)),
                    start = Offset(cx - r * 0.3f, cy - r * 0.7f),
                    end = Offset(cx + r * 0.3f, cy + r * 0.7f)
                ),
                topLeft = Offset(cx - r * 0.36f, cy - r * 0.76f),
                size = Size(r * 0.72f, r * 1.44f)
            )
            drawOval(outline, Offset(cx - r * 0.36f, cy - r * 0.76f), Size(r * 0.72f, r * 1.44f), style = Stroke((r * 0.10f).coerceAtLeast(1.2f)))
            val huskL = Path().apply {
                moveTo(cx - r * 0.15f, cy + r * 0.72f)
                quadraticTo(cx - r * 0.75f, cy + r * 0.15f, cx - r * 0.45f, cy - r * 0.28f)
                quadraticTo(cx - r * 0.22f, cy + r * 0.22f, cx, cy + r * 0.72f)
                close()
            }
            val huskR = Path().apply {
                moveTo(cx + r * 0.15f, cy + r * 0.72f)
                quadraticTo(cx + r * 0.75f, cy + r * 0.15f, cx + r * 0.45f, cy - r * 0.28f)
                quadraticTo(cx + r * 0.22f, cy + r * 0.22f, cx, cy + r * 0.72f)
                close()
            }
            drawPath(huskL, Color(0xFF428E35))
            drawPath(huskR, Color(0xFF66C254))
        }

        itemId == "strawberry" -> {
            val berry = Path().apply {
                moveTo(cx, cy + r * 0.76f)
                cubicTo(cx - r * 0.85f, cy + r * 0.18f, cx - r * 0.68f, cy - r * 0.56f, cx, cy - r * 0.48f)
                cubicTo(cx + r * 0.68f, cy - r * 0.56f, cx + r * 0.85f, cy + r * 0.18f, cx, cy + r * 0.76f)
                close()
            }
            drawPath(
                berry,
                brush = Brush.radialGradient(
                    listOf(Color(0xFFFF6680), Color(0xFFD92B4A), Color(0xFF9E1832)),
                    center = Offset(cx - r * 0.2f, cy - r * 0.15f),
                    radius = r * 1.0f
                )
            )
            drawPath(berry, outline, style = Stroke((r * 0.11f).coerceAtLeast(1.2f)))
            drawLeafPlume(cx, cy - r * 0.48f, r * 0.48f, Color(0xFF3A9149))
            for ((dx, dy) in listOf(-0.22f to -0.10f, 0.22f to -0.10f, 0f to 0.16f, -0.16f to 0.34f, 0.16f to 0.34f)) {
                drawCircle(Color(0xFFFFF09C), (r * 0.06f).coerceAtLeast(1f), Offset(cx + dx * r, cy + dy * r))
            }
        }

        itemId == "pumpkin" -> {
            drawOval(Color(0xFFC2520E), Offset(cx - r * 0.78f, cy - r * 0.46f), Size(r * 1.56f, r * 1.12f))
            drawOval(
                brush = Brush.verticalGradient(listOf(Color(0xFFFF9838), Color(0xFFD45E12)), startY = cy - r * 0.48f, endY = cy + r * 0.66f),
                topLeft = Offset(cx - r * 0.52f, cy - r * 0.48f),
                size = Size(r * 1.04f, r * 1.16f)
            )
            drawOval(
                brush = Brush.verticalGradient(listOf(Color(0xFFFFBE66), Color(0xFFE9791E)), startY = cy - r * 0.48f, endY = cy + r * 0.66f),
                topLeft = Offset(cx - r * 0.26f, cy - r * 0.48f),
                size = Size(r * 0.52f, r * 1.16f)
            )
            drawOval(outline, Offset(cx - r * 0.78f, cy - r * 0.46f), Size(r * 1.56f, r * 1.12f), style = Stroke((r * 0.11f).coerceAtLeast(1.2f)))
            drawRoundRect(Color(0xFF3A7B3B), Offset(cx - r * 0.14f, cy - r * 0.78f), Size(r * 0.28f, r * 0.34f), CornerRadius(r * 0.08f, r * 0.08f))
        }

        itemId == "tea_leaf" -> {
            drawLeafPlume(cx, cy + r * 0.22f, r * 0.88f, Color(0xFF2F8A3A))
            drawOval(
                brush = Brush.linearGradient(listOf(Color(0xFF8BE87B), Color(0xFF439E3C))),
                topLeft = Offset(cx - r * 0.58f, cy - r * 0.28f),
                size = Size(r * 0.74f, r * 0.46f)
            )
            drawOval(
                brush = Brush.linearGradient(listOf(Color(0xFF72DA65), Color(0xFF368E32))),
                topLeft = Offset(cx - r * 0.14f, cy - r * 0.48f),
                size = Size(r * 0.76f, r * 0.48f)
            )
            drawCircle(Color(0xFFC8FFAD), r * 0.16f, Offset(cx + r * 0.16f, cy - r * 0.32f))
        }

        itemId == "blueberry" -> {
            drawLeafPlume(cx, cy - r * 0.44f, r * 0.46f, Color(0xFF3B8C40))
            for ((ox, oy, rad, hi, lo) in listOf(
                listOf(-0.28f, 0.18f, 0.44f, 0xFF5674E6, 0xFF243B96),
                listOf(0.26f, 0.16f, 0.46f, 0xFF6B8BFF, 0xFF2D48B2),
                listOf(0f, -0.08f, 0.48f, 0xFF7E9BFF, 0xFF3452C4)
            )) {
                val bx = cx + (ox as Float) * r
                val by = cy + (oy as Float) * r
                val br = (rad as Float) * r
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color((hi as Number).toLong()), Color((lo as Number).toLong())),
                        center = Offset(bx - br * 0.3f, by - br * 0.3f),
                        radius = br * 1.25f
                    ),
                    radius = br,
                    center = Offset(bx, by)
                )
            }
            drawCircle(Color(0xFFD6E3FF), r * 0.14f, Offset(cx - r * 0.16f, cy - r * 0.22f))
        }

        itemId == "watermelon" -> {
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color(0xFF4FB872), Color(0xFF277847), Color(0xFF164A2B)),
                    center = Offset(cx - r * 0.24f, cy - r * 0.18f),
                    radius = r * 0.96f
                ),
                radius = r * 0.74f,
                center = Offset(cx, cy + r * 0.04f)
            )
            drawArc(Color(0xFF144729), 240f, 60f, false, Offset(cx - r * 0.62f, cy - r * 0.62f), Size(r * 1.24f, r * 1.28f), style = Stroke((r * 0.14f).coerceAtLeast(1.4f)))
            drawArc(Color(0xFF144729), 60f, 60f, false, Offset(cx - r * 0.62f, cy - r * 0.62f), Size(r * 1.24f, r * 1.28f), style = Stroke((r * 0.14f).coerceAtLeast(1.4f)))
            drawCircle(outline, r * 0.74f, Offset(cx, cy + r * 0.04f), style = Stroke((r * 0.11f).coerceAtLeast(1.2f)))
            drawCircle(Color(0xFF9AF0A8), r * 0.17f, Offset(cx - r * 0.28f, cy - r * 0.22f))
        }

        // Animal products & Fishing
        itemId == "egg" -> {
            drawOval(
                brush = Brush.radialGradient(
                    listOf(Color(0xFFFFFFFF), Color(0xFFFDF3DD), Color(0xFFDDC79D)),
                    center = Offset(cx - r * 0.18f, cy - r * 0.24f),
                    radius = r * 1.15f
                ),
                topLeft = Offset(cx - r * 0.52f, cy - r * 0.68f),
                size = Size(r * 1.04f, r * 1.36f)
            )
            drawOval(outline, Offset(cx - r * 0.52f, cy - r * 0.68f), Size(r * 1.04f, r * 1.36f), style = Stroke((r * 0.11f).coerceAtLeast(1.2f)))
            drawCircle(Color.White, r * 0.18f, Offset(cx - r * 0.18f, cy - r * 0.24f))
        }

        itemId == "milk" -> {
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    listOf(Color(0xFFFFFFFF), Color(0xFFE3F4FF), Color(0xFFC2E4FA)),
                    startX = cx - r * 0.44f,
                    endX = cx + r * 0.44f
                ),
                topLeft = Offset(cx - r * 0.44f, cy - r * 0.28f),
                size = Size(r * 0.88f, r * 1.04f),
                cornerRadius = CornerRadius(r * 0.20f, r * 0.20f)
            )
            drawRect(Color(0xFFDDF1FF), Offset(cx - r * 0.26f, cy - r * 0.62f), Size(r * 0.52f, r * 0.40f))
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(Color(0xFF549EE0), Color(0xFF2D6CA6)), startY = cy - r * 0.78f, endY = cy - r * 0.56f),
                topLeft = Offset(cx - r * 0.32f, cy - r * 0.78f),
                size = Size(r * 0.64f, r * 0.22f),
                cornerRadius = CornerRadius(r * 0.08f, r * 0.08f)
            )
            drawRoundRect(outline, Offset(cx - r * 0.44f, cy - r * 0.28f), Size(r * 0.88f, r * 1.04f), CornerRadius(r * 0.20f, r * 0.20f), style = Stroke((r * 0.10f).coerceAtLeast(1.2f)))
            drawRect(Color(0xFF4F96D9), Offset(cx - r * 0.38f, cy + r * 0.06f), Size(r * 0.76f, r * 0.34f))
            drawLine(Color.White.copy(alpha = 0.8f), Offset(cx - r * 0.26f, cy - r * 0.14f), Offset(cx - r * 0.26f, cy + r * 0.56f), strokeWidth = (r * 0.09f).coerceAtLeast(1f), cap = StrokeCap.Round)
        }

        itemId == "truffle" -> {
            drawOval(
                brush = Brush.radialGradient(
                    listOf(Color(0xFF8C6148), Color(0xFF543625)),
                    center = Offset(cx - r * 0.20f, cy - r * 0.18f),
                    radius = r * 0.9f
                ),
                topLeft = Offset(cx - r * 0.68f, cy - r * 0.54f),
                size = Size(r * 1.36f, r * 1.08f)
            )
            drawOval(outline, Offset(cx - r * 0.68f, cy - r * 0.54f), Size(r * 1.36f, r * 1.08f), style = Stroke((r * 0.11f).coerceAtLeast(1.2f)))
            for ((dx, dy) in listOf(-0.28f to -0.15f, 0.22f to -0.22f, 0.12f to 0.18f, -0.18f to 0.22f)) {
                drawCircle(Color(0xFFB5896B), r * 0.12f, Offset(cx + dx * r, cy + dy * r))
            }
        }

        itemId == "wool" -> {
            val puffCol = Color(0xFFFFFCF3)
            for ((ox, oy, rad) in listOf(
                Triple(-0.32f, 0.05f, 0.38f),
                Triple(0.32f, 0.05f, 0.38f),
                Triple(0f, -0.26f, 0.42f),
                Triple(0f, 0.22f, 0.42f)
            )) {
                drawCircle(puffCol, r * rad, Offset(cx + ox * r, cy + oy * r))
                drawCircle(outline, r * rad, Offset(cx + ox * r, cy + oy * r), style = Stroke((r * 0.08f).coerceAtLeast(1f)))
            }
            drawCircle(
                brush = Brush.radialGradient(listOf(Color.White, Color(0xFFF0E6D2)), center = Offset(cx - r * 0.1f, cy - r * 0.1f), radius = r * 0.55f),
                radius = r * 0.44f,
                center = Offset(cx, cy)
            )
        }

        itemId == "cheese" -> {
            val wedge = Path().apply {
                moveTo(cx - r * 0.72f, cy + r * 0.45f)
                lineTo(cx + r * 0.72f, cy + r * 0.45f)
                lineTo(cx + r * 0.72f, cy - r * 0.15f)
                lineTo(cx - r * 0.28f, cy - r * 0.58f)
                close()
            }
            drawPath(
                wedge,
                brush = Brush.linearGradient(
                    listOf(Color(0xFFFFE570), Color(0xFFF0B424)),
                    start = Offset(cx, cy - r * 0.5f),
                    end = Offset(cx, cy + r * 0.45f)
                )
            )
            drawPath(wedge, outline, style = Stroke((r * 0.10f).coerceAtLeast(1.1f)))
            drawCircle(Color(0xFFCF8A12), r * 0.14f, Offset(cx + r * 0.18f, cy + r * 0.18f))
            drawCircle(Color(0xFFCF8A12), r * 0.10f, Offset(cx - r * 0.24f, cy + r * 0.12f))
        }

        itemId == "mayonnaise" -> {
            drawRoundRect(
                brush = Brush.horizontalGradient(listOf(Color(0xFFFFFAE0), Color(0xFFFCE69C)), startX = cx - r * 0.46f, endX = cx + r * 0.46f),
                topLeft = Offset(cx - r * 0.46f, cy - r * 0.36f),
                size = Size(r * 0.92f, r * 1.10f),
                cornerRadius = CornerRadius(r * 0.24f, r * 0.24f)
            )
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(Color(0xFFF5655B), Color(0xFFC43B31)), startY = cy - r * 0.68f, endY = cy - r * 0.34f),
                topLeft = Offset(cx - r * 0.34f, cy - r * 0.68f),
                size = Size(r * 0.68f, r * 0.34f),
                cornerRadius = CornerRadius(r * 0.12f, r * 0.12f)
            )
            drawRoundRect(outline, Offset(cx - r * 0.46f, cy - r * 0.36f), Size(r * 0.92f, r * 1.10f), CornerRadius(r * 0.24f, r * 0.24f), style = Stroke((r * 0.10f).coerceAtLeast(1.1f)))
            drawCircle(Color(0xFFFFDF6B), r * 0.22f, Offset(cx, cy + r * 0.20f))
        }

        itemId == "yarn" -> {
            drawCircle(
                brush = Brush.radialGradient(listOf(Color(0xFFFFBDD0), Color(0xFFE67290)), center = Offset(cx - r * 0.2f, cy - r * 0.2f), radius = r * 0.85f),
                radius = r * 0.64f,
                center = Offset(cx, cy)
            )
            drawCircle(outline, r * 0.64f, Offset(cx, cy), style = Stroke((r * 0.10f).coerceAtLeast(1.1f)))
            drawArc(Color(0xFFC94B6A), 20f, 140f, false, Offset(cx - r * 0.48f, cy - r * 0.44f), Size(r * 0.96f, r * 0.88f), style = Stroke((r * 0.10f).coerceAtLeast(1f)))
            drawArc(Color(0xFFFFE0EA), 190f, 130f, false, Offset(cx - r * 0.44f, cy - r * 0.28f), Size(r * 0.88f, r * 0.68f), style = Stroke((r * 0.10f).coerceAtLeast(1f)))
        }

        itemId == "truffle_oil" -> {
            drawRoundRect(
                brush = Brush.radialGradient(listOf(Color(0xFFFFCA61), Color(0xFFC27B21)), center = Offset(cx - r * 0.18f, cy), radius = r * 0.75f),
                topLeft = Offset(cx - r * 0.48f, cy - r * 0.24f),
                size = Size(r * 0.96f, r * 1.00f),
                cornerRadius = CornerRadius(r * 0.28f, r * 0.28f)
            )
            drawRect(Color(0xFFC27E24), Offset(cx - r * 0.22f, cy - r * 0.62f), Size(r * 0.44f, r * 0.40f))
            drawRoundRect(Color(0xFF7D4E24), Offset(cx - r * 0.26f, cy - r * 0.78f), Size(r * 0.52f, r * 0.22f), CornerRadius(r * 0.08f, r * 0.08f))
            drawRoundRect(outline, Offset(cx - r * 0.48f, cy - r * 0.24f), Size(r * 0.96f, r * 1.00f), CornerRadius(r * 0.28f, r * 0.28f), style = Stroke((r * 0.10f).coerceAtLeast(1.1f)))
            drawCircle(Color(0xFFFFEE9C), r * 0.18f, Offset(cx - r * 0.12f, cy + r * 0.14f))
        }

        itemId == "green_tea" -> {
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(Color(0xFFFFFDF7), Color(0xFFEBE0CB)), startY = cy - r * 0.28f, endY = cy + r * 0.66f),
                topLeft = Offset(cx - r * 0.52f, cy - r * 0.28f),
                size = Size(r * 1.04f, r * 0.94f),
                cornerRadius = CornerRadius(r * 0.24f, r * 0.24f)
            )
            drawOval(Color(0xFF56B85C), Offset(cx - r * 0.44f, cy - r * 0.36f), Size(r * 0.88f, r * 0.34f))
            drawRoundRect(outline, Offset(cx - r * 0.52f, cy - r * 0.28f), Size(r * 1.04f, r * 0.94f), CornerRadius(r * 0.24f, r * 0.24f), style = Stroke((r * 0.10f).coerceAtLeast(1.1f)))
            drawLine(Color(0xCCFFFFFF), Offset(cx - r * 0.18f, cy - r * 0.48f), Offset(cx - r * 0.10f, cy - r * 0.82f), strokeWidth = (r * 0.10f).coerceAtLeast(1.1f), cap = StrokeCap.Round)
            drawLine(Color(0xCCFFFFFF), Offset(cx + r * 0.18f, cy - r * 0.48f), Offset(cx + r * 0.26f, cy - r * 0.82f), strokeWidth = (r * 0.10f).coerceAtLeast(1.1f), cap = StrokeCap.Round)
        }

        itemId == "fish_carp" || itemId == "fish_catfish" -> {
            val fishCol = if (itemId == "fish_catfish") Color(0xFF546873) else Color(0xFFE88635)
            val fishTop = if (itemId == "fish_catfish") Color(0xFF7D929E) else Color(0xFFFFB259)
            val bellyCol = if (itemId == "fish_catfish") Color(0xFF9EB2BD) else Color(0xFFFFD8A1)
            val tail = Path().apply {
                moveTo(cx - r * 0.42f, cy)
                lineTo(cx - r * 0.84f, cy - r * 0.42f)
                lineTo(cx - r * 0.84f, cy + r * 0.42f)
                close()
            }
            drawPath(tail, fishCol)
            drawOval(
                brush = Brush.verticalGradient(listOf(fishTop, fishCol), startY = cy - r * 0.42f, endY = cy + r * 0.42f),
                topLeft = Offset(cx - r * 0.52f, cy - r * 0.42f),
                size = Size(r * 1.24f, r * 0.84f)
            )
            drawOval(bellyCol, Offset(cx - r * 0.34f, cy + r * 0.04f), Size(r * 0.82f, r * 0.28f))
            drawOval(outline, Offset(cx - r * 0.52f, cy - r * 0.42f), Size(r * 1.24f, r * 0.84f), style = Stroke((r * 0.10f).coerceAtLeast(1.1f)))
            drawCircle(Color.White, r * 0.14f, Offset(cx + r * 0.36f, cy - r * 0.10f))
            drawCircle(Color(0xFF1E1B18), r * 0.07f, Offset(cx + r * 0.39f, cy - r * 0.10f))
        }

        itemId == "feed" -> {
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(Color(0xFFF2C872), Color(0xFFC9943E)), startY = cy - r * 0.52f, endY = cy + r * 0.74f),
                topLeft = Offset(cx - r * 0.58f, cy - r * 0.52f),
                size = Size(r * 1.16f, r * 1.26f),
                cornerRadius = CornerRadius(r * 0.26f, r * 0.26f)
            )
            drawRoundRect(outline, Offset(cx - r * 0.58f, cy - r * 0.52f), Size(r * 1.16f, r * 1.26f), CornerRadius(r * 0.26f, r * 0.26f), style = Stroke((r * 0.11f).coerceAtLeast(1.2f)))
            drawLine(Color(0xFF9C5E28), Offset(cx - r * 0.42f, cy - r * 0.38f), Offset(cx + r * 0.42f, cy - r * 0.38f), strokeWidth = (r * 0.14f).coerceAtLeast(1.5f), cap = StrokeCap.Round)
            drawCircle(Color(0xFF5FB84E), r * 0.22f, Offset(cx, cy + r * 0.15f))
        }

        itemId == "weed_herb" -> {
            drawLeafPlume(cx, cy + r * 0.15f, r * 0.85f, Color(0xFF5DA956))
        }

        // Materials & Ores
        itemId == "wood" -> {
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(Color(0xFFA66F41), Color(0xFF70421F)), startY = cy - r * 0.20f, endY = cy + r * 0.34f),
                topLeft = Offset(cx - r * 0.72f, cy - r * 0.20f),
                size = Size(r * 1.44f, r * 0.54f),
                cornerRadius = CornerRadius(r * 0.22f, r * 0.22f)
            )
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(Color(0xFFBD824E), Color(0xFF8C5A32)), startY = cy - r * 0.58f, endY = cy - r * 0.10f),
                topLeft = Offset(cx - r * 0.52f, cy - r * 0.58f),
                size = Size(r * 1.08f, r * 0.48f),
                cornerRadius = CornerRadius(r * 0.20f, r * 0.20f)
            )
            drawCircle(Color(0xFFE6C291), r * 0.20f, Offset(cx + r * 0.50f, cy + r * 0.06f))
            drawCircle(Color(0xFFB3824C), r * 0.09f, Offset(cx + r * 0.50f, cy + r * 0.06f))
            drawRoundRect(outline, Offset(cx - r * 0.72f, cy - r * 0.20f), Size(r * 1.44f, r * 0.54f), CornerRadius(r * 0.22f, r * 0.22f), style = Stroke((r * 0.10f).coerceAtLeast(1.1f)))
        }

        itemId == "stone" || itemId.endsWith("_ore") -> {
            val baseCol = when (itemId) {
                "copper_ore" -> Color(0xFF7D7B78)
                "silver_ore" -> Color(0xFF6A7580)
                "gold_ore" -> Color(0xFF786E5C)
                else -> Color(0xFF8C969E)
            }
            val hiCol = lerp(baseCol, Color(0xFFD6E0E8), 0.35f)
            val rock = Path().apply {
                moveTo(cx - r * 0.68f, cy + r * 0.48f)
                lineTo(cx - r * 0.54f, cy - r * 0.34f)
                lineTo(cx + r * 0.12f, cy - r * 0.62f)
                lineTo(cx + r * 0.68f, cy - r * 0.14f)
                lineTo(cx + r * 0.54f, cy + r * 0.52f)
                close()
            }
            drawPath(
                rock,
                brush = Brush.linearGradient(
                    listOf(hiCol, baseCol),
                    start = Offset(cx - r * 0.4f, cy - r * 0.6f),
                    end = Offset(cx + r * 0.5f, cy + r * 0.5f)
                )
            )
            drawPath(rock, outline, style = Stroke((r * 0.11f).coerceAtLeast(1.2f)))
            if (itemId.endsWith("_ore")) {
                val veinCol = when (itemId) {
                    "copper_ore" -> Color(0xFFE58547)
                    "silver_ore" -> Color(0xFFE8F3FA)
                    else -> Color(0xFFFFD84D)
                }
                drawCircle(veinCol, r * 0.20f, Offset(cx - r * 0.18f, cy - r * 0.08f))
                drawCircle(veinCol, r * 0.16f, Offset(cx + r * 0.24f, cy + r * 0.16f))
                drawCircle(Color.White, r * 0.09f, Offset(cx - r * 0.22f, cy - r * 0.12f))
                drawCircle(Color.White, r * 0.08f, Offset(cx + r * 0.16f, cy - r * 0.24f))
            }
        }

        itemId == "valley_crystal" -> {
            val gem = Path().apply {
                moveTo(cx, cy - r * 0.82f)
                lineTo(cx + r * 0.58f, cy - r * 0.12f)
                lineTo(cx + r * 0.34f, cy + r * 0.74f)
                lineTo(cx - r * 0.34f, cy + r * 0.74f)
                lineTo(cx - r * 0.58f, cy - r * 0.12f)
                close()
            }
            drawPath(
                gem,
                brush = Brush.linearGradient(
                    listOf(Color(0xFFC4F5FF), Color(0xFF56CCF2), Color(0xFF288EBD)),
                    start = Offset(cx - r * 0.4f, cy - r * 0.8f),
                    end = Offset(cx + r * 0.4f, cy + r * 0.7f)
                )
            )
            drawLine(Color(0xAAFFFFFF), Offset(cx, cy - r * 0.78f), Offset(cx - r * 0.16f, cy + r * 0.68f), strokeWidth = (r * 0.08f).coerceAtLeast(1f))
            drawPath(gem, Color(0xFF1F6E8C), style = Stroke((r * 0.11f).coerceAtLeast(1.2f)))
            drawCircle(Color(0xFFE5FBFF), r * 0.20f, Offset(cx - r * 0.12f, cy - r * 0.28f))
        }

        itemId == "blue_feather" -> {
            val feather = Path().apply {
                moveTo(cx - r * 0.60f, cy + r * 0.64f)
                quadraticTo(cx - r * 0.28f, cy - r * 0.52f, cx + r * 0.68f, cy - r * 0.72f)
                quadraticTo(cx + r * 0.42f, cy + r * 0.38f, cx - r * 0.44f, cy + r * 0.52f)
                close()
            }
            drawPath(
                feather,
                brush = Brush.linearGradient(
                    listOf(Color(0xFF82C8FF), Color(0xFF2D82DB)),
                    start = Offset(cx - r * 0.5f, cy + r * 0.5f),
                    end = Offset(cx + r * 0.6f, cy - r * 0.7f)
                )
            )
            drawPath(feather, Color(0xFF1D4E89), style = Stroke((r * 0.09f).coerceAtLeast(1f)))
            drawLine(Color(0xFFD6F0FF), Offset(cx - r * 0.66f, cy + r * 0.72f), Offset(cx + r * 0.52f, cy - r * 0.52f), strokeWidth = (r * 0.11f).coerceAtLeast(1.2f), cap = StrokeCap.Round)
        }

        itemId == "sprinkler_basic" || itemId == "sprinkler_gold" -> {
            val isGold = itemId == "sprinkler_gold"
            val hiCol = if (isGold) Color(0xFFFFEE9C) else Color(0xFFF5A46E)
            val bodyCol = if (isGold) Color(0xFFE0A922) else Color(0xFFC4682D)
            val rimCol = if (isGold) Color(0xFFFFEA85) else Color(0xFF8C532E)
            drawLine(rimCol, Offset(cx - r * 0.74f, cy), Offset(cx + r * 0.74f, cy), strokeWidth = (r * 0.24f).coerceAtLeast(2f), cap = StrokeCap.Round)
            drawLine(rimCol, Offset(cx, cy - r * 0.74f), Offset(cx, cy + r * 0.74f), strokeWidth = (r * 0.24f).coerceAtLeast(2f), cap = StrokeCap.Round)
            drawCircle(
                brush = Brush.radialGradient(listOf(hiCol, bodyCol), center = Offset(cx - r * 0.14f, cy - r * 0.14f), radius = r * 0.55f),
                radius = r * 0.42f,
                center = Offset(cx, cy)
            )
            drawCircle(outline, r * 0.42f, Offset(cx, cy), style = Stroke((r * 0.10f).coerceAtLeast(1.1f)))
            drawCircle(Color(0xFF7BE0FF), r * 0.18f, Offset(cx, cy))
        }

        itemId == "fertilizer" -> {
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(Color(0xFF6BC95E), Color(0xFF398C38)), startY = cy - r * 0.48f, endY = cy + r * 0.76f),
                topLeft = Offset(cx - r * 0.56f, cy - r * 0.48f),
                size = Size(r * 1.12f, r * 1.24f),
                cornerRadius = CornerRadius(r * 0.24f, r * 0.24f)
            )
            drawRoundRect(outline, Offset(cx - r * 0.56f, cy - r * 0.48f), Size(r * 1.12f, r * 1.24f), CornerRadius(r * 0.24f, r * 0.24f), style = Stroke((r * 0.10f).coerceAtLeast(1.1f)))
            drawLeafPlume(cx, cy + r * 0.08f, r * 0.42f, Color(0xFFFFE57F))
        }

        itemId == "wild_mushroom" -> {
            drawRoundRect(Color(0xFFF5E6C8), Offset(cx - r * 0.22f, cy + r * 0.04f), Size(r * 0.44f, r * 0.64f), CornerRadius(r * 0.12f, r * 0.12f))
            drawArc(
                brush = Brush.radialGradient(listOf(Color(0xFFFF7A6B), Color(0xFFC23222)), center = Offset(cx - r * 0.2f, cy - r * 0.2f), radius = r * 0.9f),
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = true,
                topLeft = Offset(cx - r * 0.72f, cy - r * 0.58f),
                size = Size(r * 1.44f, r * 1.32f)
            )
            drawCircle(Color(0xFFFFF5E1), r * 0.14f, Offset(cx - r * 0.28f, cy - r * 0.24f))
            drawCircle(Color(0xFFFFF5E1), r * 0.11f, Offset(cx + r * 0.24f, cy - r * 0.16f))
        }

        itemId == "wild_berry" -> {
            drawLeafPlume(cx, cy - r * 0.42f, r * 0.42f, Color(0xFF4CA84A))
            drawCircle(Color(0xFF6A4C93), r * 0.34f, Offset(cx - r * 0.22f, cy + r * 0.12f))
            drawCircle(Color(0xFF8C6BB1), r * 0.34f, Offset(cx + r * 0.22f, cy + r * 0.16f))
            drawCircle(Color(0xFF5A3D82), r * 0.34f, Offset(cx, cy - r * 0.14f))
            drawCircle(Color(0xFFD9C7F2), r * 0.11f, Offset(cx - r * 0.10f, cy - r * 0.22f))
        }

        itemId == "mountain_herb" -> {
            drawLeafPlume(cx, cy + r * 0.12f, r * 0.78f, Color(0xFF43A047))
            drawCircle(Color(0xFFA5F09E), r * 0.16f, Offset(cx, cy - r * 0.42f))
        }

        // Cooked Dishes
        itemId.startsWith("dish_") -> {
            drawOval(Color(0xFFEBE4D4), Offset(cx - r * 0.80f, cy - r * 0.24f), Size(r * 1.60f, r * 0.96f))
            drawOval(
                brush = Brush.radialGradient(listOf(Color.White, Color(0xFFF3EBDC)), center = Offset(cx, cy + r * 0.12f), radius = r * 0.85f),
                topLeft = Offset(cx - r * 0.72f, cy - r * 0.26f),
                size = Size(r * 1.44f, r * 0.84f)
            )
            drawOval(Color(0xFFC2B7A3), Offset(cx - r * 0.80f, cy - r * 0.26f), Size(r * 1.60f, r * 0.96f), style = Stroke((r * 0.10f).coerceAtLeast(1.1f)))
            drawOval(
                brush = Brush.radialGradient(listOf(lerp(accentColor, Color.White, 0.28f), accentColor), center = Offset(cx - r * 0.14f, cy - r * 0.08f), radius = r * 0.65f),
                topLeft = Offset(cx - r * 0.52f, cy - r * 0.34f),
                size = Size(r * 1.04f, r * 0.68f)
            )
            drawCircle(Color(0xFF56B84C), r * 0.13f, Offset(cx, cy - r * 0.24f))
            for (sx in listOf(-0.26f, 0f, 0.26f)) {
                val steam = Path().apply {
                    moveTo(cx + sx * r, cy - r * 0.42f)
                    quadraticTo(cx + (sx - 0.10f) * r, cy - r * 0.62f, cx + (sx + 0.08f) * r, cy - r * 0.86f)
                }
                drawPath(steam, Color(0xCCFFFFFF), style = Stroke(width = (r * 0.10f).coerceAtLeast(1.2f), cap = StrokeCap.Round))
            }
        }

        else -> {
            drawCircle(
                brush = Brush.radialGradient(listOf(lerp(accentColor, Color.White, 0.3f), accentColor), center = Offset(cx - r * 0.2f, cy - r * 0.2f), radius = r * 0.8f),
                radius = r * 0.72f,
                center = Offset(cx, cy)
            )
            drawCircle(outline, r * 0.72f, Offset(cx, cy), style = Stroke((r * 0.11f).coerceAtLeast(1.2f)))
            drawCircle(Color.White.copy(alpha = 0.65f), r * 0.22f, Offset(cx - r * 0.22f, cy - r * 0.22f))
        }
    }
}

private fun DrawScope.drawLeafPlume(cx: Float, cy: Float, r: Float, leafCol: Color) {
    val hiCol = lerp(leafCol, Color(0xFFD6FF9E), 0.34f)
    for ((idx, ang) in listOf(-35f, 0f, 35f).withIndex()) {
        val rad = ang * (Math.PI.toFloat() / 180f)
        val ex = cx + sin(rad) * r
        val ey = cy - cos(rad) * r * 0.85f
        drawLine(
            color = if (idx == 1) hiCol else leafCol,
            start = Offset(cx, cy + r * 0.2f),
            end = Offset(ex, ey),
            strokeWidth = (r * 0.26f).coerceAtLeast(1.8f),
            cap = StrokeCap.Round
        )
    }
}
