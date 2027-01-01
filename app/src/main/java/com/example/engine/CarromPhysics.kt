package com.example.engine

import com.example.model.CoinType
import com.example.model.Disc
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt

object CarromGeometry {
    const val COIN_RADIUS = 0.029f
    const val STRIKER_RADIUS = 0.038f
    const val POCKET_VISUAL_RADIUS = 0.056f
    const val POCKET_CAPTURE_RADIUS = 0.053f
    const val POCKET_FUNNEL_RADIUS = 0.088f

    const val STRIKER_MIN_X = 0.21f
    const val STRIKER_MAX_X = 0.79f
    const val BASELINE_BOTTOM_Y = 0.818f
    const val BASELINE_TOP_Y = 0.182f

    const val MAX_PULL_DISTANCE = 0.24f
    const val CANCEL_PULL_DISTANCE = 0.032f
    const val BASE_LAUNCH_SPEED = 3.35f

    const val COIN_MASS = 1.0f
    const val STRIKER_MASS = 1.65f

    val POCKETS: List<Pair<Float, Float>> = listOf(
        0.044f to 0.044f,
        0.956f to 0.044f,
        0.044f to 0.956f,
        0.956f to 0.956f,
    )

    fun baselineYForPlayer(player: Int): Float =
        if (player == 0) BASELINE_BOTTOM_Y else BASELINE_TOP_Y

    fun isStrikerPositionClear(discs: List<Disc>, x: Float, y: Float): Boolean {
        return discs.none { d ->
            !d.pocketed && d.type != CoinType.STRIKER &&
                hypot(d.x - x, d.y - y) < (d.radius + STRIKER_RADIUS + 0.004f)
        }
    }

    fun findNearestClearStrikerX(discs: List<Disc>, desiredX: Float, y: Float): Float {
        val clamped = desiredX.coerceIn(STRIKER_MIN_X, STRIKER_MAX_X)
        if (isStrikerPositionClear(discs, clamped, y)) return clamped
        val step = 0.015f
        for (i in 1..40) {
            val left = (clamped - i * step).coerceAtLeast(STRIKER_MIN_X)
            if (isStrikerPositionClear(discs, left, y)) return left
            val right = (clamped + i * step).coerceAtMost(STRIKER_MAX_X)
            if (isStrikerPositionClear(discs, right, y)) return right
        }
        return clamped
    }
}

data class PhysicsStepResult(
    val discs: List<Disc>,
    val newlyPocketed: List<CoinType>,
    val pocketEvents: List<Pair<Float, Float>>,
    val collisionEvents: List<Triple<Float, Float, Float>>, // x, y, intensity (0..1)
    val anyMoving: Boolean,
)

data class AimPrediction(
    val endX: Float,
    val endY: Float,
    val hitDisc: Disc?,
    val deflectionDirX: Float,
    val deflectionDirY: Float,
    val bounceEndX: Float?,
    val bounceEndY: Float?,
)

object CarromPhysics {
    private const val SUB_STEPS = 12
    private const val DISC_RESTITUTION = 0.89f
    private const val WALL_RESTITUTION = 0.78f
    private const val LINEAR_DRAG = 1.65f
    private const val COULOMB_FRICTION = 0.42f
    private const val STOP_SPEED = 0.018f
    private const val STRIKER_ID = 100

    fun createInitialRack(includeQueen: Boolean = true): List<Disc> {
        val discs = mutableListOf<Disc>()
        var nextId = 1
        val cx = 0.5f
        val cy = 0.5f
        val r = CarromGeometry.COIN_RADIUS
        val innerDist = r * 2.08f
        val outerDist = r * 4.10f

        // Center Queen (omitted in Disc Pool mode)
        if (includeQueen) {
            discs.add(
                Disc(
                    id = nextId++,
                    type = CoinType.QUEEN,
                    x = cx,
                    y = cy,
                    radius = r,
                    mass = CarromGeometry.COIN_MASS,
                )
            )
        }

        // Inner hexagon ring (6 coins: 3 white, 3 black alternating)
        for (i in 0 until 6) {
            val angle = (i * 60.0 - 90.0) * PI / 180.0
            val type = if (i % 2 == 0) CoinType.WHITE else CoinType.BLACK
            discs.add(
                Disc(
                    id = nextId++,
                    type = type,
                    x = cx + (cos(angle) * innerDist).toFloat(),
                    y = cy + (sin(angle) * innerDist).toFloat(),
                    radius = r,
                    mass = CarromGeometry.COIN_MASS,
                )
            )
        }

        // Outer ring (12 coins: 6 white, 6 black in classic alternating carrom star)
        for (i in 0 until 12) {
            val angle = (i * 30.0 - 90.0) * PI / 180.0
            val dist = if (i % 2 == 0) outerDist else outerDist * 0.91f
            val type = if (i % 2 == 0) CoinType.WHITE else CoinType.BLACK
            discs.add(
                Disc(
                    id = nextId++,
                    type = type,
                    x = cx + (cos(angle) * dist).toFloat(),
                    y = cy + (sin(angle) * dist).toFloat(),
                    radius = r,
                    mass = CarromGeometry.COIN_MASS,
                )
            )
        }

        // Striker for bottom player
        discs.add(createStriker(player = 0, x = 0.5f))
        return discs
    }

    fun createStriker(player: Int, x: Float): Disc = Disc(
        id = STRIKER_ID,
        type = CoinType.STRIKER,
        x = x.coerceIn(CarromGeometry.STRIKER_MIN_X, CarromGeometry.STRIKER_MAX_X),
        y = CarromGeometry.baselineYForPlayer(player),
        radius = CarromGeometry.STRIKER_RADIUS,
        mass = CarromGeometry.STRIKER_MASS,
    )

    fun placeStriker(discs: List<Disc>, player: Int, x: Float): List<Disc> {
        val clampedX = x.coerceIn(CarromGeometry.STRIKER_MIN_X, CarromGeometry.STRIKER_MAX_X)
        val y = CarromGeometry.baselineYForPlayer(player)
        val existing = discs.any { it.type == CoinType.STRIKER }
        return if (existing) {
            discs.map {
                if (it.type == CoinType.STRIKER) {
                    it.copy(
                        x = clampedX,
                        y = y,
                        vx = 0f,
                        vy = 0f,
                        pocketed = false,
                        pocketProgress = 0f,
                    )
                } else it
            }
        } else {
            discs + createStriker(player, clampedX)
        }
    }

    fun returnCoinToCenter(discs: List<Disc>, type: CoinType): List<Disc> {
        var placedX = 0.5f
        var placedY = 0.5f
        val r = CarromGeometry.COIN_RADIUS
        var found = isPointFree(discs, placedX, placedY, r)
        if (!found) {
            outer@ for (ring in 1..10) {
                val dist = ring * r * 1.45f
                for (deg in 0 until 360 step 30) {
                    val rad = deg * PI / 180.0
                    val tx = (0.5f + cos(rad).toFloat() * dist).coerceIn(0.14f, 0.86f)
                    val ty = (0.5f + sin(rad).toFloat() * dist).coerceIn(0.14f, 0.86f)
                    if (isPointFree(discs, tx, ty, r)) {
                        placedX = tx
                        placedY = ty
                        found = true
                        break@outer
                    }
                }
            }
        }
        val nextId = (discs.maxOfOrNull { it.id } ?: 1) + 1
        return discs + Disc(
            id = if (type == CoinType.QUEEN) 1 else nextId,
            type = type,
            x = placedX,
            y = placedY,
            radius = r,
            mass = CarromGeometry.COIN_MASS,
        )
    }

    private fun isPointFree(discs: List<Disc>, x: Float, y: Float, radius: Float): Boolean {
        return discs.none { d ->
            !d.pocketed && hypot(d.x - x, d.y - y) < (d.radius + radius + 0.005f)
        }
    }

    fun launchStriker(
        discs: List<Disc>,
        dirX: Float,
        dirY: Float,
        powerFraction: Float,
        powerBonus: Float = 0f,
    ): List<Disc> {
        val len = hypot(dirX, dirY)
        if (len < 1e-4f) return discs
        val nx = dirX / len
        val ny = dirY / len
        val speed = CarromGeometry.BASE_LAUNCH_SPEED * (1f + powerBonus) *
            (0.28f + 0.72f * powerFraction.coerceIn(0f, 1f))
        return discs.map { d ->
            if (d.type == CoinType.STRIKER) {
                d.copy(vx = nx * speed, vy = ny * speed, pocketed = false, pocketProgress = 0f)
            } else d
        }
    }

    fun step(inputDiscs: List<Disc>, dtRaw: Float): PhysicsStepResult {
        val dt = dtRaw.coerceIn(0.001f, 0.032f)
        val subDt = dt / SUB_STEPS
        val working = inputDiscs.map { it.copy() }.toMutableList()
        val newlyPocketed = mutableListOf<CoinType>()
        val pocketEvents = mutableListOf<Pair<Float, Float>>()
        val collisionEvents = mutableListOf<Triple<Float, Float, Float>>()
        var maxCollisionLogged = 0

        for (stepIdx in 0 until SUB_STEPS) {
            // 1. Advance positions & apply wood friction + corner funnel
            for (i in working.indices) {
                val d = working[i]
                if (d.pocketed) continue

                var nx = d.x + d.vx * subDt
                var ny = d.y + d.vy * subDt
                var nvx = d.vx
                var nvy = d.vy

                val speed = hypot(nvx, nvy)
                if (speed > 0f) {
                    val dragFactor = (1f - LINEAR_DRAG * subDt).coerceAtLeast(0f)
                    val newSpeed = (speed * dragFactor - COULOMB_FRICTION * subDt).coerceAtLeast(0f)
                    if (newSpeed < STOP_SPEED && speed < 0.14f) {
                        nvx = 0f
                        nvy = 0f
                    } else {
                        val scale = newSpeed / speed
                        nvx *= scale
                        nvy *= scale
                    }
                }

                // Pocket funnel & capture check
                var captured = false
                for ((px, py) in CarromGeometry.POCKETS) {
                    val dx = px - nx
                    val dy = py - ny
                    val dist = hypot(dx, dy)
                    if (dist < CarromGeometry.POCKET_CAPTURE_RADIUS) {
                        working[i] = d.copy(
                            x = nx,
                            y = ny,
                            vx = 0f,
                            vy = 0f,
                            pocketed = true,
                            pocketProgress = 0.01f,
                            targetPocketX = px,
                            targetPocketY = py,
                        )
                        newlyPocketed.add(d.type)
                        pocketEvents.add(px to py)
                        captured = true
                        break
                    } else if (dist < CarromGeometry.POCKET_FUNNEL_RADIUS && hypot(nvx, nvy) < 1.35f) {
                        val pull = (1f - dist / CarromGeometry.POCKET_FUNNEL_RADIUS) * 0.95f * subDt
                        nvx += (dx / dist) * pull * 4.5f
                        nvy += (dy / dist) * pull * 4.5f
                    }
                }
                if (captured) continue

                // Rail bounce (leave room near pockets so corner entry stays open)
                val minCoord = d.radius
                val maxCoord = 1f - d.radius
                val nearCornerY = ny < 0.095f || ny > 0.905f
                val nearCornerX = nx < 0.095f || nx > 0.905f

                if (nx < minCoord && !nearCornerY) {
                    nx = minCoord
                    if (abs(nvx) > 0.25f && maxCollisionLogged < 4) {
                        collisionEvents.add(Triple(nx, ny, (abs(nvx) / 2.6f).coerceIn(0.15f, 1f)))
                        maxCollisionLogged++
                    }
                    nvx = abs(nvx) * WALL_RESTITUTION
                } else if (nx > maxCoord && !nearCornerY) {
                    nx = maxCoord
                    if (abs(nvx) > 0.25f && maxCollisionLogged < 4) {
                        collisionEvents.add(Triple(nx, ny, (abs(nvx) / 2.6f).coerceIn(0.15f, 1f)))
                        maxCollisionLogged++
                    }
                    nvx = -abs(nvx) * WALL_RESTITUTION
                } else {
                    nx = nx.coerceIn(0.012f, 0.988f)
                }

                if (ny < minCoord && !nearCornerX) {
                    ny = minCoord
                    if (abs(nvy) > 0.25f && maxCollisionLogged < 4) {
                        collisionEvents.add(Triple(nx, ny, (abs(nvy) / 2.6f).coerceIn(0.15f, 1f)))
                        maxCollisionLogged++
                    }
                    nvy = abs(nvy) * WALL_RESTITUTION
                } else if (ny > maxCoord && !nearCornerX) {
                    ny = maxCoord
                    if (abs(nvy) > 0.25f && maxCollisionLogged < 4) {
                        collisionEvents.add(Triple(nx, ny, (abs(nvy) / 2.6f).coerceIn(0.15f, 1f)))
                        maxCollisionLogged++
                    }
                    nvy = -abs(nvy) * WALL_RESTITUTION
                } else {
                    ny = ny.coerceIn(0.012f, 0.988f)
                }

                working[i] = d.copy(x = nx, y = ny, vx = nvx, vy = nvy)
            }

            // 2. Pairwise elastic disc collisions
            for (i in 0 until working.size) {
                var a = working[i]
                if (a.pocketed) continue
                for (j in i + 1 until working.size) {
                    val b = working[j]
                    if (b.pocketed) continue

                    val dx = b.x - a.x
                    val dy = b.y - a.y
                    val distSq = dx * dx + dy * dy
                    val minDist = a.radius + b.radius
                    if (distSq < minDist * minDist && distSq > 1e-8f) {
                        val dist = sqrt(distSq)
                        val nx = dx / dist
                        val ny = dy / dist

                        // Positional correction to prevent overlap/sticking
                        val overlap = minDist - dist
                        val totalMass = a.mass + b.mass
                        val corrA = overlap * (b.mass / totalMass)
                        val corrB = overlap * (a.mass / totalMass)

                        val ax = a.x - nx * corrA
                        val ay = a.y - ny * corrA
                        val bx = b.x + nx * corrB
                        val by = b.y + ny * corrB

                        // Impulse along collision normal
                        val rvx = b.vx - a.vx
                        val rvy = b.vy - a.vy
                        val velAlongNormal = rvx * nx + rvy * ny

                        var avx = a.vx
                        var avy = a.vy
                        var bvx = b.vx
                        var bvy = b.vy

                        if (velAlongNormal < 0f) {
                            val jImpulse = -(1f + DISC_RESTITUTION) * velAlongNormal / (1f / a.mass + 1f / b.mass)
                            val ix = jImpulse * nx
                            val iy = jImpulse * ny
                            avx -= ix / a.mass
                            avy -= iy / a.mass
                            bvx += ix / b.mass
                            bvy += iy / b.mass

                            val impactSpeed = abs(velAlongNormal)
                            if (impactSpeed > 0.14f && maxCollisionLogged < 5) {
                                val midX = (a.x + b.x) * 0.5f
                                val midY = (a.y + b.y) * 0.5f
                                collisionEvents.add(
                                    Triple(midX, midY, (impactSpeed / 2.2f).coerceIn(0.12f, 1f))
                                )
                                maxCollisionLogged++
                            }
                        }

                        a = a.copy(x = ax, y = ay, vx = avx, vy = avy)
                        working[i] = a
                        working[j] = b.copy(x = bx, y = by, vx = bvx, vy = bvy)
                    }
                }
            }
        }

        // Advance pocket sink animation
        for (i in working.indices) {
            val d = working[i]
            if (d.pocketed && d.pocketProgress < 1f) {
                val p = (d.pocketProgress + dt * 4.4f).coerceAtMost(1f)
                val sx = d.x + (d.targetPocketX - d.x) * (dt * 12f).coerceAtMost(1f)
                val sy = d.y + (d.targetPocketY - d.y) * (dt * 12f).coerceAtMost(1f)
                working[i] = d.copy(x = sx, y = sy, pocketProgress = p)
            }
        }

        val anyMoving = working.any { d ->
            (!d.pocketed && (abs(d.vx) > STOP_SPEED || abs(d.vy) > STOP_SPEED)) ||
                (d.pocketed && d.pocketProgress < 1f)
        }

        return PhysicsStepResult(
            discs = working,
            newlyPocketed = newlyPocketed,
            pocketEvents = pocketEvents,
            collisionEvents = collisionEvents,
            anyMoving = anyMoving,
        )
    }

    /**
     * Sweeps a circle of striker radius along (dirX, dirY) to compute a crisp
     * predictive aim line, ghost impact disc, and target deflection vector.
     */
    fun predictAim(
        discs: List<Disc>,
        startX: Float,
        startY: Float,
        dirX: Float,
        dirY: Float,
        maxLength: Float = 0.72f,
    ): AimPrediction {
        val len = hypot(dirX, dirY)
        if (len < 1e-4f) return AimPrediction(startX, startY, null, 0f, 0f, null, null)
        val nx = dirX / len
        val ny = dirY / len

        var closestT = maxLength
        var hitDisc: Disc? = null
        var hitNormalX = 0f
        var hitNormalY = 0f

        for (d in discs) {
            if (d.pocketed || d.type == CoinType.STRIKER) continue
            val combinedR = CarromGeometry.STRIKER_RADIUS + d.radius
            val fx = startX - d.x
            val fy = startY - d.y
            val b = 2f * (fx * nx + fy * ny)
            val c = (fx * fx + fy * fy) - combinedR * combinedR
            val discr = b * b - 4f * c
            if (discr >= 0f) {
                val t = (-b - sqrt(discr)) * 0.5f
                if (t in 0.001f..closestT) {
                    closestT = t
                    hitDisc = d
                    val cx = startX + nx * t
                    val cy = startY + ny * t
                    val hx = d.x - cx
                    val hy = d.y - cy
                    val hLen = hypot(hx, hy).coerceAtLeast(1e-4f)
                    hitNormalX = hx / hLen
                    hitNormalY = hy / hLen
                }
            }
        }

        // Check rail bounce if no disc was hit first
        val r = CarromGeometry.STRIKER_RADIUS
        var hitWallX = Float.POSITIVE_INFINITY
        var hitWallY = Float.POSITIVE_INFINITY
        if (nx > 1e-4f) hitWallX = (1f - r - startX) / nx
        else if (nx < -1e-4f) hitWallX = (r - startX) / nx
        if (ny > 1e-4f) hitWallY = (1f - r - startY) / ny
        else if (ny < -1e-4f) hitWallY = (r - startY) / ny

        val wallT = minOf(hitWallX, hitWallY).coerceAtLeast(0.01f)
        if (hitDisc == null && wallT < closestT) {
            val endX = startX + nx * wallT
            val endY = startY + ny * wallT
            val refX = if (hitWallX < hitWallY) -nx else nx
            val refY = if (hitWallX < hitWallY) ny else -ny
            val bounceLen = 0.22f
            return AimPrediction(
                endX = endX,
                endY = endY,
                hitDisc = null,
                deflectionDirX = 0f,
                deflectionDirY = 0f,
                bounceEndX = (endX + refX * bounceLen).coerceIn(r, 1f - r),
                bounceEndY = (endY + refY * bounceLen).coerceIn(r, 1f - r),
            )
        }

        return AimPrediction(
            endX = startX + nx * closestT,
            endY = startY + ny * closestT,
            hitDisc = hitDisc,
            deflectionDirX = hitNormalX,
            deflectionDirY = hitNormalY,
            bounceEndX = null,
            bounceEndY = null,
        )
    }
}
