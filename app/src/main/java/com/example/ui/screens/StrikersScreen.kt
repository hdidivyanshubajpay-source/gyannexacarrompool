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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.GameStrings
import com.example.model.AppLanguage
import com.example.model.PlayerStats
import com.example.model.StrikerCatalog
import com.example.ui.components.BrassPrimaryButton
import com.example.ui.components.CoinBadge
import com.example.ui.components.StrikerPreview
import com.example.ui.theme.BrassBright
import com.example.ui.theme.BrassGold
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.IvoryCream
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
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                androidx.compose.ui.graphics.Brush.radialGradient(
                    colors = listOf(
                        com.example.ui.theme.LobbyCrimsonCenter,
                        com.example.ui.theme.LobbyCrimsonMid,
                        com.example.ui.theme.LobbyCrimsonEdge,
                    ),
                    radius = 1280f,
                )
            ),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.strikersTitle,
                            style = MaterialTheme.typography.headlineMedium,
                            color = BrassBright,
                        )
                        Text(
                            text = strings.strikersSub,
                            style = MaterialTheme.typography.bodyMedium,
                            color = ParchmentMuted,
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    CoinBadge(coins = stats.coins)
                }
            }

            items(StrikerCatalog.all, key = { it.id }) { skin ->
                val isUnlocked = stats.unlockedStrikerIds.contains(skin.id)
                val isEquipped = stats.selectedStrikerId == skin.id
                val canAfford = stats.coins >= skin.price

                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = if (isEquipped) WalnutCardElevated else WalnutCard.copy(alpha = 0.94f),
                    border = BorderStroke(
                        width = if (isEquipped) 2.dp else 1.dp,
                        color = if (isEquipped) BrassBright else BrassGold.copy(alpha = 0.25f),
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        StrikerPreview(skin = skin, size = 68.dp)
                        Spacer(Modifier.width(14.dp))
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = if (stats.language == AppLanguage.HINDI) skin.nameHi else skin.nameEn,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = IvoryCream,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            StatBar(
                                label = strings.powerStat,
                                value = (0.55f + skin.powerBonus * 3.0f).coerceIn(0f, 1f),
                                tint = BrassGold,
                            )
                            StatBar(
                                label = strings.aimStat,
                                value = (0.45f + skin.aimBonus * 1.5f).coerceIn(0f, 1f),
                                tint = EmeraldBright,
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        when {
                            isEquipped -> {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = EmeraldBright.copy(alpha = 0.18f),
                                    border = BorderStroke(1.dp, EmeraldBright.copy(alpha = 0.6f)),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.CheckCircle,
                                            contentDescription = null,
                                            tint = EmeraldBright,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = strings.equipped,
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = EmeraldBright,
                                        )
                                    }
                                }
                            }
                            isUnlocked -> {
                                OutlinedButton(
                                    onClick = { onUnlockOrEquip(skin.id) },
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, BrassGold),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = BrassBright),
                                    modifier = Modifier.testTag("equip_striker_${skin.id}"),
                                ) {
                                    Text(strings.equip, style = MaterialTheme.typography.labelLarge)
                                }
                            }
                            else -> {
                                BrassPrimaryButton(
                                    text = skin.price.toString(),
                                    icon = if (canAfford) Icons.Filled.MonetizationOn else Icons.Filled.Lock,
                                    enabled = canAfford,
                                    onClick = { onUnlockOrEquip(skin.id) },
                                    modifier = Modifier.testTag("buy_striker_${skin.id}"),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatBar(label: String, value: Float, tint: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = ParchmentMuted,
            modifier = Modifier.width(44.dp),
            maxLines = 1,
        )
        LinearProgressIndicator(
            progress = { value },
            modifier = Modifier
                .weight(1f)
                .height(6.dp)
                .clip(RoundedCornerShape(50))
                .background(Color.Black.copy(alpha = 0.35f)),
            color = tint,
            trackColor = Color.Transparent,
        )
    }
}
