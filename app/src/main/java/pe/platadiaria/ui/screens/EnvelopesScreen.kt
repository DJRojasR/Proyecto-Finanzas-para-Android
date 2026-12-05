package pe.platadiaria.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import pe.platadiaria.domain.EnvelopeLine
import pe.platadiaria.domain.Envelopes
import pe.platadiaria.domain.Money
import pe.platadiaria.ui.AppCard
import pe.platadiaria.ui.FinanzasViewModel
import pe.platadiaria.ui.IconTile
import pe.platadiaria.ui.MoneyField
import pe.platadiaria.ui.Nav
import pe.platadiaria.ui.ProgressBar
import pe.platadiaria.ui.SectionTitle
import pe.platadiaria.ui.SelectChip
import pe.platadiaria.ui.Styles
import pe.platadiaria.ui.entrance
import pe.platadiaria.ui.rememberEntranceState
import pe.platadiaria.ui.soles
import pe.platadiaria.ui.theme.NocheDegradado
import pe.platadiaria.ui.theme.Rojo
import pe.platadiaria.ui.theme.TextoSuave
import pe.platadiaria.ui.theme.Verde
import java.time.LocalDate

/** Pestaña "Sobres" dentro de Metas: presupuesto por categoría, sobrante y racha del mes. */
@Composable
fun EnvelopesContent(vm: FinanzasViewModel, nav: Nav) {
    val envelopes by vm.envelopes.collectAsState()
    val settings by vm.settings.collectAsState()
    val adjustments by vm.envelopeAdjustments.collectAsState()
    var reassignFrom by remember { mutableStateOf<EnvelopeLine?>(null) }
    val enter = rememberEntranceState()
    val yyyymm = Envelopes.yyyymm(LocalDate.now())
    val monthAdjustments = adjustments.filter { it.yyyymm == yyyymm }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Column(
            Modifier
                .entrance(enter, 0)
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(NocheDegradado)
                .padding(20.dp),
        ) {
            Text("Racha de meses cerrando bien tus sobres", color = Color.White.copy(alpha = 0.7f), style = MaterialTheme.typography.titleMedium)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "🔥 ${settings.currentStreak} ${if (settings.currentStreak == 1) "mes" else "meses"}",
                    color = Color.White,
                    style = MaterialTheme.typography.displaySmall,
                )
                if (settings.streakFreezesAvailable > 0) {
                    Spacer(Modifier.width(10.dp))
                    Row(
                        Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color.White.copy(alpha = 0.15f))
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("❄️ ${settings.streakFreezesAvailable}", color = Color.White, style = MaterialTheme.typography.titleSmall)
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                "Al cerrar el mes, tú decides a dónde va lo que sobró (o de dónde sale lo que faltó). " +
                    if (settings.streakFreezesAvailable > 0) {
                        "Si un mes falta plata, un congelamiento ❄️ protege tu racha sin que se rompa."
                    } else {
                        "Cada 3 meses seguidos en positivo ganas un congelamiento ❄️ que protege tu racha si algún mes falta plata."
                    },
                color = Color.White.copy(alpha = 0.7f),
                style = MaterialTheme.typography.bodySmall,
            )
        }

        SectionTitle("Tus sobres este mes", modifier = Modifier.entrance(enter, 1))

        if (envelopes.isEmpty()) {
            AppCard(Modifier.entrance(enter, 2).fillMaxWidth()) {
                Text("Aún no tienes sobres este mes.", style = MaterialTheme.typography.titleSmall)
                Text(
                    "Ponle un presupuesto a una categoría de gasto o agrega un pago fijo, y aparecerá aquí.",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }

        envelopes.forEachIndexed { i, line ->
            Box(Modifier.entrance(enter, 2 + i)) {
                EnvelopeRow(line, onReassign = { reassignFrom = line })
            }
        }

        if (monthAdjustments.isNotEmpty()) {
            Text("Reasignaciones de este mes", style = MaterialTheme.typography.titleMedium)
            AppCard(Modifier.fillMaxWidth(), padding = 8.dp) {
                monthAdjustments.forEach { adj ->
                    Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp)) {
                        Text(
                            "${adj.fromCategory} → ${adj.toCategory}",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(soles(adj.amountCents), style = MaterialTheme.typography.bodyMedium, color = TextoSuave)
                    }
                }
            }
        }
    }

    reassignFrom?.let { from ->
        ReassignSheet(
            deficitCategory = from.category,
            candidates = envelopes.filter { it.category != from.category && it.availableCents > 0 },
            onDismiss = { reassignFrom = null },
            onConfirm = { sourceCategory, cents ->
                vm.adjustEnvelope(sourceCategory, from.category, cents)
                reassignFrom = null
                nav.toast("Moviste ${soles(cents)} de $sourceCategory a ${from.category}")
            },
        )
    }
}

@Composable
private fun EnvelopeRow(line: EnvelopeLine, onReassign: () -> Unit) {
    val fraction = if (line.allocatedCents > 0) (line.spentCents.toFloat() / line.allocatedCents) else 0f
    AppCard(Modifier.fillMaxWidth(), padding = 14.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconTile(Styles.category(line.category), size = 44.dp, solid = true)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(line.category, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    "${soles(line.spentCents)} de ${soles(line.allocatedCents)}" + if (line.isFixed) " · pago fijo" else "",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    (if (line.availableCents >= 0) "+" else "") + soles(line.availableCents),
                    style = MaterialTheme.typography.titleSmall,
                    color = if (line.over) Rojo else Verde,
                )
                Text(if (line.over) "te falta" else "disponible", style = MaterialTheme.typography.bodySmall, color = TextoSuave)
            }
        }
        Spacer(Modifier.height(10.dp))
        ProgressBar(fraction, height = 10.dp)
        if (line.over) {
            Spacer(Modifier.height(10.dp))
            TextButton(onClick = onReassign) { Text("Cubrir con sobrante de otro sobre") }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReassignSheet(
    deficitCategory: String,
    candidates: List<EnvelopeLine>,
    onDismiss: () -> Unit,
    onConfirm: (sourceCategory: String, cents: Long) -> Unit,
) {
    var source by remember { mutableStateOf(candidates.firstOrNull()?.category) }
    var amount by remember { mutableStateOf("") }
    val maxCents = candidates.firstOrNull { it.category == source }?.availableCents ?: 0L
    val cents = Money.parseCents(amount) ?: 0L

    if (candidates.isEmpty()) {
        AlertDialog(
            onDismissRequest = onDismiss,
            containerColor = Color.White,
            title = { Text("No hay sobrante disponible") },
            text = { Text("Ningún otro sobre tiene disponible este mes para cubrir $deficitCategory.") },
            confirmButton = { TextButton(onClick = onDismiss) { Text("Entendido") } },
        )
        return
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
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text("Cubrir $deficitCategory", style = MaterialTheme.typography.titleLarge)
            Text("¿De qué sobre sale la plata?", style = MaterialTheme.typography.titleSmall)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                candidates.forEach { c ->
                    SelectChip("${c.category} (${soles(c.availableCents)})", selected = c.category == source, onClick = { source = c.category })
                }
            }
            MoneyField(
                value = amount,
                onValueChange = { amount = it },
                label = "Monto a mover",
                supportingText = "Disponible en $source: ${soles(maxCents)}",
            )
            TextButton(
                onClick = { source?.let { onConfirm(it, cents) } },
                enabled = source != null && cents in 1..maxCents,
            ) { Text("Mover ${if (cents > 0) soles(cents) else "plata"}") }
        }
    }
}
