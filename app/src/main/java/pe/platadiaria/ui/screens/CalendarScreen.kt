package pe.platadiaria.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import pe.platadiaria.domain.*
import pe.platadiaria.ui.components.*
import pe.platadiaria.ui.theme.*
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

/** Calendario del mes con puntos de gasto / ingreso / cierre y el detalle del día elegido. */
@Composable
fun CalendarScreen(data: CaudalData, today: LocalDate) {
    val cur = data.settings.currency
    val period = PeriodMath.of(data.settings.freq, today)
    var sel by remember { mutableStateOf(today) }
    val first = today.withDayOfMonth(1)
    val len = today.lengthOfMonth()
    val lead = first.dayOfWeek.value - 1
    val closeDay = period.end
    val byDay = data.txs.groupBy { it.date }
    val closeDays = data.closes.map { LocalDate.ofEpochDay(it.startDay) }.toSet() + closeDay

    // Racha de constancia: días seguidos con al menos un movimiento (si hoy aún no hay, cuenta hasta ayer).
    val streak = remember(data.txs, today) {
        val days = data.txs.map { it.date }.toSet()
        var d0 = if (today in days) today else today.minusDays(1)
        var n = 0
        while (d0 in days) { n++; d0 = d0.minusDays(1) }
        n
    }
    val items = (byDay[sel] ?: emptyList()).sortedByDescending { it.id }
    val net = items.sumOf { if (it.type == TxType.INGRESO) it.amount else -it.amount }

    ScreenScaffold(
        subtitle = "Ingreso ${period.adj} · cierre el ${closeDay.dayOfMonth}", title = PeriodMath.cap(PeriodMath.monthName(today)),
        trailing = { Text("${today.year}", style = ct(13, 400, CaudalColors.InkSoft), modifier = Modifier.padding(bottom = 6.dp)) },
    ) {
        StreakCard(streak, registeredToday = byDay[today].orEmpty().isNotEmpty(), modifier = Modifier.enterUp(0))
        GlassCard(modifier = Modifier.enterUp(1), padding = PaddingValues(start = 12.dp, end = 12.dp, top = 16.dp, bottom = 14.dp)) {
            Row(Modifier.fillMaxWidth().padding(bottom = 4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf("L", "M", "M", "J", "V", "S", "D").forEach { Text(it, style = ct(11, 400, CaudalColors.InkMute), modifier = Modifier.weight(1f), textAlign = TextAlign.Center) }
            }
            val rows = (lead + len + 6) / 7
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                for (r in 0 until rows) Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (cI in 0 until 7) {
                        val n = r * 7 + cI - lead + 1
                        if (n < 1 || n > len) { Spacer(Modifier.weight(1f).height(46.dp)); continue }
                        val d = first.withDayOfMonth(n)
                        val isSel = d == sel; val isToday = d == today; val future = d.isAfter(today)
                        val tx = byDay[d].orEmpty()
                        val dot = when {
                            tx.any { it.type == TxType.GASTO } -> CaudalColors.Coral
                            tx.any { it.type == TxType.INGRESO } -> CaudalColors.Mint
                            d in closeDays -> CaudalColors.Ink
                            else -> null
                        }
                        val shape = RoundedCornerShape(14.dp)
                        Column(
                            Modifier.weight(1f).height(46.dp)
                                .background(if (isSel) CaudalColors.Ink else Color.Transparent, shape)
                                .then(if (isToday && !isSel) Modifier.border(1.5.dp, CaudalColors.Ink, shape) else Modifier)
                                .pressable(.94f) { sel = d },
                            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically),
                        ) {
                            Text("$n", style = ct(14, if (isToday || isSel) 700 else 400, if (isSel) Color.White else CaudalColors.Ink.copy(alpha = if (future) .45f else 1f)))
                            // Las marcas del mes aparecen en cascada al abrir el calendario.
                            val dotIn = animatedFraction(if (dot != null) 1f else 0f, 320, 200 + n * 18)
                            Box(Modifier.width(12.dp * dotIn).height(4.dp).background(if (isSel && dot == CaudalColors.Ink) Color.White else dot ?: Color.Transparent, RoundedCornerShape(2.dp)))
                        }
                    }
                }
            }
            Row(Modifier.padding(start = 6.dp, top = 8.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Legend(CaudalColors.Coral, "Gasto"); Legend(CaudalColors.Mint, "Ingreso"); Legend(CaudalColors.Ink, "Cierre")
            }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 0.dp), verticalAlignment = Alignment.Bottom) {
            Text((if (sel == today) "Hoy, " else "") + "${PeriodMath.wdAbbr[sel.dayOfWeek]} ${sel.dayOfMonth} ${PeriodMath.monAbbr[sel.monthValue - 1]}", style = CaudalType.Section, modifier = Modifier.weight(1f))
            if (items.isNotEmpty()) Text((if (net >= 0) "+ " else "− ") + Money.fmt(cur, kotlin.math.abs(net)), style = ct(13, 600))
        }
        Column(Modifier.fillMaxWidth().glass(RoundedCornerShape(26.dp)).padding(horizontal = 16.dp, vertical = 4.dp)) {
            items.forEach { TxRow(it, data.envelopes, cur, subtitle = null, dot = 38.dp, iconSize = 17.dp, inset = false, vPad = 11.dp) }
            if (items.isEmpty()) Text(
                when { sel == closeDay -> "Cierre del periodo: repartirás tu sobrante entre tus metas."; sel.isAfter(today) -> "Día futuro. Aquí verás lo que registres."; else -> "Sin movimientos este día." },
                style = ct(14, 400, CaudalColors.InkSoft, lh = androidx.compose.ui.unit.TextUnit.Unspecified), modifier = Modifier.padding(vertical = 16.dp),
            )
        }
    }
}

private val Milestones = listOf(3, 7, 30)

/** Tarjeta de racha: contador animado + hitos 3/7/30 días que se encienden con rebote. */
@Composable
private fun StreakCard(streak: Int, registeredToday: Boolean, modifier: Modifier = Modifier) {
    val shown = animatedCount(streak)
    val next = Milestones.firstOrNull { it > streak }
    GlassCard(modifier, CaudalShapes.CardS, PaddingValues(horizontal = 18.dp, vertical = 14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.size(40.dp).popWhen(registeredToday).background(if (streak > 0) CaudalColors.Flame else CaudalColors.Track, RoundedCornerShape(20.dp)), contentAlignment = Alignment.Center) {
                LIcon(Lucide.flame, if (streak > 0) Color.White else CaudalColors.InkMute, 20.dp)
            }
            Column(Modifier.weight(1f)) {
                Text(if (shown == 1) "1 día seguido" else "$shown días seguidos", style = CaudalType.Section)
                Text(
                    when {
                        !registeredToday && streak > 0 -> "Registra algo hoy para no perder tu racha"
                        next != null -> "Te ${if (next - streak == 1) "falta 1 día" else "faltan ${next - streak} días"} para $next"
                        else -> "¡Racha de más de 30 días!"
                    },
                    style = CaudalType.Tiny,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { Milestones.forEach { MilestoneChip(it, streak >= it) } }
        }
    }
}

@Composable
private fun MilestoneChip(days: Int, reached: Boolean) {
    val bg by androidx.compose.animation.animateColorAsState(if (reached) CaudalColors.Gold else CaudalColors.Track, androidx.compose.animation.core.tween(400), label = "ms")
    Box(Modifier.popWhen(reached).size(30.dp).background(bg, RoundedCornerShape(15.dp)), contentAlignment = Alignment.Center) {
        Text("$days", style = ct(12, 700, if (reached) CaudalColors.Ink else CaudalColors.InkMute))
    }
}

@Composable
private fun Legend(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Box(Modifier.size(12.dp, 4.dp).background(color, RoundedCornerShape(2.dp)))
        Text(label, style = ct(11, 400, CaudalColors.InkSoft))
    }
}
