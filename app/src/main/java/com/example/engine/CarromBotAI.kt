package com.example.engine

import com.example.model.BotDifficulty
import com.example.model.CoinType
import com.example.model.Disc
import com.example.model.RuleStyle
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

data class BotShot(
    val strikerX: Float,
    val dirX: Float,
    val dirY: Float,
    val power: Float, // 0..1
)

/**
 * Geometric ghost-ball Carrom bot.
 * Evaluates target coins against all 4 corner pockets, checks line-of-sight
 * clearance along both the coin->pocket path and striker->ghost path, and
 * injects controlled inaccuracy based on [BotDifficulty].
 */
object CarromBotAI {
    fun chooseShot(
        discs: List<Disc>,
        ruleStyle: RuleStyle,
        difficulty: BotDifficulty,
        botHasPendingQueen: Boolean,
    ): BotShot {
        val botY = CarromGeometry.baselineYForPlayer(player = 1)
        val aliveCoins = discs.filter { !it.pocketed && it.type != CoinType.STRIKER }
        if (aliveCoins.isEmpty()) {
            return BotShot(0.5f, 0f, 1f, 0.5f)
        }

        val candidates = when (ruleStyle) {
            RuleStyle.DISC_POOL -> {
                val blacks = aliveCoins.filter { it.type == CoinType.BLACK }
                blacks.ifEmpty { aliveCoins }
            }
            RuleStyle.CARROM -> {
                val blacks = aliveCoins.filter { it.type == CoinType.BLACK }
                val queen = aliveCoins.filter { it.type == CoinType.QUEEN }
                when {
                    botHasPendingQueen && blacks.isNotEmpty() -> blacks
                    queen.isNotEmpty() && blacks.size <= 5 -> queen + blacks
                    blacks.isNotEmpty() -> blacks
                    else -> aliveCoins
                }
            }
            RuleStyle.FREESTYLE -> {
                val queen = aliveCoins.filter { it.type == CoinType.QUEEN }
                if (botHasPendingQueen) {
                    aliveCoins.filter { it.type != CoinType.QUEEN }.ifEmpty { aliveCoins }
                } else {
                    queen + aliveCoins.filter { it.type == CoinType.WHITE } +
                        aliveCoins.filter { it.type == CoinType.BLACK }
                }
            }
        }

        val candidateXs = listOf(0.24f, 0.34f, 0.44f, 0.50f, 0.56f, 0.66f, 0.76f)
        var bestScore = Float.NEGATIVE_INFINITY
        var bestShot: BotShot? = null

        for (coin in candidates) {
            val typeWeight = when (coin.type) {
                CoinType.QUEEN -> 1.38f
                CoinType.WHITE -> if (ruleStyle == RuleStyle.FREESTYLE) 1.22f else 0.7f
                CoinType.BLACK -> 1.15f
                CoinType.STRIKER -> 0f
            }

            for ((px, py) in CarromGeometry.POCKETS) {
                val cpx = px - coin.x
                val cpy = py - coin.y
                val coinToPocketDist = hypot(cpx, cpy)
                if (coinToPocketDist < 0.03f) continue
                val cpnx = cpx / coinToPocketDist
                val cpny = cpy / coinToPocketDist

                // Ghost striker position at moment of impact
                val touchDist = CarromGeometry.STRIKER_RADIUS + CarromGeometry.COIN_RADIUS
                val ghostX = coin.x - cpnx * touchDist
                val ghostY = coin.y - cpny * touchDist

                // Check coin-to-pocket corridor clear
                val pocketClear = isSegmentClear(
                    discs = aliveCoins,
                    excludeId = coin.id,
                    x1 = coin.x,
                    y1 = coin.y,
                    x2 = px,
                    y2 = py,
                    radius = CarromGeometry.COIN_RADIUS * 1.9f,
                )

                for (sx in candidateXs) {
                    if (!CarromGeometry.isStrikerPositionClear(discs, sx, botY)) continue

                    val sgx = ghostX - sx
                    val sgy = ghostY - botY
                    val strikerDist = hypot(sgx, sgy)
                    if (strikerDist < 0.05f) continue
                    val sgnx = sgx / strikerDist
                    val sgny = sgy / strikerDist

                    // Alignment dot between striker velocity and coin->pocket vector
                    val dot = sgnx * cpnx + sgny * cpny
                    if (dot < 0.28f) continue // Skip extreme impossible back-cuts

                    val strikerClear = isSegmentClear(
                        discs = aliveCoins,
                        excludeId = coin.id,
                        x1 = sx,
                        y1 = botY,
                        x2 = ghostX,
                        y2 = ghostY,
                        radius = CarromGeometry.STRIKER_RADIUS + CarromGeometry.COIN_RADIUS * 0.72f,
                    )

                    val clearBonus = (if (pocketClear) 2.1f else -0.6f) +
                        (if (strikerClear) 1.9f else -0.8f)
                    val distancePenalty = strikerDist * 0.9f + coinToPocketDist * 1.15f
                    val score = typeWeight * (dot * 3.1f + clearBonus) - distancePenalty

                    if (score > bestScore) {
                        bestScore = score
                        val power = (0.48f + (strikerDist + coinToPocketDist) * 0.42f + (1f - dot) * 0.14f)
                            .coerceIn(0.42f, 0.94f)
                        bestShot = BotShot(sx, sgnx, sgny, power)
                    }
                }
            }
        }

        // Fallback: smash straight toward nearest target coin
        val chosen = bestShot ?: run {
            val target = candidates.minByOrNull { abs(it.y - botY) } ?: aliveCoins.first()
            val sx = CarromGeometry.findNearestClearStrikerX(discs, target.x.coerceIn(0.24f, 0.76f), botY)
            val dx = target.x - sx
            val dy = target.y - botY
            val len = hypot(dx, dy).coerceAtLeast(0.01f)
            BotShot(sx, dx / len, dy / len, 0.78f)
        }

        // Apply human-like aim & power spread per difficulty
        val angleJitterRad = when (difficulty) {
            BotDifficulty.EASY -> (Random.nextFloat() - 0.5f) * 0.22f
            BotDifficulty.MEDIUM -> (Random.nextFloat() - 0.5f) * 0.085f
            BotDifficulty.HARD -> (Random.nextFloat() - 0.5f) * 0.025f
        }
        val powerJitter = when (difficulty) {
            BotDifficulty.EASY -> (Random.nextFloat() - 0.5f) * 0.24f
            BotDifficulty.MEDIUM -> (Random.nextFloat() - 0.5f) * 0.10f
            BotDifficulty.HARD -> (Random.nextFloat() - 0.5f) * 0.04f
        }
        val ca = cos(angleJitterRad)
        val sa = sin(angleJitterRad)
        val rx = chosen.dirX * ca - chosen.dirY * sa
        val ry = chosen.dirX * sa + chosen.dirY * ca
        return BotShot(
            strikerX = chosen.strikerX,
            dirX = rx,
            dirY = ry,
            power = (chosen.power + powerJitter).coerceIn(0.35f, 0.98f),
        )
    }

    private fun isSegmentClear(
        discs: List<Disc>,
        excludeId: Int,
        x1: Float,
        y1: Float,
        x2: Float,
        y2: Float,
        radius: Float,
    ): Boolean {
        val dx = x2 - x1
        val dy = y2 - y1
        val lenSq = dx * dx + dy * dy
        if (lenSq < 1e-6f) return true
        for (d in discs) {
            if (d.id == excludeId || d.pocketed) continue
            val t = (((d.x - x1) * dx + (d.y - y1) * dy) / lenSq).coerceIn(0f, 1f)
            val px = x1 + t * dx
            val py = y1 + t * dy
            if (hypot(d.x - px, d.y - py) < radius) return false
        }
        return true
    }
}
