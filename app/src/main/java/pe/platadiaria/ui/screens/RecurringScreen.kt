package pe.platadiaria.ui.screens

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Remove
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import pe.platadiaria.data.AccountIds
import pe.platadiaria.data.Profile
import pe.platadiaria.data.RecurringPayment
import pe.platadiaria.domain.Categories
import pe.platadiaria.domain.DueStatus
import pe.platadiaria.domain.Money
import pe.platadiaria.domain.Recurring
import pe.platadiaria.ui.AccountSelector
import pe.platadiaria.ui.AnimatedAmountText
import pe.platadiaria.ui.AppCard
import pe.platadiaria.ui.DayOfMonthPicker
import pe.platadiaria.ui.accountName
import pe.platadiaria.ui.FinanzasViewModel
import pe.platadiaria.ui.IconTile
import pe.platadiaria.ui.MoneyField
import pe.platadiaria.ui.Nav
import pe.platadiaria.ui.PillTabs
import pe.platadiaria.ui.PrimaryButton
import pe.platadiaria.ui.SectionTitle
import pe.platadiaria.ui.SelectChip
import pe.platadiaria.ui.Styles
import pe.platadiaria.ui.entrance
import pe.platadiaria.ui.fieldColors
import pe.platadiaria.ui.pressScale
import pe.platadiaria.ui.rememberEntranceState
import pe.platadiaria.ui.soles
import pe.platadiaria.ui.theme.Morado
import pe.platadiaria.ui.theme.MoradoDegradado
import pe.platadiaria.ui.theme.MoradoSuave
import pe.platadiaria.ui.theme.NocheDegradado
import pe.platadiaria.ui.theme.Rojo
import pe.platadiaria.ui.theme.TextoSuave
import pe.platadiaria.ui.theme.Verde
import java.time.LocalDate

/** Ideas de pagos fijos según el perfil (nombre, categoría). */
private fun suggestions(p: Profile): List<Pair<String, String>> = when (p) {
    Profile.ESTUDIANTE -> listOf("Pensión" to "Estudios", "Recarga" to "Servicios", "Spotify" to "Entretenimiento", "Cuota del celular" to "Personal")
    Profile.SUELDO -> listOf("Alquiler" to "Alquiler", "Luz" to "Servicios", "Internet" to "Servicios", "Netflix" to "Entretenimiento", "Cuota del banco" to "Casa y familia")
    Profile.INDEPENDIENTE -> listOf("Alquiler" to "Alquiler", "Internet" to "Servicios", "Software" to "Trabajo", "Seguro" to "Salud")
}

/** Pestaña "Pagos fijos" dentro de Metas. */
@Composable
fun RecurringContent(vm: FinanzasViewModel, nav: Nav) {
    val list by vm.recurring.collectAsState()
    val dash by vm.dashboard.collectAsState()
    val settings by vm.settings.collectAsState()
    val profile = settings.profile ?: Profile.ESTUDIANTE
    val today = LocalDate.now()
    val enter = rememberEntranceState()

    // null = cerrado; RecurringPayment con id 0 = nuevo
    var editing by remember { mutableStateOf<RecurringPayment?>(null) }
    fun newPayment(name: String = "", category: String = Categories.OTROS_GASTOS) = RecurringPayment(
        name = name,
        category = category,
        amountCents = 0,
        dayOfMonth = today.dayOfMonth,
        accountId = vm.defaultAccountId(),
        createdAt = System.currentTimeMillis(),
    )

    val active = list.filter { it.active }.sortedBy { Recurring.nextDue(it, today) }
    val finished = list.filter { !it.active }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        // Resumen
        Column(
            Modifier
                .entrance(enter, 0)
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(NocheDegradado)
                .padding(20.dp),
        ) {
            Text("Pagas cada mes", color = Color.White.copy(alpha = 0.7f), style = MaterialTheme.typography.titleMedium)
            AnimatedAmountText(Recurring.monthlyTotal(list), color = Color.White)
            Spacer(Modifier.height(8.dp))
            Text(
                if (dash.recurringPendingCents > 0) "Ya apartamos ${soles(dash.recurringPendingCents)} de lo que vence antes de tu próxima plata."
                else "Nada pendiente antes de tu próxima plata. 👌",
                color = Color.White.copy(alpha = 0.7f),
                style = MaterialTheme.typography.bodySmall,
            )
        }

        Box(Modifier.entrance(enter, 1)) {
            SectionTitle("Mis pagos fijos", action = "+ Nuevo", onAction = { editing = newPayment() })
        }

        if (active.isEmpty()) {
            AppCard(Modifier.entrance(enter, 2).fillMaxWidth()) {
                Text("¿Qué pagas todos los meses?", style = MaterialTheme.typography.titleSmall)
                Text(
                    "Agrégalos y los apartamos solos de tu \"Hoy puedes gastar\". Te avisamos cuando estén por vencer.",
                    style = MaterialTheme.typography.bodySmall,
                )
                Spacer(Modifier.height(12.dp))
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val fromQuiz = settings.quizAnswers["t_fijos"].orEmpty().split(",").filter { it.isNotBlank() }
                        .map { it to quizCategory(it) }
                    (fromQuiz + suggestions(profile)).distinctBy { it.first }.forEach { (name, cat) ->
                        SelectChip(name, selected = false, onClick = { editing = newPayment(name, cat) }, look = Styles.category(cat))
                    }
                }
            }
        }

        active.forEachIndexed { i, r ->
            Box(Modifier.entrance(enter, 2 + i)) {
                RecurringRow(
                    r = r,
                    today = today,
                    onClick = { editing = r },
                    onPay = { nav.toast(vm.payRecurring(r)) },
                )
            }
        }

        if (finished.isNotEmpty()) {
            Text("Terminados 🎉", style = MaterialTheme.typography.titleMedium, color = Verde)
            finished.forEach { r ->
                RecurringRow(r = r, today = today, onClick = { editing = r }, onPay = null)
            }
        }
    }

    editing?.let { r ->
        RecurringSheet(
            initial = r,
            onDismiss = { editing = null },
            onSave = {
                vm.saveRecurring(it)
                nav.toast(if (r.id == 0L) "Pago fijo agregado: ${it.name}" else "Cambios guardados")
                editing = null
            },
            onDelete = {
                vm.deleteRecurring(r)
                nav.toast("${r.name} eliminado")
                editing = null
            },
        )
    }
}

@Composable
private fun RecurringRow(r: RecurringPayment, today: LocalDate, onClick: () -> Unit, onPay: (() -> Unit)?) {
    val status = if (r.active) Recurring.status(r, today) else DueStatus.PAGADO
    val due = Recurring.nextDue(r, today)
    AppCard(Modifier.fillMaxWidth(), onClick = onClick, padding = 14.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconTile(Styles.category(r.category), size = 46.dp, solid = r.active)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(r.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    if (!r.active) "Pagado por completo" else dueText(status, due, today),
                    style = MaterialTheme.typography.bodySmall,
                    color = when (status) {
                        DueStatus.VENCIDO -> Rojo
                        DueStatus.PAGADO -> Verde
                        else -> TextoSuave
                    },
                )
                val accName = accountName(r.accountId)
                val extra = buildList {
                    add("Día ${r.dayOfMonth}")
                    add(accName)
                    r.remainingInstallments?.let { if (r.active) add(if (it == 1) "última cuota" else "faltan $it cuotas") }
                }
                Text(extra.joinToString(" · "), style = MaterialTheme.typography.bodySmall)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(soles(r.amountCents), style = MaterialTheme.typography.titleSmall)
                if (onPay != null && status != DueStatus.PAGADO) {
                    Spacer(Modifier.height(6.dp))
                    val interaction = remember { MutableInteractionSource() }
                    Text(
                        "Pagar",
                        color = Color.White,
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier
                            .pressScale(interaction)
                            .clip(RoundedCornerShape(50))
                            .background(MoradoDegradado)
                            .clickable(interactionSource = interaction, indication = LocalIndication.current, onClick = onPay)
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                    )
                }
            }
        }
    }
}

/** Crear o editar un pago fijo. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RecurringSheet(
    initial: RecurringPayment,
    onDismiss: () -> Unit,
    onSave: (RecurringPayment) -> Unit,
    onDelete: () -> Unit,
) {
    val isNew = initial.id == 0L
    val today = LocalDate.now()
    var name by remember { mutableStateOf(initial.name) }
    var amount by remember { mutableStateOf(if (initial.amountCents > 0) Money.toInput(initial.amountCents) else "") }
    var category by remember { mutableStateOf(initial.category) }
    var day by remember { mutableIntStateOf(initial.dayOfMonth) }
    var account by remember { mutableStateOf(initial.accountId) }
    var inInstallments by remember { mutableStateOf(initial.remainingInstallments != null) }
    var installments by remember { mutableIntStateOf(initial.remainingInstallments?.takeIf { it > 0 } ?: 6) }
    // Solo al crear: ¿ya pagaste el de este mes? (por defecto sí, si el día ya pasó)
    var paidThisMonth by remember { mutableStateOf(day < today.dayOfMonth) }

    val cents = Money.parseCents(amount) ?: 0L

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
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconTile(Styles.category(category), size = 48.dp, solid = true)
                Spacer(Modifier.width(12.dp))
                Text(if (isNew) "Nuevo pago fijo" else "Editar pago fijo", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                if (!isNew) {
                    IconButton(onClick = onDelete) { Icon(Icons.Rounded.Delete, contentDescription = "Eliminar", tint = Rojo) }
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("¿Qué pagas?") },
                placeholder = { Text("Ej: Alquiler, Netflix, cuota del celular") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = fieldColors(),
                modifier = Modifier.fillMaxWidth(),
            )

            PillTabs(
                options = listOf("Todos los meses", "En cuotas"),
                selected = if (inInstallments) 1 else 0,
                onSelect = { inInstallments = it == 1 },
                modifier = Modifier.fillMaxWidth(),
            )
            if (inInstallments) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Cuotas que faltan", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                    RoundStep(Icons.Rounded.Remove) { installments = (installments - 1).coerceAtLeast(1) }
                    Text("$installments", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(horizontal = 16.dp))
                    RoundStep(Icons.Rounded.Add) { installments = (installments + 1).coerceAtMost(60) }
                }
                Text(
                    "Como una deuda: al pagar la última cuota, se termina sola. 🎉",
                    style = MaterialTheme.typography.bodySmall,
                )
            }

            MoneyField(value = amount, onValueChange = { amount = it }, label = if (inInstallments) "Monto de cada cuota" else "Monto al mes")

            Text("Categoría", style = MaterialTheme.typography.titleSmall)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Categories.expenseNames.forEach { c ->
                    SelectChip(
                        if (c == Categories.OTROS_GASTOS) "Otros" else c,
                        selected = c == category,
                        onClick = { category = c },
                        look = Styles.category(c),
                    )
                }
            }

            Text("¿Qué día vence cada mes?", style = MaterialTheme.typography.titleSmall)
            DayOfMonthPicker(day = day, onDay = { day = it })

            Text("¿Con qué lo pagas?", style = MaterialTheme.typography.titleSmall)
            AccountSelector(selected = account, onSelect = { account = it })

            if (isNew) {
                Text("¿Ya pagaste el de este mes?", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SelectChip("Sí, ya lo pagué", selected = paidThisMonth, onClick = { paidThisMonth = true })
                    SelectChip("Todavía no", selected = !paidThisMonth, onClick = { paidThisMonth = false })
                }
            }

            PrimaryButton(
                text = if (isNew) "Agregar pago fijo" else "Guardar cambios",
                enabled = name.isNotBlank() && cents > 0,
                onClick = {
                    val left = if (inInstallments) installments else null
                    onSave(
                        initial.copy(
                            name = name.trim(),
                            category = category,
                            amountCents = cents,
                            dayOfMonth = day,
                            accountId = account,
                            remainingInstallments = left,
                            active = left == null || left > 0,
                            lastPaidMonth = if (isNew) Recurring.initialLastPaid(paidThisMonth, today) else initial.lastPaidMonth,
                        ),
                    )
                },
            )
        }
    }
}

@Composable
private fun RoundStep(icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    Box(
        Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(MoradoSuave)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = Morado)
    }
}

/** Categoría para los pagos fijos marcados en el cuestionario. */
private fun quizCategory(name: String): String = when (name) {
    "Alquiler" -> "Alquiler"
    "Luz", "Agua", "Internet", "Celular" -> "Servicios"
    "Streaming", "Gimnasio" -> "Entretenimiento"
    "Préstamo" -> "Casa y familia"
    else -> Categories.OTROS_GASTOS
}
