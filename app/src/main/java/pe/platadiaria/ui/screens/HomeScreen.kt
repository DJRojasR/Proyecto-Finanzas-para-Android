package pe.platadiaria.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import pe.platadiaria.data.AccountIds
import pe.platadiaria.data.MovementType
import pe.platadiaria.data.Profile
import pe.platadiaria.data.SettingsState
import pe.platadiaria.domain.Categories
import pe.platadiaria.domain.Dashboard
import pe.platadiaria.domain.ParsedMovement
import pe.platadiaria.domain.Profiles
import pe.platadiaria.domain.QuickParser
import pe.platadiaria.ui.AmountText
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
import pe.platadiaria.ui.SheetKind
import pe.platadiaria.ui.Styles
import pe.platadiaria.ui.corto
import pe.platadiaria.ui.fieldColors
import pe.platadiaria.ui.soles
import pe.platadiaria.ui.theme.Morado
import pe.platadiaria.ui.theme.MoradoDegradado
import pe.platadiaria.ui.theme.MoradoSuave
import pe.platadiaria.ui.theme.NocheClaro
import pe.platadiaria.ui.theme.NocheDegradado
import pe.platadiaria.ui.theme.Texto
import pe.platadiaria.ui.theme.TextoSuave
import pe.platadiaria.ui.theme.Verde

@Composable
fun HomeScreen(vm: FinanzasViewModel, nav: Nav) {
    val dash by vm.dashboard.collectAsState()
    val settings by vm.settings.collectAsState()
    val movements by vm.movements.collectAsState()
    val profile = settings.profile ?: Profile.ESTUDIANTE

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        item { Header(profile, nav) }
        item { HeroCard(dash, profile, onScheduleClick = { nav.openSheet(SheetKind.SCHEDULE) }) }

        val showSteps = !settings.firstStepsDismissed && (!settings.balancesSet || !settings.scheduleSet)
        if (showSteps) {
            item { FirstStepsCard(settings, profile, nav, onDismiss = vm::dismissFirstSteps) }
        }

        item { Wallets(dash, onClick = { nav.openSheet(SheetKind.BALANCES) }) }
        item { QuickTextCard(vm, profile) }

        item {
            Column {
                SectionTitle("¿En qué gastaste?")
                Spacer(Modifier.height(12.dp))
                val weekByCat = dash.week.expenseByCategory.associate { it.category to it.cents }
                CategoryGrid(
                    names = Profiles.expenseGrid(profile),
                    amounts = weekByCat,
                    onClick = { nav.quickAdd(QuickAddRequest(MovementType.GASTO, it)) },
                )
            }
        }

        item {
            Column {
                SectionTitle("¿Recibiste plata?")
                Spacer(Modifier.height(12.dp))
                Row(
                    Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Profiles.incomeGrid(profile).forEach { name ->
                        IncomeChip(name, onClick = { nav.quickAdd(QuickAddRequest(MovementType.INGRESO, name)) })
                    }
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
}

@Composable
private fun Header(profile: Profile, nav: Nav) {
    Row(
        Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(top = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text("Hola 👋", style = MaterialTheme.typography.bodyMedium, color = TextoSuave)
            Text("Tu plata de hoy", style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.height(6.dp))
            Badge(Profiles.shortName(profile), color = Morado, background = MoradoSuave)
        }
        CircleIconButton(Icons.Rounded.Lightbulb, "Próximamente", onClick = { nav.go(Screen.PROXIMAMENTE) }, tint = Morado)
        Spacer(Modifier.width(10.dp))
        CircleIconButton(Icons.Rounded.Settings, "Ajustes", onClick = { nav.go(Screen.AJUSTES) })
    }
}

/** Tarjeta oscura principal: la promesa de la app. */
@Composable
private fun HeroCard(dash: Dashboard, profile: Profile, onScheduleClick: () -> Unit) {
    val over = dash.remainingTodayCents < 0
    val white70 = Color.White.copy(alpha = 0.7f)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(NocheDegradado)
            .padding(20.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(if (over) "Hoy te pasaste" else "Hoy puedes gastar", color = white70, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            Badge(
                if (dash.daysLeft == 1) "1 día" else "${dash.daysLeft} días",
                color = Color.White,
                background = NocheClaro,
            )
        }
        Spacer(Modifier.height(6.dp))
        AmountText(
            if (over) -dash.remainingTodayCents else dash.remainingTodayCents,
            color = if (over) Color(0xFFFF8FA3) else Color.White,
        )
        Spacer(Modifier.height(14.dp))
        val fraction = if (dash.todayLimitCents <= 0) (if (dash.spentTodayCents > 0) 1f else 0f)
        else (dash.spentTodayCents.toFloat() / dash.todayLimitCents).coerceIn(0f, 1f)
        ProgressBar(
            fraction,
            height = 14.dp,
            track = NocheClaro,
            brush = if (over) Brush.horizontalGradient(listOf(Color(0xFFFF6B8B), Color(0xFFE5484D))) else MoradoDegradado,
        )
        Spacer(Modifier.height(8.dp))
        Row {
            Text("Gastaste ${soles(dash.spentTodayCents)}", color = white70, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
            Text("Límite de hoy ${soles(dash.todayLimitCents)}", color = Color.White, style = MaterialTheme.typography.bodySmall)
        }

        Spacer(Modifier.height(16.dp))
        Box(Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = 0.1f)))
        Spacer(Modifier.height(14.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Tienes", color = white70, style = MaterialTheme.typography.bodySmall)
                Text(soles(dash.totalAvailableCents), color = Color.White, style = MaterialTheme.typography.titleMedium)
            }
            Column(
                Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(onClick = onScheduleClick)
                    .padding(4.dp),
                horizontalAlignment = Alignment.End,
            ) {
                Text(Profiles.nextIncomeName(profile).replaceFirstChar { it.uppercase() }, color = white70, style = MaterialTheme.typography.bodySmall)
                val next = dash.nextIncome
                Text(
                    when {
                        dash.nextIncomeOutdated -> "Actualiza la fecha ›"
                        next != null -> next.corto()
                        else -> "Fin de mes ›"
                    },
                    color = Color.White,
                    style = MaterialTheme.typography.titleMedium,
                )
            }
        }
        if (dash.fixedPendingCents > 0) {
            Spacer(Modifier.height(8.dp))
            Text("Ya apartamos ${soles(dash.fixedPendingCents)} para tus pagos fijos.", color = white70, style = MaterialTheme.typography.bodySmall)
        }
        if (dash.fixedExceedsMoney) {
            Spacer(Modifier.height(4.dp))
            Text("Ojo: tus pagos fijos son más que tu dinero.", color = Color(0xFFFF8FA3), style = MaterialTheme.typography.bodySmall)
        }
    }
}

/** Configuración "de a poquito": en vez de un cuestionario al entrar. */
@Composable
private fun FirstStepsCard(settings: SettingsState, profile: Profile, nav: Nav, onDismiss: () -> Unit) {
    AppCard(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Primeros pasos", style = MaterialTheme.typography.titleMedium)
                Text("Dos datos y tu cálculo diario será exacto.", style = MaterialTheme.typography.bodySmall)
            }
            IconButton(onClick = onDismiss) { Icon(Icons.Rounded.Close, contentDescription = "Cerrar", tint = TextoSuave) }
        }
        Spacer(Modifier.height(8.dp))
        StepRow("¿Cuánto tienes ahora?", "Efectivo, Yape, Plin, banco", settings.balancesSet) { nav.openSheet(SheetKind.BALANCES) }
        StepRow(Profiles.nextIncomeQuestion(profile), "Para repartir tu plata en los días que faltan", settings.scheduleSet) { nav.openSheet(SheetKind.SCHEDULE) }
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

/** Billeteras: Efectivo, Yape, Plin, Banco. */
@Composable
private fun Wallets(dash: Dashboard, onClick: () -> Unit) {
    Column {
        Row(verticalAlignment = Alignment.Bottom) {
            Text("Mis billeteras", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
            Text(soles(dash.totalAvailableCents), style = MaterialTheme.typography.titleMedium)
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            AccountIds.ALL.forEach { id ->
                val look = Styles.account(id)
                Column(
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(20.dp))
                        .background(Brush.verticalGradient(listOf(look.color.copy(alpha = 0.10f), Color.White)))
                        .clickable(onClick = onClick)
                        .padding(vertical = 12.dp, horizontal = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        Modifier.size(38.dp).clip(CircleShape).background(look.color),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(look.icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(AccountIds.label(id), style = MaterialTheme.typography.labelMedium, color = TextoSuave)
                    Text(
                        soles(dash.balances[id] ?: 0L),
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/** Registro escribiendo: "menú 12, pasaje 2.50". */
@Composable
private fun QuickTextCard(vm: FinanzasViewModel, profile: Profile) {
    var input by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var pending by remember { mutableStateOf<List<ParsedMovement>>(emptyList()) }

    fun submit() {
        val parsed = QuickParser.parse(input)
        if (parsed.isEmpty()) error = "No encontré un monto. Prueba: \"menú 12\"."
        else { error = null; pending = parsed }
    }

    AppCard(Modifier.fillMaxWidth()) {
        Text("Escríbelo rápido", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = input,
            onValueChange = { input = it; error = null },
            placeholder = { Text(Profiles.quickHint(profile), color = TextoSuave) },
            isError = error != null,
            supportingText = { Text(error ?: "Puedes escribir varios, separados por coma o \"y\".") },
            shape = RoundedCornerShape(18.dp),
            colors = fieldColors(),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
            keyboardActions = KeyboardActions(onSend = { submit() }),
            trailingIcon = {
                Box(
                    Modifier
                        .padding(end = 6.dp)
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(MoradoDegradado)
                        .clickable { submit() },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Send, contentDescription = "Registrar", tint = Color.White, modifier = Modifier.size(18.dp))
                }
            },
            modifier = Modifier.fillMaxWidth(),
        )
    }

    if (pending.isNotEmpty()) {
        ConfirmParsedDialog(
            items = pending,
            onChange = { pending = it },
            onConfirm = { vm.saveParsed(pending); pending = emptyList(); input = "" },
            onDismiss = { pending = emptyList() },
        )
    }
}

/** Cuadrícula de categorías de colores (estilo del segundo ejemplo). */
@Composable
private fun CategoryGrid(names: List<String>, amounts: Map<String, Long>, onClick: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        names.chunked(4).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { name ->
                    val look = Styles.category(name)
                    Column(
                        Modifier
                            .weight(1f)
                            .height(98.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .background(Brush.linearGradient(listOf(look.color.copy(alpha = 0.82f), look.color)))
                            .clickable { onClick(name) }
                            .padding(10.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Box(
                            Modifier.size(32.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.25f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(look.icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                        Column {
                            Text(
                                if (name == Categories.OTROS_GASTOS) "Otros" else name,
                                color = Color.White,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                soles(amounts[name] ?: 0L),
                                color = Color.White.copy(alpha = 0.85f),
                                style = MaterialTheme.typography.labelSmall,
                            )
                        }
                    }
                }
                repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
        Text("Monto de esta semana en cada categoría", style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun IncomeChip(name: String, onClick: () -> Unit) {
    val look = Styles.category(name)
    Row(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(Color.White)
            .clickable(onClick = onClick)
            .padding(start = 6.dp, end = 14.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconTile(look, size = 32.dp)
        Spacer(Modifier.width(8.dp))
        Text(
            if (name == Categories.OTROS_INGRESOS) "Otro ingreso" else name,
            style = MaterialTheme.typography.labelLarge,
        )
    }
}

/** Confirmación del registro escrito. Toca cada chip para corregir. */
@Composable
private fun ConfirmParsedDialog(
    items: List<ParsedMovement>,
    onChange: (List<ParsedMovement>) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    fun update(i: Int, f: (ParsedMovement) -> ParsedMovement) {
        onChange(items.toMutableList().also { it[i] = f(it[i]) })
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        shape = RoundedCornerShape(28.dp),
        title = { Text(if (items.size == 1) "¿Guardo esto?" else "¿Guardo estos ${items.size}?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text("Toca un dato para cambiarlo.", style = MaterialTheme.typography.bodySmall)
                items.forEachIndexed { i, p ->
                    val look = Styles.category(p.category)
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconTile(look, size = 36.dp)
                            Spacer(Modifier.width(10.dp))
                            Text(p.description, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                (if (p.type == MovementType.INGRESO) "+" else "-") + soles(p.amountCents),
                                fontWeight = FontWeight.Bold,
                                color = if (p.type == MovementType.INGRESO) Verde else Texto,
                            )
                            IconButton(onClick = { onChange(items.filterIndexed { j, _ -> j != i }) }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Quitar", tint = TextoSuave)
                            }
                        }
                        Row(
                            Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            MiniChip(if (p.type == MovementType.INGRESO) "Ingreso" else "Gasto") {
                                update(i) {
                                    val t = if (it.type == MovementType.INGRESO) MovementType.GASTO else MovementType.INGRESO
                                    it.copy(type = t, category = Categories.defaultFor(t))
                                }
                            }
                            MiniChip(p.category) {
                                update(i) {
                                    val names = Categories.namesFor(it.type)
                                    it.copy(category = names[(names.indexOf(it.category) + 1) % names.size])
                                }
                            }
                            MiniChip(AccountIds.label(p.accountId)) {
                                update(i) {
                                    val ids = AccountIds.ALL
                                    it.copy(accountId = ids[(ids.indexOf(it.accountId) + 1) % ids.size])
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onConfirm, enabled = items.isNotEmpty()) { Text("Guardar") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}

@Composable
private fun MiniChip(text: String, onClick: () -> Unit) {
    Text(
        text,
        style = MaterialTheme.typography.labelMedium,
        color = Morado,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(MoradoSuave)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
    )
}
