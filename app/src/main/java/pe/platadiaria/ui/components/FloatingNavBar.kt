package pe.platadiaria.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.ui.unit.dp
import pe.platadiaria.ui.theme.CaudalColors
import pe.platadiaria.ui.theme.ct
import pe.platadiaria.ui.theme.glass
import pe.platadiaria.ui.theme.softShadow

enum class Tab(val label: String) { Inicio("Inicio"), Calendario("Calendario"), Agregar("Agregar"), Metas("Metas"), Perfil("Perfil") }

/** Botón con "active scale" del diseño (.94–.98). */
@Composable
fun Modifier.pressable(scaleTo: Float = .94f, onClick: () -> Unit): Modifier {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val s by animateFloatAsState(if (pressed) scaleTo else 1f, spring(stiffness = Spring.StiffnessMedium), label = "press")
    return this.scale(s).clickable(src, null, onClick = onClick)
}

/**
 * Barra inferior flotante: 5 burbujas de 56dp con gap 8dp; la activa se expande en cápsula con su etiqueta.
 * `active` = null cuando la pantalla no pertenece a ninguna pestaña.
 */
@Composable
fun FloatingNavBar(active: Tab?, dayOfMonth: Int, onSelect: (Tab) -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth().navigationBarsPadding().padding(bottom = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Tab.entries.forEach { tab ->
            val on = tab == active
            when (tab) {
                Tab.Agregar -> Row(
                    Modifier.height(56.dp)
                        .softShadow(RoundedCornerShape(28.dp), 30.dp, 10.dp, Color(0x401E2850))
                        .animateContentSize(spring(.8f, 380f))
                        .background(CaudalColors.Ink, RoundedCornerShape(28.dp)).pressable(.94f) { onSelect(tab) }
                        .then(if (on) Modifier.padding(horizontal = 20.dp) else Modifier.width(56.dp)),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically,
                ) {
                    LIcon(Lucide.plus, Color.White, if (on) 20.dp else 22.dp, 2.4f)
                    if (on) Text("Agregar", style = ct(15, 600, Color.White), maxLines = 1)
                }
                else -> {
                    val shape = if (on) RoundedCornerShape(28.dp) else CircleShape
                    Row(
                        Modifier.height(56.dp)
                            .glass(shape, fill = if (on) .55f else .40f, border = .8f, blur = 30.dp, dy = 10.dp, shadowAlpha = if (on) .14f else .12f)
                            .animateContentSize(spring(.8f, 380f))
                            .pressable(.94f) { onSelect(tab) }
                            .then(if (on && tab == Tab.Calendario) Modifier.padding(start = 8.dp, end = 18.dp) else if (on) Modifier.padding(horizontal = 20.dp) else Modifier.width(56.dp)),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (tab == Tab.Calendario && on) Box(Modifier.size(40.dp).background(CaudalColors.Ink, CircleShape), contentAlignment = Alignment.Center) { Text("$dayOfMonth", style = ct(15, 700, Color.White)) }
                        else if (tab == Tab.Calendario) Text("$dayOfMonth", style = ct(16, 700))
                        else LIcon(when (tab) { Tab.Inicio -> Lucide.home; Tab.Metas -> Lucide.target; else -> Lucide.user }, CaudalColors.Ink, 20.dp)
                        if (on) Text(tab.label, style = ct(15, 600), maxLines = 1)
                    }
                }
            }
        }
    }
}
