package com.example.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin

/**
 * Custom Harvest Moon-style illustrated artwork for EVERY item, seed, crop, fish, ore, dish & sprinkler!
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

    when {
        // Seed Packets: Kraft paper pouch + mini colored emblem
        itemId.startsWith("seed_") -> {
            val cropKey = itemId.removePrefix("seed_")
            drawRoundRect(
                color = Color(0xFFF3DFB5),
                topLeft = Offset(cx - r * 0.72f, cy - r * 0.84f),
                size = Size(r * 1.44f, r * 1.68f),
                cornerRadius = CornerRadius(r * 0.22f, r * 0.22f)
            )
            drawRoundRect(
                color = Color(0xFF8C5A32),
                topLeft = Offset(cx - r * 0.72f, cy - r * 0.84f),
                size = Size(r * 1.44f, r * 1.68f),
                cornerRadius = CornerRadius(r * 0.22f, r * 0.22f),
                style = Stroke(width = (r * 0.14f).coerceAtLeast(1.4f))
            )
            // Green top fold band
            drawRect(
                color = Color(0xFF56A84C),
                topLeft = Offset(cx - r * 0.68f, cy - r * 0.80f),
                size = Size(r * 1.36f, r * 0.34f)
            )
            // Miniature produce badge
            drawItemArtwork(cropKey, cx, cy + r * 0.20f, r * 0.44f, accentColor)
        }

        // Crops
        itemId == "turnip" -> {
            drawLeafPlume(cx, cy - r * 0.48f, r * 0.62f, Color(0xFF4CA84A))
            drawCircle(Color(0xFFFCF7EC), r * 0.62f, Offset(cx, cy + r * 0.18f))
            drawArc(
                color = Color(0xFFD5A6E0),
                startAngle = 195f,
                sweepAngle = 150f,
                useCenter = true,
                topLeft = Offset(cx - r * 0.62f, cy - r * 0.44f),
                size = Size(r * 1.24f, r * 0.75f)
            )
            drawCircle(outline, r * 0.62f, Offset(cx, cy + r * 0.18f), style = Stroke((r * 0.11f).coerceAtLeast(1.2f)))
            drawCircle(Color.White, r * 0.16f, Offset(cx - r * 0.22f, cy + r * 0.04f))
        }

        itemId == "carrot" -> {
            drawLeafPlume(cx + r * 0.26f, cy - r * 0.48f, r * 0.56f, Color(0xFF3E9C47))
            val cone = Path().apply {
                moveTo(cx - r * 0.15f, cy - r * 0.42f)
                lineTo(cx + r * 0.44f, cy - r * 0.06f)
                lineTo(cx - r * 0.64f, cy + r * 0.78f)
                close()
            }
            drawPath(cone, Color(0xFFEF7B28))
            drawPath(cone, outline, style = Stroke((r * 0.11f).coerceAtLeast(1.2f)))
            drawLine(Color(0xFFFFB76B), Offset(cx - r * 0.05f, cy - r * 0.15f), Offset(cx + r * 0.15f, cy + r * 0.02f), strokeWidth = (r * 0.10f).coerceAtLeast(1.2f), cap = StrokeCap.Round)
        }

        itemId == "potato" -> {
            drawOval(Color(0xFFD0A46B), Offset(cx - r * 0.74f, cy - r * 0.46f), Size(r * 1.48f, r * 0.98f))
            drawOval(outline, Offset(cx - r * 0.74f, cy - r * 0.46f), Size(r * 1.48f, r * 0.98f), style = Stroke((r * 0.11f).coerceAtLeast(1.2f)))
            drawCircle(Color(0xFF9E703E), r * 0.09f, Offset(cx - r * 0.25f, cy - r * 0.05f))
            drawCircle(Color(0xFF9E703E), r * 0.08f, Offset(cx + r * 0.28f, cy + r * 0.12f))
            drawCircle(Color(0xFFF0CFA0), r * 0.18f, Offset(cx - r * 0.28f, cy - r * 0.22f))
        }

        itemId == "cabbage" -> {
            drawCircle(Color(0xFF3E8C44), r * 0.72f, Offset(cx, cy + r * 0.05f))
            drawCircle(Color(0xFF7AD064), r * 0.56f, Offset(cx, cy))
            drawCircle(Color(0xFFA7EA8F), r * 0.34f, Offset(cx - r * 0.12f, cy - r * 0.12f))
            drawArc(Color(0xFF2B6930), 20f, 160f, false, Offset(cx - r * 0.52f, cy - r * 0.42f), Size(r * 1.04f, r * 0.88f), style = Stroke((r * 0.10f).coerceAtLeast(1f)))
            drawCircle(outline, r * 0.72f, Offset(cx, cy + r * 0.05f), style = Stroke((r * 0.11f).coerceAtLeast(1.2f)))
        }

        itemId == "tomato" -> {
            drawCircle(Color(0xFFC93026), r * 0.68f, Offset(cx, cy + r * 0.12f))
            drawCircle(Color(0xFFE84638), r * 0.60f, Offset(cx - r * 0.04f, cy + r * 0.06f))
            drawCircle(outline, r * 0.68f, Offset(cx, cy + r * 0.10f), style = Stroke((r * 0.11f).coerceAtLeast(1.2f)))
            drawCircle(Color(0xFFFFA89E), r * 0.18f, Offset(cx - r * 0.24f, cy - r * 0.10f))
            drawLeafPlume(cx, cy - r * 0.52f, r * 0.44f, Color(0xFF3B8C40))
        }

        itemId == "corn" -> {
            drawOval(Color(0xFFF5C83B), Offset(cx - r * 0.36f, cy - r * 0.76f), Size(r * 0.72f, r * 1.44f))
            drawOval(outline, Offset(cx - r * 0.36f, cy - r * 0.76f), Size(r * 0.72f, r * 1.44f), style = Stroke((r * 0.10f).coerceAtLeast(1.2f)))
            // Side husks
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
            drawPath(huskL, Color(0xFF4D9E3E))
            drawPath(huskR, Color(0xFF5FB84E))
        }

        itemId == "strawberry" -> {
            val berry = Path().apply {
                moveTo(cx, cy + r * 0.76f)
                cubicTo(cx - r * 0.85f, cy + r * 0.18f, cx - r * 0.68f, cy - r * 0.56f, cx, cy - r * 0.48f)
                cubicTo(cx + r * 0.68f, cy - r * 0.56f, cx + r * 0.85f, cy + r * 0.18f, cx, cy + r * 0.76f)
                close()
            }
            drawPath(berry, Color(0xFFE63956))
            drawPath(berry, outline, style = Stroke((r * 0.11f).coerceAtLeast(1.2f)))
            drawLeafPlume(cx, cy - r * 0.48f, r * 0.48f, Color(0xFF3A9149))
            for ((dx, dy) in listOf(-0.22f to -0.10f, 0.22f to -0.10f, 0f to 0.16f, -0.16f to 0.34f, 0.16f to 0.34f)) {
                drawCircle(Color(0xFFFFEA8A), (r * 0.06f).coerceAtLeast(1f), Offset(cx + dx * r, cy + dy * r))
            }
        }

        itemId == "pumpkin" -> {
            drawOval(Color(0xFFCC5C12), Offset(cx - r * 0.78f, cy - r * 0.46f), Size(r * 1.56f, r * 1.12f))
            drawOval(Color(0xFFE9791E), Offset(cx - r * 0.52f, cy - r * 0.48f), Size(r * 1.04f, r * 1.16f))
            drawOval(Color(0xFFF69938), Offset(cx - r * 0.26f, cy - r * 0.48f), Size(r * 0.52f, r * 1.16f))
            drawOval(outline, Offset(cx - r * 0.78f, cy - r * 0.46f), Size(r * 1.56f, r * 1.12f), style = Stroke((r * 0.11f).coerceAtLeast(1.2f)))
            drawRoundRect(Color(0xFF3A7B3B), Offset(cx - r * 0.14f, cy - r * 0.78f), Size(r * 0.28f, r * 0.34f), CornerRadius(r * 0.08f, r * 0.08f))
        }

        itemId == "tea_leaf" -> {
            drawLeafPlume(cx, cy + r * 0.22f, r * 0.88f, Color(0xFF2F8A3A))
            drawOval(Color(0xFF63CC57), Offset(cx - r * 0.58f, cy - r * 0.28f), Size(r * 0.74f, r * 0.46f))
            drawOval(Color(0xFF4FB346), Offset(cx - r * 0.14f, cy - r * 0.48f), Size(r * 0.76f, r * 0.48f))
            drawCircle(Color(0xFFB5F598), r * 0.16f, Offset(cx + r * 0.16f, cy - r * 0.32f))
        }

        itemId == "blueberry" -> {
            drawLeafPlume(cx, cy - r * 0.44f, r * 0.46f, Color(0xFF3B8C40))
            drawCircle(Color(0xFF324EB8), r * 0.44f, Offset(cx - r * 0.28f, cy + r * 0.18f))
            drawCircle(Color(0xFF4868E8), r * 0.46f, Offset(cx + r * 0.26f, cy + r * 0.16f))
            drawCircle(Color(0xFF5A7AFF), r * 0.48f, Offset(cx, cy - r * 0.08f))
            drawCircle(Color(0xFFB3C7FF), r * 0.14f, Offset(cx - r * 0.16f, cy - r * 0.22f))
        }

        itemId == "watermelon" -> {
            drawCircle(Color(0xFF2E8B57), r * 0.74f, Offset(cx, cy + r * 0.04f))
            drawArc(Color(0xFF1A5433), 240f, 60f, false, Offset(cx - r * 0.62f, cy - r * 0.62f), Size(r * 1.24f, r * 1.28f), style = Stroke((r * 0.14f).coerceAtLeast(1.4f)))
            drawArc(Color(0xFF1A5433), 60f, 60f, false, Offset(cx - r * 0.62f, cy - r * 0.62f), Size(r * 1.24f, r * 1.28f), style = Stroke((r * 0.14f).coerceAtLeast(1.4f)))
            drawCircle(outline, r * 0.74f, Offset(cx, cy + r * 0.04f), style = Stroke((r * 0.11f).coerceAtLeast(1.2f)))
            drawCircle(Color(0xFF7BE08E), r * 0.16f, Offset(cx - r * 0.28f, cy - r * 0.22f))
        }

        // Animal products & Fishing
        itemId == "egg" -> {
            drawOval(Color(0xFFEEDDB8), Offset(cx - r * 0.52f, cy - r * 0.66f), Size(r * 1.04f, r * 1.36f))
            drawOval(Color(0xFFFFF8E8), Offset(cx - r * 0.46f, cy - r * 0.62f), Size(r * 0.88f, r * 1.20f))
            drawOval(outline, Offset(cx - r * 0.52f, cy - r * 0.68f), Size(r * 1.04f, r * 1.36f), style = Stroke((r * 0.11f).coerceAtLeast(1.2f)))
            drawCircle(Color.White, r * 0.18f, Offset(cx - r * 0.18f, cy - r * 0.24f))
        }

        itemId == "milk" -> {
            // Classic glass milk bottle
            drawRoundRect(Color(0xFFF4FBFF), Offset(cx - r * 0.44f, cy - r * 0.28f), Size(r * 0.88f, r * 1.04f), CornerRadius(r * 0.20f, r * 0.20f))
            drawRect(Color(0xFFD6EEFF), Offset(cx - r * 0.26f, cy - r * 0.62f), Size(r * 0.52f, r * 0.40f))
            drawRoundRect(Color(0xFF3C82C4), Offset(cx - r * 0.32f, cy - r * 0.78f), Size(r * 0.64f, r * 0.22f), CornerRadius(r * 0.08f, r * 0.08f))
            drawRoundRect(outline, Offset(cx - r * 0.44f, cy - r * 0.28f), Size(r * 0.88f, r * 1.04f), CornerRadius(r * 0.20f, r * 0.20f), style = Stroke((r * 0.10f).coerceAtLeast(1.2f)))
            drawRect(Color(0xFF5FA6E8), Offset(cx - r * 0.38f, cy + r * 0.06f), Size(r * 0.76f, r * 0.34f))
        }

        itemId == "truffle" -> {
            drawOval(Color(0xFF6B4834), Offset(cx - r * 0.68f, cy - r * 0.54f), Size(r * 1.36f, r * 1.08f))
            drawOval(outline, Offset(cx - r * 0.68f, cy - r * 0.54f), Size(r * 1.36f, r * 1.08f), style = Stroke((r * 0.11f).coerceAtLeast(1.2f)))
            for ((dx, dy) in listOf(-0.28f to -0.15f, 0.22f to -0.22f, 0.12f to 0.18f, -0.18f to 0.22f)) {
                drawCircle(Color(0xFFA67C5E), r * 0.12f, Offset(cx + dx * r, cy + dy * r))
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
            drawCircle(puffCol, r * 0.44f, Offset(cx, cy))
        }

        itemId == "cheese" -> {
            val wedge = Path().apply {
                moveTo(cx - r * 0.72f, cy + r * 0.45f)
                lineTo(cx + r * 0.72f, cy + r * 0.45f)
                lineTo(cx + r * 0.72f, cy - r * 0.15f)
                lineTo(cx - r * 0.28f, cy - r * 0.58f)
                close()
            }
            drawPath(wedge, Color(0xFFF7CA44))
            drawPath(wedge, outline, style = Stroke((r * 0.10f).coerceAtLeast(1.1f)))
            drawCircle(Color(0xFFD99A1E), r * 0.14f, Offset(cx + r * 0.18f, cy + r * 0.18f))
            drawCircle(Color(0xFFD99A1E), r * 0.10f, Offset(cx - r * 0.24f, cy + r * 0.12f))
        }

        itemId == "mayonnaise" -> {
            drawRoundRect(Color(0xFFFFF4C2), Offset(cx - r * 0.46f, cy - r * 0.36f), Size(r * 0.92f, r * 1.10f), CornerRadius(r * 0.24f, r * 0.24f))
            drawRoundRect(Color(0xFFE05248), Offset(cx - r * 0.34f, cy - r * 0.68f), Size(r * 0.68f, r * 0.34f), CornerRadius(r * 0.12f, r * 0.12f))
            drawRoundRect(outline, Offset(cx - r * 0.46f, cy - r * 0.36f), Size(r * 0.92f, r * 1.10f), CornerRadius(r * 0.24f, r * 0.24f), style = Stroke((r * 0.10f).coerceAtLeast(1.1f)))
            drawCircle(Color(0xFFFFE57F), r * 0.22f, Offset(cx, cy + r * 0.20f))
        }

        itemId == "yarn" -> {
            drawCircle(Color(0xFFFF9DB5), r * 0.64f, Offset(cx, cy))
            drawCircle(outline, r * 0.64f, Offset(cx, cy), style = Stroke((r * 0.10f).coerceAtLeast(1.1f)))
            drawArc(Color(0xFFD95B7A), 20f, 140f, false, Offset(cx - r * 0.48f, cy - r * 0.44f), Size(r * 0.96f, r * 0.88f), style = Stroke((r * 0.10f).coerceAtLeast(1f)))
            drawArc(Color(0xFFFFD1DD), 190f, 130f, false, Offset(cx - r * 0.44f, cy - r * 0.28f), Size(r * 0.88f, r * 0.68f), style = Stroke((r * 0.10f).coerceAtLeast(1f)))
        }

        itemId == "truffle_oil" -> {
            drawRoundRect(Color(0xFFD99A3B), Offset(cx - r * 0.48f, cy - r * 0.24f), Size(r * 0.96f, r * 1.00f), CornerRadius(r * 0.28f, r * 0.28f))
            drawRect(Color(0xFFC27E24), Offset(cx - r * 0.22f, cy - r * 0.62f), Size(r * 0.44f, r * 0.40f))
            drawRoundRect(Color(0xFF7D4E24), Offset(cx - r * 0.26f, cy - r * 0.78f), Size(r * 0.52f, r * 0.22f), CornerRadius(r * 0.08f, r * 0.08f))
            drawRoundRect(outline, Offset(cx - r * 0.48f, cy - r * 0.24f), Size(r * 0.96f, r * 1.00f), CornerRadius(r * 0.28f, r * 0.28f), style = Stroke((r * 0.10f).coerceAtLeast(1.1f)))
            drawCircle(Color(0xFFFFE57F), r * 0.18f, Offset(cx - r * 0.12f, cy + r * 0.14f))
        }

        itemId == "green_tea" -> {
            drawRoundRect(Color(0xFFFAF5E8), Offset(cx - r * 0.52f, cy - r * 0.28f), Size(r * 1.04f, r * 0.94f), CornerRadius(r * 0.24f, r * 0.24f))
            drawOval(Color(0xFF56B85C), Offset(cx - r * 0.44f, cy - r * 0.36f), Size(r * 0.88f, r * 0.34f))
            drawRoundRect(outline, Offset(cx - r * 0.52f, cy - r * 0.28f), Size(r * 1.04f, r * 0.94f), CornerRadius(r * 0.24f, r * 0.24f), style = Stroke((r * 0.10f).coerceAtLeast(1.1f)))
            drawLine(Color(0xBBFFFFFF), Offset(cx - r * 0.18f, cy - r * 0.48f), Offset(cx - r * 0.10f, cy - r * 0.82f), strokeWidth = (r * 0.10f).coerceAtLeast(1.1f), cap = StrokeCap.Round)
            drawLine(Color(0xBBFFFFFF), Offset(cx + r * 0.18f, cy - r * 0.48f), Offset(cx + r * 0.26f, cy - r * 0.82f), strokeWidth = (r * 0.10f).coerceAtLeast(1.1f), cap = StrokeCap.Round)
        }

        itemId == "fish_carp" || itemId == "fish_catfish" -> {
            val fishCol = if (itemId == "fish_catfish") Color(0xFF546873) else Color(0xFFE88635)
            val bellyCol = if (itemId == "fish_catfish") Color(0xFF8CA0AB) else Color(0xFFFFC178)
            val tail = Path().apply {
                moveTo(cx - r * 0.42f, cy)
                lineTo(cx - r * 0.84f, cy - r * 0.42f)
                lineTo(cx - r * 0.84f, cy + r * 0.42f)
                close()
            }
            drawPath(tail, fishCol)
            drawOval(fishCol, Offset(cx - r * 0.52f, cy - r * 0.42f), Size(r * 1.24f, r * 0.84f))
            drawOval(bellyCol, Offset(cx - r * 0.34f, cy + r * 0.04f), Size(r * 0.82f, r * 0.28f))
            drawOval(outline, Offset(cx - r * 0.52f, cy - r * 0.42f), Size(r * 1.24f, r * 0.84f), style = Stroke((r * 0.10f).coerceAtLeast(1.1f)))
            drawCircle(Color.White, r * 0.14f, Offset(cx + r * 0.36f, cy - r * 0.10f))
            drawCircle(Color(0xFF1E1B18), r * 0.07f, Offset(cx + r * 0.39f, cy - r * 0.10f))
        }

        itemId == "feed" -> {
            drawRoundRect(Color(0xFFDDB05B), Offset(cx - r * 0.58f, cy - r * 0.52f), Size(r * 1.16f, r * 1.26f), CornerRadius(r * 0.26f, r * 0.26f))
            drawRoundRect(outline, Offset(cx - r * 0.58f, cy - r * 0.52f), Size(r * 1.16f, r * 1.26f), CornerRadius(r * 0.26f, r * 0.26f), style = Stroke((r * 0.11f).coerceAtLeast(1.2f)))
            drawLine(Color(0xFF9C5E28), Offset(cx - r * 0.42f, cy - r * 0.38f), Offset(cx + r * 0.42f, cy - r * 0.38f), strokeWidth = (r * 0.14f).coerceAtLeast(1.5f), cap = StrokeCap.Round)
            drawCircle(Color(0xFF5FB84E), r * 0.22f, Offset(cx, cy + r * 0.15f))
        }

        itemId == "weed_herb" -> {
            drawLeafPlume(cx, cy + r * 0.15f, r * 0.85f, Color(0xFF5DA956))
        }

        // Materials & Ores
        itemId == "wood" -> {
            drawRoundRect(Color(0xFF8C5A32), Offset(cx - r * 0.72f, cy - r * 0.20f), Size(r * 1.44f, r * 0.54f), CornerRadius(r * 0.22f, r * 0.22f))
            drawRoundRect(Color(0xFFA66F41), Offset(cx - r * 0.52f, cy - r * 0.58f), Size(r * 1.08f, r * 0.48f), CornerRadius(r * 0.20f, r * 0.20f))
            drawCircle(Color(0xFFE6C291), r * 0.20f, Offset(cx + r * 0.50f, cy + r * 0.06f))
            drawRoundRect(outline, Offset(cx - r * 0.72f, cy - r * 0.20f), Size(r * 1.44f, r * 0.54f), CornerRadius(r * 0.22f, r * 0.22f), style = Stroke((r * 0.10f).coerceAtLeast(1.1f)))
        }

        itemId == "stone" || itemId.endsWith("_ore") -> {
            val baseCol = when (itemId) {
                "copper_ore" -> Color(0xFF7D7B78)
                "silver_ore" -> Color(0xFF6A7580)
                "gold_ore" -> Color(0xFF786E5C)
                else -> Color(0xFF8C969E)
            }
            val rock = Path().apply {
                moveTo(cx - r * 0.68f, cy + r * 0.48f)
                lineTo(cx - r * 0.54f, cy - r * 0.34f)
                lineTo(cx + r * 0.12f, cy - r * 0.62f)
                lineTo(cx + r * 0.68f, cy - r * 0.14f)
                lineTo(cx + r * 0.54f, cy + r * 0.52f)
                close()
            }
            drawPath(rock, baseCol)
            drawPath(rock, outline, style = Stroke((r * 0.11f).coerceAtLeast(1.2f)))
            if (itemId.endsWith("_ore")) {
                val veinCol = when (itemId) {
                    "copper_ore" -> Color(0xFFE58547)
                    "silver_ore" -> Color(0xFFE8F3FA)
                    else -> Color(0xFFFFD84D)
                }
                drawCircle(veinCol, r * 0.20f, Offset(cx - r * 0.18f, cy - r * 0.08f))
                drawCircle(veinCol, r * 0.16f, Offset(cx + r * 0.24f, cy + r * 0.16f))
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
            drawPath(gem, Color(0xFF56CCF2))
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
            drawPath(feather, Color(0xFF3E9FF5))
            drawPath(feather, Color(0xFF1D4E89), style = Stroke((r * 0.09f).coerceAtLeast(1f)))
            drawLine(Color(0xFFD6F0FF), Offset(cx - r * 0.66f, cy + r * 0.72f), Offset(cx + r * 0.52f, cy - r * 0.52f), strokeWidth = (r * 0.11f).coerceAtLeast(1.2f), cap = StrokeCap.Round)
        }

        itemId == "sprinkler_basic" || itemId == "sprinkler_gold" -> {
            val isGold = itemId == "sprinkler_gold"
            val bodyCol = if (isGold) Color(0xFFF5C842) else Color(0xFFD67C43)
            val rimCol = if (isGold) Color(0xFFFFEE9C) else Color(0xFF8C532E)
            // Cross irrigation arms
            drawLine(rimCol, Offset(cx - r * 0.74f, cy), Offset(cx + r * 0.74f, cy), strokeWidth = (r * 0.24f).coerceAtLeast(2f), cap = StrokeCap.Round)
            drawLine(rimCol, Offset(cx, cy - r * 0.74f), Offset(cx, cy + r * 0.74f), strokeWidth = (r * 0.24f).coerceAtLeast(2f), cap = StrokeCap.Round)
            drawCircle(bodyCol, r * 0.42f, Offset(cx, cy))
            drawCircle(outline, r * 0.42f, Offset(cx, cy), style = Stroke((r * 0.10f).coerceAtLeast(1.1f)))
            drawCircle(Color(0xFF7BE0FF), r * 0.18f, Offset(cx, cy))
        }

        itemId == "fertilizer" -> {
            drawRoundRect(Color(0xFF4CA84A), Offset(cx - r * 0.56f, cy - r * 0.48f), Size(r * 1.12f, r * 1.24f), CornerRadius(r * 0.24f, r * 0.24f))
            drawRoundRect(outline, Offset(cx - r * 0.56f, cy - r * 0.48f), Size(r * 1.12f, r * 1.24f), CornerRadius(r * 0.24f, r * 0.24f), style = Stroke((r * 0.10f).coerceAtLeast(1.1f)))
            drawLeafPlume(cx, cy + r * 0.08f, r * 0.42f, Color(0xFFFFE57F))
        }

        itemId == "wild_mushroom" -> {
            drawRoundRect(Color(0xFFF5E6C8), Offset(cx - r * 0.22f, cy + r * 0.04f), Size(r * 0.44f, r * 0.64f), CornerRadius(r * 0.12f, r * 0.12f))
            drawArc(Color(0xFFD94A38), 180f, 180f, true, Offset(cx - r * 0.72f, cy - r * 0.58f), Size(r * 1.44f, r * 1.32f))
            drawCircle(Color(0xFFFFF5E1), r * 0.14f, Offset(cx - r * 0.28f, cy - r * 0.24f))
            drawCircle(Color(0xFFFFF5E1), r * 0.11f, Offset(cx + r * 0.24f, cy - r * 0.16f))
        }

        itemId == "wild_berry" -> {
            drawLeafPlume(cx, cy - r * 0.42f, r * 0.42f, Color(0xFF4CA84A))
            drawCircle(Color(0xFF6A4C93), r * 0.34f, Offset(cx - r * 0.22f, cy + r * 0.12f))
            drawCircle(Color(0xFF8C6BB1), r * 0.34f, Offset(cx + r * 0.22f, cy + r * 0.16f))
            drawCircle(Color(0xFF5A3D82), r * 0.34f, Offset(cx, cy - r * 0.14f))
        }

        itemId == "mountain_herb" -> {
            drawLeafPlume(cx, cy + r * 0.12f, r * 0.78f, Color(0xFF43A047))
            drawCircle(Color(0xFFA5F09E), r * 0.16f, Offset(cx, cy - r * 0.42f))
        }

        // Cooked Dishes
        itemId.startsWith("dish_") -> {
            // Plate rim + inner shadow
            drawOval(Color(0xFFEBE4D4), Offset(cx - r * 0.80f, cy - r * 0.24f), Size(r * 1.60f, r * 0.96f))
            drawOval(Color(0xFFFFFDF7), Offset(cx - r * 0.72f, cy - r * 0.26f), Size(r * 1.44f, r * 0.84f))
            drawOval(Color(0xFFC2B7A3), Offset(cx - r * 0.80f, cy - r * 0.26f), Size(r * 1.60f, r * 0.96f), style = Stroke((r * 0.10f).coerceAtLeast(1.1f)))
            // Meal mound + garnish dot
            drawOval(accentColor, Offset(cx - r * 0.52f, cy - r * 0.34f), Size(r * 1.04f, r * 0.68f))
            drawCircle(Color(0xFF56B84C), r * 0.13f, Offset(cx, cy - r * 0.24f))
            // Rising steam curls
            for (sx in listOf(-0.26f, 0f, 0.26f)) {
                drawLine(
                    color = Color(0xBBFFFFFF),
                    start = Offset(cx + sx * r, cy - r * 0.44f),
                    end = Offset(cx + (sx + 0.08f) * r, cy - r * 0.84f),
                    strokeWidth = (r * 0.11f).coerceAtLeast(1.2f),
                    cap = StrokeCap.Round
                )
            }
        }

        else -> {
            drawCircle(accentColor, r * 0.72f, Offset(cx, cy))
            drawCircle(outline, r * 0.72f, Offset(cx, cy), style = Stroke((r * 0.11f).coerceAtLeast(1.2f)))
            drawCircle(Color.White.copy(alpha = 0.55f), r * 0.22f, Offset(cx - r * 0.22f, cy - r * 0.22f))
        }
    }
}

private fun DrawScope.drawLeafPlume(cx: Float, cy: Float, r: Float, leafCol: Color) {
    for (ang in listOf(-35f, 0f, 35f)) {
        val rad = ang * (Math.PI.toFloat() / 180f)
        val ex = cx + sin(rad) * r
        val ey = cy - cos(rad) * r * 0.85f
        drawLine(
            color = leafCol,
            start = Offset(cx, cy + r * 0.2f),
            end = Offset(ex, ey),
            strokeWidth = (r * 0.26f).coerceAtLeast(1.8f),
            cap = StrokeCap.Round
        )
    }
}
