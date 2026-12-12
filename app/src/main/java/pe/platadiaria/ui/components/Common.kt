package pe.platadiaria.ui.components

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import pe.platadiaria.domain.Tx
import pe.platadiaria.domain.TxType
import pe.platadiaria.domain.Envelope
import pe.platadiaria.ui.theme.*

/** Verdadero mientras hay una hoja abierta: la barra inferior se oculta (la hoja la cubre, como en el diseño). */
val LocalSheetOpen = androidx.compose.runtime.compositionLocalOf<androidx.compose.runtime.MutableState<Boolean>> { androidx.compose.runtime.mutableStateOf(false) }

val SheetEase = CubicBezierEasing(.2f, .9f, .3f, 1f)
fun c(v: Long) = Color(v)

/** Pantalla estándar: cabecera (subtítulo + título 32/700) y contenido con scroll, separación 14. */
@Composable
fun ScreenScaffold(subtitle: String, title: String, trailing: (@Composable () -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 6.dp).padding(bottom = 120.dp).navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp).padding(top = 4.dp, bottom = 2.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(subtitle, style = CaudalType.Small)
                Text(title, style = CaudalType.ScreenTitle)
            }
            trailing?.invoke()
        }
        content()
    }
}

@Composable
fun GlassCard(modifier: Modifier = Modifier, shape: Shape = CaudalShapes.Card, padding: PaddingValues = PaddingValues(20.dp), content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.fillMaxWidth().glass(shape).padding(padding), content = content)
}

/** Círculo con icono (categorías y movimientos). */
@Composable
fun IconDot(color: Color, icon: String, size: Dp = 40.dp, iconSize: Dp = 18.dp, shadowed: Boolean = false) {
    Box(
        Modifier.size(size).then(if (shadowed) Modifier.shadow(6.dp, CircleShape, ambientColor = Color(0x261E2850), spotColor = Color(0x261E2850)) else Modifier).background(color, CircleShape),
        contentAlignment = Alignment.Center,
    ) { LIcon(icon, Color.White, iconSize) }
}

/** Control segmentado (Semanal/Quincenal/Mensual, Gasto/Ingreso, filtros). */
@Composable
fun <T> Segmented(options: List<Pair<T, String>>, selected: T, onSelect: (T) -> Unit, outer: Shape = CaudalShapes.Control, inner: Shape = RoundedCornerShape(17.dp),
                  track: Color = Color(0x0F1D1D1F), pad: Dp = 3.dp, vPad: Dp = 8.dp, size: Int = 13, weight: Int = 500, selectedColor: (T) -> Color = { CaudalColors.Ink }) {
    Row(Modifier.fillMaxWidth().clip(outer).background(track).padding(pad), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        options.forEach { (id, label) ->
            val on = id == selected
            val bg by animateFloatAsState(if (on) 1f else 0f, tween(250), label = "seg")
            Box(
                Modifier.weight(1f).then(if (on) Modifier.shadow(3.dp, inner, ambientColor = Color(0x14000000), spotColor = Color(0x14000000)) else Modifier)
                    .clip(inner).background(Color.White.copy(alpha = .9f * bg)).clickable(remember0, null) { onSelect(id) }.padding(vertical = vPad),
                contentAlignment = Alignment.Center,
            ) { Text(label, style = ct(size, if (on) 600 else weight, if (on) selectedColor(id) else CaudalColors.InkMute)) }
        }
    }
}
private val remember0 = MutableInteractionSource()

/** Toast que baja desde arriba (.4s) y dura ~1.9s (el temporizador lo maneja el ViewModel). */
@Composable
fun ToastHost(message: String?, modifier: Modifier = Modifier) {
    var last by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf("") }
    if (message != null) last = message
    var shown by androidx.compose.runtime.remember { androidx.compose.runtime.mutableIntStateOf(0) }
    androidx.compose.runtime.LaunchedEffect(message) { if (message != null) shown++ }
    val y by animateDpAsState(if (message != null) 0.dp else (-90).dp, tween(400, easing = SheetEase), label = "toast")
    Box(modifier.fillMaxWidth().statusBarsPadding().padding(top = 6.dp).graphicsLayer { translationY = y.toPx() }, contentAlignment = Alignment.TopCenter) {
        Row(
            Modifier.padding(horizontal = 16.dp)
                .softShadow(RoundedCornerShape(22.dp), 30.dp, 10.dp, Color(0x33000000))
                .background(CaudalColors.Ink.copy(alpha = .82f), RoundedCornerShape(22.dp)).padding(start = 12.dp, end = 18.dp, top = 9.dp, bottom = 9.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            // Confirmación: check animado que se reinicia con cada aviso ("Gasto guardado", "Meta creada"...).
            AnimatedCheck(trigger = shown, size = 22.dp)
            Text(last, style = ct(14, 500, Color.White), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** Hoja inferior de vidrio con velo: translateY .4s cubic-bezier(.2,.9,.3,1). */
@Composable
fun GlassSheet(visible: Boolean, onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    val p by animateFloatAsState(if (visible) 1f else 0f, tween(400, easing = SheetEase), label = "sheet")
    val open = LocalSheetOpen.current
    androidx.compose.runtime.LaunchedEffect(visible) { open.value = visible }
    androidx.compose.runtime.DisposableEffect(Unit) { onDispose { open.value = false } }
    if (p == 0f && !visible) return
    Box(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize().alpha(p).background(Color(0xFF14161E).copy(alpha = .22f)).clickable(MutableInteractionSource(), null, enabled = visible) { onDismiss() })
        val shape = RoundedCornerShape(40.dp)
        Column(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().imePadding().navigationBarsPadding().padding(8.dp)
                .graphicsLayer { translationY = (1f - p) * size.height * 1.15f }
                .softShadow(shape, 60.dp, 20.dp, Color(0x4014161E))
                .clip(shape).background(Color(0xFFF8F8FB).copy(alpha = .98f))
                .border(1.dp, Color.White.copy(alpha = .9f), shape)
                .padding(start = 18.dp, end = 18.dp, top = 10.dp, bottom = 22.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(Modifier.width(38.dp).height(5.dp).align(Alignment.CenterHorizontally).background(Color(0x261D1D1F), RoundedCornerShape(3.dp)))
            content()
        }
    }
}
/** Botón principal negro de 58/56dp. */
@Composable
fun PrimaryButton(label: String, enabled: Boolean = true, height: Dp = 56.dp, radius: Dp = 28.dp, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val a by animateFloatAsState(if (enabled) 1f else .35f, tween(200), label = "btn")
    Box(
        modifier.fillMaxWidth().height(height).alpha(a).background(CaudalColors.Ink, RoundedCornerShape(radius))
            .then(if (enabled) Modifier.pressable(.98f, onClick) else Modifier),
        contentAlignment = Alignment.Center,
    ) { Text(label, style = ct(16, 600, Color.White), textAlign = TextAlign.Center) }
}

// ---- Presentación de movimientos ----
data class TxVisual(val label: String, val color: Color, val icon: String)

val IncomeCategories = listOf(
    Triple("salario", "Salario", 0xFF2FC4A0), Triple("freelance", "Freelance", 0xFF5B8CFF), Triple("ventas", "Ventas", 0xFFFFC23D),
    Triple("regalo", "Regalo", 0xFFB07CFF), Triple("inversion", "Inversión", 0xFFFF7A59), Triple("otros", "Otros", 0xFFA9A4AD),
)

fun txVisual(t: Tx, envs: List<Envelope>): TxVisual =
    if (t.type == TxType.INGRESO) {
        val ic = IncomeCategories.firstOrNull { it.first == t.cat } ?: IncomeCategories.last()
        TxVisual(ic.second, c(ic.third), Lucide.forCategory(ic.first))
    } else {
        val e = envs.firstOrNull { it.id == t.cat }
        if (e != null) TxVisual(e.name, c(e.color), Lucide.forCategory(e.icon)) else TxVisual("Otros", CaudalColors.Grey, Lucide.otros)
    }
