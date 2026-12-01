package pe.platadiaria.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Backspace
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pe.platadiaria.data.AccountIds
import pe.platadiaria.domain.Money
import pe.platadiaria.ui.theme.Borde
import pe.platadiaria.ui.theme.Morado
import pe.platadiaria.ui.theme.MoradoDegradado
import pe.platadiaria.ui.theme.MoradoSuave
import pe.platadiaria.ui.theme.Noche
import pe.platadiaria.ui.theme.Tarjeta
import pe.platadiaria.ui.theme.Texto
import pe.platadiaria.ui.theme.TextoSuave
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

// ---------------- Fechas ----------------

val LocalePe: Locale = Locale.forLanguageTag("es-PE")
private val longDate = DateTimeFormatter.ofPattern("EEEE d 'de' MMMM", LocalePe)
private val shortDate = DateTimeFormatter.ofPattern("EEE d MMM", LocalePe)
private val monthYear = DateTimeFormatter.ofPattern("MMMM yyyy", LocalePe)

fun LocalDate.largo(): String = format(longDate).replaceFirstChar { it.titlecase(LocalePe) }
fun LocalDate.corto(): String = format(shortDate).replaceFirstChar { it.titlecase(LocalePe) }
fun LocalDate.mesAnio(): String = format(monthYear).replaceFirstChar { it.titlecase(LocalePe) }

// ---------------- Contenedores ----------------

/** Tarjeta blanca redondeada con borde suave (estilo de los ejemplos). */
@Composable
fun AppCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    color: Color = Tarjeta,
    padding: Dp = 16.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(24.dp)
    Column(
        modifier
            .clip(shape)
            .background(color)
            .border(1.dp, Borde.copy(alpha = 0.7f), shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(padding),
        content = content,
    )
}

@Composable
fun SectionTitle(title: String, modifier: Modifier = Modifier, action: String? = null, onAction: () -> Unit = {}) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
        if (action != null) {
            Text(
                action,
                style = MaterialTheme.typography.labelLarge,
                color = Morado,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(MoradoSuave)
                    .clickable(onClick = onAction)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            )
        }
    }
}

/** Cuadrito redondeado con ícono. solid = fondo de color e ícono blanco. */
@Composable
fun IconTile(look: Look, size: Dp = 44.dp, solid: Boolean = false, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(size * 0.32f)
    Box(
        modifier
            .size(size)
            .clip(shape)
            .background(
                if (solid) Brush.linearGradient(listOf(look.color.copy(alpha = 0.85f), look.color))
                else Brush.linearGradient(listOf(look.color.copy(alpha = 0.12f), look.color.copy(alpha = 0.20f))),
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(look.icon, contentDescription = null, tint = if (solid) Color.White else look.color, modifier = Modifier.size(size * 0.52f))
    }
}

/** Botón circular blanco con ícono (como los del encabezado de los ejemplos). */
@Composable
fun CircleIconButton(icon: ImageVector, contentDescription: String, onClick: () -> Unit, modifier: Modifier = Modifier, tint: Color = Texto) {
    Box(
        modifier
            .size(44.dp)
            .shadow(6.dp, CircleShape, ambientColor = Morado.copy(alpha = 0.2f), spotColor = Morado.copy(alpha = 0.2f))
            .clip(CircleShape)
            .background(Tarjeta)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = contentDescription, tint = tint, modifier = Modifier.size(22.dp))
    }
}

/** Botón principal morado tipo píldora. */
@Composable
fun PrimaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier
            .pressScale(interaction, pressedScale = 0.96f)
            .fillMaxWidth()
            .height(56.dp)
            .clip(RoundedCornerShape(50))
            .background(if (enabled) MoradoDegradado else Brush.horizontalGradient(listOf(Borde, Borde)))
            .clickable(interactionSource = interaction, indication = LocalIndication.current, enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = if (enabled) Color.White else TextoSuave, style = MaterialTheme.typography.titleMedium)
    }
}

/** Selector segmentado tipo píldora (Gasto | Ingreso, Semana | Mes…). */
@Composable
fun PillTabs(options: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier, dark: Boolean = false) {
    Row(
        modifier
            .clip(RoundedCornerShape(50))
            .background(if (dark) Noche else Color(0xFFECEAF4))
            .padding(4.dp),
    ) {
        options.forEachIndexed { i, label ->
            val isSel = i == selected
            Box(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(50))
                    .background(if (isSel) (if (dark) Morado else Tarjeta) else Color.Transparent)
                    .clickable { onSelect(i) }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label,
                    style = MaterialTheme.typography.labelLarge,
                    color = when {
                        dark && isSel -> Color.White
                        dark -> Color.White.copy(alpha = 0.6f)
                        isSel -> Texto
                        else -> TextoSuave
                    },
                )
            }
        }
    }
}

/** Chip redondeado seleccionable con ícono opcional. */
@Composable
fun SelectChip(label: String, selected: Boolean, onClick: () -> Unit, look: Look? = null) {
    Row(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) MoradoSuave else Tarjeta)
            .border(1.5.dp, if (selected) Morado else Borde, RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (look != null) {
            Icon(look.icon, contentDescription = null, tint = look.color, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
        }
        Text(label, style = MaterialTheme.typography.labelLarge, color = if (selected) Morado else Texto)
    }
}

// ---------------- Montos ----------------

/** "S/ 1,234" grande + ".50" más chico, como en los ejemplos. */
@Composable
fun AmountText(
    cents: Long,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.displaySmall,
    color: Color = Texto,
    prefix: String = "",
) {
    val a = abs(cents)
    val whole = String.format(Locale.US, "%,d", a / 100)
    val dec = String.format(Locale.US, ".%02d", a % 100)
    Text(
        buildAnnotatedString {
            append(prefix)
            if (cents < 0) append("-")
            withStyle(SpanStyle(fontSize = style.fontSize * 0.55f, fontWeight = FontWeight.SemiBold)) { append("S/ ") }
            append(whole)
            withStyle(SpanStyle(fontSize = style.fontSize * 0.6f, color = color.copy(alpha = 0.55f))) { append(dec) }
        },
        style = style,
        color = color,
        modifier = modifier,
    )
}

/** Campo de texto para soles. */
@Composable
fun MoneyField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    supportingText: String? = null,
) {
    OutlinedTextField(
        value = value,
        onValueChange = { v -> onValueChange(v.filter { it.isDigit() || it == '.' || it == ',' }) },
        label = { Text(label) },
        prefix = { Text("S/ ") },
        singleLine = true,
        shape = RoundedCornerShape(16.dp),
        colors = fieldColors(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        supportingText = if (supportingText != null) {
            { Text(supportingText) }
        } else null,
        modifier = modifier.fillMaxWidth(),
    )
}

@Composable
fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = Morado,
    unfocusedBorderColor = Borde,
    focusedContainerColor = Tarjeta,
    unfocusedContainerColor = Tarjeta,
)

/** Teclado numérico grande para registrar montos rápido. */
@Composable
fun Keypad(onKey: (Char) -> Unit, modifier: Modifier = Modifier) {
    val rows = listOf("123", "456", "789", ".0<")
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        rows.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { c ->
                    val interaction = remember { MutableInteractionSource() }
                    Box(
                        Modifier
                            .weight(1f)
                            .pressScale(interaction, pressedScale = 0.9f)
                            .height(52.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFFF2F0F8))
                            .clickable(interactionSource = interaction, indication = LocalIndication.current) { onKey(c) },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (c == '<') {
                            Icon(Icons.Rounded.Backspace, contentDescription = "Borrar", tint = Texto)
                        } else {
                            Text(c.toString(), fontSize = 22.sp, fontWeight = FontWeight.SemiBold, color = Texto)
                        }
                    }
                }
            }
        }
    }
}

/** Aplica una tecla del Keypad al texto del monto (máx. 2 decimales). */
fun applyKey(current: String, key: Char): String = when (key) {
    '<' -> current.dropLast(1)
    '.' -> if (current.contains('.')) current else (if (current.isEmpty()) "0." else "$current.")
    else -> {
        val dot = current.indexOf('.')
        when {
            dot >= 0 && current.length - dot > 2 -> current
            current.replace(".", "").length >= 7 -> current
            current == "0" -> key.toString()
            else -> current + key
        }
    }
}

// ---------------- Progreso ----------------

@Composable
fun ProgressBar(
    fraction: Float,
    modifier: Modifier = Modifier,
    height: Dp = 12.dp,
    track: Color = Color(0xFFECEAF4),
    brush: Brush = MoradoDegradado,
) {
    // La barra se "llena" de forma animada cada vez que cambia el valor.
    val anim = remember { Animatable(0f) }
    LaunchedEffect(fraction) { anim.animateTo(fraction.coerceIn(0f, 1f), tween(800, easing = FastOutSlowInEasing)) }
    val shown = anim.value
    Box(
        modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(50))
            .background(track),
    ) {
        if (shown > 0.001f) {
            Box(
                Modifier
                    .fillMaxWidth(shown.coerceIn(0.03f, 1f))
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(50))
                    .background(brush),
            )
        }
    }
}

/** Barra de "rayitas" de colores (de rosado a verde), como las tarjetas de metas del ejemplo. */
@Composable
fun StripesProgress(fraction: Float, modifier: Modifier = Modifier) {
    val start = Color(0xFFFF7A9A)
    val end = Color(0xFF4CC38A)
    val grow = rememberGrow(fraction, durationMillis = 1000)
    Canvas(modifier.fillMaxWidth().height(30.dp)) {
        val n = 26
        val gap = size.width / n
        val marker = (fraction.coerceIn(0f, 1f) * grow * (n - 1)).toInt()
        for (i in 0 until n) {
            val x = gap * i + gap / 2
            val base = lerp(start, end, i / (n - 1f))
            val isMarker = i == marker
            drawLine(
                color = when {
                    isMarker -> Noche
                    i < marker -> base
                    else -> base.copy(alpha = 0.28f)
                },
                start = Offset(x, if (isMarker) 0f else size.height * 0.18f),
                end = Offset(x, size.height),
                strokeWidth = if (isMarker) 3.dp.toPx() else 2.dp.toPx(),
                cap = StrokeCap.Round,
            )
        }
    }
}

/** Gráfico de barras simple por día. */
@Composable
fun DayBars(values: List<Long>, labels: List<String>, modifier: Modifier = Modifier, highlight: Int = -1) {
    val max = (values.maxOrNull() ?: 0L).coerceAtLeast(1L)
    val grow = rememberGrow(values)
    Row(
        modifier.fillMaxWidth().height(130.dp),
        horizontalArrangement = Arrangement.spacedBy(if (values.size > 10) 2.dp else 8.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        values.forEachIndexed { i, v ->
            Column(
                Modifier.weight(1f).fillMaxHeight(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Bottom,
            ) {
                val f = (v.toFloat() / max).coerceIn(0.03f, 1f)
                Canvas(Modifier.fillMaxWidth().weight(1f)) {
                    val h = size.height * f * grow
                    drawRoundRect(
                        brush = if (i == highlight) Brush.verticalGradient(listOf(Morado, Color(0xFF5B4BDB)))
                        else Brush.verticalGradient(listOf(Morado.copy(alpha = 0.45f), Morado.copy(alpha = 0.25f))),
                        topLeft = Offset(0f, size.height - h),
                        size = Size(size.width, h),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                    )
                }
                if (labels.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    Text(labels.getOrElse(i) { "" }, style = MaterialTheme.typography.labelSmall, color = TextoSuave)
                }
            }
        }
    }
}

// ---------------- Selectores ----------------

/** Botón que abre un calendario para elegir una fecha. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateButton(
    date: LocalDate?,
    placeholder: String,
    onDateChange: (LocalDate?) -> Unit,
    modifier: Modifier = Modifier,
    allowClear: Boolean = true,
) {
    var open by remember { mutableStateOf(false) }
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Tarjeta)
            .border(1.dp, Borde, RoundedCornerShape(16.dp))
            .clickable { open = true }
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = Morado)
        Spacer(Modifier.width(12.dp))
        Text(date?.largo() ?: placeholder, style = MaterialTheme.typography.bodyLarge, color = if (date == null) TextoSuave else Texto)
    }
    if (open) {
        val state = rememberDatePickerState(
            initialSelectedDateMillis = (date ?: LocalDate.now().plusDays(7))
                .atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        )
        DatePickerDialog(
            onDismissRequest = { open = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let {
                        onDateChange(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate())
                    }
                    open = false
                }) { Text("Listo") }
            },
            dismissButton = {
                if (allowClear) {
                    TextButton(onClick = { onDateChange(null); open = false }) { Text("Quitar fecha") }
                }
            },
        ) {
            DatePicker(state = state)
        }
    }
}

/** Fila de chips para elegir billetera (las del usuario, sin archivadas). */
@Composable
fun AccountSelector(
    selected: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    filter: (pe.platadiaria.data.Account) -> Boolean = { true },
) {
    Row(
        modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        activeAccounts().filter(filter).forEach { a ->
            SelectChip(
                label = a.name,
                selected = a.id == selected,
                onClick = { onSelect(a.id) },
                look = Styles.account(a),
            )
        }
    }
}

/** Etiqueta pequeña tipo badge. */
@Composable
fun Badge(text: String, color: Color, background: Color, modifier: Modifier = Modifier) {
    Surface(shape = RoundedCornerShape(50), color = background, modifier = modifier) {
        Text(
            text,
            style = MaterialTheme.typography.labelMedium,
            color = color,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

/** Formato corto de dinero sin decimales cuando son .00 */
fun soles(cents: Long): String = Money.short(cents)
