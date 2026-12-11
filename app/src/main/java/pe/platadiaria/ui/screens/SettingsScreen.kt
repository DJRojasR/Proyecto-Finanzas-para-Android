package pe.platadiaria.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material3.TextButton
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import pe.platadiaria.notify.Notifier
import pe.platadiaria.ui.theme.RojoSuave
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.ui.text.input.KeyboardCapitalization
import pe.platadiaria.domain.Money
import pe.platadiaria.ui.MoneyField
import pe.platadiaria.ui.fieldColors
import pe.platadiaria.ui.theme.TextoSuave
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.SouthWest
import androidx.compose.material3.Switch
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import pe.platadiaria.data.Profile
import pe.platadiaria.domain.Profiles
import pe.platadiaria.ui.AppCard
import pe.platadiaria.ui.CircleIconButton
import pe.platadiaria.ui.FinanzasViewModel
import pe.platadiaria.ui.IconTile
import pe.platadiaria.ui.Look
import pe.platadiaria.ui.Nav
import pe.platadiaria.ui.PrimaryButton
import pe.platadiaria.ui.Screen
import pe.platadiaria.ui.SheetKind
import pe.platadiaria.ui.Styles
import pe.platadiaria.ui.soles
import pe.platadiaria.ui.theme.Morado

@Composable
fun SettingsScreen(vm: FinanzasViewModel, nav: Nav) {
    val settings by vm.settings.collectAsState()
    val dash by vm.dashboard.collectAsState()
    val profile = settings.profile ?: Profile.ESTUDIANTE
    var type by remember(settings.scheduleType) { mutableStateOf(settings.scheduleType) }
    var value by remember(settings.scheduleValue) { mutableStateOf(settings.scheduleValue) }
    val changed = type != settings.scheduleType || value != settings.scheduleValue
    var name by remember(settings.userName) { mutableStateOf(settings.userName) }
    var nMorning by remember(settings.notifMorning) { mutableStateOf(settings.notifMorning) }
    var nMorningH by remember(settings.morningHour) { mutableIntStateOf(settings.morningHour) }
    var nNight by remember(settings.notifNight) { mutableStateOf(settings.notifNight) }
    var nNightH by remember(settings.nightHour) { mutableIntStateOf(settings.nightHour) }
    var nPay by remember(settings.notifPayments) { mutableStateOf(settings.notifPayments) }
    val context = LocalContext.current
    var notifGranted by remember { mutableStateOf(Notifier.hasPermission(context)) }
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) {
            vm.exportCsv(context.contentResolver, uri) { n ->
                nav.toast(if (n >= 0) "Listo: exporté $n movimientos 📄" else "No se pudo guardar el archivo")
            }
        }
    }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        vm.markNotifAsked()
        notifGranted = ok
        if (!ok) nav.toast("Actívalas en Ajustes de Android → Apps → Plata Diaria → Notificaciones")
    }
    fun askPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
        else nav.toast("Actívalas en Ajustes de Android → Apps → Plata Diaria → Notificaciones")
    }
    var gratiOn by remember(settings.gratiEnabled) { mutableStateOf(settings.gratiEnabled) }
    var ctsOn by remember(settings.ctsEnabled) { mutableStateOf(settings.ctsEnabled) }
    var grati by remember(settings.gratiCents) { mutableStateOf(if (settings.gratiCents > 0) Money.toInput(settings.gratiCents) else "") }
    var cts by remember(settings.ctsCents) { mutableStateOf(if (settings.ctsCents > 0) Money.toInput(settings.ctsCents) else "") }
    var salary by remember(settings.salaryCents) {
        mutableStateOf(if (settings.salaryCents > 0) Money.toInput(settings.salaryCents) else "")
    }
    var showIncomeSources by remember { mutableStateOf(false) }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 40.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CircleIconButton(Icons.Rounded.ArrowBack, "Volver", onClick = nav.back)
            Spacer(Modifier.width(14.dp))
            Text("Ajustes", style = MaterialTheme.typography.titleLarge)
        }

        // Tu nombre
        AppCard(Modifier.fillMaxWidth()) {
            Text("Tu nombre", style = MaterialTheme.typography.titleMedium)
            Text("Así te saludamos en Inicio.", style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = name,
                onValueChange = { if (it.length <= 24) name = it },
                placeholder = { Text("Tu nombre", color = TextoSuave) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = fieldColors(),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                modifier = Modifier.fillMaxWidth(),
            )
            AnimatedVisibility(visible = name.trim() != settings.userName) {
                Column {
                    Spacer(Modifier.height(10.dp))
                    PrimaryButton("Guardar nombre", onClick = { vm.setName(name); nav.toast("¡Listo, ${name.trim().ifBlank { "amigo" }}!") })
                }
            }
        }

        // Perfil + cuestionario
        AppCard(Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconTile(Styles.profile(profile), size = 52.dp, solid = true)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text("Tu perfil", style = MaterialTheme.typography.bodySmall)
                    Text(Profiles.shortName(profile), style = MaterialTheme.typography.titleLarge)
                    Text(Profiles.description(profile), style = MaterialTheme.typography.bodySmall)
                }
            }
            Spacer(Modifier.height(12.dp))
            PrimaryButton("Volver a responder el cuestionario", onClick = nav.openQuiz)
            Spacer(Modifier.height(4.dp))
            Text(
                "Puedes cambiar de estudiante a trabajador (o al revés). Tus movimientos, metas y billeteras no se borran.",
                style = MaterialTheme.typography.bodySmall,
            )
        }

        Spacer(Modifier.height(4.dp))
        AppCard(Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Mostrar \"Hoy puedes gastar\"", style = MaterialTheme.typography.titleMedium)
                    Text(
                        if (settings.showDaily) "Inicio te dice cuánto gastar hoy, con pronóstico y \"¿Puedo comprarlo?\"."
                        else "Modo solo sobres: Inicio muestra tus categorías del mes, sin monto diario.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                Spacer(Modifier.width(8.dp))
                Switch(checked = settings.showDaily, onCheckedChange = vm::setShowDaily)
            }
        }

        Spacer(Modifier.height(4.dp))
        AppCard(Modifier.fillMaxWidth()) {
            Text(Profiles.nextIncomeQuestion(profile), style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(12.dp))
            ScheduleEditor(profile, type, value, onChange = { t, v -> type = t; value = v })
            if (changed) {
                Spacer(Modifier.height(12.dp))
                PrimaryButton("Guardar calendario", onClick = { vm.setSchedule(type, value) })
            }
        }

        // Sueldo (solo perfil sueldo fijo)
        AnimatedVisibility(visible = profile == Profile.SUELDO) {
            AppCard(Modifier.fillMaxWidth()) {
                Text("Tu sueldo", style = MaterialTheme.typography.titleMedium)
                Text(
                    "El día de pago te propondremos registrarlo con un toque.",
                    style = MaterialTheme.typography.bodySmall,
                )
                Spacer(Modifier.height(10.dp))
                MoneyField(value = salary, onValueChange = { salary = it }, label = "¿Cuánto recibes en cada pago?")
                val salaryCents = Money.parseCents(salary) ?: 0L
                AnimatedVisibility(visible = salaryCents != settings.salaryCents) {
                    Column {
                        Spacer(Modifier.height(10.dp))
                        PrimaryButton("Guardar sueldo", onClick = { vm.setSalary(salaryCents); nav.toast("Sueldo guardado") })
                    }
                }
            }
        }

        // Notificaciones
        AppCard(Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconTile(Look(Icons.Rounded.Notifications, Morado), size = 44.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Notificaciones", style = MaterialTheme.typography.titleSmall)
                    Text("La hora es aproximada (Android puede moverla unos minutos).", style = MaterialTheme.typography.bodySmall)
                }
            }
            if (!notifGranted) {
                Spacer(Modifier.height(10.dp))
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(RojoSuave).padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Las notificaciones están desactivadas en tu celular.", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                    TextButton(onClick = { askPermission() }) { Text("Permitir") }
                }
            }
            Spacer(Modifier.height(6.dp))
            NotifRow("Mañana: cuánto puedes gastar hoy", nMorning, { nMorning = it }, hour = nMorningH, onHour = { nMorningH = it.coerceIn(5, 12) })
            NotifRow("Noche: cómo te fue / recordatorio", nNight, { nNight = it }, hour = nNightH, onHour = { nNightH = it.coerceIn(17, 23) })
            NotifRow("Pagos, tarjetas, gratificación y CTS", nPay, { nPay = it }, hour = null, onHour = {})
            val changedN = nMorning != settings.notifMorning || nNight != settings.notifNight || nPay != settings.notifPayments ||
                nMorningH != settings.morningHour || nNightH != settings.nightHour
            AnimatedVisibility(visible = changedN) {
                Column {
                    Spacer(Modifier.height(8.dp))
                    PrimaryButton("Guardar avisos", onClick = {
                        vm.setNotifications(nMorning, nMorningH, nNight, nNightH, nPay)
                        nav.toast("Avisos actualizados 🔔")
                    })
                }
            }
            TextButton(onClick = {
                if (!notifGranted) askPermission() else { vm.testNotifications(); nav.toast("En unos segundos te llegan 2 avisos de prueba") }
            }) { Text("Probar ahora") }
        }

        // Gratificación y CTS (solo sueldo fijo)
        AnimatedVisibility(visible = profile == Profile.SUELDO) {
            AppCard(Modifier.fillMaxWidth()) {
                Text("Gratificación y CTS", style = MaterialTheme.typography.titleMedium)
                Text(
                    "En su mes te avisamos para registrarla con un toque y repartirla (fondo de emergencia, metas, para ti).",
                    style = MaterialTheme.typography.bodySmall,
                )
                Spacer(Modifier.height(8.dp))
                ExtraToggle("Gratificación (julio y diciembre)", gratiOn, { gratiOn = it }, grati, { grati = it })
                ExtraToggle("CTS (mayo y noviembre)", ctsOn, { ctsOn = it }, cts, { cts = it })
                val changedExtras = gratiOn != settings.gratiEnabled || ctsOn != settings.ctsEnabled ||
                    (Money.parseCents(grati) ?: 0L) != settings.gratiCents || (Money.parseCents(cts) ?: 0L) != settings.ctsCents
                AnimatedVisibility(visible = changedExtras) {
                    Column {
                        Spacer(Modifier.height(10.dp))
                        PrimaryButton("Guardar", onClick = {
                            vm.setExtras(gratiOn, Money.parseCents(grati) ?: 0L, ctsOn, Money.parseCents(cts) ?: 0L)
                            nav.toast("Listo, te avisaremos en su mes")
                        })
                    }
                }
            }
        }

        AppCard(Modifier.fillMaxWidth(), onClick = { showIncomeSources = true }) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconTile(Look(Icons.Rounded.SouthWest, Morado), size = 44.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Fuentes de ingreso", style = MaterialTheme.typography.titleSmall)
                    Text("Papá, medio tiempo, propinas… y cada cuánto llegan", style = MaterialTheme.typography.bodySmall)
                }
                Text("›", style = MaterialTheme.typography.titleLarge, color = Morado)
            }
        }

        AppCard(Modifier.fillMaxWidth(), onClick = { nav.openSheet(SheetKind.ACCOUNTS) }) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconTile(Look(Icons.Rounded.CreditCard, Morado), size = 44.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Mis billeteras y tarjetas", style = MaterialTheme.typography.titleSmall)
                    Text("Agrega bancos, billeteras digitales o tarjetas de crédito", style = MaterialTheme.typography.bodySmall)
                }
                Text("›", style = MaterialTheme.typography.titleLarge, color = Morado)
            }
        }

        AppCard(Modifier.fillMaxWidth(), onClick = { nav.openSheet(SheetKind.BALANCES) }) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconTile(Look(Icons.Rounded.AccountBalanceWallet, Morado), size = 44.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Saldos y otros pagos", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "Tienes ${soles(dash.totalAvailableCents)} · otros pagos ${soles(settings.fixedPendingCents)}",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                Text("›", style = MaterialTheme.typography.titleLarge, color = Morado)
            }
        }

        // Tus datos: exportar y respaldo
        AppCard(Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconTile(Look(Icons.Rounded.FileDownload, Morado), size = 44.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Tus datos", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "Descarga todos tus movimientos en un archivo que abre Excel o Google Sheets.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            PrimaryButton(
                text = "Exportar movimientos (CSV)",
                onClick = { exportLauncher.launch("plata-diaria-${java.time.LocalDate.now()}.csv") },
            )
            Spacer(Modifier.height(10.dp))
            Text(
                "Respaldo: si tienes activada la copia de seguridad de Google en tu celular (Ajustes de Android → Google → Copia de seguridad), " +
                    "Android guarda tus datos de Plata Diaria y los recupera al instalar la app en un celular nuevo.",
                style = MaterialTheme.typography.bodySmall,
            )
        }

        AppCard(Modifier.fillMaxWidth(), onClick = { nav.go(Screen.PROXIMAMENTE) }) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconTile(Look(Icons.Rounded.AutoAwesome, Morado), size = 44.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Próximamente e ideas", style = MaterialTheme.typography.titleSmall)
                    Text("Lo que viene en la app y tus ideas anotadas", style = MaterialTheme.typography.bodySmall)
                }
                Text("›", style = MaterialTheme.typography.titleLarge, color = Morado)
            }
        }

        Text(
            "Plata Diaria 0.12 beta · tus datos se guardan solo en este celular.",
            style = MaterialTheme.typography.bodySmall,
        )
    }

    if (showIncomeSources) {
        IncomeSourcesSheet(vm = vm, onDismiss = { showIncomeSources = false })
    }
}

@Composable
private fun ExtraToggle(label: String, on: Boolean, onToggle: (Boolean) -> Unit, amount: String, onAmount: (String) -> Unit) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
            Switch(checked = on, onCheckedChange = onToggle)
        }
        AnimatedVisibility(visible = on) {
            MoneyField(value = amount, onValueChange = onAmount, label = "¿Cuánto te depositan aprox.?")
        }
    }
}

@Composable
private fun NotifRow(label: String, on: Boolean, onToggle: (Boolean) -> Unit, hour: Int?, onHour: (Int) -> Unit) {
    Column(Modifier.padding(vertical = 4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            Switch(checked = on, onCheckedChange = onToggle)
        }
        if (hour != null) {
            AnimatedVisibility(visible = on) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Hora", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                    TextButton(onClick = { onHour(hour - 1) }) { Text("−") }
                    Text(String.format(java.util.Locale.US, "%02d:00", hour), style = MaterialTheme.typography.titleMedium)
                    TextButton(onClick = { onHour(hour + 1) }) { Text("+") }
                }
            }
        }
    }
}
