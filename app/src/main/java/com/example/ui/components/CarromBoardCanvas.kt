package com.example.ui.components

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import com.example.engine.CarromGeometry
import com.example.engine.CarromPhysics
import com.example.model.BoardTheme
import com.example.model.CoinType
import com.example.model.Disc
import com.example.model.GameMatchState
import com.example.model.GameMode
import com.example.model.StrikerCatalog
import com.example.model.StrikerSkin
import com.example.model.TurnPhase
import com.example.ui.theme.AimGuideGold
import com.example.ui.theme.BrassBright
import com.example.ui.theme.BrassGold
import com.example.ui.theme.CoinBlackCenter
import com.example.ui.theme.CoinBlackEdge
import com.example.ui.theme.CoinQueenCenter
import com.example.ui.theme.CoinQueenEdge
import com.example.ui.theme.CoinWhiteCenter
import com.example.ui.theme.CoinWhiteEdge
import com.example.ui.theme.FoulRed
import com.example.ui.theme.IvoryCream
import com.example.ui.theme.PocketRim
import com.example.ui.theme.PocketWell
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

private const val FRAME_RATIO = 0.068f // Outer rosewood frame thickness relative to total widget width

@Composable
fun CarromBoardCanvas(
    state: GameMatchState,
    boardTheme: BoardTheme,
    equippedStriker: StrikerSkin,
    aimGuideEnabled: Boolean,
    onBeginDrag: (Float, Float) -> Unit,
    onUpdateDrag: (Float, Float) -> Unit,
    onReleaseDrag: () -> Unit,
    onCancelDrag: () -> Unit,
    onQuickSlideStriker: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val pulseTransition = rememberInfiniteTransition(label = "striker_pulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Reverse),
        label = "pulse_alpha",
    )

    val botStriker = StrikerCatalog.byId("royal_compass")
    val flipView = state.mode == GameMode.ONLINE_MULTIPLAYER && state.myPlayerIndex == 1
    val canInteract = state.phase == TurnPhase.AIMING && !state.paused &&
        (state.mode != GameMode.ONLINE_MULTIPLAYER || state.currentPlayer == state.myPlayerIndex)

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .pointerInput(state.phase, state.paused, state.currentPlayer, state.isStrikerBlocked, flipView, canInteract) {
                if (!canInteract) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val totalSize = size.width.toFloat().coerceAtLeast(1f)
                    val pad = totalSize * FRAME_RATIO
                    val playSize = (totalSize - pad * 2f).coerceAtLeast(1f)

                    fun toBoard(offset: Offset): Pair<Float, Float> {
                        val rawX = (offset.x - pad) / playSize
                        val rawY = (offset.y - pad) / playSize
                        return if (flipView) (1f - rawX) to (1f - rawY) else rawX to rawY
                    }

                    val (bx, by) = toBoard(down.position)
                    val striker = state.discs.firstOrNull { it.type == CoinType.STRIKER }
                    val distToStriker = if (striker != null) hypot(bx - striker.x, by - striker.y) else 1f
                    val baselineY = CarromGeometry.baselineYForPlayer(state.currentPlayer)
                    val onBaselineStrip = kotlin.math.abs(by - baselineY) < 0.095f && distToStriker > 0.13f

                    if (onBaselineStrip) {
                        onQuickSlideStriker(bx)
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) break
                            val (mx, _) = toBoard(change.position)
                            onQuickSlideStriker(mx)
                            change.consume()
                        }
                    } else if (distToStriker <= 0.15f) {
                        onBeginDrag(bx, by)
                        down.consume()
                        var completed = false
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) {
                                onReleaseDrag()
                                completed = true
                                break
                            }
                            val (mx, my) = toBoard(change.position)
                            onUpdateDrag(mx, my)
                            change.consume()
                        }
                        if (!completed) onCancelDrag()
                    }
                }
            },
    ) {
        val total = size.minDimension
        val originX = (size.width - total) * 0.5f
        val originY = (size.height - total) * 0.5f
        val pad = total * FRAME_RATIO
        val playSize = total - pad * 2f
        val boardTopLeft = Offset(originX + pad, originY + pad)

        fun toScreen(bx: Float, by: Float): Offset {
            val dx = if (flipView) 1f - bx else bx
            val dy = if (flipView) 1f - by else by
            return Offset(boardTopLeft.x + dx * playSize, boardTopLeft.y + dy * playSize)
        }

        // 1. Outer arena-themed hardwood frame & brass corner caps
        drawBoardFrame(originX, originY, total, pad, boardTheme)

        // 2. Playing surface wood base + grain + warm vignette
        drawPlayingSurface(boardTopLeft, playSize, boardTheme)

        // 3. Corner pockets (brass rim + themed felt collar + deep well)
        drawPockets(::toScreen, playSize, boardTheme)

        // 4. Traditional Indian carrom markings & central lotus mandala
        drawCarromMarkings(boardTopLeft, playSize, ::toScreen, boardTheme)

        // 5. Predictive aim line & sling (below discs except striker)
        val isAimVisible = state.isDraggingAim &&
            (state.phase == TurnPhase.AIMING || state.phase == TurnPhase.BOT_THINKING)
        val showGuide = isAimVisible && (aimGuideEnabled || state.phase == TurnPhase.BOT_THINKING)

        if (isAimVisible) {
            val pullDx = state.aimStartX - state.aimPullX
            val pullDy = state.aimStartY - state.aimPullY
            val pullDist = hypot(pullDx, pullDy)
            val powerFraction = ((pullDist - CarromGeometry.CANCEL_PULL_DISTANCE) /
                (CarromGeometry.MAX_PULL_DISTANCE - CarromGeometry.CANCEL_PULL_DISTANCE))
                .coerceIn(0f, 1f)
            val sCenter = toScreen(state.aimStartX, state.aimStartY)
            val pCenter = toScreen(state.aimPullX, state.aimPullY)

            // Cancel zone ring
            drawCircle(
                color = if (pullDist < CarromGeometry.CANCEL_PULL_DISTANCE) FoulRed.copy(alpha = 0.6f)
                else IvoryCream.copy(alpha = 0.3f),
                radius = CarromGeometry.CANCEL_PULL_DISTANCE * playSize,
                center = sCenter,
                style = Stroke(width = 2f),
            )

            // Miniclip-style dotted power tension ring
            if (pullDist >= CarromGeometry.CANCEL_PULL_DISTANCE) {
                val powerColor = Color(
                    red = 1f,
                    green = (0.85f - 0.55f * powerFraction).coerceIn(0f, 1f),
                    blue = (0.15f * (1f - powerFraction)).coerceIn(0f, 1f),
                )
                val isInfernoEquipped = state.currentPlayer == state.myPlayerIndex &&
                    equippedStriker.id == "inferno_max"
                val ringRadius = (0.12f + powerFraction * 0.14f) * playSize
                drawCircle(
                    color = if (isInfernoEquipped && powerFraction >= 0.65f) {
                        Color(0xFFFF3D00).copy(alpha = 0.85f)
                    } else {
                        Color.Black.copy(alpha = 0.55f)
                    },
                    radius = ringRadius,
                    center = sCenter,
                    style = Stroke(
                        width = if (isInfernoEquipped && powerFraction >= 0.65f) 5.5f else 3.5f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 10f)),
                    ),
                )
                if (isInfernoEquipped && powerFraction >= 0.65f) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFFFFEA00).copy(alpha = 0.35f * powerFraction),
                                Color(0xFFFF3D00).copy(alpha = 0.25f * powerFraction),
                                Color.Transparent,
                            ),
                            center = sCenter,
                            radius = ringRadius * 1.15f,
                        ),
                        radius = ringRadius * 1.15f,
                        center = sCenter,
                    )
                }

                // Dark dotted pull-back line behind striker
                drawLine(
                    color = Color.Black.copy(alpha = 0.55f),
                    start = sCenter,
                    end = pCenter,
                    strokeWidth = 7f,
                    cap = StrokeCap.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 12f)),
                )

                // Tapered fiery orange-yellow aim arrow pointing forward
                val ddx = if (flipView) -pullDx else pullDx
                val ddy = if (flipView) -pullDy else pullDy
                val dirLen = hypot(ddx, ddy).coerceAtLeast(1e-4f)
                val ux = ddx / dirLen
                val uy = ddy / dirLen
                val arrowLen = (0.09f + powerFraction * 0.19f) * playSize
                val perpX = -uy
                val perpY = ux
                val baseHalfW = 7f + powerFraction * 5f
                val headStart = Offset(sCenter.x + ux * (arrowLen * 0.72f), sCenter.y + uy * (arrowLen * 0.72f))
                val tip = Offset(sCenter.x + ux * arrowLen, sCenter.y + uy * arrowLen)

                val shaftPath = Path().apply {
                    moveTo(sCenter.x + perpX * (baseHalfW * 0.55f), sCenter.y + perpY * (baseHalfW * 0.55f))
                    lineTo(sCenter.x - perpX * (baseHalfW * 0.55f), sCenter.y - perpY * (baseHalfW * 0.55f))
                    lineTo(headStart.x - perpX * baseHalfW, headStart.y - perpY * baseHalfW)
                    lineTo(headStart.x + perpX * baseHalfW, headStart.y + perpY * baseHalfW)
                    close()
                }
                drawPath(
                    path = shaftPath,
                    brush = Brush.linearGradient(
                        colors = listOf(Color(0xFFDC2626), Color(0xFFF97316), Color(0xFFFDE047)),
                        start = sCenter,
                        end = tip,
                    ),
                )
                val headPath = Path().apply {
                    moveTo(headStart.x + perpX * (baseHalfW * 2.1f), headStart.y + perpY * (baseHalfW * 2.1f))
                    lineTo(tip.x, tip.y)
                    lineTo(headStart.x - perpX * (baseHalfW * 2.1f), headStart.y - perpY * (baseHalfW * 2.1f))
                    close()
                }
                drawPath(headPath, color = powerColor)

                if (showGuide) {
                    val activeAimBonus = if (state.currentPlayer == state.myPlayerIndex) equippedStriker.aimBonus else 0.12f
                    val guideMaxLen = 0.56f + activeAimBonus * 0.85f
                    val pred = CarromPhysics.predictAim(
                        discs = state.discs,
                        startX = state.aimStartX,
                        startY = state.aimStartY,
                        dirX = pullDx,
                        dirY = pullDy,
                        maxLength = guideMaxLen,
                    )
                    val endPx = toScreen(pred.endX, pred.endY)
                    drawLine(
                        color = Color.White.copy(alpha = 0.92f),
                        start = tip,
                        end = endPx,
                        strokeWidth = 4.5f,
                        cap = StrokeCap.Round,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(2f, 14f)),
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.72f),
                        radius = CarromGeometry.STRIKER_RADIUS * playSize,
                        center = endPx,
                        style = Stroke(width = 2.6f),
                    )
                    if (pred.hitDisc != null) {
                        val hitCenter = toScreen(pred.hitDisc.x, pred.hitDisc.y)
                        val defEnd = toScreen(
                            pred.hitDisc.x + pred.deflectionDirX * 0.19f,
                            pred.hitDisc.y + pred.deflectionDirY * 0.19f,
                        )
                        drawLine(
                            color = BrassBright,
                            start = hitCenter,
                            end = defEnd,
                            strokeWidth = 4f,
                            cap = StrokeCap.Round,
                        )
                        drawCircle(BrassBright, radius = 6f, center = defEnd)
                    } else if (pred.bounceEndX != null && pred.bounceEndY != null) {
                        drawLine(
                            color = AimGuideGold.copy(alpha = 0.6f),
                            start = endPx,
                            end = toScreen(pred.bounceEndX, pred.bounceEndY),
                            strokeWidth = 3f,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 12f)),
                        )
                    }
                }
            }
        }

        // 6. Active striker turn halo
        val strikerDisc = state.discs.firstOrNull { it.type == CoinType.STRIKER }
        if (strikerDisc != null && !strikerDisc.pocketed && state.phase == TurnPhase.AIMING) {
            val sc = toScreen(strikerDisc.x, strikerDisc.y)
            val haloColor = if (state.isStrikerBlocked) FoulRed else BrassGold
            drawCircle(
                color = haloColor.copy(alpha = pulseAlpha * 0.65f),
                radius = strikerDisc.radius * playSize * 1.42f,
                center = sc,
                style = Stroke(width = if (state.isStrikerBlocked) 5f else 3.5f),
            )
        }

        // 7. Render discs (pocketed animating ones first so they sit under active discs)
        val sortedDiscs = state.discs.sortedBy { if (it.pocketed) 0 else if (it.type == CoinType.STRIKER) 2 else 1 }
        for (d in sortedDiscs) {
            if (d.pocketed && d.pocketProgress >= 1f) continue
            val scale = if (d.pocketed) (1f - d.pocketProgress * 0.68f) else 1f
            val alpha = if (d.pocketed) (1f - d.pocketProgress * 0.85f) else 1f
            val center = toScreen(d.x, d.y)
            val radius = d.radius * playSize * scale

            if (d.type == CoinType.STRIKER) {
                val skin = if (state.currentPlayer == state.myPlayerIndex) equippedStriker else botStriker
                drawStrikerDisc(center, radius, skin)
                if (state.isStrikerBlocked && state.phase == TurnPhase.AIMING) {
                    drawCircle(
                        color = FoulRed.copy(alpha = 0.55f),
                        radius = radius,
                        center = center,
                    )
                }
            } else {
                drawCarromCoin(center, radius, d.type, alpha)
            }
        }

        // 8. Collision sparks & pocket ripples
        for (fx in state.effects) {
            val progress = (fx.age / fx.maxAge).coerceIn(0f, 1f)
            val pos = toScreen(fx.x, fx.y)
            val tint = Color(fx.tintHex).copy(alpha = 1f - progress)
            val r = (if (fx.isPocket) 0.045f + progress * 0.085f else 0.012f + progress * 0.042f) * playSize
            drawCircle(
                color = tint,
                radius = r,
                center = pos,
                style = Stroke(width = (1f - progress) * (if (fx.isPocket) 7f else 4f)),
            )
            if (fx.isPocket) {
                for (k in 0 until 6) {
                    val a = (k * PI / 3.0 + progress * 0.8).toFloat()
                    val dist = r * 0.9f
                    drawCircle(
                        color = tint,
                        radius = (1f - progress) * 5.5f,
                        center = Offset(pos.x + cos(a) * dist, pos.y + sin(a) * dist),
                    )
                }
            }
        }

        // 9. Floating callouts (+20, +10, Queen!, Foul!)
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            textSize = (playSize * 0.056f).coerceIn(24f, 44f)
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val shadowPaint = Paint(textPaint).apply {
            color = Color.Black.copy(alpha = 0.85f).toArgb()
        }
        for (callout in state.callouts) {
            val progress = (callout.age / callout.maxAge).coerceIn(0f, 1f)
            val alpha = (1f - progress * progress).coerceIn(0f, 1f)
            val pos = toScreen(callout.x, callout.y)
            textPaint.color = (if (callout.isPositive) BrassBright else FoulRed)
                .copy(alpha = alpha).toArgb()
            shadowPaint.color = Color.Black.copy(alpha = alpha * 0.75f).toArgb()
            drawContext.canvas.nativeCanvas.drawText(callout.text, pos.x + 2f, pos.y + 3f, shadowPaint)
            drawContext.canvas.nativeCanvas.drawText(callout.text, pos.x, pos.y, textPaint)
        }
    }
}

private fun DrawScope.drawBoardFrame(
    originX: Float,
    originY: Float,
    total: Float,
    pad: Float,
    theme: BoardTheme,
) {
    val corner = total * 0.058f
    drawRoundRect(
        brush = Brush.linearGradient(
            colors = listOf(Color(theme.frameHighlightHex), Color(theme.frameMidHex), Color(theme.frameDarkHex)),
            start = Offset(originX, originY),
            end = Offset(originX + total, originY + total),
        ),
        topLeft = Offset(originX, originY),
        size = Size(total, total),
        cornerRadius = CornerRadius(corner, corner),
    )
    drawRoundRect(
        color = BrassGold.copy(alpha = 0.55f),
        topLeft = Offset(originX + 3f, originY + 3f),
        size = Size(total - 6f, total - 6f),
        cornerRadius = CornerRadius(corner - 2f, corner - 2f),
        style = Stroke(width = 3f),
    )
    // Bright glowing Miniclip-style Golden Corner L-Brackets
    val bracketLen = total * 0.19f
    val bracketStroke = pad * 0.34f
    val bColor = Brush.linearGradient(listOf(Color(0xFFFFEA8A), Color(0xFFF59E0B)))
    // Top-left
    drawLine(bColor, Offset(originX + 8f, originY + bracketLen), Offset(originX + 8f, originY + corner * 0.65f), bracketStroke, StrokeCap.Round)
    drawLine(bColor, Offset(originX + corner * 0.65f, originY + 8f), Offset(originX + bracketLen, originY + 8f), bracketStroke, StrokeCap.Round)
    // Top-right
    drawLine(bColor, Offset(originX + total - 8f, originY + bracketLen), Offset(originX + total - 8f, originY + corner * 0.65f), bracketStroke, StrokeCap.Round)
    drawLine(bColor, Offset(originX + total - corner * 0.65f, originY + 8f), Offset(originX + total - bracketLen, originY + 8f), bracketStroke, StrokeCap.Round)
    // Bottom-left
    drawLine(bColor, Offset(originX + 8f, originY + total - bracketLen), Offset(originX + 8f, originY + total - corner * 0.65f), bracketStroke, StrokeCap.Round)
    drawLine(bColor, Offset(originX + corner * 0.65f, originY + total - 8f), Offset(originX + bracketLen, originY + total - 8f), bracketStroke, StrokeCap.Round)
    // Bottom-right
    drawLine(bColor, Offset(originX + total - 8f, originY + total - bracketLen), Offset(originX + total - 8f, originY + total - corner * 0.65f), bracketStroke, StrokeCap.Round)
    drawLine(bColor, Offset(originX + total - corner * 0.65f, originY + total - 8f), Offset(originX + total - bracketLen, originY + total - 8f), bracketStroke, StrokeCap.Round)

    drawRoundRect(
        color = Color.Black.copy(alpha = 0.58f),
        topLeft = Offset(originX + pad - 3f, originY + pad - 3f),
        size = Size(total - pad * 2f + 6f, total - pad * 2f + 6f),
        cornerRadius = CornerRadius(total * 0.025f, total * 0.025f),
    )
}

private fun DrawScope.drawPlayingSurface(topLeft: Offset, playSize: Float, theme: BoardTheme) {
    val radius = CornerRadius(playSize * 0.022f, playSize * 0.022f)
    drawRoundRect(
        brush = Brush.radialGradient(
            colors = listOf(Color(theme.surfaceLightHex), Color(theme.surfaceMidHex), Color(theme.surfaceGrainHex)),
            center = Offset(topLeft.x + playSize * 0.5f, topLeft.y + playSize * 0.46f),
            radius = playSize * 0.78f,
        ),
        topLeft = topLeft,
        size = Size(playSize, playSize),
        cornerRadius = radius,
    )
    val grainColor = Color(theme.frameMidHex)
    val grainLines = 22
    for (i in 1 until grainLines) {
        val y = topLeft.y + (playSize * i / grainLines)
        val alpha = if (i % 3 == 0) 0.11f else 0.05f
        drawLine(
            color = grainColor.copy(alpha = alpha),
            start = Offset(topLeft.x + 8f, y),
            end = Offset(topLeft.x + playSize - 8f, y),
            strokeWidth = if (i % 4 == 0) 2.2f else 1.1f,
        )
    }
}

private fun DrawScope.drawPockets(toScreen: (Float, Float) -> Offset, playSize: Float, theme: BoardTheme) {
    val r = CarromGeometry.POCKET_VISUAL_RADIUS * playSize
    val collar = Color(theme.pocketCollarHex)
    for ((px, py) in CarromGeometry.POCKETS) {
        val c = toScreen(px, py)
        drawCircle(PocketRim.copy(alpha = 0.88f), radius = r * 1.11f, center = c)
        drawCircle(collar.copy(alpha = 0.90f), radius = r * 1.01f, center = c)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color.Black, PocketWell, Color(0xFF1F1610)),
                center = c,
                radius = r * 0.92f,
            ),
            radius = r * 0.90f,
            center = c,
        )
    }
}

private fun DrawScope.drawCarromMarkings(
    topLeft: Offset,
    playSize: Float,
    toScreen: (Float, Float) -> Offset,
    theme: BoardTheme,
) {
    val ink = Color(theme.inkHex).copy(alpha = 0.80f)
    val accent = Color(theme.accentHex)
    val frameMid = Color(theme.frameMidHex)
    val fine = (playSize * 0.0032f).coerceAtLeast(1.4f)
    val bold = (playSize * 0.0055f).coerceAtLeast(2.2f)
    val center = toScreen(0.5f, 0.5f)

    val outerRose = playSize * 0.145f
    drawCircle(ink, radius = outerRose, center = center, style = Stroke(bold))
    drawCircle(accent.copy(alpha = 0.25f), radius = outerRose * 0.91f, center = center)
    drawCircle(ink, radius = outerRose * 0.86f, center = center, style = Stroke(fine))

    val petals = 8
    for (i in 0 until petals) {
        val angle = (i * 2.0 * PI / petals).toFloat()
        val tip = Offset(center.x + cos(angle) * outerRose * 0.84f, center.y + sin(angle) * outerRose * 0.84f)
        val left = Offset(
            center.x + cos(angle - 0.22f) * outerRose * 0.42f,
            center.y + sin(angle - 0.22f) * outerRose * 0.42f,
        )
        val right = Offset(
            center.x + cos(angle + 0.22f) * outerRose * 0.42f,
            center.y + sin(angle + 0.22f) * outerRose * 0.42f,
        )
        val petal = Path().apply {
            moveTo(center.x, center.y)
            lineTo(left.x, left.y)
            lineTo(tip.x, tip.y)
            lineTo(right.x, right.y)
            close()
        }
        drawPath(
            path = petal,
            color = if (i % 2 == 0) frameMid.copy(alpha = 0.42f) else accent.copy(alpha = 0.48f),
        )
        drawPath(petal, color = ink, style = Stroke(fine * 0.8f))
    }

    drawCircle(accent.copy(alpha = 0.92f), radius = CarromGeometry.COIN_RADIUS * playSize * 0.98f, center = center)
    drawCircle(BrassGold.copy(alpha = 0.88f), radius = CarromGeometry.COIN_RADIUS * playSize * 0.98f, center = center, style = Stroke(fine))

    val baseStart = 0.21f
    val baseEnd = 0.79f
    val halfGap = 0.025f
    val circleR = 0.025f * playSize

    listOf(CarromGeometry.BASELINE_BOTTOM_Y, CarromGeometry.BASELINE_TOP_Y).forEach { by ->
        drawLine(ink, toScreen(baseStart, by - halfGap), toScreen(baseEnd, by - halfGap), strokeWidth = bold)
        drawLine(ink, toScreen(baseStart, by + halfGap), toScreen(baseEnd, by + halfGap), strokeWidth = fine)
        listOf(baseStart, baseEnd).forEach { bx ->
            val c = toScreen(bx, by)
            drawCircle(accent.copy(alpha = 0.88f), radius = circleR, center = c)
            drawCircle(ink, radius = circleR, center = c, style = Stroke(bold))
            drawCircle(BrassGold.copy(alpha = 0.78f), radius = circleR * 0.45f, center = c, style = Stroke(fine * 0.8f))
        }
    }

    listOf(0.182f, 0.818f).forEach { bx ->
        drawLine(ink.copy(alpha = 0.52f), toScreen(bx - halfGap, baseStart), toScreen(bx - halfGap, baseEnd), strokeWidth = fine)
        drawLine(ink.copy(alpha = 0.52f), toScreen(bx + halfGap, baseStart), toScreen(bx + halfGap, baseEnd), strokeWidth = fine)
        listOf(baseStart, baseEnd).forEach { by ->
            val c = toScreen(bx, by)
            drawCircle(accent.copy(alpha = 0.68f), radius = circleR * 0.9f, center = c)
            drawCircle(ink.copy(alpha = 0.68f), radius = circleR * 0.9f, center = c, style = Stroke(fine))
        }
    }

    val arrows = listOf(
        Pair(0.36f to 0.36f, 0.135f to 0.135f),
        Pair(0.64f to 0.36f, 0.865f to 0.135f),
        Pair(0.36f to 0.64f, 0.135f to 0.865f),
        Pair(0.64f to 0.64f, 0.865f to 0.865f),
    )
    arrows.forEach { (start, end) ->
        val s = toScreen(start.first, start.second)
        val e = toScreen(end.first, end.second)
        drawLine(ink.copy(alpha = 0.64f), s, e, strokeWidth = fine)
        val dx = e.x - s.x
        val dy = e.y - s.y
        val len = hypot(dx, dy).coerceAtLeast(1f)
        val ux = dx / len
        val uy = dy / len
        val head = playSize * 0.022f
        val leftWing = Offset(e.x - ux * head - uy * head * 0.55f, e.y - uy * head + ux * head * 0.55f)
        val rightWing = Offset(e.x - ux * head + uy * head * 0.55f, e.y - uy * head - ux * head * 0.55f)
        drawLine(ink.copy(alpha = 0.76f), e, leftWing, strokeWidth = fine)
        drawLine(ink.copy(alpha = 0.76f), e, rightWing, strokeWidth = fine)
    }
}

private fun DrawScope.drawCarromCoin(
    center: Offset,
    radius: Float,
    type: CoinType,
    alpha: Float,
) {
    val (inner, outer, groove) = when (type) {
        CoinType.WHITE -> Triple(CoinWhiteCenter, CoinWhiteEdge, Color(0xFFB39567))
        CoinType.BLACK -> Triple(CoinBlackCenter, CoinBlackEdge, Color(0xFF6B635E))
        CoinType.QUEEN -> Triple(CoinQueenCenter, CoinQueenEdge, Color(0xFFFDA4AF))
        CoinType.STRIKER -> Triple(CoinWhiteCenter, CoinWhiteEdge, BrassGold)
    }

    // Soft grounded shadow
    drawCircle(
        color = Color.Black.copy(alpha = 0.36f * alpha),
        radius = radius * 1.03f,
        center = Offset(center.x + radius * 0.12f, center.y + radius * 0.16f),
    )

    // Beveled wooden body
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(inner.copy(alpha = alpha), outer.copy(alpha = alpha)),
            center = Offset(center.x - radius * 0.25f, center.y - radius * 0.25f),
            radius = radius * 1.32f,
        ),
        radius = radius,
        center = center,
    )

    // Turned concentric rings (classic carrom disc texture)
    drawCircle(
        color = groove.copy(alpha = 0.58f * alpha),
        radius = radius * 0.76f,
        center = center,
        style = Stroke(width = radius * 0.10f),
    )
    drawCircle(
        color = groove.copy(alpha = 0.45f * alpha),
        radius = radius * 0.44f,
        center = center,
        style = Stroke(width = radius * 0.08f),
    )

    // Queen crown dot accent
    if (type == CoinType.QUEEN) {
        drawCircle(
            color = BrassBright.copy(alpha = 0.90f * alpha),
            radius = radius * 0.20f,
            center = center,
        )
    }

    // Subtle specular sheen
    drawCircle(
        color = Color.White.copy(alpha = (if (type == CoinType.BLACK) 0.20f else 0.34f) * alpha),
        radius = radius * 0.24f,
        center = Offset(center.x - radius * 0.28f, center.y - radius * 0.30f),
    )
}
