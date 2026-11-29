package pe.platadiaria.ui.screens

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
import pe.platadiaria.ui.AmountText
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

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatTile(Icons.Rounded.SouthWest, "Entró", summary.incomeCents, Verde, VerdeSuave, Modifier.weight(1f))
            StatTile(Icons.Rounded.NorthEast, "Salió", summary.expenseCents, Rojo, RojoSuave, Modifier.weight(1f))
            StatTile(Icons.Rounded.Savings, "Guardé", summary.savedCents, Azul, AzulSuave, Modifier.weight(1f))
        }

        // Dona por categoría
        AppCard(Modifier.fillMaxWidth()) {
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
        AppCard(Modifier.fillMaxWidth()) {
            Text("Gasto por día", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(12.dp))
            val labels = if (tab == 0) listOf("L", "M", "M", "J", "V", "S", "D")
            else List(summary.dailyExpense.size) { i -> if ((i + 1) % 5 == 0 || i == 0) "${i + 1}" else "" }
            val todayIndex = ChronoUnit.DAYS.between(summary.start, today).toInt()
            DayBars(summary.dailyExpense, labels, highlight = todayIndex)
        }

        // Hábitos
        AppCard(Modifier.fillMaxWidth(), color = MoradoSuave) {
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
    Box(Modifier.fillMaxWidth().height(210.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(200.dp)) {
            val stroke = 30.dp.toPx()
            val inset = stroke / 2
            val arcSize = Size(size.width - stroke, size.height - stroke)
            val topLeft = Offset(inset, inset)
            if (total <= 0) {
                drawArc(Color(0xFFECEAF4), 0f, 360f, false, topLeft, arcSize, style = Stroke(stroke))
            } else {
                var start = -90f
                val gap = if (summary.expenseByCategory.size > 1) 2.5f else 0f
                summary.expenseByCategory.forEach { c ->
                    val sweep = 360f * c.cents / total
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
            AmountText(total, style = MaterialTheme.typography.headlineSmall)
            Text("gastado", style = MaterialTheme.typography.bodySmall)
        }
    }
}
