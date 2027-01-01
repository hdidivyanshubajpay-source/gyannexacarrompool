package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.GameStrings
import com.example.engine.CarromGeometry
import com.example.model.ArenaCatalog
import com.example.model.GameMatchState
import com.example.model.GameMode
import com.example.model.PlayerStats
import com.example.model.StrikerCatalog
import com.example.model.StrikerSkin
import com.example.model.TurnPhase
import com.example.ui.components.CarromBoardCanvas
import com.example.ui.components.MatchResultDialog
import com.example.ui.components.PauseGameDialog
import com.example.ui.components.RulesDialog
import com.example.ui.components.drawStrikerDisc
import com.example.ui.theme.BrassBright
import com.example.ui.theme.BrassGold
import com.example.ui.theme.CoinBlackCenter
import com.example.ui.theme.CoinBlackEdge
import com.example.ui.theme.CoinWhiteCenter
import com.example.ui.theme.CoinWhiteEdge
import com.example.ui.theme.EspressoBg
import com.example.ui.theme.FoulRed
import com.example.ui.theme.IvoryCream
import com.example.ui.theme.ParchmentMuted
import com.example.ui.theme.RubyQueen
import com.example.ui.theme.WalnutCard
import com.example.ui.theme.WalnutCardElevated
import kotlin.math.hypot
import kotlin.math.roundToInt

/**
 * Exact Miniclip Carrom Disc Pool in-game screen:
 * - Deep burgundy radial backdrop (NO app name bar inside the match!)
 * - Top HUD: Left Guest Avatar + Name + Score/White disc | Center Gold Coin Stack + Pot | Right Opponent Avatar + Name + Score/Black disc
 * - Floating speech bubbles right beside avatars when chatting
 * - Live themed Carrom Board with gold corner L-brackets & fire-arrow aim
 * - Recessed wooden striker groove with draggable striker disc thumb
 * - Bottom-left Glowing Chat button (custom typing + quick messages) | Bottom-right Glowing Menu button
 */
@Composable
fun GamePlayScreen(
    state: GameMatchState,
    stats: PlayerStats,
    strings: GameStrings,
    onTickFrame: (Float) -> Unit,
    onSetStrikerX: (Float) -> Unit,
    onBeginDrag: (Float, Float) -> Unit,
    onUpdateDrag: (Float, Float) -> Unit,
    onReleaseDrag: () -> Unit,
    onCancelDrag: () -> Unit,
    onTogglePause: (Boolean) -> Unit,
    onToggleRules: (Boolean) -> Unit,
    onToggleChat: (Boolean) -> Unit,
    onSendChat: (String) -> Unit,
    onRestart: () -> Unit,
    onExitToLobby: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val equippedStriker = StrikerCatalog.byId(stats.selectedStrikerId)
    val arena = ArenaCatalog.byId(state.arenaId)

    BackHandler {
        when {
            state.chatOpen -> onToggleChat(false)
            state.showRulesDialog -> onToggleRules(false)
            state.paused -> onTogglePause(false)
            state.phase == TurnPhase.MATCH_OVER -> onExitToLobby()
            else -> onTogglePause(true)
        }
    }

    LaunchedEffect(Unit) {
        var lastNs = 0L
        while (true) {
            withFrameNanos { frameNs ->
                if (lastNs != 0L) {
                    val dt = ((frameNs - lastNs) / 1_000_000_000f).coerceIn(0.001f, 0.032f)
                    onTickFrame(dt)
                }
                lastNs = frameNs
            }
        }
    }

    val isOnline = state.mode == GameMode.ONLINE_MULTIPLAYER
    val isGuestFlipped = isOnline && state.myPlayerIndex == 1
    val isMyTurn = if (isOnline) state.currentPlayer == state.myPlayerIndex else state.currentPlayer == 0

    val leftName = when (state.mode) {
        GameMode.PRACTICE, GameMode.VS_BOT, GameMode.ONLINE_MULTIPLAYER -> stats.guestName
        GameMode.PASS_AND_PLAY -> "Player 1"
    }
    val rightName = state.opponentName
    val leftScore = if (isGuestFlipped) state.p2Score else state.p1Score
    val rightScore = if (isGuestFlipped) state.p1Score else state.p2Score
    val leftHasQueen = if (isGuestFlipped) state.p2HasQueen else state.p1HasQueen
    val rightHasQueen = if (isGuestFlipped) state.p1HasQueen else state.p2HasQueen
    val leftIsWhite = !isGuestFlipped
    val leftActive = if (isOnline) isMyTurn && state.phase != TurnPhase.MATCH_OVER else state.currentPlayer == 0 && state.phase != TurnPhase.MATCH_OVER
    val rightActive = if (isOnline) !isMyTurn && state.phase != TurnPhase.MATCH_OVER else state.currentPlayer == 1 && state.phase != TurnPhase.MATCH_OVER

    val statusHint = when {
        state.isDraggingAim && state.phase == TurnPhase.AIMING -> {
            val dx = state.aimStartX - state.aimPullX
            val dy = state.aimStartY - state.aimPullY
            if (hypot(dx, dy) < CarromGeometry.CANCEL_PULL_DISTANCE) strings.cancelHint else null
        }
        state.isStrikerBlocked && state.phase == TurnPhase.AIMING -> strings.blockedHint
        state.pendingQueenPlayer == state.currentPlayer && state.phase == TurnPhase.AIMING -> strings.coverQueenHint
        state.statusBanner == strings.foulLabel ||
            state.statusBanner == strings.queenCovered ||
            state.statusBanner == strings.queenReturned -> state.statusBanner
        else -> null
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF4A1020),
                        Color(0xFF7D2436),
                        Color(0xFF6B1E2E),
                        Color(0xFF46101C),
                    ),
                )
            ),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp)
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // 1. TOP HUD: Player 1 (Left) | Gold Coin Stack + Pot (Center) | Opponent (Right)
            Box(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    // Left Player Avatar + Name + Score + Own Disc
                    TopPlayerHud(
                        name = leftName,
                        level = stats.level,
                        score = leftScore,
                        isActive = leftActive,
                        hasQueen = leftHasQueen,
                        isLeft = true,
                        isWhiteDisc = leftIsWhite,
                        avatarGradient = listOf(Color(0xFF3B82F6), Color(0xFF1D4ED8)),
                    )

                    // Center Stacked Gold Coins + Prize Pot Total
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(top = 2.dp),
                    ) {
                        GoldCoinsStackArtwork()
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = if (state.mode == GameMode.PRACTICE) {
                                "${state.practiceRemaining} Left"
                            } else {
                                ArenaCatalog.formatSpaced(state.winReward)
                            },
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Black,
                            color = IvoryCream,
                            letterSpacing = 0.5.sp,
                        )
                        if (isOnline && state.onlineRoomCode != null) {
                            Text(
                                text = "LIVE • ${state.onlineRoomCode}",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Black,
                                color = Color(0xFF4ADE80),
                            )
                        }
                        if (state.mode != GameMode.PRACTICE && state.phase == TurnPhase.AIMING && isMyTurn) {
                            val totalTurnSec = (18 + equippedStriker.timeBonusSeconds).coerceAtLeast(18)
                            var remainingSec by androidx.compose.runtime.remember(
                                state.currentPlayer,
                                state.shotCount,
                                totalTurnSec,
                            ) { androidx.compose.runtime.mutableIntStateOf(totalTurnSec) }
                            LaunchedEffect(state.currentPlayer, state.shotCount, state.paused, totalTurnSec) {
                                while (remainingSec > 0) {
                                    if (!state.paused) {
                                        kotlinx.coroutines.delay(1000L)
                                        remainingSec = (remainingSec - 1).coerceAtLeast(0)
                                    } else {
                                        kotlinx.coroutines.delay(250L)
                                    }
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (remainingSec <= 5) FoulRed.copy(alpha = 0.85f) else EspressoBg.copy(alpha = 0.65f),
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = if (remainingSec <= 5) IvoryCream else Color(0xFF38BDF8).copy(alpha = 0.7f),
                                ),
                                modifier = Modifier.padding(top = 3.dp),
                            ) {
                                Text(
                                    text = "${remainingSec}s",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Black,
                                    color = if (remainingSec <= 5) IvoryCream else Color(0xFF7DD3FC),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 1.dp),
                                )
                            }
                        }
                    }

                    // Right Opponent Avatar + Name + Score + Opponent Disc
                    TopPlayerHud(
                        name = rightName,
                        level = state.opponentLevel,
                        score = rightScore,
                        isActive = rightActive,
                        hasQueen = rightHasQueen,
                        isLeft = false,
                        isWhiteDisc = !leftIsWhite,
                        avatarGradient = listOf(Color(0xFF059669), Color(0xFF065F46)),
                    )
                }

                // Floating Chat Bubbles beside left / right avatars
                androidx.compose.animation.AnimatedVisibility(
                    visible = state.p1ChatBubble != null,
                    enter = fadeIn() + scaleIn(),
                    exit = fadeOut() + scaleOut(),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 66.dp, top = 54.dp),
                ) {
                    FloatingSpeechBubble(text = state.p1ChatBubble.orEmpty(), isLeft = true)
                }

                androidx.compose.animation.AnimatedVisibility(
                    visible = state.p2ChatBubble != null,
                    enter = fadeIn() + scaleIn(),
                    exit = fadeOut() + scaleOut(),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 66.dp, top = 54.dp),
                ) {
                    FloatingSpeechBubble(text = state.p2ChatBubble.orEmpty(), isLeft = false)
                }
            }

            // 2. Center Carrom Board + Optional fleeting callout pill
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(modifier = Modifier.height(26.dp), contentAlignment = Alignment.Center) {
                    androidx.compose.animation.AnimatedVisibility(
                        visible = statusHint != null,
                        enter = fadeIn(),
                        exit = fadeOut(),
                    ) {
                        val isWarning = state.isStrikerBlocked || statusHint == strings.foulLabel || statusHint == strings.cancelHint
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (isWarning) FoulRed.copy(alpha = 0.85f) else EspressoBg.copy(alpha = 0.78f),
                            border = BorderStroke(1.dp, if (isWarning) IvoryCream else BrassBright),
                        ) {
                            Text(
                                text = statusHint.orEmpty(),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (isWarning) IvoryCream else BrassBright,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 3.dp),
                                maxLines = 1,
                            )
                        }
                    }
                }

                CarromBoardCanvas(
                    state = state,
                    boardTheme = arena.theme,
                    equippedStriker = equippedStriker,
                    aimGuideEnabled = stats.aimGuideEnabled,
                    onBeginDrag = onBeginDrag,
                    onUpdateDrag = onUpdateDrag,
                    onReleaseDrag = onReleaseDrag,
                    onCancelDrag = onCancelDrag,
                    onQuickSlideStriker = onSetStrikerX,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            // 3. Bottom Controls: Wooden Striker Groove + Glowing Chat & Menu Buttons
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Carved wooden striker slider rail with live draggable striker disc
                val sliderEnabled = state.phase == TurnPhase.AIMING && !state.paused && !state.isDraggingAim &&
                    (!isOnline || isMyTurn)
                val displayStrikerX = if (isGuestFlipped) 1f - state.strikerX else state.strikerX
                WoodenStrikerRail(
                    strikerX = displayStrikerX,
                    enabled = sliderEnabled,
                    blocked = state.isStrikerBlocked,
                    skin = equippedStriker,
                    onSlideTo = { uiX ->
                        onSetStrikerX(if (isGuestFlipped) 1f - uiX else uiX)
                    },
                    modifier = Modifier
                        .fillMaxWidth(0.76f)
                        .testTag("striker_baseline_slider"),
                )

                // Bottom-Left Glowing Chat Button & Bottom-Right Glowing Menu Button
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    GlowingGoldenRoundBtn(
                        icon = Icons.Filled.ChatBubble,
                        contentDesc = "Chat",
                        onClick = { onToggleChat(true) },
                        tag = "ingame_chat_button",
                    )
                    GlowingGoldenRoundBtn(
                        icon = Icons.Filled.Menu,
                        contentDesc = "Menu",
                        onClick = { onTogglePause(true) },
                        tag = "pause_button",
                    )
                }
            }
        }
    }

    if (state.chatOpen) {
        InGameChatDialog(
            history = state.chatHistory,
            opponentName = rightName,
            onSend = onSendChat,
            onDismiss = { onToggleChat(false) },
        )
    }

    if (state.paused) {
        PauseGameDialog(
            strings = strings,
            onResume = { onTogglePause(false) },
            onRestart = onRestart,
            onRules = { onToggleRules(true) },
            onExit = onExitToLobby,
        )
    }

    if (state.showRulesDialog) {
        RulesDialog(
            strings = strings,
            ruleStyle = state.ruleStyle,
            onDismiss = { onToggleRules(false) },
        )
    }

    if (state.phase == TurnPhase.MATCH_OVER) {
        MatchResultDialog(
            state = state,
            strings = strings,
            onPlayAgain = onRestart,
            onExit = onExitToLobby,
        )
    }
}

@Composable
private fun TopPlayerHud(
    name: String,
    level: Int,
    score: Int,
    isActive: Boolean,
    hasQueen: Boolean,
    isLeft: Boolean,
    isWhiteDisc: Boolean,
    avatarGradient: List<Color>,
) {
    Column(
        horizontalAlignment = if (isLeft) Alignment.Start else Alignment.End,
    ) {
        Row(
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (!isLeft) {
                Text(
                    text = name,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = IvoryCream,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 6.dp).widthIn(max = 72.dp),
                )
            }
            // Avatar square with star level badge
            Box(modifier = Modifier.size(62.dp)) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .align(Alignment.BottomCenter)
                        .shadow(if (isActive) 10.dp else 2.dp, RoundedCornerShape(10.dp))
                        .clip(RoundedCornerShape(10.dp))
                        .background(Brush.verticalGradient(avatarGradient))
                        .border(
                            width = if (isActive) 3.dp else 2.dp,
                            color = if (isActive) BrassBright else IvoryCream.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(10.dp),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Person,
                        contentDescription = name,
                        tint = IvoryCream.copy(alpha = 0.92f),
                        modifier = Modifier.size(36.dp),
                    )
                }
                // Gold Star Level Badge
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .align(if (isLeft) Alignment.TopStart else Alignment.TopEnd)
                        .offset(x = if (isLeft) (-5).dp else 5.dp, y = (-3).dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Filled.Star, contentDescription = null, tint = BrassBright, modifier = Modifier.size(26.dp))
                    Text(
                        text = level.coerceAtMost(99).toString(),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Black,
                        color = EspressoBg,
                    )
                }
            }
            if (isLeft) {
                Text(
                    text = name,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = IvoryCream,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 6.dp).widthIn(max = 72.dp),
                )
            }
        }

        Spacer(Modifier.height(4.dp))

        // Score + Coin Disc icon directly below avatar
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(horizontal = 4.dp),
        ) {
            if (isLeft) {
                Text(
                    text = score.toString(),
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Black,
                    color = IvoryCream,
                )
                DiscBadgeIcon(isWhite = isWhiteDisc)
                if (hasQueen) Icon(Icons.Filled.Star, null, tint = RubyQueen, modifier = Modifier.size(16.dp))
            } else {
                if (hasQueen) Icon(Icons.Filled.Star, null, tint = RubyQueen, modifier = Modifier.size(16.dp))
                DiscBadgeIcon(isWhite = isWhiteDisc)
                Text(
                    text = score.toString(),
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Black,
                    color = IvoryCream,
                )
            }
        }
    }
}

@Composable
private fun DiscBadgeIcon(isWhite: Boolean) {
    Canvas(modifier = Modifier.size(24.dp)) {
        val r = size.minDimension * 0.46f
        val c = Offset(size.width / 2f, size.height / 2f)
        drawCircle(Color.Black.copy(alpha = 0.4f), r, Offset(c.x + 1.5f, c.y + 2f))
        drawCircle(
            brush = Brush.radialGradient(
                if (isWhite) listOf(CoinWhiteCenter, CoinWhiteEdge) else listOf(CoinBlackCenter, CoinBlackEdge),
            ),
            radius = r,
            center = c,
        )
        drawCircle(
            color = if (isWhite) Color(0xFFB39567) else Color(0xFF6B635E),
            radius = r * 0.65f,
            center = c,
            style = Stroke(2.2f),
        )
    }
}

@Composable
private fun GoldCoinsStackArtwork() {
    Canvas(modifier = Modifier.size(width = 72.dp, height = 46.dp)) {
        val w = size.width
        val h = size.height
        // Soft golden halo
        drawCircle(
            brush = Brush.radialGradient(listOf(BrassBright.copy(alpha = 0.55f), Color.Transparent)),
            radius = w * 0.52f,
            center = Offset(w * 0.5f, h * 0.55f),
        )
        // Left coin stack
        for (i in 0..3) {
            val y = h * 0.72f - i * 8f
            drawOval(Color(0xFFB8740D), Offset(w * 0.14f, y), Size(32f, 13f))
            drawOval(Color(0xFFFFD84D), Offset(w * 0.14f, y - 3f), Size(32f, 12f))
            drawOval(Color(0xFFFFF3B0), Offset(w * 0.18f, y - 2f), Size(22f, 8f), style = Stroke(1.5f))
        }
        // Right leaning coin stack
        for (i in 0..2) {
            val y = h * 0.74f - i * 8f
            drawOval(Color(0xFF9E5F08), Offset(w * 0.44f, y), Size(34f, 13f))
            drawOval(Color(0xFFFFC928), Offset(w * 0.44f, y - 3f), Size(34f, 12f))
            drawOval(Color(0xFFFFF3B0), Offset(w * 0.48f, y - 2f), Size(24f, 8f), style = Stroke(1.5f))
        }
        // Front tilted hero coin
        drawCircle(Color(0xFFB8740D), 16f, Offset(w * 0.56f, h * 0.64f))
        drawCircle(
            brush = Brush.radialGradient(listOf(Color(0xFFFFF099), Color(0xFFF5A623))),
            radius = 14.5f,
            center = Offset(w * 0.55f, h * 0.62f),
        )
        drawCircle(Color(0xFF9E5F08), 10f, Offset(w * 0.55f, h * 0.62f), style = Stroke(1.8f))
    }
}

@Composable
private fun FloatingSpeechBubble(text: String, isLeft: Boolean) {
    Surface(
        shape = RoundedCornerShape(
            topStart = 14.dp,
            topEnd = 14.dp,
            bottomStart = if (isLeft) 2.dp else 14.dp,
            bottomEnd = if (isLeft) 14.dp else 2.dp,
        ),
        color = IvoryCream,
        shadowElevation = 6.dp,
        border = BorderStroke(1.5.dp, BrassGold),
    ) {
        Text(
            text = text,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = EspressoBg,
            maxLines = 2,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp).widthIn(max = 170.dp),
        )
    }
}

@Composable
private fun WoodenStrikerRail(
    strikerX: Float,
    enabled: Boolean,
    blocked: Boolean,
    skin: StrikerSkin,
    onSlideTo: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    BoxWithConstraints(
        modifier = modifier
            .height(50.dp)
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectTapGestures { offset ->
                    val frac = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                    val target = CarromGeometry.STRIKER_MIN_X + frac * (CarromGeometry.STRIKER_MAX_X - CarromGeometry.STRIKER_MIN_X)
                    onSlideTo(target)
                }
            }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    val frac = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                    val target = CarromGeometry.STRIKER_MIN_X + frac * (CarromGeometry.STRIKER_MAX_X - CarromGeometry.STRIKER_MIN_X)
                    onSlideTo(target)
                }
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        val railW = maxWidth
        // Recessed wooden groove track
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
                .align(Alignment.Center),
        ) {
            // Outer beveled wood lip
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(Color(0xFF8C532B), Color(0xFF421C0A))),
                cornerRadius = CornerRadius(24f, 24f),
            )
            // Inner warm groove
            val pad = 4.dp.toPx()
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(Color(0xFFC08A54), Color(0xFF8E5B31))),
                topLeft = Offset(pad, pad),
                size = Size(size.width - pad * 2f, size.height - pad * 2f),
                cornerRadius = CornerRadius(18f, 18f),
            )
            // Inner dark recessed shadow line
            drawRoundRect(
                color = Color.Black.copy(alpha = 0.25f),
                topLeft = Offset(pad, pad),
                size = Size(size.width - pad * 2f, size.height - pad * 2f),
                cornerRadius = CornerRadius(18f, 18f),
                style = Stroke(3f),
            )
        }

        // Live draggable Striker Disc thumb
        val frac = ((strikerX - CarromGeometry.STRIKER_MIN_X) /
            (CarromGeometry.STRIKER_MAX_X - CarromGeometry.STRIKER_MIN_X)).coerceIn(0f, 1f)
        val thumbSize = 44.dp
        val maxOffsetPx = with(density) { (railW - thumbSize).toPx().coerceAtLeast(0f) }
        Canvas(
            modifier = Modifier
                .size(thumbSize)
                .offset { IntOffset((frac * maxOffsetPx).roundToInt(), 0) },
        ) {
            val r = size.minDimension * 0.45f
            val c = Offset(size.width / 2f, size.height / 2f)
            drawStrikerDisc(c, r, skin)
            if (blocked) {
                drawCircle(FoulRed.copy(alpha = 0.55f), r, c)
            }
        }
    }
}

@Composable
private fun GlowingGoldenRoundBtn(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDesc: String,
    onClick: () -> Unit,
    tag: String,
) {
    Box(
        modifier = Modifier
            .size(56.dp)
            .clip(CircleShape)
            .background(Brush.radialGradient(listOf(BrassBright.copy(alpha = 0.55f), Color.Transparent)))
            .clickable(onClick = onClick)
            .testTag(tag),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(CircleShape)
                .background(Brush.verticalGradient(listOf(Color(0xFFFFE57F), Color(0xFFD4921A))))
                .border(2.dp, IvoryCream.copy(alpha = 0.85f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDesc,
                tint = Color(0xFF6B3A0A),
                modifier = Modifier.size(26.dp),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun InGameChatDialog(
    history: List<Pair<Boolean, String>>,
    opponentName: String,
    onSend: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var draft by remember { mutableStateOf("") }
    val quickReplies = listOf(
        "Nice shot!",
        "Good luck!",
        "Well played!",
        "Oops!",
        "Wow!",
        "Hurry up!",
        "Thanks!",
        "Rematch?",
    )

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = WalnutCard,
            border = BorderStroke(2.dp, BrassBright),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Chat with $opponentName",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Black,
                        color = BrassBright,
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Close", tint = IvoryCream)
                    }
                }

                // Recent conversation strip
                if (history.isNotEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.Black.copy(alpha = 0.25f))
                            .padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        history.takeLast(4).forEach { (isMe, msg) ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = if (isMe) Arrangement.End else Arrangement.Start,
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (isMe) BrassGold else WalnutCardElevated,
                                ) {
                                    Text(
                                        text = msg,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isMe) EspressoBg else IvoryCream,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                }

                // Quick preset messages
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    quickReplies.forEach { msg ->
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = WalnutCardElevated,
                            border = BorderStroke(1.dp, BrassGold.copy(alpha = 0.55f)),
                            onClick = { onSend(msg) },
                            modifier = Modifier.heightIn(min = 38.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                                Text(msg, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = IvoryCream)
                            }
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                // Custom message typing input box + Send button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { if (it.length <= 60) draft = it },
                        placeholder = { Text("Type your message...", color = ParchmentMuted, fontSize = 13.sp) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = IvoryCream,
                            unfocusedTextColor = IvoryCream,
                            focusedBorderColor = BrassBright,
                            unfocusedBorderColor = BrassGold.copy(alpha = 0.5f),
                            cursorColor = BrassBright,
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("chat_custom_input"),
                    )
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Brush.verticalGradient(listOf(BrassBright, Color(0xFFC98A16))))
                            .clickable(enabled = draft.isNotBlank()) {
                                onSend(draft)
                                draft = ""
                            }
                            .testTag("chat_send_button"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Send",
                            tint = EspressoBg,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }
        }
    }
}
