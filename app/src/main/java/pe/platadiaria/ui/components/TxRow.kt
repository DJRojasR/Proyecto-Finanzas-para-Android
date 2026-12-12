package pe.platadiaria.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import pe.platadiaria.domain.*
import pe.platadiaria.ui.theme.*
import java.time.LocalDate

/** Fila de movimiento. `subtitle` = "Categoría · Hoy" (Agregar/Calendario) o solo la categoría (Movimientos). */
@Composable
fun TxRow(t: Tx, envs: List<Envelope>, cur: String, subtitle: String?, highlighted: Boolean = false, dot: Dp = 40.dp, iconSize: Dp = 18.dp, inset: Boolean = true, vPad: Dp = 10.dp) {
    val v = txVisual(t, envs)
    val inc = t.type == TxType.INGRESO
    val hl by animateColorAsState(if (highlighted) Color(0x2E2FC4A0) else Color.Transparent, tween(800), label = "hl")
    Row(
        Modifier.fillMaxWidth().then(if (inset) Modifier.padding(horizontal = 0.dp) else Modifier).background(hl, RoundedCornerShape(18.dp))
            .padding(horizontal = if (inset) 8.dp else 0.dp, vertical = vPad),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // El icono del movimiento recién guardado rebota una vez.
        androidx.compose.foundation.layout.Box(Modifier.popWhen(highlighted)) { IconDot(v.color, v.icon, dot, iconSize) }
        Column(Modifier.weight(1f)) {
            Text(t.note.ifBlank { v.label }, style = ct(15, 500), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle ?: v.label, style = CaudalType.Tiny)
        }
        Text((if (inc) "+ " else "− ") + Money.fmt(cur, t.amount), style = ct(15, 600, if (inc) CaudalColors.Positive else CaudalColors.Ink))
    }
}

fun subtitleWithDay(t: Tx, envs: List<Envelope>, today: LocalDate) = "${txVisual(t, envs).label} · ${PeriodMath.dayLabel(t.date, today)}"
