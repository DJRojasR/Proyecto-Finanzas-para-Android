package pe.platadiaria.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pe.platadiaria.domain.*
import pe.platadiaria.ui.components.*
import pe.platadiaria.ui.theme.*
import java.time.LocalDate
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush

/** Cierre del periodo: resumen real del periodo y reparto del ahorro entre una o varias metas. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CloseScreen(data: CaudalData, today: LocalDate, split: Map<String, Double>?, onSplit: (Map<String, Double>?) -> Unit, onClose: () -> Unit, onSend: (Double, Map<String, Double>) -> Unit, onDone: () -> Unit) {
    val s = data.settings; val cur = s.currency
    val period = PeriodMath.of(s.freq, today)
    val spent = Budget.spentIn(data.txs, period)
    val sav = Budget.savings(s.income, data.txs, period)
    val savP = maxOf(0.0, sav)
    val un = Budget.unassigned(s.income, data.envelopes)
    val catLeft = Budget.categoriesLeft(data.envelopes, data.txs, period)
    val closed = data.closes.firstOrNull { it.key == period.key }

    // "Según mi plan": se reparte entre las metas elegidas al empezar (o la primera).
    val planIds = s.dests.filter { id -> data.goals.any { it.id == id } }.ifEmpty { data.goals.take(1).map { it.id } }
    val plan = remember(savP, planIds) { Split.equal(planIds, savP) }
    val eff = (split ?: plan).let { m -> data.goals.associate { it.id to (m[it.id] ?: 0.0) } }
    val toAlloc = Split.toAllocate(savP, eff)
    val parts = data.goals.filter { (eff[it.id] ?: 0.0) > 0 }

    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(top = 6.dp, bottom = 130.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp).padding(top = 4.dp, bottom = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(period.close, style = ct(28, 700, tracking = -.025f), modifier = Modifier.weight(1f))
                Box(Modifier.size(38.dp).glass(CircleShape, fill = .5f, border = .85f, blur = 8.dp, dy = 2.dp, shadowAlpha = .05f).clickable(MutableInteractionSource(), null) { onClose() }, contentAlignment = Alignment.Center) {
                    LIcon(Lucide.x, CaudalColors.Ink, 17.dp)
                }
            }
            GlassCard(padding = PaddingValues(20.dp)) {
                Text("Para ahorrar", style = CaudalType.Small)
                Text(Money.fmt(cur, savP), style = ct(46, 600, CaudalColors.Positive, -.035f))
                Spacer(Modifier.height(10.dp))
                CloseRow("Ingreso", "+ " + Money.fmt(cur, s.income))
                CloseRow("Gastado", "− " + Money.fmt(cur, spent))
                CloseRow("Sin asignar", Money.fmt(cur, maxOf(0.0, un)))
                CloseRow("Sobró en categorías", (if (catLeft >= 0) "+ " else "− ") + Money.fmt(cur, kotlin.math.abs(catLeft)))
                val chips = data.envelopes.map { it to Budget.left(it, data.txs, period) }.filter { it.second != 0.0 }
                if (chips.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        chips.forEach { (e, l) ->
                            Row(Modifier.clip(RoundedCornerShape(14.dp)).background(Color.White.copy(alpha = .6f)).border(1.dp, Color.White.copy(alpha = .9f), RoundedCornerShape(14.dp)).padding(start = 8.dp, end = 10.dp, top = 5.dp, bottom = 5.dp),
                                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Box(Modifier.size(8.dp).background(c(e.color), CircleShape))
                                Text("${e.name} ${if (l > 0) "+" else "−"}${Money.fmt0(cur, kotlin.math.abs(l))}", style = ct(12))
                            }
                        }
                    }
                }
            }

            if (closed == null) {
                if (savP > 0) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.Bottom) {
                            Text("Reparte tu sobrante", style = CaudalType.Section, modifier = Modifier.weight(1f))
                            Text(if (toAlloc > 0) "Por repartir: ${Money.fmt0(cur, toAlloc)}" else "Todo repartido", style = ct(13, 600, if (toAlloc > 0) CaudalColors.Alert else CaudalColors.Positive))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf<Pair<String, () -> Unit>>(
                                "Según mi plan" to { onSplit(null) },
                                "Partes iguales" to { onSplit(Split.equal(data.goals.map { it.id }, savP)) },
                                "Vaciar" to { onSplit(data.goals.associate { it.id to 0.0 }) },
                            ).forEach { (l, f) ->
                                Text(l, style = ct(12, 500), modifier = Modifier.clip(CaudalShapes.Chip).background(Color.White.copy(alpha = .5f)).border(1.dp, Color.White.copy(alpha = .85f), CaudalShapes.Chip).pressable(.96f, f).padding(horizontal = 12.dp, vertical = 7.dp))
                            }
                        }
                        Column(Modifier.fillMaxWidth().glass(RoundedCornerShape(26.dp)).padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            // barra de reparto
                            Row(Modifier.fillMaxWidth().height(12.dp).clip(RoundedCornerShape(6.dp)).background(Color(0x0D1D1D1F)), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                data.goals.forEach { g -> val v = eff[g.id] ?: 0.0; if (v > 0) Box(Modifier.weight(v.toFloat()).fillMaxHeight().background(c(g.color))) }
                                if (toAlloc > 0) Box(Modifier.weight(toAlloc.toFloat()).fillMaxHeight().drawBehind {
                                    var x = -size.height; while (x < size.width) { drawLine(Color(0x241D1D1F), Offset(x, size.height), Offset(x + size.height, 0f), 3f); x += 20f }
                                })
                            }
                            Spacer(Modifier.height(4.dp))
                            data.goals.forEach { g ->
                                val v = eff[g.id] ?: 0.0
                                Row(Modifier.fillMaxWidth().background(Color.Transparent).padding(vertical = 9.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Box(Modifier.size(12.dp).background(c(g.color), CircleShape).clickable(MutableInteractionSource(), null) { onSplit(data.goals.associate { it.id to if (it.id == g.id) savP else 0.0 }) })
                                    Column(Modifier.weight(1f).then(if (v > 0) Modifier else Modifier)) {
                                        Text(g.name, style = ct(14, 600), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("${if (savP > 0) Math.round(v / savP * 100) else 0}% · ${Money.fmt0(cur, g.amount)} → ${Money.fmt0(cur, g.amount + v)}", style = ct(11, 400, CaudalColors.InkMute))
                                    }
                                    Row(Modifier.clip(RoundedCornerShape(18.dp)).background(Color.White.copy(alpha = .6f)).border(1.dp, Color.White.copy(alpha = .9f), RoundedCornerShape(18.dp)).padding(3.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                        StepBtn("−") { onSplit(Split.step(eff, savP, g.id, -10.0)) }
                                        Text(Money.fmt0(cur, v), style = ct(13, 600), modifier = Modifier.widthIn(min = 58.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                                        StepBtn("+") { onSplit(Split.step(eff, savP, g.id, 10.0)) }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(Color(0xB3FFE6E1)).border(1.dp, Color.White.copy(alpha = .85f), RoundedCornerShape(22.dp)).padding(horizontal = 16.dp, vertical = 14.dp)) {
                        Text(if (sav < 0) "Gastaste más de lo que ingresó. Al cerrar, tu racha vuelve a cero." else "Gastaste exactamente lo que ingresó. Al cerrar, tu racha vuelve a cero.", style = ct(14, 400, Color(0xFF8A2416), lh = 20.sp))
                    }
                }
            } else {
                val ok = closed.result == PeriodResult.OK
                val n = Streak.count(data.closes)
                Row(Modifier.fillMaxWidth().glass(CaudalShapes.Card, fill = .55f).padding(20.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Box(Modifier.size(56.dp).background(if (ok) CaudalColors.Flame else Color(0x141D1D1F), CircleShape), contentAlignment = Alignment.Center) {
                        LIcon(Lucide.flame, if (ok) Color.White else CaudalColors.InkMute, 26.dp)
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(if (ok) "Racha de $n ${period.unitFor(n)}" else "Se perdió tu racha", style = ct(19, 700, tracking = -.02f))
                        Text(if (ok) "Repartiste ${Money.fmt0(cur, closed.saved)}: ${closed.summary}. Tus avatares subieron en la escalera." else "No quedó sobrante este periodo. Intenta dejar aunque sea un poco ${period.next}.", style = ct(13, 400, CaudalColors.InkSoft, lh = 18.sp))
                    }
                }
            }
        }
        Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().navigationBarsPadding().padding(start = 16.dp, end = 16.dp, bottom = 28.dp)) {
            if (closed == null) {
                val label = when {
                    savP <= 0 -> period.closeBtn
                    toAlloc > 0 -> "Reparte ${Money.fmt0(cur, toAlloc)} más"
                    parts.size > 1 -> "Enviar ${Money.fmt0(cur, savP)} a ${parts.size} metas"
                    else -> "Enviar ${Money.fmt0(cur, savP)} a ${parts.firstOrNull()?.name ?: ""}"
                }
                PrimaryButton(label, enabled = savP <= 0 || toAlloc <= 0, height = 58.dp, radius = 29.dp) { onSend(sav, eff) }
            } else {
                Box(Modifier.fillMaxWidth().height(58.dp).glass(RoundedCornerShape(29.dp), fill = .7f).pressable(.98f) { onDone() }, contentAlignment = Alignment.Center) {
                    Text(if (closed.result == PeriodResult.OK) "Ver mis metas" else "Volver al inicio", style = ct(16, 600))
                }
            }
        }
    }
}

@Composable
private fun CloseRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth().drawBehind { drawLine(Color(0x121D1D1F), Offset(0f, 0f), Offset(size.width, 0f), 1f) }.padding(vertical = 8.dp)) {
        Text(label, style = ct(14, 400, Color(0xA61D1D1F)), modifier = Modifier.weight(1f))
        Text(value, style = ct(14))
    }
}

@Composable
private fun StepBtn(t: String, onClick: () -> Unit) {
    Box(Modifier.size(28.dp).background(Color(0x0F1D1D1F), CircleShape).pressable(.9f, onClick), contentAlignment = Alignment.Center) { Text(t, style = ct(16)) }
}
