package com.example.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.model.StrikerPattern
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Pure Jetpack Compose vector emblems for the 20 new Carrom Pool strikers.
 * Zero external drawables or image downloads required.
 */
internal fun DrawScope.drawExtendedStrikerMotif(
    pattern: StrikerPattern,
    center: Offset,
    radius: Float,
    core: Color,
    rim: Color,
    accent: Color,
) {
    when (pattern) {
        StrikerPattern.DRAGON_BLAZE -> {
            drawCircle(rim.copy(alpha = 0.85f), radius * 0.66f, center, style = Stroke(radius * 0.08f))
            val wings = Path().apply {
                moveTo(center.x, center.y - radius * 0.56f)
                lineTo(center.x + radius * 0.24f, center.y - radius * 0.14f)
                lineTo(center.x + radius * 0.58f, center.y - radius * 0.24f)
                lineTo(center.x + radius * 0.26f, center.y + radius * 0.18f)
                lineTo(center.x + radius * 0.18f, center.y + radius * 0.56f)
                lineTo(center.x, center.y + radius * 0.26f)
                lineTo(center.x - radius * 0.18f, center.y + radius * 0.56f)
                lineTo(center.x - radius * 0.26f, center.y + radius * 0.18f)
                lineTo(center.x - radius * 0.58f, center.y - radius * 0.24f)
                lineTo(center.x - radius * 0.24f, center.y - radius * 0.14f)
                close()
            }
            drawPath(wings, Brush.radialGradient(listOf(accent, rim, Color(0xFF991B1B)), center, radius * 0.65f))
            drawCircle(Color.White.copy(alpha = 0.85f), radius * 0.11f, center)
        }
        StrikerPattern.THUNDER_BOLT -> {
            drawCircle(rim.copy(alpha = 0.72f), radius * 0.64f, center, style = Stroke(radius * 0.07f))
            val bolt = Path().apply {
                moveTo(center.x + radius * 0.12f, center.y - radius * 0.58f)
                lineTo(center.x - radius * 0.24f, center.y + radius * 0.04f)
                lineTo(center.x + radius * 0.04f, center.y + radius * 0.04f)
                lineTo(center.x - radius * 0.16f, center.y + radius * 0.58f)
                lineTo(center.x + radius * 0.28f, center.y - radius * 0.06f)
                lineTo(center.x - radius * 0.02f, center.y - radius * 0.06f)
                close()
            }
            drawPath(bolt, accent)
            drawPath(bolt, Color.White.copy(alpha = 0.8f), style = Stroke(radius * 0.035f, join = StrokeJoin.Round))
        }
        StrikerPattern.ROYAL_PHOENIX -> {
            drawStarPolygon(center, radius * 0.64f, radius * 0.26f, 6, rim)
            drawStarPolygon(center, radius * 0.44f, radius * 0.20f, 6, accent, angleOffset = (PI / 6.0).toFloat())
            drawCircle(Color.White.copy(alpha = 0.9f), radius * 0.13f, center)
        }
        StrikerPattern.SHADOW_VIPER -> {
            drawCircle(rim, radius * 0.62f, center, style = Stroke(radius * 0.08f))
            val fangL = Path().apply {
                moveTo(center.x - radius * 0.34f, center.y - radius * 0.32f)
                lineTo(center.x - radius * 0.08f, center.y + radius * 0.44f)
                lineTo(center.x - radius * 0.28f, center.y - radius * 0.02f)
                close()
            }
            val fangR = Path().apply {
                moveTo(center.x + radius * 0.34f, center.y - radius * 0.32f)
                lineTo(center.x + radius * 0.08f, center.y + radius * 0.44f)
                lineTo(center.x + radius * 0.28f, center.y - radius * 0.02f)
                close()
            }
            drawPath(fangL, accent)
            drawPath(fangR, accent)
            drawCircle(accent, radius * 0.12f, Offset(center.x, center.y - radius * 0.22f))
        }
        StrikerPattern.CYBER_PULSE -> {
            drawCircle(rim, radius * 0.64f, center, style = Stroke(radius * 0.07f))
            drawCircle(accent, radius * 0.42f, center, style = Stroke(radius * 0.06f))
            for (i in 0 until 4) {
                val a = (i * PI / 2.0 + PI / 4.0).toFloat()
                drawLine(
                    color = rim,
                    start = Offset(center.x + cos(a) * radius * 0.22f, center.y + sin(a) * radius * 0.22f),
                    end = Offset(center.x + cos(a) * radius * 0.66f, center.y + sin(a) * radius * 0.66f),
                    strokeWidth = radius * 0.08f,
                    cap = StrokeCap.Round,
                )
            }
            drawRect(
                color = accent,
                topLeft = Offset(center.x - radius * 0.14f, center.y - radius * 0.14f),
                size = Size(radius * 0.28f, radius * 0.28f),
            )
        }
        StrikerPattern.GOLDEN_COBRA -> {
            val hood = Path().apply {
                moveTo(center.x, center.y - radius * 0.56f)
                cubicTo(
                    center.x + radius * 0.58f, center.y - radius * 0.36f,
                    center.x + radius * 0.50f, center.y + radius * 0.28f,
                    center.x, center.y + radius * 0.56f,
                )
                cubicTo(
                    center.x - radius * 0.50f, center.y + radius * 0.28f,
                    center.x - radius * 0.58f, center.y - radius * 0.36f,
                    center.x, center.y - radius * 0.56f,
                )
                close()
            }
            drawPath(hood, Brush.radialGradient(listOf(accent, rim, core), center, radius * 0.60f))
            drawCircle(core, radius * 0.12f, Offset(center.x - radius * 0.16f, center.y - radius * 0.12f))
            drawCircle(core, radius * 0.12f, Offset(center.x + radius * 0.16f, center.y - radius * 0.12f))
            drawLine(accent, Offset(center.x, center.y + radius * 0.06f), Offset(center.x, center.y + radius * 0.44f), radius * 0.06f)
        }
        StrikerPattern.ICE_GLACIER -> {
            for (i in 0 until 6) {
                val a = (i * PI / 3.0).toFloat()
                val pEnd = Offset(center.x + cos(a) * radius * 0.64f, center.y + sin(a) * radius * 0.64f)
                drawLine(accent, center, pEnd, strokeWidth = radius * 0.07f, cap = StrokeCap.Round)
                val mid = Offset(center.x + cos(a) * radius * 0.40f, center.y + sin(a) * radius * 0.40f)
                val b1 = Offset(mid.x + cos(a + 0.7f) * radius * 0.18f, mid.y + sin(a + 0.7f) * radius * 0.18f)
                val b2 = Offset(mid.x + cos(a - 0.7f) * radius * 0.18f, mid.y + sin(a - 0.7f) * radius * 0.18f)
                drawLine(rim, mid, b1, strokeWidth = radius * 0.05f, cap = StrokeCap.Round)
                drawLine(rim, mid, b2, strokeWidth = radius * 0.05f, cap = StrokeCap.Round)
            }
            drawCircle(Color.White.copy(alpha = 0.9f), radius * 0.16f, center)
        }
        StrikerPattern.CRIMSON_FURY -> {
            drawCircle(rim, radius * 0.64f, center, style = Stroke(radius * 0.08f))
            for (i in 0 until 4) {
                val a = (i * PI / 2.0).toFloat()
                val blade = Path().apply {
                    moveTo(center.x + cos(a) * radius * 0.62f, center.y + sin(a) * radius * 0.62f)
                    lineTo(center.x + cos(a + 0.45f) * radius * 0.24f, center.y + sin(a + 0.45f) * radius * 0.24f)
                    lineTo(center.x, center.y)
                    close()
                }
                drawPath(blade, if (i % 2 == 0) rim else accent)
            }
            drawCircle(Color.White.copy(alpha = 0.85f), radius * 0.12f, center)
        }
        StrikerPattern.EMERALD_KING -> {
            drawCircle(accent, radius * 0.62f, center, style = Stroke(radius * 0.07f))
            val crown = Path().apply {
                moveTo(center.x - radius * 0.42f, center.y + radius * 0.26f)
                lineTo(center.x - radius * 0.46f, center.y - radius * 0.22f)
                lineTo(center.x - radius * 0.16f, center.y + radius * 0.02f)
                lineTo(center.x, center.y - radius * 0.36f)
                lineTo(center.x + radius * 0.16f, center.y + radius * 0.02f)
                lineTo(center.x + radius * 0.46f, center.y - radius * 0.22f)
                lineTo(center.x + radius * 0.42f, center.y + radius * 0.26f)
                close()
            }
            drawPath(crown, accent)
            drawCircle(rim, radius * 0.11f, Offset(center.x, center.y + radius * 0.08f))
        }
        StrikerPattern.NEON_COMET -> {
            drawArc(
                color = accent,
                startAngle = 210f,
                sweepAngle = 220f,
                useCenter = false,
                topLeft = Offset(center.x - radius * 0.58f, center.y - radius * 0.58f),
                size = Size(radius * 1.16f, radius * 1.16f),
                style = Stroke(radius * 0.11f, cap = StrokeCap.Round),
            )
            drawArc(
                color = rim,
                startAngle = 30f,
                sweepAngle = 160f,
                useCenter = false,
                topLeft = Offset(center.x - radius * 0.40f, center.y - radius * 0.40f),
                size = Size(radius * 0.80f, radius * 0.80f),
                style = Stroke(radius * 0.09f, cap = StrokeCap.Round),
            )
            drawCircle(Color.White, radius * 0.18f, center)
        }
        StrikerPattern.OBSIDIAN_STAR -> {
            drawStarPolygon(center, radius * 0.66f, radius * 0.22f, 8, rim)
            drawStarPolygon(center, radius * 0.38f, radius * 0.16f, 4, accent)
        }
        StrikerPattern.SILVER_FALCON -> {
            drawCircle(rim.copy(alpha = 0.7f), radius * 0.62f, center, style = Stroke(radius * 0.06f))
            val chev1 = Path().apply {
                moveTo(center.x - radius * 0.44f, center.y - radius * 0.08f)
                lineTo(center.x, center.y - radius * 0.40f)
                lineTo(center.x + radius * 0.44f, center.y - radius * 0.08f)
                lineTo(center.x, center.y - radius * 0.18f)
                close()
            }
            val chev2 = Path().apply {
                moveTo(center.x - radius * 0.38f, center.y + radius * 0.28f)
                lineTo(center.x, center.y - radius * 0.04f)
                lineTo(center.x + radius * 0.38f, center.y + radius * 0.28f)
                lineTo(center.x, center.y + radius * 0.16f)
                close()
            }
            drawPath(chev1, rim)
            drawPath(chev2, accent)
        }
        StrikerPattern.PLASMA_CORE -> {
            drawCircle(rim, radius * 0.58f, center, style = Stroke(radius * 0.06f))
            drawOval(
                color = accent,
                topLeft = Offset(center.x - radius * 0.56f, center.y - radius * 0.22f),
                size = Size(radius * 1.12f, radius * 0.44f),
                style = Stroke(radius * 0.06f),
            )
            drawOval(
                color = accent,
                topLeft = Offset(center.x - radius * 0.22f, center.y - radius * 0.56f),
                size = Size(radius * 0.44f, radius * 1.12f),
                style = Stroke(radius * 0.06f),
            )
            drawCircle(Color.White.copy(alpha = 0.92f), radius * 0.15f, center)
        }
        StrikerPattern.SOLAR_FLARE -> {
            for (i in 0 until 12) {
                val a = (i * PI / 6.0).toFloat()
                val rEnd = if (i % 2 == 0) radius * 0.66f else radius * 0.44f
                drawLine(
                    color = if (i % 2 == 0) accent else rim,
                    start = Offset(center.x + cos(a) * radius * 0.24f, center.y + sin(a) * radius * 0.24f),
                    end = Offset(center.x + cos(a) * rEnd, center.y + sin(a) * rEnd),
                    strokeWidth = radius * 0.08f,
                    cap = StrokeCap.Round,
                )
            }
            drawCircle(accent, radius * 0.24f, center)
            drawCircle(Color.White.copy(alpha = 0.85f), radius * 0.10f, center)
        }
        StrikerPattern.ARCTIC_WOLF -> {
            drawCircle(rim.copy(alpha = 0.8f), radius * 0.62f, center, style = Stroke(radius * 0.06f))
            val moon = Path().apply {
                addOval(androidx.compose.ui.geometry.Rect(center, radius * 0.44f))
            }
            drawPath(moon, accent.copy(alpha = 0.88f))
            drawCircle(core, radius * 0.34f, Offset(center.x + radius * 0.18f, center.y - radius * 0.10f))
            drawCircle(rim, radius * 0.10f, Offset(center.x - radius * 0.18f, center.y - radius * 0.12f))
        }
        StrikerPattern.TITANIUM_EDGE -> {
            drawCircle(rim, radius * 0.60f, center, style = Stroke(radius * 0.10f))
            drawLine(accent, Offset(center.x - radius * 0.56f, center.y), Offset(center.x + radius * 0.56f, center.y), radius * 0.09f)
            drawLine(accent, Offset(center.x, center.y - radius * 0.56f), Offset(center.x, center.y + radius * 0.56f), radius * 0.09f)
            drawCircle(core, radius * 0.22f, center)
            drawCircle(accent, radius * 0.10f, center)
        }
        StrikerPattern.JADE_DRAGON -> {
            drawCircle(rim, radius * 0.60f, center, style = Stroke(radius * 0.07f))
            drawArc(
                color = accent,
                startAngle = 0f,
                sweepAngle = 250f,
                useCenter = false,
                topLeft = Offset(center.x - radius * 0.38f, center.y - radius * 0.38f),
                size = Size(radius * 0.76f, radius * 0.76f),
                style = Stroke(radius * 0.12f, cap = StrokeCap.Round),
            )
            drawCircle(rim, radius * 0.15f, center)
        }
        StrikerPattern.AMBER_STRIKE -> {
            drawStarPolygon(center, radius * 0.58f, radius * 0.30f, 4, accent)
            drawCircle(rim, radius * 0.22f, center)
            drawCircle(Color.White.copy(alpha = 0.75f), radius * 0.09f, center)
        }
        StrikerPattern.COBALT_HAWK -> {
            drawCircle(rim, radius * 0.58f, center, style = Stroke(radius * 0.07f))
            val diamond = Path().apply {
                moveTo(center.x, center.y - radius * 0.52f)
                lineTo(center.x + radius * 0.44f, center.y)
                lineTo(center.x, center.y + radius * 0.52f)
                lineTo(center.x - radius * 0.44f, center.y)
                close()
            }
            drawPath(diamond, accent.copy(alpha = 0.9f))
            drawCircle(rim, radius * 0.17f, center)
        }
        StrikerPattern.BRONZE_KNIGHT -> {
            val shield = Path().apply {
                moveTo(center.x - radius * 0.38f, center.y - radius * 0.36f)
                lineTo(center.x + radius * 0.38f, center.y - radius * 0.36f)
                lineTo(center.x + radius * 0.34f, center.y + radius * 0.12f)
                lineTo(center.x, center.y + radius * 0.50f)
                lineTo(center.x - radius * 0.34f, center.y + radius * 0.12f)
                close()
            }
            drawPath(shield, rim)
            drawPath(shield, accent, style = Stroke(radius * 0.06f, join = StrokeJoin.Round))
            drawLine(accent, Offset(center.x, center.y - radius * 0.30f), Offset(center.x, center.y + radius * 0.38f), radius * 0.07f)
        }
        else -> Unit
    }
}

private fun DrawScope.drawStarPolygon(
    center: Offset,
    outerR: Float,
    innerR: Float,
    points: Int,
    color: Color,
    angleOffset: Float = 0f,
) {
    val path = Path()
    val total = points * 2
    for (i in 0 until total) {
        val r = if (i % 2 == 0) outerR else innerR
        val a = (i * PI / points - PI / 2.0).toFloat() + angleOffset
        val px = center.x + cos(a) * r
        val py = center.y + sin(a) * r
        if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
    }
    path.close()
    drawPath(path, color)
}
