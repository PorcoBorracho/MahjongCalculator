package com.mahjong.calculator.model

// ─────────────────────────────────────────────────────────────────────────────
//  DECOMPOSITION ENGINE
//  Exhaustive recursive split into (4 melds + 1 pair).
//  Tiles are sorted first so tiles[0] is always lowest – every unique
//  split is explored without duplicating effort.
// ─────────────────────────────────────────────────────────────────────────────

data class Decomp(
    val melds: List<DecompMeld>,
    val pair:  List<Tile>        // always 2 tiles
)

data class DecompMeld(val type: DecompMeldType, val tiles: List<Tile>)
enum class DecompMeldType { SEQ, TRIP }

private fun sortTiles(tiles: List<Tile>): List<Tile> {
    val suitOrder = mapOf(Suit.MAN to 0, Suit.PIN to 1, Suit.SOU to 2, Suit.HONOR to 3)
    return tiles.sortedWith(compareBy({ suitOrder[it.suit]!! }, { it.num }))
}

fun decompose(tiles: List<Tile>): List<Decomp> {
    val sorted  = sortTiles(tiles)
    val results = mutableListOf<Decomp>()
    val seen    = mutableSetOf<String>()
    tryDecompose(sorted, hasPair = false, current = emptyList(), results, seen)
    return results
}

private fun tryDecompose(
    tiles:   List<Tile>,
    hasPair: Boolean,
    current: List<Any>,          // DecompMeld or "pair" marker
    results: MutableList<Decomp>,
    seen:    MutableSet<String>
) {
    if (tiles.isEmpty()) {
        if (!hasPair) return
        val melds = current.filterIsInstance<DecompMeld>()
        val pair  = (current.firstOrNull { it is List<*> } as? List<*>)
            ?.filterIsInstance<Tile>() ?: return
        val key = (melds.map { it.type.name + ":" + it.tiles.joinToString(",") { t -> t.key } }
            + listOf("pair:" + pair.joinToString(",") { it.key })).sorted().joinToString("|")
        if (seen.add(key)) results.add(Decomp(melds, pair))
        return
    }

    // ── 1. Try PAIR on tiles[0] ───────────────────────────────────────────
    if (!hasPair) {
        val i2 = (1 until tiles.size).firstOrNull { tilesEqual(tiles[0], tiles[it]) }
        if (i2 != null) {
            val rem = tiles.filterIndexed { idx, _ -> idx != 0 && idx != i2 }
            tryDecompose(rem, true, current + listOf(listOf(tiles[0], tiles[i2])), results, seen)
        }
    }

    // ── 2. Try TRIPLET on tiles[0] ────────────────────────────────────────
    if (tiles.size >= 3) {
        var i2 = -1; var i3 = -1
        for (i in 1 until tiles.size) {
            if (tilesEqual(tiles[0], tiles[i])) {
                if (i2 == -1) i2 = i else { i3 = i; break }
            }
        }
        if (i2 != -1 && i3 != -1) {
            val rem = tiles.filterIndexed { idx, _ -> idx != 0 && idx != i2 && idx != i3 }
            tryDecompose(rem, hasPair,
                current + DecompMeld(DecompMeldType.TRIP, listOf(tiles[0], tiles[i2], tiles[i3])),
                results, seen)
        }
    }

    // ── 3. Try SEQUENCE on tiles[0] ───────────────────────────────────────
    if (tiles.size >= 3 && tiles[0].suit != Suit.HONOR && tiles[0].num <= 7) {
        val n = tiles[0].num; val s = tiles[0].suit
        val a = (1 until tiles.size).firstOrNull { tiles[it].suit == s && tiles[it].num == n + 1 }
        val b = (1 until tiles.size).firstOrNull { it != a && tiles[it].suit == s && tiles[it].num == n + 2 }
        if (a != null && b != null) {
            val rem = tiles.filterIndexed { idx, _ -> idx != 0 && idx != a && idx != b }
            tryDecompose(rem, hasPair,
                current + DecompMeld(DecompMeldType.SEQ, listOf(tiles[0], tiles[a], tiles[b])),
                results, seen)
        }
    }
}

fun isValidDecomp(d: Decomp): Boolean {
    val total = d.melds.sumOf { it.tiles.size } + d.pair.size
    return d.pair.size == 2 && total % 3 == 2
}

// ─────────────────────────────────────────────────────────────────────────────
//  FU CALCULATION
// ─────────────────────────────────────────────────────────────────────────────

fun calcFu(decomp: Decomp, melds: List<Meld>, winType: WinType, isClosedRon: Boolean,
           roundWind: Int, seatWind: Int): Int {
    var fu = if (winType == WinType.TSUMO) 20 else 30

    // Pair fu
    val pairTile = decomp.pair.firstOrNull()
    if (pairTile != null) {
        if (pairTile.isDragon()) fu += 2
        else if (pairTile.isWind()) {
            if (pairTile.num == roundWind) fu += 2
            if (pairTile.num == seatWind)  fu += 2
        }
    }

    // Closed triplet fu
    decomp.melds.forEach { m ->
        if (m.type == DecompMeldType.TRIP)
            fu += if (m.tiles.first().isYaochuuhai()) 8 else 4
    }

    // Open meld fu
    melds.forEach { m ->
        val t = m.tiles.first()
        when (m.type) {
            MeldType.PON        -> fu += if (t.isYaochuuhai()) 4 else 2
            MeldType.KAN_OPEN   -> fu += if (t.isYaochuuhai()) 32 else 16
            MeldType.KAN_CLOSED -> fu += if (t.isYaochuuhai()) 32 else 16
            else                -> {}
        }
    }

    if (winType == WinType.TSUMO) fu += 2
    return kotlin.math.ceil(fu / 10.0).toInt() * 10
}

// ─────────────────────────────────────────────────────────────────────────────
//  YAKU DETECTION
// ─────────────────────────────────────────────────────────────────────────────

fun detectYaku(decomp: Decomp, melds: List<Meld>, closed: Boolean,
               winType: WinType, s: GameSettings): List<YakuEntry> {
    val yaku      = mutableListOf<YakuEntry>()
    val rw        = s.roundWind; val sw = s.seatWind
    val isTsumo   = winType == WinType.TSUMO
    val allTiles  = decomp.melds.flatMap { it.tiles } + decomp.pair + melds.flatMap { it.tiles }
    val structMelds = decomp.melds.map { it } // DecompMeld
    val openMelds   = melds

    // Helper
    fun allStructTrips() = structMelds.filter { it.type == DecompMeldType.TRIP } +
        openMelds.filter { it.type == MeldType.PON || it.type == MeldType.KAN_OPEN || it.type == MeldType.KAN_CLOSED }
            .map { DecompMeld(DecompMeldType.TRIP, it.tiles) }

    val triplets = allStructTrips()

    // ── Riichi group ──────────────────────────────────────────────────────
    if (s.riichi && closed) {
        yaku += YakuEntry("Riichi 立直", 1, true)
        if (s.ippatsu) yaku += YakuEntry("Ippatsu 一発", 1, true)
    }

    if (s.daburi && closed) {
        yaku += YakuEntry("Double Riichi", 2, true)
        if (s.ippatsu) yaku += YakuEntry("Ippatsu 一発", 1, true)
    }

    // ── Menzen Tsumo ──────────────────────────────────────────────────────
    if (isTsumo && closed) yaku += YakuEntry("Menzen Tsumo 門前清自摸", 1, true)

    // ── Pinfu ─────────────────────────────────────────────────────────────
    if (closed && melds.isEmpty()) {
        val allSeqs  = structMelds.all { it.type == DecompMeldType.SEQ }
        val pairTile = decomp.pair.firstOrNull()
        if (allSeqs && pairTile != null && !pairTile.isValueTile(rw, sw))
            yaku += YakuEntry("Pinfu 平和", 1, true)
    }

    // ── Tanyao ────────────────────────────────────────────────────────────
    if (allTiles.all { it.isSimple() }) yaku += YakuEntry("Tanyao 断么九", 1, false)

    // ── Iipeiko / Ryanpeiko ───────────────────────────────────────────────
    if (closed && melds.isEmpty()) {
        val seqs = structMelds.filter { it.type == DecompMeldType.SEQ }
        var ipe = 0
        for (i in seqs.indices) for (j in i + 1 until seqs.size) {
            if (seqs[i].tiles[0].suit == seqs[j].tiles[0].suit &&
                seqs[i].tiles[0].num  == seqs[j].tiles[0].num) ipe++
        }
        when {
            ipe == 2 -> yaku += YakuEntry("Ryanpeiko 二盃口", 3, true)
            ipe == 1 -> yaku += YakuEntry("Iipeiko 一盃口",   1, true)
        }
    }

    // ── Dragon / Wind triplets ────────────────────────────────────────────
    triplets.forEach { m ->
        val t = m.tiles.first()
        if (t.isHonor()) {
            when {
                t.num == 5 -> yaku += YakuEntry("Haku 白",   1, false)
                t.num == 6 -> yaku += YakuEntry("Hatsu 発",  1, false)
                t.num == 7 -> yaku += YakuEntry("Chun 中",   1, false)
                t.isWind() && t.num == rw ->
                    yaku += YakuEntry("${Tile.HONOR_LABELS[t.num - 1]} (Viento Ronda)", 1, false)
                t.isWind() && t.num == sw && t.num != rw ->
                    yaku += YakuEntry("${Tile.HONOR_LABELS[t.num - 1]} (Viento Propio)", 1, false)
            }
        }
    }

    // ── Toitoi ────────────────────────────────────────────────────────────
    val noSeqs = structMelds.all { it.type != DecompMeldType.SEQ } &&
        melds.none { it.type == MeldType.CHI }
    if (noSeqs && triplets.size >= 4) yaku += YakuEntry("Toitoi 対々和", 2, false)

    // ── Sanshoku helpers ──────────────────────────────────────────────────
    val allSeqMelds = structMelds.filter { it.type == DecompMeldType.SEQ } +
        melds.filter { it.type == MeldType.CHI }.map { DecompMeld(DecompMeldType.SEQ, it.tiles) }

    // Sanshoku Doujun
    outer@ for (m in allSeqMelds) {
        val base = m.tiles.minOf { it.num }
        val hM = allSeqMelds.any { it.tiles.minOf { t -> t.num } == base && it.tiles.any { t -> t.suit == Suit.MAN } }
        val hP = allSeqMelds.any { it.tiles.minOf { t -> t.num } == base && it.tiles.any { t -> t.suit == Suit.PIN } }
        val hS = allSeqMelds.any { it.tiles.minOf { t -> t.num } == base && it.tiles.any { t -> t.suit == Suit.SOU } }
        if (hM && hP && hS) { yaku += YakuEntry("Sanshoku Doujun 三色同順", if (closed) 2 else 1, false); break@outer }
    }

    // Sanshoku Doukou
    outer@ for (m in triplets.filter { !it.tiles.first().isHonor() }) {
        val n  = m.tiles.first().num
        val hM = triplets.any { it.tiles.first().suit == Suit.MAN && it.tiles.first().num == n }
        val hP = triplets.any { it.tiles.first().suit == Suit.PIN && it.tiles.first().num == n }
        val hS = triplets.any { it.tiles.first().suit == Suit.SOU && it.tiles.first().num == n }
        if (hM && hP && hS) { yaku += YakuEntry("Sanshoku Doukou 三色同刻", 2, false); break@outer }
    }

    // ── Ittsu ─────────────────────────────────────────────────────────────
    for (suit in listOf(Suit.MAN, Suit.PIN, Suit.SOU)) {
        val has1 = allSeqMelds.any { it.tiles.any { t -> t.suit == suit && t.num == 1 } }
        val has4 = allSeqMelds.any { it.tiles.any { t -> t.suit == suit && t.num == 4 } }
        val has7 = allSeqMelds.any { it.tiles.any { t -> t.suit == suit && t.num == 7 } }
        if (has1 && has4 && has7) {
            yaku += YakuEntry("Ittsu 一気通貫", if (closed) 2 else 1, false); break
        }
    }

    // ── Chanta ────────────────────────────────────────────────────────────
    val allStr = structMelds + melds.map { DecompMeld(DecompMeldType.TRIP, it.tiles) }
    val meldsYao  = allStr.all { it.tiles.any { t -> t.isYaochuuhai() } }
    val pairYao   = decomp.pair.firstOrNull()?.isYaochuuhai() == true
    if (meldsYao && pairYao && allTiles.any { !it.isHonor() })
        yaku += YakuEntry("Chanta 混全帯么九", if (closed) 2 else 1, false)

    // ── Junchan ───────────────────────────────────────────────────────────
    val meldsTerm = allStr.all { it.tiles.any { t -> t.isTerminal() } }
    val pairTerm  = decomp.pair.firstOrNull()?.isTerminal() == true
    if (meldsTerm && pairTerm && allTiles.none { it.isHonor() }) {
        yaku.removeAll { it.name.startsWith("Chanta") }
        yaku += YakuEntry("Junchan 純全帯么九", if (closed) 3 else 2, false)
    }

    // ── Honitsu / Chinitsu ────────────────────────────────────────────────
    val nonHonor = allTiles.filter { !it.isHonor() }
    if (nonHonor.isNotEmpty() && nonHonor.map { it.suit }.toSet().size == 1)
        yaku += YakuEntry("Honitsu 混一色", if (closed) 3 else 2, false)
    if (allTiles.none { it.isHonor() } && allTiles.map { it.suit }.toSet().size == 1) {
        yaku.removeAll { it.name.startsWith("Honitsu") }
        yaku += YakuEntry("Chinitsu 清一色", if (closed) 6 else 5, false)
    }

    // ── Chiitoitsu ────────────────────────────────────────────────────────
    if (closed && melds.isEmpty() && decomp.pair.size == 14)
        yaku += YakuEntry("Chiitoitsu 七対子", 2, true)

    // ── Haitei / Houtei ───────────────────────────────────────────────────
    if (s.haitei)
        yaku += YakuEntry(if (isTsumo) "Haitei 海底摸月" else "Houtei 河底撈魚", 1, false)

    // ── Chankan ───────────────────────────────────────────────────
    if (s.chankan)
        yaku += YakuEntry("Chankan 搶槓", 1, false)

    // ── Rinshan Kaihou ───────────────────────────────────────────────────
    if (s.rinshan && winType == WinType.TSUMO)
        yaku += YakuEntry("Rinshan Kaihou 嶺上開花", 1, false)

    // ── Dora ─────────────────────────────────────────────────────────────
    if (s.dora   > 0) yaku += YakuEntry("Dora ドラ ×${s.dora}",          s.dora,   false)
    if (s.uraDora > 0 && s.riichi)
        yaku += YakuEntry("Ura Dora 裏ドラ ×${s.uraDora}", s.uraDora, false)
    if(allTiles.filter { it.akadora }.size > 0){
        yaku += YakuEntry("Aka Dora 赤ドラ ×${allTiles.filter { it.akadora }.size}", allTiles.filter { it.akadora }.size, false)
    }

    return yaku
}

// ─────────────────────────────────────────────────────────────────────────────
//  YAKUMAN DETECTION
// ─────────────────────────────────────────────────────────────────────────────

fun detectYakuman(allTiles: List<Tile>, melds: List<Meld>, decomp: Decomp,
                  closed: Boolean, winningTile: Tile?): List<YakuEntry> {
    val yaku = mutableListOf<YakuEntry>()

    val structMelds = decomp.melds +
        melds.map { DecompMeld(DecompMeldType.TRIP, it.tiles) }
    val triplets = structMelds.filter { it.type == DecompMeldType.TRIP }
    val dragons  = triplets.filter { it.tiles.first().isDragon() }
    val kans     = melds.filter { it.isKan }

    if (dragons.size == 3)
        yaku += YakuEntry("Daisangen 大三元", 13, false)
    if (allTiles.all { it.isHonor() })
        yaku += YakuEntry("Tsuuiisou 字一色", 13, false)
    if (allTiles.all { it.isTerminal() })
        yaku += YakuEntry("Chinroutou 清老頭", 13, false)
    if (allTiles.all { it.isGreen() })
        yaku += YakuEntry("Ryuuiisou 緑一色", 13, false)
    if (kans.size == 4)
        yaku += YakuEntry("Suukantsu 四槓子", 13, false)

    // Suuankou — double if tanki
    if (closed && decomp.melds.count { it.type == DecompMeldType.TRIP } == 4 && melds.isEmpty()) {
        val isTanki = winningTile != null && decomp.pair.size >= 2 &&
            tilesEqual(decomp.pair[0], winningTile)
        yaku += if (isTanki)
            YakuEntry("Suuankou Tanki 四暗刻単騎 [DOUBLE]", 26, true)
        else
            YakuEntry("Suuankou 四暗刻", 13, true)
    }

    // Kokushi — double if 13-sided
    if (closed && melds.isEmpty()) {
        val keys = allTiles.map { it.key }
        val required = listOf("m1","m9","p1","p9","s1","s9","z1","z2","z3","z4","z5","z6","z7")
        if (required.all { it in keys }) {
            val withoutWin = if (winningTile != null) {
                var removed = false
                allTiles.filter { t -> if (!removed && tilesEqual(t, winningTile)) { removed = true; false } else true }
            } else emptyList()
            val is13sided = required.all { k -> withoutWin.map { it.key }.contains(k) }
            yaku += if (is13sided)
                YakuEntry("Kokushi Musou Juusan-men 国士無双十三面 [DOUBLE]", 26, true)
            else
                YakuEntry("Kokushi Musou 国士無双", 13, true)
        }
    }

    // Chuuren Poutou — check all same suit, base pattern 1112345678999
    if (closed && melds.isEmpty()) {
        for (suit in listOf(Suit.MAN, Suit.PIN, Suit.SOU)) {
            if (allTiles.any { it.suit != suit }) continue
            val nums = allTiles.map { it.num }.sorted()
            if (nums.size != 14) continue
            val base = listOf(1, 1, 1, 2, 3, 4, 5, 6, 7, 8, 9, 9, 9)
            for (skip in nums.indices) {
                val rest = nums.filterIndexed { i, _ -> i != skip }
                if (rest == base) {
                    yaku += YakuEntry("Chuuren Poutou 九蓮宝燈", 13, true)
                    break
                }
            }
            if (yaku.any { it.name.startsWith("Chuuren") }) break
        }
    }

    return yaku
}

// ─────────────────────────────────────────────────────────────────────────────
//  TENPAI / WAITS
// ─────────────────────────────────────────────────────────────────────────────

fun findWaits(hand: HandState, gameMode: Int): List<Tile> {
    val honorCount = if (gameMode == 3) 6 else 7
    val candidates = buildList {
        for (s in listOf(Suit.MAN, Suit.PIN, Suit.SOU)) for (n in 1..9) add(Tile(s, n))
        for (n in 1..honorCount) {
            val lbl = if (gameMode == 3) Tile.HONOR_LABELS_3P[n - 1] else Tile.HONOR_LABELS[n - 1]
            add(Tile(Suit.HONOR, n, label = lbl))
        }
    }
    return candidates.filter { candidate ->
        val testClosed = hand.closed + candidate
        val decomps    = decompose(testClosed)
        if (decomps.any { isValidDecomp(it) }) return@filter true

        // Chiitoitsu tenpai
        if (hand.melds.isEmpty()) {
            val counts = (testClosed + hand.melds.flatMap { it.tiles })
                .groupingBy { it.key }.eachCount()
            if (counts.values.all { it == 2 } && counts.size == 7) return@filter true
        }

        // Kokushi tenpai
        if (hand.melds.isEmpty() && testClosed.size == 14) {
            val keys = testClosed.map { it.key }
            val req  = listOf("m1","m9","p1","p9","s1","s9","z1","z2","z3","z4","z5","z6","z7")
            if (req.all { it in keys }) return@filter true
        }

        // Chuuren tenpai
        if (hand.melds.isEmpty() && testClosed.size == 14) {
            for (suit in listOf(Suit.MAN, Suit.PIN, Suit.SOU)) {
                if (testClosed.any { it.suit != suit }) continue
                val nums = testClosed.map { it.num }.sorted()
                val base = listOf(1, 1, 1, 2, 3, 4, 5, 6, 7, 8, 9, 9, 9)
                for (skip in nums.indices) {
                    if (nums.filterIndexed { i, _ -> i != skip } == base) return@filter true
                }
            }
        }
        false
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  SCORING
// ─────────────────────────────────────────────────────────────────────────────

private fun roundUp100(n: Int) = kotlin.math.ceil(n / 100.0).toInt() * 100

private fun basePoints(fu: Int, han: Int): Int = when {
    han >= 26 -> 16000
    han >= 13 -> 8000
    han >= 11 -> 6000
    han >= 8  -> 4000
    han >= 6  -> 3000
    han >= 5 || (han == 4 && fu >= 30) || (han == 3 && fu >= 70) -> 2000
    else      -> fu * (1 shl (han + 2))
}

fun calcPayment(fu: Int, han: Int, winType: WinType, isDealer: Boolean, gameMode: Int): PaymentInfo {
    val others = if (gameMode == 3) 2 else 3
    val base   = basePoints(fu, han)
    return if (winType == WinType.TSUMO) {
        if (isDealer) {
            val each = roundUp100(base * 2)
            PaymentInfo(WinType.TSUMO, each * others, null, each)
        } else {
            val dp  = roundUp100(base * 2)
            val ndp = roundUp100(base)
            PaymentInfo(WinType.TSUMO, dp + ndp * (others - 1), dp, ndp)
        }
    } else {
        val total = if (isDealer) roundUp100(base * 6) else roundUp100(base * 4)
        PaymentInfo(WinType.RON, total, null, null)
    }
}

fun scoreName(han: Int): String = when {
    han >= 26 -> "DOUBLE YAKUMAN 二倍役満"
    han >= 13 -> "YAKUMAN 役満"
    han >= 11 -> "SANBAIMAN 三倍満"
    han >= 8  -> "BAIMAN 倍満"
    han >= 6  -> "HANEMAN 跳満"
    han >= 5  -> "MANGAN 満貫"
    else      -> "$han HAN"
}

// ─────────────────────────────────────────────────────────────────────────────
//  TOP-LEVEL CALCULATE
// ─────────────────────────────────────────────────────────────────────────────

fun calculate(hand: HandState, settings: GameSettings): ScoreResult {
    val allTiles     = hand.allTiles
    val expectedTotal = hand.handMax + 1
    val isDealer     = settings.seatWind == 1
    val closed       = hand.isClosedHand()

    if (allTiles.size < expectedTotal)
        return ScoreResult.Error("Mano incompleta: ${allTiles.size}/$expectedTotal fichas")
    if (allTiles.size > expectedTotal)
        return ScoreResult.Error("Demasiadas fichas: ${allTiles.size}/$expectedTotal")
    if (hand.winningTile == null)
        return ScoreResult.Error("Añade la ficha ganadora")

    val closedTiles = hand.closed + hand.winningTile
    val decomps     = decompose(closedTiles)
    val valid       = decomps.filter { isValidDecomp(it) }

    // Chiitoitsu check
    val counts  = allTiles.groupingBy { it.key }.eachCount()
    val isCT    = closed && hand.melds.isEmpty() &&
        counts.values.all { it == 2 } && allTiles.size == expectedTotal

    val emptyDecomp = Decomp(emptyList(), emptyList())
    val yakuman     = detectYakuman(allTiles, hand.melds, valid.firstOrNull() ?: emptyDecomp,
        closed, hand.winningTile)

    if (valid.isEmpty() && !isCT && yakuman.isEmpty())
        return ScoreResult.Error("No se encontró mano válida. Comprueba las fichas.")

    if (yakuman.isNotEmpty()) {
        val totalHan = yakuman.sumOf { it.han }
        val payment  = calcPayment(0, totalHan, settings.winType, isDealer, settings.gameMode)
        val honba    = settings.honba * 300
        val rbets    = settings.riichiBets * 1000
        return ScoreResult.Success(
            fu = 0, han = totalHan,
            scoreName  = scoreName(totalHan),
            yaku       = yakuman,
            payment    = payment,
            honbaBonus = honba,
            rBetBonus  = rbets,
            total      = payment.total + honba + rbets,
            isYakuman  = true
        )
    }

    val candidates = valid.toMutableList<Any>().apply {
        if (isCT) add("CHIITOI")
    }

    var best: ScoreResult.Success? = null

    for (d in candidates) {
        val decomp = if (d is Decomp) d else Decomp(emptyList(), allTiles) // chiitoi fake
        val isChi  = d == "CHIITOI"

        val yaku = if (isChi) {
            detectYaku(decomp, hand.melds, closed, settings.winType, settings)
                .toMutableList()
                .also { list -> if (list.none { it.name.startsWith("Chiitoitsu") })
                    list += YakuEntry("Chiitoitsu 七対子", 2, true) }
        } else {
            detectYaku(decomp, hand.melds, closed, settings.winType, settings)
        }

        val realYaku = yaku.filter { !it.name.contains("Dora") && !it.name.contains("ドラ") }
        if (realYaku.isEmpty()) continue

        val han      = yaku.sumOf { it.han }
        val fu       = if (isChi) 25 else calcFu(decomp, hand.melds, settings.winType,
            closed && settings.winType == WinType.RON, settings.roundWind, settings.seatWind)
        val payment  = calcPayment(fu, han, settings.winType, isDealer, settings.gameMode)
        val honba    = settings.honba * 300
        val rbets    = settings.riichiBets * 1000

        val candidate = ScoreResult.Success(
            fu = fu, han = han, scoreName = scoreName(han),
            yaku = yaku, payment = payment,
            honbaBonus = honba, rBetBonus = rbets,
            total = payment.total + honba + rbets,
            isYakuman = false
        )
        if (best == null || candidate.total > best.total) best = candidate
    }

    return best ?: ScoreResult.Error("No hay yaku válidos. Necesitas al menos un yaku.")
}
