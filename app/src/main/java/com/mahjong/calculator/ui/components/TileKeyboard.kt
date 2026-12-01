package com.mahjong.calculator.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mahjong.calculator.model.*

// ─────────────────────────────────────────────────────────────────────────────
//  TILE KEYBOARD
//  Each suit row is a single horizontal Row using weight(1f) on every tile,
//  so ALL tiles (9 numbers + 1 akadora = 10, or 7 honours) fit in ONE line
//  regardless of screen width.
//  No FlowRow — no wrapping ever.
// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun TileKeyboard(
    gameMode:  Int,
    meldMode:  MeldMode,
    waits:     List<Tile> = emptyList(),
    exhausted:  Set<String> = emptySet(),
    onTile:    (Tile) -> Unit,
    modifier:  Modifier = Modifier
) {
    val waitKeys   = waits.map { it.key }.toSet()
    val tenpaiMode = waits.isNotEmpty()

    Column(
        modifier            = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        SuitRow(Suit.MAN, meldMode, tenpaiMode, waitKeys, exhausted, onTile)
        SuitRow(Suit.PIN, meldMode, tenpaiMode, waitKeys, exhausted, onTile)
        SuitRow(Suit.SOU, meldMode, tenpaiMode, waitKeys, exhausted, onTile)
        HonourRow(meldMode, tenpaiMode, waitKeys, exhausted, onTile)
    }
}

// ─── Number suit row: 9 tiles + 1 akadora = 10 items, all in one line ────────

@Composable
private fun SuitRow(
    suit:       Suit,
    meldMode:   MeldMode,
    tenpaiMode: Boolean,
    waitKeys:   Set<String>,
    exhausted:  Set<String>,
    onTile:     (Tile) -> Unit
) {
    Row(
        modifier              = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        for (n in 1..9) {
            val tile   = Tile(suit, n)
            val dimmed = tileIsDimmed(tile, meldMode, tenpaiMode, waitKeys, exhausted)
            val wait   = tenpaiMode && waitKeys.contains(tile.key)
            TileView(
                tile       = tile,
                size       = TileSize.KEY,        // compact keyboard size
                dimmed     = dimmed,
                tenpaiWait = wait,
                onClick    = if (!dimmed) ({ onTile(tile) }) else null,
                modifier   = Modifier.weight(1f)
            )
        }
        // Akadora — same key as num=5 but with red tint
        val aka    = Tile(suit, 5, akadora = true)
        val dimmed = tileIsDimmed(aka, meldMode, tenpaiMode, waitKeys, exhausted)
        val wait   = tenpaiMode && waitKeys.contains(aka.key)
        TileView(
            tile       = aka,
            size       = TileSize.KEY,
            dimmed     = dimmed,
            tenpaiWait = wait,
            onClick    = if (!dimmed) ({ onTile(aka) }) else null,
            modifier   = Modifier.weight(1f)
        )
    }
}

// ─── Honour row: 7 tiles in one line ─────────────────────────────────────────
// Always 7 (incl. 北) so Kokushi can be entered even in 3-player mode.

@Composable
private fun HonourRow(
    meldMode:   MeldMode,
    tenpaiMode: Boolean,
    waitKeys:   Set<String>,
    exhausted:  Set<String>,
    onTile:     (Tile) -> Unit
) {
    Row(
        modifier              = Modifier.fillMaxWidth(0.7f).wrapContentWidth(Alignment.CenterHorizontally),
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Tile.HONOR_LABELS.forEachIndexed { i, lbl ->
            val tile   = Tile(Suit.HONOR, i + 1, label = lbl)
            val dimmed = meldMode == MeldMode.CHI ||
                (tenpaiMode && !waitKeys.contains(tile.key))
            val wait   = tenpaiMode && waitKeys.contains(tile.key)
            TileView(
                tile       = tile,
                size       = TileSize.KEY,
                dimmed     = dimmed,
                tenpaiWait = wait,
                onClick    = if (!dimmed) ({ onTile(tile) }) else null,
                modifier   = Modifier.weight(1f)
            )
        }
    }
}

// ─── Dimming logic ────────────────────────────────────────────────────────────

private fun tileIsDimmed(
    tile:       Tile,
    meldMode:   MeldMode,
    tenpaiMode: Boolean,
    waitKeys:   Set<String>,
    exhausted:  Set<String>
): Boolean {
    val exhaustedKey = if (tile.akadora) "${tile.suit}_aka"
    else "${tile.suit}_${tile.num}"
    if (exhausted.contains(exhaustedKey)) return true
    if (tenpaiMode) return !waitKeys.contains(tile.key)
    if (meldMode == MeldMode.CHI) {
        if (tile.suit == Suit.HONOR) return true
        if (tile.num > 7) return true
    }
    return false
}
