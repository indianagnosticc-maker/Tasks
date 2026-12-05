package com.example.game

import android.graphics.Bitmap
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap

/**
 * Authentic 16-bit procedural pixel-art sprite bank.
 * Every sprite is rasterized once into an ARGB_8888 Bitmap and rendered with
 * FilterQuality.None so pixel edges stay razor-sharp at any DPI or aspect ratio.
 */
object PixelSprites {

    private fun parseGrid(rows: List<String>, palette: Map<Char, Int>): ImageBitmap {
        val h = rows.size
        val w = rows.maxOf { it.length }
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        for (y in 0 until h) {
            val row = rows[y]
            for (x in row.indices) {
                val color = palette[row[x]] ?: 0x00000000
                bmp.setPixel(x, y, color)
            }
        }
        return bmp.asImageBitmap()
    }

    private fun Int.argb(): Int = (0xFF shl 24) or (this and 0xFFFFFF)

    // --- Shared palettes ---
    private val p1Palette = mapOf(
        '.' to 0x00000000,
        'o' to 0x1A1128.argb(), // dark purple-black outline
        'h' to 0x2F2142.argb(), // deep wavy plum hair
        'H' to 0x5A417D.argb(), // hair highlight
        'k' to 0x43305E.argb(), // hair midtone
        'b' to 0xFF79B7.argb(), // pink bow bright
        'B' to 0xC94584.argb(), // pink bow shadow
        'r' to 0xFFB8DA.argb(), // bow highlight
        's' to 0xFFE3D6.argb(), // warm peach skin
        'S' to 0xF0BFB0.argb(), // skin shadow
        'c' to 0xFF99B6.argb(), // rosy blush cheek
        'e' to 0x241738.argb(), // sparkling dark eye
        'w' to 0xFFFFFF.argb(), // pure white eye glint / collar
        'd' to 0xFFA6CE.argb(), // pastel pink dress
        'D' to 0xFFCCE4.argb(), // dress highlight
        'p' to 0xDC6FA3.argb(), // dress shadow
        'f' to 0x3A274F.argb(), // boots / shoes
    )

    // 20x24 cute chibi anime girl (facing right) — wavy flowing hair, pink bow, ruffled pink dress
    private val p1HeadRows = listOf(
        "......oooooooo......",
        "....oohhhhhhhhoo....",
        "...ohhHHhrrbbhhho...",
        "..ohhHHhrbBbrbhhho..",
        "..ohhkkhbbbbbHkkho..",
        ".oohkhhhBbbBhhHHhho.",
        ".ohhkhkkkkkhhhhkkho.",
        ".ohhkhsssssssssskho.",
        ".ohhhkssewssssewkho.",
        "oohhkksssewssssekho.",
        "ohhkhhssccssssscsho.",
        "ohhkhhssssSssssssho.",
        "ohhhkhossssssssshoo.",
        "ohhkhhhooossssooo...",
    )

    val p1Idle: ImageBitmap by lazy {
        parseGrid(
            p1HeadRows + listOf(
                "oohkhhoowwwwwwwo....",
                ".ohhkhodDDDDddppo...",
                ".ohhkhosdDDddpsso...",
                "..ohhh.oDDDDdppo....",
                "..ooh..odDDDddpo....",
                ".......odDddDdpo....",
                "......ooodddppooo...",
                "........osoooso.....",
                "........ofooofo.....",
                "........ooooooo.....",
            ),
            p1Palette,
        )
    }

    val p1Walk1: ImageBitmap by lazy {
        parseGrid(
            p1HeadRows + listOf(
                "oohkhhoowwwwwwwo....",
                "ohhkhhodDDDDddppo...",
                ".ohhhkosdDDddpsso...",
                "..ooh..oDDDDdppo....",
                ".......odDDDddpo....",
                "......oodDddDdpoo...",
                "......ooodddppooo...",
                ".......oso...oso....",
                "......offo....ofo...",
                "......oooo....ooo...",
            ),
            p1Palette,
        )
    }

    val p1Walk2: ImageBitmap by lazy {
        parseGrid(
            p1HeadRows + listOf(
                ".ohkhhoowwwwwwwo....",
                ".ohhkhodDDDDddppo...",
                "..ohhhosdDDddpsso...",
                "..oo...oDDDDdppo....",
                ".......odDDDddpo....",
                ".......odDddDdpo....",
                "......ooodddppooo...",
                ".........ososo......",
                "........offofo......",
                "........oooooo......",
            ),
            p1Palette,
        )
    }

    val p1Jump: ImageBitmap by lazy {
        parseGrid(
            p1HeadRows + listOf(
                "oohkhhoowwwwwwwo.oo.",
                "ohhkhhosDDDDddppwso.",
                "ohhhk..oDDDDdppo.oo.",
                ".ooh..oodDDDddpoo...",
                "......odDddDddppo...",
                ".....ooodddppppooo..",
                ".......oso...oso....",
                "......offo...offo...",
                "......oooo...oooo...",
                "....................",
            ),
            p1Palette,
        )
    }

    // --- P2 Chibi Anime Boy (fluffy dark hair, white shirt, sky-blue tie & vest, dark slate pants) ---
    private val p2Palette = mapOf(
        '.' to 0x00000000,
        'o' to 0x19142B.argb(), // dark indigo outline
        'h' to 0x25223B.argb(), // fluffy dark navy-black hair
        'H' to 0x4B4673.argb(), // hair highlight
        'k' to 0x353154.argb(), // hair midtone
        's' to 0xFFE3D6.argb(), // skin
        'S' to 0xEBB9A8.argb(), // skin shadow
        'c' to 0xFF9EB5.argb(), // soft rosy cheek
        'e' to 0x1F1A36.argb(), // eye
        'w' to 0xF5F7FF.argb(), // crisp white shirt / eye shine
        'W' to 0xD2D8F0.argb(), // shirt shadow
        'v' to 0x8DC0FF.argb(), // pale blue vest
        'V' to 0x5E93E6.argb(), // blue tie / vest shadow
        't' to 0x3E4368.argb(), // slate pants
        'T' to 0x282B47.argb(), // pants shadow
        'f' to 0x201D36.argb(), // shoes
    )

    private val p2HeadRows = listOf(
        ".....ooo..ooo.......",
        "...oohhhohhhhoo.....",
        "..ohhHHhhHHhhhho....",
        ".oohHHkkkkkHHhhho...",
        ".ohhkhhhhhhhkkhho...",
        "oohhkhkkhhkkhhkhho..",
        ".ohhhhhhkhhhhhkho...",
        "..ohhksssssssssho...",
        "..ohksssewssssewo...",
        "..ohkksssewssssewo..",
        "..ohhssccssssscso...",
        "...ohsssssSssssso...",
        "...oohossssssssoo...",
        ".....ooosssssooo....",
    )

    val p2Idle: ImageBitmap by lazy {
        parseGrid(
            p2HeadRows + listOf(
                ".....oowwVVwwwo.....",
                "....owwvvVVvvwwo....",
                "....owWvvVVvvWwo....",
                "....osovvVVvvos.....",
                ".....oottttttoo.....",
                ".....ootTTtTToo.....",
                "......ott..tto......",
                "......otT..tTo......",
                "......off..ffo......",
                "......ooo..ooo......",
            ),
            p2Palette,
        )
    }

    val p2Walk1: ImageBitmap by lazy {
        parseGrid(
            p2HeadRows + listOf(
                ".....oowwVVwwwo.....",
                "....owwvvVVvvwwo....",
                "...oswWvvVVvvWwso...",
                "....ooovvVVvvooo....",
                ".....oottttttoo.....",
                ".....ootTttTToo.....",
                ".....ott....tto.....",
                "....otTo....otTo....",
                "....offo.....ffo....",
                "....oooo.....ooo....",
            ),
            p2Palette,
        )
    }

    val p2Walk2: ImageBitmap by lazy {
        parseGrid(
            p2HeadRows + listOf(
                ".....oowwVVwwwo.....",
                "....owwvvVVvvwwo....",
                "....owWvvVVvvWwo....",
                "....osovvVVvvos.....",
                ".....oottttttoo.....",
                "......otttttto......",
                ".......ottTto.......",
                ".......otTTto.......",
                "......offoffo.......",
                "......ooooooo.......",
            ),
            p2Palette,
        )
    }

    val p2Jump: ImageBitmap by lazy {
        parseGrid(
            p2HeadRows + listOf(
                "...oooowwVVwwwooo...",
                "..oswwvvVVvvwwso....",
                "...oo.ovvVVvvo......",
                "......otttttto......",
                ".....ootTttTToo.....",
                ".....ott....tto.....",
                "....offo....offo....",
                "....oooo....oooo....",
                "....................",
                "....................",
            ),
            p2Palette,
        )
    }

    // --- Golden Star Coin (18x18 embossed pixel-art medallion) ---
    private val coinPalette = mapOf(
        '.' to 0x00000000,
        'o' to 0x522912.argb(), // warm dark bronze outline
        'y' to 0xFFF7B5.argb(), // brightest gold highlight
        'g' to 0xFFD44D.argb(), // vivid gold
        'a' to 0xF5A524.argb(), // amber gold
        'd' to 0xC96E18.argb(), // deep gold rim shadow
        's' to 0xFFFCE0.argb(), // star specular glint
    )

    val starCoin: ImageBitmap by lazy {
        parseGrid(
            listOf(
                ".....oooooooo.....",
                "...ooyyyyyyygoo...",
                "..oyygggggggggao..",
                ".oyggaaagggaaagao.",
                ".oygagggsygggagao.",
                "oyggagggsygaggagdo",
                "oygagggssyggagagdo",
                "oyggssyyyyyyssggdo",
                "oygggyyyyyyyygggdo",
                "oygggayyyyyyagggdo",
                "oygggaggyyggagggdo",
                "oyggagyyggyygaggdo",
                "oyggayygaagyyggddo",
                ".oagagggaaagggado.",
                ".oaagggggggggdado.",
                "..oaaaggggggddao..",
                "...oodddddddddo...",
                ".....oooooooo.....",
            ),
            coinPalette,
        )
    }

    // --- Pixel HUD Icons ---
    private val starIconPalette = mapOf(
        '.' to 0x00000000,
        'o' to 0x4A2610.argb(),
        's' to 0xFFFBE0.argb(),
        'y' to 0xFFDF52.argb(),
        'a' to 0xF4A124.argb(),
        'd' to 0xC66A14.argb(),
    )

    val pixelStar: ImageBitmap by lazy {
        parseGrid(
            listOf(
                "......oo......",
                ".....osyo.....",
                ".....osyo.....",
                "....ossyyo....",
                ".oooosyyyaooo.",
                "osssssyyyyyaao",
                ".oyyyyyyyyydo.",
                "..oyyyyyyyddo.",
                "...oyyyyyddo..",
                "..oyyyooyyddo.",
                "..oyyooooaado.",
                ".oyao....oaddo",
                ".ooo......oooo",
            ),
            starIconPalette,
        )
    }

    val pixelStarMuted: ImageBitmap by lazy {
        parseGrid(
            listOf(
                "......oo......",
                ".....osyo.....",
                ".....osyo.....",
                "....ossyyo....",
                ".oooosyyyaooo.",
                "osssssyyyyyaao",
                ".oyyyyyyyyydo.",
                "..oyyyyyyyddo.",
                "...oyyyyyddo..",
                "..oyyyooyyddo.",
                "..oyyooooaado.",
                ".oyao....oaddo",
                ".ooo......oooo",
            ),
            mapOf(
                '.' to 0x00000000,
                'o' to 0x3D2E42.argb(),
                's' to 0xDFC3B6.argb(),
                'y' to 0xC99F8D.argb(),
                'a' to 0xA87E70.argb(),
                'd' to 0x876259.argb(),
            ),
        )
    }

    // Pixel Calendar Icon (top-left Daily Quest header)
    val pixelCalendar: ImageBitmap by lazy {
        parseGrid(
            listOf(
                "...oo......oo...",
                "..owwo....owwo..",
                ".ooppppppppppoo.",
                "opPPPPPPPPPPPPpo",
                "oppppppppppppppo",
                "oprrrrrrrrrrrrpo",
                "oooooooooooooooo",
                "owwwwwwwwwwwwwwo",
                "owwbbwbbwbbwbbwo",
                "owwwwwwwwwwwwwwo",
                "owwbbwppwbbwbbwo",
                "owwwwwwwwwwwwwwo",
                "owwbbwbbwbbwbbwo",
                "owddddddddddddwo",
                ".oooooooooooooo.",
            ),
            mapOf(
                '.' to 0x00000000,
                'o' to 0x261B42.argb(),
                'p' to 0xE86BA8.argb(),
                'P' to 0xFFA6D2.argb(),
                'r' to 0xC94787.argb(),
                'w' to 0xF5F3FF.argb(),
                'd' to 0xC9C2E8.argb(),
                'b' to 0x8D82BF.argb(),
            ),
        )
    }

    // Pixel Gift Box Icon (bottom-center Rewards pill)
    val pixelGift: ImageBitmap by lazy {
        parseGrid(
            listOf(
                "....ooo..ooo....",
                "...orRroorRro...",
                "...orrrrrrrro...",
                "....ooorrooo....",
                ".oooooorroooooo.",
                "oYYYYYorRoYYYYYo",
                "oYYYYYorroYYYYYo",
                "oaaaaaorroaaaaao",
                ".oooooorroooooo.",
                "..oyyyorroaaao..",
                "..oyyyorRoaaao..",
                "..oyyyorroaaao..",
                "..oyyyorroaaao..",
                "..oyyyorroaado..",
                "..oaaaorrodddo..",
                "...oooooooooo...",
            ),
            mapOf(
                '.' to 0x00000000,
                'o' to 0x3D1C1A.argb(),
                'r' to 0xEB4B59.argb(),
                'R' to 0xFF8C94.argb(),
                'Y' to 0xFFE36E.argb(),
                'y' to 0xFFC740.argb(),
                'a' to 0xEB9521.argb(),
                'd' to 0xBD6314.argb(),
            ),
        )
    }

    // Pixel Heart Icon (tooltip bubble)
    val pixelHeart: ImageBitmap by lazy {
        parseGrid(
            listOf(
                "..ooo...ooo..",
                ".oPPPo.oPPPo.",
                "oPLPPPoPPPPPo",
                "oPLPPPPPPPPPo",
                "oPPPPPPPPPPdo",
                ".oPPPPPPPPdo.",
                "..oPPPPPPdo..",
                "...oPPPPdo...",
                "....oPPdo....",
                ".....odo.....",
                "......o......",
            ),
            mapOf(
                '.' to 0x00000000,
                'o' to 0x572048.argb(),
                'L' to 0xFFD9EC.argb(),
                'P' to 0xFF7BB8.argb(),
                'd' to 0xD94E8F.argb(),
            ),
        )
    }

    // Pixel Wildflower sprites
    val flowerPink: ImageBitmap by lazy {
        parseGrid(
            listOf(
                "...oo...",
                "..oPPo..",
                ".oPyyPo.",
                "..oPPo..",
                "...oo...",
                ".oo.go..",
                "ogGogo..",
                ".ooogoo.",
                "...og...",
                "...og...",
            ),
            mapOf(
                '.' to 0x00000000,
                'o' to 0x241B3A.argb(),
                'P' to 0xFF8FC4.argb(),
                'y' to 0xFFE873.argb(),
                'g' to 0x4A8C54.argb(),
                'G' to 0x8AD96B.argb(),
            ),
        )
    }

    val flowerLavender: ImageBitmap by lazy {
        parseGrid(
            listOf(
                "..oo..",
                ".oLLo.",
                "oLyyLo",
                ".oLLo.",
                "..og..",
                ".ogg..",
                "..og..",
                "..og..",
            ),
            mapOf(
                '.' to 0x00000000,
                'o' to 0x241B3A.argb(),
                'L' to 0xC5B3FF.argb(),
                'y' to 0xFFF099.argb(),
                'g' to 0x4A8C54.argb(),
            ),
        )
    }

    // --- Detailed Pastel Pink & Lavender Fairy-Tale Castle (procedural 64x62 pixel bitmap) ---
    fun buildCastleBitmap(flagPhase: Int): ImageBitmap {
        val w = 64
        val h = 62
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)

        val outline = 0x3D2D5E.argb()
        val roofDark = 0xD16398.argb()
        val roofMid = 0xF288B8.argb()
        val roofLight = 0xFFBDD9.argb()
        val stoneDark = 0x8B84B8.argb()
        val stoneMid = 0xB8B2E0.argb()
        val stoneLight = 0xE2DFFA.argb()
        val stoneHi = 0xF7F5FF.argb()
        val winGlow = 0xFFF3B0.argb()
        val portalOuter = 0x7EDBFF.argb()
        val portalMid = 0xC9F3FF.argb()
        val portalCore = 0xFFFFFF.argb()
        val gold = 0xFFD966.argb()

        fun px(x: Int, y: Int, c: Int) {
            if (x in 0 until w && y in 0 until h) bmp.setPixel(x, y, c)
        }

        fun rect(x0: Int, y0: Int, rw: Int, rh: Int, c: Int) {
            for (y in y0 until y0 + rh) for (x in x0 until x0 + rw) px(x, y, c)
        }

        fun towerBody(cx: Int, topY: Int, halfW: Int, bottomY: Int) {
            for (y in topY..bottomY) {
                for (x in (cx - halfW)..(cx + halfW)) {
                    val col = when {
                        x == cx - halfW || x == cx + halfW -> outline
                        x < cx - halfW / 2 -> stoneLight
                        x > cx + halfW / 2 -> stoneDark
                        (x + y) % 5 == 0 -> stoneHi
                        else -> stoneMid
                    }
                    px(x, y, col)
                }
            }
            // Battlement lip
            for (x in (cx - halfW - 1)..(cx + halfW + 1)) {
                px(x, topY, if ((x - cx) % 2 == 0) stoneHi else outline)
                px(x, topY + 1, stoneDark)
            }
        }

        fun coneRoof(cx: Int, tipY: Int, baseY: Int, baseHalfW: Int) {
            val totalH = (baseY - tipY).coerceAtLeast(1)
            for (y in tipY..baseY) {
                val t = (y - tipY).toFloat() / totalH
                val hw = (t * baseHalfW).toInt()
                for (x in (cx - hw)..(cx + hw)) {
                    val col = when {
                        x == cx - hw || x == cx + hw -> outline
                        y == baseY -> roofDark
                        x < cx - hw / 3 -> roofLight
                        x > cx + hw / 3 -> roofDark
                        (y % 3 == 0 && (x + y) % 2 == 0) -> roofLight
                        else -> roofMid
                    }
                    px(x, y, col)
                }
            }
            px(cx, tipY - 1, gold)
        }

        // Far background side turrets
        towerBody(cx = 17, topY = 30, halfW = 4, bottomY = 58)
        coneRoof(cx = 17, tipY = 17, baseY = 30, baseHalfW = 5)
        towerBody(cx = 46, topY = 28, halfW = 4, bottomY = 58)
        coneRoof(cx = 46, tipY = 15, baseY = 28, baseHalfW = 5)

        // Tall central main keep
        towerBody(cx = 32, topY = 21, halfW = 7, bottomY = 58)
        coneRoof(cx = 32, tipY = 6, baseY = 21, baseHalfW = 9)

        // Flag pole & fluttering pink pennant on central spire
        for (y in 0..5) px(32, y, gold)
        val wave = if (flagPhase % 2 == 0) 0 else 1
        rect(33, 1, 3, 2, roofMid)
        rect(36, 1 + wave, 3, 2, roofLight)
        px(39, 1 + wave, roofDark)
        px(39, 2 + wave, roofMid)

        // Outer shorter flanking towers
        towerBody(cx = 8, topY = 39, halfW = 4, bottomY = 59)
        coneRoof(cx = 8, tipY = 29, baseY = 39, baseHalfW = 5)
        towerBody(cx = 55, topY = 39, halfW = 4, bottomY = 59)
        coneRoof(cx = 55, tipY = 29, baseY = 39, baseHalfW = 5)

        // Main connecting curtain wall
        for (y in 40..60) {
            for (x in 11..52) {
                val col = when {
                    y == 60 -> outline
                    x == 11 || x == 52 -> outline
                    y == 40 && x % 3 != 0 -> stoneHi
                    y == 41 -> stoneLight
                    x < 21 -> stoneLight
                    x > 42 -> stoneDark
                    (y % 4 == 0 && x % 5 == 0) -> stoneDark
                    (y % 4 == 2 && x % 6 == 0) -> stoneHi
                    else -> stoneMid
                }
                px(x, y, col)
            }
        }

        // Front central gatehouse facade
        for (y in 34..60) {
            for (x in 22..41) {
                val col = when {
                    x == 22 || x == 41 || y == 60 -> outline
                    y == 34 && x % 2 == 0 -> stoneHi
                    y == 35 -> stoneHi
                    x < 27 -> stoneHi
                    x > 36 -> stoneMid
                    else -> stoneLight
                }
                px(x, y, col)
            }
        }
        // Small gable trim rooflet over gatehouse
        for (y in 30..34) {
            val hw = (y - 30) * 2 + 2
            for (x in (32 - hw)..(32 + hw)) {
                px(x, y, if (x == 32 - hw || x == 32 + hw) outline else if (x < 32) roofLight else roofMid)
            }
        }

        // Glowing arched fairy portal doorway
        val doorCx = 32
        val doorBottom = 60
        for (y in 45..doorBottom) {
            for (x in (doorCx - 6)..(doorCx + 6)) {
                val dx = (x - doorCx).toFloat()
                val dy = if (y < 51) (51 - y).toFloat() else 0f
                val dist = dx * dx + dy * dy
                when {
                    dist <= 10f -> px(x, y, portalCore)
                    dist <= 20f -> px(x, y, portalMid)
                    dist <= 28f -> px(x, y, portalOuter)
                    dist <= 38f -> px(x, y, stoneHi)
                    dist <= 46f && y <= 59 -> px(x, y, outline)
                }
            }
        }

        // Warm lit arched turret windows
        val windows = listOf(
            32 to 26,
            17 to 34,
            46 to 33,
            8 to 45,
            55 to 45,
            16 to 48,
            47 to 48,
            26 to 40,
            37 to 40,
        )
        for ((wx, wy) in windows) {
            px(wx, wy, outline)
            px(wx, wy + 1, winGlow)
            px(wx, wy + 2, winGlow)
            px(wx - 1, wy + 1, outline)
            px(wx + 1, wy + 1, outline)
            px(wx - 1, wy + 2, outline)
            px(wx + 1, wy + 2, outline)
            px(wx, wy + 3, stoneDark)
        }

        // Subtle stone base footing
        rect(4, 60, 56, 2, outline)

        return bmp.asImageBitmap()
    }

    val castleFrame0: ImageBitmap by lazy { buildCastleBitmap(0) }
    val castleFrame1: ImageBitmap by lazy { buildCastleBitmap(1) }
}
