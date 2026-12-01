package com.mahjong.calculator

import androidx.lifecycle.ViewModel
import com.mahjong.calculator.model.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class UiState(
    val hand:      HandState    = HandState(),
    val settings:  GameSettings = GameSettings(),
    val meldMode:  MeldMode     = MeldMode.NORMAL,
    val waits:     List<Tile>   = emptyList(),
    val result:    ScoreResult? = null,
    val toast:     String?      = null,
    val showResult: Boolean     = false   // result drawer visibility
)

class MainViewModel : ViewModel() {

    private val _ui = MutableStateFlow(UiState())
    val ui: StateFlow<UiState> = _ui.asStateFlow()

    // ── TILE INPUT ────────────────────────────────────────────────────────

    fun onTileClicked(tile: Tile) {
        val s    = _ui.value
        val hand = s.hand
        val mode = s.meldMode

        val totalClosed   = hand.closed.size
        val meldTileCount = hand.meldTileCount
        val totalTiles    = hand.totalTiles
        val MAX           = hand.handMax

        when (mode) {
            MeldMode.NORMAL -> {
                if (totalTiles >= MAX + 1) { toast("La mano ya tiene ${MAX + 1} fichas"); return }

                // Contar cuántas veces aparece esta tile ya en la mano completa
                val alreadyInHand = hand.allTiles.count { tilesEqual(it, tile) }
                if (alreadyInHand + 1 > 4) { toast("Ya hay 4 fichas de este tipo"); return }

                val newHand = if (totalTiles == MAX)
                    hand.copy(winningTile = tile)
                else
                    hand.copy(closed = hand.closed + tile)
                _ui.update { it.copy(hand = newHand, meldMode = MeldMode.NORMAL, result = null) }
                checkTenpai()
            }
            MeldMode.PON -> {
                if (meldTileCount + totalClosed + 3 > 13) { toast("No hay espacio para PON"); return }

                // Contar cuántas veces aparece esta tile ya en la mano completa
                val alreadyInHand = hand.allTiles.count { tilesEqual(it, tile) }
                if (alreadyInHand + 3 > 4) { toast("Ya hay 4 fichas de este tipo"); return }

                val meld = Meld(MeldType.PON, listOf(tile, tile, tile))
                _ui.update { it.copy(hand = hand.copy(melds = hand.melds + meld),
                    meldMode = MeldMode.NORMAL, result = null) }
                checkTenpai()
            }
            MeldMode.KAN_OPEN -> {
                val ek = hand.kanCount
                if (meldTileCount + totalClosed + 4 > 13 + ek + 1) { toast("No hay espacio para KAN"); return }

                // Contar cuántas veces aparece esta tile ya en la mano completa
                val alreadyInHand = hand.allTiles.count { tilesEqual(it, tile) }
                if (alreadyInHand + 4 > 4) { toast("Ya hay 4 fichas de este tipo"); return }

                val meld = Meld(MeldType.KAN_OPEN, List(4) { tile })
                _ui.update { it.copy(hand = hand.copy(melds = hand.melds + meld),
                    meldMode = MeldMode.NORMAL, result = null) }
                checkTenpai()
            }
            MeldMode.KAN_CLOSED -> {
                val ek = hand.kanCount
                if (meldTileCount + totalClosed + 4 > 13 + ek + 1) { toast("No hay espacio para KAN"); return }

                // Contar cuántas veces aparece esta tile ya en la mano completa
                val alreadyInHand = hand.allTiles.count { tilesEqual(it, tile) }
                if (alreadyInHand + 4 > 4) { toast("Ya hay 4 fichas de este tipo"); return }

                val meld = Meld(MeldType.KAN_CLOSED, List(4) { tile })
                _ui.update { it.copy(hand = hand.copy(melds = hand.melds + meld),
                    meldMode = MeldMode.NORMAL, result = null) }
                checkTenpai()
            }
            MeldMode.CHI -> {
                if (tile.suit == Suit.HONOR) { toast("CHI no puede usarse con honores"); return }
                if (tile.num > 7) { toast("CHI desde ${tile.num} es imposible"); return }
                if (meldTileCount + totalClosed + 3 > 13) { toast("No hay espacio para CHI"); return }
                val meld = Meld(MeldType.CHI, listOf(
                    tile,
                    Tile(tile.suit, tile.num + 1),
                    Tile(tile.suit, tile.num + 2)
                ))
                _ui.update { it.copy(hand = hand.copy(melds = hand.melds + meld),
                    meldMode = MeldMode.NORMAL, result = null) }
                checkTenpai()
            }
        }
    }

    // Toggle meld mode: pressing the active mode returns to NORMAL
    fun setMeldMode(mode: MeldMode) {
        val next = if (_ui.value.meldMode == mode && mode != MeldMode.NORMAL) MeldMode.NORMAL else mode
        _ui.update { it.copy(meldMode = next) }
    }

    // ── HAND EDITING ──────────────────────────────────────────────────────

    fun removeClosedTile(index: Int) {
        _ui.update { s ->
            s.copy(hand = s.hand.copy(closed = s.hand.closed.toMutableList().also { it.removeAt(index) }),
                result = null)
        }
        checkTenpai()
    }

    fun removeMeld(index: Int) {
        _ui.update { s ->
            s.copy(hand = s.hand.copy(melds = s.hand.melds.toMutableList().also { it.removeAt(index) }),
                result = null)
        }
        checkTenpai()
    }

    fun removeWinningTile() {
        _ui.update { it.copy(hand = it.hand.copy(winningTile = null), result = null) }
        checkTenpai()
    }

    fun setWinningTile(tile: Tile) {
        _ui.update { it.copy(hand = it.hand.copy(winningTile = tile), result = null, waits = emptyList()) }
    }

    fun clearHand() {
        _ui.update { it.copy(
            hand       = HandState(),
            meldMode   = MeldMode.NORMAL,
            waits      = emptyList(),
            result     = null,
            showResult = false
        )}
    }

    // ── SETTINGS ─────────────────────────────────────────────────────────

    fun setGameMode(mode: Int) {
        _ui.update { it.copy(
            settings = it.settings.copy(
                gameMode  = mode,
                // Norte always stays valid (needed for Kokushi in 3p)
                seatWind  = it.settings.seatWind
            ),
            hand       = HandState(),
            meldMode   = MeldMode.NORMAL,
            waits      = emptyList(),
            result     = null,
            showResult = false
        )}
    }

    fun updateSettings(s: GameSettings) = _ui.update { it.copy(settings = s, result = null) }

    fun adjustCounter(field: String, delta: Int) {
        val s = _ui.value.settings
        val new = when (field) {
            "dora"       -> s.copy(dora       = (s.dora       + delta).coerceIn(0, 10))
            "uraDora"    -> s.copy(uraDora     = (s.uraDora    + delta).coerceIn(0, 10))
            "honba"      -> s.copy(honba       = (s.honba      + delta).coerceIn(0, 30))
            "riichiBets" -> s.copy(riichiBets  = (s.riichiBets + delta).coerceIn(0, 8))
            else -> s
        }
        _ui.update { it.copy(settings = new, result = null) }
    }

    fun toggleFlag(field: String) {
        var s = _ui.value.settings
        s = when (field) {
            "riichi"  -> s.copy(riichi  = !s.riichi, daburi = false).let { if (!it.riichi && !it.daburi) it.copy(ippatsu = false) else it }
            "ippatsu" -> s.copy(ippatsu = !s.ippatsu, rinshan = false, haitei = false).let { if (it.ippatsu && (!it.riichi && !it.daburi)) it.copy(riichi = true) else it }
            "daburi"  -> s.copy(daburi  = !s.daburi, riichi = false).let { if (!it.riichi && !it.daburi) it.copy(ippatsu = false) else it }
            "haitei"  -> s.copy(haitei  = !s.haitei, ippatsu = false, rinshan = false, chankan = false)
            "rinshan" -> { if (s.winType == WinType.TSUMO) s.copy(rinshan  = !s.rinshan,  chankan = false, ippatsu = false, haitei = false) else s }
            "chankan" -> s.copy(chankan  = !s.chankan, rinshan = false, haitei = false)
            else      -> s
        }
        _ui.update { it.copy(settings = s, result = null) }
    }

    fun setWinType(type: WinType) =
        _ui.update {
            it.copy(
                settings = it.settings.copy(
                    winType = type,
                    rinshan = if (type == WinType.RON) false else it.settings.rinshan
                ),
                result = null
            )
        }

    // ── CALCULATE ────────────────────────────────────────────────────────

    fun calculate() {
        val result = calculate(_ui.value.hand, _ui.value.settings)
        _ui.update { it.copy(result = result, showResult = true) }
    }

    fun hideResult() = _ui.update { it.copy(showResult = false) }

    // ── TENPAI CHECK ─────────────────────────────────────────────────────

    private fun checkTenpai() {
        val s    = _ui.value
        val hand = s.hand
        if (hand.totalTiles != hand.handMax || hand.winningTile != null) {
            _ui.update { it.copy(waits = emptyList()) }
            return
        }
        val waits = findWaits(hand, s.settings.gameMode)
        _ui.update { it.copy(waits = waits) }
    }

    // ── TOAST ─────────────────────────────────────────────────────────────

    private fun toast(msg: String) = _ui.update { it.copy(toast = msg) }
    fun clearToast() = _ui.update { it.copy(toast = null) }
}
