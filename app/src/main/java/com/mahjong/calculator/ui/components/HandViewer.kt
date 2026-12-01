@file:OptIn(ExperimentalLayoutApi::class)
package com.mahjong.calculator.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mahjong.calculator.model.*
import com.mahjong.calculator.ui.theme.*

// ─────────────────────────────────────────────────────────────────────────────
//  HAND VIEWER
//  Shows the current hand on the felt baize.
//  TenpaiBox removed — waits are indicated via keyboard highlights only.
// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun HandViewer(
    hand:            HandState,
    waits:           List<Tile>,    // kept in signature for badge in TopHandBar
    onRemoveClosed:  (Int)  -> Unit,
    onRemoveMeld:    (Int)  -> Unit,
    onRemoveWinning: ()     -> Unit,
    onWaitSelected:  (Tile) -> Unit, // kept for API compat; waits clicked on keyboard
    modifier:        Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0xFF3D8C68), Color(0xFF2D6A4F)),
                    radius = 800f
                )
            )
            .border(2.dp, FeltDark, RoundedCornerShape(10.dp))
            .padding(12.dp)
            .defaultMinSize(minHeight = 72.dp)
    ) {
        if (hand.totalTiles == 0) {
            Text(
                text      = "Selecciona fichas en el teclado",
                color     = Color.White.copy(alpha = 0.32f),
                fontSize  = 12.sp,
                fontStyle = FontStyle.Italic,
                modifier  = Modifier.align(Alignment.Center)
            )
        } else {
            HandTilesRow(hand, onRemoveClosed, onRemoveMeld, onRemoveWinning)
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  HAND TILES ROW
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun HandTilesRow(
    hand:            HandState,
    onRemoveClosed:  (Int)  -> Unit,
    onRemoveMeld:    (Int)  -> Unit,
    onRemoveWinning: ()     -> Unit
) {
    val sorted = hand.closed.sortedWith(compareBy({ suitOrder(it.suit) }, { it.num }))

    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalArrangement   = Arrangement.spacedBy(4.dp),
        modifier              = Modifier.fillMaxWidth()
    ) {
        // Closed tiles
        sorted.forEach { tile ->
            val realIdx = hand.closed.indexOf(tile)
            TileView(
                tile    = tile,
                size    = TileSize.SMALL,
                onClick = { onRemoveClosed(realIdx) }
            )
        }

        // Separator before melds
        if (hand.melds.isNotEmpty()) {
            ThinDivider(height = 42.dp)
        }

        // Melds
        hand.melds.forEachIndexed { mi, meld ->
            MeldGroupView(meld = meld, onRemove = { onRemoveMeld(mi) })
            Spacer(Modifier.width(4.dp))
        }

        // Winning tile
        if (hand.winningTile != null) {
            ThinDivider(height = 42.dp)
            Box {
                TileView(
                    tile      = hand.winningTile,
                    size      = TileSize.SMALL,
                    highlight = true,
                    onClick   = { onRemoveWinning() }
                )
                Text(
                    text       = "AGARI",
                    color      = GoldPale,
                    fontSize   = 7.sp,
                    fontWeight = FontWeight.Bold,
                    modifier   = Modifier
                        .align(Alignment.TopCenter)
                        .offset(y = (-9).dp)
                        .background(FeltDark, RoundedCornerShape(2.dp))
                        .padding(horizontal = 3.dp)
                )
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  MELD GROUP
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun MeldGroupView(meld: Meld, onRemove: () -> Unit) {
    Box(
        modifier = Modifier
            .background(Color.Black.copy(alpha = 0.2f), RoundedCornerShape(4.dp))
            .border(0.5.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(4.dp))
            .padding(4.dp)
            .clickable { onRemove() }
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text       = meld.label,
                color      = GoldPale,
                fontSize   = 7.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(2.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                meld.tiles.forEachIndexed { i, tile ->
                    val sideways = i == 0 &&
                        (meld.type == MeldType.CHI || meld.type == MeldType.KAN_OPEN)
                    TileView(tile = tile, size = TileSize.SMALL, sideways = sideways)
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  HELPERS
// ─────────────────────────────────────────────────────────────────────────────

private fun suitOrder(s: Suit) = when (s) {
    Suit.MAN -> 0; Suit.PIN -> 1; Suit.SOU -> 2; Suit.HONOR -> 3
}

@Composable
private fun ThinDivider(height: Dp) {
    Box(
        modifier = Modifier
            .width(2.dp)
            .height(height)
            .background(Color.White.copy(alpha = 0.28f), RoundedCornerShape(1.dp))
    )
}
