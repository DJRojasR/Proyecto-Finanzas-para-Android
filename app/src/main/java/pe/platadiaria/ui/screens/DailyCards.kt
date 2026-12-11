package pe.platadiaria.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pe.platadiaria.domain.DayMood
import pe.platadiaria.domain.Dashboard
import pe.platadiaria.domain.Forecast
import pe.platadiaria.domain.Insight
import pe.platadiaria.domain.Money
import pe.platadiaria.domain.Projection
import pe.platadiaria.domain.Verdict
import pe.platadiaria.ui.AmountText
import pe.platadiaria.ui.AnimatedAmountText
import pe.platadiaria.ui.AppCard
import pe.platadiaria.ui.Keypad
import pe.platadiaria.ui.ProgressBar
import pe.platadiaria.ui.applyKey
import pe.platadiaria.ui.corto
import pe.platadiaria.ui.largo
import pe.platadiaria.ui.pressScale
import pe.platadiaria.ui.soles
import pe.platadiaria.ui.theme.Borde
import pe.platadiaria.ui.theme.Morado
import pe.platadiaria.ui.theme.MoradoDegradado
import pe.platadiaria.ui.theme.MoradoSuave
import pe.platadiaria.ui.theme.Rojo
import pe.platadiaria.ui.theme.RojoSuave
import pe.platadiaria.ui.theme.Texto
import pe.platadiaria.ui.theme.TextoSuave
import pe.platadiaria.ui.theme.Verde
import pe.platadiaria.ui.theme.VerdeSuave

// Colores de "cuidado" (ámbar) que no están en la paleta general.
private val Ambar = Color(0xFFB7791F)
private val AmbarSuave = Color(0xFFFFF4DE)

/** Colores de la tarjeta principal según cómo vas hoy. */
private data class MoodColors(val top: Color, val accent: Color, val chipBg: Color, val bar: Brush)

private fun moodColors(mood: DayMood): MoodColors = when (mood) {
    DayMood.GENIAL, DayMood.BIEN -> MoodColors(Color(0xFFE6F7EE), Verde, Color.White, Brush.horizontalGradient(listOf(Color(0xFF34C47C), Verde)))
    DayMood.CUIDADO, DayMood.LIMITE -> MoodColors(AmbarSuave, Ambar, Color.White, Brush.horizontalGradient(listOf(Color(0xFFF6C35B), Color(0xFFE9A23B))))
    DayMood.PASASTE, DayMood.SIN_PLATA -> MoodColors(RojoSuave, Rojo, Color.White, Brush.horizontalGradient(listOf(Color(0xFFFF6B8B), Rojo)))
}

/**
 * Tarjeta principal (la promesa de la app): cuánto puedes gastar HOY, en grande.
 * Estilo claro: el color de fondo cambia según cómo vas (verde bien, ámbar cuidado, rojo te pasaste).
 */
@Composable
fun DailyHeroCard(
    dash: Dashboard,
    nextIncomeLabel: String,
    onScheduleClick: () -> Unit,
) {
    val status = Forecast.dayStatus(dash)
    val c = moodColors(status.mood)
    val top by animateColorAsState(c.top, label = "heroTop")
    val accent by animateColorAsState(c.accent, label = "heroAccent")

    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(Brush.verticalGradient(listOf(top, Color.White)))
            .border(1.dp, Borde.copy(alpha = 0.6f), RoundedCornerShape(28.dp))
            .padding(20.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "HOY PUEDES GASTAR",
                style = MaterialTheme.typography.labelMedium,
                color = TextoSuave,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                modifier = Modifier.weight(1f),
            )
            Text(
                if (dash.daysLeft == 1) "1 día" else "${dash.daysLeft} días",
                style = MaterialTheme.typography.labelMedium,
                color = Morado,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color.White)
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            )
        }
        Spacer(Modifier.height(4.dp))
        AnimatedAmountText(
            dash.remainingTodayCents.coerceAtLeast(0),
            style = MaterialTheme.typography.displaySmall.copy(fontSize = 46.sp),
            color = Texto,
        )
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Límite de hoy: ${soles(dash.todayLimitCents)}",
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.weight(1f),
            )
            AnimatedContent(
                targetState = status.chip,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "chip",
            ) { chip ->
                Text(
                    chip,
                    style = MaterialTheme.typography.labelLarge,
                    color = accent,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(c.chipBg)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(status.message, style = MaterialTheme.typography.bodyMedium, color = Texto)

        Spacer(Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Gastado hoy", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
            Text(soles(dash.spentTodayCents), style = MaterialTheme.typography.titleSmall, color = if (dash.remainingTodayCents < 0) Rojo else Texto)
        }
        Spacer(Modifier.height(6.dp))
        val fraction = when {
            dash.todayLimitCents <= 0 -> if (dash.spentTodayCents > 0) 1f else 0f
            else -> (dash.spentTodayCents.toFloat() / dash.todayLimitCents).coerceIn(0f, 1f)
        }
        ProgressBar(fraction, height = 10.dp, track = Color.White, brush = c.bar)

        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MiniStat("Tienes", soles(dash.totalAvailableCents), Modifier.weight(1f))
            MiniStat("Apartado", soles(dash.fixedPendingCents), Modifier.weight(1f))
            MiniStat(
                nextIncomeLabel,
                when {
                    dash.nextIncomeOutdated -> "Actualiza ›"
                    dash.nextIncome != null -> dash.nextIncome.corto()
                    else -> "Fin de mes"
                },
                Modifier.weight(1f),
                onClick = onScheduleClick,
            )
        }
        if (dash.creditDebtCents > 0) {
            Spacer(Modifier.height(8.dp))
            Text("Ya descontamos ${soles(dash.creditDebtCents)} que debes en tarjetas.", style = MaterialTheme.typography.bodySmall)
        }
        if (dash.fixedPendingCents > 0) {
            Spacer(Modifier.height(4.dp))
            Text("\"Apartado\" es para pagos que vencen antes de tu próxima plata: no lo cuentes como libre.", style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun MiniStat(label: String, value: String, modifier: Modifier = Modifier, onClick: (() -> Unit)? = null) {
    Column(
        modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White.copy(alpha = 0.85f))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 10.dp, vertical = 8.dp),
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextoSuave, maxLines = 1)
        Text(value, style = MaterialTheme.typography.titleSmall, color = Texto, maxLines = 1)
    }
}

/** Pronóstico: con cuánto llegas a tu próxima plata si sigues gastando a tu ritmo. */
@Composable
fun ForecastCard(p: Projection, hasSchedule: Boolean, todayLimitCents: Long) {
    var open by remember { mutableStateOf(false) }
    val until = if (hasSchedule) "al ${p.endDate.corto()}" else "a fin de mes"
    AppCard(Modifier.fillMaxWidth(), onClick = { open = !open }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(MoradoSuave),
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Rounded.AutoGraph, contentDescription = null, tint = Morado) }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("Pronóstico", style = MaterialTheme.typography.titleMedium)
                Text(
                    if (p.enoughData) "Si sigues a tu ritmo (${soles(p.avgDailyCents)} al día)" else "Necesito unos días más de datos",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            if (p.enoughData) Text(if (open) "▴" else "▾", color = TextoSuave)
        }
        Spacer(Modifier.height(10.dp))
        if (!p.enoughData) {
            Text(
                "Registra tus gastos unos 3 días y te digo con cuánto llegas $until.",
                style = MaterialTheme.typography.bodyMedium,
            )
            return@AppCard
        }
        val good = p.projectedCents >= 0
        Text("Llegarías $until con", style = MaterialTheme.typography.bodySmall)
        AnimatedAmountText(
            p.projectedCents,
            style = MaterialTheme.typography.headlineMedium,
            color = if (good) Verde else Rojo,
        )
        AnimatedVisibility(open, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
            Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                ForecastLine("Tienes ahora", p.currentCents, Texto)
                ForecastLine("Pagos apartados", -p.reservedCents, TextoSuave)
                ForecastLine("Gasto estimado", -p.estimatedSpendCents, TextoSuave)
                Box(Modifier.fillMaxWidth().height(1.dp).background(Borde))
                ForecastLine("Te quedaría", p.projectedCents, if (good) Verde else Rojo)
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            if (good) {
                "Vas bien 💚 Si se mantiene, podrías mandar ese sobrante a una meta."
            } else {
                val run = p.runOutDate?.let { " Te quedarías sin plata libre el ${it.largo().lowercase()}." } ?: ""
                "Ojo ⚠️ A este ritmo no llegas.$run Para llegar, gasta máximo ${soles(todayLimitCents)} al día."
            },
            style = MaterialTheme.typography.bodySmall,
            color = if (good) Verde else Rojo,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(if (good) VerdeSuave else RojoSuave)
                .padding(12.dp),
        )
    }
}

@Composable
private fun ForecastLine(label: String, cents: Long, color: Color) {
    Row(Modifier.fillMaxWidth()) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = TextoSuave, modifier = Modifier.weight(1f))
        Text(
            (if (cents < 0) "− " else "") + soles(kotlin.math.abs(cents)),
            style = MaterialTheme.typography.titleSmall,
            color = color,
        )
    }
}

/** Avisos "inteligentes" calculados con tus propios movimientos. */
@Composable
fun InsightsCard(items: List<Insight>) {
    AppCard(Modifier.fillMaxWidth()) {
        Text("Para que sepas", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        items.forEach { i ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (i.good) VerdeSuave else AmbarSuave)
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(i.emoji, fontSize = 20.sp)
                Spacer(Modifier.width(10.dp))
                Text(i.text, style = MaterialTheme.typography.bodyMedium, color = Texto)
            }
        }
    }
}

/** Simulador "¿Puedo comprarlo?": escribes un precio y ves cómo te deja hoy y los próximos días. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SimulatorSheet(dash: Dashboard, onDismiss: () -> Unit, onRegister: (Long) -> Unit) {
    var amount by remember { mutableStateOf("") }
    val cents = Money.parseCents(amount) ?: 0L
    val sim = if (cents > 0) Forecast.simulate(dash, cents) else null

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color.White,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("¿Puedo comprarlo? 🛍️", style = MaterialTheme.typography.titleLarge)
            Text(
                "Escribe el precio y te digo cómo te deja. No se guarda nada.",
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(12.dp))
            AmountText(cents, style = MaterialTheme.typography.displaySmall, color = if (cents > 0) Texto else TextoSuave)
            Spacer(Modifier.height(12.dp))

            AnimatedContent(
                targetState = sim?.verdict,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "verdict",
            ) { v ->
                val (bg, fg, emoji) = when (v) {
                    Verdict.SI -> Triple(VerdeSuave, Verde, "✅")
                    Verdict.AJUSTA -> Triple(AmbarSuave, Ambar, "🤔")
                    Verdict.NO -> Triple(RojoSuave, Rojo, "✋")
                    null -> Triple(MoradoSuave, Morado, "💭")
                }
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(bg)
                        .padding(16.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(36.dp).clip(CircleShape).background(Color.White), contentAlignment = Alignment.Center) {
                            Text(emoji, fontSize = 18.sp)
                        }
                        Spacer(Modifier.width(10.dp))
                        Text(
                            sim?.title ?: "Hoy te quedan ${soles(dash.remainingTodayCents.coerceAtLeast(0))}",
                            style = MaterialTheme.typography.titleMedium,
                            color = fg,
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        sim?.detail ?: "Escribe cuánto cuesta lo que quieres comprar.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Texto,
                    )
                }
            }

            if (sim != null) {
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SimStat("Hoy antes", soles(dash.remainingTodayCents.coerceAtLeast(0)), Modifier.weight(1f))
                    SimStat(
                        "Hoy después",
                        if (sim.todayAfterCents >= 0) soles(sim.todayAfterCents) else "S/ 0",
                        Modifier.weight(1f),
                    )
                    SimStat(
                        "Desde mañana",
                        sim.nextDaysAfterCents?.let { "${soles(it)}/día" } ?: "Llega tu plata",
                        Modifier.weight(1f),
                        warn = sim.verdict != Verdict.SI,
                    )
                }
            }

            Spacer(Modifier.height(14.dp))
            Keypad(onKey = { amount = applyKey(amount, it) }, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(14.dp))
            val canRegister = sim != null && sim.verdict != Verdict.NO
            val interaction = remember { MutableInteractionSource() }
            Box(
                Modifier
                    .fillMaxWidth()
                    .pressScale(interaction, pressedScale = 0.96f)
                    .height(54.dp)
                    .clip(RoundedCornerShape(50))
                    .background(if (canRegister) MoradoDegradado else Brush.horizontalGradient(listOf(Borde, Borde)))
                    .clickable(
                        interactionSource = interaction,
                        indication = LocalIndication.current,
                        enabled = canRegister,
                    ) { onRegister(cents) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    if (canRegister) "Lo compré: registrar ${Money.short(cents)}" else "Registrar compra",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (canRegister) Color.White else TextoSuave,
                )
            }
        }
    }
}

@Composable
private fun SimStat(label: String, value: String, modifier: Modifier = Modifier, warn: Boolean = false) {
    Column(
        modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFFF6F5FB))
            .padding(horizontal = 10.dp, vertical = 8.dp),
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextoSuave, maxLines = 1)
        Text(value, style = MaterialTheme.typography.titleSmall, color = if (warn) Ambar else Texto, maxLines = 1)
    }
}
