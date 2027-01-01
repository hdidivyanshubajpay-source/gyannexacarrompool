package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.StrikerPattern
import com.example.model.StrikerSkin
import com.example.ui.theme.BrassBright
import com.example.ui.theme.BrassDeep
import com.example.ui.theme.BrassGold
import com.example.ui.theme.CharcoalOutline
import com.example.ui.theme.EspressoBg
import com.example.ui.theme.IvoryCream
import com.example.ui.theme.WalnutCard
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun BrassPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
) {
    val shape = RoundedCornerShape(16.dp)
    val gradient = if (enabled) {
        Brush.horizontalGradient(listOf(BrassDeep, BrassGold, BrassBright, BrassGold))
    } else {
        Brush.horizontalGradient(listOf(CharcoalOutline, CharcoalOutline))
    }
    Box(
        modifier = modifier
            .heightIn(min = 52.dp)
            .clip(shape)
            .background(gradient)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (enabled) EspressoBg else IvoryCream.copy(alpha = 0.6f),
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = if (enabled) EspressoBg else IvoryCream.copy(alpha = 0.6f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun CoinBadge(
    coins: Int,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = WalnutCard.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, BrassGold.copy(alpha = 0.55f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Filled.MonetizationOn,
                contentDescription = "Coins",
                tint = BrassBright,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = coins.toString(),
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = IvoryCream,
            )
        }
    }
}

@Composable
fun StrikerPreview(
    skin: StrikerSkin,
    size: Dp = 56.dp,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.size(size)) {
        val radius = this.size.minDimension * 0.44f
        drawStrikerDisc(
            center = Offset(this.size.width / 2f, this.size.height / 2f),
            radius = radius,
            skin = skin,
        )
    }
}

/** Shared high-craft striker renderer for both the shop cards and live game canvas. */
fun DrawScope.drawStrikerDisc(
    center: Offset,
    radius: Float,
    skin: StrikerSkin,
) {
    val core = Color(skin.coreHex)
    val rim = Color(skin.rimHex)
    val accent = Color(skin.accentHex)

    // Soft drop shadow
    drawCircle(
        color = Color.Black.copy(alpha = 0.42f),
        radius = radius * 1.03f,
        center = Offset(center.x + radius * 0.10f, center.y + radius * 0.14f),
    )

    // Outer metallic rim
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(rim, rim.copy(alpha = 0.85f), Color.Black.copy(alpha = 0.72f)),
            center = Offset(center.x - radius * 0.25f, center.y - radius * 0.25f),
            radius = radius * 1.45f,
        ),
        radius = radius,
        center = center,
    )

    // Inner core disc
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.45f),
                core,
                core.copy(alpha = 0.88f),
            ),
            center = Offset(center.x - radius * 0.28f, center.y - radius * 0.28f),
            radius = radius * 1.15f,
        ),
        radius = radius * 0.82f,
        center = center,
    )

    // Ornate carved motif
    when (skin.pattern) {
        StrikerPattern.CLASSIC_RINGS -> {
            drawCircle(accent.copy(alpha = 0.65f), radius * 0.60f, center, style = Stroke(radius * 0.08f))
            drawCircle(accent.copy(alpha = 0.50f), radius * 0.34f, center, style = Stroke(radius * 0.07f))
            drawCircle(rim, radius * 0.14f, center)
        }
        StrikerPattern.LOTUS_BRASS -> {
            val petals = 8
            for (i in 0 until petals) {
                val a = (i * 2.0 * PI / petals).toFloat()
                val px = center.x + cos(a) * radius * 0.38f
                val py = center.y + sin(a) * radius * 0.38f
                drawCircle(accent.copy(alpha = 0.75f), radius * 0.14f, Offset(px, py))
            }
            drawCircle(rim, radius * 0.20f, center)
        }
        StrikerPattern.EMERALD_CROWN -> {
            drawCircle(rim, radius * 0.58f, center, style = Stroke(radius * 0.08f))
            val star = Path()
            for (i in 0 until 10) {
                val r = if (i % 2 == 0) radius * 0.48f else radius * 0.22f
                val a = (i * PI / 5.0 - PI / 2.0).toFloat()
                val px = center.x + cos(a) * r
                val py = center.y + sin(a) * r
                if (i == 0) star.moveTo(px, py) else star.lineTo(px, py)
            }
            star.close()
            drawPath(star, color = accent.copy(alpha = 0.9f))
        }
        StrikerPattern.RUBY_STAR -> {
            drawCircle(rim, radius * 0.62f, center, style = Stroke(radius * 0.08f))
            for (i in 0 until 6) {
                val a = (i * PI / 3.0).toFloat()
                val p1 = Offset(center.x + cos(a) * radius * 0.16f, center.y + sin(a) * radius * 0.16f)
                val p2 = Offset(center.x + cos(a) * radius * 0.56f, center.y + sin(a) * radius * 0.56f)
                drawLine(accent.copy(alpha = 0.92f), p1, p2, strokeWidth = radius * 0.11f)
            }
            drawCircle(rim, radius * 0.19f, center)
        }
        StrikerPattern.ROYAL_COMPASS -> {
            drawCircle(accent.copy(alpha = 0.8f), radius * 0.64f, center, style = Stroke(radius * 0.06f))
            val compass = Path()
            for (i in 0 until 8) {
                val r = if (i % 2 == 0) radius * 0.58f else radius * 0.18f
                val a = (i * PI / 4.0 - PI / 2.0).toFloat()
                val px = center.x + cos(a) * r
                val py = center.y + sin(a) * r
                if (i == 0) compass.moveTo(px, py) else compass.lineTo(px, py)
            }
            compass.close()
            drawPath(compass, color = rim)
            drawCircle(core, radius * 0.15f, center)
        }
        StrikerPattern.SUNBURST_GOLD -> {
            drawCircle(accent.copy(alpha = 0.9f), radius * 0.60f, center, style = Stroke(radius * 0.09f))
            for (i in 0 until 12) {
                val a = (i * PI / 6.0).toFloat()
                val p1 = Offset(center.x + cos(a) * radius * 0.25f, center.y + sin(a) * radius * 0.25f)
                val p2 = Offset(center.x + cos(a) * radius * 0.55f, center.y + sin(a) * radius * 0.55f)
                drawLine(rim, p1, p2, strokeWidth = radius * 0.08f)
            }
            drawCircle(accent, radius * 0.23f, center)
            drawCircle(Color.White.copy(alpha = 0.7f), radius * 0.08f, center)
        }
    }

    // Gloss highlight crescent
    drawCircle(
        color = Color.White.copy(alpha = 0.28f),
        radius = radius * 0.22f,
        center = Offset(center.x - radius * 0.30f, center.y - radius * 0.32f),
    )
}
