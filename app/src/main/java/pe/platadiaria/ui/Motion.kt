package pe.platadiaria.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import pe.platadiaria.ui.theme.Texto

/*
 * Animaciones reutilizables de la app.
 *  - entrance(): las tarjetas entran desde abajo, una tras otra.
 *  - pressScale(): el elemento se "hunde" un poco al tocarlo y rebota.
 *  - AnimatedAmountText: los montos cuentan hacia arriba.
 */

/** Recuerda qué elementos ya hicieron su animación de entrada (para no repetirla al hacer scroll). */
class EntranceState {
    internal val played = HashSet<Int>()
}

@Composable
fun rememberEntranceState(): EntranceState = remember { EntranceState() }

/** Entrada escalonada: aparece con fundido, sube un poco y crece levemente. */
@Composable
fun Modifier.entrance(state: EntranceState, index: Int): Modifier {
    val already = index in state.played
    val progress = remember { Animatable(if (already) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (!already) {
            state.played += index
            delay(70L * index.coerceAtMost(8))
            progress.animateTo(1f, tween(durationMillis = 520, easing = FastOutSlowInEasing))
        }
    }
    return this.graphicsLayer {
        val p = progress.value
        alpha = p
        translationY = (1f - p) * 40.dp.toPx()
        val s = 0.96f + 0.04f * p
        scaleX = s
        scaleY = s
    }
}

/** Efecto de "botón de goma": se achica al presionar y rebota al soltar. */
@Composable
fun Modifier.pressScale(interaction: MutableInteractionSource, pressedScale: Float = 0.93f): Modifier {
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = spring(dampingRatio = 0.45f, stiffness = 600f),
        label = "pressScale",
    )
    return this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/** Monto que cuenta desde su valor anterior (o desde 0 la primera vez) hasta el nuevo. */
@Composable
fun AnimatedAmountText(
    cents: Long,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.displaySmall,
    color: Color = Texto,
    durationMillis: Int = 900,
) {
    val anim = remember { Animatable(0f) }
    LaunchedEffect(cents) {
        anim.animateTo(cents.toFloat(), tween(durationMillis, easing = FastOutSlowInEasing))
    }
    val done = !anim.isRunning && anim.targetValue == cents.toFloat()
    AmountText(if (done) cents else anim.value.toLong(), modifier, style, color)
}

/** Valor de 0 a 1 que se anima cada vez que cambia [key]; útil para "llenar" gráficos. */
@Composable
fun rememberGrow(key: Any?, durationMillis: Int = 800): Float {
    val anim = remember { Animatable(0f) }
    LaunchedEffect(key) {
        anim.snapTo(0f)
        anim.animateTo(1f, tween(durationMillis, easing = FastOutSlowInEasing))
    }
    return anim.value
}
