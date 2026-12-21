package pe.platadiaria.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pe.platadiaria.domain.*
import pe.platadiaria.ui.components.*
import pe.platadiaria.ui.theme.*
import java.time.LocalDate

@Composable
fun BudgetScreen(data: CaudalData, today: LocalDate, onCover: (toId: String, fromId: String) -> Unit, onCoverTotal: (toId: String) -> Unit, onEdit: () -> Unit, onClose: () -> Unit) {
    val s = data.settings; val cur = s.currency
    val period = PeriodMath.of(s, today)
    var coverFor by remember { mutableStateOf<String?>(null) }

    val spentTot = Budget.spentIn(data.txs, period)
    val un = Budget.unassigned(s.income, data.envelopes)
    val closed = data.closes.any { it.key == period.key }
    val coverEnv = data.envelopes.firstOrNull { it.id == coverFor }
    val deficit = coverEnv?.let { Budget.deficit(it, data.txs, period) } ?: 0.0
    val sources = coverEnv?.let { Budget.coverSources(data.envelopes, data.txs, period, it.id) } ?: emptyList()
    val total = Budget.total(s, data.envelopes, data.txs, data.contributions)

    Box(Modifier.fillMaxSize()) {
        ScreenScaffold("${period.dayText(today)} · ingreso ${period.adj}", period.title) {
            Row(
                Modifier.clip(CaudalShapes.Chip).background(Color.White.copy(alpha = .55f)).border(1.dp, Color.White.copy(alpha = .85f), CaudalShapes.Chip)
                    .pressable(.96f) { onEdit() }.padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) { Text("✎ Editar reparto", style = ct(13, 600)) }
            GlassCard(padding = PaddingValues(horizontal = 20.dp, vertical = 18.dp)) {
                Text("Disponible", style = CaudalType.Small)
                Text(Money.fmt(cur, s.income - spentTot), style = ct(40, 600, tracking = -.035f, lh = 42.sp))
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Mini("Ingreso", Money.fmt0(cur, s.income), CaudalColors.Ink, Modifier.weight(1f))
                    Mini("Gastado", Money.fmt0(cur, spentTot), CaudalColors.Ink, Modifier.weight(1f))
                    Mini("Al ahorro", Money.fmt0(cur, maxOf(0.0, un)), CaudalColors.Positive, Modifier.weight(1f))
                }
            }
            Text("Categorías", style = CaudalType.Section, modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 2.dp))
            GlassCard(shape = CaudalShapes.CardS, padding = PaddingValues(horizontal = 16.dp, vertical = 4.dp)) {
                data.envelopes.forEach { e ->
                    val spent = Budget.spentIn(data.txs, period, e.id)
                    val left = e.assigned - spent
                    val over = left < 0
                    val frac = (if (e.assigned > 0) spent / e.assigned else if (spent > 0) 1.0 else 0.0).coerceIn(0.0, 1.0).toFloat()
                    val barW by animateFloatAsState(frac, tween(400), label = "bar")
                    Column(Modifier.padding(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            IconDot(c(e.color), Lucide.forCategory(e.icon), 38.dp, 17.dp)
                            Column(Modifier.weight(1f)) {
                                Text(e.name, style = ct(15, 500))
                                Text("${Money.fmt0(cur, spent)} de ${Money.fmt0(cur, e.assigned)}", style = ct(12, 400, CaudalColors.Ink.copy(alpha = .5f)))
                            }
                            Text(
                                if (over) "Faltan ${Money.fmt0(cur, -left)}" else if (left == 0.0) "Completo" else "Quedan ${Money.fmt0(cur, left)}",
                                style = ct(14, 600, if (over) CaudalColors.Alert else if (left == 0.0) CaudalColors.Ink.copy(alpha = .5f) else CaudalColors.Ink),
                            )
                        }
                        Row(Modifier.padding(start = 50.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(Modifier.weight(1f).height(6.dp).clip(RoundedCornerShape(3.dp)).background(CaudalColors.Track)) {
                                Box(Modifier.fillMaxWidth(barW).fillMaxHeight().clip(RoundedCornerShape(3.dp)).background(if (over) CaudalColors.AlertSoft else c(e.color)))
                            }
                            if (over) Box(
                                Modifier.clip(RoundedCornerShape(14.dp)).background(CaudalColors.Ink).pressable(.94f) { coverFor = e.id }.padding(horizontal = 12.dp, vertical = 6.dp),
                            ) { Text("Cubrir", style = ct(12, 600, Color.White)) }
                        }
                    }
                }
            }
            // Acceso al cierre del periodo.
            Row(
                Modifier.fillMaxWidth().glass(CaudalShapes.CardS).pressable(.98f) { onClose() }.padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(if (closed) "Periodo cerrado" else period.close, style = CaudalType.Section)
                    Text(if (closed) "Mira a dónde fue tu sobrante" else "Tu sobrante va a tu total", style = CaudalType.Tiny)
                }
                LIcon(Lucide.chevronRight, CaudalColors.InkMute, 20.dp)
            }
        }

        GlassSheet(coverEnv != null, { coverFor = null }) {
            // Se conserva el último contenido mientras la hoja se cierra.
            val shownEnv = coverEnv ?: return@GlassSheet
            Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Cubrir ${Money.fmt0(cur, deficit)} de ${shownEnv.name}", style = ct(20, 700, tracking = -.02f))
                    Text("Primero usa lo que sobra en otra categoría. Si no alcanza, toma de tu total.", style = CaudalType.Small)
                }
                Box(Modifier.size(36.dp).clip(CircleShape).background(Color.White.copy(alpha = .7f)).border(1.dp, Color.White.copy(alpha = .9f), CircleShape)
                    .clickable(remember { MutableInteractionSource() }, null) { coverFor = null }, contentAlignment = Alignment.Center) { LIcon(Lucide.x, CaudalColors.Ink, 16.dp) }
            }
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Color.White.copy(alpha = .6f)).border(1.dp, Color.White.copy(alpha = .9f), RoundedCornerShape(24.dp)).padding(horizontal = 14.dp, vertical = 4.dp)) {
                sources.forEach { e ->
                    val avail = Budget.left(e, data.txs, period)
                    val amt = minOf(deficit, avail)
                    Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        IconDot(c(e.color), Lucide.forCategory(e.icon), 36.dp, 16.dp)
                        Column(Modifier.weight(1f)) {
                            Text(e.name, style = ct(15, 500))
                            Text("Le sobran ${Money.fmt0(cur, avail)}", style = CaudalType.Tiny)
                        }
                        Box(Modifier.clip(CaudalShapes.Chip).background(CaudalColors.Ink).pressable(.94f) { onCover(shownEnv.id, e.id); coverFor = null }.padding(horizontal = 14.dp, vertical = 8.dp)) {
                            Text("Usar ${Money.fmt0(cur, amt)}", style = ct(13, 600, Color.White))
                        }
                    }
                }
                if (sources.isEmpty()) Text("Ninguna categoría tiene sobrante ahora.", style = ct(14, 400, CaudalColors.InkSoft), modifier = Modifier.padding(vertical = 14.dp))
                // Si no alcanza con las categorías, se toma de "Tu total" (sube su asignado y su cov).
                val fromTotal = minOf(deficit, Budget.maxToGoal(total))
                if (fromTotal > 0) Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    IconDot(CaudalColors.Ink, Lucide.wallet, 36.dp, 16.dp)
                    Column(Modifier.weight(1f)) {
                        Text("Tu total", style = ct(15, 500))
                        Text("En tu total: ${Money.fmt0(cur, total)}", style = CaudalType.Tiny)
                    }
                    Box(Modifier.clip(CaudalShapes.Chip).background(CaudalColors.Ink).pressable(.94f) { onCoverTotal(shownEnv.id); coverFor = null }.padding(horizontal = 14.dp, vertical = 8.dp)) {
                        Text("Usar ${Money.fmt0(cur, fromTotal)}", style = ct(13, 600, Color.White))
                    }
                }
            }
        }
    }
}

@Composable
private fun Mini(label: String, value: String, color: Color, modifier: Modifier) {
    Column(modifier.clip(CaudalShapes.Chip).background(Color.White.copy(alpha = .55f)).border(1.dp, Color.White.copy(alpha = .85f), CaudalShapes.Chip).padding(horizontal = 10.dp, vertical = 8.dp)) {
        Text(label, style = ct(11, 400, CaudalColors.InkMute))
        Text(value, style = ct(14, 600, color))
    }
}
