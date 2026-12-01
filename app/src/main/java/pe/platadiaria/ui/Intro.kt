package pe.platadiaria.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import pe.platadiaria.ui.theme.Morado
import pe.platadiaria.ui.theme.Noche
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random

/**
 * Animación de entrada (≈2 s). Se puede saltar tocando la pantalla.
 *
 *  1. La moneda aparece girando y rebota.
 *  2. Aparece "Plata Diaria" desde abajo y luego la frase.
 *  3. La moneda crece y todo se desvanece hacia la app.
 *
 * [onReveal] se llama justo antes de desvanecerse (para que la app empiece a dibujarse debajo)
 * y [onFinished] cuando la intro ya no se ve.
 */
@Composable
fun IntroAnimation(onReveal: () -> Unit, onFinished: () -> Unit) {
    val coinScale = remember { Animatable(0.3f) }
    val coinTurn = remember { Animatable(-720f) }
    val title = remember { Animatable(0f) }
    val tagline = remember { Animatable(0f) }
    val exit = remember { Animatable(0f) }
    var done by remember { mutableStateOf(false) }

    fun finish() {
        if (!done) {
            done = true
            onReveal()
            onFinished()
        }
    }

    LaunchedEffect(Unit) {
        launch { coinScale.animateTo(1f, spring(dampingRatio = 0.42f, stiffness = 140f)) }
        coinTurn.animateTo(0f, tween(1000, easing = FastOutSlowInEasing))
        title.animateTo(1f, tween(420, easing = FastOutSlowInEasing))
        tagline.animateTo(1f, tween(380))
        delay(420)
        onReveal()
        exit.animateTo(1f, tween(480, easing = FastOutSlowInEasing))
        if (!done) {
            done = true
            onFinished()
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = 1f - exit.value }
            .background(Brush.verticalGradient(listOf(Noche, Color(0xFF241C6B), Noche)))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { finish() },
        contentAlignment = Alignment.Center,
    ) {
        Sparkles(Modifier.fillMaxSize())

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Coin(
                Modifier
                    .size(124.dp)
                    .graphicsLayer {
                        val grow = 1f + exit.value * 0.8f
                        scaleX = coinScale.value * grow
                        scaleY = coinScale.value * grow
                        rotationY = coinTurn.value
                        cameraDistance = 14f * density
                    },
                showFace = isFront(coinTurn.value),
            )
            Spacer(Modifier.height(28.dp))
            Text(
                "Plata Diaria",
                color = Color.White,
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.graphicsLayer {
                    alpha = title.value * (1f - exit.value)
                    translationY = (1f - title.value) * 24.dp.toPx()
                },
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "Tu plata, día a día",
                color = Color.White.copy(alpha = 0.7f),
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.graphicsLayer {
                    alpha = tagline.value * (1f - exit.value)
                    translationY = (1f - tagline.value) * 12.dp.toPx()
                },
            )
        }

        Text(
            "Toca para saltar",
            color = Color.White.copy(alpha = 0.35f),
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 48.dp)
                .graphicsLayer { alpha = tagline.value * (1f - exit.value) },
        )
    }
}

/** Mientras la moneda gira, el "S/" solo se ve cuando está de frente. */
private fun isFront(degrees: Float): Boolean {
    val a = abs(degrees) % 360f
    return a < 90f || a > 270f
}

@Composable
private fun Coin(modifier: Modifier, showFace: Boolean) {
    Box(
        modifier
            .clip(CircleShape)
            .background(Brush.linearGradient(listOf(Color(0xFF9B83FF), Morado, Color(0xFF4B32C9))))
            .border(5.dp, Color.White.copy(alpha = 0.85f), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(92.dp)
                .border(2.dp, Color.White.copy(alpha = 0.35f), CircleShape),
        )
        if (showFace) {
            Text("S/", color = Color.White, fontSize = 40.sp, fontWeight = FontWeight.Black)
        }
    }
}

/** Puntitos que brillan y suben lentamente, como monedas lejanas. */
@Composable
private fun Sparkles(modifier: Modifier) {
    val dots = remember {
        val r = Random(7)
        List(26) { Triple(r.nextFloat(), r.nextFloat(), r.nextFloat()) } // x, y, fase
    }
    val transition = rememberInfiniteTransition(label = "sparkles")
    val t by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Restart),
        label = "sparklesTime",
    )
    Canvas(modifier) {
        dots.forEach { (x, y, phase) ->
            val wave = (sin(((t + phase) * 2 * PI).toFloat()) + 1f) / 2f
            val yy = ((y - t * 0.08f + 1f) % 1f) * size.height
            drawCircle(
                color = Color.White.copy(alpha = 0.12f + 0.5f * wave),
                radius = (1.5f + 2.5f * phase) * density,
                center = Offset(x * size.width, yy),
            )
        }
    }
}
