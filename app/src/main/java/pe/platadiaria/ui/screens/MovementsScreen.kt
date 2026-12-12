package pe.platadiaria.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import pe.platadiaria.domain.*
import pe.platadiaria.ui.components.*
import pe.platadiaria.ui.theme.*
import java.time.LocalDate

private enum class Filter(val label: String) { Todo("Todo"), Ingreso("Ingresos"), Gasto("Gastos") }

@Composable
fun MovementsScreen(data: CaudalData, today: LocalDate) {
    val cur = data.settings.currency
    var filter by remember { mutableStateOf(Filter.Todo) }
    val last30 = Budget.lastDays(data.txs, today, 30)
    val mIn = last30.filter { it.type == TxType.INGRESO }.sumOf { it.amount }
    val mOut = last30.filter { it.type == TxType.GASTO }.sumOf { it.amount }
    val net = mIn - mOut

    val groups = data.txs
        .filter { filter == Filter.Todo || (filter == Filter.Ingreso) == (it.type == TxType.INGRESO) }
        .sortedWith(compareByDescending<Tx> { it.date }.thenByDescending { it.id })
        .groupBy { it.date }

    ScreenScaffold("Últimos 30 días · ${last30.size} movimientos", "Movimientos") {
        GlassCard(padding = PaddingValues(horizontal = 18.dp, vertical = 16.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Stat("Ingresos", Money.fmt(cur, mIn), CaudalColors.Positive, Modifier.weight(1f))
                Stat("Gastos", Money.fmt(cur, mOut), CaudalColors.Ink, Modifier.weight(1f))
                Stat("Neto", (if (net >= 0) "+ " else "− ") + Money.fmt(cur, kotlin.math.abs(net)), CaudalColors.Ink, Modifier.weight(1f))
            }
        }
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(Color.White.copy(alpha = .35f)).border(1.dp, Color.White.copy(alpha = .7f), RoundedCornerShape(22.dp)).padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Filter.entries.forEach { f ->
                val on = filter == f
                Box(
                    Modifier.weight(1f).clip(RoundedCornerShape(18.dp)).background(if (on) Color.White.copy(alpha = .92f) else Color.Transparent)
                        .clickable(remember { MutableInteractionSource() }, null) { filter = f }.padding(vertical = 9.dp),
                    contentAlignment = Alignment.Center,
                ) { Text(f.label, style = ct(14, if (on) 600 else 500, if (on) CaudalColors.Ink else CaudalColors.InkMute)) }
            }
        }
        if (groups.isEmpty()) Text("Sin movimientos todavía.", style = CaudalType.Small, modifier = Modifier.padding(8.dp))
        groups.forEach { (date, items) ->
            val dayNet = items.sumOf { if (it.type == TxType.INGRESO) it.amount else -it.amount }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
                    Text(PeriodMath.dayLabel(date, today), style = ct(13, 600, CaudalColors.InkSoft), modifier = Modifier.weight(1f))
                    Text((if (dayNet >= 0) "+ " else "− ") + Money.fmt(cur, kotlin.math.abs(dayNet)), style = ct(13, 400, CaudalColors.InkSoft))
                }
                GlassCard(shape = RoundedCornerShape(26.dp), padding = PaddingValues(horizontal = 16.dp, vertical = 4.dp)) {
                    items.forEach { TxRow(it, data.envelopes, cur, null, dot = 38.dp, iconSize = 17.dp, inset = false) }
                }
            }
        }
    }
}

@Composable
private fun Stat(label: String, value: String, color: Color, modifier: Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, style = ct(11, 400, CaudalColors.InkMute))
        Text(value, style = ct(14, 600, color))
    }
}
