package com.example.game

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.example.R
import com.example.ui.theme.GrassHighlight
import com.example.ui.theme.GrassMid
import com.example.ui.theme.GrassShadow
import com.example.ui.theme.PlayerOnePink
import com.example.ui.theme.PlayerTwoBlue
import com.example.ui.theme.PortalCyan
import com.example.ui.theme.QuestGold
import com.example.ui.theme.QuestGoldBright
import com.example.ui.theme.RockDark
import com.example.ui.theme.RockLight
import com.example.ui.theme.RockMid
import com.example.ui.theme.RockOutline
import com.example.ui.theme.StarlightWhite
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin

private data class TwinkleStar(val x: Float, val y: Float, val phase: Float, val size: Float, val isDiamond: Boolean)

/**
 * Full-bleed pixel-art twilight sky world canvas.
 * Layers the generated pixel-art twilight sky behind crisp nearest-neighbor
 * mossy stone cliffs, ascending floating islands, wildflowers, wooden Start-> sign,
 * glowing fairy-tale castle, bobbing golden star coins, and animated P1 & P2 chibi sprites.
 */
@Composable
fun QuestWorldCanvas(
    simulation: QuestWorldSimulation,
    frameTick: Long,
    collectedCoins: Set<String>,
    completedTaskCount: Int,
    goalCount: Int,
    activeControlIsP1: Boolean,
    modifier: Modifier = Modifier,
) {
    val twinkleStars = remember {
        listOf(
            TwinkleStar(0.305f, 0.055f, 0.4f, 4.5f, true),
            TwinkleStar(0.338f, 0.042f, 1.8f, 5.5f, true),
            TwinkleStar(0.382f, 0.145f, 2.5f, 2.5f, false),
            TwinkleStar(0.656f, 0.068f, 0.9f, 8.5f, true),
            TwinkleStar(0.612f, 0.128f, 3.1f, 3.0f, false),
            TwinkleStar(0.718f, 0.215f, 1.2f, 5.0f, true),
            TwinkleStar(0.768f, 0.252f, 2.7f, 4.5f, true),
            TwinkleStar(0.900f, 0.195f, 0.6f, 4.0f, true),
            TwinkleStar(0.460f, 0.165f, 4.1f, 2.8f, false),
            TwinkleStar(0.555f, 0.210f, 2.0f, 3.2f, false),
            TwinkleStar(0.840f, 0.155f, 3.6f, 2.6f, false),
        )
    }

    val badgePaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isFakeBoldText = true
        }
    }
    val signPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            color = android.graphics.Color.parseColor("#FFF8EE")
        }
    }
    val signLabel = stringResource(R.string.sign_start)
    val p1Label = stringResource(R.string.player_tag_p1)
    val p2Label = stringResource(R.string.player_tag_p2)

    Box(modifier = modifier.fillMaxSize()) {
        // Layer 1: Pre-generated authentic 16-bit twilight sky + clouds + misty pine forest
        Image(
            painter = painterResource(id = R.drawable.img_twilight_sky_1796454732437),
            contentDescription = stringResource(R.string.cd_sky_background),
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )

        // Layer 2: Dynamic 60fps pixel-art world canvas
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Read frameTick so Compose invalidates draw on every animation frame
            @Suppress("UNUSED_VARIABLE")
            val tick = frameTick
            val w = size.width
            val h = size.height
            val t = simulation.worldTime
            val pxUnit = (minOf(w / 320f, h / 180f)).coerceAtLeast(2f)
            val portalPowered = completedTaskCount >= goalCount

            // Soft vignette boost on top corners so dark HUD cards pop cleanly
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0x38151032),
                        Color.Transparent,
                        Color(0x28130E2C),
                    )
                )
            )

            // Twinkling stars & diamond sparkles
            for (star in twinkleStars) {
                val pulse = (0.45f + 0.55f * sin(t * 2.6f + star.phase))
                val sx = star.x * w
                val sy = star.y * h
                val sr = star.size * (pxUnit / 3.2f) * (0.85f + 0.25f * pulse)
                if (star.isDiamond) {
                    drawDiamondSparkle(Offset(sx, sy), sr, StarlightWhite.copy(alpha = 0.85f * pulse))
                } else {
                    drawCircle(StarlightWhite.copy(alpha = 0.7f * pulse), radius = sr, center = Offset(sx, sy))
                }
            }

            // Vertical floating magic sparkle trails dropping under each floating island
            for ((idx, island) in QuestWorldLayout.floatingIslands.withIndex()) {
                val cx = (island.left + island.right) * 0.5f * w
                val baseY = (island.topY + island.rockDepth * 0.72f) * h
                val dotCount = if (island.isCastleIsland) 6 else 5
                for (d in 0 until dotCount) {
                    val drift = ((t * 16f + d * 19f + idx * 11f) % (dotCount * 19f))
                    val alpha = (1f - drift / (dotCount * 19f)).coerceIn(0f, 1f) * 0.65f
                    val dotX = cx + sin(t * 1.4f + d + idx) * (pxUnit * 2.2f)
                    val dotY = baseY + drift * (pxUnit * 0.38f)
                    if (dotY < h * 0.94f) {
                        drawRect(
                            color = Color(0xFFE9E2FF).copy(alpha = alpha),
                            topLeft = Offset(dotX, dotY),
                            size = Size(pxUnit * 1.1f, pxUnit * 1.1f),
                        )
                    }
                }
            }

            // Soft magic arc trail connecting start cliff -> islands -> castle
            drawMagicDottedTrail(w, h, t, pxUnit, completedTaskCount, goalCount)

            // Draw platforms & mossy pixel cliffs
            for (plat in QuestWorldLayout.allPlatforms) {
                drawPixelPlatform(plat, w, h, pxUnit, portalPowered && plat.isCastleIsland)
            }

            // Draw pixel wildflowers on cliffs & islands
            for (flower in QuestWorldLayout.flowers) {
                val sprite = if (flower.isPink) PixelSprites.flowerPink else PixelSprites.flowerLavender
                val fw = (sprite.width * pxUnit * 0.75f * flower.scale).roundToInt()
                val fh = (sprite.height * pxUnit * 0.75f * flower.scale).roundToInt()
                val sway = sin(t * 2.1f + flower.x * 12f) * pxUnit * 0.4f
                drawImage(
                    image = sprite,
                    dstOffset = IntOffset((flower.x * w - fw / 2f + sway).roundToInt(), (flower.y * h - fh + pxUnit).roundToInt()),
                    dstSize = IntSize(fw, fh),
                    filterQuality = FilterQuality.None,
                )
            }

            // Draw rustic wooden "Start ->" signpost on the starting cliff
            drawStartSignpost(
                cx = QuestWorldLayout.SIGN_X * w,
                groundY = QuestWorldLayout.SIGN_Y * h,
                px = pxUnit,
                label = signLabel,
                textPaint = signPaint,
            )

            // Draw Pastel Fairy-Tale Castle on the top-right floating island
            drawFairyCastle(
                cx = QuestWorldLayout.CASTLE_CENTER_X * w,
                bottomY = QuestWorldLayout.CASTLE_BOTTOM_Y * h,
                px = pxUnit,
                t = t,
                portalPowered = portalPowered,
            )

            // Draw bobbing glowing Golden Star Coins
            for ((idx, coin) in QuestWorldLayout.starCoins.withIndex()) {
                if (coin.id in collectedCoins) continue
                val bob = sin(t * 3.1f + idx * 1.25f) * (pxUnit * 1.8f)
                val cx = coin.x * w
                val cy = coin.y * h + bob
                val coinSize = (14.5f * pxUnit).roundToInt()

                // Warm radial golden halo
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            QuestGoldBright.copy(alpha = 0.48f),
                            QuestGold.copy(alpha = 0.16f),
                            Color.Transparent,
                        ),
                        center = Offset(cx, cy),
                        radius = coinSize * 0.95f,
                    ),
                    radius = coinSize * 0.95f,
                    center = Offset(cx, cy),
                )

                // Subtle 3D coin shimmer wobble
                val scaleX = 0.88f + 0.12f * sin(t * 2.6f + idx * 0.9f)
                withTransform({
                    scale(scaleX = scaleX, scaleY = 1f, pivot = Offset(cx, cy))
                }) {
                    drawImage(
                        image = PixelSprites.starCoin,
                        dstOffset = IntOffset((cx - coinSize / 2f).roundToInt(), (cy - coinSize / 2f).roundToInt()),
                        dstSize = IntSize(coinSize, coinSize),
                        filterQuality = FilterQuality.None,
                    )
                }
            }

            // Draw P2 (Friend) and P1 (You) animated chibi sprites (active player rendered on top)
            if (activeControlIsP1) {
                drawChibiPlayer(simulation.p2, isP1 = false, label = p2Label, isActive = false, w = w, h = h, px = pxUnit, t = t, badgePaint = badgePaint)
                drawChibiPlayer(simulation.p1, isP1 = true, label = p1Label, isActive = true, w = w, h = h, px = pxUnit, t = t, badgePaint = badgePaint)
            } else {
                drawChibiPlayer(simulation.p1, isP1 = true, label = p1Label, isActive = false, w = w, h = h, px = pxUnit, t = t, badgePaint = badgePaint)
                drawChibiPlayer(simulation.p2, isP1 = false, label = p2Label, isActive = true, w = w, h = h, px = pxUnit, t = t, badgePaint = badgePaint)
            }

            // Draw dust & starburst particles
            for (p in simulation.particles) {
                val frac = (p.life / p.maxLife).coerceIn(0f, 1f)
                val alpha = (1f - frac)
                val sx = p.x * w
                val sy = p.y * h
                val sr = p.size * (pxUnit / 3.0f) * (if (p.kind == ParticleKind.DUST) (0.7f + frac * 0.6f) else (1f - frac * 0.4f))
                when (p.kind) {
                    ParticleKind.DUST -> {
                        drawCircle(
                            color = StarlightWhite.copy(alpha = alpha * 0.72f),
                            radius = sr,
                            center = Offset(sx, sy),
                        )
                    }
                    ParticleKind.STAR_GOLD -> drawDiamondSparkle(Offset(sx, sy), sr * 1.4f, QuestGoldBright.copy(alpha = alpha))
                    ParticleKind.SPARKLE_PINK -> drawDiamondSparkle(Offset(sx, sy), sr * 1.3f, PlayerOnePink.copy(alpha = alpha))
                    ParticleKind.SPARKLE_BLUE -> drawDiamondSparkle(Offset(sx, sy), sr * 1.3f, PlayerTwoBlue.copy(alpha = alpha))
                    ParticleKind.SPARKLE_CYAN -> drawDiamondSparkle(Offset(sx, sy), sr * 1.35f, PortalCyan.copy(alpha = alpha))
                }
            }

            // Draw floating "+10 ★" / "+5 ★" popups
            for (pop in simulation.popups) {
                val frac = (pop.life / pop.maxLife).coerceIn(0f, 1f)
                val alpha = ((1f - frac) * 255).toInt().coerceIn(0, 255)
                drawIntoCanvas { canvas ->
                    badgePaint.textSize = pxUnit * 5.2f
                    badgePaint.color = android.graphics.Color.argb(alpha, 26, 17, 46)
                    badgePaint.style = Paint.Style.STROKE
                    badgePaint.strokeWidth = pxUnit * 1.2f
                    canvas.nativeCanvas.drawText(pop.text, pop.x * w, pop.y * h, badgePaint)

                    badgePaint.style = Paint.Style.FILL
                    badgePaint.color = if (pop.isGold) {
                        android.graphics.Color.argb(alpha, 255, 224, 102)
                    } else {
                        android.graphics.Color.argb(alpha, 255, 255, 255)
                    }
                    canvas.nativeCanvas.drawText(pop.text, pop.x * w, pop.y * h, badgePaint)
                }
            }
        }
    }
}

private fun DrawScope.drawDiamondSparkle(center: Offset, radius: Float, color: Color) {
    val path = Path().apply {
        moveTo(center.x, center.y - radius)
        lineTo(center.x + radius * 0.34f, center.y - radius * 0.34f)
        lineTo(center.x + radius, center.y)
        lineTo(center.x + radius * 0.34f, center.y + radius * 0.34f)
        lineTo(center.x, center.y + radius)
        lineTo(center.x - radius * 0.34f, center.y + radius * 0.34f)
        lineTo(center.x - radius, center.y)
        lineTo(center.x - radius * 0.34f, center.y - radius * 0.34f)
        close()
    }
    drawPath(path, color = color)
}

private fun DrawScope.drawMagicDottedTrail(
    w: Float,
    h: Float,
    t: Float,
    px: Float,
    completedCount: Int,
    goalCount: Int,
) {
    val waypoints = listOf(
        Offset(0.39f * w, 0.74f * h),
        Offset(0.46f * w, 0.65f * h),
        Offset(0.55f * w, 0.55f * h),
        Offset(0.64f * w, 0.45f * h),
        Offset(0.73f * w, 0.36f * h),
    )
    for (seg in 0 until waypoints.lastIndex) {
        val a = waypoints[seg]
        val b = waypoints[seg + 1]
        val lit = completedCount > seg || completedCount >= goalCount
        val steps = 4
        for (s in 1 until steps) {
            val f = s.toFloat() / steps
            val x = a.x + (b.x - a.x) * f
            val y = a.y + (b.y - a.y) * f - sin(f * PI).toFloat() * px * 5f
            val twinkle = 0.35f + 0.45f * sin(t * 3.2f - (seg * steps + s) * 0.6f)
            val color = if (lit) QuestGoldBright.copy(alpha = twinkle) else StarlightWhite.copy(alpha = twinkle * 0.5f)
            drawRect(
                color = color,
                topLeft = Offset(x, y),
                size = Size(px * (if (lit) 1.4f else 1.0f), px * (if (lit) 1.4f else 1.0f)),
            )
        }
    }
}

/**
 * Draws an authentic 16-bit pixel-shaded grassy & mossy twilight stone cliff or tapered floating island.
 */
private fun DrawScope.drawPixelPlatform(
    plat: PlatformDef,
    w: Float,
    h: Float,
    px: Float,
    glowGolden: Boolean,
) {
    val block = (px * 1.55f).coerceAtLeast(3f)
    val leftPx = plat.left * w
    val rightPx = plat.right * w
    val topPx = plat.topY * h
    val depthPx = plat.rockDepth * h
    val cols = ((rightPx - leftPx) / block).toInt().coerceAtLeast(4)
    val rows = (depthPx / block).toInt().coerceAtLeast(4)

    // Subtle soft glow under castle island when quest goal is complete
    if (glowGolden) {
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(PortalCyan.copy(alpha = 0.25f), Color.Transparent),
                center = Offset((leftPx + rightPx) / 2f, topPx + depthPx * 0.25f),
                radius = (rightPx - leftPx) * 0.6f,
            ),
            topLeft = Offset(leftPx - block * 2f, topPx - block * 2f),
            size = Size((rightPx - leftPx) + block * 4f, depthPx + block * 4f),
        )
    }

    val seedBase = plat.id.hashCode()

    for (r in 0 until rows) {
        val rowFrac = r.toFloat() / rows.coerceAtLeast(1)
        val insetCols = if (plat.isCliff) {
            if (plat.left == 0f) {
                // Starting cliff: flat on left edge, stepped craggy taper on right side
                0
            } else 0
        } else {
            // Tapered floating island underside
            val curve = when {
                rowFrac < 0.22f -> 0f
                rowFrac < 0.48f -> (rowFrac - 0.22f) * 0.55f
                else -> 0.143f + (rowFrac - 0.48f) * 0.68f
            }
            floor(cols * curve).toInt()
        }

        val rightTrim = if (plat.isCliff && plat.left == 0f) {
            val jitter = ((seedBase + r * 31) and 3) % 2
            (rowFrac * 4.5f).toInt() + if (r > 2) jitter else 0
        } else {
            val jitter = if (r > 1 && !plat.isCliff) ((seedBase + r * 17) and 1) else 0
            insetCols + jitter
        }

        val leftTrim = if (plat.isCliff) {
            0
        } else {
            val jitter = if (r > 1) ((seedBase + r * 23) and 1) else 0
            insetCols + jitter
        }

        val startC = leftTrim.coerceIn(0, cols - 1)
        val endC = (cols - 1 - rightTrim).coerceAtLeast(startC)

        for (c in startC..endC) {
            val x = leftPx + c * block
            val y = topPx + r * block
            val hash = abs((seedBase * 7 + c * 37 + r * 91)) % 17

            val isBottomEdge = r == rows - 1 || (!plat.isCliff && rowFrac > 0.72f && (c == startC || c == endC))
            val isSideEdge = (c == startC && (!plat.isCliff || plat.left > 0f)) || (c == endC && (!plat.isCliff || plat.right < 1f))

            val color = when {
                r == 0 -> {
                    when {
                        hash % 4 == 0 -> Color(0xFFB5F084) // bright sunlit pixel grass blade
                        hash % 2 == 0 -> GrassHighlight
                        else -> GrassMid
                    }
                }
                r == 1 -> {
                    when {
                        hash < 5 -> GrassHighlight
                        hash < 13 -> GrassMid
                        else -> GrassShadow
                    }
                }
                r == 2 && (hash < 11 || (c % 3 == 0)) -> {
                    if (hash < 4) GrassMid else GrassShadow // overhanging lush pixel grass fringe
                }
                r == 3 && hash < 3 -> GrassShadow // tiny hanging moss pixel tufts
                isSideEdge || isBottomEdge -> RockOutline
                rowFrac > 0.74f -> RockDark
                hash in 0..3 -> RockLight
                hash in 4..10 -> RockMid
                hash in 11..14 -> RockDark
                else -> Color(0xFF7D6CA3) // lilac-stone highlight facet
            }

            drawRect(
                color = color,
                topLeft = Offset(x, y),
                size = Size(block + 0.6f, block + 0.6f),
            )

            // Crisp top grass pixel tufts poking above the surface
            if (r == 0 && (hash == 1 || hash == 6) && c in (startC + 1) until endC) {
                drawRect(
                    color = GrassHighlight,
                    topLeft = Offset(x, y - block * 0.55f),
                    size = Size(block * 0.65f, block * 0.55f),
                )
            }

            // Crisp outer rock outline on top-row edges
            if (r == 0 && isSideEdge) {
                drawRect(
                    color = RockOutline,
                    topLeft = Offset(if (c == startC) x - block * 0.45f else x + block * 0.6f, y + block * 0.25f),
                    size = Size(block * 0.5f, block * 1.4f),
                )
            }
        }
    }

    // Subtle dark pixel shadow line right beneath hanging grass
    drawRect(
        color = RockOutline.copy(alpha = 0.35f),
        topLeft = Offset(leftPx + (if (plat.isCliff) 0f else block), topPx + block * 2.85f),
        size = Size(((rightPx - leftPx) - (if (plat.isCliff) block * 2f else block * 2.5f)).coerceAtLeast(0f), block * 0.5f),
    )
}

private fun DrawScope.drawStartSignpost(
    cx: Float,
    groundY: Float,
    px: Float,
    label: String,
    textPaint: Paint,
) {
    val postW = px * 3.0f
    val postH = px * 11.5f
    val boardW = px * 23.0f
    val boardH = px * 10.5f
    val boardTop = groundY - postH - boardH * 0.68f

    // Slight cozy hand-planted tilt (-4 degrees) matching reference screenshot
    withTransform({
        rotate(degrees = -4f, pivot = Offset(cx, groundY))
    }) {
        // Wooden post
        drawRect(Color(0xFF2B1922), Offset(cx - postW / 2f - px * 0.5f, groundY - postH), Size(postW + px, postH))
        drawRect(Color(0xFF6B4238), Offset(cx - postW / 2f, groundY - postH), Size(postW, postH))
        drawRect(Color(0xFF8C5A4C), Offset(cx - postW / 2f, groundY - postH), Size(postW * 0.4f, postH))

        // Sign board pointed on the right side
        val path = Path().apply {
            moveTo(cx - boardW * 0.48f, boardTop)
            lineTo(cx + boardW * 0.36f, boardTop)
            lineTo(cx + boardW * 0.52f, boardTop + boardH * 0.5f)
            lineTo(cx + boardW * 0.36f, boardTop + boardH)
            lineTo(cx - boardW * 0.48f, boardTop + boardH)
            close()
        }
        drawPath(path, Color(0xFF8F5C52))
        // Top highlight strip
        drawRect(
            color = Color(0xFFB57F72),
            topLeft = Offset(cx - boardW * 0.44f, boardTop + px * 0.6f),
            size = Size(boardW * 0.76f, px * 1.4f),
        )
        // Bottom plank shadow
        drawRect(
            color = Color(0xFF69403A),
            topLeft = Offset(cx - boardW * 0.44f, boardTop + boardH - px * 1.8f),
            size = Size(boardW * 0.76f, px * 1.3f),
        )
        drawPath(path, Color(0xFF2B1922), style = Stroke(width = px * 0.9f))

        // Crisp "Start →" text inside board
        drawIntoCanvas { canvas ->
            textPaint.textSize = px * 4.3f
            canvas.nativeCanvas.drawText(
                "$label ➜",
                cx - px * 0.3f,
                boardTop + boardH * 0.67f,
                textPaint,
            )
        }
    }
}

private fun DrawScope.drawFairyCastle(
    cx: Float,
    bottomY: Float,
    px: Float,
    t: Float,
    portalPowered: Boolean,
) {
    val sprite = if (((t * 3.0f).toInt() % 2) == 0) PixelSprites.castleFrame0 else PixelSprites.castleFrame1
    val scale = px * 0.88f
    val cw = (sprite.width * scale).roundToInt()
    val ch = (sprite.height * scale).roundToInt()
    val left = (cx - cw / 2f).roundToInt()
    val top = (bottomY - ch + px * 1.2f).roundToInt()

    // Soft ethereal aura behind the castle
    val auraAlpha = if (portalPowered) 0.42f + 0.14f * sin(t * 3.8f) else 0.22f + 0.06f * sin(t * 2.0f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color(0xFFFFC9E8).copy(alpha = auraAlpha),
                Color(0xFFA7B8FF).copy(alpha = auraAlpha * 0.45f),
                Color.Transparent,
            ),
            center = Offset(cx, bottomY - ch * 0.45f),
            radius = cw * 0.78f,
        ),
        radius = cw * 0.78f,
        center = Offset(cx, bottomY - ch * 0.45f),
    )

    drawImage(
        image = sprite,
        dstOffset = IntOffset(left, top),
        dstSize = IntSize(cw, ch),
        filterQuality = FilterQuality.None,
    )

    // Pulsing arched cyan-white portal doorway radiance
    val portalCenter = Offset(cx, bottomY - ch * 0.12f)
    val portalRadius = cw * (if (portalPowered) 0.24f else 0.15f) * (0.92f + 0.12f * sin(t * 4.2f))
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color.White.copy(alpha = if (portalPowered) 0.72f else 0.42f),
                PortalCyan.copy(alpha = if (portalPowered) 0.42f else 0.20f),
                Color.Transparent,
            ),
            center = portalCenter,
            radius = portalRadius,
        ),
        radius = portalRadius,
        center = portalCenter,
    )
}

private fun DrawScope.drawChibiPlayer(
    player: PlayerPhysicsState,
    isP1: Boolean,
    label: String,
    isActive: Boolean,
    w: Float,
    h: Float,
    px: Float,
    t: Float,
    badgePaint: Paint,
) {
    val sprite = when {
        !player.grounded -> if (isP1) PixelSprites.p1Jump else PixelSprites.p2Jump
        abs(player.vx) > 0.015f -> {
            val frame = (player.walkAnimPhase.toInt() % 2)
            if (isP1) {
                if (frame == 0) PixelSprites.p1Walk1 else PixelSprites.p1Walk2
            } else {
                if (frame == 0) PixelSprites.p2Walk1 else PixelSprites.p2Walk2
            }
        }
        else -> if (isP1) PixelSprites.p1Idle else PixelSprites.p2Idle
    }

    val idleBob = if (player.grounded && abs(player.vx) < 0.01f) {
        sin(t * 3.4f + if (isP1) 0f else 1.5f) * px * 0.55f
    } else 0f

    val sw = (sprite.width * px * 1.12f).roundToInt()
    val sh = (sprite.height * px * 1.12f).roundToInt()
    val footX = player.x * w
    val footY = player.y * h

    // Soft grounded shadow oval
    if (player.grounded) {
        drawOval(
            color = Color(0x55120C24),
            topLeft = Offset(footX - sw * 0.32f, footY - px * 0.9f),
            size = Size(sw * 0.64f, px * 2.1f),
        )
    }

    // Draw sprite mirrored when facing left
    withTransform({
        if (!player.facingRight) {
            scale(scaleX = -1f, scaleY = 1f, pivot = Offset(footX, footY - sh / 2f))
        }
    }) {
        drawImage(
            image = sprite,
            dstOffset = IntOffset((footX - sw / 2f).roundToInt(), (footY - sh + idleBob + px * 0.5f).roundToInt()),
            dstSize = IntSize(sw, sh),
            filterQuality = FilterQuality.None,
        )
    }

    // Floating "P1 ▼" (pink) or "P2 ▼" (blue) indicator above head — matching reference screenshot
    val tagColor = if (isP1) PlayerOnePink else PlayerTwoBlue
    val tagFloat = sin(t * 4.2f + if (isP1) 0f else 1.4f) * (px * if (isActive) 1.0f else 0.45f)
    val triBottomY = footY - sh - px * 2.1f + tagFloat
    val triW = px * 2.5f
    val triH = px * 2.4f

    val triPath = Path().apply {
        moveTo(footX, triBottomY)
        lineTo(footX - triW, triBottomY - triH)
        lineTo(footX + triW, triBottomY - triH)
        close()
    }
    drawPath(triPath, color = tagColor)
    drawPath(triPath, color = Color(0xFF1A1128), style = Stroke(width = px * 0.65f))

    drawIntoCanvas { canvas ->
        badgePaint.textSize = px * 4.6f
        badgePaint.style = Paint.Style.STROKE
        badgePaint.strokeWidth = px * 1.35f
        badgePaint.color = android.graphics.Color.parseColor("#1A1128")
        canvas.nativeCanvas.drawText(label, footX, triBottomY - triH - px * 1.4f, badgePaint)

        badgePaint.style = Paint.Style.FILL
        badgePaint.color = if (isP1) {
            android.graphics.Color.parseColor("#FF7EB8")
        } else {
            android.graphics.Color.parseColor("#6BA8FF")
        }
        canvas.nativeCanvas.drawText(label, footX, triBottomY - triH - px * 1.4f, badgePaint)
    }

    // Subtle soft sparkle ring around feet when switching active Pass & Play character
    if (isActive && !player.grounded) {
        drawRoundRect(
            color = tagColor.copy(alpha = 0.25f),
            topLeft = Offset(footX - sw * 0.16f, footY - px * 0.5f),
            size = Size(sw * 0.32f, px * 0.9f),
            cornerRadius = CornerRadius(px, px),
        )
    }
}
