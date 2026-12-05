package pe.platadiaria.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pe.platadiaria.ui.theme.Borde
import pe.platadiaria.ui.theme.Morado
import pe.platadiaria.ui.theme.MoradoSuave
import pe.platadiaria.ui.theme.Verde
import kotlin.math.ceil
import kotlin.math.floor

/** Dorado para las estrellas de hito (25/50/75/100 %). */
private val Oro = Color(0xFFF2B705)

private val milestoneFractions = listOf(0.25f, 0.5f, 0.75f, 1f)

/**
 * Avatar gamificado que "sube" una escalera de [steps] escalones según el progreso [fraction]
 * (0f..1f) de una meta: 0 % = escalón de abajo (izquierda), 100 % = escalón de arriba del todo
 * (derecha). Los escalones en los que caen los hitos 25/50/75/100 % se destacan con color y una
 * estrellita en cuanto el avatar los alcanza.
 *
 * Reemplaza (o acompaña) a la barra de progreso simple con algo más vistoso para las metas de
 * ahorro. El confeti de "meta completada" sigue viviendo donde ya estaba (GoalScreen.GoalDetail);
 * este composable solo dibuja la escalera y el avatar.
 */
@Composable
fun GoalStairsAvatar(
    fraction: Float,
    modifier: Modifier = Modifier,
    steps: Int = 6,
    avatar: String = "🧍",
) {
    val target = fraction.coerceIn(0f, 1f)
    val anim = remember { Animatable(0f) }
    LaunchedEffect(target) { anim.animateTo(target, tween(900, easing = FastOutSlowInEasing)) }
    val progress = anim.value

    val milestoneStepIndices = remember(steps) {
        milestoneFractions.map { m -> (ceil(m * steps).toInt() - 1).coerceIn(0, steps - 1) }.toSet()
    }

    BoxWithConstraints(modifier.fillMaxWidth().height(120.dp)) {
        // Se reserva una unidad extra arriba para que el avatar/estrella del escalón más alto no se corten.
        val stepWidth = maxWidth / steps
        val stepHeight = maxHeight / (steps + 1)
        val avatarSize = 32.dp.coerceAtMost(stepHeight * 0.95f)

        for (i in 0 until steps) {
            val stepTop = maxHeight - stepHeight * (i + 1)
            val reached = progress >= (i + 1f) / steps - 0.0001f
            val isMilestone = i in milestoneStepIndices
            Box(
                Modifier
                    .offset(x = stepWidth * i, y = stepTop)
                    .size(width = (stepWidth - 4.dp).coerceAtLeast(4.dp), height = stepHeight * (i + 1))
                    .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                    .background(
                        when {
                            reached && isMilestone -> Verde
                            reached -> Morado
                            else -> MoradoSuave
                        },
                    ),
            )
            if (isMilestone) {
                val starSize = (avatarSize * 0.6f).coerceAtLeast(12.dp)
                Box(
                    Modifier
                        .offset(x = stepWidth * i + stepWidth / 2 - starSize / 2, y = stepTop - starSize)
                        .size(starSize),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Rounded.Star,
                        contentDescription = null,
                        tint = if (reached) Oro else Borde,
                        modifier = Modifier.size(starSize),
                    )
                }
            }
        }

        // El avatar avanza de forma continua escalón por escalón según el progreso animado.
        val positionValue = progress * steps
        val stepIndex = floor(positionValue).toInt().coerceIn(0, steps - 1)
        val withinStep = (positionValue - stepIndex).coerceIn(0f, 1f)
        val avatarX = (stepWidth * stepIndex + stepWidth * withinStep - avatarSize / 2)
            .coerceIn(0.dp, (maxWidth - avatarSize).coerceAtLeast(0.dp))
        val avatarY = (maxHeight - stepHeight * (stepIndex + 1) - avatarSize)
            .coerceIn(0.dp, (maxHeight - avatarSize).coerceAtLeast(0.dp))

        Box(
            Modifier.offset(x = avatarX, y = avatarY).size(avatarSize),
            contentAlignment = Alignment.Center,
        ) {
            Text(avatar, fontSize = (avatarSize.value * 0.8f).sp)
        }
    }
}
