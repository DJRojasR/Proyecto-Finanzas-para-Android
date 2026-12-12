package pe.platadiaria.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.unit.dp
import pe.platadiaria.domain.GoalTemplates
import pe.platadiaria.domain.Money
import pe.platadiaria.ui.screens.Keypad
import pe.platadiaria.ui.theme.*

/** Hoja para crear una meta: plantillas editables, nombre, objetivo (teclado numérico) y color. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NewGoalSheet(visible: Boolean, currency: String, existingGoals: Int, onDismiss: () -> Unit, onCreate: (String, Double, Long) -> Unit) {
    var name by remember { mutableStateOf("") }
    var target by remember { mutableStateOf("") }
    var color by remember { mutableStateOf(GoalTemplates.nextColor(existingGoals)) }
    androidx.compose.runtime.LaunchedEffect(visible) { if (visible) { name = ""; target = ""; color = GoalTemplates.nextColor(existingGoals) } }
    val t = target.toDoubleOrNull() ?: 0.0

    GlassSheet(visible, onDismiss) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Nueva meta", style = ct(20, 700, tracking = -.02f))
                Text("Elige una plantilla o créala desde cero.", style = CaudalType.Small)
            }
            Box(Modifier.size(36.dp).clip(CircleShape).background(Color.White.copy(alpha = .7f)).border(1.dp, Color.White.copy(alpha = .9f), CircleShape)
                .clickable(remember { MutableInteractionSource() }, null) { onDismiss() }, contentAlignment = Alignment.Center) { LIcon(Lucide.x, CaudalColors.Ink, 16.dp) }
        }
        Column(Modifier.heightIn(max = 560.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                GoalTemplates.all.forEach { tpl ->
                    val on = name == tpl.name
                    Row(
                        Modifier.clip(CaudalShapes.Chip).background(if (on) CaudalColors.Ink else Color.White.copy(alpha = .6f)).border(1.dp, Color.White.copy(alpha = .85f), CaudalShapes.Chip)
                            .pressable(.96f) { name = tpl.name; target = tpl.target.toLong().toString(); color = tpl.color }.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(Modifier.size(9.dp).background(c(tpl.color), CircleShape))
                        Text(tpl.name, style = ct(13, 500, if (on) Color.White else CaudalColors.Ink))
                    }
                }
            }
            BasicTextField(
                name, { name = it.take(28) }, singleLine = true, textStyle = ct(15), cursorBrush = SolidColor(CaudalColors.Ink), modifier = Modifier.fillMaxWidth(),
                decorationBox = { inner ->
                    Box(Modifier.fillMaxWidth().clip(CaudalShapes.Inner).background(Color.White.copy(alpha = .6f)).border(1.dp, Color.White.copy(alpha = .9f), CaudalShapes.Inner).padding(horizontal = 16.dp, vertical = 13.dp)) {
                        if (name.isEmpty()) Text("Nombre de la meta", style = ct(15, 400, CaudalColors.Ink.copy(alpha = .4f)))
                        inner()
                    }
                },
            )
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GoalTemplates.colors.forEach { col ->
                    Box(
                        Modifier.size(28.dp).background(c(col), CircleShape).then(if (col == color) Modifier.border(2.5.dp, Color.White, CircleShape).border(1.dp, CaudalColors.Ink.copy(alpha = .35f), CircleShape) else Modifier)
                            .clickable(remember { MutableInteractionSource() }, null) { color = col },
                    )
                }
            }
            Column(Modifier.fillMaxWidth()) {
                Text("Objetivo", style = CaudalType.Tiny)
                Text("$currency ${target.ifEmpty { "0" }}", style = ct(34, 600, tracking = -.03f))
            }
            Keypad(target) { target = it }
        }
        PrimaryButton("Crear meta", enabled = name.isNotBlank() && t > 0) { onCreate(name, t, color); onDismiss() }
    }
}
