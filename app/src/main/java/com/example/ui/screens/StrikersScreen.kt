package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.GameStrings
import com.example.model.AppLanguage
import com.example.model.PlayerStats
import com.example.model.StrikerCatalog
import com.example.model.StrikerSkin
import com.example.model.StrikerTier
import com.example.ui.components.BrassPrimaryButton
import com.example.ui.components.CoinBadge
import com.example.ui.components.StrikerPreview
import com.example.ui.theme.BrassBright
import com.example.ui.theme.BrassGold
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EspressoBg
import com.example.ui.theme.GemBlue
import com.example.ui.theme.IvoryCream
import com.example.ui.theme.LobbyCrimsonCenter
import com.example.ui.theme.LobbyCrimsonEdge
import com.example.ui.theme.LobbyCrimsonMid
import com.example.ui.theme.ParchmentMuted
import com.example.ui.theme.WalnutCard
import com.example.ui.theme.WalnutCardElevated

@Composable
fun StrikersScreen(
    stats: PlayerStats,
    strings: GameStrings,
    onUnlockOrEquip: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedFilter by remember { mutableStateOf<StrikerTier?>(null) }
    val filteredStrikers = remember(selectedFilter) {
        if (selectedFilter == null) StrikerCatalog.all
        else StrikerCatalog.all.filter { it.tier == selectedFilter }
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
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Header + Live Coin & Diamond Counters
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.strikersTitle,
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Black),
                            color = BrassBright,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${StrikerCatalog.all.size} Strikers • ${stats.unlockedStrikerIds.size} Unlocked",
                            style = MaterialTheme.typography.bodySmall,
                            color = ParchmentMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        DiamondCountPill(diamonds = stats.gems)
                        CoinBadge(coins = stats.coins)
                    }
                }
            }

            // Tier Filter Chips
            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(vertical = 2.dp),
                ) {
                    item {
                        TierFilterChip(
                            label = "All (${StrikerCatalog.all.size})",
                            selected = selectedFilter == null,
                            accent = BrassBright,
                            onClick = { selectedFilter = null },
                        )
                    }
                    items(StrikerTier.entries) { tier ->
                        val count = StrikerCatalog.all.count { it.tier == tier }
                        TierFilterChip(
                            label = "${tier.label} ($count)",
                            selected = selectedFilter == tier,
                            accent = Color(tier.badgeHex),
                            onClick = { selectedFilter = if (selectedFilter == tier) null else tier },
                        )
                    }
                }
            }

            // Striker Cards (Inferno Striker always strictly #1 at the top when visible)
            items(filteredStrikers, key = { it.id }) { skin ->
                val isUnlocked = stats.unlockedStrikerIds.contains(skin.id)
                val isEquipped = stats.selectedStrikerId == skin.id
                if (skin.id == "inferno_max") {
                    InfernoHeroCard(
                        skin = skin,
                        language = stats.language,
                        strings = strings,
                        isUnlocked = isUnlocked,
                        isEquipped = isEquipped,
                        canAfford = stats.coins >= skin.price,
                        onAction = { onUnlockOrEquip(skin.id) },
                    )
                } else {
                    StrikerCard(
                        skin = skin,
                        language = stats.language,
                        strings = strings,
                        isUnlocked = isUnlocked,
                        isEquipped = isEquipped,
                        coins = stats.coins,
                        diamonds = stats.gems,
                        onAction = { onUnlockOrEquip(skin.id) },
                    )
                }
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun TierFilterChip(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = {
            Text(
                text = label,
                fontSize = 11.sp,
                fontWeight = if (selected) FontWeight.Black else FontWeight.SemiBold,
                maxLines = 1,
            )
        },
        shape = RoundedCornerShape(50),
        colors = FilterChipDefaults.filterChipColors(
            containerColor = WalnutCard.copy(alpha = 0.85f),
            labelColor = IvoryCream.copy(alpha = 0.86f),
            selectedContainerColor = accent.copy(alpha = 0.28f),
            selectedLabelColor = IvoryCream,
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = BrassGold.copy(alpha = 0.28f),
            selectedBorderColor = accent,
            borderWidth = 1.dp,
            selectedBorderWidth = 1.5.dp,
        ),
        modifier = Modifier.heightIn(min = 48.dp),
    )
}

@Composable
private fun DiamondCountPill(diamonds: Int) {
    Surface(
        shape = RoundedCornerShape(50),
        color = WalnutCard.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, GemBlue.copy(alpha = 0.6f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Filled.Diamond,
                contentDescription = "Diamonds",
                tint = GemBlue,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = diamonds.toString(),
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = IvoryCream,
            )
        }
    }
}

@Composable
private fun InfernoHeroCard(
    skin: StrikerSkin,
    language: AppLanguage,
    strings: GameStrings,
    isUnlocked: Boolean,
    isEquipped: Boolean,
    canAfford: Boolean,
    onAction: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = Color.Transparent,
        border = BorderStroke(2.2.dp, Color(0xFFFF6D00)),
        modifier = Modifier
            .fillMaxWidth()
            .background(
                brush = Brush.horizontalGradient(
                    colors = listOf(Color(0xFF4A0E06), Color(0xFF2B0B06), Color(0xFF3E1306))
                ),
                shape = RoundedCornerShape(22.dp),
            ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color(0xFFFF3D00),
                ) {
                    Text(
                        text = "#1 ULTIMATE • MAX STATS",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        color = Color(0xFFFFEA00),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                    )
                }
                Text(
                    text = "+${skin.timeBonusSeconds}s Timer",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFFFCA28),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                StrikerPreview(skin = skin, size = 78.dp)
                Spacer(Modifier.width(12.dp))
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Text(
                        text = if (language == AppLanguage.HINDI) skin.nameHi else skin.nameEn,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black),
                        color = Color(0xFFFFEA00),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    RatingStatBar(label = strings.powerStat, rating = skin.forceRating, tint = Color(0xFFFF5722))
                    RatingStatBar(label = strings.aimStat, rating = skin.aimRating, tint = Color(0xFFFFCA28))
                    RatingStatBar(label = strings.timeStat, rating = skin.timeRating, tint = Color(0xFFFB923C))
                }
            }
            StrikerActionRow(
                skin = skin,
                strings = strings,
                isUnlocked = isUnlocked,
                isEquipped = isEquipped,
                canAffordCoins = canAfford,
                canAffordDiamonds = true,
                onAction = onAction,
                fullWidth = true,
            )
        }
    }
}

@Composable
private fun StrikerCard(
    skin: StrikerSkin,
    language: AppLanguage,
    strings: GameStrings,
    isUnlocked: Boolean,
    isEquipped: Boolean,
    coins: Int,
    diamonds: Int,
    onAction: () -> Unit,
) {
    val tierColor = Color(skin.tier.badgeHex)
    val borderColor = if (isEquipped) BrassBright else Color(skin.tier.borderHex).copy(alpha = 0.45f)
    val canAffordCoins = coins >= skin.price
    val canAffordDiamonds = diamonds >= skin.diamondPrice

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (isEquipped) WalnutCardElevated else WalnutCard.copy(alpha = 0.94f),
        border = BorderStroke(if (isEquipped) 2.dp else 1.2.dp, borderColor),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                StrikerPreview(skin = skin, size = 66.dp)
                Spacer(Modifier.width(12.dp))
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = if (language == AppLanguage.HINDI) skin.nameHi else skin.nameEn,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = IvoryCream,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = tierColor.copy(alpha = 0.24f),
                            border = BorderStroke(1.dp, tierColor.copy(alpha = 0.8f)),
                        ) {
                            Text(
                                text = skin.tier.label,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Black,
                                color = tierColor,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                        if (skin.unlockPassTier != null) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = Color(0xFF1D4ED8).copy(alpha = 0.35f),
                                border = BorderStroke(1.dp, BrassBright.copy(alpha = 0.7f)),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.WorkspacePremium,
                                        contentDescription = null,
                                        tint = BrassBright,
                                        modifier = Modifier.size(10.dp),
                                    )
                                    Spacer(Modifier.width(2.dp))
                                    Text(
                                        text = "T${skin.unlockPassTier}",
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Black,
                                        color = BrassBright,
                                    )
                                }
                            }
                        }
                    }
                    RatingStatBar(label = strings.powerStat, rating = skin.forceRating, tint = Color(0xFFF97316))
                    RatingStatBar(label = strings.aimStat, rating = skin.aimRating, tint = EmeraldBright)
                    RatingStatBar(label = strings.timeStat, rating = skin.timeRating, tint = Color(0xFF38BDF8))
                }
            }

            StrikerActionRow(
                skin = skin,
                strings = strings,
                isUnlocked = isUnlocked,
                isEquipped = isEquipped,
                canAffordCoins = canAffordCoins,
                canAffordDiamonds = canAffordDiamonds,
                onAction = onAction,
                fullWidth = true,
            )
        }
    }
}

@Composable
private fun StrikerActionRow(
    skin: StrikerSkin,
    strings: GameStrings,
    isUnlocked: Boolean,
    isEquipped: Boolean,
    canAffordCoins: Boolean,
    canAffordDiamonds: Boolean,
    onAction: () -> Unit,
    fullWidth: Boolean,
) {
    val widthMod = if (fullWidth) Modifier.fillMaxWidth() else Modifier
    when {
        isEquipped -> {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = EmeraldBright.copy(alpha = 0.18f),
                border = BorderStroke(1.2.dp, EmeraldBright.copy(alpha = 0.7f)),
                modifier = widthMod.heightIn(min = 48.dp),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = null,
                        tint = EmeraldBright,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = strings.equipped,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
                        color = EmeraldBright,
                    )
                }
            }
        }
        isUnlocked -> {
            OutlinedButton(
                onClick = onAction,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.2.dp, BrassGold),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = BrassBright),
                modifier = widthMod
                    .heightIn(min = 48.dp)
                    .testTag("equip_striker_${skin.id}"),
            ) {
                Text(strings.equip, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
            }
        }
        skin.diamondPrice > 0 -> {
            val enabled = canAffordDiamonds
            Surface(
                onClick = onAction,
                enabled = enabled,
                shape = RoundedCornerShape(14.dp),
                color = if (enabled) Color(0xFF0284C7) else Color(0xFF374151),
                border = BorderStroke(1.2.dp, if (enabled) Color(0xFF7DD3FC) else Color.White.copy(alpha = 0.18f)),
                modifier = widthMod
                    .heightIn(min = 48.dp)
                    .testTag("buy_striker_${skin.id}"),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                ) {
                    Icon(
                        imageVector = if (enabled) Icons.Filled.Diamond else Icons.Filled.Lock,
                        contentDescription = null,
                        tint = if (enabled) Color(0xFFE0F2FE) else IvoryCream.copy(alpha = 0.6f),
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "${skin.diamondPrice} 💎",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
                        color = if (enabled) IvoryCream else IvoryCream.copy(alpha = 0.65f),
                    )
                }
            }
        }
        else -> {
            BrassPrimaryButton(
                text = "%,d Coins".format(skin.price),
                icon = if (canAffordCoins) Icons.Filled.MonetizationOn else Icons.Filled.Lock,
                enabled = canAffordCoins,
                onClick = onAction,
                modifier = widthMod.testTag("buy_striker_${skin.id}"),
            )
        }
    }
}

@Composable
private fun RatingStatBar(label: String, rating: Int, tint: Color) {
    val safeRating = rating.coerceIn(1, 10)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            text = label,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            color = ParchmentMuted,
            modifier = Modifier.width(38.dp),
            maxLines = 1,
        )
        LinearProgressIndicator(
            progress = { safeRating / 10f },
            modifier = Modifier
                .weight(1f)
                .height(6.dp)
                .clip(RoundedCornerShape(50))
                .background(EspressoBg.copy(alpha = 0.6f)),
            color = tint,
            trackColor = Color.Transparent,
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = "$safeRating/10",
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = IvoryCream.copy(alpha = 0.92f),
            modifier = Modifier.width(28.dp),
            maxLines = 1,
        )
    }
}
