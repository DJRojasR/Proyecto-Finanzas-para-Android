package pe.platadiaria.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import pe.platadiaria.data.AccountKind
import pe.platadiaria.ui.activeAccounts
import androidx.compose.material3.TextButton
import pe.platadiaria.data.Profile
import pe.platadiaria.data.ScheduleType
import pe.platadiaria.domain.Calculator
import pe.platadiaria.domain.Money
import pe.platadiaria.domain.Profiles
import pe.platadiaria.ui.DateButton
import pe.platadiaria.ui.FinanzasViewModel
import pe.platadiaria.ui.MoneyField
import pe.platadiaria.ui.PrimaryButton
import pe.platadiaria.ui.SelectChip
import pe.platadiaria.ui.largo
import pe.platadiaria.ui.theme.Borde
import pe.platadiaria.ui.theme.Morado
import pe.platadiaria.ui.theme.MoradoSuave
import pe.platadiaria.ui.theme.Tarjeta
import pe.platadiaria.ui.theme.Texto
import java.time.LocalDate

/** Hoja: ¿cuánto tienes ahora en cada billetera? (+ otros pagos pendientes) */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BalancesSheet(vm: FinanzasViewModel, onDismiss: () -> Unit, onManage: () -> Unit = {}) {
    val dash by vm.dashboard.collectAsState()
    val settings by vm.settings.collectAsState()
    val profile = settings.profile ?: Profile.ESTUDIANTE
    val accounts = activeAccounts()

    // En tarjetas se escribe lo que DEBES (positivo).
    val values = remember {
        mutableStateMapOf<String, String>().apply {
            if (settings.balancesSet) {
                accounts.forEach { a ->
                    val b = dash.balances[a.id] ?: 0L
                    put(a.id, Money.toInput(if (a.kind == AccountKind.CREDIT) (-b).coerceAtLeast(0) else b))
                }
            }
        }
    }
    var fixed by remember { mutableStateOf(if (settings.fixedPendingCents > 0) Money.toInput(settings.fixedPendingCents) else "") }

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
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("¿Cuánto tienes ahora?", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                TextButton(onClick = onManage) { Text("Agregar o quitar") }
            }
            Text("Pon lo que tienes de verdad. Deja en blanco lo que no uses.", style = MaterialTheme.typography.bodySmall)
            accounts.forEach { a ->
                MoneyField(
                    value = values[a.id] ?: "",
                    onValueChange = { values[a.id] = it },
                    label = if (a.kind == AccountKind.CREDIT) "${a.name} · ¿cuánto debes?" else a.name,
                )
            }
            Spacer(Modifier.height(4.dp))
            MoneyField(
                value = fixed,
                onValueChange = { fixed = it },
                label = Profiles.fixedLabel(profile),
                supportingText = "Los pagos de cada mes van en Metas → Pagos fijos.",
            )
            PrimaryButton(
                text = "Guardar",
                onClick = {
                    vm.setCurrentBalances(
                        accounts.associate { a ->
                            val v = Money.parseCents(values[a.id] ?: "") ?: 0L
                            a.id to if (a.kind == AccountKind.CREDIT) -v else v
                        },
                    )
                    vm.setFixedPending(Money.parseCents(fixed) ?: 0L)
                    onDismiss()
                },
            )
        }
    }
}

/** Hoja: ¿cuándo te llega tu plata? (se adapta al tipo de persona) */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScheduleSheet(vm: FinanzasViewModel, onDismiss: () -> Unit) {
    val settings by vm.settings.collectAsState()
    val profile = settings.profile ?: Profile.ESTUDIANTE
    var type by remember { mutableStateOf(settings.scheduleType) }
    var value by remember { mutableStateOf(settings.scheduleValue) }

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
            Text(Profiles.nextIncomeQuestion(profile), style = MaterialTheme.typography.titleLarge)
            ScheduleEditor(profile, type, value, onChange = { t, v -> type = t; value = v })
            PrimaryButton(
                text = "Guardar",
                onClick = { vm.setSchedule(type, value); onDismiss() },
            )
        }
    }
}

/** Editor del calendario de ingresos. Las opciones cambian según el perfil. */
@Composable
fun ScheduleEditor(profile: Profile, type: ScheduleType, value: Long, onChange: (ScheduleType, Long) -> Unit) {
    val today = LocalDate.now()
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(
            Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Profiles.scheduleOptions(profile).forEach { opt ->
                SelectChip(
                    label = Profiles.scheduleLabel(opt, profile),
                    selected = opt == type,
                    onClick = {
                        val default = when (opt) {
                            ScheduleType.WEEKLY -> 5L // viernes
                            ScheduleType.MONTHLY -> 30L
                            ScheduleType.DATE -> today.plusDays(7).toEpochDay()
                            else -> 0L
                        }
                        onChange(opt, if (opt == type) value else default)
                    },
                )
            }
        }

        when (type) {
            ScheduleType.WEEKLY -> {
                Text("¿Qué día?", style = MaterialTheme.typography.titleSmall)
                val days = listOf("L", "M", "M", "J", "V", "S", "D")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    days.forEachIndexed { i, d ->
                        val sel = value.toInt() == i + 1
                        Box(
                            Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(if (sel) Morado else Tarjeta)
                                .border(1.dp, if (sel) Morado else Borde, CircleShape)
                                .clickable { onChange(type, (i + 1).toLong()) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(d, color = if (sel) Color.White else Texto, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
            ScheduleType.MONTHLY -> {
                Text("¿Qué día del mes?", style = MaterialTheme.typography.titleSmall)
                val day = value.toInt().coerceIn(1, 31)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    StepperButton(Icons.Rounded.Remove) { onChange(type, (day - 1).coerceAtLeast(1).toLong()) }
                    Text(
                        "Día $day",
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.padding(horizontal = 20.dp),
                    )
                    StepperButton(Icons.Rounded.Add) { onChange(type, (day + 1).coerceAtMost(31).toLong()) }
                }
                if (day >= 29) Text("Si el mes es más corto, se usa el último día.", style = MaterialTheme.typography.bodySmall)
            }
            ScheduleType.DATE -> {
                DateButton(
                    date = if (value > 0) LocalDate.ofEpochDay(value) else null,
                    placeholder = "Elegir fecha",
                    allowClear = false,
                    onDateChange = { d -> if (d != null) onChange(type, d.toEpochDay()) },
                )
            }
            else -> Unit
        }

        val next = Calculator.nextIncome(type, value, today)
        Box(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(MoradoSuave)
                .padding(14.dp),
        ) {
            Text(
                when {
                    next == null -> "Sin fecha fija: repartiremos tu plata hasta fin de mes."
                    !next.isAfter(today) -> "Esa fecha ya pasó. Elige una nueva."
                    else -> "Tu próxima plata: ${next.largo()}"
                },
                color = Morado,
                style = MaterialTheme.typography.titleSmall,
            )
        }
    }
}

@Composable
private fun StepperButton(icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    Box(
        Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(MoradoSuave)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = Morado)
    }
}
