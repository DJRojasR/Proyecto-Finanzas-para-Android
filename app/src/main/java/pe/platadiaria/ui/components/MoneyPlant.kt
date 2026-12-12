package pe.platadiaria.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/*
 * Planta de dinero: alternativa a la escalera 3D para ver el progreso de una meta.
 * - 0 %: semilla en la maceta.
 * - Cada 10 % brota una hoja (10 hojas = 10 peldaños) y en su punta aparece una moneda.
 * - 100 %: la planta florece con el color de la meta.
 * Al aportar cae una moneda a la maceta y la planta da un pequeño estirón.
 * Se dibuja en unidades de diseño 358×410 (mismo lienzo que Stair3D).
 */

private const val CX = 179f
private const val SOIL = 332f
private const val H = 245f
private val LeafLight = Color(0xFF4CC48C)
private val LeafDark = Color(0xFF2E9466)
private val StemColor = Color(0xFF2F8A5B)
private val Gold = Color(0xFFFFD35A)
private val GoldDark = Color(0xFFE2A52A)

@Composable
fun MoneyPlant(color: Color, fraction: Float, jumpTick: Int, modifier: Modifier = Modifier) {
    val reduced = rememberReducedMotion()
    val target = fraction.coerceIn(0f, 1f)
    // Crece desde la semilla al abrir la pantalla y luego sigue cada aporte.
    val growth = animatedFraction(target, 1400)
    val bloomTarget by animateFloatAsState(
        if (target >= 1f) 1f else 0f,
        if (reduced) snap<Float>() else spring<Float>(dampingRatio = .45f, stiffness = 140f), label = "bloom",
    )
    // La flor solo abre cuando el tallo terminó de crecer.
    val bloom = bloomTarget * ((growth - .96f) / .04f).coerceIn(0f, 1f)

    // Reloj para el vaivén de las hojas y el brillo de las monedas.
    var t by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(reduced) {
        if (reduced) return@LaunchedEffect
        val t0 = withFrameNanos { it }
        while (true) withFrameNanos { t = (it - t0) / 1e9f }
    }

    // Moneda que cae a la maceta al aportar.
    val drop = remember { Animatable(0f) }
    val firstTick = remember { jumpTick } // al cambiar de vista no debe caer una moneda sola
    LaunchedEffect(jumpTick) {
        if (jumpTick != firstTick && !reduced) { drop.snapTo(0f); drop.animateTo(1f, tween(1000, easing = LinearEasing)) }
    }

    Canvas(modifier.fillMaxWidth().aspectRatio(358f / 410f)) {
        val kk = size.width / 358f
        withTransform({ scale(kk, kk, Offset.Zero) }) {
            drawPlant(color, growth, bloom, t, drop.value)
        }
    }
}

private fun easeOutBack(x: Float): Float {
    val c1 = 1.70158f; val c3 = c1 + 1f; val u = x - 1f
    return 1f + c3 * u * u * u + c1 * u * u
}

private fun DrawScope.drawPlant(color: Color, growth: Float, bloom: Float, t: Float, drop: Float) {
    val sway = sin(t * 1.3f) * .6f
    val pulse = if (drop > .6f) sin((drop - .6f) / .4f * PI.toFloat()) * .06f else 0f

    // ---- Sombra y maceta ----
    drawOval(Color(0x24464E8C), Offset(CX - 80f, 390f), Size(160f, 20f))
    val pot = Path().apply {
        moveTo(CX - 58f, 342f); lineTo(CX + 58f, 342f); lineTo(CX + 44f, 398f)
        quadraticTo(CX, 404f, CX - 44f, 398f); close()
    }
    drawPath(pot, Brush.horizontalGradient(listOf(Color(0xFFEE9A70), Color(0xFFD9744A), Color(0xFFBF5E38)), startX = CX - 58f, endX = CX + 58f))
    // Moneda grabada en la maceta
    drawCircle(Gold, 12f, Offset(CX, 371f))
    drawCircle(GoldDark, 12f, Offset(CX, 371f), style = Stroke(2f))
    drawCircle(GoldDark.copy(alpha = .6f), 6.5f, Offset(CX, 371f), style = Stroke(1.5f))
    // Borde y tierra
    drawRoundRect(Color(0xFFF2A67E), Offset(CX - 66f, 326f), Size(132f, 18f), CornerRadius(8f))
    drawOval(Color(0xFF6B4A3A), Offset(CX - 56f, SOIL - 6f), Size(112f, 12f))

    // ---- Semilla (0 %) ----
    if (growth <= .001f) {
        val bob = sin(t * 2f) * 1.2f
        drawOval(Color(0xFF8A5A3C), Offset(CX - 7f, SOIL - 10f + bob), Size(14f, 10f))
        drawOval(Color.White.copy(alpha = .25f), Offset(CX - 4f, SOIL - 9f + bob), Size(5f, 3f))
    }

    // ---- Tallo ----
    val h = if (growth <= .001f) 0f else max(16f, H * growth) * (1f + pulse)
    fun pt(p: Float) = Offset(CX + sin(p * 3.2f) * 7f * p + sway * p * p * 16f, SOIL - h * p)
    if (h > 0f) {
        val stem = Path()
        for (k in 0..24) { val o = pt(k / 24f); if (k == 0) stem.moveTo(o.x, o.y) else stem.lineTo(o.x, o.y) }
        drawPath(stem, StemColor, style = Stroke(4f + 3f * growth, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }

    // ---- Hojas: la hoja i brota entre el i·10 % y el (i+1)·10 % de la meta ----
    for (i in 0 until 10) {
        val s = (growth * 10f - i).coerceIn(0f, 1f)
        if (s <= 0f || h <= 0f) continue
        val base = pt(min(H * (i + .5f) / 10f, h) / h)
        val left = i % 2 == 0
        val len = (36f - i * 1.4f) * easeOutBack(s)
        val wid = len * .42f
        val side = if (left) -1f else 1f
        val angle = (if (left) -150f else -30f) - side * sway * 8f - side * (1f - s) * 30f
        rotate(angle, pivot = base) {
            val leaf = Path().apply {
                moveTo(base.x, base.y)
                quadraticTo(base.x + len * .5f, base.y - wid, base.x + len, base.y)
                quadraticTo(base.x + len * .5f, base.y + wid, base.x, base.y)
                close()
            }
            drawPath(leaf, Brush.linearGradient(listOf(LeafDark, LeafLight), start = base, end = Offset(base.x + len, base.y)))
            drawLine(Color.White.copy(alpha = .35f), base, Offset(base.x + len * .85f, base.y), strokeWidth = 1.2f)
            // Moneda en la punta de cada hoja completa
            if (s >= 1f) {
                val tip = Offset(base.x + len + 5f, base.y)
                drawCircle(Gold, 5.5f, tip)
                drawCircle(GoldDark, 5.5f, tip, style = Stroke(1.3f))
                drawCircle(Color.White.copy(alpha = .45f + .4f * sin(t * 3f + i)), 1.7f, tip + Offset(-1.8f, -1.8f))
            }
        }
    }

    // ---- Botón o flor en la punta ----
    if (h > 0f) {
        val top = pt(1f)
        if (bloom > .01f) {
            val r = 16f * bloom
            for (k in 0 until 6) rotate(k * 60f + sway * 5f, pivot = top) {
                drawOval(color, Offset(top.x - r * .45f, top.y - r * 1.75f), Size(r * .9f, r * 1.45f))
                drawOval(Color.White.copy(alpha = .25f), Offset(top.x - r * .2f, top.y - r * 1.6f), Size(r * .4f, r * .7f))
            }
            drawCircle(Gold, 7.5f * bloom, top)
            drawCircle(GoldDark, 7.5f * bloom, top, style = Stroke(1.5f))
        } else {
            val bs = 4f + 4f * growth
            drawOval(color.copy(alpha = .9f), Offset(top.x - bs * .6f, top.y - bs * 1.6f), Size(bs * 1.2f, bs * 1.8f))
            drawOval(LeafDark, Offset(top.x - bs * .7f, top.y - bs * .6f), Size(bs * 1.4f, bs * .8f))
        }
    }

    // ---- Moneda que cae al aportar + destellos al tocar la tierra ----
    if (drop > .001f && drop < .6f) {
        val u = drop / .6f
        val y = 30f + (SOIL - 8f - 30f) * u * u
        val x = CX + 34f * (1f - u)
        val w = max(.2f, abs(cos(u * 10f)))
        drawOval(Gold, Offset(x - 8f * w, y - 8f), Size(16f * w, 16f))
        drawOval(GoldDark, Offset(x - 8f * w, y - 8f), Size(16f * w, 16f), style = Stroke(1.5f))
    } else if (drop >= .6f && drop < 1f) {
        val u = (drop - .6f) / .4f
        for (k in 0 until 6) {
            val a = (-160f + k * 28f) * PI.toFloat() / 180f
            val d = 10f + 26f * u
            drawCircle(Gold.copy(alpha = 1f - u), 2.6f, Offset(CX + cos(a) * d, SOIL - 4f + sin(a) * d))
        }
    }
}
