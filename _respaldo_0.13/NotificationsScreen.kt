package pe.platadiaria.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pe.platadiaria.data.NotifPrefs
import pe.platadiaria.domain.NotifContent
import pe.platadiaria.domain.NotifMessage
import pe.platadiaria.notify.Notifier
import pe.platadiaria.ui.FinanzasViewModel
import pe.platadiaria.ui.PrimaryButton
import pe.platadiaria.ui.SelectChip
import pe.platadiaria.ui.theme.Borde
import pe.platadiaria.ui.theme.Morado
import pe.platadiaria.ui.theme.MoradoSuave
import pe.platadiaria.ui.theme.RojoSuave
import pe.platadiaria.ui.theme.Texto
import pe.platadiaria.ui.theme.TextoSuave

private val WEEKDAYS = listOf("L", "M", "M", "J", "V", "S", "D")
private val WEEKDAY_NAMES = listOf("lunes", "martes", "miércoles", "jueves", "viernes", "sábado", "domingo")

/**
 * Ajustes → Notificaciones: cada aviso se prende o apaga, con su hora, su anticipación y lo que
 * dice. Tiene atajos (Pocas / Normal / Todas), vista previa con tus datos de hoy y "Probar ahora".
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsSheet(vm: FinanzasViewModel, onDismiss: () -> Unit, onToast: (String) -> Unit) {
    val settings by vm.settings.collectAsState()
    val saved = settings.notif
    var p by remember { mutableStateOf(saved) }
    val context = LocalContext.current
    var granted by remember { mutableStateOf(Notifier.hasPermission(context)) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        vm.markNotifAsked()
        granted = ok
        if (!ok) onToast("Actívalas en Ajustes de Android → Apps → Plata Diaria → Notificaciones")
    }
    fun askPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
        else onToast("Actívalas en Ajustes de Android → Apps → Plata Diaria → Notificaciones")
    }
    var preview by remember { mutableStateOf<Pair<String, List<NotifMessage>>?>(null) }
    fun showPreview(slot: String) = vm.previewNotif(slot, p) { preview = slot to it }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color.White,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Notificaciones 🔔", style = MaterialTheme.typography.titleLarge)
            Text("Elige qué avisos quieres, a qué hora y qué te dicen.", style = MaterialTheme.typography.bodySmall)

            if (!granted) {
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(RojoSuave).padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Están bloqueadas en tu celular.", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                    Text(
                        "Permitir",
                        style = MaterialTheme.typography.labelLarge,
                        color = Morado,
                        modifier = Modifier.clip(RoundedCornerShape(50)).clickable { askPermission() }.padding(8.dp),
                    )
                }
            }

            // Atajos
            Text("Rápido", style = MaterialTheme.typography.titleSmall)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SelectChip("🔕 Pocas", selected = p == presetFew(p), onClick = { p = presetFew(p) })
                SelectChip("🙂 Normal", selected = p == presetNormal(p), onClick = { p = presetNormal(p) })
                SelectChip("🔔 Todas", selected = p == presetAll(p), onClick = { p = presetAll(p) })
                SelectChip("Apagar todo", selected = !p.anyOn, onClick = { p = presetOff(p) })
            }

            NotifSection("☀️", "En la mañana", "Cuánto puedes gastar hoy", p.morning, { p = p.copy(morning = it) }) {
                TimeStepper(p.morningHour, p.morningMinute) { h, m -> p = p.copy(morningHour = h, morningMinute = m) }
                ToggleLine("Cuánto puedes gastar hoy", p.morningLimit) { p = p.copy(morningLimit = it) }
                ToggleLine("Cómo van tus sobres", p.morningEnvelopes) { p = p.copy(morningEnvelopes = it) }
                ToggleLine("Aviso si a tu ritmo no llegas", p.morningForecast) { p = p.copy(morningForecast = it) }
                ToggleLine("\"Gastas más de lo normal en…\"", p.morningInsight) { p = p.copy(morningInsight = it) }
                PreviewLink { showPreview(NotifContent.SLOT_MORNING) }
                preview?.takeIf { it.first == NotifContent.SLOT_MORNING }?.let { (slot, list) ->
                    PreviewCard(slot, list) { preview = null }
                }
            }

            NotifSection("🌙", "En la noche", "Recordatorio o cómo te fue hoy", p.night, { p = p.copy(night = it) }) {
                TimeStepper(p.nightHour, p.nightMinute) { h, m -> p = p.copy(nightHour = h, nightMinute = m) }
                ToggleLine("No me escribas si ya registré algo hoy", p.nightSkipIfLogged) { p = p.copy(nightSkipIfLogged = it) }
                PreviewLink { showPreview(NotifContent.SLOT_NIGHT) }
                preview?.takeIf { it.first == NotifContent.SLOT_NIGHT }?.let { (slot, list) ->
                    PreviewCard(slot, list) { preview = null }
                }
            }

            NotifSection("🧾", "Pagos por vencer", "Pagos fijos y cuotas", p.payments, { p = p.copy(payments = it) }) {
                Text("¿Con cuánta anticipación?", style = MaterialTheme.typography.bodySmall)
                ChipsRow(NotifPrefs.DAYS_BEFORE_OPTIONS, p.paymentsDaysBefore, label = { d ->
                    when (d) { 0 -> "El mismo día"; 1 -> "1 día antes"; else -> "$d días antes" }
                }) { p = p.copy(paymentsDaysBefore = it) }
                ToggleLine("También tarjetas de crédito", p.cards) { p = p.copy(cards = it) }
                Text("Los pagos avisan aunque sea un día de silencio.", style = MaterialTheme.typography.bodySmall)
            }

            NotifSection("📦", "Sobres", "Cuando un sobre se va acabando", p.budget, { p = p.copy(budget = it) }) {
                Text("Avísame cuando use el…", style = MaterialTheme.typography.bodySmall)
                ChipsRow(NotifPrefs.THRESHOLD_OPTIONS, p.budgetThreshold, label = { "$it %" }) { p = p.copy(budgetThreshold = it) }
                Text("Una sola vez por sobre y por mes.", style = MaterialTheme.typography.bodySmall)
            }

            NotifSection("👋", "Si dejo de registrar", "Un recordatorio amable, sin culpa", p.inactivity, { p = p.copy(inactivity = it) }) {
                Text("Después de…", style = MaterialTheme.typography.bodySmall)
                ChipsRow(NotifPrefs.INACTIVITY_OPTIONS, p.inactivityDays, label = { "$it días" }) { p = p.copy(inactivityDays = it) }
            }

            NotifSection("💰", "Día de pago", "Registrar tu sueldo y apartar tu ahorro", p.payday, { p = p.copy(payday = it) }) {}
            NotifSection("🎁", "Gratificación y CTS", "En su mes, para repartirlas", p.extras, { p = p.copy(extras = it) }) {}
            NotifSection("🔍", "Revisar mis saldos", "Cada 7 días sin cuadrarlos", p.balances, { p = p.copy(balances = it) }) {}

            NotifSection("📊", "Resumen semanal", "Tu semana en 3 líneas", p.weekly, { p = p.copy(weekly = it) }) {
                Text("¿Qué día?", style = MaterialTheme.typography.bodySmall)
                WeekdayPicker(selected = setOf(p.weeklyDay), onToggle = { p = p.copy(weeklyDay = it) })
                TimeStepper(p.weeklyHour, 0, stepMinutes = 60) { h, _ -> p = p.copy(weeklyHour = h) }
                PreviewLink { showPreview(NotifContent.SLOT_WEEKLY) }
                preview?.takeIf { it.first == NotifContent.SLOT_WEEKLY }?.let { (slot, list) ->
                    PreviewCard(slot, list) { preview = null }
                }
            }

            // Días de silencio
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).border(1.dp, Borde, RoundedCornerShape(20.dp)).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("🤫  Días de silencio", style = MaterialTheme.typography.titleSmall)
                Text(
                    if (p.quietDays.isEmpty()) "Ninguno: te avisamos todos los días."
                    else "Sin avisos los " + p.quietDays.sorted().joinToString(", ") { WEEKDAY_NAMES[it - 1] } + " (salvo pagos por vencer).",
                    style = MaterialTheme.typography.bodySmall,
                )
                WeekdayPicker(selected = p.quietDays, onToggle = { d ->
                    p = p.copy(quietDays = if (d in p.quietDays) p.quietDays - d else p.quietDays + d)
                })
            }

            PrimaryButton(
                text = if (p != saved) "Guardar avisos" else "Guardado ✓",
                enabled = p != saved,
                onClick = {
                    vm.setNotif(p)
                    onToast("Avisos actualizados 🔔")
                },
            )
            Text(
                "Probar ahora",
                style = MaterialTheme.typography.labelLarge,
                color = Morado,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(50))
                    .clickable {
                        if (!granted) askPermission() else {
                            if (p != saved) vm.setNotif(p)
                            vm.testNotifications()
                            onToast("En unos segundos te llegan los avisos de prueba")
                        }
                    }
                    .padding(vertical = 12.dp),
            )
            Text(
                "La hora es aproximada: Android puede moverla unos minutos para cuidar la batería.",
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

// ---------- Atajos ----------

private fun presetFew(p: NotifPrefs) = p.copy(
    morning = true, morningLimit = true, morningEnvelopes = false, morningForecast = true, morningInsight = false,
    night = false, payments = true, cards = true, budget = false, inactivity = false,
    payday = true, extras = true, balances = false, weekly = false,
)

private fun presetNormal(p: NotifPrefs): NotifPrefs {
    val d = NotifPrefs()
    return p.copy(
        morning = d.morning, morningLimit = d.morningLimit, morningEnvelopes = d.morningEnvelopes,
        morningForecast = d.morningForecast, morningInsight = d.morningInsight,
        night = d.night, payments = d.payments, cards = d.cards, budget = d.budget, inactivity = d.inactivity,
        payday = d.payday, extras = d.extras, balances = d.balances, weekly = d.weekly,
    )
}

private fun presetAll(p: NotifPrefs) = p.copy(
    morning = true, morningLimit = true, morningEnvelopes = true, morningForecast = true, morningInsight = true,
    night = true, nightSkipIfLogged = false, payments = true, cards = true, budget = true, inactivity = true,
    payday = true, extras = true, balances = true, weekly = true,
)

private fun presetOff(p: NotifPrefs) = p.copy(
    morning = false, night = false, payments = false, cards = false, budget = false, inactivity = false,
    payday = false, extras = false, balances = false, weekly = false,
)

// ---------- Piezas ----------

@Composable
private fun NotifSection(
    emoji: String,
    title: String,
    subtitle: String,
    on: Boolean,
    onToggle: (Boolean) -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(if (on) Color(0xFFF7F5FF) else Color.White)
            .border(1.dp, if (on) MoradoSuave else Borde, RoundedCornerShape(20.dp))
            .padding(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(38.dp).clip(CircleShape).background(Color.White), contentAlignment = Alignment.Center) {
                Text(emoji, fontSize = 18.sp)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = Texto)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextoSuave)
            }
            Switch(checked = on, onCheckedChange = onToggle)
        }
        AnimatedVisibility(on, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
            Column(Modifier.padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp), content = content)
        }
    }
}

@Composable
private fun ToggleLine(label: String, on: Boolean, onToggle: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = on, onCheckedChange = onToggle)
    }
}

/** "− 8:30 +" en pasos de 15 minutos (o de 1 hora). */
@Composable
private fun TimeStepper(hour: Int, minute: Int, stepMinutes: Int = 15, onChange: (Int, Int) -> Unit) {
    fun shift(delta: Int) {
        val total = ((hour * 60 + minute + delta) % (24 * 60) + 24 * 60) % (24 * 60)
        onChange(total / 60, total % 60)
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("Hora", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        StepButton("−") { shift(-stepMinutes) }
        Text(
            NotifPrefs.time(hour, minute),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.width(64.dp),
        )
        StepButton("+") { shift(stepMinutes) }
    }
}

@Composable
private fun StepButton(label: String, onClick: () -> Unit) {
    Box(
        Modifier.size(36.dp).clip(CircleShape).background(MoradoSuave).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Text(label, style = MaterialTheme.typography.titleMedium, color = Morado) }
}

@Composable
private fun <T> ChipsRow(options: List<T>, selected: T, label: (T) -> String, onPick: (T) -> Unit) {
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { o -> SelectChip(label(o), selected = o == selected, onClick = { onPick(o) }) }
    }
}

/** L M M J V S D; [selected] usa 1 = lunes … 7 = domingo. */
@Composable
private fun WeekdayPicker(selected: Set<Int>, onToggle: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        WEEKDAYS.forEachIndexed { i, l ->
            val day = i + 1
            val on = day in selected
            Box(
                Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(if (on) Morado else Color.White)
                    .border(1.dp, if (on) Morado else Borde, CircleShape)
                    .clickable { onToggle(day) },
                contentAlignment = Alignment.Center,
            ) {
                Text(l, style = MaterialTheme.typography.labelLarge, color = if (on) Color.White else Texto)
            }
        }
    }
}

@Composable
private fun PreviewLink(onClick: () -> Unit) {
    Text(
        "👀 Ver ejemplo con mis datos de hoy",
        style = MaterialTheme.typography.labelLarge,
        color = Morado,
        modifier = Modifier.clip(RoundedCornerShape(50)).clickable(onClick = onClick).padding(vertical = 6.dp),
    )
}

@Composable
private fun PreviewCard(slot: String, list: List<NotifMessage>, onClose: () -> Unit) {
    val title = when (slot) {
        NotifContent.SLOT_MORNING -> "Así se vería en la mañana"
        NotifContent.SLOT_NIGHT -> "Así se vería en la noche"
        else -> "Así se vería tu resumen semanal"
    }
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Color(0xFF1B1B4B)).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = Color.White, modifier = Modifier.weight(1f))
            Text("✕", color = Color.White, modifier = Modifier.clip(CircleShape).clickable(onClick = onClose).padding(6.dp))
        }
        if (list.isEmpty()) {
            Text("Hoy no habría nada que avisar con estos ajustes.", style = MaterialTheme.typography.bodySmall, color = Color(0xFFCFCBF0))
        }
        list.forEach { m ->
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color.White).padding(12.dp)) {
                Text("Plata Diaria · ahora", style = MaterialTheme.typography.labelSmall, color = TextoSuave)
                Text(m.title, style = MaterialTheme.typography.titleSmall, color = Texto)
                Text(m.text, style = MaterialTheme.typography.bodySmall, color = Texto)
                if (m.action == NotifContent.ACTION_REGISTER) {
                    Spacer(Modifier.height(4.dp))
                    Text("REGISTRAR GASTO", style = MaterialTheme.typography.labelMedium, color = Morado)
                }
            }
        }
    }
}
