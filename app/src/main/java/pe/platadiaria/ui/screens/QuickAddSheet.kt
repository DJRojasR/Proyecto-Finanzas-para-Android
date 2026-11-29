package pe.platadiaria.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pe.platadiaria.data.AccountIds
import pe.platadiaria.data.MovementType
import pe.platadiaria.data.Profile
import pe.platadiaria.domain.Categories
import pe.platadiaria.domain.Money
import pe.platadiaria.domain.Profiles
import pe.platadiaria.ui.AccountSelector
import pe.platadiaria.ui.FinanzasViewModel
import pe.platadiaria.ui.Keypad
import pe.platadiaria.ui.PillTabs
import pe.platadiaria.ui.PrimaryButton
import pe.platadiaria.ui.QuickAddRequest
import pe.platadiaria.ui.SelectChip
import pe.platadiaria.ui.Styles
import pe.platadiaria.ui.applyKey
import pe.platadiaria.ui.fieldColors
import pe.platadiaria.ui.theme.Rojo
import pe.platadiaria.ui.theme.Texto
import pe.platadiaria.ui.theme.TextoSuave
import pe.platadiaria.ui.theme.Verde

/** Hoja para registrar (o editar) un gasto/ingreso con teclado numérico grande. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickAddSheet(vm: FinanzasViewModel, request: QuickAddRequest, onDismiss: () -> Unit) {
    val settings by vm.settings.collectAsState()
    val profile = settings.profile ?: Profile.ESTUDIANTE
    val editing = request.editing
    val isGoalMovement = editing != null && (editing.type == MovementType.AHORRO || editing.type == MovementType.RETIRO)

    var type by remember { mutableStateOf(editing?.type ?: request.type) }
    var amount by remember { mutableStateOf(editing?.let { Money.toInput(it.amountCents) } ?: "") }
    var category by remember {
        mutableStateOf(
            editing?.category ?: request.category
                ?: (if (request.type == MovementType.INGRESO) Profiles.incomeGrid(profile) else Profiles.expenseGrid(profile)).first(),
        )
    }
    var account by remember { mutableStateOf(editing?.accountId ?: AccountIds.EFECTIVO) }
    var note by remember { mutableStateOf(editing?.let { e -> e.description.takeIf { it != e.category } } ?: "") }
    var askDelete by remember { mutableStateOf(false) }

    val categories: List<String> = run {
        val base = when (type) {
            MovementType.INGRESO -> Profiles.incomeGrid(profile)
            MovementType.GASTO -> Profiles.expenseGrid(profile)
            else -> listOf(category)
        }
        if (category in base) base else listOf(category) + base
    }

    val cents = Money.parseCents(amount) ?: 0L
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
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
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    when {
                        editing != null -> "Editar movimiento"
                        type == MovementType.INGRESO -> "Nuevo ingreso"
                        else -> "Nuevo gasto"
                    },
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f),
                )
                if (editing != null) {
                    IconButton(onClick = { askDelete = true }) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Eliminar", tint = Rojo)
                    }
                }
            }

            if (!isGoalMovement) {
                PillTabs(
                    options = listOf("Gasto", "Ingreso"),
                    selected = if (type == MovementType.INGRESO) 1 else 0,
                    onSelect = { i ->
                        val newType = if (i == 1) MovementType.INGRESO else MovementType.GASTO
                        if (newType != type) {
                            type = newType
                            category = (if (newType == MovementType.INGRESO) Profiles.incomeGrid(profile) else Profiles.expenseGrid(profile)).first()
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Text(
                (if (type == MovementType.INGRESO) "+ " else "") + "S/ " + amount.ifEmpty { "0" },
                fontSize = 44.sp,
                fontWeight = FontWeight.Bold,
                color = when {
                    amount.isEmpty() -> TextoSuave
                    type == MovementType.INGRESO -> Verde
                    else -> Texto
                },
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )

            Text("Categoría", style = MaterialTheme.typography.titleSmall)
            Row(
                Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                categories.forEach { c ->
                    SelectChip(
                        label = when (c) {
                            Categories.OTROS_GASTOS, Categories.OTROS_INGRESOS -> "Otros"
                            else -> c
                        },
                        selected = c == category,
                        onClick = { category = c },
                        look = Styles.category(c),
                    )
                }
            }

            Text(if (type == MovementType.INGRESO) "¿A dónde entró?" else "¿Con qué pagaste?", style = MaterialTheme.typography.titleSmall)
            AccountSelector(selected = account, onSelect = { account = it })

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                placeholder = { Text("Descripción (opcional)", color = TextoSuave) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = fieldColors(),
                modifier = Modifier.fillMaxWidth(),
            )

            Keypad(onKey = { amount = applyKey(amount, it) })

            PrimaryButton(
                text = when {
                    editing != null -> "Guardar cambios"
                    type == MovementType.INGRESO -> "Guardar ingreso"
                    else -> "Guardar gasto"
                },
                enabled = cents > 0,
                onClick = {
                    if (editing != null) {
                        vm.updateMovement(
                            editing.copy(
                                type = type,
                                amountCents = cents,
                                category = category,
                                description = note.trim().ifBlank { category },
                                accountId = account,
                            ),
                        )
                    } else {
                        vm.addMovement(type, cents, category, note, account)
                    }
                    onDismiss()
                },
            )
            Spacer(Modifier.height(4.dp))
        }
    }

    if (askDelete && editing != null) {
        AlertDialog(
            onDismissRequest = { askDelete = false },
            containerColor = Color.White,
            title = { Text("¿Eliminar movimiento?") },
            text = { Text("${editing.description} · ${Money.short(editing.amountCents)}. No se puede deshacer.") },
            confirmButton = {
                TextButton(onClick = { askDelete = false; vm.deleteMovement(editing); onDismiss() }) {
                    Text("Eliminar", color = Rojo)
                }
            },
            dismissButton = { TextButton(onClick = { askDelete = false }) { Text("Cancelar") } },
        )
    }
}
