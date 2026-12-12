package pe.platadiaria.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

/** Estilo de texto del diseño: tamaño/peso/tracking en em, con números tabulares. */
fun ct(size: Int, weight: Int = 400, color: Color = CaudalColors.Ink, tracking: Float = 0f, lh: TextUnit = TextUnit.Unspecified) = TextStyle(
    fontFamily = FontFamily.SansSerif, fontSize = size.sp, fontWeight = FontWeight(weight), color = color,
    letterSpacing = tracking.em, fontFeatureSettings = "tnum", lineHeight = lh,
)

object CaudalType {
    val ScreenTitle = ct(32, 700, tracking = -.025f)
    val Hero = ct(46, 600, tracking = -.035f, lh = 46.sp)
    val Section = ct(17, 600)
    val Body = ct(15)
    val BodyStrong = ct(15, 600)
    val Small = ct(13, color = CaudalColors.InkSoft)
    val Tiny = ct(12, color = CaudalColors.InkMute)
}
