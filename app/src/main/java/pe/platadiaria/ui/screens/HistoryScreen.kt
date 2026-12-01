package pe.platadiaria.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.NorthEast
import androidx.compose.material.icons.rounded.SouthWest
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import pe.platadiaria.data.AccountIds
import pe.platadiaria.data.Movement
import pe.platadiaria.data.MovementType
import pe.platadiaria.ui.AppCard
import pe.platadiaria.ui.accountName
import pe.platadiaria.ui.CircleIconButton
import pe.platadiaria.ui.FinanzasViewModel
import pe.platadiaria.ui.IconTile
import pe.platadiaria.ui.Nav
import pe.platadiaria.ui.PillTabs
import pe.platadiaria.ui.QuickAddRequest
import pe.platadiaria.ui.Styles
import pe.platadiaria.ui.corto
import pe.platadiaria.ui.mesAnio
import pe.platadiaria.ui.soles
import pe.platadiaria.ui.theme.Azul
import pe.platadiaria.ui.theme.Morado
import pe.platadiaria.ui.theme.Rojo
import pe.platadiaria.ui.theme.RojoSuave
import pe.platadiaria.ui.theme.Texto
import pe.platadiaria.ui.theme.TextoSuave
import pe.platadiaria.ui.theme.Verde
import pe.platadiaria.ui.theme.VerdeSuave
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun HistoryScreen(vm: FinanzasViewModel, nav: Nav) {
    val movements by vm.movements.collectAsState()
    var monthEpoch by rememberSaveable { mutableLongStateOf(LocalDate.now().withDayOfMonth(1).toEpochDay()) }
    var filter by rememberSaveable { mutableIntStateOf(0) }
    val month = LocalDate.ofEpochDay(monthEpoch)
    val zone = ZoneId.systemDefault()

    fun dateOf(m: Movement) = Instant.ofEpochMilli(m.timestamp).atZone(zone).toLocalDate()

    val inMonth = movements.filter { val d = dateOf(it); d.year == month.year && d.month == month.month }
    val income = inMonth.filter { it.type == MovementType.INGRESO }.sumOf { it.amountCents }
    val expense = inMonth.filter { it.type == MovementType.GASTO }.sumOf { it.amountCents }
    val shown = inMonth.filter {
        when (filter) {
            1 -> it.type == MovementType.GASTO
            2 -> it.type == MovementType.INGRESO
            3 -> it.type == MovementType.AHORRO || it.type == MovementType.RETIRO
            else -> true
        }
    }
    val byDay = shown.groupBy { dateOf(it) }.toSortedMap(compareByDescending { it })

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Text(
                "Movimientos",
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.statusBarsPadding().padding(top = 16.dp),
            )
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircleIconButton(Icons.Rounded.ChevronLeft, "Mes anterior", onClick = { monthEpoch = month.minusMonths(1).toEpochDay() })
                Text(month.mesAnio(), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                CircleIconButton(Icons.Rounded.ChevronRight, "Mes siguiente", onClick = { monthEpoch = month.plusMonths(1).toEpochDay() })
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                FlowPill("Entró", income, Verde, VerdeSuave, up = true, modifier = Modifier.weight(1f))
                FlowPill("Salió", expense, Rojo, RojoSuave, up = false, modifier = Modifier.weight(1f))
            }
        }
        item {
            PillTabs(listOf("Todos", "Gastos", "Ingresos", "Metas"), filter, { filter = it }, Modifier.fillMaxWidth())
        }
        if (byDay.isEmpty()) {
            item {
                AppCard(Modifier.fillMaxWidth()) {
                    Text("No hay movimientos en ${month.mesAnio().lowercase()}.", style = MaterialTheme.typography.titleSmall)
                    Text("Usa el botón + para registrar.", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        byDay.forEach { (day, list) ->
            item(key = day.toEpochDay()) {
                Column {
                    Row(Modifier.padding(horizontal = 4.dp)) {
                        Text(dayTitle(day), style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                        val spent = list.filter { it.type == MovementType.GASTO }.sumOf { it.amountCents }
                        if (spent > 0) Text("-${soles(spent)}", style = MaterialTheme.typography.titleSmall, color = TextoSuave)
                    }
                    Spacer(Modifier.height(8.dp))
                    AppCard(Modifier.fillMaxWidth(), padding = 8.dp) {
                        list.forEach { m ->
                            MovementRow(m, onClick = { nav.quickAdd(QuickAddRequest(m.type, m.category, editing = m)) })
                        }
                    }
                }
            }
        }
    }
}

private fun dayTitle(d: LocalDate): String {
    val today = LocalDate.now()
    return when (d) {
        today -> "Hoy"
        today.minusDays(1) -> "Ayer"
        else -> d.corto()
    }
}

@Composable
private fun FlowPill(label: String, cents: Long, color: Color, bg: Color, up: Boolean, modifier: Modifier = Modifier) {
    Row(
        modifier
            .clip(RoundedCornerShape(50))
            .background(bg)
            .padding(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(40.dp).clip(CircleShape).background(color), contentAlignment = Alignment.Center) {
            Icon(if (up) Icons.Rounded.SouthWest else Icons.Rounded.NorthEast, contentDescription = null, tint = Color.White)
        }
        Spacer(Modifier.width(10.dp))
        Column {
            Text(label, style = MaterialTheme.typography.labelMedium, color = color)
            Text(soles(cents), style = MaterialTheme.typography.titleMedium, maxLines = 1)
        }
    }
}

private val timeFmt = DateTimeFormatter.ofPattern("HH:mm")

/** Fila de un movimiento: ícono de color, descripción, categoría · billetera · hora, monto. */
@Composable
fun MovementRow(m: Movement, onClick: () -> Unit) {
    val time = Instant.ofEpochMilli(m.timestamp).atZone(ZoneId.systemDefault())
    val (sign, color) = when (m.type) {
        MovementType.INGRESO -> "+" to Verde
        MovementType.GASTO -> "-" to Texto
        MovementType.AHORRO -> "→ " to Morado
        MovementType.RETIRO -> "← " to Morado
        MovementType.TRANSFERENCIA -> "⇄ " to Azul
    }
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconTile(Styles.category(m.category), size = 44.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(m.description, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            val fromName = accountName(m.accountId)
            val toName = accountName(m.toAccountId)
            val where = if (m.type == MovementType.TRANSFERENCIA) "$fromName → $toName" else "${m.category} · $fromName"
            Text(
                "$where · ${time.format(timeFmt)}",
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(8.dp))
        Text(sign + soles(m.amountCents), color = color, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
    }
}
