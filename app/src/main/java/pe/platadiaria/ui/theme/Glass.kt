package pe.platadiaria.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.LayoutDirection

private val ShadowTint = Color(0xFF1E2850)

private fun outlinePath(shape: Shape, size: androidx.compose.ui.geometry.Size, d: androidx.compose.ui.unit.Density): Path {
    val o = shape.createOutline(size, LayoutDirection.Ltr, d)
    return Path().apply { when (o) { is Outline.Rounded -> addRoundRect(o.roundRect); is Outline.Rectangle -> addRect(o.rect); is Outline.Generic -> addPath(o.path) } }
}

/** Sombra suave como `box-shadow: 0 dy blur color`, dibujada solo FUERA de la forma (no se ve a través del vidrio). */
fun Modifier.softShadow(shape: Shape, blur: Dp = 30.dp, dy: Dp = 8.dp, color: Color = ShadowTint.copy(alpha = .08f)): Modifier = this.drawBehind {
    val path = outlinePath(shape, size, this)
    clipPath(path, ClipOp.Difference) {
        drawIntoCanvas { canvas ->
            val p = Paint().asFrameworkPaint().apply {
                isAntiAlias = true; this.color = android.graphics.Color.BLACK
                setShadowLayer(blur.toPx() / 2f, 0f, dy.toPx(), color.toArgb())
            }
            canvas.nativeCanvas.drawPath(path.asAndroidPath(), p)
        }
    }
}

/**
 * Vidrio translúcido ("liquid glass"): relleno blanco translúcido, borde de 1dp, brillo interior superior y sombra suave.
 * Compose no tiene backdrop-blur; el efecto se logra con las manchas de color difuminadas del fondo + esta translucidez.
 */
fun Modifier.glass(
    shape: Shape = CaudalShapes.Card, fill: Float = .42f, border: Float = .75f,
    blur: Dp = 30.dp, dy: Dp = 8.dp, shadowAlpha: Float = .08f,
): Modifier = this
    .softShadow(shape, blur, dy, ShadowTint.copy(alpha = shadowAlpha))
    .clip(shape)
    .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = fill + .08f), Color.White.copy(alpha = fill - .02f))))
    .drawBehind {
        // sombra interior superior: inset 0 1px 0 rgba(255,255,255,.9)
        clipPath(outlinePath(shape, size, this)) { drawLine(Color.White.copy(alpha = .9f), Offset(0f, .5.dp.toPx()), Offset(size.width, .5.dp.toPx()), 1.dp.toPx()) }
    }
    .border(1.dp, Color.White.copy(alpha = border), shape)

/** Mancha de color difuminada (círculo con degradado radial: se ve igual en todas las versiones de Android). */
data class Blob(val color: Long, val size: Int, val alpha: Float, val x: Int, val y: Int)

object Blobs {
    val Income = listOf(Blob(0xFF2FC4A0, 320, .40f, -80, -90), Blob(0xFF7C9BFF, 280, .40f, 230, 504))
    val Distribute = listOf(Blob(0xFFFF8A6B, 300, .40f, 190, -80), Blob(0xFF7C9BFF, 280, .40f, -140, 420))
    val Budget = listOf(Blob(0xFF7C9BFF, 300, .45f, 180, -60), Blob(0xFF2FC4A0, 260, .35f, -120, 420), Blob(0xFFFF8A6B, 240, .35f, 210, 644))
    val Add = listOf(Blob(0xFF7C9BFF, 300, .45f, -100, -80), Blob(0xFFFF8A6B, 280, .45f, 240, 300), Blob(0xFFC79BFF, 240, .35f, -60, 604))
    val Movements = listOf(Blob(0xFF2FC4A0, 300, .35f, 190, -80), Blob(0xFF7C9BFF, 280, .40f, -140, 380), Blob(0xFFFF8A6B, 240, .35f, 210, 644))
    val Calendar = listOf(Blob(0xFFFFC23D, 300, .40f, 190, -90), Blob(0xFF7C9BFF, 300, .40f, -140, 430))
    val Close = listOf(Blob(0xFF2FC4A0, 340, .45f, 20, -40), Blob(0xFFFFC23D, 260, .30f, 230, 544))
    val Profile = listOf(Blob(0xFFB07CFF, 300, .40f, -90, -80), Blob(0xFF2FC4A0, 300, .40f, 240, 460))
    /** Fondo de Inicio (p03). x,y = esquina superior izquierda en dp sobre 390×844. */
    val Home = listOf(Blob(0xFFFF8A6B, 300, .55f, 390 + 90 - 300, -60), Blob(0xFF7C9BFF, 280, .45f, -120, 340), Blob(0xFFC79BFF, 240, .40f, 390 + 80 - 240, 844 - 40 - 240))
}

@Composable
fun ScreenBackground(blobs: List<Blob> = Blobs.Home, content: @Composable BoxScope.() -> Unit) {
    Box(Modifier.fillMaxSize().background(CaudalColors.Bg)) {
        blobs.forEach { b ->
            Box(
                Modifier.offset(b.x.dp, b.y.dp).size(b.size.dp).drawBehind {
                    val r = size.minDimension * .85f
                    drawCircle(Brush.radialGradient(0f to Color(b.color).copy(alpha = b.alpha), .45f to Color(b.color).copy(alpha = b.alpha * .6f), 1f to Color.Transparent, center = center, radius = r), radius = r)
                }
            )
        }
        content()
    }
}
