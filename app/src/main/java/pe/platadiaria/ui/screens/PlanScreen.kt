package pe.platadiaria.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import pe.platadiaria.data.Profile
import pe.platadiaria.domain.Calculator
import pe.platadiaria.domain.Categories
import pe.platadiaria.domain.Money
import pe.platadiaria.domain.PlanFreq
import pe.platadiaria.domain.PlanItem
import pe.platadiaria.domain.Profiles
import pe.platadiaria.domain.SpendingPlan
import pe.platadiaria.ui.AnimatedAmountText
import pe.platadiaria.ui.FinanzasViewModel
import pe.platadiaria.ui.IconTile
import pe.platadiaria.ui.MoneyField
import pe.platadiaria.ui.PrimaryButton
import pe.platadiaria.ui.SelectChip
import pe.platadiaria.ui.Styles
import pe.platadiaria.ui.entrance
import pe.platadiaria.ui.rememberEntranceState
import pe.platadiaria.ui.soles
import pe.platadiaria.ui.theme.Borde
import pe.platadiaria.ui.theme.Morado
import pe.platadiaria.ui.theme.MoradoSuave
import pe.platadiaria.ui.theme.Noche
import pe.platadiaria.ui.theme.Rojo
import pe.platadiaria.ui.theme.Tarjeta
import pe.platadiaria.ui.theme.TextoSuave
import pe.platadiaria.ui.theme.Verde
import java.time.LocalDate

/** Lo que el usuario está escribiendo para una categoría (antes de guardar). */
private data class PlanDraft(val amount: String = "", val freq: PlanFreq, val days: Int)

private val dayNames = listOf("", "solo lunes", "lun y mar", "lun a mié", "lun a jue", "lun a vie", "lun a sáb", "todos los días")

/**
 * Formulario "Mi plan de gastos": cuánto sueles gastar en cada cosa y cada cuánto.
 * Al guardar: calcula cuánto sería al mes, lo compara con lo que recibes y (opcional) lo usa como presupuesto.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlanSheet(vm: FinanzasViewModel, onDismiss: () -> Unit, onSaved: (String) -> Unit) {
    val settings by vm.settings.collectAsState()
    val movements by vm.movements.collectAsState()
    val profile = settings.profile ?: Profile.ESTUDIANTE
    val enter = rememberEntranceState()

    // Categorías del perfil + Viajes; las demás se pueden sumar con "Agregar otra".
    val main = (Profiles.expenseGrid(profile).filter { it != Categories.OTROS_GASTOS } + "Viajes").distinct()
    val extraCats = Categories.expenseNames.filter { it !in main }

    val drafts = remember {
        mutableStateMapOf<String, PlanDraft>().apply {
            settings.plan.forEach { put(it.category, PlanDraft(Money.toInput(it.amountCents), it.freq, it.daysPerWeek)) }
        }
    }
    val shown = remember { mutableStateMapOf<String, Boolean>().apply { (main + settings.plan.map { it.category }).forEach { put(it, true) } } }
    var expanded by remember { mutableStateOf<String?>(null) }
    var asBudget by remember { mutableStateOf(true) }

    val items: List<PlanItem> = drafts.mapNotNull { (cat, d) ->
        val c = Money.parseCents(d.amount) ?: 0L
        if (c > 0) PlanItem(cat, c, d.freq, d.days) else null
    }
    val monthlyTotal = SpendingPlan.monthlyTotal(items)

    // Lo que recibe al mes (aprox.): sueldo, o lo que recibió el mes pasado, o este mes.
    val today = LocalDate.now()
    val income = remember(movements, settings.salaryCents) {
        val salary = if (profile == Profile.SUELDO) Calculator.monthlySalary(settings) else 0L
        if (salary > 0) salary
        else Calculator.month(movements, today.minusMonths(1), today).incomeCents
            .takeIf { it > 0 } ?: Calculator.month(movements, today, today).incomeCents
    }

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
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("Mi plan de gastos", style = MaterialTheme.typography.titleLarge, modifier = Modifier.entrance(enter, 0))
            Text(
                "¿Cuánto sueles gastar en cada cosa? Con esto armamos tu presupuesto y cada noche te contamos cómo te fue.",
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.entrance(enter, 0),
            )

            (main + extraCats).filter { shown[it] == true }.forEachIndexed { i, cat ->
                val draft = drafts[cat] ?: PlanDraft(freq = SpendingPlan.defaultFreq(cat), days = SpendingPlan.defaultDays(cat))
                Box(Modifier.entrance(enter, 1 + i)) {
                    PlanRow(
                        category = cat,
                        draft = draft,
                        expanded = expanded == cat,
                        onToggle = { expanded = if (expanded == cat) null else cat },
                        onChange = { drafts[cat] = it },
                    )
                }
            }

            val hidden = extraCats.filter { shown[it] != true }
            if (hidden.isNotEmpty()) {
                Text("Agregar otra", style = MaterialTheme.typography.titleSmall, color = TextoSuave)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    hidden.forEach { c ->
                        SelectChip(
                            if (c == Categories.OTROS_GASTOS) "Otros" else c,
                            selected = false,
                            onClick = { shown[c] = true; expanded = c },
                            look = Styles.category(c),
                        )
                    }
                }
            }

            // Resumen
            Spacer(Modifier.height(6.dp))
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(Noche)
                    .padding(18.dp)
                    .animateContentSize(),
            ) {
                Text("Al mes gastarías", color = Color.White.copy(alpha = 0.7f), style = MaterialTheme.typography.titleSmall)
                AnimatedAmountText(monthlyTotal, color = Color.White, style = MaterialTheme.typography.headlineMedium, durationMillis = 500)
                if (income > 0 && monthlyTotal > 0) {
                    val left = income - monthlyTotal
                    Spacer(Modifier.height(6.dp))
                    Text(
                        if (left >= 0) "Recibes aprox. ${soles(income)} → te quedarían ${soles(left)} para ahorrar 💪"
                        else "Gastarías ${soles(-left)} más de lo que recibes (${soles(income)}). Revisa dónde bajar.",
                        color = if (left >= 0) Color(0xFF7EE2B0) else Color(0xFFFF9BAA),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Usarlo como presupuesto mensual", style = MaterialTheme.typography.titleSmall)
                    Text("Pone un límite a cada categoría y te avisa al 80 %.", style = MaterialTheme.typography.bodySmall)
                }
                Switch(checked = asBudget, onCheckedChange = { asBudget = it })
            }

            PrimaryButton(
                text = "Guardar mi plan",
                enabled = items.isNotEmpty(),
                onClick = {
                    vm.setPlan(items, asBudget)
                    onSaved("Plan guardado · ${soles(monthlyTotal)} al mes")
                    onDismiss()
                },
            )
            if (settings.plan.isNotEmpty()) {
                TextButton(onClick = { vm.setPlan(emptyList(), false); onSaved("Plan borrado"); onDismiss() }, modifier = Modifier.fillMaxWidth()) {
                    Text("Borrar mi plan", color = Rojo)
                }
            }
        }
    }
}

/** Una categoría del plan: se toca para abrirla y poner monto, frecuencia y días. */
@Composable
private fun PlanRow(
    category: String,
    draft: PlanDraft,
    expanded: Boolean,
    onToggle: () -> Unit,
    onChange: (PlanDraft) -> Unit,
) {
    val look = Styles.category(category)
    val cents = Money.parseCents(draft.amount) ?: 0L
    val monthly = SpendingPlan.monthly(PlanItem(category, cents, draft.freq, draft.days))
    val arrow by animateFloatAsState(if (expanded) 180f else 0f, tween(250), label = "arrow")
    val shape = RoundedCornerShape(20.dp)

    Column(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (expanded) MoradoSuave.copy(alpha = 0.5f) else Tarjeta)
            .border(1.dp, if (expanded) Morado.copy(alpha = 0.4f) else Borde, shape),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggle)
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconTile(look, size = 42.dp, solid = cents > 0)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(if (category == Categories.OTROS_GASTOS) "Otros" else category, style = MaterialTheme.typography.titleSmall)
                Text(
                    if (cents > 0) "${soles(cents)} ${SpendingPlan.freqLabel(draft.freq)}" +
                        (if (draft.freq == PlanFreq.DIA && draft.days < 7) " (${dayNames[draft.days]})" else "") +
                        " · ${soles(monthly)} al mes"
                    else "Toca para agregar",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (cents > 0) Verde else TextoSuave,
                    fontWeight = if (cents > 0) FontWeight.Medium else FontWeight.Normal,
                )
            }
            Icon(
                Icons.Rounded.KeyboardArrowDown,
                contentDescription = null,
                tint = TextoSuave,
                modifier = Modifier.graphicsLayer { rotationZ = arrow },
            )
        }

        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(tween(280)) + fadeIn(),
            exit = shrinkVertically(tween(220)) + fadeOut(),
        ) {
            Column(Modifier.padding(start = 12.dp, end = 12.dp, bottom = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                MoneyField(
                    value = draft.amount,
                    onValueChange = { onChange(draft.copy(amount = it)) },
                    label = when (category) {
                        "Comida" -> "¿Cuánto gastas en comida?"
                        "Transporte" -> "¿Cuánto en pasajes?"
                        "Viajes" -> "¿Cuánto separas para viajes?"
                        "Servicios" -> "¿Cuánto pagas de servicios?"
                        else -> "¿Cuánto gastas?"
                    },
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PlanFreq.entries.forEach { f ->
                        SelectChip(
                            when (f) { PlanFreq.DIA -> "Al día"; PlanFreq.SEMANA -> "A la semana"; PlanFreq.MES -> "Al mes" },
                            selected = draft.freq == f,
                            onClick = { onChange(draft.copy(freq = f)) },
                        )
                    }
                }
                AnimatedVisibility(visible = draft.freq == PlanFreq.DIA) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("¿Cuántos días a la semana? · ${dayNames[draft.days]}", style = MaterialTheme.typography.bodySmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            (1..7).forEach { d ->
                                val sel = d == draft.days
                                Box(
                                    Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(if (sel) Morado else Tarjeta)
                                        .border(1.dp, if (sel) Morado else Borde, CircleShape)
                                        .clickable { onChange(draft.copy(days = d)) },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text("$d", color = if (sel) Color.White else MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }
                }
                if (cents > 0) {
                    TextButton(onClick = { onChange(draft.copy(amount = "")) }) { Text("Quitar del plan", color = Rojo) }
                }
            }
        }
    }
}
