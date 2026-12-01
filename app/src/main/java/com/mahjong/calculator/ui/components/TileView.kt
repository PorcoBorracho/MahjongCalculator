package com.mahjong.calculator.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.mahjong.calculator.R
import com.mahjong.calculator.model.*
import com.mahjong.calculator.ui.theme.*

// ─────────────────────────────────────────────────────────────────────────────
//  TILE SIZES
//  KEY  — compact keyboard tile (fills available width via weight modifier)
//         aspect ratio 3:4, roughly 34×46dp at reference width
//  SMALL — hand display tile
//  LARGE — standalone display (not used in keyboard anymore)
// ─────────────────────────────────────────────────────────────────────────────

enum class TileSize(
    val fixedWidth: Dp?,   // null = fill available space (use with weight modifier)
    val h:          Dp
) {
    KEY(null, 40.dp),      // width = weight(1f), height fixed — fits 10 per row
    LARGE(44.dp, 60.dp),
    MEDIUM(36.dp, 50.dp),
    SMALL(30.dp, 42.dp),
    TENPAI(32.dp, 44.dp)
}

// ─────────────────────────────────────────────────────────────────────────────
//  TILE → DRAWABLE RESOURCE
// ─────────────────────────────────────────────────────────────────────────────

fun tileDrawable(tile: Tile): Int = when (tile.suit) {
    Suit.MAN -> when {
        tile.akadora -> R.drawable.tile_aka5man
        else -> when (tile.num) {
            1 -> R.drawable.tile_1man; 2 -> R.drawable.tile_2man; 3 -> R.drawable.tile_3man
            4 -> R.drawable.tile_4man; 5 -> R.drawable.tile_5man; 6 -> R.drawable.tile_6man
            7 -> R.drawable.tile_7man; 8 -> R.drawable.tile_8man; else -> R.drawable.tile_9man
        }
    }
    Suit.PIN -> when {
        tile.akadora -> R.drawable.tile_aka5pin
        else -> when (tile.num) {
            1 -> R.drawable.tile_1pin; 2 -> R.drawable.tile_2pin; 3 -> R.drawable.tile_3pin
            4 -> R.drawable.tile_4pin; 5 -> R.drawable.tile_5pin; 6 -> R.drawable.tile_6pin
            7 -> R.drawable.tile_7pin; 8 -> R.drawable.tile_8pin; else -> R.drawable.tile_9pin
        }
    }
    Suit.SOU -> when {
        tile.akadora -> R.drawable.tile_aka5sou
        else -> when (tile.num) {
            1 -> R.drawable.tile_1sou; 2 -> R.drawable.tile_2sou; 3 -> R.drawable.tile_3sou
            4 -> R.drawable.tile_4sou; 5 -> R.drawable.tile_5sou; 6 -> R.drawable.tile_6sou
            7 -> R.drawable.tile_7sou; 8 -> R.drawable.tile_8sou; else -> R.drawable.tile_9sou
        }
    }
    Suit.HONOR -> when (tile.num) {
        1 -> R.drawable.tile_ton;  2 -> R.drawable.tile_nan
        3 -> R.drawable.tile_xia;  4 -> R.drawable.tile_pei
        5 -> R.drawable.tile_haku; 6 -> R.drawable.tile_hatsu
        else -> R.drawable.tile_chun
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  TILE COMPOSABLE
// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun TileView(
    tile:       Tile,
    size:       TileSize     = TileSize.LARGE,
    onClick:    (() -> Unit)? = null,
    highlight:  Boolean      = false,
    tenpaiWait: Boolean      = false,
    dimmed:     Boolean      = false,
    sideways:   Boolean      = false,
    modifier:   Modifier     = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val cornerRadius = 4.dp
    val elevation    = if (isPressed) 1.dp else if (size == TileSize.KEY) 2.dp else 4.dp

    val borderColor = when {
        highlight || tenpaiWait -> GoldLight
        else                    -> TileBorder
    }
    val borderWidth = if (highlight || tenpaiWait) 2.dp else 1.dp

    val faceGradient = if (tenpaiWait)
        Brush.linearGradient(listOf(Color(0xFFFFFDF5), Color(0xFFFDF7E0), Color(0xFFF8EFCC)))
    else
        Brush.linearGradient(listOf(Color(0xFFFEFCF5), Color(0xFFF8F3E4), Color(0xFFF0EACF)))

    // For KEY size, width comes from the parent Row via Modifier.weight(1f).
    // For all other sizes, use the fixed width.
    val sizeModifier = when {
        size.fixedWidth != null && !sideways -> modifier.size(size.fixedWidth, size.h)
        size.fixedWidth != null &&  sideways -> modifier.size(size.h, size.fixedWidth)
        else /* KEY — fills width */         -> modifier.height(size.h)
    }

    Box(
        contentAlignment = Alignment.BottomCenter,
        modifier = sizeModifier
            .graphicsLayer {
                alpha     = if (dimmed) 0.22f else 1f
                rotationZ = if (sideways) 90f else 0f
            }
            .shadow(
                elevation    = elevation,
                shape        = RoundedCornerShape(cornerRadius),
                ambientColor = Color(0x33000000),
                spotColor    = if (tenpaiWait) Color(0x44B8860B) else Color(0x44000000)
            )
    ) {
        // Sandy depth strip (skip for KEY to keep things clean at small sizes)
        if (size != TileSize.KEY) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = 0.dp)
                    .offset(y = 3.dp)
                    .clip(RoundedCornerShape(cornerRadius))
                    .background(TileSide)
            )
        }

        // Ivory face
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(cornerRadius))
                .background(faceGradient)
                .border(borderWidth, borderColor, RoundedCornerShape(cornerRadius))
                .then(
                    if (onClick != null)
                        Modifier.clickable(
                            interactionSource = interactionSource,
                            indication        = null
                        ) { onClick() }
                    else Modifier
                )
        ) {
            // Symbol SVG icon — no border/bg paths, just the coloured symbol
            Image(
                painter            = painterResource(id = tileDrawable(tile)),
                contentDescription = tile.displayLabel(),
                modifier           = Modifier
                    .fillMaxSize()
                    .padding(if (size == TileSize.KEY) 2.dp else 4.dp)
            )

            // Tenpai wait highlight ring
            if (tenpaiWait) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .border(2.dp, GoldLight.copy(alpha = 0.3f), RoundedCornerShape(cornerRadius))
                )
            }
        }
    }
}
