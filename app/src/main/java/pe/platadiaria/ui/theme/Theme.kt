package pe.platadiaria.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// ---- Paleta (inspirada en los ejemplos: morado + azul noche + lavanda) ----
val Morado = Color(0xFF7B5CFA)
val MoradoOscuro = Color(0xFF5A3FE0)
val MoradoSuave = Color(0xFFEDE8FF)
val Noche = Color(0xFF12123F)
val NocheClaro = Color(0xFF26265E)
val Fondo = Color(0xFFF6F5FB)
val Lavanda = Color(0xFFE9E3FF)
val Tarjeta = Color.White
val Texto = Color(0xFF16162B)
val TextoSuave = Color(0xFF62627A) // 4,5:1 o más sobre fondos claros (WCAG AA)
val Borde = Color(0xFFE8E6F0)
val Verde = Color(0xFF15803D) // más oscuro: los montos en verde se leen bien sobre blanco
val VerdeSuave = Color(0xFFE3F6EC)
val Rojo = Color(0xFFD02F3A) // más oscuro: contraste ≥ 4,5:1
val RojoSuave = Color(0xFFFDE8E8)
val Azul = Color(0xFF3D63F5)
val AzulSuave = Color(0xFFE6ECFF)

/** Fondo de las pantallas: lavanda arriba que se desvanece a gris claro. */
val FondoDegradado = Brush.verticalGradient(0f to Lavanda, 0.35f to Fondo, 1f to Fondo)

/** Degradado de la tarjeta oscura principal. */
val NocheDegradado = Brush.linearGradient(listOf(Noche, Color(0xFF1E1B5E)))

/** Degradado morado de botones y barras de progreso. */
val MoradoDegradado = Brush.horizontalGradient(listOf(Color(0xFF5B4BDB), Morado))

private val colors = lightColorScheme(
    primary = Morado,
    onPrimary = Color.White,
    primaryContainer = MoradoSuave,
    onPrimaryContainer = MoradoOscuro,
    secondary = Noche,
    onSecondary = Color.White,
    background = Fondo,
    onBackground = Texto,
    surface = Tarjeta,
    onSurface = Texto,
    surfaceVariant = Color(0xFFF1EFF8),
    onSurfaceVariant = TextoSuave,
    surfaceContainerLow = Tarjeta,
    surfaceContainer = Tarjeta,
    surfaceContainerHigh = Tarjeta,
    outline = Borde,
    outlineVariant = Borde,
    error = Rojo,
)

private val typography = Typography(
    displaySmall = TextStyle(fontSize = 38.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp),
    headlineMedium = TextStyle(fontSize = 26.sp, fontWeight = FontWeight.Bold),
    headlineSmall = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.Bold),
    titleLarge = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.SemiBold),
    titleMedium = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.SemiBold),
    titleSmall = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
    bodyLarge = TextStyle(fontSize = 16.sp),
    bodyMedium = TextStyle(fontSize = 14.sp),
    bodySmall = TextStyle(fontSize = 12.sp, color = TextoSuave),
    labelLarge = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
    labelMedium = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Medium),
    labelSmall = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Medium),
)

private val shapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun PlataTheme(content: @Composable () -> Unit) {
    // La beta usa siempre el tema claro (el diseño está pensado así).
    MaterialTheme(colorScheme = colors, typography = typography, shapes = shapes, content = content)
}
