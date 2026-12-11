package pe.platadiaria.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.rememberDatePickerState
import pe.platadiaria.ui.Look
import pe.platadiaria.ui.SelectChip
import pe.platadiaria.ui.corto
import pe.platadiaria.ui.theme.Azul
import pe.platadiaria.ui.theme.AzulSuave
import pe.platadiaria.ui.theme.Morado
import pe.platadiaria.ui.theme.MoradoSuave
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.NorthEast
import androidx.compose.material.icons.rounded.SouthWest
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pe.platadiaria.data.AccountKind
import pe.platadiaria.data.IncomeSource
import pe.platadiaria.data.Movement
import pe.platadiaria.data.MovementType
import pe.platadiaria.data.Profile
import pe.platadiaria.domain.Calculator
import pe.platadiaria.domain.Categories
import pe.platadiaria.domain.Money
import pe.platadiaria.domain.Profiles
import pe.platadiaria.ui.AccountSelector
import pe.platadiaria.ui.FinanzasViewModel
import pe.platadiaria.ui.IconTile
import pe.platadiaria.ui.Keypad
import pe.platadiaria.ui.PrimaryButton
import pe.platadiaria.ui.QuickAddRequest
import pe.platadiaria.ui.Styles
import pe.platadiaria.ui.applyKey
import pe.platadiaria.ui.entrance
import pe.platadiaria.ui.fieldColors
import pe.platadiaria.ui.pressScale
import pe.platadiaria.ui.rememberEntranceState
import pe.platadiaria.ui.theme.Rojo
import pe.platadiaria.ui.theme.RojoSuave
import pe.platadiaria.ui.theme.Texto
import pe.platadiaria.ui.theme.TextoSuave
import pe.platadiaria.ui.theme.Verde
import pe.platadiaria.ui.theme.VerdeSuave

/**
 * Registro por pasos, con gastos e ingresos separados:
 *
 *   TIPO       → ¿Gasto o ingreso?          (solo si se abrió con el botón +)
 *   CATEGORÍA  → solo categorías de ese tipo (se salta si ya viene elegida, p. ej. "Transporte")
 *   MONTO      → teclado, billetera, fecha y nota (la categoría elegida arriba, sin otras opciones)
 *   MOVER      → de una billetera a otra (no es gasto ni ingreso)
 *
 * Cada paso entra deslizándose; al volver, se desliza al revés.
 */
private enum class Step { TYPE, CATEGORY, AMOUNT, TRANSFER }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickAddSheet(
    vm: FinanzasViewModel,
    request: QuickAddRequest,
    onDismiss: () -> Unit,
    onSaved: (String) -> Unit = {},
    /** Abre "¿Puedo comprarlo?" (simula un gasto sin guardarlo). null = no se muestra la opción. */
    onSimulate: (() -> Unit)? = null,
) {
    val settings by vm.settings.collectAsState()
    val incomeSources by vm.incomeSources.collectAsState()
    val profile = settings.profile ?: Profile.ESTUDIANTE
    val editing = request.editing
    val isGoalMovement = editing != null && (editing.type == MovementType.AHORRO || editing.type == MovementType.RETIRO)

    var type by remember { mutableStateOf(editing?.type ?: request.type) }
    var category by remember { mutableStateOf(editing?.category ?: request.category) }
    val isTransfer = (editing?.type ?: request.type) == MovementType.TRANSFERENCIA
    var step by remember {
        mutableStateOf(
            when {
                isTransfer -> Step.TRANSFER
                editing != null || request.category != null -> Step.AMOUNT
                else -> Step.TYPE
            },
        )
    }
    // Si se abrió desde el botón +, se puede volver a los pasos anteriores.
    val startedAtType = editing == null && request.category == null && request.type != MovementType.TRANSFERENCIA

    val zone = ZoneId.systemDefault()
    val today = LocalDate.now()
    var date by remember {
        mutableStateOf(editing?.let { Instant.ofEpochMilli(it.timestamp).atZone(zone).toLocalDate() } ?: today)
    }
    var toAccount by remember {
        mutableStateOf(request.toAccountId ?: editing?.toAccountId ?: vm.defaultAccountId(AccountKind.CASH))
    }

    /** Hora a guardar: ahora si es hoy; si es otro día, ese día a la hora actual. Al editar sin cambiar la fecha, se conserva. */
    fun timestampFor(): Long {
        if (editing != null && Instant.ofEpochMilli(editing.timestamp).atZone(zone).toLocalDate() == date) return editing.timestamp
        return if (date == today) System.currentTimeMillis()
        else date.atTime(LocalTime.now()).atZone(zone).toInstant().toEpochMilli()
    }

    var amount by remember {
        mutableStateOf(editing?.let { Money.toInput(it.amountCents) } ?: request.presetCents?.let { Money.toInput(it) } ?: "")
    }
    var account by remember {
        mutableStateOf(editing?.accountId ?: vm.defaultAccountId(if (isTransfer) AccountKind.BANK else AccountKind.CASH))
    }
    var note by remember { mutableStateOf(editing?.let { e -> e.description.takeIf { it != e.category } } ?: "") }
    var sourceId by remember { mutableStateOf(editing?.incomeSourceId) }
    var occasional by remember { mutableStateOf(editing?.let { !it.settled } ?: false) }
    var askDelete by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color.White,
    ) {
        AnimatedContent(
            targetState = step,
            transitionSpec = {
                val forward = targetState.ordinal > initialState.ordinal
                val enter = slideInHorizontally(tween(320)) { w -> if (forward) w / 2 else -w / 2 } + fadeIn(tween(260))
                val exit = slideOutHorizontally(tween(260)) { w -> if (forward) -w / 3 else w / 3 } + fadeOut(tween(180))
                (enter togetherWith exit).using(SizeTransform(clip = false))
            },
            label = "quickAddSteps",
        ) { current ->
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
                when (current) {
                    Step.TYPE -> TypeStep(
                        onPick = { t ->
                            type = t
                            category = null
                            step = Step.CATEGORY
                        },
                        onTransfer = {
                            type = MovementType.TRANSFERENCIA
                            account = vm.defaultAccountId(AccountKind.BANK)
                            toAccount = vm.defaultAccountId(AccountKind.CASH)
                            step = Step.TRANSFER
                        },
                        onSimulate = onSimulate,
                    )

                    Step.TRANSFER -> TransferStep(
                        from = account,
                        to = toAccount,
                        onFrom = { account = it },
                        onTo = { toAccount = it },
                        onSwap = { val f = account; account = toAccount; toAccount = f },
                        amount = amount,
                        onAmount = { amount = it },
                        date = date,
                        onDate = { date = it },
                        canGoBack = startedAtType,
                        onBack = { step = Step.TYPE },
                        editing = editing,
                        onDelete = { askDelete = true },
                        onSave = {
                            val cents = Money.parseCents(amount) ?: 0L
                            val label = "${vm.accountName(account)} → ${vm.accountName(toAccount)}"
                            if (editing != null) {
                                vm.updateMovement(
                                    editing.copy(
                                        amountCents = cents,
                                        accountId = account,
                                        toAccountId = toAccount,
                                        description = label,
                                        timestamp = timestampFor(),
                                    ),
                                )
                                onSaved("Cambios guardados")
                            } else {
                                vm.addTransfer(cents, account, toAccount, label, timestampFor())
                                onSaved("Moviste ${Money.short(cents)} de ${vm.accountName(account)} a ${vm.accountName(toAccount)}")
                            }
                            onDismiss()
                        },
                    )

                    Step.CATEGORY -> CategoryStep(
                        type = type,
                        profile = profile,
                        expenseOrder = settings.expenseOrder,
                        incomeOrder = settings.incomeOrder,
                        selected = category,
                        canGoBack = startedAtType,
                        onBack = { step = Step.TYPE },
                        onPick = { c ->
                            category = c
                            step = Step.AMOUNT
                        },
                    )

                    Step.AMOUNT -> AmountStep(
                        type = type,
                        category = category ?: Categories.defaultFor(type),
                        editing = editing,
                        canChangeCategory = !isGoalMovement && (startedAtType || editing != null),
                        onChangeCategory = { step = Step.CATEGORY },
                        amount = amount,
                        onAmount = { amount = it },
                        account = account,
                        onAccount = { account = it },
                        note = note,
                        onNote = { note = it },
                        date = date,
                        onDate = { date = it },
                        incomeSources = incomeSources,
                        sourceId = sourceId,
                        onSource = { sourceId = it },
                        occasional = occasional,
                        onOccasional = { occasional = it },
                        onDelete = { askDelete = true },
                        onSave = {
                            val cents = Money.parseCents(amount) ?: 0L
                            val cat = category ?: Categories.defaultFor(type)
                            val isIncomeNow = type == MovementType.INGRESO
                            if (editing != null) {
                                vm.updateMovement(
                                    editing.copy(
                                        type = type,
                                        amountCents = cents,
                                        category = cat,
                                        description = note.trim().ifBlank { cat },
                                        accountId = account,
                                        timestamp = timestampFor(),
                                        incomeSourceId = if (isIncomeNow) sourceId else null,
                                        settled = !(isIncomeNow && occasional),
                                    ),
                                )
                                onSaved("Cambios guardados")
                            } else {
                                val remaining = vm.dashboard.value.remainingTodayCents
                                // ¿Este gasto cruza el 80 % o el 100 % del presupuesto de su categoría?
                                val spentBefore = Calculator.month(vm.movements.value, date)
                                    .expenseByCategory.firstOrNull { it.category == cat }?.cents ?: 0L
                                val alert = if (type == MovementType.GASTO) {
                                    Calculator.budgetAlert(vm.settings.value.budgets, cat, spentBefore, cents)
                                } else null
                                vm.addMovement(
                                    type, cents, cat, note, account, timestampFor(),
                                    incomeSourceId = if (isIncomeNow) sourceId else null,
                                    settled = !(isIncomeNow && occasional),
                                )
                                onSaved(
                                    when {
                                        alert != null -> alert
                                        date != today -> "${if (type == MovementType.INGRESO) "Ingreso" else "Gasto"} guardado en ${date.corto().lowercase()}"
                                        isIncomeNow && occasional -> "Ingreso guardado como ocasional · +${Money.short(cents)} 🎉"
                                        type == MovementType.INGRESO -> "Ingreso guardado · +${Money.short(cents)} 🎉"
                                        remaining - cents >= 0 -> "Gasto guardado · te quedan ${Money.short(remaining - cents)} hoy"
                                        else -> "Gasto guardado · hoy te pasaste ${Money.short(cents - remaining)}"
                                    },
                                )
                            }
                            onDismiss()
                        },
                    )
                }
            }
        }
    }

    if (askDelete && editing != null) {
        AlertDialog(
            onDismissRequest = { askDelete = false },
            containerColor = Color.White,
            title = { Text("¿Eliminar movimiento?") },
            text = { Text("${editing.description} · ${Money.short(editing.amountCents)}. No se puede deshacer.") },
            confirmButton = {
                TextButton(onClick = {
                    askDelete = false
                    vm.deleteMovement(editing)
                    onSaved("Movimiento eliminado")
                    onDismiss()
                }) { Text("Eliminar", color = Rojo) }
            },
            dismissButton = { TextButton(onClick = { askDelete = false }) { Text("Cancelar") } },
        )
    }
}

// ---------------- Paso 1: ¿gasto o ingreso? ----------------

@Composable
private fun TypeStep(onPick: (MovementType) -> Unit, onTransfer: () -> Unit, onSimulate: (() -> Unit)?) {
    val enter = rememberEntranceState()
    Text("¿Qué quieres registrar?", style = MaterialTheme.typography.titleLarge, modifier = Modifier.entrance(enter, 0))
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        TypeCard(
            title = "Gasto",
            subtitle = "Plata que sale",
            icon = Icons.Rounded.NorthEast,
            color = Rojo,
            background = RojoSuave,
            modifier = Modifier.weight(1f).entrance(enter, 1),
            onClick = { onPick(MovementType.GASTO) },
        )
        TypeCard(
            title = "Ingreso",
            subtitle = "Plata que entra",
            icon = Icons.Rounded.SouthWest,
            color = Verde,
            background = VerdeSuave,
            modifier = Modifier.weight(1f).entrance(enter, 2),
            onClick = { onPick(MovementType.INGRESO) },
        )
    }
    // Mover entre billeteras (cajero, pasar a Yape…): no es gasto ni ingreso
    val interaction = remember { MutableInteractionSource() }
    Row(
        Modifier
            .entrance(enter, 3)
            .pressScale(interaction, pressedScale = 0.96f)
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(AzulSuave)
            .clickable(interactionSource = interaction, indication = LocalIndication.current, onClick = onTransfer)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(42.dp).clip(CircleShape).background(Azul), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.SwapVert, contentDescription = null, tint = Color.White)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text("Mover plata", style = MaterialTheme.typography.titleMedium, color = Azul)
            Text("Entre tus billeteras: cajero, pasar a Yape…", style = MaterialTheme.typography.bodySmall)
        }
    }
    // Antes de gastar: simular sin guardar nada
    if (onSimulate != null) {
        val simInteraction = remember { MutableInteractionSource() }
        Row(
            Modifier
                .entrance(enter, 4)
                .pressScale(simInteraction, pressedScale = 0.96f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .border(1.dp, MoradoSuave, RoundedCornerShape(22.dp))
                .clickable(interactionSource = simInteraction, indication = LocalIndication.current, onClick = onSimulate)
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(42.dp).clip(CircleShape).background(MoradoSuave), contentAlignment = Alignment.Center) {
                Text("🛍️", fontSize = 18.sp)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("¿Puedo comprarlo?", style = MaterialTheme.typography.titleMedium, color = Morado)
                Text("Simula un gasto antes de hacerlo. No se guarda.", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
    Spacer(Modifier.height(8.dp))
}

@Composable
private fun TypeCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    color: Color,
    background: Color,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    Column(
        modifier
            .pressScale(interaction, pressedScale = 0.94f)
            .height(150.dp)
            .clip(RoundedCornerShape(26.dp))
            .background(background)
            .clickable(interactionSource = interaction, indication = LocalIndication.current, onClick = onClick)
            .padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Box(Modifier.size(48.dp).clip(CircleShape).background(color), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = Color.White)
        }
        Column {
            Text(title, style = MaterialTheme.typography.titleLarge, color = color)
            Text(subtitle, style = MaterialTheme.typography.bodySmall)
        }
    }
}

// ---------------- Paso 2: categoría (solo del tipo elegido) ----------------

@Composable
private fun CategoryStep(
    type: MovementType,
    profile: Profile,
    expenseOrder: List<String>,
    incomeOrder: List<String>,
    selected: String?,
    canGoBack: Boolean,
    onBack: () -> Unit,
    onPick: (String) -> Unit,
) {
    val enter = rememberEntranceState()
    val main = if (type == MovementType.INGRESO) Profiles.incomeGrid(profile, incomeOrder) else Profiles.expenseGrid(profile, expenseOrder)
    // Primero las del perfil; luego el resto de categorías del mismo tipo.
    val others = Categories.namesFor(type).filter { it !in main }
    val all = main + others

    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.entrance(enter, 0)) {
        if (canGoBack) {
            IconButton(onClick = onBack) { Icon(Icons.Rounded.ArrowBack, contentDescription = "Volver") }
            Spacer(Modifier.width(4.dp))
        }
        Column {
            Text(
                if (type == MovementType.INGRESO) "¿De dónde vino la plata?" else "¿En qué gastaste?",
                style = MaterialTheme.typography.titleLarge,
            )
            Text(if (type == MovementType.INGRESO) "Ingreso" else "Gasto", style = MaterialTheme.typography.bodySmall, color = if (type == MovementType.INGRESO) Verde else Rojo)
        }
    }

    all.chunked(3).forEachIndexed { rowIndex, row ->
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.entrance(enter, rowIndex + 1)) {
            row.forEach { name ->
                CategoryTile(name, isSelected = name == selected, modifier = Modifier.weight(1f), onClick = { onPick(name) })
            }
            repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
        }
    }
    Spacer(Modifier.height(4.dp))
}

@Composable
private fun CategoryTile(name: String, isSelected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val look = Styles.category(name)
    val interaction = remember { MutableInteractionSource() }
    Column(
        modifier
            .pressScale(interaction, pressedScale = 0.9f)
            .height(92.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(Brush.linearGradient(listOf(look.color.copy(alpha = if (isSelected) 1f else 0.82f), look.color)))
            .clickable(interactionSource = interaction, indication = LocalIndication.current, onClick = onClick)
            .padding(10.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Box(Modifier.size(32.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.25f)), contentAlignment = Alignment.Center) {
            Icon(look.icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
        }
        Text(
            shortName(name),
            color = Color.White,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private fun shortName(name: String) = when (name) {
    Categories.OTROS_GASTOS, Categories.OTROS_INGRESOS -> "Otros"
    else -> name
}

// ---------------- Paso 3: monto ----------------

@Composable
private fun AmountStep(
    type: MovementType,
    category: String,
    editing: Movement?,
    canChangeCategory: Boolean,
    onChangeCategory: () -> Unit,
    amount: String,
    onAmount: (String) -> Unit,
    account: String,
    onAccount: (String) -> Unit,
    note: String,
    onNote: (String) -> Unit,
    date: LocalDate,
    onDate: (LocalDate) -> Unit,
    incomeSources: List<IncomeSource>,
    sourceId: Long?,
    onSource: (Long?) -> Unit,
    occasional: Boolean,
    onOccasional: (Boolean) -> Unit,
    onDelete: () -> Unit,
    onSave: () -> Unit,
) {
    val enter = rememberEntranceState()
    val look = Styles.category(category)
    val isIncome = type == MovementType.INGRESO
    val cents = Money.parseCents(amount) ?: 0L

    // El ícono de la categoría aparece con un "pop"
    val pop = remember { Animatable(0.4f) }
    LaunchedEffect(category) {
        pop.snapTo(0.4f)
        pop.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = 300f))
    }
    // El monto da un saltito con cada tecla
    val bump = remember { Animatable(1f) }
    LaunchedEffect(amount) {
        if (amount.isNotEmpty()) {
            bump.snapTo(1.08f)
            bump.animateTo(1f, spring(dampingRatio = 0.4f, stiffness = 500f))
        }
    }

    // Encabezado: la categoría elegida (sin lista de otras categorías)
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.entrance(enter, 0)) {
        IconTile(
            look,
            size = 56.dp,
            solid = true,
            modifier = Modifier.graphicsLayer {
                scaleX = pop.value
                scaleY = pop.value
            },
        )
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                when {
                    type == MovementType.AHORRO -> "Editar aporte a meta"
                    type == MovementType.RETIRO -> "Editar retiro de meta"
                    editing != null -> "Editar ${if (isIncome) "ingreso" else "gasto"}"
                    isIncome -> "Nuevo ingreso"
                    else -> "Nuevo gasto"
                },
                style = MaterialTheme.typography.bodySmall,
                color = if (isIncome) Verde else Rojo,
            )
            Text(shortName(category), style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (canChangeCategory) {
            TextButton(onClick = onChangeCategory) { Text("Cambiar") }
        }
        if (editing != null) {
            IconButton(onClick = onDelete) { Icon(Icons.Rounded.Delete, contentDescription = "Eliminar", tint = Rojo) }
        }
    }

    Text(
        (if (isIncome) "+ " else "") + "S/ " + amount.ifEmpty { "0" },
        fontSize = 46.sp,
        fontWeight = FontWeight.Bold,
        color = when {
            amount.isEmpty() -> TextoSuave
            isIncome -> Verde
            else -> Texto
        },
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .entrance(enter, 1)
            .graphicsLayer {
                scaleX = bump.value
                scaleY = bump.value
            },
    )

    Column(Modifier.entrance(enter, 2), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(if (isIncome) "¿A dónde entró?" else "¿Con qué pagaste?", style = MaterialTheme.typography.titleSmall)
        AccountSelector(selected = account, onSelect = onAccount)
    }

    if (isIncome) {
        Column(Modifier.entrance(enter, 2), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("¿De qué fuente vino?", style = MaterialTheme.typography.titleSmall)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SelectChip("Sin fuente", selected = sourceId == null, onClick = { onSource(null) })
                incomeSources.forEach { s -> SelectChip(s.name, selected = s.id == sourceId, onClick = { onSource(s.id) }) }
            }
        }
        if (Categories.isOccasionalIncome(category)) {
            Row(
                Modifier
                    .entrance(enter, 2)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(VerdeSuave)
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Ingreso ocasional", style = MaterialTheme.typography.titleSmall)
                    Text("No lo asignes a mis sobres todavía, yo decido después", style = MaterialTheme.typography.bodySmall)
                }
                Switch(checked = occasional, onCheckedChange = onOccasional)
            }
        }
    }

    Column(Modifier.entrance(enter, 3), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("¿Cuándo?", style = MaterialTheme.typography.titleSmall)
        DateChips(date = date, onDate = onDate)
    }

    OutlinedTextField(
        value = note,
        onValueChange = onNote,
        placeholder = { Text("Descripción (opcional)", color = TextoSuave) },
        singleLine = true,
        shape = RoundedCornerShape(16.dp),
        colors = fieldColors(),
        modifier = Modifier.fillMaxWidth().entrance(enter, 3),
    )

    Keypad(onKey = { onAmount(applyKey(amount, it)) }, modifier = Modifier.entrance(enter, 4))

    Box(Modifier.entrance(enter, 5)) {
        PrimaryButton(
            text = when {
                editing != null -> "Guardar cambios"
                isIncome -> "Guardar ingreso"
                else -> "Guardar gasto"
            },
            enabled = cents > 0,
            onClick = onSave,
        )
    }
}

// ---------------- Mover plata entre billeteras ----------------

@Composable
private fun TransferStep(
    from: String,
    to: String,
    onFrom: (String) -> Unit,
    onTo: (String) -> Unit,
    onSwap: () -> Unit,
    amount: String,
    onAmount: (String) -> Unit,
    date: LocalDate,
    onDate: (LocalDate) -> Unit,
    canGoBack: Boolean,
    onBack: () -> Unit,
    editing: Movement?,
    onDelete: () -> Unit,
    onSave: () -> Unit,
) {
    val enter = rememberEntranceState()
    val cents = Money.parseCents(amount) ?: 0L
    var turns by remember { mutableStateOf(0) }
    val rotation by animateFloatAsState(turns * 180f, spring(dampingRatio = 0.6f, stiffness = 300f), label = "swap")

    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.entrance(enter, 0)) {
        if (canGoBack) {
            IconButton(onClick = onBack) { Icon(Icons.Rounded.ArrowBack, contentDescription = "Volver") }
            Spacer(Modifier.width(4.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(if (editing != null) "Editar movimiento" else "Mover plata", style = MaterialTheme.typography.titleLarge)
            Text("No cuenta como gasto ni ingreso", style = MaterialTheme.typography.bodySmall, color = Azul)
        }
        if (editing != null) {
            IconButton(onClick = onDelete) { Icon(Icons.Rounded.Delete, contentDescription = "Eliminar", tint = Rojo) }
        }
    }

    Column(Modifier.entrance(enter, 1), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Desde", style = MaterialTheme.typography.titleSmall)
        AccountSelector(selected = from, onSelect = onFrom)
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Box(
                Modifier
                    .size(42.dp)
                    .graphicsLayer { rotationZ = rotation }
                    .clip(CircleShape)
                    .background(AzulSuave)
                    .clickable { turns++; onSwap() },
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.SwapVert, contentDescription = "Intercambiar", tint = Azul)
            }
        }
        Text("Hacia", style = MaterialTheme.typography.titleSmall)
        AccountSelector(selected = to, onSelect = onTo)
        if (from == to) {
            Text("Elige dos billeteras distintas.", style = MaterialTheme.typography.bodySmall, color = Rojo)
        }
    }

    Text(
        "S/ " + amount.ifEmpty { "0" },
        fontSize = 44.sp,
        fontWeight = FontWeight.Bold,
        color = if (amount.isEmpty()) TextoSuave else Azul,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().entrance(enter, 2),
    )

    Box(Modifier.entrance(enter, 3)) { DateChips(date = date, onDate = onDate) }

    Keypad(onKey = { onAmount(applyKey(amount, it)) }, modifier = Modifier.entrance(enter, 4))

    Box(Modifier.entrance(enter, 5)) {
        PrimaryButton(
            text = if (editing != null) "Guardar cambios" else "Mover ${if (cents > 0) Money.short(cents) else "plata"}",
            enabled = cents > 0 && from != to,
            onClick = onSave,
        )
    }
}

// ---------------- Fecha: Hoy / Ayer / Otra ----------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DateChips(date: LocalDate, onDate: (LocalDate) -> Unit) {
    val today = LocalDate.now()
    val yesterday = today.minusDays(1)
    var open by remember { mutableStateOf(false) }
    val other = date != today && date != yesterday

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        SelectChip("Hoy", selected = date == today, onClick = { onDate(today) })
        SelectChip("Ayer", selected = date == yesterday, onClick = { onDate(yesterday) })
        SelectChip(
            if (other) date.corto() else "Otra fecha",
            selected = other,
            onClick = { open = true },
            look = Look(Icons.Rounded.CalendarMonth, Morado),
        )
    }

    if (open) {
        val todayUtc = today.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val state = rememberDatePickerState(
            initialSelectedDateMillis = date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
            selectableDates = object : SelectableDates {
                // No se puede registrar en el futuro
                override fun isSelectableDate(utcTimeMillis: Long): Boolean = utcTimeMillis <= todayUtc
            },
        )
        DatePickerDialog(
            onDismissRequest = { open = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { onDate(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()) }
                    open = false
                }) { Text("Listo") }
            },
            dismissButton = { TextButton(onClick = { open = false }) { Text("Cancelar") } },
        ) {
            DatePicker(state = state)
        }
    }
}
