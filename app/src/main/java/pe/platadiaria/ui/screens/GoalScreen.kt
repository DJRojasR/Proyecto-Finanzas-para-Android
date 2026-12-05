package pe.platadiaria.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.North
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import pe.platadiaria.data.AccountIds
import pe.platadiaria.data.Movement
import pe.platadiaria.domain.Calculator
import pe.platadiaria.domain.GoalProgress
import pe.platadiaria.domain.Money
import pe.platadiaria.ui.AccountSelector
import pe.platadiaria.ui.AmountText
import pe.platadiaria.ui.AnimatedAmountText
import pe.platadiaria.ui.ConfettiBurst
import pe.platadiaria.ui.entrance
import pe.platadiaria.ui.rememberEntranceState
import pe.platadiaria.ui.AppCard
import pe.platadiaria.ui.activeAccounts
import pe.platadiaria.ui.Badge
import pe.platadiaria.ui.CircleIconButton
import pe.platadiaria.ui.DateButton
import pe.platadiaria.ui.FinanzasViewModel
import pe.platadiaria.ui.GoalStairsAvatar
import pe.platadiaria.ui.IconTile
import pe.platadiaria.ui.MoneyField
import pe.platadiaria.ui.Nav
import pe.platadiaria.ui.PillTabs
import pe.platadiaria.ui.PrimaryButton
import pe.platadiaria.ui.ProgressBar
import pe.platadiaria.ui.QuickAddRequest
import pe.platadiaria.ui.SectionTitle
import pe.platadiaria.ui.SelectChip
import pe.platadiaria.ui.Styles
import pe.platadiaria.ui.fieldColors
import pe.platadiaria.ui.largo
import pe.platadiaria.ui.soles
import pe.platadiaria.ui.theme.Morado
import pe.platadiaria.ui.theme.MoradoSuave
import pe.platadiaria.ui.theme.NocheClaro
import pe.platadiaria.ui.theme.NocheDegradado
import pe.platadiaria.ui.theme.Rojo
import pe.platadiaria.ui.theme.Tarjeta
import pe.platadiaria.ui.theme.Texto
import pe.platadiaria.ui.theme.TextoSuave
import java.time.LocalDate

/** Metas de ahorro (tipo "pockets" del ejemplo) + cuaderno de deudas. */
@Composable
fun GoalsScreen(vm: FinanzasViewModel, nav: Nav, initialTab: Int = 0) {
    val goals by vm.goals.collectAsState()
    val settings by vm.settings.collectAsState()
    var tab by rememberSaveable(initialTab) { mutableIntStateOf(initialTab) }
    var selectedId by rememberSaveable { mutableStateOf<Long?>(null) }
    var creating by remember { mutableStateOf(false) }

    val selected = goals.firstOrNull { it.goal.id == selectedId }
    if (selected != null) {
        BackHandler { selectedId = null }
        GoalDetail(vm, selected, nav, onBack = { selectedId = null })
        return
    }

    val enter = rememberEntranceState()

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Text(
                when (tab) { 0 -> "Mis metas"; 1 -> "Pagos fijos"; 2 -> "Deudas"; else -> "Sobres" },
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.statusBarsPadding().padding(top = 16.dp),
            )
        }
        item { PillTabs(listOf("Metas", "Pagos fijos", "Deudas", "Sobres"), tab, { tab = it }, Modifier.fillMaxWidth()) }

        if (tab == 1) {
            item { RecurringContent(vm, nav) }
        } else if (tab == 2) {
            item { DebtsContent(vm) }
        } else if (tab == 3) {
            item { EnvelopesContent(vm, nav) }
        } else {
            item { Box(Modifier.entrance(enter, 0)) { SavingsSummary(goals) } }
            val hasEmergency = goals.any { it.goal.iconKey == "emergencia" }
            if (!hasEmergency && !settings.emergencyDismissed) {
                item {
                    Box(Modifier.entrance(enter, 1)) {
                        EmergencyCard(
                            target3 = vm.emergencyTarget(3),
                            target6 = vm.emergencyTarget(6),
                            onCreate = { target ->
                                vm.createEmergencyFund(target)
                                nav.toast("Fondo de emergencia creado 🛡")
                            },
                            onDismiss = vm::dismissEmergency,
                        )
                    }
                }
            }
            item { SectionTitle("Mis bolsillos", action = "+ Nueva", onAction = { creating = true }) }
            val cells: List<GoalProgress?> = goals + listOf(null)
            cells.chunked(2).forEachIndexed { rowIndex, row ->
                item {
                    Row(Modifier.entrance(enter, rowIndex + 1), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        row.forEach { p ->
                            if (p == null) {
                                CreateCard(Modifier.weight(1f), onClick = { creating = true })
                            } else {
                                PocketCard(p, Modifier.weight(1f), onClick = { selectedId = p.goal.id })
                            }
                        }
                        if (row.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }

    if (creating) {
        CreateGoalSheet(
            onDismiss = { creating = false },
            onCreate = { name, icon, target, deadline ->
                vm.createGoal(name, icon, target, deadline)
                creating = false
                nav.toast("Meta \"$name\" creada. ¡A ahorrar!")
            },
        )
    }
}

@Composable
private fun SavingsSummary(goals: List<GoalProgress>) {
    val saved = goals.sumOf { it.savedCents }
    val target = goals.sumOf { it.goal.targetCents }
    val fraction = if (target <= 0) 0f else (saved.toFloat() / target).coerceIn(0f, 1f)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(NocheDegradado)
            .padding(20.dp),
    ) {
        Text("Ahorro total", color = Color.White.copy(alpha = 0.7f), style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(6.dp))
        AnimatedAmountText(saved, color = Color.White)
        Spacer(Modifier.height(14.dp))
        Box(contentAlignment = Alignment.Center) {
            ProgressBar(fraction, height = 26.dp, track = NocheClaro)
            Text("${(fraction * 100).toInt()}%", color = Color.White, style = MaterialTheme.typography.labelMedium)
        }
        Spacer(Modifier.height(10.dp))
        Text(
            if (goals.isEmpty()) "Crea tu primera meta: laptop, viaje, celular…" else "Entre todas tus metas: ${soles(target)}",
            color = Color.White.copy(alpha = 0.7f),
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

@Composable
private fun PocketCard(p: GoalProgress, modifier: Modifier, onClick: () -> Unit) {
    AppCard(modifier, onClick = onClick, padding = 14.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconTile(Styles.goal(p.goal.iconKey), size = 44.dp, solid = true)
            Spacer(Modifier.weight(1f))
            Badge("${p.percent}%", color = Morado, background = MoradoSuave)
        }
        Spacer(Modifier.height(12.dp))
        Text(p.goal.name, style = MaterialTheme.typography.bodyMedium, color = TextoSuave, maxLines = 1, overflow = TextOverflow.Ellipsis)
        AmountText(p.savedCents, style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(8.dp))
        Row {
            Text("Inicio", style = MaterialTheme.typography.labelSmall, color = TextoSuave, modifier = Modifier.weight(1f))
            Text(soles(p.goal.targetCents), style = MaterialTheme.typography.labelSmall, color = TextoSuave)
        }
        Spacer(Modifier.height(4.dp))
        GoalStairsAvatar(p.fraction, modifier = Modifier.height(72.dp), steps = 5)
    }
}

@Composable
private fun CreateCard(modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier
            .height(196.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(Tarjeta.copy(alpha = 0.6f))
            .drawBehind {
                drawRoundRect(
                    color = Morado,
                    style = Stroke(width = 2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f))),
                    cornerRadius = CornerRadius(24.dp.toPx()),
                )
            }
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(Modifier.size(40.dp).clip(CircleShape).background(MoradoSuave), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.Add, contentDescription = null, tint = Morado)
        }
        Spacer(Modifier.height(10.dp))
        Text("Crear meta", style = MaterialTheme.typography.titleSmall)
    }
}

// ---------------- Detalle ----------------

@Composable
private fun GoalDetail(vm: FinanzasViewModel, p: GoalProgress, nav: Nav, onBack: () -> Unit) {
    val movements by vm.movements.collectAsState()
    val history: List<Movement> = movements.filter { it.goalId == p.goal.id }
    var action by remember { mutableStateOf<String?>(null) } // "aportar" | "retirar"
    var askDelete by remember { mutableStateOf(false) }
    val look = Styles.goal(p.goal.iconKey)
    val weekly = Calculator.weeklyNeeded(p, LocalDate.now())

    // Confeti cuando la meta llega al 100 %
    var confetti by remember { mutableIntStateOf(0) }
    var lastPercent by remember { mutableIntStateOf(p.percent) }
    LaunchedEffect(p.percent) {
        if (lastPercent < 100 && p.percent >= 100) confetti++
        lastPercent = p.percent
    }

    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 120.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircleIconButton(Icons.Rounded.ArrowBack, "Volver", onClick = onBack)
                Spacer(Modifier.width(14.dp))
                Text("Detalle de meta", style = MaterialTheme.typography.titleLarge)
            }
            Spacer(Modifier.height(24.dp))
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                IconTile(look, size = 64.dp, solid = true)
                Spacer(Modifier.height(10.dp))
                Text(p.goal.name, style = MaterialTheme.typography.titleMedium, color = TextoSuave)
                p.goal.deadlineEpochDay?.let {
                    Text("Para el ${LocalDate.ofEpochDay(it).largo().lowercase()}", style = MaterialTheme.typography.bodySmall)
                }
                Spacer(Modifier.height(8.dp))
                AnimatedAmountText(p.savedCents, style = MaterialTheme.typography.displaySmall.copy(fontSize = MaterialTheme.typography.displaySmall.fontSize * 1.2f))
            }
            Spacer(Modifier.height(20.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text("Meta: ${soles(p.goal.targetCents)}", style = MaterialTheme.typography.titleSmall, color = TextoSuave, modifier = Modifier.weight(1f))
                Text("${p.percent}%", style = MaterialTheme.typography.titleLarge, color = Morado)
            }
            Spacer(Modifier.height(8.dp))
            GoalStairsAvatar(p.fraction, modifier = Modifier.height(150.dp), steps = 6)
            Spacer(Modifier.height(10.dp))
            Text(
                when {
                    p.missingCents == 0L -> "¡Lo lograste! 🎉"
                    weekly != null -> "Te falta ${soles(p.missingCents)}. Guarda ${soles(weekly)} por semana para llegar a tiempo."
                    else -> "Te falta ${soles(p.missingCents)}."
                },
                style = MaterialTheme.typography.bodyMedium,
            )

            Spacer(Modifier.height(24.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                RoundAction(Icons.Rounded.Add, "Aportar") { action = "aportar" }
                RoundAction(Icons.Rounded.North, "Retirar") { action = "retirar" }
                RoundAction(Icons.Rounded.Delete, "Eliminar", tint = Rojo) { askDelete = true }
            }

            Spacer(Modifier.height(24.dp))
            Text("Historial", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(10.dp))
            if (history.isEmpty()) {
                Text("Aún no hay aportes. Empieza con lo que puedas, aunque sea S/ 5.", style = MaterialTheme.typography.bodySmall)
            } else {
                AppCard(Modifier.fillMaxWidth(), padding = 8.dp) {
                    history.forEach { m ->
                        MovementRow(m, onClick = { nav.quickAdd(QuickAddRequest(m.type, m.category, editing = m)) })
                    }
                }
            }
        }
        ConfettiBurst(confetti, Modifier.fillMaxSize())
    }

    action?.let { a ->
        GoalAmountDialog(
            title = if (a == "aportar") "Guardar en ${p.goal.name}" else "Sacar de ${p.goal.name}",
            accountQuestion = if (a == "aportar") "¿De dónde sale?" else "¿A dónde va?",
            maxCents = if (a == "retirar") p.savedCents else null,
            onDismiss = { action = null },
            onConfirm = { cents, account ->
                if (a == "aportar") {
                    vm.contributeToGoal(p.goal, cents, account)
                    val reached = p.savedCents + cents >= p.goal.targetCents
                    nav.toast(if (reached) "¡Completaste ${p.goal.name}! 🎉" else "Guardaste ${soles(cents)} en ${p.goal.name}")
                } else {
                    vm.withdrawFromGoal(p.goal, cents, account)
                    nav.toast("Sacaste ${soles(cents)} de ${p.goal.name}")
                }
                action = null
            },
        )
    }

    if (askDelete) {
        AlertDialog(
            onDismissRequest = { askDelete = false },
            containerColor = Color.White,
            title = { Text("¿Eliminar ${p.goal.name}?") },
            text = {
                Text(
                    if (p.savedCents > 0) "Los ${soles(p.savedCents)} guardados vuelven a tu Efectivo."
                    else "La meta se borrará.",
                )
            },
            confirmButton = {
                TextButton(onClick = { askDelete = false; vm.deleteGoal(p); onBack() }) { Text("Eliminar", color = Rojo) }
            },
            dismissButton = { TextButton(onClick = { askDelete = false }) { Text("Cancelar") } },
        )
    }
}

@Composable
private fun RoundAction(icon: ImageVector, label: String, tint: Color = Texto, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        CircleIconButton(icon, label, onClick = onClick, tint = tint, modifier = Modifier.size(60.dp))
        Spacer(Modifier.height(8.dp))
        Text(label, style = MaterialTheme.typography.labelLarge, color = TextoSuave)
    }
}

@Composable
private fun GoalAmountDialog(
    title: String,
    accountQuestion: String,
    maxCents: Long?,
    onDismiss: () -> Unit,
    onConfirm: (Long, String) -> Unit,
) {
    var amount by remember { mutableStateOf("") }
    val firstAccount = activeAccounts().firstOrNull()?.id ?: AccountIds.EFECTIVO
    var account by remember { mutableStateOf(firstAccount) }
    val cents = Money.parseCents(amount) ?: 0L
    val tooMuch = maxCents != null && cents > maxCents
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                MoneyField(
                    value = amount,
                    onValueChange = { amount = it },
                    label = "Monto",
                    supportingText = if (tooMuch) "Solo tienes ${soles(maxCents ?: 0)} en esta meta." else null,
                )
                Text(accountQuestion, style = MaterialTheme.typography.titleSmall)
                AccountSelector(selected = account, onSelect = { account = it })
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(cents, account) }, enabled = cents > 0 && !tooMuch) { Text("Listo") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}

// ---------------- Crear meta ----------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CreateGoalSheet(onDismiss: () -> Unit, onCreate: (String, String, Long, Long?) -> Unit) {
    var icon by remember { mutableStateOf("laptop") }
    var name by remember { mutableStateOf("") }
    var target by remember { mutableStateOf("") }
    var deadline by remember { mutableStateOf<LocalDate?>(null) }
    val look = Styles.goal(icon)
    val iconName = Styles.goalIcons.firstOrNull { it.first == icon }?.second ?: ""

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
            Text("Nueva meta", style = MaterialTheme.typography.titleLarge)

            // Vista previa
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(MoradoSuave)
                    .padding(vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                IconTile(look, size = 56.dp, solid = true)
                Spacer(Modifier.height(8.dp))
                Text(name.ifBlank { iconName }, style = MaterialTheme.typography.titleMedium, color = TextoSuave)
                if (target.isNotBlank()) Text("Meta: ${soles(Money.parseCents(target) ?: 0L)}", style = MaterialTheme.typography.bodySmall)
            }

            Text("¿Para qué es?", style = MaterialTheme.typography.titleSmall)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Styles.goalIcons.chunked(3).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { (key, label) ->
                            SelectChip(label, selected = key == icon, onClick = { icon = key }, look = Styles.goal(key))
                        }
                    }
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Nombre") },
                placeholder = { Text("Ej: Laptop para la U") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = fieldColors(),
                modifier = Modifier.fillMaxWidth(),
            )
            MoneyField(value = target, onValueChange = { target = it }, label = "¿Cuánto necesitas?")
            Text("Fecha límite (opcional)", style = MaterialTheme.typography.titleSmall)
            DateButton(date = deadline, placeholder = "Sin fecha", onDateChange = { deadline = it })

            val cents = Money.parseCents(target) ?: 0L
            PrimaryButton(
                text = "Crear meta",
                enabled = cents > 0,
                onClick = { onCreate(name.ifBlank { iconName }, icon, cents, deadline?.toEpochDay()) },
            )
            Text(
                "Lo que guardes en una meta sale de tu saldo disponible, así no lo gastas sin darte cuenta.",
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/** Propuesta opcional: crear un fondo de emergencia de 3 o 6 meses de gastos. */
@Composable
private fun EmergencyCard(target3: Long, target6: Long, onCreate: (Long) -> Unit, onDismiss: () -> Unit) {
    var months by remember { mutableIntStateOf(3) }
    val target = if (months == 3) target3 else target6
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(Color(0xFFFDECEC))
            .padding(18.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconTile(Styles.goal("emergencia"), size = 46.dp, solid = true)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("Fondo de emergencia", style = MaterialTheme.typography.titleMedium)
                Text("Opcional · plata guardada para imprevistos (salud, celular roto, quedarte sin trabajo).", style = MaterialTheme.typography.bodySmall)
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SelectChip("3 meses", selected = months == 3, onClick = { months = 3 })
            SelectChip("6 meses", selected = months == 6, onClick = { months = 6 })
        }
        Spacer(Modifier.height(8.dp))
        Text(
            if (target > 0) "Meta recomendada: ${soles(target)} ($months meses de tus gastos)" else "Registra algunos gastos y te recomendamos un monto.",
            style = MaterialTheme.typography.bodyMedium,
        )
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            PrimaryButton("Crear fondo", enabled = target > 0, onClick = { onCreate(target) }, modifier = Modifier.weight(1f))
            Spacer(Modifier.width(8.dp))
            TextButton(onClick = onDismiss) { Text("Ahora no", color = TextoSuave) }
        }
    }
}
