package pe.platadiaria.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import kotlin.random.Random

private data class Piece(
    val x: Float, // 0..1 posición inicial horizontal
    val vx: Float, // velocidad horizontal (anchos por segundo)
    val vy: Float, // velocidad vertical inicial (altos por segundo, negativa = hacia arriba)
    val color: Color,
    val sizeDp: Float,
    val rotation: Float,
    val spin: Float,
)

private val confettiColors = listOf(
    Color(0xFF7B5CFA), Color(0xFFFF8A00), Color(0xFF1FA463), Color(0xFFE53E9C),
    Color(0xFF2F6BFF), Color(0xFFF2B705), Color(0xFF13A8C9),
)

/**
 * Lluvia de confeti. Cada vez que [trigger] cambia (y es > 0) se lanza una nueva ráfaga.
 * Se dibuja encima de todo: ponlo al final de un Box.
 */
@Composable
fun ConfettiBurst(trigger: Int, modifier: Modifier = Modifier) {
    if (trigger <= 0) return
    val pieces = remember(trigger) {
        val r = Random(trigger * 31 + 5)
        List(90) {
            Piece(
                x = 0.5f + (r.nextFloat() - 0.5f) * 0.3f,
                vx = (r.nextFloat() - 0.5f) * 0.9f,
                vy = -(0.7f + r.nextFloat() * 0.8f),
                color = confettiColors[r.nextInt(confettiColors.size)],
                sizeDp = 6f + r.nextFloat() * 6f,
                rotation = r.nextFloat() * 360f,
                spin = (r.nextFloat() - 0.5f) * 720f,
            )
        }
    }
    val progress = remember(trigger) { Animatable(0f) }
    LaunchedEffect(trigger) { progress.animateTo(1f, tween(2600, easing = LinearEasing)) }

    Canvas(modifier) {
        val p = progress.value
        if (p >= 1f) return@Canvas
        val time = p * 2.6f // segundos
        val gravity = 1.5f
        val alpha = if (p < 0.7f) 1f else (1f - p) / 0.3f
        pieces.forEach { c ->
            val x = (c.x + c.vx * time) * size.width
            val y = size.height * 0.45f + (c.vy * time + 0.5f * gravity * time * time) * size.height
            val w = c.sizeDp * density
            rotate(degrees = c.rotation + c.spin * time, pivot = Offset(x, y)) {
                drawRect(
                    color = c.color.copy(alpha = alpha.coerceIn(0f, 1f)),
                    topLeft = Offset(x - w / 2, y - w / 4),
                    size = Size(w, w / 2),
                )
            }
        }
    }
}
