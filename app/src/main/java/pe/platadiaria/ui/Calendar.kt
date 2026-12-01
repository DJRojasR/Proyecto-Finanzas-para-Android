package pe.platadiaria.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import pe.platadiaria.ui.theme.Borde
import pe.platadiaria.ui.theme.Morado
import pe.platadiaria.ui.theme.Tarjeta
import pe.platadiaria.ui.theme.Texto
import pe.platadiaria.ui.theme.TextoSuave
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter

private val weekDays = listOf("L", "M", "M", "J", "V", "S", "D")
private val monthTitle = DateTimeFormatter.ofPattern("MMMM yyyy", LocalePe)

/**
 * Calendario de un mes (semana de lunes a domingo).
 * Las flechas cambian de mes con una animación de deslizamiento.
 *
 * @param isSelected qué días se marcan en morado
 * @param isEnabled  qué días se pueden tocar (los demás se ven en gris)
 */
@Composable
fun MonthCalendar(
    initialMonth: YearMonth,
    isSelected: (LocalDate) -> Boolean,
    onPick: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
    isEnabled: (LocalDate) -> Boolean = { true },
    minMonth: YearMonth? = null,
) {
    var month by remember { mutableStateOf(initialMonth) }
    var forward by remember { mutableStateOf(true) }
    val today = LocalDate.now()

    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(Tarjeta)
            .border(1.dp, Borde, RoundedCornerShape(22.dp))
            .padding(12.dp),
    ) {
        // Mes y flechas
        Row(verticalAlignment = Alignment.CenterVertically) {
            val canGoBack = minMonth == null || month.isAfter(minMonth)
            IconButton(onClick = { forward = false; month = month.minusMonths(1) }, enabled = canGoBack) {
                Icon(Icons.Rounded.ChevronLeft, contentDescription = "Mes anterior", tint = if (canGoBack) Texto else Borde)
            }
            Text(
                month.format(monthTitle).replaceFirstChar { it.titlecase(LocalePe) },
                style = MaterialTheme.typography.titleMedium,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = { forward = true; month = month.plusMonths(1) }) {
                Icon(Icons.Rounded.ChevronRight, contentDescription = "Mes siguiente")
            }
        }
        Spacer(Modifier.height(6.dp))

        // Días de la semana
        Row(Modifier.fillMaxWidth()) {
            weekDays.forEach { d ->
                Text(
                    d,
                    style = MaterialTheme.typography.labelMedium,
                    color = TextoSuave,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        Spacer(Modifier.height(4.dp))

        AnimatedContent(
            targetState = month,
            transitionSpec = {
                (slideInHorizontally(tween(260)) { w -> if (forward) w / 3 else -w / 3 } + fadeIn(tween(220)))
                    .togetherWith(slideOutHorizontally(tween(200)) { w -> if (forward) -w / 3 else w / 3 } + fadeOut(tween(150)))
            },
            label = "calendarMonth",
        ) { m ->
            val first = m.atDay(1)
            val offset = first.dayOfWeek.value - 1 // lunes = 0
            val cells = List(offset) { null } + (1..m.lengthOfMonth()).map { m.atDay(it) }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                cells.chunked(7).forEach { week ->
                    Row(Modifier.fillMaxWidth()) {
                        week.forEach { date ->
                            Box(Modifier.weight(1f).aspectRatio(1f).padding(2.dp), contentAlignment = Alignment.Center) {
                                if (date != null) DayCell(date, today, isSelected(date), isEnabled(date)) { onPick(date) }
                            }
                        }
                        repeat(7 - week.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun DayCell(date: LocalDate, today: LocalDate, selected: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val bg by animateColorAsState(if (selected) Morado else Color.Transparent, tween(220), label = "dayBg")
    val fg by animateColorAsState(
        when {
            selected -> Color.White
            !enabled -> Borde
            else -> Texto
        },
        tween(220),
        label = "dayFg",
    )
    Box(
        Modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .clip(CircleShape)
            .background(bg)
            .then(if (date == today && !selected) Modifier.border(1.5.dp, Morado, CircleShape) else Modifier)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            date.dayOfMonth.toString(),
            color = fg,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (selected || date == today) FontWeight.Bold else FontWeight.Normal,
        )
    }
}

/**
 * Elegir "un día de cada mes" (ej. el 26) tocando el calendario.
 * Se marcan en morado ese día en todos los meses que se miren.
 */
@Composable
fun DayOfMonthPicker(day: Int, onDay: (Int) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier) {
        MonthCalendar(
            initialMonth = YearMonth.now(),
            isSelected = { d -> d.dayOfMonth == minOf(day, d.lengthOfMonth()) },
            onPick = { d -> onDay(d.dayOfMonth) },
        )
        Spacer(Modifier.height(6.dp))
        Text(
            if (day >= 29) "Todos los meses el día $day (si el mes es más corto, el último día)."
            else "Todos los meses el día $day.",
            style = MaterialTheme.typography.bodySmall,
        )
    }
}
