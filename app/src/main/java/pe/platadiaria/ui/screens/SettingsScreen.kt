package pe.platadiaria.ui.screens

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
import pe.platadiaria.ui.SheetKind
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

        Text("¿Cómo recibes tu dinero?", style = MaterialTheme.typography.titleMedium)
        Text("Cambia las categorías, los textos y cómo calculamos tu próxima plata.", style = MaterialTheme.typography.bodySmall)
        Profile.entries.forEach { p ->
            ProfileOption(p, selected = p == profile, onClick = { vm.setProfile(p) })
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

        AppCard(Modifier.fillMaxWidth(), onClick = { nav.openSheet(SheetKind.BALANCES) }) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconTile(Look(Icons.Rounded.AccountBalanceWallet, Morado), size = 44.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Saldos y pagos fijos", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "Tienes ${soles(dash.totalAvailableCents)} · fijos ${soles(settings.fixedPendingCents)}",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                Text("›", style = MaterialTheme.typography.titleLarge, color = Morado)
            }
        }

        Text(
            "Plata Diaria 0.2 beta · tus datos se guardan solo en este celular.",
            style = MaterialTheme.typography.bodySmall,
        )
    }
}
