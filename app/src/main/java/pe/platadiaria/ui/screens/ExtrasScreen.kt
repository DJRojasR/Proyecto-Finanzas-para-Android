package pe.platadiaria.ui.screens

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import pe.platadiaria.data.AccountKind
import pe.platadiaria.domain.ExtraKind
import pe.platadiaria.domain.Extras
import pe.platadiaria.domain.GoalProgress
import pe.platadiaria.domain.Money
import pe.platadiaria.ui.AccountSelector
import pe.platadiaria.ui.FinanzasViewModel
import pe.platadiaria.ui.MoneyField
import pe.platadiaria.ui.PrimaryButton
import pe.platadiaria.ui.SelectChip
import pe.platadiaria.ui.Styles
import pe.platadiaria.ui.entrance
import pe.platadiaria.ui.pressScale
import pe.platadiaria.ui.rememberEntranceState
import pe.platadiaria.ui.soles
import pe.platadiaria.ui.theme.Morado
import pe.platadiaria.ui.theme.MoradoSuave
import pe.platadiaria.ui.theme.TextoSuave
import pe.platadiaria.ui.theme.Verde
import java.time.LocalDate

private val ColorEmergencia = Color(0xFFE5484D)
private val ColorMeta = Color(0xFF7B5CFA)
private val ColorLibre = Color(0xFF1FA463)

/** Aviso en Inicio: "Este mes llega tu gratificación / CTS". */
@Composable
fun ExtraCard(kind: ExtraKind, cents: Long, onPlan: () -> Unit, onDismiss: () -> Unit) {
    val isGrati = kind == ExtraKind.GRATIFICACION
    val pulse = rememberInfiniteTransition(label = "extraPulse")
    val scale by pulse.animateFloat(1f, 1.12f, infiniteRepeatable(tween(750), RepeatMode.Reverse), label = "extraScale")
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(
                Brush.linearGradient(
                    if (isGrati) listOf(Color(0xFFF2B705), Color(0xFFFF8A00)) else listOf(Color(0xFF13A8C9), Color(0xFF2F6BFF)),
                ),
            )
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
                Icon(if (isGrati) Icons.Rounded.CardGiftcard else Icons.Rounded.AccountBalance, contentDescription = null, tint = Color.White)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    if (isGrati) "¡Este mes llega tu gratificación! 🎁" else "Este mes llega tu CTS",
                    color = Color.White,
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    "Aprox. ${soles(cents)}. Regístrala y decide cómo repartirla.",
                    color = Color.White.copy(alpha = 0.9f),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            val interaction = remember { MutableInteractionSource() }
            Text(
                "Registrar y repartir",
                color = if (isGrati) Color(0xFFB35C00) else Color(0xFF1F4FC9),
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier
                    .pressScale(interaction)
                    .clip(RoundedCornerShape(50))
                    .background(Color.White)
                    .clickable(interactionSource = interaction, indication = LocalIndication.current, onClick = onPlan)
                    .padding(horizontal = 18.dp, vertical = 10.dp),
            )
            Spacer(Modifier.weight(1f))
            TextButton(onClick = onDismiss) { Text("Ya la registré / ahora no", color = Color.White.copy(alpha = 0.8f)) }
        }
    }
}

/**
 * Registrar la gratificación/CTS y repartirla: fondo de emergencia, una meta y lo que queda libre.
 * Los porcentajes se cambian con − y +; la barra de colores se anima.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExtraPlanSheet(
    vm: FinanzasViewModel,
    kind: ExtraKind,
    defaultCents: Long,
    goals: List<GoalProgress>,
    onDismiss: () -> Unit,
    onDone: (String) -> Unit,
) {
    val enter = rememberEntranceState()
    val emergency = goals.firstOrNull { it.goal.iconKey == "emergencia" }
    val otherGoals = goals.filter { it.goal.iconKey != "emergencia" && it.missingCents > 0 }
    val emergencyComplete = emergency != null && emergency.missingCents == 0L

    var amount by remember { mutableStateOf(Money.toInput(defaultCents)) }
    var account by remember { mutableStateOf(vm.defaultAccountId(AccountKind.BANK)) }
    var emergencyPct by remember { mutableIntStateOf(if (emergencyComplete) 0 else 40) }
    var goalPct by remember { mutableIntStateOf(if (otherGoals.isNotEmpty()) 30 else 0) }
    var goalId by remember { mutableStateOf(otherGoals.firstOrNull()?.goal?.id) }

    val total = Money.parseCents(amount) ?: 0L
    val emergencyCents = total * emergencyPct / 100
    val goalCents = if (goalId != null) total * goalPct / 100 else 0L
    val freeCents = total - emergencyCents - goalCents
    val label = Extras.label(kind, LocalDate.now())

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
            Text(label, style = MaterialTheme.typography.titleLarge, modifier = Modifier.entrance(enter, 0))
            Box(Modifier.entrance(enter, 1)) {
                MoneyField(value = amount, onValueChange = { amount = it }, label = "¿Cuánto te depositaron?")
            }
            Column(Modifier.entrance(enter, 2), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("¿Dónde entró?", style = MaterialTheme.typography.titleSmall)
                AccountSelector(selected = account, onSelect = { account = it }, filter = { it.kind != AccountKind.CREDIT })
                if (kind == ExtraKind.CTS) {
                    Text("La CTS suele estar en una cuenta aparte: puedes crearla en Mis billeteras.", style = MaterialTheme.typography.bodySmall)
                }
            }

            Text("¿Cómo la repartimos?", style = MaterialTheme.typography.titleMedium, modifier = Modifier.entrance(enter, 3))
            SplitBar(
                emergency = if (total > 0) emergencyCents.toFloat() / total else 0f,
                goal = if (total > 0) goalCents.toFloat() / total else 0f,
                modifier = Modifier.entrance(enter, 3),
            )

            SplitRow(
                color = ColorEmergencia,
                title = "Fondo de emergencia",
                subtitle = when {
                    emergency == null -> "Se crea solo, para imprevistos"
                    emergencyComplete -> "¡Ya está completo!"
                    else -> "Te faltan ${soles(emergency.missingCents)}"
                },
                pct = emergencyPct,
                cents = emergencyCents,
                onMinus = { emergencyPct = (emergencyPct - 10).coerceAtLeast(0) },
                onPlus = { if (emergencyPct + goalPct < 100) emergencyPct += 10 },
                modifier = Modifier.entrance(enter, 4),
            )

            if (otherGoals.isNotEmpty()) {
                Column(Modifier.entrance(enter, 5), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SplitRow(
                        color = ColorMeta,
                        title = "Una de tus metas",
                        subtitle = otherGoals.firstOrNull { it.goal.id == goalId }?.let { "Te faltan ${soles(it.missingCents)}" } ?: "",
                        pct = goalPct,
                        cents = goalCents,
                        onMinus = { goalPct = (goalPct - 10).coerceAtLeast(0) },
                        onPlus = { if (emergencyPct + goalPct < 100) goalPct += 10 },
                    )
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        otherGoals.forEach { g ->
                            SelectChip(g.goal.name, selected = g.goal.id == goalId, onClick = { goalId = g.goal.id }, look = Styles.goal(g.goal.iconKey))
                        }
                    }
                }
            } else {
                Text("Si creas una meta (laptop, viaje…), también podrás mandar una parte ahí.", style = MaterialTheme.typography.bodySmall)
            }

            Row(
                Modifier
                    .entrance(enter, 6)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(ColorLibre.copy(alpha = 0.10f))
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(12.dp).clip(CircleShape).background(ColorLibre))
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text("Para ti 🎉", style = MaterialTheme.typography.titleSmall)
                    Text("Queda libre en tu saldo para gastar o ahorrar después", style = MaterialTheme.typography.bodySmall)
                }
                Text("${100 - emergencyPct - (if (goalId != null) goalPct else 0)}% · ${soles(freeCents)}", style = MaterialTheme.typography.titleSmall, color = Verde)
            }

            Box(Modifier.entrance(enter, 7)) {
                PrimaryButton(
                    text = "Registrar ${soles(total)}",
                    enabled = total > 0,
                    onClick = {
                        vm.distributeExtra(kind, total, account, emergencyCents, goalId, goalCents)
                        val parts = buildList {
                            if (emergencyCents > 0) add("${soles(emergencyCents)} al fondo de emergencia")
                            if (goalCents > 0) add("${soles(goalCents)} a tu meta")
                        }
                        onDone(
                            if (parts.isEmpty()) "$label registrada · +${soles(total)} 🎉"
                            else "$label registrada · " + parts.joinToString(" y "),
                        )
                    },
                )
            }
        }
    }
}

/** Barra de 3 colores (emergencia / meta / libre) que se anima al cambiar los porcentajes. */
@Composable
private fun SplitBar(emergency: Float, goal: Float, modifier: Modifier = Modifier) {
    val e by animateFloatAsState(emergency, tween(400), label = "splitE")
    val g by animateFloatAsState(goal, tween(400), label = "splitG")
    Row(
        modifier
            .fillMaxWidth()
            .height(18.dp)
            .clip(RoundedCornerShape(50))
            .background(ColorLibre),
    ) {
        if (e > 0.001f) Box(Modifier.fillMaxHeight().weight(e).background(ColorEmergencia))
        if (g > 0.001f) Box(Modifier.fillMaxHeight().weight(g).background(ColorMeta))
        val rest = (1f - e - g).coerceAtLeast(0.001f)
        Box(Modifier.fillMaxHeight().weight(rest).background(ColorLibre))
    }
}

@Composable
private fun SplitRow(
    color: Color,
    title: String,
    subtitle: String,
    pct: Int,
    cents: Long,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(color.copy(alpha = 0.08f))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(12.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (subtitle.isNotBlank()) Text(subtitle, style = MaterialTheme.typography.bodySmall)
            Text(soles(cents), style = MaterialTheme.typography.labelLarge, color = color)
        }
        StepBtn(Icons.Rounded.Remove, onMinus)
        Text("$pct%", style = MaterialTheme.typography.titleMedium, modifier = Modifier.width(52.dp), color = TextoSuave, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        StepBtn(Icons.Rounded.Add, onPlus)
    }
}

@Composable
private fun StepBtn(icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    Box(
        Modifier.size(34.dp).clip(CircleShape).background(MoradoSuave).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = Morado, modifier = Modifier.size(18.dp))
    }
}
