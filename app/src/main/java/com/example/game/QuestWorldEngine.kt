package com.example.game

import androidx.compose.runtime.Immutable
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Normalized 2D world geometry matching the exact composition of the reference screenshot:
 * - Starting cliff on bottom left with Start -> sign and wildflowers
 * - 3 ascending stepping-stone floating grassy islands
 * - Grand floating castle island at top right
 * - Decorative lower-right mossy ledge behind Jump button
 * All coordinates are expressed in [0f..1f] world space (mapped responsively to any Canvas size).
 */
@Immutable
data class PlatformDef(
    val id: String,
    val left: Float,
    val right: Float,
    val topY: Float,
    val rockDepth: Float,
    val isCliff: Boolean = false,
    val isCastleIsland: Boolean = false,
    val unlockThreshold: Int = 0, // visual milestone hint (players can jump freely!)
)

@Immutable
data class StarCoinDef(
    val id: String,
    val x: Float,
    val y: Float,
)

@Immutable
data class FlowerDef(
    val x: Float,
    val y: Float,
    val isPink: Boolean,
    val scale: Float = 1f,
)

data class PlayerPhysicsState(
    var x: Float,
    var y: Float, // feet Y in normalized [0..1]
    var vx: Float = 0f,
    var vy: Float = 0f,
    var facingRight: Boolean = true,
    var grounded: Boolean = true,
    var coyoteTimer: Float = 0f,
    var jumpBufferTimer: Float = 0f,
    var walkAnimPhase: Float = 0f,
    var jumpHeld: Boolean = false,
)

data class WorldParticle(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var life: Float,
    var maxLife: Float,
    var size: Float,
    val kind: ParticleKind,
)

enum class ParticleKind {
    DUST,
    STAR_GOLD,
    SPARKLE_PINK,
    SPARKLE_BLUE,
    SPARKLE_CYAN,
}

data class FloatingPopup(
    var x: Float,
    var y: Float,
    var life: Float,
    var maxLife: Float,
    val text: String,
    val isGold: Boolean = true,
)

object QuestWorldLayout {
    val startCliff = PlatformDef(
        id = "start_cliff",
        left = 0.0f,
        right = 0.425f,
        topY = 0.775f,
        rockDepth = 0.28f,
        isCliff = true,
    )

    val island1 = PlatformDef(
        id = "island_1",
        left = 0.398f,
        right = 0.525f,
        topY = 0.692f,
        rockDepth = 0.112f,
        unlockThreshold = 1,
    )

    val island2 = PlatformDef(
        id = "island_2",
        left = 0.476f,
        right = 0.608f,
        topY = 0.588f,
        rockDepth = 0.105f,
        unlockThreshold = 2,
    )

    val island3 = PlatformDef(
        id = "island_3",
        left = 0.570f,
        right = 0.703f,
        topY = 0.486f,
        rockDepth = 0.105f,
        unlockThreshold = 3,
    )

    val castleIsland = PlatformDef(
        id = "castle_island",
        left = 0.660f,
        right = 0.908f,
        topY = 0.386f,
        rockDepth = 0.168f,
        isCastleIsland = true,
        unlockThreshold = 4,
    )

    val lowerRightLedgeA = PlatformDef(
        id = "right_ledge_a",
        left = 0.575f,
        right = 0.840f,
        topY = 0.916f,
        rockDepth = 0.12f,
        isCliff = true,
    )

    val lowerRightLedgeB = PlatformDef(
        id = "right_ledge_b",
        left = 0.818f,
        right = 1.00f,
        topY = 0.865f,
        rockDepth = 0.18f,
        isCliff = true,
    )

    val allPlatforms: List<PlatformDef> = listOf(
        lowerRightLedgeA,
        lowerRightLedgeB,
        startCliff,
        island1,
        island2,
        island3,
        castleIsland,
    )

    val floatingIslands: List<PlatformDef> = listOf(
        island1,
        island2,
        island3,
        castleIsland,
    )

    // 4 embossed golden star coins matching the exact reference screenshot positions
    val starCoins: List<StarCoinDef> = listOf(
        StarCoinDef("coin_0", x = 0.443f, y = 0.648f),
        StarCoinDef("coin_1", x = 0.526f, y = 0.542f),
        StarCoinDef("coin_2", x = 0.627f, y = 0.441f),
        StarCoinDef("coin_3", x = 0.710f, y = 0.340f),
    )

    // Wildflowers dotting the grassy cliffs and floating islands
    val flowers: List<FlowerDef> = listOf(
        FlowerDef(0.062f, 0.775f, isPink = true, scale = 0.9f),
        FlowerDef(0.090f, 0.775f, isPink = true, scale = 1.05f),
        FlowerDef(0.112f, 0.775f, isPink = false, scale = 0.8f),
        FlowerDef(0.228f, 0.775f, isPink = false, scale = 0.85f),
        FlowerDef(0.568f, 0.588f, isPink = true, scale = 0.95f),
        FlowerDef(0.665f, 0.916f, isPink = false, scale = 1.15f),
        FlowerDef(0.684f, 0.916f, isPink = true, scale = 1.35f),
    )

    // Start wooden signpost
    const val SIGN_X = 0.182f
    const val SIGN_Y = 0.775f

    // Castle footprint on top-right floating island
    const val CASTLE_CENTER_X = 0.812f
    const val CASTLE_BOTTOM_Y = 0.388f
    const val CASTLE_PORTAL_X = 0.812f
    const val CASTLE_PORTAL_Y = 0.340f

    // Starting spawn coordinates (matching P1 & P2 in screenshot)
    const val P1_START_X = 0.286f
    const val P1_START_Y = 0.775f
    const val P2_START_X = 0.360f
    const val P2_START_Y = 0.775f

    // Physics constants tuned for joyful, snappy, forgiving island-hopping
    const val GRAVITY = 1.85f
    const val MOVE_ACCEL = 1.80f
    const val MOVE_FRICTION = 2.40f
    const val MAX_SPEED_X = 0.225f
    const val JUMP_VELOCITY = -0.685f
    const val CELEBRATE_HOP_VELOCITY = -0.44f
    const val COYOTE_TIME = 0.14f
    const val JUMP_BUFFER_TIME = 0.14f
    const val PLAYER_HALF_WIDTH = 0.015f
}

class QuestWorldSimulation {
    val p1 = PlayerPhysicsState(QuestWorldLayout.P1_START_X, QuestWorldLayout.P1_START_Y, facingRight = true)
    val p2 = PlayerPhysicsState(QuestWorldLayout.P2_START_X, QuestWorldLayout.P2_START_Y, facingRight = true)
    val particles = mutableListOf<WorldParticle>()
    val popups = mutableListOf<FloatingPopup>()

    var worldTime: Float = 0f
    private var stepDustCooldown = 0f
    private var lastSyncedX = -1f
    private var lastSyncedY = -1f
    private var syncTimer = 0f
    private var portalTriggerCooldown = 0f

    // Remote interpolation targets when another real player is connected
    var remoteTargetX: Float? = null
    var remoteTargetY: Float? = null

    fun step(
        dtRaw: Float,
        controlP1: Boolean,
        moveLeft: Boolean,
        moveRight: Boolean,
        jumpPressedThisFrame: Boolean,
        collectedCoins: Set<String>,
        isTwoPlayerOnline: Boolean,
        onJump: () -> Unit,
        onLand: () -> Unit,
        onCoinCollected: (String) -> Unit,
        onCastlePortalReached: () -> Unit,
        onSyncPosition: (Float, Float) -> Unit,
    ) {
        val dt = dtRaw.coerceIn(0.001f, 0.05f)
        worldTime += dt
        if (portalTriggerCooldown > 0f) portalTriggerCooldown -= dt
        if (stepDustCooldown > 0f) stepDustCooldown -= dt

        val active = if (controlP1) p1 else p2
        val passive = if (controlP1) p2 else p1

        if (jumpPressedThisFrame) {
            active.jumpBufferTimer = QuestWorldLayout.JUMP_BUFFER_TIME
        }

        // Update active player physics
        stepPlayer(
            player = active,
            dt = dt,
            dirInput = (if (moveRight) 1f else 0f) - (if (moveLeft) 1f else 0f),
            onJump = {
                spawnDustBurst(active.x, active.y, count = 5)
                onJump()
            },
            onLand = {
                spawnDustBurst(active.x, active.y, count = 4)
                onLand()
            },
        )

        // Running dust puffs
        if (active.grounded && abs(active.vx) > 0.08f && stepDustCooldown <= 0f) {
            stepDustCooldown = 0.22f
            particles.add(
                WorldParticle(
                    x = active.x - (if (active.facingRight) 0.012f else -0.012f),
                    y = active.y - 0.004f,
                    vx = -active.vx * 0.15f + (Random.nextFloat() - 0.5f) * 0.01f,
                    vy = -0.02f - Random.nextFloat() * 0.02f,
                    life = 0f,
                    maxLife = 0.35f,
                    size = 3.2f,
                    kind = ParticleKind.DUST,
                )
            )
        }

        // Update passive player (either smooth remote Firestore interpolation or gentle physics if Pass & Play)
        if (isTwoPlayerOnline && remoteTargetX != null && remoteTargetY != null) {
            val tx = remoteTargetX!!
            val ty = remoteTargetY!!
            val dx = tx - passive.x
            val dy = ty - passive.y
            if (abs(dx) > 0.003f) {
                passive.facingRight = dx > 0f
                passive.walkAnimPhase += dt * 9f
            } else {
                passive.walkAnimPhase = 0f
            }
            passive.x += dx * (dt * 8f).coerceAtMost(1f)
            passive.y += dy * (dt * 8f).coerceAtMost(1f)
            passive.grounded = abs(dy) < 0.01f
        } else {
            stepPlayer(passive, dt, dirInput = 0f, onJump = {}, onLand = {})
        }

        // Check floating golden star coin pickups
        for (coin in QuestWorldLayout.starCoins) {
            if (coin.id in collectedCoins) continue
            val dx = active.x - coin.x
            val dy = (active.y - 0.042f) - coin.y
            if (dx * dx + dy * dy < 0.036f * 0.036f) {
                spawnStarBurst(coin.x, coin.y, ParticleKind.STAR_GOLD, count = 14)
                popups.add(
                    FloatingPopup(
                        x = coin.x,
                        y = coin.y - 0.02f,
                        life = 0f,
                        maxLife = 1.15f,
                        text = "+5 ★",
                        isGold = true,
                    )
                )
                onCoinCollected(coin.id)
            }
        }

        // Check Castle Portal arrival
        val pdx = active.x - QuestWorldLayout.CASTLE_PORTAL_X
        val pdy = (active.y - 0.03f) - QuestWorldLayout.CASTLE_PORTAL_Y
        if (pdx * pdx + pdy * pdy < 0.042f * 0.042f && portalTriggerCooldown <= 0f) {
            portalTriggerCooldown = 3.5f
            onCastlePortalReached()
        }

        // Debounced cloud position sync (every 0.65s when moved meaningfully)
        syncTimer += dt
        if (syncTimer >= 0.65f) {
            val moved = abs(active.x - lastSyncedX) > 0.018f || abs(active.y - lastSyncedY) > 0.018f
            if (moved && active.grounded) {
                lastSyncedX = active.x
                lastSyncedY = active.y
                syncTimer = 0f
                onSyncPosition(active.x, active.y)
            }
        }

        // Advance particles
        val pIter = particles.iterator()
        while (pIter.hasNext()) {
            val p = pIter.next()
            p.life += dt
            if (p.life >= p.maxLife) {
                pIter.remove()
            } else {
                p.x += p.vx * dt
                p.y += p.vy * dt
                if (p.kind != ParticleKind.DUST) {
                    p.vy += 0.24f * dt
                }
            }
        }

        // Advance floating popups
        val popIter = popups.iterator()
        while (popIter.hasNext()) {
            val pop = popIter.next()
            pop.life += dt
            if (pop.life >= pop.maxLife) {
                popIter.remove()
            } else {
                pop.y -= 0.045f * dt
            }
        }
    }

    private fun stepPlayer(
        player: PlayerPhysicsState,
        dt: Float,
        dirInput: Float,
        onJump: () -> Unit,
        onLand: () -> Unit,
    ) {
        val wasGrounded = player.grounded

        // Horizontal movement
        if (dirInput != 0f) {
            player.facingRight = dirInput > 0f
            player.vx = (player.vx + dirInput * QuestWorldLayout.MOVE_ACCEL * dt)
                .coerceIn(-QuestWorldLayout.MAX_SPEED_X, QuestWorldLayout.MAX_SPEED_X)
            if (player.grounded) {
                player.walkAnimPhase += dt * 11f
            }
        } else {
            val decel = QuestWorldLayout.MOVE_FRICTION * dt
            player.vx = when {
                player.vx > decel -> player.vx - decel
                player.vx < -decel -> player.vx + decel
                else -> 0f
            }
            if (player.grounded && abs(player.vx) < 0.01f) {
                player.walkAnimPhase = 0f
            }
        }

        // Coyote time & jump buffer
        if (player.grounded) {
            player.coyoteTimer = QuestWorldLayout.COYOTE_TIME
        } else if (player.coyoteTimer > 0f) {
            player.coyoteTimer -= dt
        }
        if (player.jumpBufferTimer > 0f) {
            player.jumpBufferTimer -= dt
        }

        if (player.jumpBufferTimer > 0f && player.coyoteTimer > 0f) {
            player.vy = QuestWorldLayout.JUMP_VELOCITY
            player.grounded = false
            player.coyoteTimer = 0f
            player.jumpBufferTimer = 0f
            onJump()
        }

        // Apply gravity
        val prevY = player.y
        player.vy = (player.vy + QuestWorldLayout.GRAVITY * dt).coerceAtMost(1.25f)
        player.x = (player.x + player.vx * dt).coerceIn(0.03f, 0.96f)
        player.y += player.vy * dt

        // One-way top platform collision (allows jumping smoothly UP through floating islands!)
        var landedPlatform: PlatformDef? = null
        if (player.vy >= 0f) {
            for (plat in QuestWorldLayout.allPlatforms) {
                val withinX = (player.x + QuestWorldLayout.PLAYER_HALF_WIDTH) >= plat.left &&
                    (player.x - QuestWorldLayout.PLAYER_HALF_WIDTH) <= plat.right
                if (withinX && prevY <= plat.topY + 0.018f && player.y >= plat.topY) {
                    if (landedPlatform == null || plat.topY < landedPlatform.topY) {
                        landedPlatform = plat
                    }
                }
            }
        }

        if (landedPlatform != null) {
            player.y = landedPlatform.topY
            player.vy = 0f
            player.grounded = true
            if (!wasGrounded) {
                onLand()
            }
        } else {
            player.grounded = false
        }

        // Safety respawn if player falls off bottom edge of sky world
        if (player.y > 1.12f) {
            player.x = if (player === p1) QuestWorldLayout.P1_START_X else QuestWorldLayout.P2_START_X
            player.y = QuestWorldLayout.P1_START_Y - 0.06f
            player.vx = 0f
            player.vy = 0f
            spawnStarBurst(player.x, player.y, ParticleKind.SPARKLE_CYAN, count = 10)
        }
    }

    fun triggerTaskCelebrate(isP1: Boolean, rewardText: String) {
        val target = if (isP1) p1 else p2
        if (target.grounded) {
            target.vy = QuestWorldLayout.CELEBRATE_HOP_VELOCITY
            target.grounded = false
        }
        val kind = if (isP1) ParticleKind.SPARKLE_PINK else ParticleKind.SPARKLE_BLUE
        spawnStarBurst(target.x, target.y - 0.05f, ParticleKind.STAR_GOLD, count = 10)
        spawnStarBurst(target.x, target.y - 0.05f, kind, count = 8)
        popups.add(
            FloatingPopup(
                x = target.x,
                y = target.y - 0.095f,
                life = 0f,
                maxLife = 1.35f,
                text = rewardText,
                isGold = true,
            )
        )
    }

    fun triggerVictoryFireworks() {
        val centers = listOf(
            QuestWorldLayout.CASTLE_CENTER_X - 0.06f to 0.24f,
            QuestWorldLayout.CASTLE_CENTER_X to 0.18f,
            QuestWorldLayout.CASTLE_CENTER_X + 0.06f to 0.25f,
        )
        centers.forEachIndexed { idx, (cx, cy) ->
            val kind = when (idx % 3) {
                0 -> ParticleKind.STAR_GOLD
                1 -> ParticleKind.SPARKLE_PINK
                else -> ParticleKind.SPARKLE_CYAN
            }
            spawnStarBurst(cx, cy, kind, count = 18)
        }
    }

    fun resetPositions() {
        p1.x = QuestWorldLayout.P1_START_X
        p1.y = QuestWorldLayout.P1_START_Y
        p1.vx = 0f
        p1.vy = 0f
        p1.grounded = true
        p1.facingRight = true

        p2.x = QuestWorldLayout.P2_START_X
        p2.y = QuestWorldLayout.P2_START_Y
        p2.vx = 0f
        p2.vy = 0f
        p2.grounded = true
        p2.facingRight = true

        lastSyncedX = -1f
        lastSyncedY = -1f
        spawnStarBurst(p1.x, p1.y - 0.04f, ParticleKind.SPARKLE_PINK, 8)
        spawnStarBurst(p2.x, p2.y - 0.04f, ParticleKind.SPARKLE_BLUE, 8)
    }

    fun spawnDustBurst(x: Float, y: Float, count: Int) {
        repeat(count) {
            val angle = -Math.PI * (0.15 + Random.nextDouble() * 0.7)
            val speed = 0.025f + Random.nextFloat() * 0.045f
            particles.add(
                WorldParticle(
                    x = x + (Random.nextFloat() - 0.5f) * 0.016f,
                    y = y - 0.002f,
                    vx = (cos(angle) * speed).toFloat(),
                    vy = (sin(angle) * speed * 0.55).toFloat(),
                    life = 0f,
                    maxLife = 0.28f + Random.nextFloat() * 0.15f,
                    size = 2.8f + Random.nextFloat() * 2.2f,
                    kind = ParticleKind.DUST,
                )
            )
        }
    }

    fun spawnStarBurst(x: Float, y: Float, kind: ParticleKind, count: Int) {
        repeat(count) {
            val angle = Random.nextDouble() * Math.PI * 2.0
            val speed = 0.04f + Random.nextFloat() * 0.11f
            particles.add(
                WorldParticle(
                    x = x,
                    y = y,
                    vx = (cos(angle) * speed).toFloat(),
                    vy = (sin(angle) * speed - 0.05).toFloat(),
                    life = 0f,
                    maxLife = 0.55f + Random.nextFloat() * 0.45f,
                    size = 3.2f + Random.nextFloat() * 3.0f,
                    kind = kind,
                )
            )
        }
    }
}
