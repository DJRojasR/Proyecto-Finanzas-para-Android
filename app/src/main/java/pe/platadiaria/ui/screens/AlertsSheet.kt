package pe.platadiaria.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pe.platadiaria.data.SettingsState
import pe.platadiaria.ui.theme.Morado
import pe.platadiaria.ui.theme.MoradoSuave
import pe.platadiaria.ui.theme.Rojo
import pe.platadiaria.ui.theme.RojoSuave
import pe.platadiaria.ui.theme.Tarjeta
import pe.platadiaria.ui.theme.Texto
import pe.platadiaria.ui.theme.TextoSuave
import pe.platadiaria.ui.theme.Verde
import pe.platadiaria.ui.theme.VerdeSuave

/** Qué tan importante es un aviso: decide su color. */
enum class AlertTone { URGENTE, ATENCION, BUENO, INFO }

/** Un aviso dentro de la app (la campanita de Inicio). [onTap] lleva a donde se resuelve. */
data class AppAlert(
    val key: String,
    val emoji: String,
    val title: String,
    val text: String,
    val tone: AlertTone,
    val action: String? = null,
    val onTap: (() -> Unit)? = null,
)

/** Campanita al lado de la ruedita de Ajustes, con un globito rojo si hay avisos nuevos. */
@Composable
fun BellButton(count: Int, onClick: () -> Unit) {
    Box {
        Box(
            Modifier
                .size(44.dp)
                .shadow(6.dp, CircleShape, ambientColor = Morado.copy(alpha = 0.2f), spotColor = Morado.copy(alpha = 0.2f))
                .clip(CircleShape)
                .background(Tarjeta)
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                if (count > 0) Icons.Rounded.NotificationsActive else Icons.Rounded.Notifications,
                contentDescription = "Avisos",
                tint = Texto,
                modifier = Modifier.size(22.dp),
            )
        }
        if (count > 0) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(Rojo)
                    .border(2.dp, Color.White, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    if (count > 9) "9+" else "$count",
                    color = Color.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

/** Panel de avisos: lo que necesita tu atención hoy + acceso a la configuración de notificaciones. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlertsSheet(
    alerts: List<AppAlert>,
    settings: SettingsState,
    permissionGranted: Boolean,
    onAskPermission: () -> Unit,
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit,
) {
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
        ) {
            Text("Avisos 🔔", style = MaterialTheme.typography.titleLarge)
            Text(
                if (alerts.isEmpty()) "Todo en orden por ahora." else "Lo que necesita tu atención:",
                style = MaterialTheme.typography.bodySmall,
            )
            Spacer(Modifier.height(12.dp))

            Column(
                Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (alerts.isEmpty()) {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(VerdeSuave)
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text("✨", fontSize = 30.sp)
                        Spacer(Modifier.height(6.dp))
                        Text("No tienes avisos pendientes", style = MaterialTheme.typography.titleSmall, color = Verde)
                        Text("Te avisaremos de pagos, sobres y tu ritmo de gasto.", style = MaterialTheme.typography.bodySmall)
                    }
                }
                alerts.forEach { AlertRow(it, onDismiss) }
            }

            Spacer(Modifier.height(16.dp))
            // Estado y acceso a la configuración de notificaciones
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(MoradoSuave)
                    .clickable { onDismiss(); onOpenSettings() }
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier.size(40.dp).clip(CircleShape).background(Color.White),
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.Rounded.Settings, contentDescription = null, tint = Morado) }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Configurar notificaciones", style = MaterialTheme.typography.titleSmall, color = Morado)
                    Text(notifSummary(settings, permissionGranted), style = MaterialTheme.typography.bodySmall)
                }
                Text("›", color = Morado, fontSize = 22.sp)
            }
            if (!permissionGranted) {
                Spacer(Modifier.height(8.dp))
                Text(
                    "Activar notificaciones del celular",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(50))
                        .background(Morado)
                        .clickable(onClick = onAskPermission)
                        .padding(vertical = 12.dp),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun AlertRow(a: AppAlert, closeSheet: () -> Unit) {
    val (bg, accent) = when (a.tone) {
        AlertTone.URGENTE -> RojoSuave to Rojo
        AlertTone.ATENCION -> Color(0xFFFFF4DE) to Color(0xFFB7791F)
        AlertTone.BUENO -> VerdeSuave to Verde
        AlertTone.INFO -> Color(0xFFF6F5FB) to Morado
    }
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(bg)
            .then(if (a.onTap != null) Modifier.clickable { closeSheet(); a.onTap?.invoke() } else Modifier)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(40.dp).clip(CircleShape).background(Color.White),
            contentAlignment = Alignment.Center,
        ) { Text(a.emoji, fontSize = 18.sp) }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(a.title, style = MaterialTheme.typography.titleSmall, color = Texto)
            Text(a.text, style = MaterialTheme.typography.bodySmall, color = TextoSuave)
            if (a.action != null) {
                Spacer(Modifier.height(4.dp))
                Text(a.action + " ›", style = MaterialTheme.typography.labelLarge, color = accent)
            }
        }
    }
}

private fun notifSummary(s: SettingsState, granted: Boolean): String {
    if (!granted) return "Están desactivadas en el celular"
    val on = buildList {
        if (s.notifMorning) add("mañana ${s.morningHour}:00")
        if (s.notifNight) add("noche ${s.nightHour}:00")
        if (s.notifPayments) add("pagos")
    }
    return if (on.isEmpty()) "Todas apagadas" else "Activas: " + on.joinToString(" · ")
}
