package pe.platadiaria.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import pe.platadiaria.data.Debt
import pe.platadiaria.domain.Money
import pe.platadiaria.ui.AppCard
import pe.platadiaria.ui.FinanzasViewModel
import pe.platadiaria.ui.MoneyField
import pe.platadiaria.ui.PillTabs
import pe.platadiaria.ui.PrimaryButton
import pe.platadiaria.ui.fieldColors
import pe.platadiaria.ui.soles
import pe.platadiaria.ui.theme.Borde
import pe.platadiaria.ui.theme.Rojo
import pe.platadiaria.ui.theme.RojoSuave
import pe.platadiaria.ui.theme.TextoSuave
import pe.platadiaria.ui.theme.Verde
import pe.platadiaria.ui.theme.VerdeSuave

/** Cuaderno de "me deben / le debo". En la beta no cambia tu saldo. */
@Composable
fun DebtsContent(vm: FinanzasViewModel) {
    val debts by vm.debts.collectAsState()
    var person by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var iOwe by remember { mutableStateOf(false) }

    val open = debts.filter { !it.settled }
    val owedToMe = open.filter { !it.iOwe }.sumOf { it.amountCents }
    val iOweTotal = open.filter { it.iOwe }.sumOf { it.amountCents }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            TotalTile("Te deben", owedToMe, Verde, VerdeSuave, Modifier.weight(1f))
            TotalTile("Debes", iOweTotal, Rojo, RojoSuave, Modifier.weight(1f))
        }

        AppCard(Modifier.fillMaxWidth()) {
            Text("Anotar", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(10.dp))
            PillTabs(listOf("Me debe", "Le debo"), if (iOwe) 1 else 0, { iOwe = it == 1 }, Modifier.fillMaxWidth())
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = person,
                onValueChange = { person = it },
                label = { Text("¿Quién?") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = fieldColors(),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(8.dp))
            MoneyField(value = amount, onValueChange = { amount = it }, label = "Monto")
            Spacer(Modifier.height(12.dp))
            PrimaryButton(
                text = "Guardar",
                enabled = person.isNotBlank() && (Money.parseCents(amount) ?: 0L) > 0,
                onClick = {
                    vm.addDebt(person, Money.parseCents(amount) ?: 0L, iOwe)
                    person = ""; amount = ""
                },
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "Es solo un cuaderno: no cambia tu saldo. Si prestaste plata, regístrala también como gasto.",
                style = MaterialTheme.typography.bodySmall,
            )
        }

        if (debts.isEmpty()) {
            Text("No tienes deudas anotadas. ¡Bien!", style = MaterialTheme.typography.bodyMedium, color = TextoSuave)
        } else {
            AppCard(Modifier.fillMaxWidth(), padding = 8.dp) {
                debts.forEach { d ->
                    DebtRow(d, onToggle = { vm.toggleDebtSettled(d) }, onDelete = { vm.deleteDebt(d) })
                }
            }
        }
    }
}

@Composable
private fun TotalTile(label: String, cents: Long, color: Color, bg: Color, modifier: Modifier) {
    Column(
        modifier
            .clip(RoundedCornerShape(22.dp))
            .background(bg)
            .padding(16.dp),
    ) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = color)
        Text(soles(cents), style = MaterialTheme.typography.headlineSmall)
    }
}

@Composable
private fun DebtRow(d: Debt, onToggle: () -> Unit, onDelete: () -> Unit) {
    val color = if (d.iOwe) Rojo else Verde
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(30.dp)
                .clip(CircleShape)
                .background(if (d.settled) Verde else Color.White)
                .then(if (d.settled) Modifier else Modifier.background(Borde.copy(alpha = 0.5f)))
                .clickable(onClick = onToggle),
            contentAlignment = Alignment.Center,
        ) {
            if (d.settled) Icon(Icons.Rounded.Check, contentDescription = "Pagado", tint = Color.White, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                d.person,
                style = MaterialTheme.typography.titleSmall,
                textDecoration = if (d.settled) TextDecoration.LineThrough else null,
            )
            Text(
                when {
                    d.settled -> "Pagado"
                    d.iOwe -> "Le debes"
                    else -> "Te debe"
                },
                style = MaterialTheme.typography.bodySmall,
            )
        }
        Text(
            soles(d.amountCents),
            fontWeight = FontWeight.Bold,
            color = if (d.settled) TextoSuave else color,
        )
        IconButton(onClick = onDelete) { Icon(Icons.Rounded.Delete, contentDescription = "Eliminar", tint = TextoSuave) }
    }
}
