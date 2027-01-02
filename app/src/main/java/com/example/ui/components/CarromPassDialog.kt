package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.ArenaCatalog
import com.example.model.CarromPassCatalog
import com.example.model.CarromPassState
import com.example.model.CarromPassTier
import com.example.model.PassAvatarCatalog
import com.example.model.PassReward
import com.example.model.PlayerStats
import com.example.ui.theme.BrassBright
import com.example.ui.theme.BrassGold
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EspressoBg
import com.example.ui.theme.FoulRed
import com.example.ui.theme.GemBlue
import com.example.ui.theme.IvoryCream
import com.example.ui.theme.ParchmentMuted
import com.example.ui.theme.PlusGreen

@Composable
fun CarromPassDialog(
    stats: PlayerStats,
    passState: CarromPassState,
    onUnlockPremium: () -> Unit,
    onClaimFree: (Int) -> Unit,
    onClaimPremium: (Int) -> Unit,
    onAddTestXp: () -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(2.dp, BrassBright),
            color = Color(0xFF0D2140),
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .height(660.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color(0xFF1A4380), Color(0xFF0E2547), Color(0xFF180E0A))
                        )
                    ),
            ) {
                // Header
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(Color(0xFF0F2D59), Color(0xFF1D4E91), Color(0xFF0F2D59))
                            )
                        )
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.verticalGradient(listOf(Color(0xFFFDE047), Color(0xFFB45309)))
                                )
                                .border(2.dp, IvoryCream, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.WorkspacePremium,
                                contentDescription = "Carrom Pass Crown",
                                tint = EspressoBg,
                                modifier = Modifier.size(28.dp),
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "GyanNexa Carrom Pass",
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Black,
                                color = BrassBright,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "Tier ${passState.currentTier} / ${CarromPassCatalog.tiers.size} • ${passState.passXp} XP",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = IvoryCream.copy(alpha = 0.88f),
                            )
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("close_pass_button"),
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = "Close Pass", tint = IvoryCream)
                        }
                    }
                }

                // XP Progress + Diamonds + Unlock Premium CTA
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    // XP Bar
                    val xpProgress = if (passState.isMaxTier) 1f
                    else (passState.xpIntoCurrentTier.toFloat() / passState.tierSpanXp.toFloat()).coerceIn(0.05f, 1f)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (passState.isMaxTier) "MAX TIER REACHED!" else "Next Tier: ${passState.xpIntoCurrentTier}/${passState.tierSpanXp} XP",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFD6E4FF),
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Diamond, null, tint = GemBlue, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(3.dp))
                                Text("${stats.gems}", fontSize = 12.sp, fontWeight = FontWeight.Black, color = IvoryCream)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.MonetizationOn, null, tint = BrassBright, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(3.dp))
                                Text(ArenaCatalog.formatSpaced(stats.coins), fontSize = 12.sp, fontWeight = FontWeight.Black, color = BrassBright)
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(12.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Color(0xFF0A1424))
                            .padding(2.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(xpProgress)
                                .clip(RoundedCornerShape(50))
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(Color(0xFF38BDF8), Color(0xFFFDE047), Color(0xFFF59E0B))
                                    )
                                ),
                        )
                    }

                    // Premium Unlock button or ACTIVE badge + quick test XP button
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (passState.isPremiumUnlocked) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color(0xFF14532D),
                                border = BorderStroke(1.5.dp, BrassBright),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("premium_pass_active_badge"),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                    modifier = Modifier.padding(horizontal = 12.dp),
                                ) {
                                    Icon(Icons.Filled.CheckCircle, null, tint = PlusGreen, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "ACTIVE",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Black,
                                        color = BrassBright,
                                    )
                                }
                            }
                        } else {
                            Button(
                                onClick = onUnlockPremium,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = BrassBright,
                                    contentColor = EspressoBg,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("unlock_premium_pass_button"),
                            ) {
                                Icon(Icons.Filled.WorkspacePremium, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "Unlock Premium — 500 💎",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Black,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }

                        if (!passState.isMaxTier) {
                            OutlinedButton(
                                onClick = onAddTestXp,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, Color(0xFF60A5FA)),
                                contentPadding = PaddingValues(horizontal = 10.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("pass_test_xp_button"),
                            ) {
                                Text(
                                    text = "+100 XP",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFFBAE6FD),
                                )
                            }
                        }
                    }

                    // Feedback banner (unlock success / insufficient diamonds / claim confirmation)
                    if (!passState.statusMessage.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (passState.statusIsError) FoulRed.copy(alpha = 0.24f) else PlusGreen.copy(alpha = 0.20f),
                            border = BorderStroke(1.dp, if (passState.statusIsError) FoulRed else PlusGreen),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = passState.statusMessage,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = IvoryCream,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            )
                        }
                    }

                    // Track column headers
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Spacer(Modifier.width(44.dp))
                        Text(
                            text = "FREE TRACK",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            color = Color(0xFF93C5FD),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = "PREMIUM TRACK",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            color = BrassBright,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                // Scrollable Tiers 1..10
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(CarromPassCatalog.tiers, key = { it.tier }) { tier ->
                        val tierUnlocked = passState.passXp >= tier.requiredXp
                        val freeClaimed = passState.claimedFreeTiers.contains(tier.tier)
                        val premClaimed = passState.claimedPremiumTiers.contains(tier.tier)
                        PassTierRow(
                            tier = tier,
                            tierUnlocked = tierUnlocked,
                            premiumUnlocked = passState.isPremiumUnlocked,
                            freeClaimed = freeClaimed,
                            premiumClaimed = premClaimed,
                            onClaimFree = { onClaimFree(tier.tier) },
                            onClaimPremium = { onClaimPremium(tier.tier) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PassTierRow(
    tier: CarromPassTier,
    tierUnlocked: Boolean,
    premiumUnlocked: Boolean,
    freeClaimed: Boolean,
    premiumClaimed: Boolean,
    onClaimFree: () -> Unit,
    onClaimPremium: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Tier badge
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(if (tierUnlocked) Brush.verticalGradient(listOf(BrassBright, Color(0xFFB45309))) else Brush.verticalGradient(listOf(Color(0xFF1E293B), Color(0xFF0F172A))))
                .border(1.5.dp, if (tierUnlocked) IvoryCream else Color(0xFF475569), RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "${tier.tier}",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Black,
                    color = if (tierUnlocked) EspressoBg else ParchmentMuted,
                )
                Text(
                    text = "${tier.requiredXp}",
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (tierUnlocked) EspressoBg.copy(alpha = 0.8f) else ParchmentMuted.copy(alpha = 0.7f),
                )
            }
        }

        PassRewardCard(
            reward = tier.freeReward,
            isPremiumCard = false,
            isUnlocked = tierUnlocked,
            isClaimed = freeClaimed,
            onClaim = onClaimFree,
            tag = "claim_free_tier_${tier.tier}",
            modifier = Modifier.weight(1f),
        )

        PassRewardCard(
            reward = tier.premiumReward,
            isPremiumCard = true,
            isUnlocked = tierUnlocked && premiumUnlocked,
            isClaimed = premiumClaimed,
            onClaim = onClaimPremium,
            tag = "claim_premium_tier_${tier.tier}",
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun PassRewardCard(
    reward: PassReward,
    isPremiumCard: Boolean,
    isUnlocked: Boolean,
    isClaimed: Boolean,
    onClaim: () -> Unit,
    tag: String,
    modifier: Modifier = Modifier,
) {
    val bgColor = when {
        isClaimed -> Color(0xFF112A22)
        isPremiumCard && isUnlocked -> Color(0xFF3A2408)
        isPremiumCard -> Color(0xFF1E1A2E)
        isUnlocked -> Color(0xFF14345E)
        else -> Color(0xFF111C2D)
    }
    val borderColor = when {
        isClaimed -> EmeraldBright.copy(alpha = 0.65f)
        isPremiumCard && isUnlocked -> BrassBright
        isPremiumCard -> BrassGold.copy(alpha = 0.35f)
        isUnlocked -> Color(0xFF60A5FA)
        else -> Color(0xFF334155)
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = bgColor,
        border = BorderStroke(1.2.dp, borderColor),
        modifier = modifier
            .height(74.dp)
            .clickable(enabled = isUnlocked && !isClaimed, onClick = onClaim)
            .testTag(tag),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (!reward.avatarId.isNullOrBlank()) {
                        val av = PassAvatarCatalog.byId(reward.avatarId)
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(Brush.verticalGradient(listOf(av.bgTop, av.bgBottom)))
                                .border(1.dp, av.borderColor, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(av.icon, contentDescription = av.label, tint = av.tint, modifier = Modifier.size(12.dp))
                        }
                    }
                    Text(
                        text = reward.title,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        color = if (isPremiumCard) BrassBright else IvoryCream,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = reward.subtitle,
                    fontSize = 9.sp,
                    color = ParchmentMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            when {
                isClaimed -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.CheckCircle, null, tint = EmeraldBright, modifier = Modifier.size(13.dp))
                        Spacer(Modifier.width(3.dp))
                        Text("Claimed", fontSize = 10.sp, fontWeight = FontWeight.Black, color = EmeraldBright)
                    }
                }
                isUnlocked -> {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (isPremiumCard) BrassBright else PlusGreen,
                    ) {
                        Text(
                            text = "CLAIM",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Black,
                            color = EspressoBg,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp),
                        )
                    }
                }
                else -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Lock, null, tint = ParchmentMuted, modifier = Modifier.size(12.dp))
                        Spacer(Modifier.width(3.dp))
                        Text("Locked", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = ParchmentMuted)
                    }
                }
            }
        }
    }
}
