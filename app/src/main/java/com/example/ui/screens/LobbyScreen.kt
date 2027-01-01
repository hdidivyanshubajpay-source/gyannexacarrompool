package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.GameStrings
import com.example.model.CarromPassCatalog
import com.example.model.CarromPassState
import com.example.model.LobbyOverlay
import com.example.model.PlayerStats
import com.example.model.RuleStyle
import com.example.ui.components.ChestSlotCard
import com.example.ui.components.GyanNexaLogoBadge
import com.example.ui.components.ModeBannerButton
import com.example.ui.components.NotificationBadge
import com.example.ui.components.QuickWoodActionBtn
import com.example.ui.theme.BadgeRed
import com.example.ui.theme.BrassBright
import com.example.ui.theme.EspressoBg
import com.example.ui.theme.IvoryCream
import com.example.ui.theme.LobbyCrimsonCenter
import com.example.ui.theme.LobbyCrimsonEdge
import com.example.ui.theme.LobbyCrimsonMid
import com.example.ui.theme.PlusGreen
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Exact reference Carrom Disc Pool style Home Lobby branded as GyanNexa Carrom Pool.
 * Features the 3 iconic modes (Play Disc Pool, Play Carrom, Play Freestyle), Free Rewards,
 * Lucky Shot, Leaderboards, Gift Box, Spin Wheel, and 4 interactive Chest Slots.
 */
@Composable
fun LobbyScreen(
    stats: PlayerStats,
    strings: GameStrings,
    onlineCount: Int,
    passState: CarromPassState = CarromPassState(),
    onOpenCustomRooms: () -> Unit,
    onSelectModeForArena: (RuleStyle) -> Unit,
    onOpenOverlay: (LobbyOverlay) -> Unit,
    onOpenChest: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(LobbyCrimsonCenter, LobbyCrimsonMid, LobbyCrimsonEdge),
                    center = Offset(540f, 920f),
                    radius = 1280f,
                )
            ),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // 1. 3-Button Wooden Quick Strip: Free Rewards | Lucky Shot | Leaderboards
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                QuickWoodActionBtn(
                    title = strings.freeRewards,
                    subtitle = strings.collectNow,
                    icon = Icons.Filled.MonetizationOn,
                    iconTint = Color(0xFF5A2A0A),
                    badgeCount = stats.freeRewardsCount,
                    onClick = { onOpenOverlay(LobbyOverlay.FREE_REWARDS) },
                    modifier = Modifier.weight(1f),
                    tag = "quick_free_rewards",
                )
                QuickWoodActionBtn(
                    title = strings.luckyShot,
                    subtitle = null,
                    icon = Icons.Filled.TrackChanges,
                    iconTint = Color(0xFF7A220C),
                    onClick = { onOpenOverlay(LobbyOverlay.LUCKY_SHOT) },
                    modifier = Modifier.weight(1f),
                    tag = "quick_lucky_shot",
                )
                QuickWoodActionBtn(
                    title = strings.leaderboards,
                    subtitle = strings.endsIn,
                    icon = Icons.Filled.BarChart,
                    iconTint = Color(0xFF472009),
                    onClick = { onOpenOverlay(LobbyOverlay.LEADERBOARD) },
                    modifier = Modifier.weight(1f),
                    tag = "quick_leaderboards",
                )
            }

            Spacer(Modifier.height(6.dp))

            // Slim live server status + Custom Room shortcut
            androidx.compose.material3.Surface(
                shape = RoundedCornerShape(50),
                color = Color(0xFF2B0E09).copy(alpha = 0.85f),
                border = androidx.compose.foundation.BorderStroke(1.dp, PlusGreen.copy(alpha = 0.7f)),
                onClick = onOpenCustomRooms,
                modifier = Modifier
                    .height(48.dp)
                    .padding(vertical = 7.dp)
                    .testTag("lobby_online_server_pill"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(PlusGreen),
                    )
                    Text(
                        text = "$onlineCount / 500 Online • Custom Room",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = IvoryCream,
                    )
                }
            }

            // Prominent Royal-Blue & Gold GyanNexa Carrom Pass Banner
            androidx.compose.material3.Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color.Transparent,
                border = androidx.compose.foundation.BorderStroke(1.8.dp, BrassBright),
                onClick = { onOpenOverlay(LobbyOverlay.CARROM_PASS) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 2.dp)
                    .height(50.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(Color(0xFF0E2A5C), Color(0xFF1D4ED8), Color(0xFF0E2A5C))
                        )
                    )
                    .testTag("lobby_carrom_pass_banner"),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.WorkspacePremium,
                            contentDescription = "GyanNexa Carrom Pass",
                            tint = BrassBright,
                            modifier = Modifier.size(26.dp),
                        )
                        androidx.compose.foundation.layout.Spacer(Modifier.size(8.dp))
                        Column {
                            Text(
                                text = "GyanNexa Carrom Pass",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Black,
                                color = BrassBright,
                            )
                            Text(
                                text = "Tier ${passState.currentTier}/${CarromPassCatalog.tiers.size} • Free & Premium Rewards",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFDBEAFE),
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (passState.unclaimedCount > 0) {
                            NotificationBadge(count = passState.unclaimedCount, color = BadgeRed)
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(if (passState.isPremiumUnlocked) Color(0xFF15803D) else BrassBright)
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                        ) {
                            Text(
                                text = if (passState.isPremiumUnlocked) "ACTIVE" else "500 💎",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black,
                                color = if (passState.isPremiumUnlocked) IvoryCream else EspressoBg,
                            )
                        }
                    }
                }
            }

            // 2. Center GyanNexa Carrom Pool Logo flanked by Gift Box & SPIN Wheel
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
            ) {
                // Left floating Gift Box icon
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(start = 6.dp, top = 8.dp)
                        .size(56.dp)
                        .clickable { onOpenOverlay(LobbyOverlay.GIFT_REWARD) }
                        .testTag("floating_gift_button"),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Brush.verticalGradient(listOf(Color(0xFF28B5C9), Color(0xFF0E6E80))))
                            .border(2.dp, BrassBright, RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CardGiftcard,
                            contentDescription = "Gift Reward",
                            tint = BrassBright,
                            modifier = Modifier.size(28.dp),
                        )
                    }
                    if (stats.giftAvailable) {
                        NotificationBadge(
                            count = 1,
                            color = PlusGreen,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .offset(x = 2.dp, y = (-2).dp),
                        )
                    }
                }

                // Center logo emblem
                GyanNexaLogoBadge(
                    modifier = Modifier.align(Alignment.Center),
                )

                // Right floating SPIN Wheel icon
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(end = 6.dp, top = 4.dp)
                        .size(62.dp)
                        .clickable { onOpenOverlay(LobbyOverlay.SPIN_WHEEL) }
                        .testTag("floating_spin_button"),
                    contentAlignment = Alignment.Center,
                ) {
                    MiniSpinWheelIcon()
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .offset(y = (-2).dp)
                            .clip(RoundedCornerShape(50))
                            .background(BadgeRed)
                            .border(1.dp, BrassBright, RoundedCornerShape(50))
                            .padding(horizontal = 8.dp, vertical = 1.dp),
                    ) {
                        Text(
                            text = "SPIN",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Black,
                            color = IvoryCream,
                        )
                    }
                }
            }

            Spacer(Modifier.height(2.dp))

            // 3. The THREE iconic mode banners (exact order & colors from screenshot!)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                ModeBannerButton(
                    title = strings.playDiscPool,
                    ruleStyle = RuleStyle.DISC_POOL,
                    onClick = { onSelectModeForArena(RuleStyle.DISC_POOL) },
                    tag = "banner_disc_pool",
                )
                ModeBannerButton(
                    title = strings.playCarrom,
                    ruleStyle = RuleStyle.CARROM,
                    onClick = { onSelectModeForArena(RuleStyle.CARROM) },
                    tag = "banner_carrom",
                )
                ModeBannerButton(
                    title = strings.playFreestyle,
                    ruleStyle = RuleStyle.FREESTYLE,
                    onClick = { onSelectModeForArena(RuleStyle.FREESTYLE) },
                    tag = "banner_freestyle",
                )
            }

            Spacer(Modifier.height(22.dp))

            // 4. 4 Chest Slots row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                stats.chests.forEach { slot ->
                    ChestSlotCard(
                        slot = slot,
                        emptyLabel = strings.chestSlot,
                        onClick = { onOpenChest(slot.index) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
        }
    }
}

@Composable
private fun MiniSpinWheelIcon() {
    Canvas(modifier = Modifier.size(50.dp)) {
        val r = size.minDimension * 0.44f
        val c = Offset(size.width / 2f, size.height / 2f - 4f)
        val slices = listOf(Color.White, Color(0xFF6D28D9), Color.White, Color(0xFF4F46E5), Color.White, Color(0xFF7C3AED), Color.White, Color(0xFF4338CA))
        slices.forEachIndexed { idx, col ->
            drawArc(
                color = col,
                startAngle = idx * 45f,
                sweepAngle = 45f,
                useCenter = true,
                topLeft = Offset(c.x - r, c.y - r),
                size = androidx.compose.ui.geometry.Size(r * 2f, r * 2f),
            )
        }
        drawCircle(BrassBright, r, c, style = Stroke(4f))
        drawCircle(EspressoBg, r * 0.22f, c)
        drawCircle(BrassBright, r * 0.14f, c)
    }
}
