package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Stars
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.GameStrings
import com.example.model.AppLanguage
import com.example.model.PlayerStats
import com.example.ui.theme.BrassBright
import com.example.ui.theme.BrassGold
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EspressoBg
import com.example.ui.theme.IvoryCream
import com.example.ui.theme.ParchmentMuted
import com.example.ui.theme.RubyQueen
import com.example.ui.theme.WalnutCard
import com.example.ui.theme.WalnutCardElevated

@Composable
fun SettingsStatsScreen(
    stats: PlayerStats,
    strings: GameStrings,
    onToggleSound: (Boolean) -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onToggleAimGuide: (Boolean) -> Unit,
    onSetLanguage: (AppLanguage) -> Unit,
    onOpenRules: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val winRate = if (stats.matchesPlayed > 0) {
        "${(stats.matchesWon * 100 / stats.matchesPlayed)}%"
    } else "—"

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Text(
                    text = strings.statsTitle,
                    style = MaterialTheme.typography.headlineMedium,
                    color = BrassBright,
                )
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StatTile(strings.matchesPlayed, stats.matchesPlayed.toString(), Icons.Filled.SportsEsports, BrassGold, Modifier.weight(1f))
                        StatTile(strings.matchesWon, stats.matchesWon.toString(), Icons.Filled.EmojiEvents, EmeraldBright, Modifier.weight(1f))
                        StatTile(strings.winRate, winRate, Icons.Filled.Timeline, BrassBright, Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StatTile(strings.coinsPocketed, stats.totalPocketed.toString(), Icons.Filled.Stars, IvoryCream, Modifier.weight(1f))
                        StatTile(strings.queensWon, stats.queensCaptured.toString(), Icons.Filled.AutoAwesome, RubyQueen, Modifier.weight(1f))
                        StatTile(strings.bestStreak, stats.bestStreak.toString(), Icons.Filled.LocalFireDepartment, BrassGold, Modifier.weight(1f))
                    }
                }
            }

            item {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = strings.settingsTitle,
                    style = MaterialTheme.typography.titleLarge,
                    color = BrassBright,
                )
            }

            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = WalnutCard.copy(alpha = 0.94f),
                    border = BorderStroke(1.dp, BrassGold.copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                        SettingSwitchRow(
                            icon = Icons.AutoMirrored.Filled.VolumeUp,
                            title = strings.soundLabel,
                            checked = stats.soundEnabled,
                            onCheckedChange = onToggleSound,
                            tag = "switch_sound",
                        )
                        SettingSwitchRow(
                            icon = Icons.Filled.Vibration,
                            title = strings.hapticsLabel,
                            checked = stats.hapticsEnabled,
                            onCheckedChange = onToggleHaptics,
                            tag = "switch_haptics",
                        )
                        SettingSwitchRow(
                            icon = Icons.Filled.TrackChanges,
                            title = strings.aimGuideLabel,
                            checked = stats.aimGuideEnabled,
                            onCheckedChange = onToggleAimGuide,
                            tag = "switch_aim_guide",
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Language, contentDescription = null, tint = BrassGold, modifier = Modifier.size(22.dp))
                                Spacer(Modifier.width(12.dp))
                                Text(strings.languageLabel, style = MaterialTheme.typography.bodyLarge, color = IvoryCream)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                FilterChip(
                                    selected = stats.language == AppLanguage.HINDI,
                                    onClick = { onSetLanguage(AppLanguage.HINDI) },
                                    label = { Text("हिंदी") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = BrassGold,
                                        selectedLabelColor = EspressoBg,
                                        containerColor = WalnutCardElevated,
                                        labelColor = ParchmentMuted,
                                    ),
                                )
                                FilterChip(
                                    selected = stats.language == AppLanguage.ENGLISH,
                                    onClick = { onSetLanguage(AppLanguage.ENGLISH) },
                                    label = { Text("EN") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = BrassGold,
                                        selectedLabelColor = EspressoBg,
                                        containerColor = WalnutCardElevated,
                                        labelColor = ParchmentMuted,
                                    ),
                                )
                            }
                        }
                    }
                }
            }

            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = WalnutCard.copy(alpha = 0.94f),
                    border = BorderStroke(1.dp, BrassGold.copy(alpha = 0.35f)),
                    onClick = onOpenRules,
                    modifier = Modifier.fillMaxWidth().testTag("settings_rules_card"),
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Filled.MenuBook, contentDescription = null, tint = BrassBright, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = strings.rulesTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = IvoryCream,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatTile(
    label: String,
    value: String,
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = WalnutCard.copy(alpha = 0.95f),
        border = BorderStroke(1.dp, BrassGold.copy(alpha = 0.25f)),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = IvoryCream,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = ParchmentMuted,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun SettingSwitchRow(
    icon: ImageVector,
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    tag: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f),
        ) {
            Icon(icon, contentDescription = null, tint = BrassGold, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(12.dp))
            Text(title, style = MaterialTheme.typography.bodyLarge, color = IvoryCream)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(tag),
            colors = SwitchDefaults.colors(
                checkedThumbColor = EspressoBg,
                checkedTrackColor = BrassGold,
                uncheckedThumbColor = ParchmentMuted,
                uncheckedTrackColor = WalnutCardElevated,
            ),
        )
    }
}
