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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.LobbyOverlay
import com.example.model.PlayerStats
import com.example.ui.theme.BrassBright
import com.example.ui.theme.DiscBlueLight
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.FreestyleAmberLight
import com.example.ui.theme.IvoryCream
import com.example.ui.theme.LobbyCrimsonCenter
import com.example.ui.theme.LobbyCrimsonEdge
import com.example.ui.theme.LobbyCrimsonMid
import com.example.ui.theme.ParchmentMuted
import com.example.ui.theme.RubyQueen
import com.example.ui.theme.WalnutCard

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.data.PlayerMetaPrefs
import kotlinx.coroutines.delay

@Composable
fun EventsScreen(
    stats: PlayerStats,
    onOpenOverlay: (LobbyOverlay) -> Unit,
    luckyShotLastPlayedMs: Long = 0L,
    spinWheelLastPlayedMs: Long = 0L,
    modifier: Modifier = Modifier,
) {
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(luckyShotLastPlayedMs, spinWheelLastPlayedMs) {
        while (true) {
            nowMs = System.currentTimeMillis()
            delay(30_000L)
        }
    }
    val luckyRemainingMs = (PlayerMetaPrefs.COOLDOWN_24H_MS - (nowMs - luckyShotLastPlayedMs)).coerceAtLeast(0L)
    val spinRemainingMs = (PlayerMetaPrefs.COOLDOWN_24H_MS - (nowMs - spinWheelLastPlayedMs)).coerceAtLeast(0L)
    val luckyCountdown = formatEventCooldown(luckyRemainingMs)
    val spinCountdown = formatEventCooldown(spinRemainingMs)
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.radialGradient(listOf(LobbyCrimsonCenter, LobbyCrimsonMid, LobbyCrimsonEdge), radius = 1280f)),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().widthIn(max = 560.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Text("Live Events & Tournaments", fontSize = 24.sp, fontWeight = FontWeight.Black, color = BrassBright)
                Text("Season ends in 2d 22h 15m", fontSize = 13.sp, color = ParchmentMuted)
            }
            item {
                EventCard(
                    title = "Leaderboards Championship",
                    subtitle = "Climb the global coin rankings against top GyanNexa players.",
                    badge = "LIVE",
                    icon = Icons.Filled.BarChart,
                    accent = BrassBright,
                    onClick = { onOpenOverlay(LobbyOverlay.LEADERBOARD) },
                    tag = "events_leaderboard",
                )
            }
            item {
                EventCard(
                    title = "Lucky Shot Bullseye",
                    subtitle = if (luckyRemainingMs > 0L) "Next free shot in $luckyCountdown" else "Hit the golden center target to win +2 500 Coins & +10 Gems!",
                    badge = if (luckyRemainingMs > 0L) luckyCountdown else "PLAY",
                    icon = Icons.Filled.TrackChanges,
                    accent = RubyQueen,
                    onClick = { onOpenOverlay(LobbyOverlay.LUCKY_SHOT) },
                    tag = "events_lucky_shot",
                )
            }
            item {
                EventCard(
                    title = "Golden Spin Wheel",
                    subtitle = if (spinRemainingMs > 0L) "Next free spin in $spinCountdown" else "Spin for instant Coins up to 10K and Gem jackpots!",
                    badge = if (spinRemainingMs > 0L) spinCountdown else "SPIN",
                    icon = Icons.Filled.Casino,
                    accent = DiscBlueLight,
                    onClick = { onOpenOverlay(LobbyOverlay.SPIN_WHEEL) },
                    tag = "events_spin",
                )
            }
            item {
                EventCard(
                    title = "Free Daily Rewards (${stats.freeRewardsCount} left)",
                    subtitle = "Claim +500 Coins & +2 Gems per tap.",
                    badge = "FREE",
                    icon = Icons.Filled.CardGiftcard,
                    accent = EmeraldBright,
                    onClick = { onOpenOverlay(LobbyOverlay.FREE_REWARDS) },
                    tag = "events_free_rewards",
                )
            }
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = WalnutCard,
                    border = BorderStroke(1.dp, FreestyleAmberLight.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.EmojiEvents, null, tint = FreestyleAmberLight, modifier = Modifier.size(32.dp))
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text("Your Event Record", fontWeight = FontWeight.Bold, color = IvoryCream)
                            Text("Wins: ${stats.matchesWon}  •  Pocketed: ${stats.totalPocketed}  •  Best Streak: ${stats.bestStreak}", fontSize = 12.sp, color = ParchmentMuted)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EventCard(
    title: String,
    subtitle: String,
    badge: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    tag: String,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = WalnutCard,
        border = BorderStroke(1.5.dp, accent.copy(alpha = 0.7f)),
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().testTag(tag),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier.size(48.dp).clip(CircleShape).background(accent.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, null, tint = accent, modifier = Modifier.size(26.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.ExtraBold, color = IvoryCream, fontSize = 16.sp)
                Text(subtitle, fontSize = 12.sp, color = ParchmentMuted)
            }
            Spacer(Modifier.width(8.dp))
            Surface(shape = RoundedCornerShape(50), color = accent.copy(alpha = 0.22f), border = BorderStroke(1.dp, accent)) {
                Text(badge, fontSize = 10.sp, fontWeight = FontWeight.Black, color = IvoryCream, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
            }
        }
    }
}

private fun formatEventCooldown(remainingMs: Long): String {
    val totalMinutes = (remainingMs / 60_000L).coerceAtLeast(1L)
    val hours = totalMinutes / 60L
    val mins = totalMinutes % 60L
    return if (hours > 0L) "${hours}h ${mins}m" else "${mins}m"
}
