package pe.platadiaria.ui.screens

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.SouthWest
import androidx.compose.material3.TextButton
import androidx.compose.ui.graphics.graphicsLayer
import pe.platadiaria.domain.Calculator
import pe.platadiaria.domain.Forecast
import pe.platadiaria.domain.Insights
import pe.platadiaria.ui.theme.VerdeSuave
import java.time.LocalDate
import androidx.compose.material.icons.rounded.SwapHoriz
import pe.platadiaria.data.RecurringPayment
import pe.platadiaria.domain.DueStatus
import pe.platadiaria.domain.Recurring
import pe.platadiaria.ui.theme.Azul
import pe.platadiaria.ui.theme.AzulSuave
import pe.platadiaria.ui.theme.Rojo
import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import pe.platadiaria.notify.Notifier
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.draw.shadow
import pe.platadiaria.ui.LocalePe
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.border
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.NorthEast
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import pe.platadiaria.data.Account
import pe.platadiaria.data.AccountKind
import pe.platadiaria.domain.ExtraKind
import pe.platadiaria.domain.Envelopes
import pe.platadiaria.domain.Extras
import pe.platadiaria.domain.PeriodSummary
import pe.platadiaria.ui.activeAccounts
import pe.platadiaria.ui.theme.Borde
import pe.platadiaria.ui.theme.Morado
import pe.platadiaria.ui.theme.Texto
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pe.platadiaria.data.AccountIds
import pe.platadiaria.data.Movement
import pe.platadiaria.data.MovementType
import pe.platadiaria.data.Profile
import pe.platadiaria.data.SettingsState
import pe.platadiaria.domain.Categories
import pe.platadiaria.domain.Dashboard
import pe.platadiaria.domain.EnvelopeLine
import pe.platadiaria.domain.GoalProgress
import pe.platadiaria.domain.Profiles
import pe.platadiaria.ui.AnimatedAmountText
import pe.platadiaria.ui.entrance
import pe.platadiaria.ui.pressScale
import pe.platadiaria.ui.rememberEntranceState
import pe.platadiaria.ui.rememberGrow
import pe.platadiaria.ui.AppCard
import pe.platadiaria.ui.Badge
import pe.platadiaria.ui.CircleIconButton
import pe.platadiaria.ui.FinanzasViewModel
import pe.platadiaria.ui.IconTile
import pe.platadiaria.ui.Nav
import pe.platadiaria.ui.ProgressBar
import pe.platadiaria.ui.QuickAddRequest
import pe.platadiaria.ui.Screen
import pe.platadiaria.ui.SectionTitle
import pe.platadiaria.ui.SelectChip
import pe.platadiaria.ui.SheetKind
import pe.platadiaria.ui.Styles
import pe.platadiaria.ui.UnassignedDestination
import pe.platadiaria.ui.corto
import pe.platadiaria.ui.soles
import pe.platadiaria.ui.theme.MoradoDegradado
import pe.platadiaria.ui.theme.MoradoSuave
import pe.platadiaria.ui.theme.TextoSuave
import pe.platadiaria.ui.theme.Verde

@Composable
fun HomeScreen(vm: FinanzasViewModel, nav: Nav) {
    val dash by vm.dashboard.collectAsState()
    val settings by vm.settings.collectAsState()
    val movements by vm.movements.collectAsState()
    val recurring by vm.recurring.collectAsState()
    val accounts by vm.accounts.collectAsState()
    val goals by vm.goals.collectAsState()
    val envelopes by vm.envelopes.collectAsState()
    val unassigned by vm.unassignedIncome.collectAsState()
    val profile = settings.profile ?: Profile.ESTUDIANTE
    var showIncome by rememberSaveable { mutableStateOf(false) }
    var planExtra by remember { mutableStateOf<ExtraKind?>(null) }
    val projection = remember(dash, movements) { Forecast.project(dash, movements) }
    val insights = remember(movements) { Insights.compute(movements) }
    val month = remember(movements) { Calculator.month(movements, LocalDate.now()) }

    // Permiso de notificaciones (Android 13+)
    val context = LocalContext.current
    var notifGranted by remember { mutableStateOf(Notifier.hasPermission(context)) }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        vm.markNotifAsked()
        notifGranted = ok
        nav.toast(if (ok) "Listo, te avisaremos cada día 🔔" else "Puedes activarlos luego en Ajustes")
    }
    fun askNotifications() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !notifGranted) {
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            vm.markNotifAsked()
            nav.toast("Listo, te avisaremos cada día 🔔")
        }
    }

    // Campanita: avisos dentro de la app
    val seenAlerts by vm.seenAlerts.collectAsState()
    val pendingCloses by vm.pendingCloses.collectAsState()
    var alertsOpen by remember { mutableStateOf(false) }
    val alerts = buildAlerts(
        dash = dash,
        settings = settings,
        projection = projection,
        insights = insights,
        envelopes = envelopes,
        unassignedCount = unassigned.size,
        recurring = recurring,
        accounts = accounts,
        movements = movements,
        nav = nav,
        onPlanExtra = { planExtra = it },
        pendingCloseCount = pendingCloses.size,
        onOpenClose = vm::unsnoozeClose,
    )
    val newAlerts = alerts.count { it.key !in seenAlerts }

    val enter = rememberEntranceState()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        item {
            Box(Modifier.entrance(enter, 0)) {
                Header(
                    settings.userName, profile, nav,
                    alertCount = newAlerts,
                    onBell = {
                        vm.markAlertsSeen(alerts.map { it.key })
                        alertsOpen = true
                    },
                )
            }
        }
        if (settings.currentStreak > 0) {
            item {
                Box(Modifier.entrance(enter, 1)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Badge(
                            "🔥 Racha: ${settings.currentStreak} ${if (settings.currentStreak == 1) "mes" else "meses"}",
                            color = Morado,
                            background = MoradoSuave,
                        )
                        if (settings.streakFreezesAvailable > 0) {
                            Badge("❄️ ${settings.streakFreezesAvailable}", color = Morado, background = MoradoSuave)
                        }
                    }
                }
            }
        }
        if (settings.showDaily) item {
            Box(Modifier.entrance(enter, 1)) {
                DailyHeroCard(
                    dash,
                    nextIncomeLabel = Profiles.nextIncomeName(profile).replaceFirstChar { it.uppercase() },
                    onScheduleClick = { nav.openSheet(SheetKind.SCHEDULE) },
                )
            }
        }
        if (settings.showDaily && movements.isNotEmpty()) {
            item {
                Box(Modifier.entrance(enter, 2)) {
                    ForecastCard(projection, hasSchedule = dash.nextIncome != null, todayLimitCents = dash.todayLimitCents)
                }
            }
        }
        if (insights.isNotEmpty()) {
            item { Box(Modifier.entrance(enter, 2)) { InsightsCard(insights.take(3)) } }
        }

        val payday = Calculator.pendingSalaryDay(settings, movements)
        if (payday != null) {
            item {
                Box(Modifier.entrance(enter, 2)) {
                    SalaryCard(
                        payday = payday,
                        cents = settings.salaryCents,
                        onRegister = {
                            vm.registerSalary(settings.salaryCents)
                            nav.toast("Sueldo registrado · +${soles(settings.salaryCents)} 🎉")
                        },
                        onOther = { nav.quickAdd(QuickAddRequest(MovementType.INGRESO, "Sueldo")) },
                        onDismiss = { vm.dismissSalary(payday) },
                    )
                }
            }
        }

        val notifDone = settings.notifAsked || notifGranted
        val showSteps = !settings.firstStepsDismissed &&
            (!settings.balancesSet || !settings.scheduleSet || !notifDone)
        if (showSteps) {
            item {
                Box(Modifier.entrance(enter, 2)) {
                    FirstStepsCard(
                        settings, profile, nav,
                        notifDone = notifDone,
                        onNotif = { askNotifications() },
                        onDismiss = vm::dismissFirstSteps,
                    )
                }
            }
        }

        item {
            Box(Modifier.entrance(enter, 2)) {
                EnvelopeRingsCard(envelopes, onSeeAll = { nav.go(Screen.METAS) })
            }
        }

        val today = LocalDate.now()
        val upcoming = Recurring.dueSoon(recurring, today)
        val cards = Calculator.cardsDue(accounts, dash.balances, today)
        if (upcoming.isNotEmpty() || cards.isNotEmpty()) {
            item {
                Box(Modifier.entrance(enter, 3)) {
                    UpcomingPayments(
                        list = upcoming,
                        cards = cards,
                        onPay = { r -> nav.toast(vm.payRecurring(r)) },
                        onPayCard = { card, debt ->
                            nav.quickAdd(QuickAddRequest(MovementType.TRANSFERENCIA, toAccountId = card.id, presetCents = debt))
                        },
                        onSeeAll = nav.openPayments,
                    )
                }
            }
        }

        val extra = Extras.pending(settings, movements)
        if (extra != null) {
            item {
                Box(Modifier.entrance(enter, 3)) {
                    ExtraCard(
                        kind = extra,
                        cents = Extras.amount(extra, settings),
                        onPlan = { planExtra = extra },
                        onDismiss = { vm.dismissExtra(extra) },
                    )
                }
            }
        }

        item {
            Box(Modifier.entrance(enter, 3)) {
                Wallets(
                    dash,
                    onClick = { nav.openSheet(SheetKind.BALANCES) },
                    onMove = { nav.quickAdd(QuickAddRequest(MovementType.TRANSFERENCIA)) },
                    onManage = { nav.openSheet(SheetKind.ACCOUNTS) },
                )
            }
        }

        // Gastos e ingresos en un solo bloque, con un botón para alternar (animado)
        item {
            Box(Modifier.entrance(enter, 4)) {
                MoneyFlowSection(
                    showIncome = showIncome,
                    onToggle = { showIncome = it },
                    profile = profile,
                    expenseOrder = settings.expenseOrder,
                    incomeOrder = settings.incomeOrder,
                    month = month,
                    budgets = settings.budgets,
                    onExpense = { nav.quickAdd(QuickAddRequest(MovementType.GASTO, it)) },
                    onIncome = { nav.quickAdd(QuickAddRequest(MovementType.INGRESO, it)) },
                )
            }
        }

        if (unassigned.isNotEmpty()) {
            item {
                Box(Modifier.entrance(enter, 4)) {
                    UnassignedIncomeCard(
                        items = unassigned,
                        goals = goals,
                        envelopeCategories = envelopes.map { it.category }.distinct(),
                        onAssign = { m, dest -> vm.assignUnassignedIncome(m, dest) },
                    )
                }
            }
        }

        item {
            SectionTitle("Últimos movimientos", action = "Ver todo", onAction = { nav.go(Screen.MOVIMIENTOS) })
        }
        if (movements.isEmpty()) {
            item {
                AppCard(Modifier.fillMaxWidth()) {
                    Text("Aún no hay movimientos.", style = MaterialTheme.typography.titleSmall)
                    Text("Toca una categoría de arriba o el botón + para registrar.", style = MaterialTheme.typography.bodySmall)
                }
            }
        } else {
            item {
                AppCard(Modifier.fillMaxWidth(), padding = 8.dp) {
                    movements.take(5).forEach { m ->
                        MovementRow(m, onClick = { nav.quickAdd(QuickAddRequest(m.type, m.category, editing = m)) })
                    }
                }
            }
        }
    }

    planExtra?.let { kind ->
        ExtraPlanSheet(
            vm = vm,
            kind = kind,
            defaultCents = Extras.amount(kind, settings),
            goals = goals,
            onDismiss = { planExtra = null },
            onDone = { msg -> planExtra = null; nav.toast(msg) },
        )
    }

    if (alertsOpen) {
        AlertsSheet(
            alerts = alerts,
            settings = settings,
            permissionGranted = notifGranted,
            onAskPermission = { askNotifications() },
            onOpenSettings = { nav.go(Screen.AJUSTES) },
            onDismiss = { alertsOpen = false },
        )
    }

}


@Composable
private fun UnassignedIncomeCard(
    items: List<Movement>,
    goals: List<GoalProgress>,
    envelopeCategories: List<String>,
    onAssign: (Movement, UnassignedDestination) -> Unit,
) {
    var picking by remember { mutableStateOf<Movement?>(null) }
    AppCard(Modifier.fillMaxWidth()) {
        Text("Ingresos sin asignar", style = MaterialTheme.typography.titleMedium)
        Text("Propinas y extras que aún no decidiste dónde van.", style = MaterialTheme.typography.bodySmall)
        Spacer(Modifier.height(8.dp))
        items.forEach { m ->
            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(m.description, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(m.category, style = MaterialTheme.typography.bodySmall, color = TextoSuave)
                }
                Text(soles(m.amountCents), style = MaterialTheme.typography.titleSmall, color = Verde)
                Spacer(Modifier.width(8.dp))
                TextButton(onClick = { picking = m }) { Text("Asignar") }
            }
        }
    }
    picking?.let { m ->
        AssignIncomeDialog(
            movement = m,
            goals = goals,
            envelopeCategories = envelopeCategories,
            onDismiss = { picking = null },
            onConfirm = { dest -> onAssign(m, dest); picking = null },
        )
    }
}

@Composable
private fun AssignIncomeDialog(
    movement: Movement,
    goals: List<GoalProgress>,
    envelopeCategories: List<String>,
    onDismiss: () -> Unit,
    onConfirm: (UnassignedDestination) -> Unit,
) {
    var mode by remember { mutableStateOf(0) } // 0 libre, 1 meta, 2 sobre
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        title = { Text("¿A dónde va ${soles(movement.amountCents)}?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SelectChip("Gasto libre", selected = mode == 0, onClick = { mode = 0 })
                    SelectChip("A una meta", selected = mode == 1, onClick = { mode = 1 })
                    SelectChip("A un sobre", selected = mode == 2, onClick = { mode = 2 })
                }
                if (mode == 1) {
                    if (goals.isEmpty()) {
                        Text("Aún no tienes metas creadas.", style = MaterialTheme.typography.bodySmall)
                    } else {
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            goals.forEach { g ->
                                SelectChip(g.goal.name, selected = false, onClick = { onConfirm(UnassignedDestination.ToGoal(g.goal.id)) })
                            }
                        }
                    }
                }
                if (mode == 2) {
                    if (envelopeCategories.isEmpty()) {
                        Text("Aún no tienes sobres este mes.", style = MaterialTheme.typography.bodySmall)
                    } else {
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            envelopeCategories.forEach { c ->
                                SelectChip(c, selected = false, onClick = { onConfirm(UnassignedDestination.ToEnvelope(c)) })
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (mode == 0) TextButton(onClick = { onConfirm(UnassignedDestination.FreeSpend) }) { Text("Listo") }
            else TextButton(onClick = onDismiss) { Text("Cerrar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}

/**
 * Encabezado de Inicio: avatar con tu inicial, saludo según la hora, tu nombre y la fecha.
 * Tocar el avatar o el engranaje abre Ajustes.
 */
@Composable
private fun Header(userName: String, profile: Profile, nav: Nav, alertCount: Int, onBell: () -> Unit) {
    val now = java.time.LocalTime.now()
    val greeting = when (now.hour) {
        in 5..11 -> "Buenos días"
        in 12..18 -> "Buenas tardes"
        else -> "Buenas noches"
    }
    val emoji = when (now.hour) {
        in 5..11 -> "☀️"
        in 12..18 -> "👋"
        else -> "🌙"
    }
    val name = userName.trim()
    val today = LocalDate.now()
    val dateText = today.format(java.time.format.DateTimeFormatter.ofPattern("EEEE d 'de' MMMM", LocalePe))
        .replaceFirstChar { it.titlecase(LocalePe) }

    // El saludo entra con un pequeño "pop" en el emoji
    val wave = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        wave.animateTo(1f, spring(dampingRatio = 0.35f, stiffness = 120f))
    }

    Column(
        Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(top = 14.dp, bottom = 6.dp),
    ) {
        // Fila de arriba: avatar · saludo y fecha · ajustes
        Row(verticalAlignment = Alignment.CenterVertically) {
            val interaction = remember { MutableInteractionSource() }
            Box(
                Modifier
                    .pressScale(interaction)
                    .size(56.dp)
                    .shadow(8.dp, CircleShape, ambientColor = Morado.copy(alpha = 0.35f), spotColor = Morado.copy(alpha = 0.35f))
                    .clip(CircleShape)
                    .background(MoradoDegradado)
                    .clickable(interactionSource = interaction, indication = LocalIndication.current) { nav.go(Screen.AJUSTES) },
                contentAlignment = Alignment.Center,
            ) {
                if (name.isNotEmpty()) {
                    Text(name.first().uppercase(), color = Color.White, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                } else {
                    Icon(Styles.profile(profile).icon, contentDescription = null, tint = Color.White)
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                // Etiqueta del perfil, encima del saludo
                // Sin "píldora" ni relleno: así queda alineada con el saludo
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Styles.profile(profile).icon,
                        contentDescription = null,
                        tint = Morado,
                        modifier = Modifier.size(15.dp),
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        Profiles.shortName(profile).uppercase(),
                        style = MaterialTheme.typography.labelMedium,
                        color = Morado,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                    )
                }
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        if (name.isEmpty()) greeting else "$greeting, $name",
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        emoji,
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.graphicsLayer {
                            scaleX = 0.4f + 0.6f * wave.value
                            scaleY = 0.4f + 0.6f * wave.value
                            rotationZ = (1f - wave.value) * -30f
                        },
                    )
                }
                Spacer(Modifier.height(2.dp))
                Text(dateText, style = MaterialTheme.typography.bodySmall, color = TextoSuave, maxLines = 1)
            }
            Spacer(Modifier.width(8.dp))
            BellButton(alertCount, onClick = onBell)
            Spacer(Modifier.width(8.dp))
            CircleIconButton(Icons.Rounded.Settings, "Ajustes", onClick = { nav.go(Screen.AJUSTES) })
        }
    }
}

/** Configuración "de a poquito": en vez de un cuestionario al entrar. */
@Composable
private fun FirstStepsCard(
    settings: SettingsState,
    profile: Profile,
    nav: Nav,
    notifDone: Boolean,
    onNotif: () -> Unit,
    onDismiss: () -> Unit,
) {
    AppCard(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Primeros pasos", style = MaterialTheme.typography.titleMedium)
                Text("Unos datos y la app se adapta a ti.", style = MaterialTheme.typography.bodySmall)
            }
            IconButton(onClick = onDismiss) { Icon(Icons.Rounded.Close, contentDescription = "Cerrar", tint = TextoSuave) }
        }
        Spacer(Modifier.height(8.dp))
        StepRow("¿Cuánto tienes ahora?", "Efectivo, Yape, Plin, banco", settings.balancesSet) { nav.openSheet(SheetKind.BALANCES) }
        StepRow(Profiles.nextIncomeQuestion(profile), "Para repartir tu plata en los días que faltan", settings.scheduleSet) { nav.openSheet(SheetKind.SCHEDULE) }
        StepRow("Activa los recordatorios", "Cada mañana y cada noche, un aviso cortito", notifDone, onNotif)
    }
}

@Composable
private fun StepRow(title: String, subtitle: String, done: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(enabled = !done, onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            if (done) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
            contentDescription = null,
            tint = if (done) Verde else Morado,
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = if (done) TextoSuave else Texto)
            Text(subtitle, style = MaterialTheme.typography.bodySmall)
        }
        if (!done) Text("›", style = MaterialTheme.typography.titleLarge, color = Morado)
    }
}

/** Billeteras del usuario (desliza para ver todas) + botón para agregar. */
@Composable
private fun Wallets(dash: Dashboard, onClick: () -> Unit, onMove: () -> Unit, onManage: () -> Unit) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Mis billeteras", style = MaterialTheme.typography.titleLarge)
                Text(
                    if (dash.creditDebtCents > 0) "Tienes ${soles(dash.totalAvailableCents)} · debes ${soles(dash.creditDebtCents)} en tarjetas"
                    else "Tienes ${soles(dash.totalAvailableCents)}",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            val interaction = remember { MutableInteractionSource() }
            Row(
                Modifier
                    .pressScale(interaction)
                    .clip(RoundedCornerShape(50))
                    .background(AzulSuave)
                    .clickable(interactionSource = interaction, indication = LocalIndication.current, onClick = onMove)
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.SwapHoriz, contentDescription = null, tint = Azul, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Mover", style = MaterialTheme.typography.labelLarge, color = Azul)
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(
            Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            activeAccounts().forEach { a ->
                val look = Styles.account(a)
                val bal = dash.balances[a.id] ?: 0L
                val isCard = a.kind == AccountKind.CREDIT
                val interaction = remember { MutableInteractionSource() }
                Column(
                    Modifier
                        .width(96.dp)
                        .pressScale(interaction)
                        .clip(RoundedCornerShape(20.dp))
                        .background(Brush.verticalGradient(listOf(look.color.copy(alpha = 0.10f), Color.White)))
                        .clickable(interactionSource = interaction, indication = LocalIndication.current, onClick = onClick)
                        .padding(vertical = 12.dp, horizontal = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(Modifier.size(38.dp).clip(CircleShape).background(look.color), contentAlignment = Alignment.Center) {
                        Icon(look.icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(a.name, style = MaterialTheme.typography.labelMedium, color = TextoSuave, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        if (isCard) (if (bal < 0) "-${soles(-bal)}" else "S/ 0") else soles(bal),
                        style = MaterialTheme.typography.titleSmall,
                        color = if (isCard && bal < 0) Rojo else Texto,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            // Agregar billetera o tarjeta
            val interaction = remember { MutableInteractionSource() }
            Column(
                Modifier
                    .width(96.dp)
                    .pressScale(interaction)
                    .clip(RoundedCornerShape(20.dp))
                    .background(MoradoSuave)
                    .clickable(interactionSource = interaction, indication = LocalIndication.current, onClick = onManage)
                    .padding(vertical = 12.dp, horizontal = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(Modifier.size(38.dp).clip(CircleShape).background(Morado), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                }
                Spacer(Modifier.height(6.dp))
                Text("Agregar", style = MaterialTheme.typography.labelMedium, color = Morado)
                Text("banco, tarjeta…", style = MaterialTheme.typography.labelSmall, color = TextoSuave, maxLines = 1)
            }
        }
    }
}

/**
 * Bloque "¿En qué gastaste? / ¿Recibiste plata?" con un botón para alternar entre los dos.
 * Al cambiar, el bloque cambia de color y la cuadrícula entra deslizándose.
 */
@Composable
private fun MoneyFlowSection(
    showIncome: Boolean,
    onToggle: (Boolean) -> Unit,
    profile: Profile,
    expenseOrder: List<String>,
    incomeOrder: List<String>,
    month: PeriodSummary,
    budgets: Map<String, Long>,
    onExpense: (String) -> Unit,
    onIncome: (String) -> Unit,
) {
    val bg by animateColorAsState(if (showIncome) VerdeSuave else Color.White, tween(350), label = "flowBg")
    val shape = RoundedCornerShape(26.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(bg)
            .border(1.dp, Borde.copy(alpha = 0.7f), shape)
            .padding(16.dp),
    ) {
        // Botón Gastos | Ingresos
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(50))
                .background(Color(0xFFECEAF4))
                .padding(4.dp),
        ) {
            FlowTab("Gastos", Icons.Rounded.NorthEast, selected = !showIncome, color = Rojo, modifier = Modifier.weight(1f)) { onToggle(false) }
            FlowTab("Ingresos", Icons.Rounded.SouthWest, selected = showIncome, color = Verde, modifier = Modifier.weight(1f)) { onToggle(true) }
        }
        Spacer(Modifier.height(14.dp))

        AnimatedContent(
            targetState = showIncome,
            transitionSpec = {
                val toIncome = targetState
                (slideInHorizontally(tween(320)) { w -> if (toIncome) w / 2 else -w / 2 } + fadeIn(tween(260)))
                    .togetherWith(slideOutHorizontally(tween(240)) { w -> if (toIncome) -w / 3 else w / 3 } + fadeOut(tween(160)))
                    .using(SizeTransform(clip = false))
            },
            label = "flow",
        ) { income ->
            Column {
                if (income) {
                    Text("¿Recibiste plata?", style = MaterialTheme.typography.titleLarge)
                    Text("Este mes recibiste ${soles(month.incomeCents)}", style = MaterialTheme.typography.bodySmall, color = Verde)
                    Spacer(Modifier.height(12.dp))
                    CategoryGrid(
                        names = Profiles.incomeGrid(profile, incomeOrder),
                        amounts = month.incomeByCategory.associate { it.category to it.cents },
                        budgets = emptyMap(),
                        caption = "Toca para registrar un ingreso",
                        onClick = onIncome,
                    )
                } else {
                    Text("¿En qué gastaste?", style = MaterialTheme.typography.titleLarge)
                    Text("Este mes gastaste ${soles(month.expenseCents)}", style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(12.dp))
                    CategoryGrid(
                        names = Profiles.expenseGrid(profile, expenseOrder),
                        amounts = month.expenseByCategory.associate { it.category to it.cents },
                        budgets = budgets,
                        caption = if (budgets.isEmpty()) "Toca una categoría para registrar un gasto · Presupuestos en Análisis"
                        else "Toca una categoría para registrar un gasto",
                        onClick = onExpense,
                    )
                }
            }
        }
    }
}

@Composable
private fun FlowTab(label: String, icon: ImageVector, selected: Boolean, color: Color, modifier: Modifier, onClick: () -> Unit) {
    val bg by animateColorAsState(if (selected) Color.White else Color.Transparent, tween(250), label = "tabBg")
    val fg by animateColorAsState(if (selected) color else TextoSuave, tween(250), label = "tabFg")
    Row(
        modifier
            .clip(RoundedCornerShape(50))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(label, style = MaterialTheme.typography.labelLarge, color = fg)
    }
}

/** Cuadrícula de categorías de colores. Si la categoría tiene presupuesto, muestra una barrita. */
@Composable
private fun CategoryGrid(
    names: List<String>,
    amounts: Map<String, Long>,
    budgets: Map<String, Long>,
    caption: String,
    onClick: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        names.chunked(4).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { name ->
                    val look = Styles.category(name)
                    val interaction = remember { MutableInteractionSource() }
                    val spent = amounts[name] ?: 0L
                    val limit = budgets[name]
                    Column(
                        Modifier
                            .weight(1f)
                            .pressScale(interaction, pressedScale = 0.9f)
                            .height(104.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .background(Brush.linearGradient(listOf(look.color.copy(alpha = 0.82f), look.color)))
                            .clickable(interactionSource = interaction, indication = LocalIndication.current) { onClick(name) }
                            .padding(10.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Box(
                            Modifier.size(30.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.25f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(look.icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(17.dp))
                        }
                        Column {
                            Text(
                                if (name == Categories.OTROS_GASTOS || name == Categories.OTROS_INGRESOS) "Otros" else name,
                                color = Color.White,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                if (limit != null) "${soles(spent)}/${soles(limit).removePrefix("S/ ")}" else soles(spent),
                                color = Color.White.copy(alpha = 0.9f),
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                            )
                            if (limit != null && limit > 0) {
                                Spacer(Modifier.height(4.dp))
                                val f = spent.toFloat() / limit
                                ProgressBar(
                                    f.coerceAtMost(1f),
                                    height = 5.dp,
                                    track = Color.White.copy(alpha = 0.3f),
                                    brush = SolidColor(if (f >= 1f) Color(0xFFFFD6DA) else if (f >= 0.8f) Color(0xFFFFE8A3) else Color.White),
                                )
                            }
                        }
                    }
                }
                repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
        Text(caption, style = MaterialTheme.typography.bodySmall)
    }
}

/** "¡Hoy es día de pago!" → registrar el sueldo con un toque. */
@Composable
private fun SalaryCard(
    payday: LocalDate,
    cents: Long,
    onRegister: () -> Unit,
    onOther: () -> Unit,
    onDismiss: () -> Unit,
) {
    val today = LocalDate.now()
    val pulse = rememberInfiniteTransition(label = "salaryPulse")
    val scale by pulse.animateFloat(
        initialValue = 1f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(tween(700), RepeatMode.Reverse),
        label = "salaryPulseScale",
    )
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(Brush.linearGradient(listOf(Color(0xFF1FA463), Color(0xFF17B890))))
            .padding(18.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .graphicsLayer { scaleX = scale; scaleY = scale }
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.25f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.Payments, contentDescription = null, tint = Color.White)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    if (payday == today) "¡Hoy es día de pago! 💸" else "Tu pago del ${payday.corto().lowercase()}",
                    color = Color.White,
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    "¿Registro tu sueldo de ${soles(cents)} en Banco?",
                    color = Color.White.copy(alpha = 0.85f),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            val interaction = remember { MutableInteractionSource() }
            Text(
                "Sí, registrar",
                color = Color(0xFF137A48),
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier
                    .pressScale(interaction)
                    .clip(RoundedCornerShape(50))
                    .background(Color.White)
                    .clickable(interactionSource = interaction, indication = LocalIndication.current, onClick = onRegister)
                    .padding(horizontal = 18.dp, vertical = 10.dp),
            )
            Spacer(Modifier.width(6.dp))
            TextButton(onClick = onOther) { Text("Otro monto", color = Color.White) }
            Spacer(Modifier.weight(1f))
            TextButton(onClick = onDismiss) { Text("Ahora no", color = Color.White.copy(alpha = 0.75f)) }
        }
    }
}

/** "Pagos que vienen": pagos fijos vencidos, de hoy o de los próximos 3 días, con botón Pagar. */
@Composable
private fun UpcomingPayments(
    list: List<RecurringPayment>,
    cards: List<Triple<Account, Long, LocalDate>>,
    onPay: (RecurringPayment) -> Unit,
    onPayCard: (Account, Long) -> Unit,
    onSeeAll: () -> Unit,
) {
    val today = LocalDate.now()
    AppCard(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Pagos que vienen", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            TextButton(onClick = onSeeAll) { Text("Ver todos") }
        }
        // Tarjetas de crédito con deuda por vencer
        cards.forEach { (card, debt, due) ->
            Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconTile(Styles.account(card), size = 42.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Pagar ${card.name}", style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    val d = java.time.temporal.ChronoUnit.DAYS.between(today, due)
                    Text(
                        when (d) { 0L -> "Vence hoy"; 1L -> "Vence mañana"; else -> "Vence en $d días" },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (d == 0L) Rojo else TextoSuave,
                    )
                }
                Text(soles(debt), style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.width(10.dp))
                val interaction = remember { MutableInteractionSource() }
                Text(
                    "Pagar",
                    color = Color.White,
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier
                        .pressScale(interaction)
                        .clip(RoundedCornerShape(50))
                        .background(MoradoDegradado)
                        .clickable(interactionSource = interaction, indication = LocalIndication.current) { onPayCard(card, debt) }
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                )
            }
        }
        list.take(4).forEach { r ->
            val status = Recurring.status(r, today)
            val due = Recurring.nextDue(r, today)
            Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconTile(Styles.category(r.category), size = 42.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(r.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        dueText(status, due, today),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (status == DueStatus.VENCIDO) Rojo else TextoSuave,
                    )
                }
                Text(soles(r.amountCents), style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.width(10.dp))
                val interaction = remember { MutableInteractionSource() }
                Text(
                    "Pagar",
                    color = Color.White,
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier
                        .pressScale(interaction)
                        .clip(RoundedCornerShape(50))
                        .background(MoradoDegradado)
                        .clickable(interactionSource = interaction, indication = LocalIndication.current) { onPay(r) }
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                )
            }
        }
    }
}

fun dueText(status: DueStatus, due: LocalDate, today: LocalDate): String = when (status) {
    DueStatus.VENCIDO -> "Venció el ${due.corto().lowercase()}"
    DueStatus.HOY -> "Vence hoy"
    DueStatus.PRONTO -> {
        val d = java.time.temporal.ChronoUnit.DAYS.between(today, due)
        if (d == 1L) "Vence mañana" else "Vence en $d días"
    }
    DueStatus.PAGADO -> "Pagado este mes ✓"
    DueStatus.MAS_ADELANTE -> "Vence el ${due.corto().lowercase()}"
}

/** "Tus sobres este mes": un anillo por categoría que se llena según lo gastado contra lo asignado. */
@Composable
private fun EnvelopeRingsCard(lines: List<EnvelopeLine>, onSeeAll: () -> Unit) {
    AppCard(Modifier.fillMaxWidth(), onClick = onSeeAll) {
        if (lines.isEmpty()) {
            Text("Tus sobres del mes", style = MaterialTheme.typography.titleMedium)
            Text("Ponle presupuesto a tus categorías para ver cuánto te queda en cada una.", style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.height(10.dp))
            Text("Crear sobres ›", style = MaterialTheme.typography.labelLarge, color = Morado)
            return@AppCard
        }
        val allocated = lines.sumOf { it.allocatedCents + it.adjustInCents - it.adjustOutCents }
        val left = lines.sumOf { it.availableCents }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Tus sobres este mes", style = MaterialTheme.typography.titleMedium)
                Text(
                    if (left >= 0) "Te quedan ${soles(left)} de ${soles(allocated)}" else "Te pasaste ${soles(-left)} en total",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (left >= 0) TextoSuave else Rojo,
                )
            }
            Text("Ver ›", style = MaterialTheme.typography.labelLarge, color = Morado)
        }
        Spacer(Modifier.height(12.dp))
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            lines.forEach { line -> EnvelopeRing(line) }
        }
    }
}

@Composable
private fun EnvelopeRing(line: EnvelopeLine) {
    val look = Styles.category(line.category)
    val fraction = if (line.allocatedCents > 0) (line.spentCents.toFloat() / line.allocatedCents) else 0f
    val grow = rememberGrow(line.category to line.spentCents)
    val color = if (line.over) Rojo else look.color
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(76.dp)) {
        Box(Modifier.size(64.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.size(64.dp)) {
                val stroke = 8.dp.toPx()
                val inset = stroke / 2
                val arcSize = Size(size.width - stroke, size.height - stroke)
                val topLeft = Offset(inset, inset)
                drawArc(Color(0xFFECEAF4), 0f, 360f, false, topLeft, arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
                drawArc(
                    color = color,
                    startAngle = -90f,
                    sweepAngle = 360f * fraction.coerceIn(0f, 1f) * grow,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(stroke, cap = StrokeCap.Round),
                )
            }
            Icon(look.icon, contentDescription = null, tint = color, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.height(6.dp))
        Text(
            if (line.category == Categories.OTROS_GASTOS) "Otros" else line.category,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            "${soles(line.spentCents).removePrefix("S/ ")}/${soles(line.allocatedCents).removePrefix("S/ ")}",
            style = MaterialTheme.typography.labelSmall,
            color = if (line.over) Rojo else TextoSuave,
            maxLines = 1,
        )
    }
}


/** Arma la lista de avisos de la campanita con lo que ya calcula Inicio. Lo urgente va primero. */
private fun buildAlerts(
    dash: Dashboard,
    settings: pe.platadiaria.data.SettingsState,
    projection: pe.platadiaria.domain.Projection,
    insights: List<pe.platadiaria.domain.Insight>,
    envelopes: List<EnvelopeLine>,
    unassignedCount: Int,
    recurring: List<pe.platadiaria.data.RecurringPayment>,
    accounts: List<pe.platadiaria.data.Account>,
    movements: List<Movement>,
    nav: Nav,
    onPlanExtra: (ExtraKind) -> Unit,
    pendingCloseCount: Int,
    onOpenClose: () -> Unit,
): List<AppAlert> {
    val today = LocalDate.now()
    val out = mutableListOf<AppAlert>()

    if (pendingCloseCount > 0) {
        out += AppAlert(
            "cierre-$pendingCloseCount-$today", "📅", "Cierre de mes pendiente",
            "Decide a dónde va lo que te sobró (o de dónde cubrir lo que faltó) el mes pasado.",
            AlertTone.ATENCION,
            action = "Decidir ahora", onTap = onOpenClose,
        )
    }

    if (settings.showDaily && dash.remainingTodayCents < 0) {
        out += AppAlert(
            "pasaste-$today", "😬", "Te pasaste hoy",
            "Gastaste ${soles(-dash.remainingTodayCents)} más que tu límite. Mañana tu límite baja un poco.",
            AlertTone.URGENTE,
        )
    }
    if (settings.showDaily && projection.enoughData && projection.projectedCents < 0) {
        out += AppAlert(
            "pronostico-$today", "⚠️", "A tu ritmo no llegas",
            "Te faltarían ${soles(-projection.projectedCents)} para tu próxima plata. Gasta máximo ${soles(dash.todayLimitCents)} al día.",
            AlertTone.URGENTE,
        )
    }
    Recurring.dueSoon(recurring, today).forEach { r ->
        val due = Recurring.nextDue(r, today)
        val status = Recurring.status(r, today)
        out += AppAlert(
            "pago-${r.id}-$due", "🧾", r.name,
            "${dueText(status, due, today)} · ${soles(r.amountCents)}",
            if (status == DueStatus.VENCIDO) AlertTone.URGENTE else AlertTone.ATENCION,
            action = "Ver pagos", onTap = nav.openPayments,
        )
    }
    Calculator.cardsDue(accounts, dash.balances, today).forEach { (card, debt, due) ->
        out += AppAlert(
            "tarjeta-${card.id}-$due", "💳", "Pago de ${card.name}",
            "Debes ${soles(debt)} · vence el ${due.corto().lowercase()}",
            AlertTone.ATENCION,
            action = "Pagar tarjeta",
            onTap = { nav.quickAdd(QuickAddRequest(MovementType.TRANSFERENCIA, toAccountId = card.id, presetCents = debt)) },
        )
    }
    envelopes.filter { it.over && it.category != Categories.SIN_ASIGNAR }.forEach { e ->
        out += AppAlert(
            "sobre-${e.category}-${Envelopes.yyyymm(today)}", "📦", "Sobre de ${e.category} en rojo",
            "Te pasaste ${soles(-e.availableCents)}. Puedes cubrirlo con lo que sobra en otro sobre.",
            AlertTone.ATENCION,
            action = "Ver sobres", onTap = { nav.go(Screen.METAS) },
        )
    }
    Calculator.pendingSalaryDay(settings, movements)?.let { day ->
        out += AppAlert(
            "sueldo-$day", "💰", "¡Hoy es día de pago!",
            "Registra tu sueldo para que tus números estén al día.",
            AlertTone.BUENO,
            action = "Registrar", onTap = { nav.quickAdd(QuickAddRequest(MovementType.INGRESO, "Sueldo")) },
        )
    }
    Extras.pending(settings, movements)?.let { kind ->
        out += AppAlert(
            "extra-${kind.name}-${today.year}", "🎁", "Este mes llega tu ${Extras.title(kind).lowercase()}",
            "Decide antes cómo repartirla entre ahorro, metas y gustos.",
            AlertTone.INFO,
            action = "Planear", onTap = { onPlanExtra(kind) },
        )
    }
    if (unassignedCount > 0) {
        out += AppAlert(
            "sin-asignar-$unassignedCount-$today", "📥",
            if (unassignedCount == 1) "1 ingreso sin repartir" else "$unassignedCount ingresos sin repartir",
            "Decide a qué sobre o meta va esa plata.",
            AlertTone.INFO,
        )
    }
    insights.forEach { i ->
        out += AppAlert(
            "insight-${i.text.hashCode()}-$today", i.emoji, if (i.good) "Buena noticia" else "Para que sepas",
            i.text,
            if (i.good) AlertTone.BUENO else AlertTone.ATENCION,
        )
    }
    return out.sortedBy { it.tone.ordinal }
}
