package pe.platadiaria.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pe.platadiaria.domain.*
import pe.platadiaria.ui.CaudalViewModel
import pe.platadiaria.ui.Route
import pe.platadiaria.ui.components.*
import pe.platadiaria.ui.theme.*

private enum class GoalOp { PASS, WITHDRAW }

private fun fmtAmt(v: Double) = if (v % 1.0 == 0.0) v.toLong().toString() else "%.2f".format(java.util.Locale.US, v)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(data: CaudalData, vm: CaudalViewModel) {
    val today = vm.today
    val s = data.settings; val cur = s.currency
    val period = PeriodMath.of(s, today)
    var active by remember { mutableStateOf<String?>(null) }
    var goalSheet by remember { mutableStateOf<Pair<String, GoalOp>?>(null) }
    var lastGoalSheet by remember { mutableStateOf<Pair<String, GoalOp>?>(null) }
    var goalAmt by remember { mutableStateOf("") }
    var payFor by remember { mutableStateOf<String?>(null) }
    var lastPayFor by remember { mutableStateOf<String?>(null) }
    var payAmt by remember { mutableStateOf("") }
    if (goalSheet != null) lastGoalSheet = goalSheet
    if (payFor != null) lastPayFor = payFor

    // ---- Total ("ahorro hormiga") y su nota de origen ----
    val total = Budget.total(s, data.envelopes, data.txs, data.contributions)
    val (tInt, tDec) = Money.split(cur, total)
    val extraIncome = Budget.extraIncome(data.txs)
    val totalNote = "Sobrante de tu reparto" + (if (s.hasSav) " + ahorro previo" else "") + (if (extraIncome > 0) " + ingresos" else "") + (if (s.carry != 0.0) " + sobrantes de periodos" else "")
    val last30 = Budget.lastDays(data.txs, today, 30)

    // ---- Gastado por categoría en la ventana de la distribución ----
    fun spentOf(e: Envelope) = data.txs.filter { it.type == TxType.GASTO && !it.fromTotal && it.cat == e.id && period.has(it) }.sumOf { it.amount }
    val arcs = data.envelopes.filter { it.assigned > 0 }.map { DonutArc(it.id, it.assigned, spentOf(it), c(it.color), it.fixed && !it.paid) }
    val spentAll = data.envelopes.sumOf { spentOf(it) }
    val allocated = arcs.sumOf { it.assigned }
    val act = data.envelopes.firstOrNull { it.id == active }
    val windowLabel = when (s.freq) { Frequency.MENSUAL -> "Este mes"; Frequency.QUINCENAL -> "Esta quincena"; Frequency.SEMANAL -> "Esta semana"; Frequency.VARIA -> "Este periodo" }

    val pending = Budget.pendingFixed(data.envelopes)
    val alerts = Budget.alerts(data.envelopes) { spentOf(it) }
    val avail = s.income - Budget.spentIn(data.txs, period)

    Box(Modifier.fillMaxSize()) {
    ScreenScaffold(
        subtitle = "${PeriodMath.wdFull[today.dayOfWeek]} ${today.dayOfMonth} de ${PeriodMath.monthName(today)}", title = "Inicio",
        trailing = { Avatar(s.name) },
    ) {
        GlassCard(padding = PaddingValues(20.dp), modifier = Modifier) {
            Text("Total de dinero", style = ct(13, 500, CaudalColors.InkSoft))
            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(tInt, style = CaudalType.Hero)
                Text(tDec, style = ct(22, 500, CaudalColors.Ink.copy(alpha = .45f)), modifier = Modifier.padding(bottom = 3.dp))
            }
            Text(totalNote, style = ct(12, 400, CaudalColors.InkMute, lh = 17.sp), modifier = Modifier.padding(top = 4.dp))
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MiniStat("↓ Ingresos · 30 d", Money.fmt(cur, last30.filter { it.type == TxType.INGRESO }.sumOf { it.amount }), CaudalColors.PositiveText, Modifier.weight(1f))
                MiniStat("↑ Gastos · 30 d", Money.fmt(cur, last30.filter { it.type == TxType.GASTO }.sumOf { it.amount }), CaudalColors.Ink, Modifier.weight(1f))
            }
        }

        // Acceso al presupuesto del periodo (Cubrir) y a Movimientos.
        GlassCard(Modifier.clickable(remember { MutableInteractionSource() }, null) { vm.go(Route.Budget) }, CaudalShapes.CardS, PaddingValues(horizontal = 20.dp, vertical = 14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Presupuesto · ${period.title}", style = ct(13, 500, CaudalColors.InkSoft))
                    Text("Disponible ${Money.fmt0(cur, avail)}", style = CaudalType.Section)
                }
                LIcon(Lucide.chevronRight, CaudalColors.InkMute, 20.dp)
            }
        }

        // ---- Balance (metas): − retira, + pasa ----
        GlassCard(padding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 8.dp)) {
            Row(Modifier.fillMaxWidth().padding(bottom = 2.dp), verticalAlignment = Alignment.Bottom) {
                Text("Balance", style = CaudalType.Section, modifier = Modifier.weight(1f))
                Text(Money.fmt(cur, data.goals.sumOf { it.amount }), style = CaudalType.Tiny)
            }
            Text("Disponible para repartir: ${Money.fmt0(cur, Budget.maxToGoal(total))} · + para pasar, − para retirar", style = ct(12, 400, CaudalColors.InkMute, lh = 17.sp), modifier = Modifier.padding(bottom = 4.dp))
            data.goals.forEach { g ->
                Column(Modifier.padding(vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(g.name, style = CaudalType.Body, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(Money.fmt(cur, g.amount), style = CaudalType.BodyStrong)
                        RoundBtn(Lucide.minus, g.amount > 0) { goalAmt = ""; goalSheet = g.id to GoalOp.WITHDRAW }
                        RoundBtn(Lucide.plus, total > 0) { goalAmt = ""; goalSheet = g.id to GoalOp.PASS }
                    }
                    ProgressBar((g.amount / g.target).toFloat().coerceIn(0f, 1f), c(g.color))
                }
            }
        }

        // ---- Pagos fijos por confirmar ----
        if (pending.isNotEmpty()) GlassCard(shape = CaudalShapes.CardS, padding = PaddingValues(horizontal = 18.dp, vertical = 14.dp)) {
            Text("Pagos fijos por confirmar", style = CaudalType.Section)
            pending.forEach { e ->
                Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    IconDot(c(e.color), Lucide.forCategory(e.icon), 38.dp, 17.dp)
                    Column(Modifier.weight(1f)) {
                        Text(e.name, style = ct(15, 500), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("Vence el ${e.payDay} · estimado ${Money.fmt0(cur, e.estimate)}", style = ct(12, 400, CaudalColors.InkMute))
                    }
                    Box(Modifier.clip(CaudalShapes.Chip).background(CaudalColors.Ink).pressable(.94f) { payAmt = fmtAmt(e.estimate); payFor = e.id }.padding(horizontal = 14.dp, vertical = 8.dp)) {
                        Text("Ya pagué", style = ct(13, 600, Color.White))
                    }
                }
            }
        }

        // ---- Avisos al 80% ----
        if (alerts.isNotEmpty()) GlassCard(shape = CaudalShapes.CardS, padding = PaddingValues(horizontal = 18.dp, vertical = 14.dp)) {
            Text("⚠ Ojo con estas categorías", style = CaudalType.Section)
            alerts.forEach { a ->
                Row(Modifier.fillMaxWidth().padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(Modifier.size(10.dp).background(c(a.env.color), CircleShape))
                    Text(a.env.name, style = ct(14, 500), modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(Budget.alertMessage(a, cur, if (period.open) null else period.daysLeft(today)), style = ct(13, 500, if (a.ratio > 1.0) CaudalColors.Alert else CaudalColors.Ink))
                }
            }
        }

        // ---- Aviso: las categorías se pasaron en conjunto y saldrá del total al cerrar ----
        Budget.overspendWarning(Budget.closeLeft(data.envelopes, data.txs, period), cur)?.let { msg ->
            Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(Color(0xB3FFE6E1)).border(1.dp, Color.White.copy(alpha = .85f), RoundedCornerShape(22.dp)).padding(horizontal = 16.dp, vertical = 14.dp)) {
                Text(msg, style = ct(14, 500, Color(0xFF8A2416), lh = 20.sp))
            }
        }

        // ---- Distribución: una porción por categoría del reparto ----
        GlassCard(padding = PaddingValues(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 16.dp)) {
            Text("Distribución", style = CaudalType.Section)
            Text("$windowLabel · según tu reparto", style = CaudalType.Tiny, modifier = Modifier.padding(top = 2.dp))
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
                Text(Money.fmt(cur, spentAll), style = ct(26, 600, tracking = -.02f), modifier = Modifier.weight(1f))
                Text("de ${Money.fmt(cur, allocated)} repartido", style = CaudalType.Tiny)
            }
            Spacer(Modifier.height(14.dp))
            Box(Modifier.align(Alignment.CenterHorizontally).size(240.dp), contentAlignment = Alignment.Center) {
                Donut(arcs, active, { active = it })
                Column(
                    Modifier.size(136.dp).clip(CircleShape).background(Color.White.copy(alpha = .5f)).border(1.dp, Color.White.copy(alpha = .8f), CircleShape)
                        .clickable(remember { MutableInteractionSource() }, null) { active = null },
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
                ) {
                    Text(act?.name ?: "Gastado", style = CaudalType.Tiny, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 10.dp))
                    Text(Money.fmt(cur, if (act != null) spentOf(act) else spentAll), style = ct(22, 600, tracking = -.02f))
                    Text(
                        when {
                            act == null -> "de ${Money.fmt0(cur, allocated)}"
                            act.fixed && !act.paid -> "reservado · vence el ${act.payDay}"
                            else -> "de ${Money.fmt0(cur, act.assigned)}" + if (spentOf(act) > act.assigned) " · te pasaste" else ""
                        },
                        style = CaudalType.Tiny,
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                data.envelopes.filter { it.assigned > 0 }.forEach { e ->
                    val on = active == e.id
                    Row(
                        Modifier.clip(CaudalShapes.Chip).background(if (on) Color.White.copy(alpha = .8f) else Color.Transparent)
                            .border(1.dp, Color.White.copy(alpha = .8f), CaudalShapes.Chip).clickable(remember { MutableInteractionSource() }, null) { active = if (on) null else e.id }
                            .padding(start = 8.dp, end = 11.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(Modifier.size(9.dp).background(c(e.color), CircleShape))
                        Text(e.name, style = ct(13))
                        Text(if (e.fixed && !e.paid) "reservado" else "${Math.round(spentOf(e) / e.assigned * 100)}% usado", style = ct(13, 400, CaudalColors.Ink.copy(alpha = .5f)))
                    }
                }
            }
        }
    }

    // ---- Pasar a una meta / retirar de ella ----
    GlassSheet(goalSheet != null, { goalSheet = null }) {
        val (gid, op) = lastGoalSheet ?: return@GlassSheet
        val g = data.goals.firstOrNull { it.id == gid } ?: return@GlassSheet
        val pass = op == GoalOp.PASS
        val max = if (pass) Budget.maxToGoal(total) else Budget.maxFromGoal(g)
        val n = goalAmt.toDoubleOrNull() ?: 0.0
        val over = n > max + 1e-9
        SheetHeader(if (pass) "Pasar a ${g.name}" else "Retirar de ${g.name}",
            if (pass) "Disponible en tu total: ${Money.fmt(cur, max)}" else "En esta meta: ${Money.fmt(cur, max)}") { goalSheet = null }
        AmountInput(goalAmt, cur) { goalAmt = it }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(20.0, 50.0, 100.0).forEach { v -> AmtChip(Money.fmt0(cur, v), Modifier.weight(1f)) { goalAmt = fmtAmt(v) } }
            AmtChip("Todo", Modifier.weight(1f)) { goalAmt = fmtAmt(max) }
        }
        if (over) Text("Máximo ${Money.fmt(cur, max)}", style = ct(13, 600, CaudalColors.Alert))
        if (!pass) Text("Úsalo en una emergencia: vuelve a tu total de Inicio.", style = ct(13, 400, CaudalColors.InkSoft, lh = 19.sp))
        PrimaryButton(if (pass) "Pasar a la meta" else "Retirar a mi total", enabled = n > 0 && !over) {
            if (pass) vm.moveToGoal(g.id, n) else vm.withdrawFromGoal(g.id, n)
            goalSheet = null
        }
    }

    // ---- "Ya pagué" ----
    GlassSheet(payFor != null, { payFor = null }) {
        val e = data.envelopes.firstOrNull { it.id == lastPayFor } ?: return@GlassSheet
        val n = payAmt.toDoubleOrNull() ?: 0.0
        val diff = n - e.estimate
        SheetHeader("¿Cuánto pagaste de ${e.name}?", "Estimado: ${Money.fmt(cur, e.estimate)}. Cámbialo si fue distinto.") { payFor = null }
        AmountInput(payAmt, cur) { payAmt = it }
        Text(
            when { n <= 0 || kotlin.math.abs(diff) < .005 -> "Igual a lo estimado."
                diff < 0 -> "Te sobran ${Money.fmt(cur, -diff)}: se suman al sobrante de ${e.name}."
                else -> "Son ${Money.fmt(cur, diff)} más: podrás cubrirlos con otra categoría en Presupuesto." },
            style = ct(13, 400, if (diff > .005 && n > 0) CaudalColors.Alert else CaudalColors.InkSoft, lh = 19.sp),
        )
        if (!Budget.hasReserve(e)) {
            // Varía: el fijo quedó en 0 al empezar el periodo.
            Text("Este fijo no tiene dinero reservado.", style = ct(14, 600, CaudalColors.Alert))
            Text(if (n > Budget.maxToGoal(total)) "Tu total no alcanza para cubrirlo (tienes ${Money.fmt(cur, Budget.maxToGoal(total))})." else "Puedes cubrirlo desde tu total (tienes ${Money.fmt(cur, Budget.maxToGoal(total))}).",
                style = ct(13, 400, CaudalColors.InkSoft, lh = 19.sp))
            PrimaryButton("Cubrir desde tu total y pagar", enabled = n > 0 && n <= total + 1e-9, height = 52.dp, radius = 26.dp) { vm.payFixed(e.id, n, coverFromTotal = true); payFor = null }
            Box(Modifier.fillMaxWidth().height(52.dp).clip(RoundedCornerShape(26.dp)).background(Color.White.copy(alpha = .7f)).border(1.dp, Color.White.copy(alpha = .9f), RoundedCornerShape(26.dp)).pressable(.98f) { if (n > 0) { vm.payFixed(e.id, n); payFor = null } }, contentAlignment = Alignment.Center) {
                Text("Pagar sin cubrir", style = ct(16, 600))
            }
        } else PrimaryButton("Confirmar pago", enabled = n > 0) { vm.payFixed(e.id, n); payFor = null }
    }

    // ---- ¿Subimos el fijo? ----
    val adj = vm.adjust
    var lastAdj by remember { mutableStateOf(adj) }
    if (adj != null) lastAdj = adj
    GlassSheet(adj != null, { vm.dismissAdjust() }) {
        val (id, amt) = lastAdj ?: return@GlassSheet
        val e = data.envelopes.firstOrNull { it.id == id } ?: return@GlassSheet
        SheetHeader("¿${if (amt >= e.assigned) "Subimos" else "Bajamos"} ${e.name} a ${Money.fmt0(cur, amt)}?",
            "Las últimas 3 veces pagaste ${Money.fmt0(cur, amt)} y tienes ${Money.fmt0(cur, e.assigned)} asignado.") { vm.dismissAdjust() }
        // Subir el fijo sale del dinero sin repartir; si no alcanza, se muestra el máximo y el botón queda deshabilitado.
        val maxAdj = Budget.maxAssignable(data.envelopes, s.income, id)
        val noAlcanza = amt > maxAdj + 1e-9
        if (noAlcanza) Text("Solo tienes ${Money.fmt(cur, Budget.leftover(s.income, data.envelopes))} sin repartir: el máximo para ${e.name} es ${Money.fmt(cur, maxAdj)}.", style = ct(13, 600, CaudalColors.Alert, lh = 19.sp))
        PrimaryButton("Sí, ajustar", enabled = !noAlcanza, height = 52.dp, radius = 26.dp) { vm.acceptAdjust() }
        Box(Modifier.fillMaxWidth().height(52.dp).clip(RoundedCornerShape(26.dp)).background(Color.White.copy(alpha = .7f)).border(1.dp, Color.White.copy(alpha = .9f), RoundedCornerShape(26.dp)).pressable(.98f) { vm.dismissAdjust() }, contentAlignment = Alignment.Center) {
            Text("Dejarlo igual", style = ct(16, 600))
        }
    }
    }
}

@Composable
private fun SheetHeader(title: String, sub: String, onClose: () -> Unit) {
    Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = ct(20, 700, tracking = -.02f)); Text(sub, style = CaudalType.Small)
        }
        Box(Modifier.size(36.dp).clip(CircleShape).background(Color.White.copy(alpha = .7f)).border(1.dp, Color.White.copy(alpha = .9f), CircleShape)
            .clickable(remember { MutableInteractionSource() }, null) { onClose() }, contentAlignment = Alignment.Center) { LIcon(Lucide.x, CaudalColors.Ink, 16.dp) }
    }
}

@Composable
private fun AmountInput(text: String, cur: String, onChange: (String) -> Unit) {
    Row(Modifier.fillMaxWidth().clip(CaudalShapes.Inner).background(Color.White.copy(alpha = .6f)).border(1.dp, Color.White.copy(alpha = .9f), CaudalShapes.Inner).padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(cur, style = ct(22, 600, CaudalColors.Ink.copy(alpha = .45f)))
        BasicTextField(
            text, { v -> onChange(v.filter { it.isDigit() || it == '.' }.let { s -> if (s.count { it == '.' } > 1) text else s }.take(9)) },
            singleLine = true, textStyle = ct(30, 600, tracking = -.03f), cursorBrush = SolidColor(CaudalColors.Ink),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun AmtChip(label: String, modifier: Modifier, onClick: () -> Unit) {
    Box(modifier.clip(CaudalShapes.Chip).background(Color.White.copy(alpha = .6f)).border(1.dp, Color.White.copy(alpha = .9f), CaudalShapes.Chip).pressable(.96f, onClick).padding(vertical = 9.dp), contentAlignment = Alignment.Center) {
        Text(label, style = ct(13, 600))
    }
}

@Composable
private fun RoundBtn(icon: String, enabled: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.size(32.dp).alpha(if (enabled) 1f else .3f).clip(CircleShape).background(CaudalColors.Ink.copy(alpha = .07f)).then(if (enabled) Modifier.pressable(.9f, onClick) else Modifier),
        contentAlignment = Alignment.Center,
    ) { LIcon(icon, CaudalColors.Ink, 16.dp, 2.2f) }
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
    Box(Modifier.fillMaxWidth().height(height.dp).clip(RoundedCornerShape(height.dp / 2)).background(CaudalColors.Track)) {
        Box(Modifier.fillMaxWidth(fraction).fillMaxHeight().clip(RoundedCornerShape(height.dp / 2)).background(color))
    }
}
