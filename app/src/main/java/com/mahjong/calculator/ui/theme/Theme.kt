package com.mahjong.calculator.ui.theme

import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// ─────────────────────────────────────────────────────────────────────────────
//  COLOUR PALETTE  — mirrors the CSS custom properties exactly
// ─────────────────────────────────────────────────────────────────────────────

// Page / surface
val PageBg      = Color(0xFFF0ECE4)   // aged parchment
val Surface     = Color(0xFFFAF8F4)
val Surface2    = Color(0xFFF3EFE8)
val Border      = Color(0xFFC9BFA8)
val BorderLight = Color(0xFFDDD6C5)

// Baize felt
val Felt        = Color(0xFF2D6A4F)
val FeltDark    = Color(0xFF1B4332)
val FeltLight   = Color(0xFF40916C)

// Tile face
val TileFace    = Color(0xFFFDFAF2)
val TileSide    = Color(0xFFC8B98A)
val TileBorder  = Color(0xFFB8A878)

// Suit colours
val ManColor    = Color(0xFFC0392B)
val ManDark     = Color(0xFF922B21)
val PinColor    = Color(0xFF1A5276)
val PinDark     = Color(0xFF154360)
val SouColor    = Color(0xFF1D6A2E)
val SouDark     = Color(0xFF145220)
val HonorColor  = Color(0xFF6C3483)
val AkadoraRed  = Color(0xFFE74C3C)

// Text
val TextPrimary = Color(0xFF2C2416)
val TextMid     = Color(0xFF5C4F3A)
val TextDim     = Color(0xFF9C8F78)

// Gold
val Gold        = Color(0xFFB7860B)
val GoldLight   = Color(0xFFD4A017)
val GoldPale    = Color(0xFFF5E5A0)

// Action
val RedAction   = Color(0xFFC0392B)
val RedPale     = Color(0xFFFDECEA)
val GreenPale   = Color(0xFFEAF4EC)

// ─────────────────────────────────────────────────────────────────────────────
//  MATERIAL THEME
// ─────────────────────────────────────────────────────────────────────────────

private val MahjongColorScheme = lightColorScheme(
    primary          = Felt,
    onPrimary        = TileFace,
    primaryContainer = FeltLight,
    secondary        = Gold,
    onSecondary      = TileFace,
    background       = PageBg,
    surface          = Surface,
    onSurface        = TextPrimary,
    outline          = Border,
    error            = RedAction,
)

// Use Noto Serif JP for display text and Noto Sans JP for body.
// In a real project add the font files under res/font/ and reference them here.
// Fallback to system serif/sans for now.
val NotoSerifFamily = FontFamily.Serif
val NotoSansFamily  = FontFamily.SansSerif

val MahjongTypography = Typography(
    displayLarge  = TextStyle(fontFamily = NotoSansFamily, fontWeight = FontWeight.Black,  fontSize = 34.sp),
    headlineLarge = TextStyle(fontFamily = NotoSansFamily, fontWeight = FontWeight.Bold,   fontSize = 22.sp),
    titleMedium   = TextStyle(fontFamily = NotoSansFamily, fontWeight = FontWeight.Bold,   fontSize = 16.sp),
    bodyLarge     = TextStyle(fontFamily = NotoSansFamily,  fontWeight = FontWeight.Normal, fontSize = 14.sp),
    bodyMedium    = TextStyle(fontFamily = NotoSansFamily,  fontWeight = FontWeight.Normal, fontSize = 13.sp),
    bodySmall     = TextStyle(fontFamily = NotoSansFamily,  fontWeight = FontWeight.Normal, fontSize = 11.sp),
    labelLarge    = TextStyle(fontFamily = NotoSansFamily,  fontWeight = FontWeight.Bold,   fontSize = 13.sp),
    labelMedium   = TextStyle(fontFamily = NotoSansFamily,  fontWeight = FontWeight.Bold,   fontSize = 11.sp),
    labelSmall    = TextStyle(fontFamily = NotoSansFamily,  fontWeight = FontWeight.Bold,   fontSize = 10.sp,
        letterSpacing = 0.08.sp),
)

@Composable
fun MahjongTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = MahjongColorScheme,
        typography  = MahjongTypography,
        content     = content
    )
}
