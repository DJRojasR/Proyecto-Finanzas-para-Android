package pe.platadiaria.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import pe.platadiaria.domain.PeriodMath
import pe.platadiaria.domain.PeriodResult
import androidx.compose.runtime.remember
import androidx.compose.ui.draw.alpha
import pe.platadiaria.ui.components.LocalSheetOpen
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import pe.platadiaria.ui.components.FloatingNavBar
import pe.platadiaria.ui.components.NewGoalSheet
import pe.platadiaria.ui.components.ToastHost
import pe.platadiaria.ui.screens.*
import pe.platadiaria.ui.components.Tab
import pe.platadiaria.ui.theme.*

private fun Route.tab(): Tab? = when (this) {
    Route.Home, Route.Budget, Route.Movements, Route.Close -> Tab.Inicio
    Route.Calendar -> Tab.Calendario
    Route.Add -> Tab.Agregar
    Route.Goals -> Tab.Metas
    Route.Profile -> Tab.Perfil
    else -> null
}

@Composable
fun CaudalApp(vm: CaudalViewModel = viewModel()) {
    val route = vm.route ?: return
    val data by vm.data.collectAsState()
    val onboarding = route == Route.Income || route == Route.Distribute || route == Route.Close

    BackHandler(enabled = route != Route.Home && route != Route.Income) {
        vm.go(when (route) { Route.Distribute -> if (vm.editingCategories) Route.Profile else Route.Income; Route.Close -> Route.Budget; else -> Route.Home })
    }

    val sheetOpen = remember { mutableStateOf(false) }
    val navAlpha by animateFloatAsState(if (sheetOpen.value) 0f else 1f, tween(250), label = "nav")
    CompositionLocalProvider(LocalSheetOpen provides sheetOpen) {
    Box(Modifier.fillMaxSize()) {
        AnimatedContent(route, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "route") { r ->
            if (r == Route.Goals) SkyBackground { RouteBody(r, vm, data) } else
            ScreenBackground(when (r) { Route.Calendar -> Blobs.Calendar; Route.Close -> Blobs.Close; Route.Profile -> Blobs.Profile; Route.Add -> Blobs.Add; Route.Movements -> Blobs.Movements; Route.Income -> Blobs.Income; Route.Distribute -> Blobs.Distribute; Route.Budget -> Blobs.Budget; else -> Blobs.Home }) { RouteBody(r, vm, data) }
        }
        ToastHost(vm.toast, Modifier.align(Alignment.TopCenter))
        if (!onboarding && (navAlpha > 0f || !sheetOpen.value)) {
            FloatingNavBar(
                active = route.tab(), dayOfMonth = vm.today.dayOfMonth, modifier = Modifier.align(Alignment.BottomCenter).alpha(navAlpha),
                onSelect = { vm.go(when (it) { Tab.Inicio -> Route.Home; Tab.Calendario -> Route.Calendar; Tab.Agregar -> Route.Add; Tab.Metas -> Route.Goals; Tab.Perfil -> Route.Profile }) },
            )
        }
    }
    }
}

@Composable
private fun RouteBody(r: Route, vm: CaudalViewModel, data: pe.platadiaria.domain.CaudalData) {
    var newGoal by remember { mutableStateOf(false) }
    when (r) {
        Route.Home -> HomeScreen(data, vm.today) { vm.go(Route.Budget) }
        Route.Add -> AddScreen(data, vm.today, vm.highlightTx, vm::addTx) { vm.go(Route.Movements) }
        Route.Movements -> MovementsScreen(data, vm.today)
        Route.Income -> IncomeScreen(vm, data.settings.currency)
        Route.Distribute -> DistributeScreen(vm, data.goals, data.settings.currency)
        Route.Budget -> BudgetScreen(data, vm.today, vm::cover) { vm.go(Route.Close) }
        Route.Calendar -> CalendarScreen(data, vm.today)
        Route.Close -> CloseScreen(data, vm.today, vm.closeSplit, { vm.closeSplit = it }, { vm.go(Route.Budget) }, vm::closePeriod) {
            val ok = data.closes.any { it.key == PeriodMath.of(data.settings.freq, vm.today).key && it.result == PeriodResult.OK }
            vm.go(if (ok) Route.Goals else Route.Home)
        }
        Route.Goals -> {
            GoalsScreen(data, vm.goalSel, vm::selectGoal, vm::contribute) { newGoal = true }
            NewGoalSheet(newGoal, data.settings.currency, data.goals.size, { newGoal = false }) { name, target, color -> vm.createGoal(name, target, color) { id -> vm.selectGoal(id); newGoal = false } }
        }
        Route.Profile -> ProfileScreen(data, vm::setReminders, vm::setShared, vm::startEditCategories, vm::updateSettings)
    }
}
