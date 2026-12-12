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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.hypot

data class DonutSlice(val id: String, val value: Double, val color: Color)

private val Overshoot = CubicBezierEasing(.3f, 1.5f, .5f, 1f)

/**
 * Dona de 240×240 (r=90, trazo 26, activo 36, extremos redondeados, hueco 30 sobre una circunferencia de 565).
 * Mantener pulsado `holdMs` sobre un segmento lo activa; el trazo se ensancha con rebote.
 */
@Composable
fun Donut(slices: List<DonutSlice>, active: String?, onActive: (String) -> Unit, holdMs: Long = 350) {
    val haptic = LocalHapticFeedback.current
    val total = slices.sumOf { it.value }
    val nz = slices.filter { it.value > 0 }
    val C = 2 * PI * 90
    val gap = if (nz.size > 1) 30.0 else 0.0
    val widths = nz.map { sl -> androidx.compose.runtime.key(sl.id) { animateFloatAsState(if (sl.id == active) 36f else 26f, tween(300, easing = Overshoot), label = "sw").value } }
    val alphas = nz.map { sl -> androidx.compose.runtime.key(sl.id) { animateFloatAsState(if (active != null && sl.id != active) .3f else 1f, tween(200), label = "op").value } }
    // Al entrar, la dona se dibuja en sentido horario desde las 12 (gráficos que se dibujan).
    val reveal = animatedFraction(1f, 900)
    val curSlices by rememberUpdatedState(nz)
    val curOnActive by rememberUpdatedState(onActive)

    // Ángulos (grados desde las 12 en sentido horario) de cada segmento, para localizar el toque.
    fun ranges(): List<Triple<String, Double, Double>> {
        var off = 0.0
        return curSlices.map { s -> val len = s.value / total * C; val a0 = (off + gap / 2) / C * 360; val a1 = (off + len - gap / 2) / C * 360; off += len; Triple(s.id, a0 - 4.0, a1 + 4.0) }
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
        drawCircle(Color(0x0F1D1D1F), radius = r, style = Stroke(26f * k))
        val limit = -90f + 360f * reveal
        var off = 0.0
        for ((i, s) in nz.withIndex()) {
            val len = s.value / total * C
            val sw = widths[i]
            val a0 = -90f + ((off + gap / 2) / C * 360).toFloat()
            val sweep = minOf((maxOf(len - gap, 0.5) / C * 360).toFloat(), limit - a0)
            if (sweep > 0f) drawArc(s.color.copy(alpha = alphas[i]), a0, sweep, false, topLeft, Size(r * 2, r * 2), style = Stroke(sw * k, cap = StrokeCap.Round))
            off += len
        }
    }
}
