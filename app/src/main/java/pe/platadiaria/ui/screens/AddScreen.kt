package pe.platadiaria.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import pe.platadiaria.domain.*
import pe.platadiaria.ui.components.*
import pe.platadiaria.ui.theme.*
import pe.platadiaria.data.SeedData
import pe.platadiaria.ui.CaudalViewModel
import pe.platadiaria.ui.Route

private enum class CellKind { CAT, NEW, TOTAL }
private data class Cell(val kind: CellKind, val id: String, val label: String, val color: Color, val icon: String, val sub: String? = null, val subRed: Boolean = false)
/** Ingreso de quien "Varía" a la espera de decidir si se reparte. */
private class PendingIncome(val cat: String, val amount: Double, val note: String)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddScreen(data: CaudalData, vm: CaudalViewModel) {
    val today = vm.today
    val cur = data.settings.currency
    val period = PeriodMath.of(data.settings, today)
    var type by remember { mutableStateOf(TxType.GASTO) }
    var sheet by remember { mutableStateOf(false) }
    var selId by remember { mutableStateOf("") }
    var fromTotalSel by remember { mutableStateOf(false) }
    var totConfirm by remember { mutableStateOf(false) }
    var newCat by remember { mutableStateOf(false) }
    var pending by remember { mutableStateOf<PendingIncome?>(null) }
    var amt by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    val ing = type == TxType.INGRESO
    val total = Budget.total(data.settings, data.envelopes, data.txs, data.contributions)

    // Categorías ordenadas por uso (más usadas primero; empate: orden original).
    val uses = remember(data.txs, type) { data.txs.filter { it.type == type }.groupingBy { it.cat }.eachCount() }
    val cats: List<Cell> = (if (ing) {
        IncomeCategories.map { Cell(CellKind.CAT, it.first, it.second, c(it.third), Lucide.forCategory(it.first)) } +
            data.incomeCats.map { Cell(CellKind.CAT, it.id, it.name, c(it.color), Lucide.forCategory(it.icon)) }
    } else {
        Budget.active(data.envelopes).map { e ->
            val spent = Budget.spentIn(data.txs, period, e.id)
            Cell(CellKind.CAT, e.id, e.name, c(e.color), Lucide.forCategory(e.icon), "${Money.fmt0(cur, maxOf(0.0, e.assigned - spent))} libre", spent > e.assigned)
        }
    }).withIndex().sortedWith(compareByDescending<IndexedValue<Cell>> { uses[it.value.id] ?: 0 }.thenBy { it.index }).map { it.value }
    val totalCell = Cell(CellKind.TOTAL, Budget.TOTAL_CAT, "Del total", CaudalColors.Ink, Lucide.lock, "fechas especiales")
    val cells = cats + Cell(CellKind.NEW, "", "Nueva", Color.Transparent, Lucide.plus) + if (ing) emptyList() else listOf(totalCell)

    val sel = if (fromTotalSel && !ing) totalCell else cats.firstOrNull { it.id == selId } ?: cats.firstOrNull()
    val amtNum = amt.toDoubleOrNull() ?: 0.0
    val overTotal = fromTotalSel && !ing && amtNum > total + 1e-9
    val canSave = amtNum > 0 && !overTotal

    fun save() {
        val s = sel ?: return
        if (ing && data.settings.freq == Frequency.VARIA) { pending = PendingIncome(s.id, amtNum, note); sheet = false; return }
        vm.addTx(type, s.id, amtNum, note, fromTotal = fromTotalSel && !ing)
        sheet = false
    }

    Box(Modifier.fillMaxSize()) {
        ScreenScaffold("Nuevo movimiento", "Agregar") {
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Color.White.copy(alpha = .35f)).border(1.dp, Color.White.copy(alpha = .7f), RoundedCornerShape(24.dp)).padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                listOf(TxType.GASTO to "− Gasto", TxType.INGRESO to "+ Ingreso").forEach { (t, label) ->
                    val on = type == t
                    Box(
                        Modifier.weight(1f).clip(CaudalShapes.Control).background(if (on) Color.White.copy(alpha = .92f) else Color.Transparent)
                            .clickable(remember { MutableInteractionSource() }, null) { type = t; fromTotalSel = false }.padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) { Text(label, style = ct(15, 600, if (!on) CaudalColors.InkMute else if (t == TxType.INGRESO) CaudalColors.Positive else CaudalColors.Ink)) }
                }
            }
            GlassCard(padding = PaddingValues(18.dp)) {
                Text("Categoría", style = CaudalType.Section)
                Spacer(Modifier.height(14.dp))
                cells.chunked(3).forEachIndexed { i, row ->
                    if (i > 0) Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        row.forEach { cell ->
                            Column(
                                Modifier.weight(1f).clip(CaudalShapes.Radio).background(Color.White.copy(alpha = .5f)).border(1.dp, Color.White.copy(alpha = .85f), CaudalShapes.Radio)
                                    .pressable(.94f) {
                                        when (cell.kind) {
                                            CellKind.CAT -> { selId = cell.id; fromTotalSel = false; amt = ""; note = ""; sheet = true }
                                            CellKind.NEW -> newCat = true
                                            CellKind.TOTAL -> totConfirm = true
                                        }
                                    }.padding(top = 14.dp, bottom = 12.dp, start = 6.dp, end = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                if (cell.kind == CellKind.NEW) DashedPlus(42.dp) else IconDot(cell.color, cell.icon, 42.dp, 20.dp, shadowed = true)
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(cell.label, style = ct(13), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    if (cell.sub != null) Text(cell.sub, style = ct(11, 400, if (cell.subRed) CaudalColors.Alert else CaudalColors.Ink.copy(alpha = .5f)), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                        repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
            Row(Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, top = 2.dp), verticalAlignment = Alignment.Bottom) {
                Text("Movimientos", style = CaudalType.Section, modifier = Modifier.weight(1f))
                Text("Ver todos ›", style = CaudalType.Small, modifier = Modifier.clickable(remember { MutableInteractionSource() }, null) { vm.go(Route.Movements) })
            }
            GlassCard(padding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)) {
                val recent = data.txs.sortedWith(compareByDescending<Tx> { it.date }.thenByDescending { it.id }).take(4)
                if (recent.isEmpty()) Text("Aún no hay movimientos.", style = CaudalType.Small, modifier = Modifier.padding(vertical = 14.dp))
                recent.forEach { TxRow(it, data.cats, cur, subtitleWithDay(it, data.cats, today), highlighted = it.id == vm.highlightTx) }
            }
        }

        // Nueva categoría de gasto / ingreso
        var newName by remember { mutableStateOf("") }
        LaunchedEffect(newCat) { if (newCat) newName = "" }
        val suggestions = if (ing) SeedData.INCOME_CATALOG.filter { (id, n) -> data.incomeCats.none { it.id == id || it.name.equals(n, true) } }
        else SeedData.suggestedExpense(data.envelopes)
        val archivedHit = if (ing) null else SeedData.archivedMatch(newName, null, data.envelopes)
        val createNew = { id: String?, name: String -> val ok = if (ing) vm.createIncomeCategory(name, id) else vm.createExpenseCategory(name, id); if (ok) newCat = false }
        GlassSheet(newCat, { newCat = false }) {
            Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Nueva categoría de ${if (ing) "ingreso" else "gasto"}", style = ct(20, 700, tracking = -.02f))
                    Text("Elige una o crea la tuya.", style = CaudalType.Small)
                }
                CloseDot { newCat = false }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                BasicTextField(
                    newName, { newName = it.take(20) }, singleLine = true, textStyle = ct(15), cursorBrush = SolidColor(CaudalColors.Ink), modifier = Modifier.weight(1f),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done), keyboardActions = KeyboardActions(onDone = { createNew(null, newName) }),
                    decorationBox = { inner ->
                        Box(Modifier.fillMaxWidth().clip(CaudalShapes.Inner).background(Color.White.copy(alpha = .6f)).border(1.dp, Color.White.copy(alpha = .9f), CaudalShapes.Inner).padding(horizontal = 16.dp, vertical = 13.dp)) {
                            if (newName.isEmpty()) Text("Nombre propio, ej. Suscripciones", style = ct(15, 400, CaudalColors.Ink.copy(alpha = .4f)))
                            inner()
                        }
                    },
                )
                val ok = newName.isNotBlank()
                Box(Modifier.clip(CaudalShapes.Chip).background(CaudalColors.Ink.copy(alpha = if (ok) 1f else .3f)).then(if (ok) Modifier.pressable(.96f) { createNew(null, newName) } else Modifier).padding(horizontal = 18.dp, vertical = 14.dp)) {
                    Text("Crear", style = ct(14, 600, Color.White))
                }
            }
            if (archivedHit != null) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("${archivedHit.name} ya existe: la archivaste porque tiene gastos este periodo.", style = ct(13, 400, CaudalColors.InkSoft, lh = 18.sp), modifier = Modifier.weight(1f))
                Box(Modifier.clip(CaudalShapes.Chip).background(CaudalColors.Ink).pressable(.96f) { vm.restoreCategory(archivedHit.id); newCat = false }.padding(horizontal = 14.dp, vertical = 8.dp)) { Text("Restaurar", style = ct(13, 600, Color.White)) }
            }
            if (suggestions.isEmpty()) Text("Ya agregaste todas las sugeridas. Crea una con tu propio nombre.", style = ct(14, 400, CaudalColors.InkSoft, lh = 20.sp))
            else FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                suggestions.forEach { (id, n) ->
                    Text(n, style = ct(14, 500), modifier = Modifier.clip(CaudalShapes.Chip).background(Color.White.copy(alpha = .6f)).border(1.dp, Color.White.copy(alpha = .9f), CaudalShapes.Chip)
                        .pressable(.96f) { createNew(id, n) }.padding(horizontal = 14.dp, vertical = 9.dp))
                }
            }
        }

        // "Del total · fechas especiales": confirmación
        GlassSheet(totConfirm, { totConfirm = false }) {
            Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("¿Usar dinero de tu total?", style = ct(20, 700, tracking = -.02f), modifier = Modifier.weight(1f))
                CloseDot { totConfirm = false }
            }
            Text("Tu total es tu ahorro hormiga: crece con lo que te sobra. Úsalo solo en fechas especiales, como un cumpleaños o una fiesta.", style = ct(14, 400, CaudalColors.InkSoft, lh = 20.sp))
            Text("Tienes ${Money.fmt(cur, total)} en tu total.", style = ct(14, 600))
            PrimaryButton("Sí, es una fecha especial", height = 52.dp, radius = 26.dp) {
                totConfirm = false; fromTotalSel = true; selId = Budget.TOTAL_CAT; amt = ""; note = ""; sheet = true
            }
            Box(Modifier.fillMaxWidth().height(52.dp).clip(RoundedCornerShape(26.dp)).background(Color.White.copy(alpha = .7f)).border(1.dp, Color.White.copy(alpha = .9f), RoundedCornerShape(26.dp)).pressable(.98f) { totConfirm = false }, contentAlignment = Alignment.Center) {
                Text("Mejor no", style = ct(16, 600))
            }
        }

        // Monto del movimiento
        GlassSheet(sheet, { sheet = false }) {
            if (sel == null) return@GlassSheet
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconDot(sel.color, sel.icon, 38.dp, 18.dp)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(sel.label, style = ct(16, 600))
                    Text("${if (ing) "Ingreso" else "Gasto"} · Hoy", style = CaudalType.Tiny)
                }
                CloseDot { sheet = false }
            }
            Text(
                (if (ing) "+ " else "− ") + "$cur ${amt.ifEmpty { "0" }}", style = CaudalType.Hero.copy(color = if (ing) CaudalColors.Positive else CaudalColors.Ink),
                textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
            )
            if (overTotal) Text("Máximo ${Money.fmt(cur, maxOf(0.0, total))}", style = ct(13, 600, CaudalColors.Alert), textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            BasicTextField(
                note, { note = it.take(60) }, singleLine = true, textStyle = ct(15), cursorBrush = SolidColor(CaudalColors.Ink),
                modifier = Modifier.fillMaxWidth(),
                decorationBox = { inner ->
                    Box(Modifier.fillMaxWidth().clip(CaudalShapes.Inner).background(Color.White.copy(alpha = .6f)).border(1.dp, Color.White.copy(alpha = .9f), CaudalShapes.Inner).padding(horizontal = 16.dp, vertical = 13.dp)) {
                        if (note.isEmpty()) Text("Agregar nota (opcional)", style = ct(15, 400, CaudalColors.Ink.copy(alpha = .4f)))
                        inner()
                    }
                },
            )
            Keypad(amt) { amt = it }
            PrimaryButton("Guardar ${if (ing) "ingreso" else "gasto"}", enabled = canSave) { save() }
        }

        // Quien "Varía": ¿repartes este ingreso?
        GlassSheet(pending != null, { pending = null }) {
            val pi = pending ?: return@GlassSheet
            Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("¿Repartes estos ${Money.fmt0(cur, pi.amount)}?", style = ct(20, 700, tracking = -.02f))
                    Text("Si los repartes, decides en Editar reparto cuánto va a cada categoría. Si no, suman a tu total.", style = CaudalType.Small)
                }
                CloseDot { pending = null }
            }
            PrimaryButton("Repartir ahora", height = 52.dp, radius = 26.dp) { vm.splitIncomeNow(pi.cat, pi.amount, pi.note); pending = null }
            Box(Modifier.fillMaxWidth().height(52.dp).clip(RoundedCornerShape(26.dp)).background(Color.White.copy(alpha = .7f)).border(1.dp, Color.White.copy(alpha = .9f), RoundedCornerShape(26.dp))
                .pressable(.98f) { vm.addTx(TxType.INGRESO, pi.cat, pi.amount, pi.note, distributed = false); pending = null }, contentAlignment = Alignment.Center) {
                Text("Dejar en mi total", style = ct(16, 600))
            }
        }
    }
}

@Composable
private fun CloseDot(onClick: () -> Unit) {
    Box(Modifier.size(36.dp).clip(CircleShape).background(Color.White.copy(alpha = .7f)).border(1.dp, Color.White.copy(alpha = .9f), CircleShape)
        .clickable(remember { MutableInteractionSource() }, null) { onClick() }, contentAlignment = Alignment.Center) { LIcon(Lucide.x, CaudalColors.Ink, 16.dp) }
}

@Composable
private fun DashedPlus(size: androidx.compose.ui.unit.Dp) {
    Canvas(Modifier.size(size)) {
        drawCircle(Color(0x4D1D1D1F), style = Stroke(1.5.dp.toPx(), pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx()))))
        val m = this.size.width / 2; val a = 7.dp.toPx()
        drawLine(CaudalColors.Ink, Offset(m - a, m), Offset(m + a, m), 1.8.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round)
        drawLine(CaudalColors.Ink, Offset(m, m - a), Offset(m, m + a), 1.8.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round)
    }
}

/** Teclado numérico 3×4 del diseño; reglas: máx. 7 dígitos y 2 decimales. */
@Composable
fun Keypad(value: String, onChange: (String) -> Unit) {
    val keys = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", ".", "0", "⌫")
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        keys.chunked(3).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { k ->
                    Box(
                        Modifier.weight(1f).height(52.dp).clip(CaudalShapes.Control).background(Color.White.copy(alpha = .6f)).border(1.dp, Color.White.copy(alpha = .9f), CaudalShapes.Control)
                            .pressable(.96f) { onChange(press(value, k)) },
                        contentAlignment = Alignment.Center,
                    ) { if (k == "⌫") LIcon(Lucide.backspace, CaudalColors.Ink, 22.dp) else Text(k, style = ct(22, 500)) }
                }
            }
        }
    }
}

fun press(a: String, k: String): String = when {
    k == "⌫" -> a.dropLast(1)
    k == "." -> if (a.contains('.')) a else (a.ifEmpty { "0" }) + "."
    a.contains('.') && a.substringAfter('.').length >= 2 -> a
    a.replace(".", "").length >= 7 -> a
    else -> if (a == "0") k else a + k
}
