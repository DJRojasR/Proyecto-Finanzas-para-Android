package pe.platadiaria.ui.screens

import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import pe.platadiaria.data.Profile
import pe.platadiaria.domain.BudgetLine
import pe.platadiaria.domain.Categories
import pe.platadiaria.domain.Money
import pe.platadiaria.domain.Profiles
import pe.platadiaria.ui.MoneyField
import pe.platadiaria.ui.PrimaryButton
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.NorthEast
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.SouthWest
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import pe.platadiaria.domain.Calculator
import pe.platadiaria.domain.PeriodSummary
import pe.platadiaria.ui.AnimatedAmountText
import pe.platadiaria.ui.entrance
import pe.platadiaria.ui.rememberEntranceState
import pe.platadiaria.ui.rememberGrow
import pe.platadiaria.ui.AppCard
import pe.platadiaria.ui.Badge
import pe.platadiaria.ui.DayBars
import pe.platadiaria.ui.FinanzasViewModel
import pe.platadiaria.ui.IconTile
import pe.platadiaria.ui.Nav
import pe.platadiaria.ui.PillTabs
import pe.platadiaria.ui.ProgressBar
import pe.platadiaria.ui.Styles
import pe.platadiaria.ui.corto
import pe.platadiaria.ui.mesAnio
import pe.platadiaria.ui.soles
import pe.platadiaria.ui.theme.Azul
import pe.platadiaria.ui.theme.AzulSuave
import pe.platadiaria.ui.theme.Morado
import pe.platadiaria.ui.theme.MoradoSuave
import pe.platadiaria.ui.theme.Rojo
import pe.platadiaria.ui.theme.RojoSuave
import pe.platadiaria.ui.theme.Texto
import pe.platadiaria.ui.theme.TextoSuave
import pe.platadiaria.ui.theme.Verde
import pe.platadiaria.ui.theme.VerdeSuave
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** Análisis: semana o mes, con dona por categoría, barras por día y frases de hábitos. */
@Composable
fun AnalyticsScreen(vm: FinanzasViewModel, nav: Nav) {
    val movements by vm.movements.collectAsState()
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val today = LocalDate.now()
    val summary: PeriodSummary = if (tab == 0) Calculator.week(movements, today) else Calculator.month(movements, today, today)
    val enter = rememberEntranceState()
    val settings by vm.settings.collectAsState()
    val thisMonth = remember(movements) { Calculator.month(movements, today, today) }
    var editingBudgets by remember { mutableStateOf(false) }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("Análisis", style = MaterialTheme.typography.headlineSmall)
        PillTabs(listOf("Esta semana", "Este mes"), tab, { tab = it }, Modifier.fillMaxWidth())
        Text(
            if (tab == 0) "${summary.start.corto()} – ${summary.end.minusDays(1).corto()}" else summary.start.mesAnio(),
            style = MaterialTheme.typography.bodySmall,
        )

        Row(Modifier.entrance(enter, 0), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatTile(Icons.Rounded.SouthWest, "Entró", summary.incomeCents, Verde, VerdeSuave, Modifier.weight(1f))
            StatTile(Icons.Rounded.NorthEast, "Salió", summary.expenseCents, Rojo, RojoSuave, Modifier.weight(1f))
            StatTile(Icons.Rounded.Savings, "Guardé", summary.savedCents, Azul, AzulSuave, Modifier.weight(1f))
        }

        // Presupuesto mensual por categoría
        Box(Modifier.entrance(enter, 1)) {
            BudgetCard(
                lines = Calculator.budgetLines(settings.budgets, thisMonth),
                onEdit = { editingBudgets = true },
            )
        }

        // Dona por categoría
        AppCard(Modifier.entrance(enter, 1).fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("¿En qué se fue?", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                summary.changeVsPrevious?.let { pct ->
                    Badge(
                        (if (pct > 0) "↑ $pct%" else "↓ ${-pct}%") + (if (tab == 0) " vs sem. pasada" else " vs mes pasado"),
                        color = if (pct > 0) Rojo else Verde,
                        background = if (pct > 0) RojoSuave else VerdeSuave,
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            Donut(summary)
            Spacer(Modifier.height(16.dp))
            if (summary.expenseByCategory.isEmpty()) {
                Text("Cuando registres gastos verás aquí en qué se va tu plata.", style = MaterialTheme.typography.bodySmall)
            }
            val total = summary.expenseCents.coerceAtLeast(1L)
            summary.expenseByCategory.forEach { c ->
                val look = Styles.category(c.category)
                val pct = (c.cents * 100 / total).toInt()
                Row(Modifier.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconTile(look, size = 40.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Row {
                            Text(c.category, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                            Text(soles(c.cents), style = MaterialTheme.typography.titleSmall)
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            ProgressBar(
                                c.cents.toFloat() / total,
                                Modifier.weight(1f),
                                height = 6.dp,
                                brush = androidx.compose.ui.graphics.SolidColor(look.color),
                            )
                            Text("$pct%", style = MaterialTheme.typography.labelSmall, color = TextoSuave, modifier = Modifier.width(40.dp), textAlign = TextAlign.End)
                        }
                    }
                }
            }
        }

        // Barras por día
        AppCard(Modifier.entrance(enter, 2).fillMaxWidth()) {
            Text("Gasto por día", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(12.dp))
            val labels = if (tab == 0) listOf("L", "M", "M", "J", "V", "S", "D")
            else List(summary.dailyExpense.size) { i -> if ((i + 1) % 5 == 0 || i == 0) "${i + 1}" else "" }
            val todayIndex = ChronoUnit.DAYS.between(summary.start, today).toInt()
            DayBars(summary.dailyExpense, labels, highlight = todayIndex)
        }

        // Hábitos
        AppCard(Modifier.entrance(enter, 3).fillMaxWidth(), color = MoradoSuave) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = Morado)
                Spacer(Modifier.width(8.dp))
                Text("Lo que dice tu plata", style = MaterialTheme.typography.titleMedium, color = Morado)
            }
            Spacer(Modifier.height(8.dp))
            summary.messages.forEach {
                Text("• $it", style = MaterialTheme.typography.bodyMedium, color = Texto, modifier = Modifier.padding(vertical = 3.dp))
            }
        }
    }

    if (editingBudgets) {
        BudgetSheet(vm = vm, lastMonth = remember(movements) { Calculator.month(movements, today.minusMonths(1), today) }, onDismiss = { editingBudgets = false }, onSaved = { nav.toast("Presupuesto guardado") })
    }
}


@Composable
private fun StatTile(icon: ImageVector, label: String, cents: Long, color: Color, bg: Color, modifier: Modifier = Modifier) {
    Column(
        modifier
            .clip(RoundedCornerShape(22.dp))
            .background(bg)
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.size(30.dp).clip(CircleShape).background(color), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
        }
        Spacer(Modifier.height(6.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, color = color)
        Text(soles(cents), style = MaterialTheme.typography.titleSmall, maxLines = 1)
    }
}

/** Gráfico de dona con el total al centro. */
@Composable
private fun Donut(summary: PeriodSummary) {
    val total = summary.expenseCents
    // La dona se "dibuja" girando cada vez que cambian los datos o el periodo.
    val grow = rememberGrow(summary.start to total, durationMillis = 1100)
    Box(Modifier.fillMaxWidth().height(210.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(200.dp)) {
            val stroke = 30.dp.toPx()
            val inset = stroke / 2
            val arcSize = Size(size.width - stroke, size.height - stroke)
            val topLeft = Offset(inset, inset)
            if (total <= 0) {
                drawArc(Color(0xFFECEAF4), 0f, 360f, false, topLeft, arcSize, style = Stroke(stroke))
            } else {
                drawArc(Color(0xFFECEAF4), 0f, 360f, false, topLeft, arcSize, style = Stroke(stroke))
                var start = -90f
                val gap = if (summary.expenseByCategory.size > 1) 2.5f else 0f
                summary.expenseByCategory.forEach { c ->
                    val sweep = 360f * c.cents / total * grow
                    drawArc(
                        color = Styles.category(c.category).color,
                        startAngle = start + gap / 2,
                        sweepAngle = (sweep - gap).coerceAtLeast(0.5f),
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(stroke, cap = StrokeCap.Butt),
                    )
                    start += sweep
                }
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            AnimatedAmountText(total, style = MaterialTheme.typography.headlineSmall)
            Text("gastado", style = MaterialTheme.typography.bodySmall)
        }
    }
}

/** "Presupuesto del mes": cuánto llevas de cada límite, con colores que avisan. */
@Composable
private fun BudgetCard(lines: List<BudgetLine>, onEdit: () -> Unit) {
    AppCard(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Presupuesto del mes", style = MaterialTheme.typography.titleMedium)
                Text(
                    if (lines.isEmpty()) "Ponle un límite a lo que más gastas" else "Te avisamos al 80 % y si te pasas",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            TextButton(onClick = onEdit) { Text(if (lines.isEmpty()) "Crear" else "Editar") }
        }
        lines.forEach { b ->
            val look = Styles.category(b.category)
            val color = when {
                b.over -> Rojo
                b.percent >= 80 -> Color(0xFFE09A00)
                else -> Verde
            }
            Row(Modifier.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconTile(look, size = 40.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Row {
                        Text(b.category, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                        Text("${soles(b.spentCents)} de ${soles(b.limitCents)}", style = MaterialTheme.typography.labelMedium, color = TextoSuave)
                    }
                    Spacer(Modifier.height(6.dp))
                    ProgressBar(b.fraction.coerceAtMost(1f), height = 8.dp, brush = androidx.compose.ui.graphics.SolidColor(color))
                    Spacer(Modifier.height(4.dp))
                    Text(
                        if (b.over) "Te pasaste ${soles(-b.leftCents)}" else "Te quedan ${soles(b.leftCents)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = color,
                    )
                }
            }
        }
    }
}

/** Editar los límites: una fila por categoría de gasto, con lo que gastaste el mes pasado como guía. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BudgetSheet(vm: FinanzasViewModel, lastMonth: PeriodSummary, onDismiss: () -> Unit, onSaved: () -> Unit) {
    val settings by vm.settings.collectAsState()
    val profile = settings.profile ?: Profile.ESTUDIANTE
    val main = Profiles.expenseGrid(profile, settings.expenseOrder)
    val all = main + Categories.expenseNames.filter { it !in main }
    val last = lastMonth.expenseByCategory.associate { it.category to it.cents }
    val values = remember {
        mutableStateMapOf<String, String>().apply {
            settings.budgets.forEach { (k, v) -> put(k, Money.toInput(v)) }
        }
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
            Text("Presupuesto mensual", style = MaterialTheme.typography.titleLarge)
            Text("Pon un límite solo a lo que quieras controlar. Deja en blanco el resto.", style = MaterialTheme.typography.bodySmall)
            all.forEach { cat ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconTile(Styles.category(cat), size = 40.dp)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(if (cat == Categories.OTROS_GASTOS) "Otros" else cat, style = MaterialTheme.typography.titleSmall)
                        Text(
                            last[cat]?.let { "Mes pasado: ${soles(it)}" } ?: "Mes pasado: S/ 0",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    MoneyField(
                        value = values[cat] ?: "",
                        onValueChange = { values[cat] = it },
                        label = "Límite",
                        modifier = Modifier.width(140.dp),
                    )
                }
            }
            PrimaryButton(
                text = "Guardar presupuesto",
                onClick = {
                    vm.setBudgets(values.mapValues { Money.parseCents(it.value) ?: 0L }.filterValues { it > 0 })
                    onSaved()
                    onDismiss()
                },
            )
        }
    }
}
