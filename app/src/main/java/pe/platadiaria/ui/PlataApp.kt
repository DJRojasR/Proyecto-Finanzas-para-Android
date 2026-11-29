package pe.platadiaria.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import pe.platadiaria.data.Movement
import pe.platadiaria.data.MovementType
import pe.platadiaria.ui.screens.AnalyticsScreen
import pe.platadiaria.ui.screens.BalancesSheet
import pe.platadiaria.ui.screens.GoalsScreen
import pe.platadiaria.ui.screens.HistoryScreen
import pe.platadiaria.ui.screens.HomeScreen
import pe.platadiaria.ui.screens.OnboardingScreen
import pe.platadiaria.ui.screens.QuickAddSheet
import pe.platadiaria.ui.screens.RoadmapScreen
import pe.platadiaria.ui.screens.ScheduleSheet
import pe.platadiaria.ui.screens.SettingsScreen
import pe.platadiaria.ui.theme.FondoDegradado
import pe.platadiaria.ui.theme.MoradoDegradado
import pe.platadiaria.ui.theme.Noche

enum class Screen(val title: String, val tab: Boolean) {
    INICIO("Inicio", true),
    MOVIMIENTOS("Movimientos", true),
    ANALISIS("Análisis", true),
    METAS("Metas", true),
    PROXIMAMENTE("Próximamente", false),
    AJUSTES("Ajustes", false),
}

/** Pedido para abrir la hoja de registro (nuevo movimiento o editar uno existente). */
data class QuickAddRequest(
    val type: MovementType = MovementType.GASTO,
    val category: String? = null,
    val editing: Movement? = null,
)

enum class SheetKind { BALANCES, SCHEDULE }

/** Acciones de navegación que reciben las pantallas. */
class Nav(
    val go: (Screen) -> Unit,
    val quickAdd: (QuickAddRequest) -> Unit,
    val openSheet: (SheetKind) -> Unit,
    val back: () -> Unit,
)

@Composable
fun PlataApp(vm: FinanzasViewModel = viewModel()) {
    val settings by vm.settings.collectAsState()
    val profile = settings.profile
    if (profile == null) {
        OnboardingScreen(onChoose = vm::setProfile)
    } else {
        MainShell(vm)
    }
}

@Composable
private fun MainShell(vm: FinanzasViewModel) {
    var screen by rememberSaveable { mutableStateOf(Screen.INICIO) }
    var lastTab by rememberSaveable { mutableStateOf(Screen.INICIO) }
    var quickAdd by remember { mutableStateOf<QuickAddRequest?>(null) }
    var sheet by remember { mutableStateOf<SheetKind?>(null) }

    val nav = Nav(
        go = { s -> if (s.tab) lastTab = s; screen = s },
        quickAdd = { quickAdd = it },
        openSheet = { sheet = it },
        back = { screen = lastTab },
    )

    BackHandler(enabled = screen != Screen.INICIO) {
        screen = if (!screen.tab) lastTab else Screen.INICIO
        if (screen.tab) lastTab = screen
    }

    Box(Modifier.fillMaxSize().background(FondoDegradado)) {
        when (screen) {
            Screen.INICIO -> HomeScreen(vm, nav)
            Screen.MOVIMIENTOS -> HistoryScreen(vm, nav)
            Screen.ANALISIS -> AnalyticsScreen(vm, nav)
            Screen.METAS -> GoalsScreen(vm, nav)
            Screen.PROXIMAMENTE -> RoadmapScreen(vm, nav)
            Screen.AJUSTES -> SettingsScreen(vm, nav)
        }

        AnimatedVisibility(
            visible = screen.tab,
            enter = fadeIn() + slideInVertically { it },
            exit = fadeOut() + slideOutVertically { it },
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            PillNav(
                current = screen,
                onSelect = { nav.go(it) },
                onAdd = { quickAdd = QuickAddRequest() },
            )
        }
    }

    quickAdd?.let { req ->
        QuickAddSheet(vm = vm, request = req, onDismiss = { quickAdd = null })
    }
    when (sheet) {
        SheetKind.BALANCES -> BalancesSheet(vm = vm, onDismiss = { sheet = null })
        SheetKind.SCHEDULE -> ScheduleSheet(vm = vm, onDismiss = { sheet = null })
        null -> Unit
    }
}

private fun Screen.icon(): ImageVector = when (this) {
    Screen.INICIO -> Icons.Rounded.Home
    Screen.MOVIMIENTOS -> Icons.Rounded.ReceiptLong
    Screen.ANALISIS -> Icons.Rounded.PieChart
    Screen.METAS -> Icons.Rounded.Savings
    else -> Icons.Rounded.Home
}

/** Barra de navegación flotante oscura con el botón + al centro. */
@Composable
private fun PillNav(current: Screen, onSelect: (Screen) -> Unit, onAdd: () -> Unit) {
    val tabs = Screen.entries.filter { it.tab }
    Surface(
        color = Noche,
        shape = RoundedCornerShape(50),
        shadowElevation = 14.dp,
        modifier = Modifier
            .navigationBarsPadding()
            .padding(bottom = 12.dp, start = 16.dp, end = 16.dp),
    ) {
        Row(
            Modifier.padding(6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            tabs.forEachIndexed { i, tab ->
                if (i == 2) {
                    // Botón + al centro
                    Box(
                        Modifier
                            .size(50.dp)
                            .clip(CircleShape)
                            .background(MoradoDegradado)
                            .clickable(onClick = onAdd),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Registrar", tint = Color.White)
                    }
                }
                NavItem(tab, selected = tab == current, onClick = { onSelect(tab) })
            }
        }
    }
}

@Composable
private fun NavItem(tab: Screen, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .height(50.dp)
            .clip(RoundedCornerShape(50))
            .background(if (selected) MoradoDegradado else androidx.compose.ui.graphics.SolidColor(Color.Transparent))
            .clickable(onClick = onClick)
            .padding(horizontal = if (selected) 16.dp else 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(tab.icon(), contentDescription = tab.title, tint = if (selected) Color.White else Color.White.copy(alpha = 0.6f))
        if (selected) {
            Spacer(Modifier.width(6.dp))
            Text(tab.title, color = Color.White, style = MaterialTheme.typography.labelLarge)
        }
    }
}
