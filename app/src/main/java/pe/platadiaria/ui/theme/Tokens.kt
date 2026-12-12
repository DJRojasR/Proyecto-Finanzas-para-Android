package pe.platadiaria.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/** Tokens del diseño Caudal (README → Design Tokens). */
object CaudalColors {
    val Ink = Color(0xFF1D1D1F)
    val InkSoft = Color(0xFF1D1D1F).copy(alpha = .60f)
    val InkMute = Color(0xFF1D1D1F).copy(alpha = .55f)
    val Hairline = Color(0xFF1D1D1F).copy(alpha = .07f)
    val Track = Color(0xFF1D1D1F).copy(alpha = .07f)
    val Bg = Color(0xFFEEF0F4)
    val Positive = Color(0xFF1A8A57)
    val PositiveSoft = Color(0xFF2FC4A0)
    val PositiveText = Color(0xFF1F9D63)
    val Alert = Color(0xFFC8321F)
    val AlertSoft = Color(0xFFE0483A)
    val Flame = Color(0xFFFF7A59)
    val Gold = Color(0xFFFFD35A)
    val White = Color.White

    val Coral = Color(0xFFFF7A59)
    val Blue = Color(0xFF5B8CFF)
    val Violet = Color(0xFFB07CFF)
    val Mint = Color(0xFF2FC4A0)
    val Amber = Color(0xFFFFC23D)
    val Grey = Color(0xFFA9A4AD)
    val Pink = Color(0xFFFF6FAE)
    val Sky = Color(0xFF7CC6FF)
    /** Paleta B del diseño (categorías / metas). */
    val Palette = listOf(Coral, Blue, Violet, Mint, Amber, Grey)
}

object CaudalShapes {
    val Card = RoundedCornerShape(30.dp)
    val CardL = RoundedCornerShape(32.dp)
    val CardS = RoundedCornerShape(28.dp)
    val Radio = RoundedCornerShape(22.dp)
    val Control = RoundedCornerShape(20.dp)
    val Chip = RoundedCornerShape(16.dp)
    val Inner = RoundedCornerShape(18.dp)
    val Button = RoundedCornerShape(29.dp)
    val Sheet = RoundedCornerShape(topStart = 36.dp, topEnd = 36.dp)
}
