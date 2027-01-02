package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.material.icons.filled.Lock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.example.data.PlayerMetaPrefs
import com.example.model.PassAvatarCatalog
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.GameStrings
import com.example.model.AppLanguage
import com.example.model.ArenaCatalog
import com.example.model.ArenaTable
import com.example.model.ChestSlotState
import com.example.model.LeaderboardEntry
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
import com.example.ui.theme.RubyQueen
import com.example.ui.theme.WalnutCard
import com.example.ui.theme.WalnutCardElevated
import kotlinx.coroutines.launch
import kotlin.math.hypot
import kotlin.random.Random

@Composable
private fun WoodDialogShell(
    title: String,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = WalnutCard,
            border = BorderStroke(2.dp, BrassGold.copy(alpha = 0.78f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = title,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Black,
                        color = BrassBright,
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Close", tint = IvoryCream)
                    }
                }
                Spacer(Modifier.height(6.dp))
                content()
            }
        }
    }
}

@Composable
fun LeaderboardDialog(
    stats: PlayerStats,
    cloudEntries: List<LeaderboardEntry>,
    onDismiss: () -> Unit,
) {
    val entries = remember(cloudEntries, stats.coins, stats.matchesWon, stats.guestName, stats.level) {
        if (cloudEntries.isNotEmpty()) {
            cloudEntries
        } else {
            listOf(
                LeaderboardEntry(1, stats.guestName, stats.level, stats.coins.toLong(), stats.matchesWon, isYou = true)
            )
        }
    }

    WoodDialogShell(title = "Cloud Leaderboard", onDismiss = onDismiss) {
        Text(
            text = "LIVE synced rankings • Real players by Coins",
            fontSize = 12.sp,
            color = ParchmentMuted,
        )
        Spacer(Modifier.height(10.dp))
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 360.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(entries, key = { "${it.rank}_${it.name}" }) { entry ->
                val rankColor = when (entry.rank) {
                    1 -> Color(0xFFFFD700)
                    2 -> Color(0xFFC0C0C0)
                    3 -> Color(0xFFCD7F32)
                    else -> ParchmentMuted
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (entry.isYou) BrassGold.copy(alpha = 0.22f) else WalnutCardElevated,
                    border = if (entry.isYou) BorderStroke(1.5.dp, BrassBright) else null,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(rankColor.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "#${entry.rank}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Black,
                                color = rankColor,
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = entry.name,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (entry.isYou) BrassBright else IvoryCream,
                            )
                            Text(
                                text = "Lvl ${entry.level} • ${entry.wins} Wins",
                                fontSize = 11.sp,
                                color = ParchmentMuted,
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.MonetizationOn, contentDescription = null, tint = BrassBright, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = ArenaCatalog.formatSpacedLong(entry.coins),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = IvoryCream,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SpinWheelDialog(
    lastPlayedMs: Long = 0L,
    onWinPrize: (coins: Int, gems: Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val prizes = remember {
        listOf(
            Triple("500", 500, 0),
            Triple("1K", 1000, 0),
            Triple("5💎", 0, 5),
            Triple("2K", 2000, 0),
            Triple("500", 500, 0),
            Triple("5K", 5000, 0),
            Triple("10💎", 0, 10),
            Triple("10K", 10000, 0),
        )
    }
    val rotation = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    var spinning by remember { mutableStateOf(false) }
    var lastResult by remember { mutableStateOf<String?>(null) }
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(lastPlayedMs) {
        while (true) {
            nowMs = System.currentTimeMillis()
            delay(1_000L)
        }
    }
    val remainingMs = (PlayerMetaPrefs.COOLDOWN_24H_MS - (nowMs - lastPlayedMs)).coerceAtLeast(0L)
    val onCooldown = remainingMs > 0L

    WoodDialogShell(title = "Golden Spin Wheel", onDismiss = { if (!spinning) onDismiss() }) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
            // Pointer triangle
            Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = BrassBright, modifier = Modifier.size(28.dp))
            Box(
                modifier = Modifier
                    .size(230.dp)
                    .padding(6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.size(216.dp)) {
                    val r = size.minDimension / 2f
                    val c = Offset(size.width / 2f, size.height / 2f)
                    val colors = listOf(
                        Color(0xFF7C3AED), Color(0xFF1E40AF), Color(0xFF047857), Color(0xFFB45309),
                        Color(0xFFBE123C), Color(0xFF6D28D9), Color(0xFF0E7490), Color(0xFFD97706),
                    )
                    rotate(rotation.value, pivot = c) {
                        prizes.forEachIndexed { i, (label, _, _) ->
                            val start = i * 45f
                            drawArc(
                                color = colors[i],
                                startAngle = start,
                                sweepAngle = 45f,
                                useCenter = true,
                                topLeft = Offset(c.x - r, c.y - r),
                                size = Size(r * 2f, r * 2f),
                            )
                            drawArc(
                                color = BrassBright,
                                startAngle = start,
                                sweepAngle = 45f,
                                useCenter = true,
                                topLeft = Offset(c.x - r, c.y - r),
                                size = Size(r * 2f, r * 2f),
                                style = Stroke(3f),
                            )
                            val angleRad = Math.toRadians((start + 22.5).toDouble())
                            val tx = c.x + (kotlin.math.cos(angleRad) * r * 0.65f).toFloat()
                            val ty = c.y + (kotlin.math.sin(angleRad) * r * 0.65f).toFloat()
                            val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                                color = Color.White.toArgb()
                                textSize = 30f
                                textAlign = android.graphics.Paint.Align.CENTER
                                isFakeBoldText = true
                            }
                            drawContext.canvas.nativeCanvas.drawText(label, tx, ty + 10f, paint)
                        }
                    }
                    drawCircle(BrassBright, r, c, style = Stroke(8f))
                    drawCircle(EspressoBg, 28f, c)
                    drawCircle(BrassBright, 20f, c)
                }
            }
            if (lastResult != null) {
                Text(
                    text = "You Won: $lastResult!",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Black,
                    color = PlusGreen,
                )
            }
            if (onCooldown && !spinning) {
                Text(
                    text = "Next free spin in ${formatCooldownRemaining(remainingMs)}",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = BrassBright,
                    textAlign = TextAlign.Center,
                )
            }
            Spacer(Modifier.height(14.dp))
            BrassPrimaryButton(
                text = when {
                    spinning -> "Spinning..."
                    onCooldown -> "Next free spin in ${formatCooldownRemaining(remainingMs)}"
                    else -> "SPIN NOW"
                },
                enabled = !spinning && !onCooldown,
                onClick = {
                    if (!spinning && !onCooldown) {
                        spinning = true
                        lastResult = null
                        val winIndex = Random.nextInt(prizes.size)
                        val targetDeg = rotation.value + 1440f + (270f - (winIndex * 45f + 22.5f) - (rotation.value % 360f) + 360f) % 360f
                        scope.launch {
                            rotation.animateTo(
                                targetValue = targetDeg,
                                animationSpec = tween(durationMillis = 2800, easing = FastOutSlowInEasing),
                            )
                            val prize = prizes[winIndex]
                            onWinPrize(prize.second, prize.third)
                            lastResult = if (prize.second > 0) "${ArenaCatalog.formatSpaced(prize.second)} Coins" else "${prize.third} Gems"
                            spinning = false
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth().testTag("spin_now_button"),
            )
        }
    }
}

/**
 * Interactive mini-game for Lucky Shot: pull back and aim the striker to land on the golden bullseye.
 */
@Composable
fun LuckyShotDialog(
    lastPlayedMs: Long = 0L,
    onWinPrize: (coins: Int, gems: Int) -> Unit,
    onDismiss: () -> Unit,
) {
    var resultText by remember { mutableStateOf<String?>(null) }
    var pullX by remember { mutableFloatStateOf(0f) }
    var pullY by remember { mutableFloatStateOf(0f) }
    var shotsTaken by remember { mutableIntStateOf(0) }
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(lastPlayedMs) {
        while (true) {
            nowMs = System.currentTimeMillis()
            delay(1_000L)
        }
    }
    val remainingMs = (PlayerMetaPrefs.COOLDOWN_24H_MS - (nowMs - lastPlayedMs)).coerceAtLeast(0L)
    val onCooldown = remainingMs > 0L

    WoodDialogShell(title = "Lucky Shot Target", onDismiss = onDismiss) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
            Text(
                text = if (onCooldown) {
                    "Next free shot in ${formatCooldownRemaining(remainingMs)}"
                } else {
                    "Drag the golden striker back and release onto the bullseye!"
                },
                fontSize = 12.sp,
                fontWeight = if (onCooldown) FontWeight.Bold else FontWeight.Normal,
                color = if (onCooldown) BrassBright else ParchmentMuted,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFFDFB97C))
                    .border(4.dp, Color(0xFF4A2511), RoundedCornerShape(16.dp))
                    .pointerInput(onCooldown) {
                        if (onCooldown) return@pointerInput
                        detectDragGestures(
                            onDrag = { change, drag ->
                                change.consume()
                                pullX = (pullX + drag.x).coerceIn(-120f, 120f)
                                pullY = (pullY + drag.y).coerceIn(-120f, 120f)
                            },
                            onDragEnd = {
                                val dist = hypot(pullX, pullY)
                                if (dist > 25f) {
                                    shotsTaken++
                                    val accuracy = 1f - ((dist - 82f).let { kotlin.math.abs(it) } / 110f).coerceIn(0f, 1f)
                                    val roll = (accuracy * 100 + Random.nextInt(-18, 18)).toInt()
                                    when {
                                        roll >= 72 -> {
                                            onWinPrize(2500, 10)
                                            resultText = "BULLSEYE! +2 500 Coins & +10 Gems!"
                                        }
                                        roll >= 45 -> {
                                            onWinPrize(1000, 3)
                                            resultText = "Great Shot! +1 000 Coins & +3 Gems!"
                                        }
                                        else -> {
                                            onWinPrize(300, 0)
                                            resultText = "Nice Try! +300 Coins"
                                        }
                                    }
                                }
                                pullX = 0f
                                pullY = 0f
                            },
                            onDragCancel = {
                                pullX = 0f
                                pullY = 0f
                            },
                        )
                    },
            ) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    val w = size.width
                    val h = size.height
                    val targetCenter = Offset(w * 0.5f, h * 0.28f)
                    val strikerCenter = Offset(w * 0.5f, h * 0.80f)
                    // Bullseye target rings
                    drawCircle(Color(0xFF1D4ED8), w * 0.22f, targetCenter)
                    drawCircle(Color(0xFFE11D48), w * 0.15f, targetCenter)
                    drawCircle(BrassBright, w * 0.08f, targetCenter)
                    // Pull sling
                    if (hypot(pullX, pullY) > 6f) {
                        val end = Offset(strikerCenter.x - pullX * 1.4f, strikerCenter.y - pullY * 1.4f)
                        drawLine(BrassBright, strikerCenter, end, strokeWidth = 6f, cap = StrokeCap.Round)
                    }
                    // Striker
                    drawCircle(Color(0xFF4A2511), 28f, strikerCenter)
                    drawCircle(BrassBright, 24f, strikerCenter)
                    drawCircle(IvoryCream, 14f, strikerCenter)
                }
            }
            if (resultText != null) {
                Spacer(Modifier.height(10.dp))
                Text(resultText.orEmpty(), fontSize = 15.sp, fontWeight = FontWeight.Black, color = PlusGreen, textAlign = TextAlign.Center)
            }
            if (onCooldown) {
                Spacer(Modifier.height(10.dp))
                BrassPrimaryButton(
                    text = "Next free shot in ${formatCooldownRemaining(remainingMs)}",
                    enabled = false,
                    onClick = {},
                    modifier = Modifier.fillMaxWidth().testTag("lucky_shot_cooldown_button"),
                )
            }
        }
    }
}

private fun formatCooldownRemaining(remainingMs: Long): String {
    val totalMinutes = (remainingMs / 60_000L).coerceAtLeast(1L)
    val hours = totalMinutes / 60L
    val mins = totalMinutes % 60L
    return if (hours > 0L) "${hours}h ${mins}m" else "${mins}m"
}

@Composable
fun FreeRewardsDialog(
    stats: PlayerStats,
    onClaim: () -> Unit,
    onDismiss: () -> Unit,
) {
    WoodDialogShell(title = "Free Rewards", onDismiss = onDismiss) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Filled.MonetizationOn, contentDescription = null, tint = BrassBright, modifier = Modifier.size(56.dp))
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Claim +500 Coins & +2 Gems per reward!",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = IvoryCream,
                textAlign = TextAlign.Center,
            )
            Text(
                text = "Available claims: ${stats.freeRewardsCount}",
                fontSize = 13.sp,
                color = ParchmentMuted,
            )
            Spacer(Modifier.height(16.dp))
            BrassPrimaryButton(
                text = if (stats.freeRewardsCount > 0) "COLLECT +500 & +2 Gems" else "All Claimed!",
                enabled = stats.freeRewardsCount > 0,
                onClick = onClaim,
                modifier = Modifier.fillMaxWidth().testTag("claim_free_reward_button"),
            )
        }
    }
}

@Composable
fun GiftRewardDialog(
    giftAvailable: Boolean,
    onClaim: () -> Unit,
    onDismiss: () -> Unit,
) {
    WoodDialogShell(title = "Mystery Gift Box", onDismiss = onDismiss) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Filled.CardGiftcard, contentDescription = null, tint = BrassBright, modifier = Modifier.size(64.dp))
            Spacer(Modifier.height(8.dp))
            Text(
                text = if (giftAvailable) "Welcome Bonus: +1 500 Coins & +5 Gems!" else "Gift already claimed! Win more matches for Chests.",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = IvoryCream,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(16.dp))
            BrassPrimaryButton(
                text = if (giftAvailable) "OPEN GIFT" else "OK",
                onClick = {
                    if (giftAvailable) onClaim()
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
fun ChestOpenDialog(
    chest: ChestSlotState,
    onDismiss: () -> Unit,
) {
    WoodDialogShell(title = "${chest.tier?.name ?: "VICTORY"} CHEST!", onDismiss = onDismiss) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Filled.Inventory2, contentDescription = null, tint = BrassBright, modifier = Modifier.size(68.dp))
            Spacer(Modifier.height(8.dp))
            Text("From ${chest.arenaName}", fontSize = 13.sp, color = ParchmentMuted)
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.MonetizationOn, contentDescription = null, tint = BrassBright)
                    Spacer(Modifier.width(4.dp))
                    Text("+${ArenaCatalog.formatSpaced(chest.rewardCoins)}", fontWeight = FontWeight.Black, color = BrassBright, fontSize = 18.sp)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Diamond, contentDescription = null, tint = GemBlue)
                    Spacer(Modifier.width(4.dp))
                    Text("+${chest.rewardGems}", fontWeight = FontWeight.Black, color = IvoryCream, fontSize = 18.sp)
                }
            }
            Spacer(Modifier.height(18.dp))
            BrassPrimaryButton(text = "AWESOME!", onClick = onDismiss, modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
fun SmoothEntryConfirmDialog(
    arena: ArenaTable,
    currentCoins: Int,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
) {
    val potAnim = remember(arena.id) { Animatable(0f) }
    androidx.compose.runtime.LaunchedEffect(arena.id) {
        potAnim.animateTo(
            targetValue = arena.winReward.toFloat(),
            animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        )
    }
    val remainingAfter = (currentCoins - arena.entryFee).coerceAtLeast(0)

    WoodDialogShell(title = arena.name, onDismiss = onCancel) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = arena.subtitle,
                fontSize = 12.sp,
                color = ParchmentMuted,
            )
            Spacer(Modifier.height(12.dp))

            // Animated Double Prize Pot banner
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color(arena.theme.frameDarkHex).copy(alpha = 0.8f),
                border = BorderStroke(1.5.dp, BrassBright),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(vertical = 14.dp, horizontal = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = "WINNER TAKES (2×)",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        color = BrassGold,
                        letterSpacing = 1.sp,
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.MonetizationOn, null, tint = BrassBright, modifier = Modifier.size(28.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = ArenaCatalog.formatSpaced(potAnim.value.toInt()),
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Black,
                            color = PlusGreen,
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("Entry Fee", fontSize = 13.sp, color = ParchmentMuted)
                Text(
                    "-${ArenaCatalog.formatSpaced(arena.entryFee)}",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = IvoryCream,
                )
            }
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("Balance After Entry", fontSize = 13.sp, color = ParchmentMuted)
                Text(
                    ArenaCatalog.formatSpaced(remainingAfter),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = BrassBright,
                )
            }
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("Loss Cushion Bonus", fontSize = 12.sp, color = ParchmentMuted)
                Text(
                    "+25% Back",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = EmeraldBright,
                )
            }

            Spacer(Modifier.height(16.dp))
            BrassPrimaryButton(
                text = "START MATCH • ${arena.entryLabel}",
                onClick = onConfirm,
                modifier = Modifier.fillMaxWidth().testTag("confirm_entry_button"),
            )
            Spacer(Modifier.height(8.dp))
            Surface(
                onClick = onCancel,
                shape = RoundedCornerShape(14.dp),
                color = Color.Transparent,
                modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text("Cancel", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = ParchmentMuted)
                }
            }
        }
    }
}

@Composable
fun InsufficientCoinsDialog(
    arena: ArenaTable,
    currentCoins: Int,
    recommendedArena: ArenaTable,
    freeRewardsLeft: Int,
    onPlayRecommended: () -> Unit,
    onClaimEmergencyRefill: () -> Unit,
    onOpenFreeRewards: () -> Unit,
    onGoShop: () -> Unit,
    onDismiss: () -> Unit,
) {
    val shortfall = (arena.entryFee - currentCoins).coerceAtLeast(0)
    WoodDialogShell(title = "Almost There!", onDismiss = onDismiss) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "${arena.name} needs ${ArenaCatalog.formatSpaced(shortfall)} more coins.",
                color = IvoryCream,
                textAlign = TextAlign.Center,
                fontWeight = FontWeight.Bold,
            )
            if (currentCoins < 400) {
                Text(
                    text = "Running low? Grab a free +1 000 refill and keep playing smoothly!",
                    fontSize = 12.sp,
                    color = EmeraldBright,
                    textAlign = TextAlign.Center,
                )
                BrassPrimaryButton(
                    text = "FREE +1 000 REFILL & PLAY",
                    onClick = onClaimEmergencyRefill,
                    modifier = Modifier.fillMaxWidth().testTag("emergency_refill_button"),
                )
            } else {
                BrassPrimaryButton(
                    text = "PLAY ${recommendedArena.name} (${recommendedArena.entryLabel})",
                    onClick = onPlayRecommended,
                    modifier = Modifier.fillMaxWidth().testTag("play_recommended_button"),
                )
            }
            if (freeRewardsLeft > 0) {
                Surface(
                    onClick = onOpenFreeRewards,
                    shape = RoundedCornerShape(14.dp),
                    color = WalnutCardElevated,
                    border = BorderStroke(1.dp, PlusGreen.copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            "Claim Free +500 Coins ($freeRewardsLeft left)",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = PlusGreen,
                        )
                    }
                }
            }
            Surface(
                onClick = onGoShop,
                shape = RoundedCornerShape(14.dp),
                color = Color.Transparent,
                border = BorderStroke(1.dp, BrassGold.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text("Open Shop", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = BrassBright)
                }
            }
        }
    }
}

@Composable
fun InboxDialog(onDismiss: () -> Unit) {
    WoodDialogShell(title = "Inbox & News", onDismiss = onDismiss) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Surface(shape = RoundedCornerShape(12.dp), color = WalnutCardElevated, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Text("Welcome to GyanNexa Carrom Pool!", fontWeight = FontWeight.Bold, color = BrassBright)
                    Text("11 tables from 400 to 1M coins are now live. Every win pays 2× coins!", fontSize = 12.sp, color = IvoryCream)
                }
            }
            Surface(shape = RoundedCornerShape(12.dp), color = WalnutCardElevated, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Text("Daily Season Ends in 2d 22h", fontWeight = FontWeight.Bold, color = EmeraldBright)
                    Text("Climb the Leaderboards to claim bragging rights and trophies.", fontSize = 12.sp, color = IvoryCream)
                }
            }
        }
    }
}

@Composable
fun ProfileDialog(
    stats: PlayerStats,
    isPremiumPassUnlocked: Boolean = false,
    isGoogleSignedIn: Boolean = false,
    selectedAvatarId: String = "default",
    unlockedAvatarIds: Set<String> = setOf("default"),
    onSelectAvatar: (String) -> Unit = {},
    onChangeName: (String, onResult: (Boolean, String) -> Unit) -> Unit = { _, cb -> cb(false, "Unavailable") },
    onGoogleSignIn: (() -> Unit)? = null,
    onSignOut: (() -> Unit)? = null,
    onDismiss: () -> Unit,
) {
    var editingName by remember { mutableStateOf(false) }
    var nameDraft by remember(stats.guestName) { mutableStateOf(stats.guestName.take(15)) }
    var feedbackMsg by remember { mutableStateOf<String?>(null) }
    var feedbackIsError by remember { mutableStateOf(false) }
    val activeAvatar = PassAvatarCatalog.byId(selectedAvatarId)

    WoodDialogShell(title = "Player Profile", onDismiss = onDismiss) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
            Box(contentAlignment = Alignment.TopEnd) {
                Box(
                    modifier = Modifier
                        .size(70.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Brush.verticalGradient(listOf(activeAvatar.bgTop, activeAvatar.bgBottom)))
                        .border(2.5.dp, if (isPremiumPassUnlocked) Color(0xFFFDE047) else activeAvatar.borderColor, RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(activeAvatar.icon, contentDescription = activeAvatar.label, tint = activeAvatar.tint, modifier = Modifier.size(40.dp))
                }
                if (isPremiumPassUnlocked) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFB45309))
                            .border(1.5.dp, Color(0xFFFDE047), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Filled.WorkspacePremium, contentDescription = "VIP Badge", tint = Color(0xFFFDE047), modifier = Modifier.size(16.dp))
                    }
                }
            }
            Spacer(Modifier.height(8.dp))

            // Name row + Edit Pencil button (48.dp touch target)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = stats.guestName,
                    fontWeight = FontWeight.Black,
                    fontSize = 19.sp,
                    color = if (isPremiumPassUnlocked) BrassBright else IvoryCream,
                )
                IconButton(
                    onClick = {
                        nameDraft = stats.guestName.take(15)
                        feedbackMsg = null
                        editingName = !editingName
                    },
                    modifier = Modifier.testTag("profile_edit_name_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Edit,
                        contentDescription = "Edit Player Name",
                        tint = BrassBright,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            if (isPremiumPassUnlocked) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color(0xFF14532D),
                    border = BorderStroke(1.dp, BrassBright),
                ) {
                    Text(
                        text = "VIP PASS ACTIVE",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Black,
                        color = BrassBright,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp),
                    )
                }
                Spacer(Modifier.height(4.dp))
            }

            Text("Level ${stats.level} • XP ${stats.xp} • ${stats.gems} 💎", fontSize = 12.sp, color = BrassBright)

            if (editingName) {
                Spacer(Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFF24110A),
                    border = BorderStroke(1.5.dp, BrassGold),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = "Change Player Name",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Black,
                            color = BrassBright,
                        )
                        OutlinedTextField(
                            value = nameDraft,
                            onValueChange = { if (it.length <= 15) nameDraft = it },
                            singleLine = true,
                            label = { Text("New Name (max 15)", color = ParchmentMuted) },
                            supportingText = { Text("${nameDraft.length}/15", color = ParchmentMuted) },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = IvoryCream,
                                unfocusedTextColor = IvoryCream,
                                focusedBorderColor = BrassBright,
                                unfocusedBorderColor = BrassGold.copy(alpha = 0.6f),
                                cursorColor = BrassBright,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("edit_name_input"),
                        )
                        BrassPrimaryButton(
                            text = "Save Name — 100 💎",
                            onClick = {
                                val trimmed = nameDraft.trim()
                                if (trimmed.isEmpty()) {
                                    feedbackIsError = true
                                    feedbackMsg = "Please enter a non-empty name."
                                } else {
                                    onChangeName(trimmed) { ok, msg ->
                                        feedbackIsError = !ok
                                        feedbackMsg = msg
                                        if (ok) editingName = false
                                    }
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("save_name_100_diamonds_button"),
                        )
                    }
                }
            }

            if (!feedbackMsg.isNullOrBlank()) {
                Spacer(Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (feedbackIsError) FoulRed.copy(alpha = 0.22f) else PlusGreen.copy(alpha = 0.20f),
                    border = BorderStroke(1.dp, if (feedbackIsError) FoulRed else PlusGreen),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = feedbackMsg.orEmpty(),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = IvoryCream,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("${stats.matchesPlayed}", fontWeight = FontWeight.Black, color = BrassBright, fontSize = 20.sp)
                    Text("Matches", fontSize = 11.sp, color = ParchmentMuted)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("${stats.matchesWon}", fontWeight = FontWeight.Black, color = EmeraldBright, fontSize = 20.sp)
                    Text("Wins", fontSize = 11.sp, color = ParchmentMuted)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("${stats.queensCaptured}", fontWeight = FontWeight.Black, color = RubyQueen, fontSize = 20.sp)
                    Text("Queens", fontSize = 11.sp, color = ParchmentMuted)
                }
            }

            Spacer(Modifier.height(10.dp))
            Text("Carrom Pass Avatars", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = ParchmentMuted)
            Spacer(Modifier.height(6.dp))
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                items(PassAvatarCatalog.all, key = { it.id }) { av ->
                    val unlocked = unlockedAvatarIds.contains(av.id) || av.id == PassAvatarCatalog.DEFAULT_ID
                    val selected = av.id == selectedAvatarId
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(enabled = unlocked) { onSelectAvatar(av.id) }
                            .padding(2.dp)
                            .testTag("avatar_option_${av.id}"),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (unlocked) Brush.verticalGradient(listOf(av.bgTop, av.bgBottom))
                                    else Brush.verticalGradient(listOf(Color(0xFF1F2937), Color(0xFF111827)))
                                )
                                .border(
                                    width = if (selected) 2.5.dp else 1.dp,
                                    color = if (selected) Color(0xFFFDE047) else if (unlocked) av.borderColor else Color(0xFF4B5563),
                                    shape = RoundedCornerShape(12.dp),
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (unlocked) {
                                Icon(av.icon, contentDescription = av.label, tint = av.tint, modifier = Modifier.size(26.dp))
                            } else {
                                Icon(Icons.Filled.Lock, contentDescription = "${av.label} locked", tint = ParchmentMuted, modifier = Modifier.size(20.dp))
                            }
                        }
                        Text(
                            text = av.label,
                            fontSize = 9.sp,
                            fontWeight = if (selected) FontWeight.Black else FontWeight.Medium,
                            color = if (selected) BrassBright else ParchmentMuted,
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            Surface(
                shape = RoundedCornerShape(50),
                color = if (isGoogleSignedIn) PlusGreen.copy(alpha = 0.2f) else WalnutCardElevated,
                border = BorderStroke(1.dp, if (isGoogleSignedIn) PlusGreen else BrassGold.copy(alpha = 0.45f)),
            ) {
                Text(
                    text = if (isGoogleSignedIn) "Google Connected • Live Online Ready" else "Guest Mode • Offline Only",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isGoogleSignedIn) PlusGreen else ParchmentMuted,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                )
            }
            if (!isGoogleSignedIn && onGoogleSignIn != null) {
                Spacer(Modifier.height(8.dp))
                BrassPrimaryButton(
                    text = "Sign in with Google",
                    onClick = onGoogleSignIn,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_google_sign_in_button"),
                )
            } else if (isGoogleSignedIn && onSignOut != null) {
                Spacer(Modifier.height(8.dp))
                androidx.compose.material3.OutlinedButton(
                    onClick = onSignOut,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, FoulRed.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("profile_sign_out_button"),
                ) {
                    Text("Sign Out", fontWeight = FontWeight.Bold, color = IvoryCream)
                }
            }
        }
    }
}

@Composable
fun SettingsModalDialog(
    stats: PlayerStats,
    strings: GameStrings,
    onToggleSound: (Boolean) -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onToggleAimGuide: (Boolean) -> Unit,
    onSetLanguage: (AppLanguage) -> Unit,
    onDismiss: () -> Unit,
) {
    WoodDialogShell(title = strings.settingsTitle, onDismiss = onDismiss) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.AutoMirrored.Filled.VolumeUp, null, tint = BrassGold)
                    Spacer(Modifier.width(10.dp))
                    Text(strings.soundLabel, color = IvoryCream)
                }
                Switch(checked = stats.soundEnabled, onCheckedChange = onToggleSound, colors = SwitchDefaults.colors(checkedThumbColor = EspressoBg, checkedTrackColor = BrassGold))
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Vibration, null, tint = BrassGold)
                    Spacer(Modifier.width(10.dp))
                    Text(strings.hapticsLabel, color = IvoryCream)
                }
                Switch(checked = stats.hapticsEnabled, onCheckedChange = onToggleHaptics, colors = SwitchDefaults.colors(checkedThumbColor = EspressoBg, checkedTrackColor = BrassGold))
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.TrackChanges, null, tint = BrassGold)
                    Spacer(Modifier.width(10.dp))
                    Text(strings.aimGuideLabel, color = IvoryCream)
                }
                Switch(checked = stats.aimGuideEnabled, onCheckedChange = onToggleAimGuide, colors = SwitchDefaults.colors(checkedThumbColor = EspressoBg, checkedTrackColor = BrassGold))
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Language, null, tint = BrassGold)
                    Spacer(Modifier.width(10.dp))
                    Text("Language", color = IvoryCream)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = stats.language == AppLanguage.ENGLISH,
                        onClick = { onSetLanguage(AppLanguage.ENGLISH) },
                        label = { Text("EN") },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = BrassGold, selectedLabelColor = EspressoBg),
                    )
                    FilterChip(
                        selected = stats.language == AppLanguage.HINDI,
                        onClick = { onSetLanguage(AppLanguage.HINDI) },
                        label = { Text("हिंदी") },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = BrassGold, selectedLabelColor = EspressoBg),
                    )
                }
            }
        }
    }
}

@Composable
fun GuestLoginDialog(
    initialName: String,
    onContinueAsGuest: (String) -> Unit,
) {
    var name by remember { mutableStateOf(initialName) }
    Dialog(onDismissRequest = {}) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = WalnutCard,
            border = BorderStroke(2.dp, BrassBright),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(66.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Brush.verticalGradient(listOf(Color(0xFF3B82F6), Color(0xFF1D4ED8))))
                        .border(2.dp, BrassBright, RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Filled.Person, contentDescription = null, tint = IvoryCream, modifier = Modifier.size(40.dp))
                }
                Text(
                    text = "GyanNexa Carrom Pool",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Black,
                    color = BrassBright,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = "Guest Login • Enter your player name to jump right in!",
                    fontSize = 12.sp,
                    color = ParchmentMuted,
                    textAlign = TextAlign.Center,
                )
                androidx.compose.material3.OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 18) name = it },
                    label = { Text("Guest Name", color = BrassGold) },
                    singleLine = true,
                    colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                        focusedTextColor = IvoryCream,
                        unfocusedTextColor = IvoryCream,
                        focusedBorderColor = BrassBright,
                        unfocusedBorderColor = BrassGold.copy(alpha = 0.55f),
                        cursorColor = BrassBright,
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("guest_name_input"),
                )
                BrassPrimaryButton(
                    text = "PLAY AS GUEST",
                    onClick = { onContinueAsGuest(name) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("guest_login_submit_button"),
                )
            }
        }
    }
}
