package pe.platadiaria.ui.components

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.hypot

/**
 * Una porción por categoría del reparto: su tamaño es proporcional a `assigned`; el relleno, a `spent/assigned`
 * (rojo si se pasó). Un fijo sin pagar (`reserved`) se dibuja como anillo delgado.
 */
data class DonutArc(val id: String, val assigned: Double, val spent: Double, val color: Color, val reserved: Boolean)

private val Overshoot = CubicBezierEasing(.3f, 1.5f, .5f, 1f)
private val Over = Color(0xFFC8321F)

/**
 * Dona de 240×240 (r=90, trazo 26, activo 36, reservado 10; hueco de 6 sobre una circunferencia de 565).
 * Mantener pulsado `holdMs` sobre una porción la activa; el trazo se ensancha con rebote.
 */
@Composable
fun Donut(arcs: List<DonutArc>, active: String?, onActive: (String) -> Unit, holdMs: Long = 350) {
    val haptic = LocalHapticFeedback.current
    val nz = arcs.filter { it.assigned > 0 }
    val total = nz.sumOf { it.assigned }
    val C = 2 * PI * 90
    val gap = if (nz.size > 1) 6.0 else 0.0
    val widths = nz.map { a -> androidx.compose.runtime.key(a.id) { animateFloatAsState(if (a.reserved) 10f else if (a.id == active) 36f else 26f, tween(300, easing = Overshoot), label = "sw").value } }
    val dims = nz.map { a -> androidx.compose.runtime.key(a.id) { animateFloatAsState(if (active != null && a.id != active) 1f else 0f, tween(200), label = "dim").value } }
    val curArcs by rememberUpdatedState(nz)
    val curOnActive by rememberUpdatedState(onActive)

    // Ángulos (grados desde las 12 en sentido horario) de cada porción, para localizar el toque.
    fun ranges(): List<Triple<String, Double, Double>> {
        var off = 0.0
        return curArcs.map { s -> val len = s.assigned / total * C; val a0 = off / C * 360; val a1 = (off + len) / C * 360; off += len; Triple(s.id, a0, a1) }
    }

    Canvas(
        Modifier.size(240.dp).pointerInput(Unit) {
            awaitEachGesture {
                val down = awaitFirstDown()
                val c = Offset(size.width / 2f, size.height / 2f)
                val dx = down.position.x - c.x; val dy = down.position.y - c.y
                val k = size.width / 240f
                val dist = hypot(dx, dy) / k
                if (total <= 0 || dist < 62 || dist > 122) return@awaitEachGesture
                var ang = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())) + 90
                if (ang < 0) ang += 360
                val hit = ranges().firstOrNull { ang >= it.second && ang <= it.third }?.first ?: return@awaitEachGesture
                var released = false
                withTimeoutOrNull(holdMs) { waitForUpOrCancellation(); released = true }
                if (!released) { curOnActive(hit); haptic.performHapticFeedback(HapticFeedbackType.LongPress); waitForUpOrCancellation() }
            }
        }
    ) {
        val k = size.width / 240f
        val r = 90f * k
        val topLeft = Offset(center.x - r, center.y - r)
        if (nz.isEmpty()) { drawCircle(Color(0x0F1D1D1F), radius = r, style = Stroke(26f * k)); return@Canvas }
        var off = 0.0
        for ((i, a) in nz.withIndex()) {
            val len = a.assigned / total * C
            val dim = dims[i]
            val start = -90f + ((off + gap / 2) / C * 360).toFloat()
            // Fondo de la porción: su color a baja opacidad (apagado si hay otra activa).
            drawArc(a.color.copy(alpha = .22f - .14f * dim), start, (maxOf(len - gap, .5) / C * 360).toFloat(), false, topLeft, Size(r * 2, r * 2), style = Stroke(26f * k))
            val fill = if (a.reserved) len else minOf(1.0, a.spent / a.assigned) * len
            val col = if (!a.reserved && a.spent > a.assigned) Over else a.color
            val alpha = if (a.reserved) .75f - .45f * dim else 1f - .7f * dim
            drawArc(col.copy(alpha = alpha), start, (maxOf(minOf(fill, len) - gap, .01) / C * 360).toFloat(), false, topLeft, Size(r * 2, r * 2), style = Stroke(widths[i] * k))
            off += len
        }
    }
}
