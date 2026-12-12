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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import pe.platadiaria.domain.*
import pe.platadiaria.ui.components.*
import pe.platadiaria.ui.theme.*
import java.time.LocalDate

private data class CatOpt(val id: String, val label: String, val color: Color, val icon: String)

@Composable
fun AddScreen(data: CaudalData, today: LocalDate, highlight: Long?, onSave: (TxType, String, Double, String) -> Unit, onSeeAll: () -> Unit) {
    val cur = data.settings.currency
    var type by remember { mutableStateOf(TxType.GASTO) }
    var sheet by remember { mutableStateOf(false) }
    var selId by remember { mutableStateOf("") }
    var amt by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    val ing = type == TxType.INGRESO

    val cats = if (ing) IncomeCategories.map { CatOpt(it.first, it.second, c(it.third), Lucide.forCategory(it.first)) }
    else data.envelopes.map { CatOpt(it.id, it.name, c(it.color), Lucide.forCategory(it.icon)) }
    val sel = cats.firstOrNull { it.id == selId } ?: cats.firstOrNull()
    val amtNum = amt.toDoubleOrNull() ?: 0.0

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
                            .clickable(remember { MutableInteractionSource() }, null) { type = t }.padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) { Text(label, style = ct(15, 600, if (!on) CaudalColors.InkMute else if (t == TxType.INGRESO) CaudalColors.Positive else CaudalColors.Ink)) }
                }
            }
            GlassCard(padding = PaddingValues(18.dp)) {
                Text("Categoría", style = CaudalType.Section)
                Spacer(Modifier.height(14.dp))
                cats.chunked(3).forEachIndexed { i, row ->
                    if (i > 0) Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        row.forEach { cat ->
                            Column(
                                Modifier.weight(1f).clip(CaudalShapes.Radio).background(Color.White.copy(alpha = .5f)).border(1.dp, Color.White.copy(alpha = .85f), CaudalShapes.Radio)
                                    .pressable(.94f) { selId = cat.id; amt = ""; note = ""; sheet = true }.padding(top = 14.dp, bottom = 12.dp, start = 6.dp, end = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                IconDot(cat.color, cat.icon, 42.dp, 20.dp, shadowed = true)
                                Text(cat.label, style = ct(13), maxLines = 1)
                            }
                        }
                        repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
            Row(Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, top = 2.dp), verticalAlignment = Alignment.Bottom) {
                Text("Movimientos", style = CaudalType.Section, modifier = Modifier.weight(1f))
                Text("Ver todos ›", style = CaudalType.Small, modifier = Modifier.clickable(remember { MutableInteractionSource() }, null) { onSeeAll() })
            }
            GlassCard(padding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)) {
                val recent = data.txs.sortedWith(compareByDescending<Tx> { it.date }.thenByDescending { it.id }).take(4)
                if (recent.isEmpty()) Text("Aún no hay movimientos.", style = CaudalType.Small, modifier = Modifier.padding(vertical = 14.dp))
                recent.forEach { TxRow(it, data.envelopes, cur, subtitleWithDay(it, data.envelopes, today), highlighted = it.id == highlight) }
            }
        }

        GlassSheet(sheet, { sheet = false }) {
            if (sel == null) return@GlassSheet
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconDot(sel.color, sel.icon, 38.dp, 18.dp)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(sel.label, style = ct(16, 600))
                    Text("${if (ing) "Ingreso" else "Gasto"} · Hoy", style = CaudalType.Tiny)
                }
                Box(Modifier.size(36.dp).clip(CircleShape).background(Color.White.copy(alpha = .7f)).border(1.dp, Color.White.copy(alpha = .9f), CircleShape)
                    .clickable(remember { MutableInteractionSource() }, null) { sheet = false }, contentAlignment = Alignment.Center) { LIcon(Lucide.x, CaudalColors.Ink, 16.dp) }
            }
            Text(
                (if (ing) "+ " else "− ") + "$cur ${amt.ifEmpty { "0" }}", style = CaudalType.Hero.copy(color = if (ing) CaudalColors.Positive else CaudalColors.Ink),
                textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
            )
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
            PrimaryButton("Guardar ${if (ing) "ingreso" else "gasto"}", enabled = amtNum > 0) {
                onSave(type, sel.id, amtNum, note); sheet = false
            }
        }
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
