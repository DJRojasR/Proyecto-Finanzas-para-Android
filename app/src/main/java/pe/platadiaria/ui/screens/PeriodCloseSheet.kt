package pe.platadiaria.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import pe.platadiaria.data.MonthClose
import pe.platadiaria.domain.GoalProgress
import pe.platadiaria.ui.AppCard
import pe.platadiaria.ui.PrimaryButton
import pe.platadiaria.ui.SelectChip
import pe.platadiaria.ui.soles
import pe.platadiaria.ui.theme.Rojo
import pe.platadiaria.ui.theme.TextoSuave
import pe.platadiaria.ui.theme.Verde
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

/**
 * Cierre de mes pendiente: el usuario decide a dónde va el sobrante (o de dónde sale el déficit)
 * en vez de que la app lo mande siempre al fondo de emergencia. Se muestra cuando hay algún
 * [MonthClose] con resolved == false (ver FinanzasViewModel.pendingCloses).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PeriodCloseSheet(
    close: MonthClose,
    goals: List<GoalProgress>,
    onDismiss: () -> Unit,
    onConfirm: (destino: String, guardarComoPreferencia: Boolean) -> Unit,
) {
    val net = close.netCents
    val surplus = net > 0
    // Metas elegibles para "a una meta" / "dividir": se excluyen las implícitas (Ahorro general,
    // Fondo de emergencia) porque ya tienen su propio botón o su propio flujo.
    val candidateGoals = goals.filter { it.goal.iconKey != "ahorro_general" && it.goal.iconKey != "emergencia" }

    var mode by remember { mutableStateOf(0) } // 0 = ahorro, 1 = una meta, 2 = dividir
    var selectedGoalId by remember { mutableStateOf(candidateGoals.firstOrNull()?.goal?.id) }
    var remember2 by remember { mutableStateOf(false) }

    val destino = when (mode) {
        1 -> selectedGoalId?.let { "meta:$it" }
        2 -> selectedGoalId?.let { "dividir:$it" } ?: "dividir"
        else -> "ahorro"
    }
    val needsGoal = mode == 1 || mode == 2
    val canConfirm = !needsGoal || selectedGoalId != null

    val ym = YearMonth.of(close.yyyymm / 100, close.yyyymm % 100)
    val monthName = ym.month.getDisplayName(TextStyle.FULL, Locale("es", "PE")).replaceFirstChar { it.uppercase() }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color.White,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text("Cierre de $monthName", style = MaterialTheme.typography.titleLarge)
            Text(
                if (surplus) "Te sobró ${soles(net)} el mes pasado. ¿A dónde va?"
                else "Te faltó ${soles(-net)} el mes pasado. ¿De dónde lo cubrimos?",
                style = MaterialTheme.typography.bodyMedium,
                color = if (surplus) Verde else Rojo,
            )

            SelectChip("A mi ahorro", selected = mode == 0, onClick = { mode = 0 })
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SelectChip("A una meta", selected = mode == 1, onClick = { mode = 1 })
                SelectChip("Dividir entre ahorro y una meta", selected = mode == 2, onClick = { mode = 2 })
            }

            if (needsGoal) {
                if (candidateGoals.isEmpty()) {
                    AppCard(Modifier.fillMaxWidth()) {
                        Text("Aún no tienes otras metas creadas.", style = MaterialTheme.typography.bodySmall)
                    }
                } else {
                    Text("¿Qué meta?", style = MaterialTheme.typography.titleSmall)
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        candidateGoals.forEach { g ->
                            SelectChip(g.goal.name, selected = g.goal.id == selectedGoalId, onClick = { selectedGoalId = g.goal.id })
                        }
                    }
                }
            }

            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Recordar esta elección", style = MaterialTheme.typography.titleSmall)
                    Text("La próxima vez lo hacemos así sin preguntarte (lo puedes cambiar en Ajustes).", style = MaterialTheme.typography.bodySmall, color = TextoSuave)
                }
                Spacer(Modifier.width(8.dp))
                Switch(checked = remember2, onCheckedChange = { remember2 = it })
            }

            PrimaryButton(
                text = "Confirmar",
                enabled = canConfirm,
                onClick = { destino?.let { onConfirm(it, remember2) } },
            )
            Text(
                "Decidir después",
                style = MaterialTheme.typography.labelLarge,
                color = TextoSuave,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(50))
                    .clickable(onClick = onDismiss)
                    .padding(vertical = 12.dp),
            )
        }
    }
}
