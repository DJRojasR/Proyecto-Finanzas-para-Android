package pe.platadiaria.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import pe.platadiaria.data.IncomeFrequency
import pe.platadiaria.data.IncomeSource
import pe.platadiaria.data.Profile
import pe.platadiaria.domain.Categories
import pe.platadiaria.domain.Profiles
import pe.platadiaria.ui.AppCard
import pe.platadiaria.ui.DayOfMonthPicker
import pe.platadiaria.ui.FinanzasViewModel
import pe.platadiaria.ui.IconTile
import pe.platadiaria.ui.PrimaryButton
import pe.platadiaria.ui.SelectChip
import pe.platadiaria.ui.Styles
import pe.platadiaria.ui.fieldColors
import pe.platadiaria.ui.theme.Rojo

/** Hoja para crear, editar y eliminar fuentes de ingreso (papá, medio tiempo, propinas…). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IncomeSourcesSheet(vm: FinanzasViewModel, onDismiss: () -> Unit) {
    val sources by vm.incomeSources.collectAsState()
    val settings by vm.settings.collectAsState()
    val profile = settings.profile ?: Profile.ESTUDIANTE
    var editing by remember { mutableStateOf<IncomeSource?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color.White,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            val current = editing
            if (current == null) {
                Text("Fuentes de ingreso", style = MaterialTheme.typography.titleLarge)
                Text(
                    "Diferencia de dónde viene tu plata (papá, medio tiempo, propinas…) y cada cuánto llega.",
                    style = MaterialTheme.typography.bodySmall,
                )
                if (sources.isEmpty()) {
                    AppCard(Modifier.fillMaxWidth()) {
                        Text("Aún no agregas ninguna fuente.", style = MaterialTheme.typography.titleSmall)
                    }
                }
                sources.forEach { s ->
                    AppCard(Modifier.fillMaxWidth(), onClick = { editing = s }, padding = 14.dp) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconTile(Styles.category(s.category), size = 44.dp)
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(s.name, style = MaterialTheme.typography.titleSmall)
                                Text("${s.category} · ${frequencyLabel(s.frequency, s.expectedDay)}", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
                PrimaryButton("+ Nueva fuente", onClick = { editing = newIncomeSource() })
            } else {
                IncomeSourceForm(
                    initial = current,
                    profile = profile,
                    onCancel = { editing = null },
                    onSave = { vm.saveIncomeSource(it); editing = null },
                    onDelete = if (current.id != 0L) {
                        { vm.deleteIncomeSource(current); editing = null }
                    } else null,
                )
            }
        }
    }
}

private fun newIncomeSource() = IncomeSource(
    name = "",
    category = Categories.OTROS_INGRESOS,
    frequency = IncomeFrequency.VARIABLE,
    createdAt = System.currentTimeMillis(),
)

private fun frequencyLabel(f: IncomeFrequency, day: Int?): String = when (f) {
    IncomeFrequency.VARIABLE -> "Cuando llegue"
    IncomeFrequency.WEEKLY -> "Cada semana" + (day?.let { " · día $it" } ?: "")
    IncomeFrequency.BIWEEKLY -> "Quincenal" + (day?.let { " · día $it" } ?: "")
    IncomeFrequency.MONTHLY -> "Cada mes" + (day?.let { " · día $it" } ?: "")
}

@Composable
private fun IncomeSourceForm(
    initial: IncomeSource,
    profile: Profile,
    onCancel: () -> Unit,
    onSave: (IncomeSource) -> Unit,
    onDelete: (() -> Unit)?,
) {
    var name by remember { mutableStateOf(initial.name) }
    var category by remember { mutableStateOf(initial.category) }
    var frequency by remember { mutableStateOf(initial.frequency) }
    var day by remember { mutableIntStateOf(initial.expectedDay ?: 1) }

    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onCancel) { Icon(Icons.Rounded.ArrowBack, contentDescription = "Volver") }
        Text(
            if (initial.id == 0L) "Nueva fuente" else "Editar fuente",
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(start = 4.dp),
        )
        Spacer(Modifier.width(1.dp))
        if (onDelete != null) {
            IconButton(onClick = onDelete) { Icon(Icons.Rounded.Delete, contentDescription = "Eliminar", tint = Rojo) }
        }
    }
    OutlinedTextField(
        value = name,
        onValueChange = { name = it },
        label = { Text("¿Quién o qué te paga?") },
        placeholder = { Text("Ej: Papá, Medio tiempo, Propinas") },
        singleLine = true,
        shape = RoundedCornerShape(16.dp),
        colors = fieldColors(),
        modifier = Modifier.fillMaxWidth(),
    )
    Text("Categoría", style = MaterialTheme.typography.titleSmall)
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Profiles.incomeGrid(profile).forEach { c ->
            SelectChip(
                if (c == Categories.OTROS_INGRESOS) "Otros" else c,
                selected = c == category,
                onClick = { category = c },
                look = Styles.category(c),
            )
        }
    }
    Text("¿Cada cuánto llega?", style = MaterialTheme.typography.titleSmall)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        SelectChip("Cuando llegue", selected = frequency == IncomeFrequency.VARIABLE, onClick = { frequency = IncomeFrequency.VARIABLE })
        SelectChip("Semanal", selected = frequency == IncomeFrequency.WEEKLY, onClick = { frequency = IncomeFrequency.WEEKLY })
        SelectChip("Quincenal", selected = frequency == IncomeFrequency.BIWEEKLY, onClick = { frequency = IncomeFrequency.BIWEEKLY })
        SelectChip("Mensual", selected = frequency == IncomeFrequency.MONTHLY, onClick = { frequency = IncomeFrequency.MONTHLY })
    }
    if (frequency == IncomeFrequency.WEEKLY) {
        Text("¿Qué día de la semana? (1 lunes … 7 domingo)", style = MaterialTheme.typography.titleSmall)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            (1..7).forEach { d -> SelectChip(d.toString(), selected = day == d, onClick = { day = d }) }
        }
    } else if (frequency == IncomeFrequency.MONTHLY || frequency == IncomeFrequency.BIWEEKLY) {
        Text("¿Qué día del mes?", style = MaterialTheme.typography.titleSmall)
        DayOfMonthPicker(day = day, onDay = { day = it })
    }
    PrimaryButton(
        text = "Guardar",
        enabled = name.isNotBlank(),
        onClick = {
            onSave(
                initial.copy(
                    name = name.trim(),
                    category = category,
                    frequency = frequency,
                    expectedDay = if (frequency == IncomeFrequency.VARIABLE) null else day,
                ),
            )
        },
    )
}
