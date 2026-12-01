package com.mahjong.calculator.model

enum class Suit { MAN, PIN, SOU, HONOR }

data class Tile(
    val suit:     Suit,
    val num:      Int,
    val akadora:  Boolean = false,
    val label:    String  = ""
) {
    val key: String get() = when (suit) {
        Suit.HONOR -> "z$num"
        Suit.MAN   -> "m$num"
        Suit.PIN   -> "p$num"
        Suit.SOU   -> "s$num"
    }
    fun displayLabel(): String = when (suit) {
        Suit.HONOR -> label.ifBlank { HONOR_LABELS.getOrElse(num - 1) { "?" } }
        else       -> num.toString()
    }
    fun suitSymbol(): String = when (suit) {
        Suit.MAN -> "萬"; Suit.PIN -> "筒"; Suit.SOU -> "索"; Suit.HONOR -> ""
    }
    companion object {
        val HONOR_LABELS    = listOf("東", "南", "西", "北", "白", "発", "中")
        // 3-player still shows 北 for Kokushi (北 is always available for selection)
        val HONOR_LABELS_3P = listOf("東", "南", "西", "北", "白", "発", "中")
    }
}

fun tilesEqual(a: Tile, b: Tile) = a.suit == b.suit && a.num == b.num
fun Tile.isTerminal()   = suit != Suit.HONOR && (num == 1 || num == 9)
fun Tile.isHonor()      = suit == Suit.HONOR
fun Tile.isYaochuuhai() = isTerminal() || isHonor()
fun Tile.isSimple()     = !isYaochuuhai()
fun Tile.isDragon()     = suit == Suit.HONOR && num >= 5
fun Tile.isWind()       = suit == Suit.HONOR && num <= 4
fun Tile.isValueTile(roundWind: Int, seatWind: Int) =
    isHonor() && (isDragon() || num == roundWind || num == seatWind)
fun Tile.isGreen() =
    (suit == Suit.SOU && num in listOf(2, 3, 4, 6, 8)) || (suit == Suit.HONOR && num == 6)

// ─── Meld ────────────────────────────────────────────────────────────────────
enum class MeldType { CHI, PON, KAN_OPEN, KAN_CLOSED }

data class Meld(val type: MeldType, val tiles: List<Tile>) {
    val label: String get() = when (type) {
        MeldType.CHI        -> "CHI"
        MeldType.PON        -> "PON"
        MeldType.KAN_OPEN   -> "KAN"
        MeldType.KAN_CLOSED -> "CLOSED KAN"
    }
    val isKan: Boolean get() = type == MeldType.KAN_OPEN || type == MeldType.KAN_CLOSED
}

// ─── Hand ────────────────────────────────────────────────────────────────────
data class HandState(
    val closed:      List<Tile> = emptyList(),
    val melds:       List<Meld> = emptyList(),
    val winningTile: Tile?      = null
) {
    val kanCount:       Int get() = melds.count { it.isKan }
    val handMax:        Int get() = 13 + kanCount
    val meldTileCount:  Int get() = melds.sumOf { it.tiles.size }
    val totalTiles:     Int get() = closed.size + meldTileCount + if (winningTile != null) 1 else 0
    val allTiles:  List<Tile> get() = closed + melds.flatMap { it.tiles } + listOfNotNull(winningTile)
    fun isClosedHand() = melds.none {
        it.type == MeldType.CHI || it.type == MeldType.PON || it.type == MeldType.KAN_OPEN
    }
    fun exhaustedTileKeys(): Set<String> {
        val keys = mutableSetOf<String>()

        // Agrupa por suit+num (incluyendo akas en su grupo numérico)
        // para detectar si las 4 copias totales están agotadas
        val countByNum = allTiles.groupBy { "${it.suit}_${it.num}" }

        countByNum.filter { it.value.size >= 4 }.keys.forEach { keys.add(it) }

        // Aka agotada: si ya hay 1 aka de ese tipo en mano
        allTiles
            .filter { it.akadora }
            .groupBy { "${it.suit}_aka" }
            .filter { it.value.size >= 1 }
            .keys
            .forEach { keys.add(it) }

        // Aka desactivada si el total de ese num ya es 4
        // (aunque no haya aka, no hay sitio para ella)
        allTiles
            .groupBy { "${it.suit}_${it.num}" }
            .filter { it.value.size >= 4 }
            .forEach { (key, _) ->
                // Extraer suit del key para construir la aka key
                val suit = key.substringBefore("_")
                keys.add("${suit}_aka")
            }

        return keys
    }
}

// ─── Settings ────────────────────────────────────────────────────────────────
data class GameSettings(
    val roundWind:  Int     = 1,
    val seatWind:   Int     = 1,
    val dora:       Int     = 0,
    val uraDora:    Int     = 0,
    val honba:      Int     = 0,
    val riichiBets: Int     = 0,
    val riichi:     Boolean = false,
    val ippatsu:    Boolean = false,
    val daburi:     Boolean = false,
    val haitei:     Boolean = false,
    val chankan:    Boolean = false,
    val rinshan:    Boolean = false,
    val winType:    WinType = WinType.TSUMO,
    val gameMode:   Int     = 4
)

enum class WinType { TSUMO, RON }

// ─── MeldMode ────────────────────────────────────────────────────────────────
enum class MeldMode {
    NORMAL, CHI, PON, KAN_OPEN, KAN_CLOSED;

    val label: String get() = when (this) {
        NORMAL     -> "Normal"
        CHI        -> "CHI"
        PON        -> "PON"
        KAN_OPEN   -> "KAN"
        KAN_CLOSED -> "CLOSED KAN"
    }
    val hint: String get() = when (this) {
        CHI        -> "Selecciona la ficha más baja de la escalera"
        PON        -> "Selecciona la ficha (×3 automático)"
        KAN_OPEN   -> "Selecciona la ficha (×4 automático)"
        KAN_CLOSED -> "Selecciona la ficha (×4 automático)"
        else       -> ""
    }
}

// ─── Result ──────────────────────────────────────────────────────────────────
data class YakuEntry(val name: String, val han: Int, val closed: Boolean)

data class PaymentInfo(
    val type:           WinType,
    val total:          Int,
    val dealerEach:     Int?,
    val nonDealerEach:  Int?
)

sealed class ScoreResult {
    data class Error(val message: String)   : ScoreResult()
    data class Success(
        val fu:         Int,
        val han:        Int,
        val scoreName:  String,
        val yaku:       List<YakuEntry>,
        val payment:    PaymentInfo,
        val honbaBonus: Int,
        val rBetBonus:  Int,
        val total:      Int,
        val isYakuman:  Boolean
    ) : ScoreResult()
}
