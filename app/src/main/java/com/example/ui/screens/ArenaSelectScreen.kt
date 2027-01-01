package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.GameStrings
import com.example.model.ArenaCatalog
import com.example.model.ArenaTable
import com.example.model.BoardTheme
import com.example.model.BotDifficulty
import com.example.model.PlayerStats
import com.example.model.RuleStyle
import com.example.ui.theme.BrassBright
import com.example.ui.theme.BrassGold
import com.example.ui.theme.CarromGreenDark
import com.example.ui.theme.CarromGreenLight
import com.example.ui.theme.DiscBlueDark
import com.example.ui.theme.DiscBlueLight
import com.example.ui.theme.EspressoBg
import com.example.ui.theme.FreestyleAmberDark
import com.example.ui.theme.FreestyleAmberLight
import com.example.ui.theme.IvoryCream
import com.example.ui.theme.LobbyCrimsonCenter
import com.example.ui.theme.LobbyCrimsonEdge
import com.example.ui.theme.LobbyCrimsonMid
import com.example.ui.theme.ParchmentMuted
import com.example.ui.theme.PlusGreen
import com.example.ui.theme.WalnutCard

private enum class ArenaTierFilter(val label: String) {
    ALL("All (11)"),
    STARTER("400 – 5K"),
    PRO("10K – 100K"),
    HIGH_ROLLER("250K – 1M"),
}

/**
 * Smooth 11-Arena Table Picker (400 → 1M) with tier filters, quick-join best table button,
 * live themed miniature board previews, and animated entry flow.
 */
@Composable
fun ArenaSelectScreen(
    ruleStyle: RuleStyle,
    stats: PlayerStats,
    strings: GameStrings,
    preferOnlineMode: Boolean,
    onlineCount: Int,
    onToggleOnlineMode: (Boolean) -> Unit,
    onSelectArena: (ArenaTable) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler { onBack() }

    var activeFilter by remember { mutableStateOf(ArenaTierFilter.ALL) }
    val filteredArenas = remember(activeFilter) {
        when (activeFilter) {
            ArenaTierFilter.ALL -> ArenaCatalog.all
            ArenaTierFilter.STARTER -> ArenaCatalog.all.filter { it.entryFee <= 5_000 }
            ArenaTierFilter.PRO -> ArenaCatalog.all.filter { it.entryFee in 10_000..100_000 }
            ArenaTierFilter.HIGH_ROLLER -> ArenaCatalog.all.filter { it.entryFee >= 250_000 }
        }
    }
    val bestAffordable = remember(stats.coins) {
        ArenaCatalog.all.lastOrNull { stats.coins >= it.entryFee } ?: ArenaCatalog.all.first()
    }

    val (modeAccentTop, modeAccentBottom) = when (ruleStyle) {
        RuleStyle.DISC_POOL -> DiscBlueLight to DiscBlueDark
        RuleStyle.CARROM -> CarromGreenLight to CarromGreenDark
        RuleStyle.FREESTYLE -> FreestyleAmberLight to FreestyleAmberDark
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(LobbyCrimsonCenter, LobbyCrimsonMid, LobbyCrimsonEdge),
                    radius = 1280f,
                )
            ),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 580.dp),
        ) {
            // Mode header bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.horizontalGradient(listOf(modeAccentBottom, modeAccentTop, modeAccentBottom)))
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("arena_back_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = IvoryCream,
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.ruleName(ruleStyle).uppercase(),
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Black,
                        color = IvoryCream,
                    )
                    Text(
                        text = "Smooth Entry • 2× Double Win • 25% Loss Cushion",
                        fontSize = 11.sp,
                        color = IvoryCream.copy(alpha = 0.9f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = EspressoBg.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, BrassBright),
                ) {
                    Text(
                        text = "2× WIN",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        color = BrassBright,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
                Spacer(Modifier.width(8.dp))
            }

            // Online (Real Player) vs Offline (Bot) switcher
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (preferOnlineMode) PlusGreen else WalnutCard,
                    border = BorderStroke(1.5.dp, if (preferOnlineMode) IvoryCream else PlusGreen.copy(alpha = 0.5f)),
                    onClick = { onToggleOnlineMode(true) },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("arena_mode_online_toggle"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "LIVE Online • $onlineCount/500",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Black,
                            color = if (preferOnlineMode) EspressoBg else PlusGreen,
                            maxLines = 1,
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (!preferOnlineMode) BrassBright else WalnutCard,
                    border = BorderStroke(1.5.dp, if (!preferOnlineMode) IvoryCream else BrassGold.copy(alpha = 0.45f)),
                    onClick = { onToggleOnlineMode(false) },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("arena_mode_offline_toggle"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "Offline vs Bot",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Black,
                            color = if (!preferOnlineMode) EspressoBg else IvoryCream,
                            maxLines = 1,
                        )
                    }
                }
            }

            // Smooth 1-tap Best Table Quick Play banner
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Brush.horizontalGradient(listOf(Color(0xFF4A2511), Color(0xFF2B1208))))
                    .border(1.5.dp, BrassGold.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
                    .clickable { onSelectArena(bestAffordable) }
                    .padding(horizontal = 14.dp, vertical = 10.dp)
                    .testTag("quick_best_arena_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Filled.Bolt, contentDescription = null, tint = BrassBright, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "Best Table for You: ${bestAffordable.name}",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = IvoryCream,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "Entry ${bestAffordable.entryLabel} → Win ${ArenaCatalog.formatCompact(bestAffordable.winReward)}",
                            fontSize = 11.sp,
                            color = PlusGreen,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = BrassBright,
                ) {
                    Text(
                        text = "PLAY",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        color = EspressoBg,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
            }

            // Smooth horizontal tier filter chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ArenaTierFilter.entries.forEach { filter ->
                    val selected = activeFilter == filter
                    FilterChip(
                        selected = selected,
                        onClick = { activeFilter = filter },
                        label = {
                            Text(
                                text = filter.label,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = BrassGold,
                            selectedLabelColor = EspressoBg,
                            containerColor = WalnutCard,
                            labelColor = ParchmentMuted,
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = BrassGold.copy(alpha = 0.35f),
                        ),
                    )
                }
            }

            // Scrollable list of Coin Arenas
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(filteredArenas, key = { it.id }) { arena ->
                    val canAfford = stats.coins >= arena.entryFee
                    val isRecommended = arena.id == bestAffordable.id
                    ArenaTableCard(
                        arena = arena,
                        canAfford = canAfford,
                        isRecommended = isRecommended,
                        onClick = { onSelectArena(arena) },
                    )
                }
            }
        }
    }
}

@Composable
private fun ArenaTableCard(
    arena: ArenaTable,
    canAfford: Boolean,
    isRecommended: Boolean,
    onClick: () -> Unit,
) {
    val badgeColor = Color(arena.badgeColorHex)
    val scale by animateFloatAsState(
        targetValue = if (isRecommended) 1.015f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "arena_scale",
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            isRecommended -> BrassBright
            canAfford -> BrassGold.copy(alpha = 0.65f)
            else -> badgeColor.copy(alpha = 0.28f)
        },
        label = "arena_border",
    )
    val stars = when (arena.difficulty) {
        BotDifficulty.EASY -> 1
        BotDifficulty.MEDIUM -> 2
        BotDifficulty.HARD -> 3
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .scale(scale)
            .alpha(if (canAfford) 1f else 0.78f)
            .shadow(if (isRecommended) 10.dp else 5.dp, RoundedCornerShape(18.dp))
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.horizontalGradient(
                    colors = listOf(
                        Color(arena.theme.frameDarkHex),
                        WalnutCard,
                        Color(arena.theme.frameMidHex).copy(alpha = 0.85f),
                    )
                )
            )
            .border(width = if (isRecommended) 2.5.dp else 1.5.dp, color = borderColor, shape = RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(12.dp)
            .testTag("arena_card_${arena.id}"),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MiniThemedBoardPreview(theme = arena.theme)

            Spacer(Modifier.width(12.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = arena.name,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = IvoryCream,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (isRecommended) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = PlusGreen.copy(alpha = 0.25f),
                            border = BorderStroke(1.dp, PlusGreen),
                        ) {
                            Text(
                                text = "BEST",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Black,
                                color = PlusGreen,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                            )
                        }
                    }
                }

                Text(
                    text = arena.subtitle,
                    fontSize = 11.sp,
                    color = ParchmentMuted,
                    maxLines = 1,
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    repeat(3) { i ->
                        Icon(
                            imageVector = Icons.Filled.Star,
                            contentDescription = null,
                            tint = if (i < stars) BrassBright else Color.White.copy(alpha = 0.18f),
                            modifier = Modifier.size(13.dp),
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Win: ${ArenaCatalog.formatSpaced(arena.winReward)}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = PlusGreen,
                    )
                }
            }

            Spacer(Modifier.width(8.dp))

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (canAfford) Brush.verticalGradient(listOf(BrassBright, Color(0xFFC98A16)))
                            else Brush.verticalGradient(listOf(Color(0xFF4B3730), Color(0xFF2D1D18)))
                        )
                        .border(1.dp, if (canAfford) IvoryCream.copy(alpha = 0.7f) else Color.White.copy(alpha = 0.2f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (canAfford) Icons.Filled.MonetizationOn else Icons.Filled.Lock,
                            contentDescription = null,
                            tint = if (canAfford) EspressoBg else ParchmentMuted,
                            modifier = Modifier.size(15.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = arena.entryLabel,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Black,
                            color = if (canAfford) EspressoBg else ParchmentMuted,
                        )
                    }
                }
                if (canAfford) {
                    Spacer(Modifier.height(3.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = BrassBright, modifier = Modifier.size(12.dp))
                        Text("ENTER", fontSize = 9.sp, fontWeight = FontWeight.ExtraBold, color = BrassBright)
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniThemedBoardPreview(theme: BoardTheme) {
    Canvas(modifier = Modifier.size(66.dp)) {
        val s = size.minDimension
        drawRoundRect(
            brush = Brush.linearGradient(listOf(Color(theme.frameHighlightHex), Color(theme.frameDarkHex))),
            size = Size(s, s),
            cornerRadius = CornerRadius(12f, 12f),
        )
        val pad = s * 0.11f
        val inner = s - pad * 2f
        drawRoundRect(
            brush = Brush.radialGradient(
                listOf(Color(theme.surfaceLightHex), Color(theme.surfaceMidHex), Color(theme.surfaceGrainHex)),
                center = Offset(s * 0.5f, s * 0.5f),
                radius = inner * 0.72f,
            ),
            topLeft = Offset(pad, pad),
            size = Size(inner, inner),
            cornerRadius = CornerRadius(6f, 6f),
        )
        listOf(
            Offset(pad + 5f, pad + 5f),
            Offset(s - pad - 5f, pad + 5f),
            Offset(pad + 5f, s - pad - 5f),
            Offset(s - pad - 5f, s - pad - 5f),
        ).forEach { p ->
            drawCircle(Color(theme.pocketCollarHex), 6.5f, p)
            drawCircle(Color.Black, 4.5f, p)
        }
        val c = Offset(s * 0.5f, s * 0.5f)
        drawCircle(Color(theme.inkHex).copy(alpha = 0.7f), inner * 0.23f, c, style = Stroke(2f))
        drawCircle(Color(theme.accentHex), inner * 0.12f, c)
    }
}
