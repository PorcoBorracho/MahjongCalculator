package com.mahjong.calculator.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mahjong.calculator.MainViewModel
import com.mahjong.calculator.model.*
import com.mahjong.calculator.ui.components.*
import com.mahjong.calculator.ui.theme.*

// ─────────────────────────────────────────────────────────────────────────────
//  MAIN SCREEN
//  Layout mirrors the approved mockup:
//   ┌──────────────────────────────────┐
//   │  TOP BAR (hand, fixed)           │ ← no scroll
//   ├──────────────────────────────────┤
//   │  SCROLL AREA                     │ ← meld bar, keyboard, win-type, settings
//   ├──────────────────────────────────┤
//   │  CALCULAR button (fixed)         │ ← no scroll
//   └──────────────────────────────────┘
//   Result slides up from the bottom as a sheet over the fixed button area.
// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun MainScreen(vm: MainViewModel, modifier: Modifier = Modifier) {
    val state by vm.ui.collectAsState()
    var showModeSheet by remember { mutableStateOf(false) }

    // Toast effect
    state.toast?.let { msg ->
        LaunchedEffect(msg) {
            kotlinx.coroutines.delay(2500)
            vm.clearToast()
        }
    }

    // Keyboard is locked when hand is full
    val keyboardLocked = state.hand.totalTiles >= state.hand.handMax + 1

    Box(modifier = modifier.background(PageBg)) {

        Column(modifier = Modifier.fillMaxSize()) {

            // ════ FIXED TOP BAR — hand display ═══════════════════════════════
            TopHandBar(
                hand        = state.hand,
                waits       = state.waits,
                gameMode    = state.settings.gameMode,
                onRemoveClosed  = { vm.removeClosedTile(it) },
                onRemoveMeld    = { vm.removeMeld(it) },
                onRemoveWinning = { vm.removeWinningTile() },
                onWaitSelected  = { vm.setWinningTile(it) },
                onClear         = { vm.clearHand() },
                onModeClick     = { showModeSheet = true }
            )

            // ════ SCROLLABLE MIDDLE ═══════════════════════════════════════════
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
            ) {
                // Meld mode bar
                Column(
                    modifier = Modifier
                        .background(Surface2)
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    MeldModeBar(
                        current  = state.meldMode,
                        onSelect = { vm.setMeldMode(it) }
                    )
                }

                HorizontalDivider(color = BorderLight)

                // Tile keyboard (locked when hand full)
                Box(
                    modifier = Modifier
                        .background(Surface2)
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    TileKeyboard(
                        gameMode = state.settings.gameMode,
                        meldMode = if (keyboardLocked) MeldMode.NORMAL else state.meldMode,
                        waits    = state.waits,
                        exhausted   = state.hand.exhaustedTileKeys(),
                        onTile   = { if (!keyboardLocked || state.waits.isNotEmpty()) vm.onTileClicked(it) },
                        modifier = if (keyboardLocked && state.waits.isEmpty())
                            Modifier.graphicsLayerAlpha(0.18f)
                        else Modifier
                    )
                }

                HorizontalDivider(color = BorderLight)

                // Win type bar — always visible, outside accordion
                WinTypeBar(
                    current  = state.settings.winType,
                    onSelect = { vm.setWinType(it) }
                )

                HorizontalDivider(color = BorderLight)

                // Settings accordions
                Column(
                    modifier = Modifier
                        .background(PageBg)
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SettingsPanel(
                        settings   = state.settings,
                        onSettings = { vm.updateSettings(it) },
                        onCounter  = { field, delta -> vm.adjustCounter(field, delta) },
                        onToggle   = { vm.toggleFlag(it) }
                    )
                }

                Spacer(Modifier.height(8.dp))
            }

            // ════ FIXED BOTTOM — CALCULAR button ═════════════════════════════
            Column(
                modifier = Modifier
                    .background(FeltDark)
                    .fillMaxWidth()
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .background(Felt)
                        .clickable { vm.calculate() }
                ) {
                    Text(
                        "CALCULAR",
                        color         = TileFace,
                        fontSize      = 17.sp,
                        fontWeight    = FontWeight.Black,
                        fontFamily    = NotoSerifFamily,
                        letterSpacing = 0.18.sp
                    )
                }
            }
        }

        // ════ RESULT BOTTOM SHEET ═════════════════════════════════════════════
        if (state.showResult && state.result != null) {
            // Scrim
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.35f))
                    .clickable(indication = null,
                        interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
                    ) { vm.hideResult() }
            )
            ResultSheet(
                result  = state.result,
                onClose = { vm.hideResult() },
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }

        // ════ GAME MODE BOTTOM SHEET ══════════════════════════════════════════
        if (showModeSheet) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.4f))
                    .clickable(indication = null,
                        interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
                    ) { showModeSheet = false }
            )
            GameModeSheet(
                current  = state.settings.gameMode,
                onSelect = { vm.setGameMode(it); showModeSheet = false },
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }

        // ════ TOAST ═══════════════════════════════════════════════════════════
        state.toast?.let { msg ->
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .padding(top = 16.dp, start = 24.dp, end = 24.dp)
            ) {
                Text(
                    msg,
                    color      = Color.White,
                    fontSize   = 13.sp,
                    fontWeight = FontWeight.Medium,
                    textAlign  = TextAlign.Center,
                    modifier   = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color(0xFFC0392B))
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                )
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  TOP HAND BAR
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun TopHandBar(
    hand:            HandState,
    waits:           List<Tile>,
    gameMode:        Int,
    onRemoveClosed:  (Int)  -> Unit,
    onRemoveMeld:    (Int)  -> Unit,
    onRemoveWinning: ()     -> Unit,
    onWaitSelected:  (Tile) -> Unit,
    onClear:         ()     -> Unit,
    onModeClick:     ()     -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Felt)
            .then(
                Modifier // bottom shadow
            )
    ) {
        // Meta row: count + clear + mode button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment     = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment     = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "${hand.totalTiles} fichas",
                    color      = TileFace.copy(alpha = 0.55f),
                    fontSize   = 11.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = NotoSansFamily
                )
                if (waits.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .background(GoldLight, RoundedCornerShape(12.dp))
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text("⏳ TENPAI", color = Color.White, fontSize = 10.sp,
                            fontWeight = FontWeight.Bold, letterSpacing = 0.08.sp)
                    }
                }
            }
            Row(
                verticalAlignment     = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Clear button
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .height(28.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .border(1.dp, TileFace.copy(alpha = 0.3f), RoundedCornerShape(14.dp))
                        .clickable { onClear() }
                        .padding(horizontal = 10.dp)
                ) {
                    Text("✕ Limpiar", color = TileFace.copy(alpha = 0.65f),
                        fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
                // Game mode icon button
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .height(28.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(TileFace.copy(alpha = 0.15f))
                        .border(1.dp, TileFace.copy(alpha = 0.25f), RoundedCornerShape(14.dp))
                        .clickable { onModeClick() }
                        .padding(horizontal = 10.dp)
                ) {
                    Text("👥 ${gameMode}P", color = GoldPale,
                        fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Hand tiles area
        HandViewer(
            hand            = hand,
            waits           = waits,
            onRemoveClosed  = onRemoveClosed,
            onRemoveMeld    = onRemoveMeld,
            onRemoveWinning = onRemoveWinning,
            onWaitSelected  = onWaitSelected
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  RESULT BOTTOM SHEET
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun ResultSheet(
    result:   ScoreResult?,
    onClose:  () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
            .background(Surface)
            .padding(bottom = 24.dp)
    ) {
        // Handle + close
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment     = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(36.dp).height(4.dp)
                    .background(BorderLight, RoundedCornerShape(2.dp))
            )
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(24.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Surface2)
                    .border(1.dp, Border, RoundedCornerShape(12.dp))
                    .clickable { onClose() }
            ) {
                Text("✕", fontSize = 11.sp, color = TextDim)
            }
        }

        // Content
        when (result) {
            null -> {}
            is ScoreResult.Error ->
                Text(result.message, color = RedAction, fontSize = 13.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .background(RedPale, RoundedCornerShape(8.dp))
                        .padding(14.dp))
            is ScoreResult.Success -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Score header
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val fhText = if (result.isYakuman) result.scoreName
                        else "${result.fu} fu · ${result.han} han · ${result.scoreName}"
                        Text(fhText, color = TextDim, fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold, letterSpacing = 0.15.sp)
                        Text(result.total.toString(), color = FeltDark,
                            fontSize = 48.sp, fontWeight = FontWeight.Black,
                            fontFamily = NotoSerifFamily, lineHeight = 50.sp)
                        Text("PUNTOS", color = TextDim, fontSize = 10.sp,
                            fontWeight = FontWeight.Bold, letterSpacing = 0.25.sp)
                    }
                    HorizontalDivider(color = BorderLight)
                    // Payments
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        with(result.payment) {
                            if (type == WinType.TSUMO) {
                                if (dealerEach != null)
                                    SheetPayRow("Dealer paga", dealerEach.toString())
                                if (nonDealerEach != null)
                                    SheetPayRow(
                                        if (dealerEach != null) "Cada no-dealer" else "Cada jugador",
                                        nonDealerEach.toString())
                            } else {
                                SheetPayRow("Ron — pago único", total.toString())
                            }
                        }
                        if (result.honbaBonus > 0) SheetPayRow("Honba bonus", "+${result.honbaBonus}")
                        if (result.rBetBonus  > 0) SheetPayRow("Riichi bets",  "+${result.rBetBonus}")
                    }
                    HorizontalDivider(color = BorderLight)
                    // Yaku
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        result.yaku.forEach { y -> SheetYakuRow(y) }
                    }
                }
            }
        }
    }
}

@Composable
private fun SheetPayRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), Arrangement.SpaceBetween) {
        Text(label, color = TextMid, fontSize = 13.sp)
        Text(value, color = FeltDark, fontSize = 14.sp, fontWeight = FontWeight.Bold,
            fontFamily = NotoSerifFamily)
    }
}

@Composable
private fun SheetYakuRow(y: YakuEntry) {
    val isYk = y.han >= 13
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .background(if (isYk) Color(0xFFFFFBEA) else Surface2)
            .border(1.dp, if (isYk) GoldLight else BorderLight, RoundedCornerShape(6.dp))
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment     = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(y.name, color = TextMid, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            if (y.closed) {
                Spacer(Modifier.width(5.dp))
                Text("閉", color = SouDark, fontSize = 9.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .background(GreenPale, RoundedCornerShape(3.dp))
                        .padding(horizontal = 4.dp, vertical = 1.dp))
            }
        }
        val hanTxt = when { y.han >= 26 -> "二倍役満"; y.han >= 13 -> "役満"; else -> "${y.han} han" }
        Text(hanTxt, color = if (isYk) Gold else FeltDark,
            fontSize = 13.sp, fontWeight = FontWeight.Bold, fontFamily = NotoSerifFamily)
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  GAME MODE SHEET
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun GameModeSheet(
    current:  Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
            .background(Surface)
            .padding(20.dp)
    ) {
        Text(
            "Número de Jugadores",
            fontFamily = NotoSerifFamily, fontWeight = FontWeight.Bold,
            fontSize = 15.sp, color = TextMid, textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(16.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            listOf(4, 3).forEach { m ->
                val sel = m == current
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (sel) Felt else Surface2)
                        .border(2.dp, if (sel) FeltDark else Border, RoundedCornerShape(10.dp))
                        .clickable { onSelect(m) }
                        .padding(vertical = 14.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("$m", color = if (sel) TileFace else TextMid,
                            fontSize = 28.sp, fontWeight = FontWeight.Black,
                            fontFamily = NotoSerifFamily)
                        Text(if (m == 3) "Jugadores (San-ma)" else "Jugadores",
                            color = if (sel) TileFace.copy(0.8f) else TextDim,
                            fontSize = 11.sp)
                    }
                }
            }
        }
        Spacer(Modifier.height(28.dp))
    }
}

// ─── Helper: dim entire Modifier ─────────────────────────────────────────────
private fun Modifier.graphicsLayerAlpha(alpha: Float): Modifier =
    this.then(Modifier.graphicsLayer { this.alpha = alpha })
