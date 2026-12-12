package pe.platadiaria.ui

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import pe.platadiaria.data.CaudalDatabase
import pe.platadiaria.data.CaudalRepository
import pe.platadiaria.data.RoomCaudalRepository
import pe.platadiaria.data.SeedData
import pe.platadiaria.domain.*
import pe.platadiaria.notify.Reminders
import java.time.LocalDate

/** Las 10 pantallas de Caudal. */
enum class Route { Income, Distribute, Home, Budget, Add, Movements, Calendar, Close, Goals, Profile }

class CaudalViewModel(app: Application) : AndroidViewModel(app) {
    // Para conectar un backend: cambiar esta implementación (la UI solo usa la interfaz).
    private val repo: CaudalRepository = RoomCaudalRepository(CaudalDatabase.get(app))

    val today: LocalDate = LocalDate.now()

    val data: StateFlow<CaudalData> = repo.data.stateIn(viewModelScope, SharingStarted.Eagerly, CaudalData())

    var route by mutableStateOf<Route?>(null); private set
    var toast by mutableStateOf<String?>(null); private set
    var highlightTx by mutableStateOf<Long?>(null); private set
    /** Meta mostrada en la escalera. */
    var goalSel by mutableStateOf<String?>(null); private set
    /** Reparto del sobrante en el cierre (null = "según mi plan"). */
    var closeSplit by mutableStateOf<Map<String, Double>?>(null)
    /** true cuando "Reparte tu dinero" se abre desde Perfil para editar categorías. */
    var editingCategories by mutableStateOf(false); private set

    // Borrador del onboarding (se guarda al pulsar "Empezar").
    var draftFreq by mutableStateOf(Frequency.MENSUAL); private set
    var draftIncome by mutableStateOf(700.0); private set
    var draftProfile by mutableStateOf(Profile.ESTUDIANTE); private set
    var draftEnvs by mutableStateOf(SeedData.presetEnvelopes(Profile.ESTUDIANTE)); private set
    var draftDests by mutableStateOf(listOf(SeedData.DEFAULT_GOAL.id)); private set

    init {
        viewModelScope.launch {
            repo.seedIfEmpty(today)
            val d = data.value.let { if (it.loaded) it else data.first { s -> s.loaded } }
            route = if (d.settings.onboarded) Route.Home else Route.Income
            if (d.settings.remindersOn) Reminders.apply(getApplication(), true)
        }
    }

    fun go(r: Route) { if (r != Route.Distribute) editingCategories = false; route = r }

    fun showToast(msg: String) {
        toast = msg
        viewModelScope.launch { delay(1900); if (toast == msg) toast = null }
    }

    // ---- Onboarding ----
    fun setFreq(f: Frequency) { draftFreq = f }
    fun setIncome(v: Double) { draftIncome = v.coerceIn(0.0, 999_999.0) }
    fun setProfile(p: Profile) { draftProfile = p; draftEnvs = SeedData.presetEnvelopes(p) }
    fun stepEnvelope(id: String, delta: Double) { draftEnvs = draftEnvs.map { if (it.id == id) it.copy(assigned = maxOf(0.0, it.assigned + delta)) else it } }
    fun addDraftEnvelope() {
        val extra = listOf("Ocio", "Salud", "Ropa", "Regalos", "Mascota").firstOrNull { n -> draftEnvs.none { it.name == n } } ?: "Nueva"
        val id = extra.lowercase() + (draftEnvs.size)
        draftEnvs = draftEnvs + Envelope(id, extra, 0.0, SeedData.ENV_COLORS[draftEnvs.size % SeedData.ENV_COLORS.size], id)
    }
    fun toggleDest(goalId: String) {
        val has = goalId in draftDests
        if (has && draftDests.size == 1) return
        draftDests = if (has) draftDests - goalId else draftDests + goalId
    }
    val draftUnassigned get() = draftIncome - Budget.assigned(draftEnvs)

    /** Abre "Reparte tu dinero" desde Perfil con las categorías actuales para editarlas. */
    fun startEditCategories() {
        val d = data.value
        draftFreq = d.settings.freq; draftIncome = d.settings.income; draftProfile = d.settings.profile
        draftEnvs = d.envelopes; draftDests = d.settings.dests
        editingCategories = true; route = Route.Distribute
    }

    fun finishOnboarding() {
        if (draftUnassigned < 0) return
        if (editingCategories) {
            viewModelScope.launch {
                repo.saveEnvelopes(draftEnvs)
                repo.saveSettings(data.value.settings.copy(dests = draftDests))
                editingCategories = false; route = Route.Profile; showToast("Categorías actualizadas")
            }
            return
        }
        viewModelScope.launch {
            repo.saveEnvelopes(draftEnvs)
            repo.saveSettings(data.value.settings.copy(onboarded = true, freq = draftFreq, income = draftIncome, profile = draftProfile, dests = draftDests))
            route = Route.Home
        }
    }

    // ---- Movimientos ----
    fun addTx(type: TxType, cat: String, amount: Double, note: String) {
        if (amount <= 0) return
        viewModelScope.launch {
            val id = repo.addTx(type, cat, amount, note.trim(), today)
            highlightTx = id
            showToast("${if (type == TxType.INGRESO) "Ingreso" else "Gasto"} guardado · ${Money.fmt(data.value.settings.currency, amount)}")
            delay(2500); if (highlightTx == id) highlightTx = null
        }
    }

    // ---- Presupuesto ----
    fun cover(toId: String, fromId: String) {
        val d = data.value; val period = PeriodMath.of(d.settings.freq, today)
        val (envs, moved) = Budget.cover(d.envelopes, d.txs, period, toId, fromId)
        if (moved <= 0) return
        viewModelScope.launch {
            repo.saveEnvelopes(envs)
            val to = d.envelopes.first { it.id == toId }.name; val from = d.envelopes.first { it.id == fromId }.name
            showToast("Cubriste ${Money.fmt0(d.settings.currency, moved)} de $to con $from")
        }
    }

    // ---- Metas ----
    /** Crea una meta nueva (plantilla editable). Devuelve su id vía callback para seleccionarla. */
    fun createGoal(name: String, target: Double, color: Long, onCreated: (String) -> Unit = {}) {
        val n = name.trim(); if (n.isEmpty() || target <= 0) return
        val id = "g" + System.currentTimeMillis()
        viewModelScope.launch {
            repo.addGoal(Goal(id, n, 0.0, target, color))
            showToast("Meta creada: $n"); onCreated(id)
        }
    }

    fun selectGoal(id: String) { goalSel = id }
    fun openGoal(id: String) { goalSel = id; route = Route.Goals }
    fun contribute(goalId: String, amount: Double) { viewModelScope.launch { repo.contribute(goalId, amount, today) } }

    // ---- Cierre ----
    fun closePeriod(savings: Double, split: Map<String, Double>) {
        val d = data.value; val period = PeriodMath.of(d.settings.freq, today)
        if (d.closes.any { it.key == period.key }) return
        val result = Streak.resultFor(savings)
        val parts = d.goals.filter { (split[it.id] ?: 0.0) > 0 }
        val summary = parts.joinToString(" · ") { "${it.name} ${Money.fmt0(d.settings.currency, split.getValue(it.id))}" }
        viewModelScope.launch {
            repo.closePeriod(PeriodClose(period.key, period.start.toEpochDay(), PeriodMath.shortLabel(d.settings.freq, period), maxOf(0.0, savings), result, summary),
                if (result == PeriodResult.OK) split else emptyMap(), today)
            closeSplit = null
            if (result == PeriodResult.OK) parts.maxByOrNull { split.getValue(it.id) }?.let { goalSel = it.id }
        }
    }

    // ---- Perfil ----
    fun setReminders(on: Boolean) {
        viewModelScope.launch { repo.saveSettings(data.value.settings.copy(remindersOn = on)) }
        Reminders.apply(getApplication(), on)
    }
    fun updateSettings(f: (AppSettings) -> AppSettings) { viewModelScope.launch { repo.saveSettings(f(data.value.settings)) } }
    fun setShared(on: Boolean) { viewModelScope.launch { repo.saveSettings(data.value.settings.copy(sharedOn = on)) } }
}
