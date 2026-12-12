package pe.platadiaria.ui.screens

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
import pe.platadiaria.domain.*
import pe.platadiaria.ui.components.*
import pe.platadiaria.ui.theme.*
import java.time.LocalDate

private enum class Win(val days: Int, val label: String) { Semanal(7, "Semanal"), Quincenal(15, "Quincenal"), Mensual(30, "Mensual") }

@Composable
fun HomeScreen(data: CaudalData, today: LocalDate, onBudget: () -> Unit) {
    val cur = data.settings.currency
    val period = PeriodMath.of(data.settings.freq, today)
    var win by remember { mutableStateOf(Win.Mensual) }
    var active by remember { mutableStateOf<String?>(null) }

    val total = Budget.total(data.settings.openingBalance, data.txs)
    val (tInt, tDec) = Money.split(cur, animatedAmount(total))
    val last30 = Budget.lastDays(data.txs, today, 30)
    val inWin = Budget.lastDays(data.txs, today, win.days)
    val gastos = inWin.filter { it.type == TxType.GASTO }
    val spent = gastos.sumOf { it.amount }
    val winIncome = inWin.filter { it.type == TxType.INGRESO }.sumOf { it.amount }

    // Rebanadas: una por categoría (sobre) + "Otros" para gastos de categorías que ya no existen.
    val slices = buildList {
        data.envelopes.forEach { e -> add(DonutSlice(e.id, gastos.filter { it.cat == e.id }.sumOf { it.amount }, c(e.color))) }
        val orphan = gastos.filter { t -> data.envelopes.none { it.id == t.cat } }.sumOf { it.amount }
        if (orphan > 0) add(DonutSlice("otros", orphan, CaudalColors.Grey))
    }
    val names = data.envelopes.associate { it.id to it.name } + ("otros" to "Otros")
    val act = slices.firstOrNull { it.id == active }?.takeIf { it.value >= 0 }

    val d = today
    ScreenScaffold(
        subtitle = "${PeriodMath.wdFull[d.dayOfWeek]} ${d.dayOfMonth} de ${PeriodMath.monthName(d)}", title = "Inicio",
        trailing = { Avatar(data.settings.name) },
    ) {
        GlassCard(padding = PaddingValues(20.dp), modifier = Modifier.enterUp(0)) {
            Text("Total de dinero", style = ct(13, 500, CaudalColors.InkSoft))
            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(tInt, style = CaudalType.Hero)
                Text(tDec, style = ct(22, 500, CaudalColors.Ink.copy(alpha = .45f)), modifier = Modifier.padding(bottom = 3.dp))
            }
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MiniStat("↓ Ingresos · 30 d", Money.fmt(cur, animatedAmount(last30.filter { it.type == TxType.INGRESO }.sumOf { it.amount })), CaudalColors.PositiveText, Modifier.weight(1f))
                MiniStat("↑ Gastos · 30 d", Money.fmt(cur, animatedAmount(last30.filter { it.type == TxType.GASTO }.sumOf { it.amount })), CaudalColors.Ink, Modifier.weight(1f))
            }
        }

        // Acceso al presupuesto del periodo (Cubrir) y a Movimientos.
        val avail = data.settings.income - Budget.spentIn(data.txs, period)
        GlassCard(Modifier.enterUp(1).clickable(remember { MutableInteractionSource() }, null) { onBudget() }, CaudalShapes.CardS, PaddingValues(horizontal = 20.dp, vertical = 14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Presupuesto · ${period.title}", style = ct(13, 500, CaudalColors.InkSoft))
                    Text("Disponible ${Money.fmt0(cur, animatedAmount(avail))}", style = CaudalType.Section)
                }
                LIcon(Lucide.chevronRight, CaudalColors.InkMute, 20.dp)
            }
        }

        GlassCard(modifier = Modifier.enterUp(2), padding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 8.dp)) {
            Row(Modifier.fillMaxWidth().padding(bottom = 4.dp), verticalAlignment = Alignment.Bottom) {
                Text("Balance", style = CaudalType.Section, modifier = Modifier.weight(1f))
                Text(Money.fmt(cur, data.goals.sumOf { it.amount }), style = CaudalType.Tiny)
            }
            data.goals.forEach { g ->
                Column(Modifier.padding(vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(g.name, style = CaudalType.Body, modifier = Modifier.weight(1f))
                        Text(Money.fmt(cur, g.amount), style = CaudalType.BodyStrong)
                    }
                    ProgressBar((g.amount / g.target).toFloat().coerceIn(0f, 1f), c(g.color))
                }
            }
        }

        GlassCard(modifier = Modifier.enterUp(3), padding = PaddingValues(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 16.dp)) {
            Text("Distribución", style = CaudalType.Section)
            Spacer(Modifier.height(14.dp))
            Segmented(Win.entries.map { it to it.label }, win, { win = it; active = null })
            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
                Text(Money.fmt(cur, animatedAmount(spent)), style = ct(26, 600, tracking = -.02f), modifier = Modifier.weight(1f))
                Text("de ${Money.fmt(cur, winIncome)}", style = CaudalType.Tiny)
            }
            Spacer(Modifier.height(14.dp))
            Box(Modifier.align(Alignment.CenterHorizontally).size(240.dp), contentAlignment = Alignment.Center) {
                Donut(slices, act?.id, { active = it })
                Column(
                    Modifier.size(136.dp).clip(CircleShape).background(Color.White.copy(alpha = .5f)).border(1.dp, Color.White.copy(alpha = .8f), CircleShape)
                        .clickable(remember { MutableInteractionSource() }, null) { active = null },
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
                ) {
                    Text(act?.let { names[it.id] } ?: "Todo", style = CaudalType.Tiny)
                    Text(Money.fmt(cur, animatedAmount(act?.value ?: spent, 350)), style = ct(22, 600, tracking = -.02f))
                    Text(
                        if (act != null) "${if (spent > 0) Math.round(act.value / spent * 100) else 0}% del gasto" else "${slices.count { it.value > 0 }} categorías",
                        style = CaudalType.Tiny,
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            FlowChips(slices, names, spent, active) { active = if (active == it) null else it }
        }
    }
}

@Composable
private fun Avatar(name: String) {
    Box(Modifier.size(42.dp).glass(CircleShape, fill = .5f, border = .8f, blur = 14.dp, dy = 4.dp, shadowAlpha = .06f), contentAlignment = Alignment.Center) {
        Text(name.take(1).uppercase().ifEmpty { "A" }, style = ct(15, 600))
    }
}

@Composable
private fun MiniStat(label: String, value: String, valueColor: Color, modifier: Modifier) {
    Column(modifier.clip(CaudalShapes.Inner).background(Color.White.copy(alpha = .55f)).border(1.dp, Color.White.copy(alpha = .8f), CaudalShapes.Inner).padding(horizontal = 12.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(1.dp)) {
        Text(label, style = ct(11, 400, CaudalColors.InkMute))
        Text(value, style = ct(15, 600, valueColor))
    }
}

@Composable
fun ProgressBar(fraction: Float, color: Color, height: Int = 8) {
    // Crece desde 0 al entrar y se desliza cuando cambia (anillo/barra de progreso del documento).
    val f = animatedFraction(fraction, 800, 150)
    Box(Modifier.fillMaxWidth().height(height.dp).clip(RoundedCornerShape(height.dp / 2)).background(CaudalColors.Track)) {
        Box(Modifier.fillMaxWidth(f).fillMaxHeight().clip(RoundedCornerShape(height.dp / 2)).background(color))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FlowChips(slices: List<DonutSlice>, names: Map<String, String>, spent: Double, active: String?, onPick: (String) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        slices.forEach { s ->
            val on = active == s.id
            Row(
                Modifier.clip(CaudalShapes.Chip).background(if (on) Color.White.copy(alpha = .8f) else Color.Transparent)
                    .border(1.dp, Color.White.copy(alpha = .8f), CaudalShapes.Chip).clickable(remember { MutableInteractionSource() }, null) { onPick(s.id) }
                    .padding(start = 8.dp, end = 11.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(Modifier.size(9.dp).background(s.color, CircleShape))
                Text(names[s.id] ?: "", style = ct(13))
                Text("${if (spent > 0) Math.round(s.value / spent * 100) else 0}%", style = ct(13, 400, CaudalColors.Ink.copy(alpha = .5f)))
            }
        }
    }
}
