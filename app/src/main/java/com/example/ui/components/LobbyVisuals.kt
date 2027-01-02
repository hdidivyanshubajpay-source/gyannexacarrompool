package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AppTab
import com.example.model.ArenaCatalog
import com.example.model.ChestSlotState
import com.example.model.ChestTier
import com.example.model.RuleStyle
import com.example.ui.theme.BadgeRed
import com.example.ui.theme.BoardWoodGrain
import com.example.ui.theme.BoardWoodLight
import com.example.ui.theme.BrassBright
import com.example.ui.theme.BrassDeep
import com.example.ui.theme.BrassGold
import com.example.ui.theme.CarromGreenDark
import com.example.ui.theme.CarromGreenLight
import com.example.ui.theme.CarromGreenMid
import com.example.ui.theme.ChestSlotBorder
import com.example.ui.theme.ChestSlotDark
import com.example.ui.theme.DiscBlueDark
import com.example.ui.theme.DiscBlueLight
import com.example.ui.theme.DiscBlueMid
import com.example.ui.theme.EspressoBg
import com.example.ui.theme.FreestyleAmberDark
import com.example.ui.theme.FreestyleAmberLight
import com.example.ui.theme.FreestyleAmberMid
import com.example.ui.theme.GemBlue
import com.example.ui.theme.GemCyan
import com.example.ui.theme.IvoryCream
import com.example.ui.theme.LogoPurpleBottom
import com.example.ui.theme.LogoPurpleTop
import com.example.ui.theme.LogoRedPool
import com.example.ui.theme.NavActiveGoldBottom
import com.example.ui.theme.NavActiveGoldTop
import com.example.ui.theme.NavWoodBrown
import com.example.ui.theme.NavWoodCream
import com.example.ui.theme.PlusGreen
import com.example.ui.theme.PlusGreenDark
import com.example.ui.theme.TopWoodDark
import com.example.ui.theme.TopWoodLight
import com.example.ui.theme.TopWoodMid
import com.example.ui.theme.WoodButtonDark
import com.example.ui.theme.WoodButtonLight
import com.example.ui.theme.WoodButtonMid
import com.example.ui.theme.WoodTrimGold

@Composable
fun TopWoodHeaderBar(
    level: Int,
    gems: Int,
    coins: Int,
    onAvatarClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onInboxClick: () -> Unit,
    onAddGemsClick: () -> Unit,
    onAddCoinsClick: () -> Unit,
    selectedAvatarId: String = "default",
    modifier: Modifier = Modifier,
) {
    val avatar = com.example.model.PassAvatarCatalog.byId(selectedAvatarId)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(TopWoodLight, TopWoodMid, TopWoodDark),
                )
            )
            .statusBarsPadding(),
    ) {
        // Subtle horizontal wood grain line
        Canvas(modifier = Modifier.matchParentSize()) {
            val h = size.height
            drawLine(Color.White.copy(alpha = 0.14f), Offset(0f, h * 0.28f), Offset(size.width, h * 0.28f), 2f)
            drawLine(Color.Black.copy(alpha = 0.12f), Offset(0f, h * 0.56f), Offset(size.width, h * 0.56f), 2f)
            drawLine(Color(0xFF3E1F0F), Offset(0f, h - 2f), Offset(size.width, h - 2f), 5f)
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            // Left: Avatar + Level star, Settings, Inbox
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clickable(onClick = onAvatarClick)
                        .testTag("header_avatar_button"),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Brush.verticalGradient(listOf(avatar.bgTop, avatar.bgBottom)))
                            .border(2.dp, avatar.borderColor, RoundedCornerShape(8.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = avatar.icon,
                            contentDescription = "Profile",
                            tint = avatar.tint,
                            modifier = Modifier.size(28.dp),
                        )
                    }
                    // Star level badge
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = 4.dp, y = (-2).dp)
                            .size(22.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Star,
                            contentDescription = null,
                            tint = BrassBright,
                            modifier = Modifier.size(22.dp),
                        )
                        Text(
                            text = level.coerceAtMost(99).toString(),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = EspressoBg,
                        )
                    }
                }

                RoundWoodIconBtn(
                    icon = Icons.Filled.Settings,
                    contentDesc = "Settings",
                    onClick = onSettingsClick,
                    tag = "header_settings_button",
                )
                RoundWoodIconBtn(
                    icon = Icons.Filled.Email,
                    contentDesc = "Inbox",
                    onClick = onInboxClick,
                    tag = "header_inbox_button",
                )
            }

            // Right: Gems & Coins currency pills
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                CurrencyPill(
                    value = gems.toString(),
                    icon = Icons.Filled.Diamond,
                    iconTint = GemBlue,
                    accentTint = GemCyan,
                    onAddClick = onAddGemsClick,
                    tag = "gems_pill",
                )
                CurrencyPill(
                    value = ArenaCatalog.formatSpaced(coins),
                    icon = Icons.Filled.MonetizationOn,
                    iconTint = BrassBright,
                    accentTint = BrassDeep,
                    onAddClick = onAddCoinsClick,
                    tag = "coins_pill",
                )
            }
        }
    }
}

@Composable
private fun RoundWoodIconBtn(
    icon: ImageVector,
    contentDesc: String,
    onClick: () -> Unit,
    tag: String,
) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .testTag(tag),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(Brush.verticalGradient(listOf(WoodButtonLight.copy(alpha = 0.85f), WoodButtonDark.copy(alpha = 0.9f))))
                .border(1.5.dp, Color(0xFF4A2511), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDesc,
                tint = Color(0xFFFFF0D4),
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun CurrencyPill(
    value: String,
    icon: ImageVector,
    iconTint: Color,
    accentTint: Color,
    onAddClick: () -> Unit,
    tag: String,
) {
    Row(
        modifier = Modifier
            .height(32.dp)
            .clip(RoundedCornerShape(50))
            .background(Color(0xFF452010))
            .border(1.5.dp, WoodTrimGold.copy(alpha = 0.55f), RoundedCornerShape(50))
            .clickable(onClick = onAddClick)
            .padding(start = 4.dp, end = 3.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .background(accentTint.copy(alpha = 0.25f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(5.dp))
        Text(
            text = value,
            fontSize = 12.sp,
            fontWeight = FontWeight.ExtraBold,
            color = IvoryCream,
            maxLines = 1,
        )
        Spacer(Modifier.width(6.dp))
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(Brush.verticalGradient(listOf(PlusGreen, PlusGreenDark)))
                .border(1.dp, Color.White.copy(alpha = 0.55f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Filled.Add, contentDescription = "Add", tint = Color.White, modifier = Modifier.size(14.dp))
        }
    }
}

@Composable
fun QuickWoodActionBtn(
    title: String,
    subtitle: String? = null,
    icon: ImageVector,
    iconTint: Color,
    badgeCount: Int = 0,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tag: String = "",
) {
    Box(modifier = modifier.height(58.dp)) {
        Surface(
            onClick = onClick,
            shape = RoundedCornerShape(10.dp),
            color = Color.Transparent,
            border = BorderStroke(1.5.dp, WoodTrimGold.copy(alpha = 0.72f)),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .align(Alignment.BottomCenter)
                .shadow(4.dp, RoundedCornerShape(10.dp))
                .testTag(tag),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(listOf(WoodButtonLight, WoodButtonMid, WoodButtonDark)))
                    .padding(horizontal = 4.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = title,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = IvoryCream,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (subtitle != null) {
                        Text(
                            text = subtitle,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = BrassBright,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
        // Overlapping top emblem icon
        Box(
            modifier = Modifier
                .size(28.dp)
                .align(Alignment.TopCenter)
                .clip(CircleShape)
                .background(Brush.verticalGradient(listOf(Color(0xFFFFE18A), Color(0xFFC47A16))))
                .border(1.5.dp, Color(0xFF472009), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(18.dp))
        }
        if (badgeCount > 0) {
            NotificationBadge(
                count = badgeCount,
                color = BadgeRed,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 3.dp, y = 4.dp),
            )
        }
    }
}

@Composable
fun NotificationBadge(
    count: Int,
    color: Color = BadgeRed,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(20.dp)
            .clip(CircleShape)
            .background(color)
            .border(1.5.dp, Color.White, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = count.toString(),
            fontSize = 10.sp,
            fontWeight = FontWeight.ExtraBold,
            color = Color.White,
        )
    }
}

/**
 * Custom GyanNexa Carrom Pool emblem matching the reference oval plaque with stacked discs.
 */
@Composable
fun GyanNexaLogoBadge(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Glowing stacked black & white carrom discs
        Canvas(modifier = Modifier.width(120.dp).height(46.dp)) {
            val w = size.width
            val h = size.height
            // Warm radial burst behind discs
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFFD873).copy(alpha = 0.65f), Color.Transparent),
                    center = Offset(w * 0.5f, h * 0.85f),
                    radius = w * 0.55f,
                ),
                radius = w * 0.55f,
                center = Offset(w * 0.5f, h * 0.85f),
            )
            // Black disc (left tilted)
            rotate(-16f, pivot = Offset(w * 0.36f, h * 0.55f)) {
                drawOval(Color(0xFF1A1715), Offset(w * 0.14f, h * 0.28f), Size(w * 0.40f, h * 0.62f))
                drawOval(Color(0xFF5A534E), Offset(w * 0.17f, h * 0.31f), Size(w * 0.34f, h * 0.52f), style = Stroke(3f))
                drawOval(Color(0xFF2D2926), Offset(w * 0.24f, h * 0.41f), Size(w * 0.20f, h * 0.32f), style = Stroke(2f))
            }
            // White ivory disc (right tilted)
            rotate(14f, pivot = Offset(w * 0.64f, h * 0.55f)) {
                drawOval(Color(0xFFD6B98B), Offset(w * 0.44f, h * 0.22f), Size(w * 0.42f, h * 0.66f))
                drawOval(Color(0xFFFFF6E3), Offset(w * 0.46f, h * 0.24f), Size(w * 0.38f, h * 0.56f))
                drawOval(Color(0xFFC29E6A), Offset(w * 0.53f, h * 0.36f), Size(w * 0.24f, h * 0.32f), style = Stroke(3f))
            }
        }

        // Purple oval plaque with gold wood trim containing "GyanNexa CARROM"
        Box(
            modifier = Modifier
                .offset(y = (-12).dp)
                .shadow(10.dp, RoundedCornerShape(50))
                .clip(RoundedCornerShape(50))
                .background(Brush.verticalGradient(listOf(WoodTrimGold, BrassDeep)))
                .padding(3.dp)
                .clip(RoundedCornerShape(50))
                .background(Brush.verticalGradient(listOf(LogoPurpleTop, LogoPurpleBottom)))
                .padding(horizontal = 24.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "GyanNexa",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = IvoryCream,
                    letterSpacing = 1.2.sp,
                    maxLines = 1,
                )
                Text(
                    text = "CARROM",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Black,
                    color = BrassBright,
                    letterSpacing = 1.6.sp,
                    maxLines = 1,
                )
            }
        }

        // Bold glossy red "Pool" badge overlapping bottom edge
        Box(
            modifier = Modifier
                .offset(y = (-24).dp)
                .clip(RoundedCornerShape(50))
                .background(Color(0xFF420A07))
                .border(1.5.dp, IvoryCream.copy(alpha = 0.85f), RoundedCornerShape(50))
                .background(Brush.verticalGradient(listOf(Color(0xFFFF4B3A), LogoRedPool)))
                .padding(horizontal = 18.dp, vertical = 1.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "Pool",
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                fontStyle = FontStyle.Italic,
                color = IvoryCream,
                letterSpacing = 0.8.sp,
            )
        }
    }
}

/**
 * Exact beveled wooden-framed horizontal mode button matching the screenshot:
 * Disc Pool (Blue), Carrom (Green), Freestyle (Amber).
 */
@Composable
fun ModeBannerButton(
    title: String,
    ruleStyle: RuleStyle,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tag: String = "",
) {
    val (bgColors, borderHighlight) = when (ruleStyle) {
        RuleStyle.DISC_POOL -> listOf(DiscBlueLight, DiscBlueMid, DiscBlueDark) to Color(0xFF60B2FF)
        RuleStyle.CARROM -> listOf(CarromGreenLight, CarromGreenMid, CarromGreenDark) to Color(0xFF63E69A)
        RuleStyle.FREESTYLE -> listOf(FreestyleAmberLight, FreestyleAmberMid, FreestyleAmberDark) to Color(0xFFFFDF73)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(92.dp)
            .shadow(8.dp, RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFF8C532B), Color(0xFF47230C))))
            .padding(5.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Brush.horizontalGradient(bgColors))
            .border(1.5.dp, borderHighlight.copy(alpha = 0.65f), RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag(tag),
    ) {
        // Subtle glossy top sheen
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
                .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.22f), Color.Transparent))),
        )

        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = title,
                fontSize = 23.sp,
                lineHeight = 25.sp,
                fontWeight = FontWeight.Black,
                color = IvoryCream,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(end = 8.dp),
            )
            MiniModeBoardArtwork(ruleStyle = ruleStyle)
        }
    }
}

@Composable
private fun MiniModeBoardArtwork(ruleStyle: RuleStyle) {
    Canvas(
        modifier = Modifier
            .size(width = 112.dp, height = 78.dp)
            .rotate(-8f),
    ) {
        val w = size.width
        val h = size.height
        // Soft glow behind miniature board
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color.White.copy(alpha = 0.35f), Color.Transparent),
                center = Offset(w * 0.5f, h * 0.5f),
                radius = w * 0.58f,
            ),
            radius = w * 0.58f,
            center = Offset(w * 0.5f, h * 0.5f),
        )
        // Outer dark walnut rim
        drawRoundRect(
            color = Color(0xFF4B240E),
            topLeft = Offset(w * 0.08f, h * 0.08f),
            size = Size(w * 0.84f, h * 0.84f),
            cornerRadius = CornerRadius(12f, 12f),
        )
        // Wooden playing surface
        drawRoundRect(
            brush = Brush.linearGradient(listOf(BoardWoodLight, BoardWoodGrain)),
            topLeft = Offset(w * 0.14f, h * 0.15f),
            size = Size(w * 0.72f, h * 0.70f),
            cornerRadius = CornerRadius(6f, 6f),
        )
        // Baseline square ink
        drawRect(
            color = Color(0xFF4A2C19).copy(alpha = 0.55f),
            topLeft = Offset(w * 0.24f, h * 0.26f),
            size = Size(w * 0.52f, h * 0.48f),
            style = Stroke(2.2f),
        )
        // Corner pockets
        listOf(
            Offset(w * 0.17f, h * 0.18f),
            Offset(w * 0.83f, h * 0.18f),
            Offset(w * 0.17f, h * 0.82f),
            Offset(w * 0.83f, h * 0.82f),
        ).forEach { p ->
            drawCircle(Color(0xFF140C07), radius = 6.5f, center = p)
        }

        when (ruleStyle) {
            RuleStyle.DISC_POOL -> {
                drawMiniCoin(Offset(w * 0.40f, h * 0.50f), 9f, Color(0xFFFFF8E8))
                drawMiniCoin(Offset(w * 0.52f, h * 0.62f), 9f, Color(0xFFFFF8E8))
                drawMiniPawn(Offset(w * 0.46f, h * 0.24f), Color(0xFFEF4444))
                drawMiniPawn(Offset(w * 0.68f, h * 0.62f), Color(0xFF22C55E))
            }
            RuleStyle.CARROM -> {
                drawMiniCoin(Offset(w * 0.36f, h * 0.46f), 8.5f, Color(0xFFFFF8E8))
                drawMiniCoin(Offset(w * 0.55f, h * 0.42f), 8.5f, Color(0xFF23201E))
                drawMiniCoin(Offset(w * 0.42f, h * 0.66f), 8.5f, Color(0xFFE11D48))
                drawMiniPawn(Offset(w * 0.44f, h * 0.24f), Color(0xFFA855F7))
                drawMiniPawn(Offset(w * 0.69f, h * 0.58f), Color(0xFFFACC15))
            }
            RuleStyle.FREESTYLE -> {
                drawMiniCoin(Offset(w * 0.46f, h * 0.54f), 8.5f, Color(0xFFFFF8E8))
                drawMiniCoin(Offset(w * 0.64f, h * 0.60f), 8.5f, Color(0xFF23201E))
                drawMiniCoin(Offset(w * 0.35f, h * 0.72f), 8.5f, Color(0xFFE11D48))
                // Green "8" & Red "2" style score blocks
                drawRoundRect(Color(0xFF16A34A), Offset(w * 0.28f, h * 0.16f), Size(24f, 24f), CornerRadius(5f, 5f))
                drawRoundRect(Color.White, Offset(w * 0.28f, h * 0.16f), Size(24f, 24f), CornerRadius(5f, 5f), style = Stroke(2f))
                drawRoundRect(Color(0xFFDC2626), Offset(w * 0.58f, h * 0.16f), Size(24f, 24f), CornerRadius(5f, 5f))
                drawRoundRect(Color.White, Offset(w * 0.58f, h * 0.16f), Size(24f, 24f), CornerRadius(5f, 5f), style = Stroke(2f))
            }
        }
    }
}

private fun DrawScope.drawMiniCoin(center: Offset, radius: Float, color: Color) {
    drawCircle(Color.Black.copy(alpha = 0.35f), radius, Offset(center.x + 1.5f, center.y + 2f))
    drawCircle(color, radius, center)
    drawCircle(Color.Black.copy(alpha = 0.22f), radius * 0.65f, center, style = Stroke(1.5f))
}

private fun DrawScope.drawMiniPawn(baseCenter: Offset, color: Color) {
    val body = Path().apply {
        moveTo(baseCenter.x - 10f, baseCenter.y + 11f)
        lineTo(baseCenter.x + 10f, baseCenter.y + 11f)
        lineTo(baseCenter.x + 4f, baseCenter.y - 4f)
        lineTo(baseCenter.x - 4f, baseCenter.y - 4f)
        close()
    }
    drawPath(body, color)
    drawCircle(color, 7.5f, Offset(baseCenter.x, baseCenter.y - 7f))
    drawCircle(Color.White.copy(alpha = 0.4f), 2.8f, Offset(baseCenter.x - 2f, baseCenter.y - 9f))
}

@Composable
fun ChestSlotCard(
    slot: ChestSlotState,
    emptyLabel: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val hasChest = slot.tier != null
    val chestColor = when (slot.tier) {
        ChestTier.WOODEN -> Color(0xFFB36A33)
        ChestTier.SILVER -> Color(0xFF94A3B8)
        ChestTier.GOLD -> BrassBright
        null -> ChestSlotDark
    }
    Box(
        modifier = modifier
            .height(92.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (hasChest) Brush.verticalGradient(listOf(chestColor.copy(alpha = 0.45f), ChestSlotDark)) else Brush.verticalGradient(listOf(ChestSlotDark.copy(alpha = 0.8f), ChestSlotDark)))
            .border(
                width = if (hasChest) 2.dp else 1.5.dp,
                color = if (hasChest) chestColor else ChestSlotBorder,
                shape = RoundedCornerShape(12.dp),
            )
            .clickable(enabled = hasChest, onClick = onClick)
            .padding(6.dp)
            .testTag("chest_slot_${slot.index}"),
        contentAlignment = Alignment.Center,
    ) {
        if (hasChest) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                Icon(
                    imageVector = Icons.Filled.Inventory2,
                    contentDescription = "Open Chest",
                    tint = chestColor,
                    modifier = Modifier.size(34.dp),
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "OPEN",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    color = BrassBright,
                )
                Text(
                    text = slot.tier?.name?.take(4).orEmpty(),
                    fontSize = 9.sp,
                    color = IvoryCream,
                )
            }
        } else {
            Text(
                text = emptyLabel,
                fontSize = 12.sp,
                lineHeight = 15.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF2B0E09),
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
fun WoodenBottomNavBar(
    activeTab: AppTab,
    onSelectTab: (AppTab) -> Unit,
    eventsBadge: Int = 4,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(listOf(NavWoodCream, NavWoodBrown)))
            .border(BorderStroke(1.5.dp, Color(0xFF3E1C0A)))
            .navigationBarsPadding()
            .height(68.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val tabs = listOf(
            Triple(AppTab.HOME, "Home", Icons.Filled.Home),
            Triple(AppTab.FRIENDS, "Friends", Icons.Filled.Groups),
            Triple(AppTab.EQUIPMENT, "Equipment", Icons.Filled.RadioButtonChecked),
            Triple(AppTab.EVENTS, "Events", Icons.Filled.EmojiEvents),
            Triple(AppTab.SHOP, "Shop", Icons.Filled.ShoppingCart),
        )
        tabs.forEach { (tab, label, icon) ->
            val selected = activeTab == tab
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .background(
                        if (selected) {
                            Brush.verticalGradient(listOf(NavActiveGoldTop, NavActiveGoldBottom))
                        } else {
                            Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.08f)))
                        }
                    )
                    .border(width = 0.5.dp, color = Color(0xFF5A3117).copy(alpha = 0.5f))
                    .clickable { onSelectTab(tab) }
                    .testTag("nav_${tab.name.lowercase()}"),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = if (selected) Color(0xFF522706) else Color(0xFF5E3317),
                        modifier = Modifier.size(28.dp),
                    )
                    Text(
                        text = label,
                        fontSize = 11.sp,
                        fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Bold,
                        color = if (selected) Color(0xFF421C03) else Color(0xFF4E270F),
                        maxLines = 1,
                    )
                }
                if (tab == AppTab.EVENTS && eventsBadge > 0) {
                    NotificationBadge(
                        count = eventsBadge,
                        color = BadgeRed,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 4.dp, end = 6.dp),
                    )
                }
            }
        }
    }
}
