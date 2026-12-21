package pe.platadiaria.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pe.platadiaria.domain.*
import pe.platadiaria.ui.components.*
import pe.platadiaria.ui.theme.*
import java.time.LocalDate

/**
 * Cierre del periodo: lo que sobró en las categorías va a tu total (las metas no cambian aquí; desde Balance decides cuánto pasar).
 * Los fijos pendientes quedan reservados y no cuentan como sobrante.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CloseScreen(data: CaudalData, today: LocalDate, onBack: () -> Unit, onClosePeriod: () -> Unit, onStartNew: () -> Unit, onHome: () -> Unit) {
    val s = data.settings; val cur = s.currency
    val period = PeriodMath.of(s, today)
    val spent = Budget.spentIn(data.txs, period)
    val left = Budget.closeLeft(data.envelopes, data.txs, period)
    val unassigned = Budget.leftover(s.income, data.envelopes)
    val pending = Budget.pendingFixed(data.envelopes)
    val closed = data.closes.firstOrNull { it.key == period.key }

    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(top = 6.dp, bottom = 170.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp).padding(top = 4.dp, bottom = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Cierre del periodo", style = ct(28, 700, tracking = -.025f), modifier = Modifier.weight(1f))
                Box(Modifier.size(38.dp).glass(CircleShape, fill = .5f, border = .85f, blur = 8.dp, dy = 2.dp, shadowAlpha = .05f).clickable(MutableInteractionSource(), null) { onBack() }, contentAlignment = Alignment.Center) {
                    LIcon(Lucide.x, CaudalColors.Ink, 17.dp)
                }
            }
            GlassCard(padding = PaddingValues(20.dp)) {
                Text(if (left >= 0) "Sobró" else "Faltó", style = CaudalType.Small)
                Text(Money.fmt(cur, kotlin.math.abs(left)), style = ct(46, 600, if (left >= 0) CaudalColors.Positive else CaudalColors.Alert, -.035f))
                Text(if (left >= 0) "→ va a tu total" else "→ se descuenta de tu total", style = ct(14, 500, CaudalColors.InkSoft))
                Spacer(Modifier.height(10.dp))
                CloseRow("Ingreso", "+ " + Money.fmt(cur, s.income))
                CloseRow("Gastado", "− " + Money.fmt(cur, spent))
                CloseRow("Sin asignar", Money.fmt(cur, unassigned))
                CloseRow("Sobró en categorías", (if (left >= 0) "+ " else "− ") + Money.fmt(cur, kotlin.math.abs(left)))
                val chips = data.envelopes.filter { Budget.isLendable(it) }.map { it to Budget.left(it, data.txs, period) }.filter { it.second != 0.0 }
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

            if (pending.isNotEmpty()) GlassCard(shape = CaudalShapes.CardS, padding = PaddingValues(horizontal = 18.dp, vertical = 14.dp)) {
                Text("Pagos fijos pendientes", style = CaudalType.Section)
                Text("Quedan reservados: no cuentan como sobrante.", style = CaudalType.Tiny, modifier = Modifier.padding(top = 2.dp))
                pending.forEach { e ->
                    Row(Modifier.fillMaxWidth().padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(Modifier.size(10.dp).background(c(e.color), CircleShape))
                        Text("${e.name} · vence el ${e.payDay}", style = ct(14, 500), modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(Money.fmt0(cur, e.estimate), style = ct(14, 600))
                    }
                }
            }

            if (closed == null) {
                GlassCard(shape = CaudalShapes.CardS, padding = PaddingValues(horizontal = 18.dp, vertical = 16.dp)) {
                    Text("Tu sobrante va a tu total", style = ct(17, 600))
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Lo que sobró en tus categorías (${Money.fmt0(cur, maxOf(0.0, left))}) se suma a tu total de Inicio. Los pagos fijos pendientes quedan reservados. " +
                            "Después, desde Balance, decides cuánto pasar al fondo de emergencia o a tus metas.",
                        style = ct(14, 400, CaudalColors.Ink.copy(alpha = .7f), lh = 20.sp),
                    )
                }
                if (left <= 0) Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(Color(0xB3FFE6E1)).border(1.dp, Color.White.copy(alpha = .85f), RoundedCornerShape(22.dp)).padding(horizontal = 16.dp, vertical = 14.dp)) {
                    Text(if (left < 0) "Gastaste más de lo asignado. Al cerrar, tu racha vuelve a cero." else "No quedó sobrante. Al cerrar, tu racha vuelve a cero.", style = ct(14, 400, Color(0xFF8A2416), lh = 20.sp))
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
                        Text(
                            if (ok) "Pasaste ${Money.fmt0(cur, closed.saved)} a tu total. Ve a Balance en Inicio para moverlo a tus metas cuando quieras."
                            else "No quedó sobrante este periodo. Intenta dejar aunque sea un poco ${period.next}.",
                            style = ct(14, 400, CaudalColors.Ink.copy(alpha = .7f), lh = 20.sp),
                        )
                    }
                }
            }
        }
        Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().navigationBarsPadding().padding(start = 16.dp, end = 16.dp, bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (closed == null) {
                PrimaryButton(if (left > 0) "Pasar ${Money.fmt0(cur, left)} a mi total" else period.closeBtn, height = 58.dp, radius = 29.dp) { onClosePeriod() }
            } else {
                PrimaryButton("Empezar nuevo periodo", height = 58.dp, radius = 29.dp) { onStartNew() }
                Box(Modifier.fillMaxWidth().height(48.dp).glass(RoundedCornerShape(24.dp), fill = .7f).pressable(.98f) { onHome() }, contentAlignment = Alignment.Center) {
                    Text("Volver al inicio", style = ct(15, 600))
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
