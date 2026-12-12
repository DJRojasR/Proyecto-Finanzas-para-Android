package pe.platadiaria.ui.components

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.EaseOutCubic
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * Escalera en espiral de 10 peldaños dibujada con una proyección 3D ortográfica propia (equivalente a
 * `rotateX(62deg) rotateZ(ang)` del diseño CSS). Se arrastra horizontalmente para girar (0.45°/px) y
 * arranca con una intro que gira de −150° a −38° en 1.8 s.
 */
private const val NS = 10
private const val STEP_ANGLE = 34f
private const val STEP_H = 20f
private const val R0 = 24f
private const val L = 96f
private val TILT = Math.toRadians(62.0)
private val C62 = cos(TILT).toFloat()
private val S62 = sin(TILT).toFloat()
private val AvatarEase = CubicBezierEasing(.45f, .05f, .3f, 1f)
private val Ink = Color(0xFF1D1D1F)

private fun mix(c: Color, pct: Int, other: Color = Color.White): Color {
    val p = pct / 100f
    return Color(c.red * p + other.red * (1 - p), c.green * p + other.green * (1 - p), c.blue * p + other.blue * (1 - p), 1f)
}

private class Item(val depth: Float, val draw: DrawScope.() -> Unit)

@Composable
fun Stair3D(
    color: Color, reached: Int, partial: Float, labels: List<String>, targetLabel: String, currency: String,
    jumpTick: Int, modifier: Modifier = Modifier,
) {
    var ang by remember { mutableFloatStateOf(-150f) }
    var dragged by remember { mutableStateOf(false) }
    var t by remember { mutableFloatStateOf(0f) }
    val density = LocalDensity.current.density

    // Intro: -150° → -38° en 1.8 s (ease-out cúbico).
    LaunchedEffect(Unit) { animate(-150f, -38f, animationSpec = tween(1800, easing = EaseOutCubic)) { v, _ -> if (!dragged) ang = v } }
    // Reloj para monedas, rebote, giro de moneda y brillo.
    LaunchedEffect(Unit) { val t0 = withFrameNanos { it }; while (true) withFrameNanos { t = (it - t0) / 1e9f } }

    // Avatar: sube por la espiral (1.3 s) hasta el peldaño alcanzado.
    val done = reached >= NS
    val k = reached - 1
    val tgtA = if (done) NS * STEP_ANGLE else k * STEP_ANGLE
    val tgtZ = if (done) NS * STEP_H + 6f else if (k < 0) -12f else k * STEP_H
    val tgtR = if (done) 0f else R0 + L * .6f
    val avA by animateFloatAsState(tgtA, tween(1300, easing = AvatarEase), label = "avA")
    val avZ by animateFloatAsState(tgtZ, tween(1300, easing = AvatarEase), label = "avZ")
    val avR by animateFloatAsState(tgtR, tween(1300, easing = AvatarEase), label = "avR")

    // Salto (0.8 s, tras 0.15 s) al aportar.
    val jump = remember { Animatable01() }
    LaunchedEffect(jumpTick) { if (jumpTick > 0) { kotlinx.coroutines.delay(150); jump.run(800) } }

    Box(modifier.fillMaxWidth().aspectRatio(358f / 410f)) {
        Canvas(
            Modifier.matchParentSizeCompat().pointerInput(Unit) {
                detectHorizontalDragGestures(onDragStart = { dragged = true }) { change, dx -> change.consume(); ang += dx / density * .45f }
            }
        ) {
            val kk = size.width / 358f
            val cx = 179f * kk; val cy = 318f * kk

            fun rot(T: Float): Pair<Float, Float> { val r = Math.toRadians(T.toDouble()); return cos(r).toFloat() to sin(r).toFloat() }
            fun proj(u: Float, v: Float, z: Float, T: Float): Offset {
                val (c, s) = rot(T); val x1 = u * c - v * s; val y1 = u * s + v * c
                return Offset(cx + x1 * kk, cy + (y1 * C62 - z * S62) * kk)
            }
            fun depth(u: Float, v: Float, z: Float, T: Float): Float {
                val (c, s) = rot(T); val y1 = u * s + v * c
                return y1 * S62 + z * C62
            }
            fun plane(T: Float, z: Float, block: DrawScope.() -> Unit) {
                val (c, s) = rot(T)
                val m = Matrix()
                m.values[Matrix.ScaleX] = c * kk; m.values[Matrix.SkewY] = s * C62 * kk
                m.values[Matrix.SkewX] = -s * kk; m.values[Matrix.ScaleY] = c * C62 * kk
                m.values[Matrix.TranslateX] = cx; m.values[Matrix.TranslateY] = cy - z * S62 * kk
                withTransform({ transform(m) }) { block() }
            }
            fun quad(a: Offset, b: Offset, c: Offset, d: Offset, fill: Color) {
                drawPath(Path().apply { moveTo(a.x, a.y); lineTo(b.x, b.y); lineTo(c.x, c.y); lineTo(d.x, d.y); close() }, fill)
            }
            /** Caras laterales visibles de una caja (u0..u1, v0..v1, zb..zt): normales hacia la cámara. */
            fun sides(u0: Float, v0: Float, u1: Float, v1: Float, zb: Float, zt: Float, T: Float, long: Color, short: Color) {
                val (c, s) = rot(T)
                if (c > 0) quad(proj(u0, v1, zt, T), proj(u1, v1, zt, T), proj(u1, v1, zb, T), proj(u0, v1, zb, T), long)
                if (c < 0) quad(proj(u0, v0, zt, T), proj(u1, v0, zt, T), proj(u1, v0, zb, T), proj(u0, v0, zb, T), long)
                if (s > 0) quad(proj(u1, v0, zt, T), proj(u1, v1, zt, T), proj(u1, v1, zb, T), proj(u1, v0, zb, T), short)
                if (s < 0) quad(proj(u0, v0, zt, T), proj(u0, v1, zt, T), proj(u0, v1, zb, T), proj(u0, v0, zb, T), short)
            }
            /** Elemento "billboard": siempre de frente a la cámara, anclado abajo-centro en `a`. */
            fun billboard(a: Offset, block: DrawScope.() -> Unit) = withTransform({ translate(a.x, a.y); scale(kk, kk, Offset.Zero) }) { block() }

            val items = ArrayList<Item>()

            // ---- Plataforma (siempre al fondo) ----
            items += Item(-1e6f) {
                // sombra proyectada
                plane(ang, -44f) { drawCircle(Brush.radialGradient(0f to Color(0x47464E8C), .68f to Color.Transparent, center = Offset.Zero, radius = 160f), 160f, Offset.Zero) }
                // cuerpo inferior (z -20) + frente
                val lowC = Color(0x8CBEC8E6)
                plane(ang, -20f) { drawCircle(lowC, 136f, Offset.Zero) }
                plane(ang, -12f) {
                    drawCircle(Color(0x47FFFFFF), 144f, Offset.Zero)          // anillo de 8px
                    drawCircle(Brush.radialGradient(0f to Color(0xF2FFFFFF), .72f to Color(0x80FFFFFF), center = Offset(-27f, -38f), radius = 190f), 136f, Offset.Zero)
                    drawCircle(Color.White, 136f, Offset.Zero, style = Stroke(1f))
                }
            }

            // ---- Columna central ----
            items += Item(depth(0f, 0f, 98f, ang)) {
                val (c, s) = rot(ang)
                val faceV = Brush.verticalGradient(listOf(Color.White, Color(0xFFE7EBF6)), startY = proj(0f, 0f, 208f, ang).y, endY = proj(0f, 0f, -12f, ang).y)
                val a = 11f
                fun f(u0: Float, v0: Float, u1: Float, v1: Float, br: Brush) = drawPath(Path().apply {
                    val p1 = proj(u0, v0, 208f, ang); val p2 = proj(u1, v1, 208f, ang); val p3 = proj(u1, v1, -12f, ang); val p4 = proj(u0, v0, -12f, ang)
                    moveTo(p1.x, p1.y); lineTo(p2.x, p2.y); lineTo(p3.x, p3.y); lineTo(p4.x, p4.y); close() }, br)
                if (c > 0) f(-a, a, a, a, faceV); if (c < 0) f(-a, -a, a, -a, faceV)
                if (s > 0) f(a, -a, a, a, SolidColor(Color(0xFFD1D6E7))); if (s < 0) f(-a, -a, -a, a, SolidColor(Color(0xFFD1D6E7)))
            }

            // ---- Peldaños ----
            val sideDone = color; val side2Done = mix(color, 72, Ink)
            for (i in 0 until NS) {
                val T = ang + i * STEP_ANGLE
                val zt = i * STEP_H
                val isDone = i < reached; val isCur = i == reached
                items += Item(depth(72f, 0f, zt - 5f, T)) {
                    sides(R0, -21f, R0 + L, 21f, zt - 10f, zt, T, if (isDone) sideDone else Color(0x73FFFFFF), if (isDone) side2Done else Color(0xB3D6DCEC))
                    plane(T, zt) {
                        val tl = Offset(R0, -21f); val sz = Size(L, 42f); val cr = CornerRadius(3f)
                        if (isCur) {
                            // brillo del peldaño actual: halo + aro de 2px
                            for (g in 1..4) drawRoundRect(color.copy(alpha = .10f), Offset(tl.x - g * 3f, tl.y - g * 3f), Size(sz.width + g * 6f, sz.height + g * 6f), CornerRadius(3f + g * 3f), style = Stroke(3f))
                            drawRoundRect(color, Offset(tl.x - 2f, tl.y - 2f), Size(sz.width + 4f, sz.height + 4f), CornerRadius(5f), style = Stroke(2f))
                        }
                        val brush: Brush = when {
                            isDone -> Brush.horizontalGradient(listOf(mix(color, 82), mix(color, 50)), startX = R0, endX = R0 + L)
                            isCur -> { val a = mix(color, 60); val b = Color(0x9EFFFFFF); val p = partial.coerceIn(0f, 1f)
                                Brush.horizontalGradient(0f to a, p to a, p to b, 1f to b, startX = R0, endX = R0 + L) }
                            else -> SolidColor(Color(0x99FFFFFF))
                        }
                        drawRoundRect(brush, tl, sz, cr)
                        drawRoundRect(if (isDone) mix(color, 40) else Color(0xF2FFFFFF), tl, sz, cr, style = Stroke(1f))
                        drawIntoCanvas { cv ->
                            val p = android.graphics.Paint().apply {
                                isAntiAlias = true; textSize = 10f; isFakeBoldText = true; textAlign = android.graphics.Paint.Align.RIGHT
                                this.color = if (isDone) 0xF2FFFFFF.toInt() else 0x6B1D1D1F
                            }
                            cv.nativeCanvas.drawText(labels.getOrElse(i) { "" }, R0 + L - 7f, 3.5f, p)
                        }
                    }
                }
            }

            // ---- Monedas flotantes en los 2 próximos peldaños ----
            listOf(reached, reached + 1).filter { it < NS }.forEachIndexed { j, i ->
                val T = ang + i * STEP_ANGLE
                val z = i * STEP_H + 34f
                items += Item(depth(72f, 0f, z, T) + 1f) {
                    val a = proj(82f, 0f, z, T)
                    val bob = floaty(t, 1.6f, j * .6f) * 8f
                    billboard(a) {
                        val spin = abs(cos(t * 2f * Math.PI.toFloat() / 2.6f))
                        withTransform({ translate(0f, -bob); scale(max(.12f, spin), 1f, Offset(0f, -11f)) }) {
                            goldCoin(Offset(0f, -11f), 11f, glow = 12f)
                            drawIntoCanvas { cv ->
                                val p = android.graphics.Paint().apply { isAntiAlias = true; textSize = 8f; isFakeBoldText = true; textAlign = android.graphics.Paint.Align.CENTER; this.color = 0xFFA8740F.toInt() }
                                cv.nativeCanvas.drawText(currency, 0f, -11f + 3f, p)
                            }
                        }
                    }
                }
            }

            // ---- Cima: plataforma de cristal, moneda dorada y bandera ----
            val zs = NS * STEP_H + 4f
            items += Item(1e6f - 3f) {
                plane(ang, zs) {
                    if (done) for (g in 1..5) drawCircle(Color(0xFFFFE08A).copy(alpha = .10f), 56f + 3f + g * 5f, Offset.Zero)
                    drawCircle(if (done) Color(0xFFFFE08A) else Color(0xE6FFFFFF), 56f + if (done) 3f else 1f, Offset.Zero)
                    drawCircle(Brush.radialGradient(0f to Color.White, 1f to Color(0xB3FFFFFF), center = Offset(-11f, -17f), radius = 90f), 56f, Offset.Zero)
                }
            }
            items += Item(1e6f - 2f) {
                val a = proj(0f, 0f, zs, ang)
                billboard(a) {
                    // haz de luz (clip-path trapecio), parpadea
                    val shine = .5f + .5f * (.5f - .5f * cos(t * 2f * Math.PI.toFloat() / 2.4f))
                    drawPath(Path().apply { moveTo(-30f + 18f, -110f); lineTo(-30f + 42f, -110f); lineTo(30f, 0f); lineTo(-30f, 0f); close() },
                        Brush.verticalGradient(listOf(Color(0x00FFECAA), Color(0x8CFFECAA)), startY = -110f, endY = 0f), alpha = shine)
                    drawRoundRect(Brush.verticalGradient(listOf(Color.White.copy(alpha = .95f), Color(0xE6E1E6F5)), startY = -20f, endY = 0f), Offset(-28f, -20f), Size(56f, 20f), CornerRadius(4f))
                    drawRoundRect(Color.White, Offset(-28f, -20f), Size(56f, 20f), CornerRadius(4f), style = Stroke(1f))
                    drawRoundRect(Brush.verticalGradient(listOf(Color.White, Color(0xFFE6EAF6)), startY = -30f, endY = -20f), Offset(-20f, -30f), Size(40f, 10f), CornerRadius(3f))
                    // moneda grande
                    val bob = floaty(t, 1.8f, 0f) * 8f
                    val spin = abs(cos(t * 2f * Math.PI.toFloat() / 4f))
                    withTransform({ translate(0f, -bob); scale(max(.12f, spin), 1f, Offset(0f, -65f)) }) {
                        goldCoin(Offset(0f, -65f), 27f, glow = 26f, ring = 3f)
                        drawIntoCanvas { cv ->
                            val p = android.graphics.Paint().apply { isAntiAlias = true; textSize = 20f; isFakeBoldText = true; textAlign = android.graphics.Paint.Align.CENTER; this.color = 0xFFA8740F.toInt(); letterSpacing = -.03f }
                            cv.nativeCanvas.drawText(currency, 0f, -65f + 7f, p)
                        }
                    }
                    // mástil y bandera con el monto objetivo
                    drawRoundRect(Ink, Offset(34f, -90f), Size(2f, 70f), CornerRadius(1f))
                    val paint = android.graphics.Paint().apply { isAntiAlias = true; textSize = 10f; isFakeBoldText = true; letterSpacing = .06f; this.color = 0xFFFFFFFF.toInt() }
                    val w = paint.measureText(targetLabel) + 16f
                    drawPath(Path().apply { addRoundRect(androidx.compose.ui.geometry.RoundRect(36f, -90f, 36f + w, -70f, CornerRadius(0f), CornerRadius(4f), CornerRadius(4f), CornerRadius(0f))) }, color)
                    drawIntoCanvas { it.nativeCanvas.drawText(targetLabel, 44f, -76f, paint) }
                }
            }

            // ---- Avatar (sombra en el suelo + cuerpo de frente) ----
            val onSummit = done
            val avDepth = if (onSummit) 1e6f else depth(72f, 0f, avZ, ang + avA) + 3f
            items += Item(avDepth) {
                val T = ang + avA
                val feet = proj(avR, 0f, avZ, T)
                plane(T, avZ) { withTransform({ translate(avR, 0f) }) { drawCircle(Color(0x4714192D), 13f, Offset.Zero) } }
                val (jy, jsy) = jump.value.let { jumpOffset(it) }
                val bob = floaty(t, 1.3f, 0f) * 4f
                billboard(feet) {
                    withTransform({ translate(0f, -4f - bob + jy); scale(1f, jsy, Offset(0f, 0f)) }) {
                        // cuerpo 26×30, cabeza 20 (gap 2) — origen abajo-centro
                        val bodyTop = -30f
                        drawPath(Path().apply { addRoundRect(androidx.compose.ui.geometry.RoundRect(-13f, bodyTop, 13f, 0f, CornerRadius(13f), CornerRadius(13f), CornerRadius(9f), CornerRadius(9f))) },
                            Brush.radialGradient(0f to Color(0xFF6B6F7A), .7f to Ink, center = Offset(-4f, bodyTop + 7f), radius = 28f))
                        drawCircle(Brush.radialGradient(0f to Color(0xFFFFF2EA), .45f to Color(0xFFFFB894), 1f to Color(0xFFE2774F), center = Offset(-3f, bodyTop - 2f - 14f), radius = 14f), 10f, Offset(0f, bodyTop - 2f - 10f))
                    }
                }
            }

            items.sortBy { it.depth }
            items.forEach { it.draw(this) }
        }
    }
}

// ---- utilidades de animación ----
/** Oscilación 0→1→0 (alternate ease-in-out) con periodo 2·dur y desfase `delay`. */
private fun floaty(t: Float, dur: Float, delay: Float): Float {
    val p = (((t - delay) / dur) % 2f + 2f) % 2f
    val x = if (p <= 1f) p else 2f - p
    return x * x * (3f - 2f * x)
}

private fun DrawScope.goldCoin(center: Offset, r: Float, glow: Float, ring: Float = 0f) {
    for (g in 1..4) drawCircle(Color(0xFFFFD35A).copy(alpha = .16f), r + glow * g / 5f, center)
    if (ring > 0f) drawCircle(Color.White.copy(alpha = .8f), r + ring, center)
    drawCircle(Brush.radialGradient(0f to Color(0xFFFFF6C9), .55f to Color(0xFFFFD35A), 1f to Color(0xFFE2A52A), center = Offset(center.x - r * .3f, center.y - r * .4f), radius = r * 1.6f), r, center)
}

private class Animatable01 {
    var value by mutableFloatStateOf(1f)
    suspend fun run(ms: Int) { animate(0f, 1f, animationSpec = tween(ms, easing = CubicBezierEasing(.3f, .7f, .4f, 1f))) { v, _ -> value = v } }
}

/** Keyframes jumpA: 0%→0, 25%→-26 (scaleY 1.05), 50%→0 (scaleY .9), 62%→-7, 75%→0. */
private fun jumpOffset(p: Float): Pair<Float, Float> {
    fun lerp(a: Float, b: Float, x: Float) = a + (b - a) * x
    return when {
        p < .25f -> lerp(0f, -26f, p / .25f) to lerp(1f, 1.05f, p / .25f)
        p < .50f -> lerp(-26f, 0f, (p - .25f) / .25f) to lerp(1.05f, .9f, (p - .25f) / .25f)
        p < .62f -> lerp(0f, -7f, (p - .5f) / .12f) to lerp(.9f, 1f, (p - .5f) / .12f)
        p < .75f -> lerp(-7f, 0f, (p - .62f) / .13f) to 1f
        else -> 0f to 1f
    }
}

private fun Modifier.matchParentSizeCompat(): Modifier = this.then(Modifier.fillMaxWidth().aspectRatio(358f / 410f))
