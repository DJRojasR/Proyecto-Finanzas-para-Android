package pe.platadiaria.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pe.platadiaria.domain.*
import pe.platadiaria.notify.Reminders
import pe.platadiaria.ui.components.*
import pe.platadiaria.ui.theme.*
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    data: CaudalData, onReminders: (Boolean) -> Unit, onShared: (Boolean) -> Unit, onEditCategories: () -> Unit, onUpdate: ((AppSettings) -> AppSettings) -> Unit,
    onQaNotif: (Boolean) -> Unit, onQaHour: (Int) -> Unit, onQaMode: (String) -> Unit, onQaPick: (String) -> Unit,
) {
    var editing by remember { mutableStateOf<String?>(null) }
    val s = data.settings; val cur = s.currency
    val period = PeriodMath.of(s, java.time.LocalDate.now())
    val streak = Streak.count(data.closes)
    val ctx = LocalContext.current
    // Permiso de notificaciones (Android 13+): primero se explica para qué, luego se pide.
    var rationale by remember { mutableStateOf<String?>(null) }
    var wants by remember { mutableStateOf<String?>(null) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) { if (wants == "qa") onQaNotif(true) else if (wants == "reminders") onReminders(true) }
        wants = null
    }
    val canNotify = Reminders.canNotify(ctx)
    val eligible = QuickSpend.eligible(data.envelopes)
    val roles = mapOf(Profile.ESTUDIANTE to "Estudiante", Profile.TRABAJADOR to "Trabajador", Profile.FREELANCE to "Freelance")

    Column(
        Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(top = 6.dp, bottom = 120.dp).navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Column(Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 4.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(Modifier.size(84.dp).glass(CircleShape, fill = .55f, border = .9f, blur = 30.dp, dy = 10.dp, shadowAlpha = .12f).clip(CircleShape).padding(top = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.Bottom)) {
                Box(Modifier.size(30.dp).background(Brush.radialGradient(0f to Color(0xFFFFF2EA), .45f to Color(0xFFFFB894), 1f to Color(0xFFE2774F)), CircleShape))
                Box(Modifier.size(46.dp, 30.dp).background(Brush.radialGradient(0f to Color(0xFF6B6F7A), .7f to CaudalColors.Ink), RoundedCornerShape(topStart = 23.dp, topEnd = 23.dp)))
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(s.name, style = ct(24, 700, tracking = -.02f))
                Text("${roles[s.profile] ?: ""} · ingreso ${period.adj}", style = CaudalType.Small)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Stat("Ahorrado", Money.fmt0(cur, data.goals.sumOf { it.amount }), Modifier.weight(1f))
            Column(Modifier.weight(1f).glass(RoundedCornerShape(22.dp), blur = 12.dp, dy = 4.dp, shadowAlpha = .05f).padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Racha", style = ct(11, 400, CaudalColors.InkMute))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) { LIcon(Lucide.flame, CaudalColors.Flame, 13.dp, fill = true); Text("$streak ${period.unitFor(streak)}", style = ct(15, 600), maxLines = 1) }
            }
            Stat("Metas", "${data.goals.size}", Modifier.weight(1f))
        }
        Text("Mi dinero", style = ct(13, 400, CaudalColors.InkSoft), modifier = Modifier.padding(start = 4.dp, top = 4.dp))
        Column(Modifier.fillMaxWidth().glass(RoundedCornerShape(26.dp)).padding(horizontal = 16.dp, vertical = 2.dp)) {
            val rows = listOf(
                Triple("Nombre", s.name, { editing = "name" } as (() -> Unit)?),
                Triple("Frecuencia de ingreso", PeriodMath.cap(period.adj), { editing = "freq" }),
                Triple("Ingreso por periodo", Money.fmt0(cur, s.income), { editing = "income" }),
                Triple("Categorías", "${data.envelopes.size} activas", onEditCategories),
                Triple("Moneda", cur, { editing = "cur" }),
            )
            rows.forEachIndexed { i, (l, v, f) ->
                Row(Modifier.fillMaxWidth().then(if (f != null) Modifier.clickable(MutableInteractionSource(), null) { f() } else Modifier)
                    .drawBehind { if (i < rows.size - 1) drawLine(Color(0x121D1D1F), Offset(0f, size.height), Offset(size.width, size.height), 1f) }.padding(vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(l, style = ct(15), modifier = Modifier.weight(1f)); Text(v, style = ct(14, 400, CaudalColors.InkSoft))
                    Text("›", style = ct(16, 400, CaudalColors.Ink.copy(alpha = .35f)))
                }
            }
        }
        Text("Acceso rápido", style = ct(13, 400, CaudalColors.InkSoft), modifier = Modifier.padding(start = 4.dp, top = 4.dp))
        Column(Modifier.fillMaxWidth().glass(RoundedCornerShape(26.dp)).padding(horizontal = 16.dp, vertical = 2.dp)) {
            Toggle("Notificación de gasto rápido", "Anota un gasto desde la barra de notificaciones, sin abrir la app", s.qaNotif && canNotify, true) { on ->
                if (!on) onQaNotif(false) else if (canNotify) onQaNotif(true) else rationale = "qa"
            }
            Toggle("Recordatorio diario", "¿Gastaste algo hoy?", s.remindersOn && canNotify, true) { on ->
                if (!on) onReminders(false) else if (canNotify) onReminders(true) else rationale = "reminders"
            }
            if (s.remindersOn && canNotify) Column(Modifier.padding(bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Hora", style = ct(13, 500, CaudalColors.InkSoft))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Reminders.HOURS.forEach { (h, label) ->
                        val on = s.qaHour == h
                        Text(label, style = ct(13, 600, if (on) Color.White else CaudalColors.Ink),
                            modifier = Modifier.clip(CaudalShapes.Chip).background(if (on) CaudalColors.Ink else Color.White.copy(alpha = .55f)).border(1.dp, Color.White.copy(alpha = .85f), CaudalShapes.Chip)
                                .pressable(.96f) { onQaHour(h) }.padding(horizontal = 14.dp, vertical = 8.dp))
                    }
                }
            }
            Column(Modifier.fillMaxWidth().drawBehind { drawLine(Color(0x121D1D1F), Offset(0f, 0f), Offset(size.width, 0f), 1f) }.padding(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Categorías del acceso rápido", style = ct(15))
                Segmented(listOf(QuickSpend.AUTO to "Las más usadas", QuickSpend.MANUAL to "Elegir yo"), s.qaMode, onQaMode)
                if (s.qaMode == QuickSpend.MANUAL) {
                    val picked = s.qaPick.count { id -> eligible.any { it.id == id } }
                    Text("Elige 2 categorías: serán los botones de la notificación ($picked de 2).", style = ct(12, 400, CaudalColors.InkMute))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        eligible.forEach { e ->
                            val on = e.id in s.qaPick
                            Text(e.name, style = ct(13, 600, if (on) Color.White else CaudalColors.Ink),
                                modifier = Modifier.clip(CaudalShapes.Chip).background(if (on) CaudalColors.Ink else Color.White.copy(alpha = .55f)).border(1.dp, Color.White.copy(alpha = .85f), CaudalShapes.Chip)
                                    .pressable(.96f) { onQaPick(e.id) }.padding(horizontal = 14.dp, vertical = 8.dp))
                        }
                    }
                } else Text("Se ofrecen las 2 categorías (no fijas) en las que más gastas.", style = ct(12, 400, CaudalColors.InkMute))
            }
        }
        Text("Preferencias", style = ct(13, 400, CaudalColors.InkSoft), modifier = Modifier.padding(start = 4.dp, top = 4.dp))
        Column(Modifier.fillMaxWidth().glass(RoundedCornerShape(26.dp)).padding(horizontal = 16.dp, vertical = 2.dp)) {
            Toggle("Dinero compartido", "Invita a tu pareja o familia", s.sharedOn, false, onShared)
        }
    }
    // Explica para qué se piden las notificaciones antes del aviso del sistema.
    GlassSheet(rationale != null, { rationale = null }) {
        Text("Permitir notificaciones", style = ct(20, 700, tracking = -.02f))
        Text(
            "Caudal usa las notificaciones para dos cosas: el botón de gasto rápido (anotar un gasto sin abrir la app) y el recordatorio diario «¿Gastaste algo hoy?». " +
                "No enviamos nada más. Puedes quitarlo cuando quieras desde aquí.",
            style = ct(14, 400, CaudalColors.InkSoft, lh = 20.sp),
        )
        PrimaryButton("Permitir", height = 52.dp, radius = 26.dp) {
            wants = rationale; rationale = null
            if (Build.VERSION.SDK_INT >= 33) launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        Box(Modifier.fillMaxWidth().height(52.dp).clip(RoundedCornerShape(26.dp)).background(Color.White.copy(alpha = .7f)).border(1.dp, Color.White.copy(alpha = .9f), RoundedCornerShape(26.dp)).pressable(.98f) { rationale = null }, contentAlignment = Alignment.Center) {
            Text("Ahora no", style = ct(16, 600))
        }
    }
    EditSheet(editing, s, { editing = null }, onUpdate)
}

@Composable
private fun Stat(label: String, value: String, modifier: Modifier) {
    Column(modifier.glass(RoundedCornerShape(22.dp), blur = 12.dp, dy = 4.dp, shadowAlpha = .05f).padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, style = ct(11, 400, CaudalColors.InkMute)); Text(value, style = ct(15, 600), maxLines = 1)
    }
}

@Composable
private fun Toggle(label: String, sub: String, on: Boolean, divider: Boolean, onChange: (Boolean) -> Unit) {
    val bg by animateColorAsState(if (on) CaudalColors.Mint else Color(0x261D1D1F), tween(250), label = "tg")
    val x by animateDpAsState(if (on) 20.dp else 0.dp, spring(.6f, 500f), label = "tx")
    Row(Modifier.fillMaxWidth().drawBehind { if (divider) drawLine(Color(0x121D1D1F), Offset(0f, size.height), Offset(size.width, size.height), 1f) }.padding(vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(Modifier.weight(1f)) { Text(label, style = ct(15)); Text(sub, style = ct(12, 400, CaudalColors.InkMute)) }
        Box(Modifier.size(52.dp, 32.dp).background(bg, RoundedCornerShape(16.dp)).clickable(MutableInteractionSource(), null) { onChange(!on) }.padding(2.dp)) {
            Box(Modifier.offset(x).size(28.dp).softShadow(CircleShape, 6.dp, 2.dp, Color(0x33000000)).background(Color.White, CircleShape))
        }
    }
}

/** Hoja de edición de un ajuste del perfil (nombre, frecuencia, ingreso o moneda). */
@Composable
private fun EditSheet(kind: String?, s: AppSettings, onDismiss: () -> Unit, onUpdate: ((AppSettings) -> AppSettings) -> Unit) {
    var last by remember { mutableStateOf(kind ?: "name") }
    if (kind != null) last = kind
    var name by remember(kind) { mutableStateOf(s.name) }
    var amt by remember(kind) { mutableStateOf(if (s.income % 1.0 == 0.0) s.income.toLong().toString() else s.income.toString()) }
    GlassSheet(kind != null, onDismiss) {
        when (last) {
            "name" -> {
                Text("Tu nombre", style = CaudalType.Section)
                androidx.compose.foundation.text.BasicTextField(name, { name = it.take(24) }, singleLine = true, textStyle = ct(20, 600),
                    modifier = Modifier.fillMaxWidth().background(Color.White.copy(alpha = .7f), CaudalShapes.Control).border(1.dp, Color.White, CaudalShapes.Control).padding(16.dp))
                PrimaryButton("Guardar", enabled = name.isNotBlank()) { onUpdate { it.copy(name = name.trim()) }; onDismiss() }
            }
            "freq" -> {
                Text("Frecuencia de ingreso", style = CaudalType.Section)
                Segmented(Frequency.entries.map { it to it.label }, s.freq, { f -> onUpdate { it.copy(freq = f) }; onDismiss() })
                Text("Cambiar la frecuencia cambia el periodo actual del presupuesto.", style = CaudalType.Tiny)
            }
            "income" -> {
                Text("Ingreso por periodo", style = CaudalType.Section)
                Text(s.currency + " " + amt.ifEmpty { "0" }, style = ct(40, 600, tracking = -.03f), modifier = Modifier.fillMaxWidth(), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                Keypad(amt) { amt = it }
                PrimaryButton("Guardar", enabled = (amt.toDoubleOrNull() ?: 0.0) > 0) { onUpdate { it.copy(income = amt.toDouble()) }; onDismiss() }
            }
            else -> {
                Text("Moneda", style = CaudalType.Section)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("S/", "$", "€", "Bs", "₡", "Q").forEach { c ->
                        val on = c == s.currency
                        Box(Modifier.weight(1f).clip(CaudalShapes.Chip).background(if (on) CaudalColors.Ink else Color.White.copy(alpha = .6f)).border(1.dp, Color.White, CaudalShapes.Chip).pressable(.96f) { onUpdate { it.copy(currency = c) }; onDismiss() }.padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
                            Text(c, style = ct(15, 600, if (on) Color.White else CaudalColors.Ink))
                        }
                    }
                }
            }
        }
    }
}
