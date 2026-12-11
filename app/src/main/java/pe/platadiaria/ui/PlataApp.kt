package pe.platadiaria.ui

import android.graphics.Color as AndroidColor
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.delay
import pe.platadiaria.data.Movement
import pe.platadiaria.data.MovementType
import pe.platadiaria.ui.screens.AnalyticsScreen
import pe.platadiaria.ui.screens.BalancesSheet
import pe.platadiaria.ui.screens.GoalsScreen
import pe.platadiaria.ui.screens.HistoryScreen
import pe.platadiaria.ui.screens.HomeScreen
import pe.platadiaria.ui.screens.PeriodCloseSheet
import pe.platadiaria.ui.screens.QuizScreen
import pe.platadiaria.ui.screens.QuickAddSheet
import pe.platadiaria.ui.screens.RoadmapScreen
import pe.platadiaria.ui.screens.ScheduleSheet
import pe.platadiaria.ui.screens.SettingsScreen
import pe.platadiaria.ui.theme.FondoDegradado
import pe.platadiaria.ui.theme.MoradoDegradado
import pe.platadiaria.ui.theme.Noche
import pe.platadiaria.ui.theme.Verde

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
    /** Para "Pagar tarjeta": destino y monto ya puestos. */
    val toAccountId: String? = null,
    val presetCents: Long? = null,
)

enum class SheetKind { BALANCES, SCHEDULE, ACCOUNTS }

/** Acciones de navegación que reciben las pantallas. */
class Nav(
    val go: (Screen) -> Unit,
    val quickAdd: (QuickAddRequest) -> Unit,
    val openSheet: (SheetKind) -> Unit,
    val back: () -> Unit,
    /** Muestra un aviso flotante arriba (con vibración suave). */
    val toast: (String) -> Unit,
    /** Abre Metas directamente en la pestaña "Pagos fijos". */
    val openPayments: () -> Unit = {},
    /** Vuelve a abrir el cuestionario (desde Ajustes). */
    val openQuiz: () -> Unit = {},
)

@Composable
fun PlataApp(vm: FinanzasViewModel = viewModel()) {
    val settings by vm.settings.collectAsState()
    // La moneda animada solo la primera vez; después se entra directo (splash del sistema).
    var showIntro by rememberSaveable { mutableStateOf(!settings.introSeen) }
    var revealApp by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current

    // Íconos de la barra de estado: claros durante la intro (fondo oscuro), oscuros después.
    LaunchedEffect(showIntro) {
        if (!showIntro) {
            (context as? ComponentActivity)?.enableEdgeToEdge(
                statusBarStyle = SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
                navigationBarStyle = SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
            )
        }
    }

    Box(Modifier.fillMaxSize()) {
        if (revealApp || !showIntro) {
            val profile = settings.profile
            if (profile == null) {
                QuizScreen(
                    initial = settings.quizAnswers,
                    editing = false,
                    onFinish = vm::applyQuiz,
                    onClose = null,
                )
            } else {
                MainShell(vm)
            }
        }
        if (showIntro) {
            IntroAnimation(
                onReveal = { revealApp = true },
                onFinished = {
                    showIntro = false
                    vm.markIntroSeen()
                },
            )
        }
    }
}

@Composable
private fun MainShell(vm: FinanzasViewModel) {
    val accounts by vm.accounts.collectAsState()
    CompositionLocalProvider(LocalAccounts provides accounts.ifEmpty { pe.platadiaria.data.AccountIds.starter }) {
        MainShellContent(vm)
    }
}

@Composable
private fun MainShellContent(vm: FinanzasViewModel) {
    var screen by rememberSaveable { mutableStateOf(Screen.INICIO) }
    var lastTab by rememberSaveable { mutableStateOf(Screen.INICIO) }
    var quickAdd by remember { mutableStateOf<QuickAddRequest?>(null) }
    var sheet by remember { mutableStateOf<SheetKind?>(null) }
    var goalsTab by rememberSaveable { mutableIntStateOf(0) }
    var quizOpen by rememberSaveable { mutableStateOf(false) }
    var simulating by remember { mutableStateOf(false) }

    // Aviso flotante
    var toastText by remember { mutableStateOf("") }
    var toastId by remember { mutableIntStateOf(0) }
    var toastVisible by remember { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current
    LaunchedEffect(toastId) {
        if (toastId > 0) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            toastVisible = true
            delay(2600)
            // Si se puede deshacer, el aviso se queda un poco más para alcanzar a tocar "Deshacer".
            if (vm.undoable.value.isNotEmpty()) delay(2600)
            toastVisible = false
            vm.clearUndo()
        }
    }

    val nav = Nav(
        go = { s -> if (s.tab) lastTab = s; screen = s },
        quickAdd = { quickAdd = it },
        openSheet = { sheet = it },
        back = { screen = lastTab },
        toast = { msg -> toastText = msg; toastId++ },
        openPayments = { goalsTab = 1; lastTab = Screen.METAS; screen = Screen.METAS },
        openQuiz = { quizOpen = true },
    )

    BackHandler(enabled = screen != Screen.INICIO) {
        screen = if (!screen.tab) lastTab else Screen.INICIO
        if (screen.tab) lastTab = screen
    }

    Box(Modifier.fillMaxSize().background(FondoDegradado)) {
        // Transición suave entre pantallas
        AnimatedContent(
            targetState = screen,
            transitionSpec = {
                (fadeIn(tween(260)) + scaleIn(initialScale = 0.97f, animationSpec = tween(260)))
                    .togetherWith(fadeOut(tween(140)))
            },
            label = "screens",
        ) { s ->
            when (s) {
                Screen.INICIO -> HomeScreen(vm, nav)
                Screen.MOVIMIENTOS -> HistoryScreen(vm, nav)
                Screen.ANALISIS -> AnalyticsScreen(vm, nav)
                Screen.METAS -> GoalsScreen(vm, nav, initialTab = goalsTab)
                Screen.PROXIMAMENTE -> RoadmapScreen(vm, nav)
                Screen.AJUSTES -> SettingsScreen(vm, nav)
            }
        }

        AnimatedVisibility(
            visible = screen.tab,
            enter = fadeIn() + slideInVertically { it },
            exit = fadeOut() + slideOutVertically { it },
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            PillNav(
                current = screen,
                onSelect = { if (it == Screen.METAS) goalsTab = 0; nav.go(it) },
                onAdd = { quickAdd = QuickAddRequest() },
            )
        }

        AnimatedVisibility(
            visible = toastVisible,
            enter = slideInVertically(spring(dampingRatio = 0.6f, stiffness = 400f)) { -it * 2 } + fadeIn(),
            exit = slideOutVertically { -it * 2 } + fadeOut(),
            modifier = Modifier.align(Alignment.TopCenter),
        ) {
            val undoable by vm.undoable.collectAsState()
            Toast(
                toastText,
                onUndo = if (undoable.isNotEmpty()) {
                    {
                        toastVisible = false
                        vm.undoLastSave { nav.toast("Listo, lo quité") }
                    }
                } else null,
            )
        }

        // Cuestionario abierto desde Ajustes (pantalla completa, entra desde abajo)
        AnimatedVisibility(
            visible = quizOpen,
            enter = slideInVertically(tween(350)) { it } + fadeIn(),
            exit = slideOutVertically(tween(300)) { it } + fadeOut(),
        ) {
            val settingsNow by vm.settings.collectAsState()
            BackHandler { quizOpen = false }
            QuizScreen(
                initial = settingsNow.quizAnswers,
                editing = true,
                onFinish = { answers ->
                    vm.applyQuiz(answers)
                    quizOpen = false
                    nav.toast("Listo, adapté la app a tus respuestas ✨")
                },
                onClose = { quizOpen = false },
            )
        }
    }

    quickAdd?.let { req ->
        QuickAddSheet(
            vm = vm,
            request = req,
            onDismiss = { quickAdd = null },
            onSaved = nav.toast,
            onSimulate = { quickAdd = null; simulating = true },
        )
    }
    if (simulating) {
        val dash by vm.dashboard.collectAsState()
        pe.platadiaria.ui.screens.SimulatorSheet(
            dash = dash,
            onDismiss = { simulating = false },
            onRegister = { cents ->
                simulating = false
                quickAdd = QuickAddRequest(MovementType.GASTO, presetCents = cents)
            },
        )
    }
    when (sheet) {
        SheetKind.BALANCES -> BalancesSheet(vm = vm, onDismiss = { sheet = null }, onManage = { sheet = SheetKind.ACCOUNTS })
        SheetKind.SCHEDULE -> ScheduleSheet(vm = vm, onDismiss = { sheet = null })
        SheetKind.ACCOUNTS -> pe.platadiaria.ui.screens.AccountsSheet(vm = vm, onDismiss = { sheet = null }, onToast = nav.toast)
        null -> Unit
    }

    // Cierre de mes sin resolver: el usuario decide a dónde va el sobrante/déficit (de uno en uno).
    val pendingCloses by vm.pendingCloses.collectAsState()
    val goalsForClose by vm.goals.collectAsState()
    val closeSettings by vm.settings.collectAsState()
    val snoozed = closeSettings.closeSnoozedUntil > java.time.LocalDate.now().toEpochDay()
    pendingCloses.firstOrNull()?.takeIf { !snoozed }?.let { close ->
        PeriodCloseSheet(
            close = close,
            goals = goalsForClose,
            // Cerrar la hoja = "Decidir después": vuelve mañana y queda en la campanita.
            onDismiss = {
                vm.snoozeClose()
                nav.toast("Lo decides después: te lo recordamos en la campanita 🔔")
            },
            onConfirm = { destino, guardar ->
                vm.resolvePendingClose(close.yyyymm, destino, guardar)
                nav.toast("Listo, quedó resuelto el cierre de mes")
            },
        )
    }
}

/** Píldora oscura que aparece arriba: "Gasto guardado · te quedan S/ 12 hoy". */
@Composable
private fun Toast(text: String, onUndo: (() -> Unit)? = null) {
    Surface(
        color = Noche,
        shape = RoundedCornerShape(50),
        shadowElevation = 12.dp,
        modifier = Modifier
            .statusBarsPadding()
            .padding(top = 10.dp, start = 24.dp, end = 24.dp),
    ) {
        Row(
            Modifier.padding(start = 8.dp, end = 18.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(28.dp).clip(CircleShape).background(Verde), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(10.dp))
            Text(
                text,
                color = Color.White,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            if (onUndo != null) {
                Spacer(Modifier.width(12.dp))
                Text(
                    "Deshacer",
                    color = Color(0xFFB9A8FF),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = onUndo)
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }
        }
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
                    val interaction = remember { MutableInteractionSource() }
                    Box(
                        Modifier
                            .pressScale(interaction, pressedScale = 0.85f)
                            .size(50.dp)
                            .clip(CircleShape)
                            .background(MoradoDegradado)
                            .clickable(interactionSource = interaction, indication = LocalIndication.current, onClick = onAdd),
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
    val bgAlpha by animateFloatAsState(if (selected) 1f else 0f, tween(250), label = "navBg")
    val hPad by animateDpAsState(if (selected) 16.dp else 13.dp, label = "navPad")
    val interaction = remember { MutableInteractionSource() }
    Row(
        Modifier
            .pressScale(interaction, pressedScale = 0.9f)
            .height(50.dp)
            .clip(RoundedCornerShape(50))
            .drawBehind {
                drawRoundRect(
                    brush = MoradoDegradado,
                    alpha = bgAlpha,
                    cornerRadius = CornerRadius(size.height / 2, size.height / 2),
                )
            }
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = hPad),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(tab.icon(), contentDescription = tab.title, tint = Color.White.copy(alpha = 0.6f + 0.4f * bgAlpha))
        AnimatedVisibility(
            visible = selected,
            enter = expandHorizontally() + fadeIn(),
            exit = shrinkHorizontally() + fadeOut(),
        ) {
            Row {
                Spacer(Modifier.width(6.dp))
                Text(tab.title, color = Color.White, style = MaterialTheme.typography.labelLarge, maxLines = 1)
            }
        }
    }
}
