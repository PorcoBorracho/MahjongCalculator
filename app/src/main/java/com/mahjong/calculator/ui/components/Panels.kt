package com.mahjong.calculator.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mahjong.calculator.model.*
import com.mahjong.calculator.ui.theme.*

// ─────────────────────────────────────────────────────────────────────────────
//  MELD MODE BAR  — CHI / PON / KAN / CLOSED KAN only (no Normal button)
//  Pressing an active button returns to Normal (logic in ViewModel.setMeldMode)
// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun MeldModeBar(
    current:  MeldMode,
    onSelect: (MeldMode) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(MeldMode.CHI, MeldMode.PON, MeldMode.KAN_OPEN, MeldMode.KAN_CLOSED)
                .forEach { mode ->
                    MeldModeBtn(mode, current, Modifier.weight(1f), onSelect)
                }
        }
        if (current != MeldMode.NORMAL) {
            Spacer(Modifier.height(6.dp))
            Text(
                text       = current.hint,
                color      = Gold,
                fontSize   = 11.sp,
                fontWeight = FontWeight.Medium,
                textAlign  = TextAlign.Center,
                modifier   = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFFFFFBEA), RoundedCornerShape(6.dp))
                    .border(1.dp, GoldLight, RoundedCornerShape(6.dp))
                    .padding(8.dp)
            )
        }
    }
}

@Composable
private fun MeldModeBtn(
    mode: MeldMode, current: MeldMode, modifier: Modifier, onSelect: (MeldMode) -> Unit
) {
    val selected = mode == current
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .height(40.dp)
            .clip(RoundedCornerShape(7.dp))
            .background(if (selected) Felt else Surface2)
            .border(1.5.dp, if (selected) FeltDark else Border, RoundedCornerShape(7.dp))
            .clickable { onSelect(mode) }
            .padding(horizontal = 4.dp)
    ) {
        Text(
            text       = mode.label,
            color      = if (selected) TileFace else TextMid,
            fontSize   = 11.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign  = TextAlign.Center
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  WIN TYPE BAR  (fixed strip below tile keyboard)
// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun WinTypeBar(
    current:  WinType,
    onSelect: (WinType) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(modifier = modifier.fillMaxWidth()) {
        WinBtn("TSUMO", current == WinType.TSUMO, isFirst = true)  { onSelect(WinType.TSUMO) }
        WinBtn("RON",   current == WinType.RON,   isFirst = false) { onSelect(WinType.RON) }
    }
}

@Composable
private fun RowScope.WinBtn(
    label: String, selected: Boolean, isFirst: Boolean, onClick: () -> Unit
) {
    val shape = if (isFirst) RoundedCornerShape(topStart = 0.dp, topEnd = 0.dp, bottomStart = 0.dp, bottomEnd = 0.dp)
                else         RoundedCornerShape(0.dp)
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .weight(1f)
            .height(40.dp)
            .background(if (selected) Felt else Surface2)
            .border(1.5.dp, if (selected) FeltDark else Border)
            .clickable { onClick() }
    ) {
        Text(label,
            color      = if (selected) TileFace else TextMid,
            fontSize   = 13.sp, fontWeight = FontWeight.Bold,
            textAlign  = TextAlign.Center)
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  SETTINGS PANEL  (three accordion sections, no emoji, no win type)
// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun SettingsPanel(
    settings:   GameSettings,
    onSettings: (GameSettings) -> Unit,
    onCounter:  (String, Int) -> Unit,
    onToggle:   (String) -> Unit,
    modifier:   Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {

        SettingsAccordion(
            title   = "Vientos de Ronda",
            summary = "${windLabel(settings.roundWind)} · ${windLabel(settings.seatWind)}"
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                WindSelector("Viento Predominante", settings.roundWind, maxWind = 4) {
                    onSettings(settings.copy(roundWind = it))
                }
                WindSelector("Viento del Jugador", settings.seatWind, maxWind = 4) {
                    onSettings(settings.copy(seatWind = it))
                }
            }
        }

        SettingsAccordion(
            title   = "Doras & Honbas",
            summary = "${settings.dora}·${settings.uraDora}·${settings.honba}·${settings.riichiBets}"
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    CounterItem("Doras",     settings.dora,      "dora",      onCounter, Modifier.weight(1f))
                    CounterItem("Ura Doras", settings.uraDora,   "uraDora",   onCounter, Modifier.weight(1f))
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    CounterItem("Honbas",     settings.honba,     "honba",     onCounter, Modifier.weight(1f))
                    CounterItem("Riichi Bet", settings.riichiBets,"riichiBets",onCounter, Modifier.weight(1f))
                }
            }
        }

        SettingsAccordion(
            title   = "Condiciones",
            summary = buildFlagsSummary(settings)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ToggleItem("Riichi",    settings.riichi,  "riichi",  onToggle, Modifier.weight(1f), true)
                    ToggleItem("Ippatsu",   settings.ippatsu, "ippatsu", onToggle, Modifier.weight(1f), true)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ToggleItem("2× Riichi", settings.daburi,  "daburi",  onToggle, Modifier.weight(1f), true)
                    ToggleItem("Últ. ficha",settings.haitei,  "haitei",  onToggle, Modifier.weight(1f), true)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ToggleItem("Chankan", settings.chankan,  "chankan",  onToggle, Modifier.weight(1f), true)
                    ToggleItem("Rinshan Kaihou",settings.rinshan,  "rinshan",  onToggle, Modifier.weight(1f), settings.winType == WinType.TSUMO)
                }
            }
        }
    }
}

private fun windLabel(w: Int) = listOf("東","南","西","北").getOrElse(w - 1) { "?" }
private fun buildFlagsSummary(s: GameSettings): String {
    val a = mutableListOf<String>()
    if (s.riichi)  a += "R"
    if (s.daburi)  a += "2×R"
    if (s.ippatsu) a += "I"
    if (s.haitei)  a += "H"
    if (s.chankan) a += "C"
    if (s.rinshan) a += "RK"
    return a.joinToString("·").ifEmpty { "—" }
}

// ─── Accordion ───────────────────────────────────────────────────────────────

@Composable
private fun SettingsAccordion(
    title:   String,
    summary: String,
    content: @Composable ColumnScope.() -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Surface, RoundedCornerShape(8.dp))
            .border(1.dp, Border, RoundedCornerShape(8.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = !expanded }
                .padding(horizontal = 13.dp, vertical = 11.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment     = Alignment.CenterVertically
        ) {
            Text(title, color = TextMid, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            Row(verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(summary, color = Gold, fontSize = 11.sp, fontWeight = FontWeight.Medium,
                    fontFamily = NotoSerifFamily)
                Text(if (expanded) "▴" else "▾", color = TextDim, fontSize = 10.sp)
            }
        }
        if (expanded) {
            HorizontalDivider(color = BorderLight)
            Column(
                modifier = Modifier.padding(13.dp),
                content  = content
            )
        }
    }
}

// ─── Wind selector ────────────────────────────────────────────────────────────

@Composable
private fun WindSelector(label: String, selected: Int, maxWind: Int, onSelect: (Int) -> Unit) {
    val winds = listOf("東 Este","南 Sur","西 Oeste","北 Norte").take(maxWind)
    Column {
        MahjongSettingLabel(label)
        Spacer(Modifier.height(4.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            winds.forEachIndexed { i, w ->
                val idx = i + 1; val sel = idx == selected
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f).height(32.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(if (sel) Felt else Surface2)
                        .border(1.dp, if (sel) FeltDark else Border, RoundedCornerShape(5.dp))
                        .clickable { onSelect(idx) }
                ) {
                    Text(w, color = if (sel) TileFace else TextMid,
                        fontSize = 10.sp, fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center)
                }
            }
        }
    }
}

// ─── Counter ─────────────────────────────────────────────────────────────────

@Composable
private fun CounterItem(
    label: String, value: Int, field: String,
    onCounter: (String, Int) -> Unit, modifier: Modifier
) {
    Column(modifier = modifier) {
        MahjongSettingLabel(label)
        Spacer(Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SmallIconBtn("−") { onCounter(field, -1) }
            Text("$value", color = FeltDark, fontSize = 18.sp, fontWeight = FontWeight.Black,
                fontFamily = NotoSerifFamily, textAlign = TextAlign.Center,
                modifier = Modifier.width(28.dp))
            SmallIconBtn("+") { onCounter(field, 1) }
        }
    }
}

@Composable
private fun SmallIconBtn(symbol: String, onClick: () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(28.dp).clip(RoundedCornerShape(5.dp))
            .background(Surface2).border(1.dp, Border, RoundedCornerShape(5.dp))
            .clickable { onClick() }
    ) {
        Text(symbol, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextMid)
    }
}

// ─── Toggle ──────────────────────────────────────────────────────────────────

@Composable
private fun ToggleItem(
    label: String,
    on: Boolean,
    field: String,
    onToggle: (String) -> Unit,
    modifier: Modifier,
    enabled:  Boolean = true
) {
    Column(modifier = modifier) {
        MahjongSettingLabel(label)
        Spacer(Modifier.height(4.dp))
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth().height(32.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(if (on) Felt else Surface2)
                .border(1.dp, if (on) FeltDark else Border, RoundedCornerShape(5.dp))
                .graphicsLayer { alpha = if (enabled) 1f else 0.35f }
                .clickable { onToggle(field) }
        ) {
            Text(if (on) "ON" else "OFF",
                color = if (on) TileFace else TextDim,
                fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  RESULT PANEL
// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun ResultPanel(result: ScoreResult?, onCalculate: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth().height(52.dp)
                .clip(RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp,
                    bottomStart = if (result == null) 10.dp else 0.dp,
                    bottomEnd   = if (result == null) 10.dp else 0.dp))
                .background(Felt)
                .clickable { onCalculate() }
        ) {
            Text("CALCULAR", color = TileFace, fontSize = 17.sp,
                fontWeight = FontWeight.Black, letterSpacing = 0.18.sp)
        }

        when (result) {
            null               -> {}
            is ScoreResult.Error ->
                Text(result.message, color = RedAction, fontSize = 12.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(RedPale, RoundedCornerShape(bottomStart = 10.dp, bottomEnd = 10.dp))
                        .border(1.dp, RedAction.copy(alpha = 0.2f),
                            RoundedCornerShape(bottomStart = 10.dp, bottomEnd = 10.dp))
                        .padding(12.dp))
            is ScoreResult.Success -> SuccessResult(result)
        }
    }
}

@Composable
private fun SuccessResult(r: ScoreResult.Success) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Surface, RoundedCornerShape(bottomStart = 10.dp, bottomEnd = 10.dp))
            .border(1.dp, Border, RoundedCornerShape(bottomStart = 10.dp, bottomEnd = 10.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
            val fhText = if (r.isYakuman) r.scoreName else "${r.fu} fu · ${r.han} han · ${r.scoreName}"
            Text(fhText, color = TextDim, fontSize = 11.sp, fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.15.sp)
            Text(r.total.toString(), color = FeltDark, fontSize = 46.sp, fontWeight = FontWeight.Black,
                fontFamily = NotoSerifFamily, lineHeight = 48.sp)
            Text("PUNTOS", color = TextDim, fontSize = 10.sp, fontWeight = FontWeight.Bold,
                letterSpacing = 0.25.sp)
        }
        HorizontalDivider(color = BorderLight)
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            PayRow("PAGO", "", header = true)
            with(r.payment) {
                if (type == WinType.TSUMO) {
                    if (dealerEach != null)    PayRow("Dealer paga",   dealerEach.toString())
                    if (nonDealerEach != null) PayRow(
                        if (dealerEach != null) "Cada no-dealer" else "Cada jugador",
                        nonDealerEach.toString())
                } else {
                    PayRow("Ron — pago único", total.toString())
                }
            }
            if (r.honbaBonus > 0) PayRow("Honba bonus", "+${r.honbaBonus}")
            if (r.rBetBonus  > 0) PayRow("Riichi bets",  "+${r.rBetBonus}")
        }
        HorizontalDivider(color = BorderLight)
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            r.yaku.forEach { y -> YakuRow(y) }
        }
    }
}

@Composable
private fun PayRow(label: String, value: String, header: Boolean = false) {
    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), Arrangement.SpaceBetween) {
        Text(label, color = if (header) TextDim else TextMid,
            fontSize = if (header) 10.sp else 12.sp,
            fontWeight = if (header) FontWeight.Bold else FontWeight.Normal,
            letterSpacing = if (header) 0.12.sp else 0.sp)
        Text(value, color = FeltDark, fontSize = 13.sp, fontWeight = FontWeight.Bold,
            fontFamily = NotoSerifFamily)
    }
}

@Composable
private fun YakuRow(y: YakuEntry) {
    val isYakuman = y.han >= 13
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(5.dp))
            .background(if (isYakuman) Color(0xFFFFFBEA) else Surface2)
            .border(1.dp, if (isYakuman) GoldLight else BorderLight, RoundedCornerShape(5.dp))
            .padding(horizontal = 10.dp, vertical = 5.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment     = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(y.name, color = TextMid, fontSize = 12.sp, fontWeight = FontWeight.Medium)
            if (y.closed) {
                Spacer(Modifier.width(4.dp))
                Text("CERRADA", color = SouDark, fontSize = 8.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .background(GreenPale, RoundedCornerShape(3.dp))
                        .border(0.5.dp, SouColor.copy(alpha = 0.25f), RoundedCornerShape(3.dp))
                        .padding(horizontal = 4.dp, vertical = 1.dp))
            }
        }
        val hanText = when { y.han >= 26 -> "二倍役満"; y.han >= 13 -> "役満"; else -> "${y.han} han" }
        Text(hanText, color = if (isYakuman) Gold else FeltDark,
            fontSize = 13.sp, fontWeight = FontWeight.Bold, fontFamily = NotoSerifFamily)
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  SHARED HELPERS
// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun MahjongSectionTitle(text: String) {
    Text(text, color = FeltDark, fontSize = 11.sp, fontWeight = FontWeight.Bold,
        letterSpacing = 0.2.sp, modifier = Modifier.padding(bottom = 2.dp))
}

@Composable
fun MahjongSettingLabel(text: String) {
    Text(text.uppercase(), color = TextDim, fontSize = 9.sp, fontWeight = FontWeight.Bold,
        letterSpacing = 0.15.sp)
}

@Composable
fun MahjongPanel(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = modifier.fillMaxWidth()
            .background(Surface, RoundedCornerShape(10.dp))
            .border(1.dp, Border, RoundedCornerShape(10.dp))
            .padding(14.dp),
        content = content
    )
}
