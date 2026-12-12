package pe.platadiaria.ui.components

import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import pe.platadiaria.ui.theme.CaudalColors

/*
 * Microanimaciones de Caudal (rama Rojas).
 * Reglas: cortas (150–700 ms), nunca bloquean el registro y respetan
 * "Escala de duración de animación = 0" del sistema (reducir movimiento).
 */

/** Verdadero si el usuario desactivó las animaciones en Opciones de desarrollador / Accesibilidad. */
@Composable
fun rememberReducedMotion(): Boolean {
    val ctx = LocalContext.current
    return remember {
        runCatching { Settings.Global.getFloat(ctx.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f }.getOrDefault(false)
    }
}

/**
 * Contador de dinero animado: interpola suavemente hacia [target] cada vez que cambia.
 * Con [countUpOnEnter] la primera vez cuenta desde 0.
 */
@Composable
fun animatedAmount(target: Double, durationMs: Int = 650, countUpOnEnter: Boolean = true): Double {
    val reduced = rememberReducedMotion()
    var from by remember { mutableDoubleStateOf(if (countUpOnEnter && !reduced) 0.0 else target) }
    var to by remember { mutableDoubleStateOf(target) }
    val p = remember { Animatable(if (countUpOnEnter && !reduced) 0f else 1f) }
    LaunchedEffect(target) {
        if (reduced) { from = target; to = target; p.snapTo(1f); return@LaunchedEffect }
        from += (to - from) * p.value
        to = target
        p.snapTo(0f)
        p.animateTo(1f, tween(durationMs, easing = FastOutSlowInEasing))
    }
    return if (p.value >= 1f) to else from + (to - from) * p.value
}

/** Igual que [animatedAmount] pero para enteros (racha, contadores). */
@Composable
fun animatedCount(target: Int, durationMs: Int = 600): Int = Math.round(animatedAmount(target.toDouble(), durationMs)).toInt()

/** Fracción que crece desde 0 al entrar y luego sigue a [target] (barras, anillos, gráficos). */
@Composable
fun animatedFraction(target: Float, durationMs: Int = 700, delayMs: Int = 0): Float {
    val reduced = rememberReducedMotion()
    val a = remember { Animatable(if (reduced) target else 0f) }
    LaunchedEffect(target) {
        if (reduced) { a.snapTo(target); return@LaunchedEffect }
        if (a.value == 0f && delayMs > 0) delay(delayMs.toLong())
        a.animateTo(target, tween(durationMs, easing = SheetEase))
    }
    return a.value
}

/** Entrada escalonada: aparece desde abajo con desvanecimiento, [index] × [stepMs] de retraso. */
fun Modifier.enterUp(index: Int, stepMs: Int = 60): Modifier = composed {
    val reduced = rememberReducedMotion()
    val p = remember { Animatable(if (reduced) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (reduced) return@LaunchedEffect
        delay(index * stepMs.toLong())
        p.animateTo(1f, tween(380, easing = SheetEase))
    }
    graphicsLayer { alpha = p.value; translationY = (1f - p.value) * 18.dp.toPx() }
}

/** Pequeño rebote (escala .6 → 1 con muelle) cuando [active] pasa a verdadero. Para iconos recién registrados. */
fun Modifier.popWhen(active: Boolean): Modifier = composed {
    val reduced = rememberReducedMotion()
    val s = remember { Animatable(1f) }
    LaunchedEffect(active) {
        if (active && !reduced) { s.snapTo(.6f); s.animateTo(1f, spring(dampingRatio = .42f, stiffness = 420f)) }
    }
    graphicsLayer { scaleX = s.value; scaleY = s.value }
}

/** Check animado: el círculo aparece con rebote y luego se dibuja el trazo. Se reinicia cuando cambia [trigger]. */
@Composable
fun AnimatedCheck(trigger: Any?, modifier: Modifier = Modifier, size: Dp = 22.dp, color: Color = CaudalColors.Mint) {
    val reduced = rememberReducedMotion()
    val p = remember(trigger) { Animatable(if (reduced) 1f else 0f) }
    LaunchedEffect(trigger) { if (!reduced) p.animateTo(1f, tween(520, easing = SheetEase)) }
    val measure = remember { PathMeasure() }
    Canvas(modifier.size(size)) {
        val s = this.size.minDimension
        val circle = (p.value / .45f).coerceIn(0f, 1f)
        val pop = if (circle < 1f) circle * 1.12f else 1f
        drawCircle(color, radius = s / 2f * pop)
        val t = ((p.value - .35f) / .65f).coerceIn(0f, 1f)
        if (t <= 0f) return@Canvas
        val full = Path().apply { moveTo(s * .28f, s * .52f); lineTo(s * .44f, s * .67f); lineTo(s * .73f, s * .37f) }
        measure.setPath(full, false)
        val seg = Path()
        measure.getSegment(0f, measure.length * t, seg, true)
        drawPath(seg, Color.White, style = Stroke(s * .11f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}
