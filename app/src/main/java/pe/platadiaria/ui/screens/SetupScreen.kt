package pe.platadiaria.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material3.Icon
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
import androidx.compose.ui.unit.dp
import pe.platadiaria.data.Profile
import pe.platadiaria.domain.Profiles
import pe.platadiaria.ui.IconTile
import pe.platadiaria.ui.PrimaryButton
import pe.platadiaria.ui.Styles
import pe.platadiaria.ui.theme.Borde
import pe.platadiaria.ui.theme.FondoDegradado
import pe.platadiaria.ui.theme.Morado
import pe.platadiaria.ui.theme.MoradoDegradado
import pe.platadiaria.ui.theme.MoradoSuave
import pe.platadiaria.ui.theme.Tarjeta
import pe.platadiaria.ui.theme.TextoSuave

/**
 * Bienvenida: una sola pregunta, "¿cómo recibes tu dinero?".
 * Con eso la app adapta categorías, textos y el cálculo de tu próxima plata.
 * Lo demás (saldos, fechas) se pide después, poco a poco, desde Inicio.
 */
@Composable
fun OnboardingScreen(onChoose: (Profile) -> Unit) {
    var selected by remember { mutableStateOf<Profile?>(null) }

    Column(
        Modifier
            .fillMaxSize()
            .background(FondoDegradado)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
    ) {
        Spacer(Modifier.height(24.dp))
        Box(
            Modifier
                .size(64.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(MoradoDegradado),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.Savings, contentDescription = null, tint = Color.White, modifier = Modifier.size(34.dp))
        }
        Spacer(Modifier.height(20.dp))
        Text("Hola, soy Plata Diaria", style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(8.dp))
        Text(
            "Cada día te digo cuánto puedes gastar sin quedarte en cero antes de tu próxima plata.",
            style = MaterialTheme.typography.bodyLarge,
            color = TextoSuave,
        )

        Spacer(Modifier.height(32.dp))
        Text("¿Cómo recibes tu dinero?", style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(4.dp))
        Text("Así adapto la app a ti. Puedes cambiarlo cuando quieras.", style = MaterialTheme.typography.bodySmall)
        Spacer(Modifier.height(16.dp))

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Profile.entries.forEach { p ->
                ProfileOption(p, selected = selected == p, onClick = { selected = p })
            }
        }

        Spacer(Modifier.height(28.dp))
        PrimaryButton(
            text = "Empezar",
            enabled = selected != null,
            onClick = { selected?.let(onChoose) },
        )
    }
}

@Composable
fun ProfileOption(p: Profile, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(24.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (selected) MoradoSuave else Tarjeta)
            .border(if (selected) 2.dp else 1.dp, if (selected) Morado else Borde, shape)
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconTile(Styles.profile(p), size = 52.dp, solid = true)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(Profiles.title(p), style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(2.dp))
            Text(Profiles.description(p), style = MaterialTheme.typography.bodySmall)
        }
        if (selected) {
            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = Morado)
        } else {
            Box(Modifier.size(22.dp).border(2.dp, Borde, CircleShape))
        }
    }
}
