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
import pe.platadiaria.notify.QuickAccess
import pe.platadiaria.notify.Reminders
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.filter
import java.time.LocalDate

/** Las 10 pantallas de Caudal. */
enum class Route { Income, Distribute, Home, Budget, Add, Movements, Calendar, Close, Goals, Profile, EditSplit }

/** Categoría quitada del borrador: su posición y si quedó archivada (con gastos) en vez de borrarse. */
class Undo(val env: Envelope, val index: Int, val archived: Boolean)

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
    /** Pantalla a la que vuelve "Editar reparto" al guardar o retroceder. */
    var editReturn by mutableStateOf(Route.Profile); private set

    // Borrador del onboarding (se guarda al pulsar "Empezar").
    var draftFreq by mutableStateOf(Frequency.MENSUAL); private set
    var draftIncome by mutableStateOf(700.0); private set
    var draftProfile by mutableStateOf(Profile.ESTUDIANTE); private set
    var draftEnvs by mutableStateOf(SeedData.presetEnvelopes(Profile.ESTUDIANTE)); private set
    var draftHasSav by mutableStateOf(false); private set
    var draftSavings by mutableStateOf(0.0); private set
    /** Reparto en % (selector S/ | %). */
    var draftPct by mutableStateOf(false); private set
    /** Panel "Nueva categoría" abierto. */
    var catSheet by mutableStateOf(false)
    /** Última categoría eliminada y su posición, para "Deshacer" (5 s). */
    var undo by mutableStateOf<Undo?>(null); private set
    private var undoJob: kotlinx.coroutines.Job? = null

    init {
        // Notificación y widget de gasto rápido: se redibujan solo cuando cambia algo que muestran.
        viewModelScope.launch {
            data.filter { it.loaded }.distinctUntilChangedBy { QuickAccess.signature(it) }.collect { QuickAccess.sync(getApplication(), it) }
        }
        viewModelScope.launch {
            repo.seedIfEmpty(today)
            val d = data.value.let { if (it.loaded) it else data.first { s -> s.loaded } }
            route = if (d.settings.onboarded) Route.Home else Route.Income
            if (d.settings.remindersOn) Reminders.apply(getApplication(), true, d.settings.qaHour)
        }
    }

    fun go(r: Route) { route = r }

    fun showToast(msg: String) {
        toast = msg
        viewModelScope.launch { delay(1900); if (toast == msg) toast = null }
    }

    // ---- Onboarding y Editar reparto (comparten el mismo borrador) ----
    fun setFreq(f: Frequency) { draftFreq = f }
    fun setIncome(v: Double) {
        val nv = v.coerceIn(0.0, 999_999.0)
        if (draftPct) draftEnvs = Budget.rescale(draftEnvs, draftIncome, nv)
        draftIncome = nv
    }
    fun setHasSav(v: Boolean) { draftHasSav = v }
    fun setSavings(v: Double) { draftSavings = v.coerceIn(0.0, 9_999_999.0) }
    fun setProfile(p: Profile) { draftProfile = p; draftEnvs = SeedData.presetEnvelopes(p) }
    fun setPct(on: Boolean) { draftPct = on }

    /** − / +: en % cambia 5% del ingreso (los fijos, S/ 1); en soles, S/ 10. Las archivadas no se editan. */
    fun stepEnvelope(id: String, dir: Int) {
        draftEnvs = draftEnvs.map { e ->
            if (e.id != id || e.archived) e else {
                val step = when { !draftPct -> 10.0; e.fixed -> 1.0; else -> draftIncome * 0.05 }
                e.copy(assigned = maxOf(0.0, Math.round((e.assigned + dir * step) * 100) / 100.0))
            }
        }
    }
    fun toggleFixed(id: String) { draftEnvs = draftEnvs.map { if (it.id == id && !it.archived) it.copy(fixed = !it.fixed, paid = false) else it } }
    fun cyclePayDay(id: String) {
        draftEnvs = draftEnvs.map { e ->
            if (e.id != id || e.archived) e else e.copy(payDay = SeedData.PAY_DAYS[(SeedData.PAY_DAYS.indexOf(e.payDay) + 1) % SeedData.PAY_DAYS.size])
        }
    }

    /** Agrega una categoría sugerida (por id del catálogo) o con nombre propio. Devuelve false si el nombre ya existe o está vacío. */
    fun addDraftCategory(name: String, catalogId: String? = null): Boolean {
        val e = SeedData.newExpenseCategory(name, catalogId, draftEnvs, data.value.retired) ?: return false
        draftEnvs = draftEnvs + e
        catSheet = false
        return true
    }

    /**
     * Quita una categoría (no la última activa). Sin gastos este periodo se borra; con gastos queda archivada
     * (sigue contando hasta empezar el nuevo periodo). Ofrece "Deshacer" por 5 s.
     */
    fun removeDraftCategory(id: String) {
        if (draftEnvs.count { !it.archived } <= 1) return
        val i = draftEnvs.indexOfFirst { it.id == id }; if (i < 0 || draftEnvs[i].archived) return
        val d = data.value
        val (list, archived) = if (d.settings.onboarded) Budget.removeCategory(draftEnvs, id, d.txs, PeriodMath.of(d.settings, today))
        else draftEnvs.filter { it.id != id } to false
        undo = Undo(draftEnvs[i], i, archived)
        draftEnvs = list
        undoJob?.cancel()
        undoJob = viewModelScope.launch { delay(5000); undo = null }
    }
    /** Restaura la MISMA categoría (mismo id): la desarchiva o la vuelve a insertar en su posición. */
    fun undoRemove() {
        val u = undo ?: return
        draftEnvs = if (draftEnvs.any { it.id == u.env.id }) draftEnvs.map { if (it.id == u.env.id) it.copy(archived = false) else it }
        else draftEnvs.toMutableList().also { it.add(u.index.coerceIn(0, it.size), u.env) }
        undoJob?.cancel(); undo = null
    }
    /** Desarchiva una categoría desde su fila (mientras siga el periodo). */
    fun restoreArchived(id: String) { draftEnvs = draftEnvs.map { if (it.id == id) it.copy(archived = false) else it }; catSheet = false }

    val draftUnassigned get() = draftIncome - Budget.assigned(draftEnvs)

    /** Abre "Editar reparto" con los datos guardados. Al guardar o retroceder vuelve a [from]. */
    fun startEditSplit(from: Route) {
        val d = data.value
        draftFreq = d.settings.freq; draftIncome = d.settings.income; draftProfile = d.settings.profile
        draftEnvs = d.envelopes; draftPct = d.settings.pctMode
        undo = null; catSheet = false; editReturn = from; route = Route.EditSplit
    }
    fun startEditCategories() = startEditSplit(Route.Profile)

    fun saveEditSplit() {
        if (draftUnassigned < 0) return
        viewModelScope.launch {
            val d = data.value
            repo.saveEnvelopes(draftEnvs)
            // Las eliminadas se guardan aparte: sus movimientos siguen mostrando la categoría original.
            repo.retireCategories(d.envelopes.filter { e -> draftEnvs.none { it.id == e.id } })
            repo.saveSettings(d.settings.copy(pctMode = draftPct))
            // Vuelve a la pantalla de origen solo cuando `data` ya refleja lo guardado, para que muestre los números nuevos.
            val want = draftEnvs.associate { it.id to it.assigned }
            kotlinx.coroutines.withTimeoutOrNull(1500) { data.first { x -> x.envelopes.associate { it.id to it.assigned } == want && x.settings.pctMode == draftPct } }
            undo = null; route = editReturn; showToast("Reparto actualizado")
        }
    }

    fun finishOnboarding() {
        if (draftUnassigned < 0) return
        viewModelScope.launch {
            repo.saveEnvelopes(draftEnvs)
            repo.saveSettings(data.value.settings.copy(
                onboarded = true, freq = draftFreq, income = draftIncome, profile = draftProfile,
                hasSav = draftHasSav, savings = if (draftHasSav) draftSavings else 0.0, pctMode = draftPct,
                periodStart = today.toEpochDay(), periodCutoff = 0, periodSeq = 0,
            ))
            undo = null; route = Route.Home
        }
    }

    // ---- Movimientos ----
    fun addTx(type: TxType, cat: String, amount: Double, note: String, fromTotal: Boolean = false, distributed: Boolean = false) {
        if (amount <= 0) return
        viewModelScope.launch {
            val id = repo.addTx(type, cat, amount, note.trim(), today, fromTotal, distributed)
            highlightTx = id
            showToast("${if (type == TxType.INGRESO) "Ingreso" else "Gasto"} guardado · ${Money.fmt(data.value.settings.currency, amount)}")
            delay(2500); if (highlightTx == id) highlightTx = null
        }
    }

    /** "+ Nueva" en Agregar (gasto): se suma al reparto con S/ 0. */
    fun createExpenseCategory(name: String, catalogId: String? = null): Boolean {
        val d = data.value
        val e = SeedData.newExpenseCategory(name, catalogId, d.envelopes, d.retired) ?: return false
        viewModelScope.launch { repo.saveEnvelopes(d.envelopes + e); showToast("${e.name} agregada · asígnale monto en Editar reparto") }
        return true
    }
    /** Restaura una categoría archivada (desde "+ Nueva" en Agregar). */
    fun restoreCategory(id: String) {
        val d = data.value; val e = d.envelopes.firstOrNull { it.id == id && it.archived } ?: return
        viewModelScope.launch { repo.saveEnvelopes(d.envelopes.map { if (it.id == id) it.copy(archived = false) else it }); showToast("${e.name} restaurada") }
    }
    /** "+ Nueva" en Agregar (ingreso). */
    fun createIncomeCategory(name: String, catalogId: String? = null): Boolean {
        val e = SeedData.newIncomeCategory(name, catalogId, data.value.incomeCats) ?: return false
        viewModelScope.launch { repo.addIncomeCategory(e); showToast("Categoría ${e.name} agregada") }
        return true
    }
    /** Ingreso de quien "Varía": "Repartir ahora" suma al ingreso a repartir y lleva a Editar reparto. */
    fun splitIncomeNow(cat: String, amount: Double, note: String) {
        if (amount <= 0) return
        val d = data.value; val newIncome = d.settings.income + amount
        viewModelScope.launch {
            repo.addTx(TxType.INGRESO, cat, amount, note.trim(), today, distributed = true)
            repo.saveSettings(d.settings.copy(income = newIncome))
            startEditSplit(Route.Home); draftIncome = newIncome
            if (d.settings.freq == Frequency.VARIA) draftEnvs = Budget.preloadFixed(draftEnvs, newIncome)
            showToast("Ingreso guardado · ${Money.fmt(d.settings.currency, amount)}")
        }
    }

    // ---- Presupuesto ----
    fun cover(toId: String, fromId: String) {
        val d = data.value; val period = PeriodMath.of(d.settings, today)
        val (envs, moved) = Budget.cover(d.envelopes, d.txs, period, toId, fromId)
        if (moved <= 0) return
        viewModelScope.launch {
            repo.saveEnvelopes(envs)
            val to = d.envelopes.first { it.id == toId }.name; val from = d.envelopes.first { it.id == fromId }.name
            showToast("Cubriste ${Money.fmt0(d.settings.currency, moved)} de $to con $from")
        }
    }

    // ---- Balance: pasar del total a una meta o retirar de ella ----
    /** Total que se ve en Inicio. */
    fun totalNow(): Double { val d = data.value; return Budget.total(d.settings, d.envelopes, d.txs, d.contributions) }

    /** Pasa dinero del total a una meta (depósito). No pasa del total disponible. */
    fun moveToGoal(goalId: String, amount: Double) {
        val g = data.value.goals.firstOrNull { it.id == goalId } ?: return
        if (amount <= 0 || amount > Budget.maxToGoal(totalNow()) + 1e-9) return
        viewModelScope.launch { repo.contribute(goalId, amount, today); showToast("Pasaste ${Money.fmt0(data.value.settings.currency, amount)} a ${g.name}") }
    }
    /** Retira de una meta y vuelve al total (retiro = aporte negativo). No pasa de lo que tiene la meta. */
    fun withdrawFromGoal(goalId: String, amount: Double) {
        val g = data.value.goals.firstOrNull { it.id == goalId } ?: return
        if (amount <= 0 || amount > Budget.maxFromGoal(g) + 1e-9) return
        viewModelScope.launch { repo.contribute(goalId, -amount, today); showToast("Retiraste ${Money.fmt0(data.value.settings.currency, amount)} de ${g.name}") }
    }

    // ---- Pagos fijos por confirmar ----
    /** Fijo cuyo pago real ya se confirmó y que sugiere ajustar su asignado: (id, monto sugerido). */
    var adjust by mutableStateOf<Pair<String, Double>?>(null); private set

    /** "Ya pagué": el gasto real queda como movimiento "Nombre (fijo)", el fijo pasa a pagado y su monto entra al historial. */
    fun payFixed(id: String, amount: Double, coverFromTotal: Boolean = false) {
        val d = data.value; val e = d.envelopes.firstOrNull { it.id == id && it.fixed && !it.paid } ?: return
        if (amount <= 0) return
        // Un fijo sin dinero reservado puede cubrirse desde el total (si alcanza).
        val base = if (coverFromTotal) Budget.reserveFromTotal(d.envelopes, id, amount, totalNow()) ?: run { showToast("Tu total no alcanza"); return } else d.envelopes
        viewModelScope.launch {
            repo.addTx(TxType.GASTO, id, amount, "${e.name} (fijo)", today)
            val envs = Budget.payFixed(base, id, amount)
            repo.saveEnvelopes(envs)
            showToast("${e.name} pagado · ${Money.fmt(d.settings.currency, amount)}")
            Budget.adjustSuggestion(envs.first { it.id == id })?.let { adjust = id to it }
        }
    }
    /** "Sí, ajustar": sube (o baja) el asignado del fijo al monto de los últimos 3 pagos. */
    fun acceptAdjust() {
        val (id, amt) = adjust ?: return; adjust = null
        viewModelScope.launch {
            // Espera a que el pago ya guardado llegue a `data`, para no pisar `paid` e `hist`.
            val d = data.first { s -> s.envelopes.any { it.id == id && it.paid } }
            // Subir el asignado sale del dinero sin repartir; si no alcanza, no se ajusta.
            val envs = Budget.adjustFixed(d.envelopes, d.settings.income, id, amt)
            if (envs == null) { showToast("No alcanza: máximo ${Money.fmt0(d.settings.currency, Budget.maxAssignable(d.envelopes, d.settings.income, id))}"); return@launch }
            repo.saveEnvelopes(envs)
            showToast("Ajustado a ${Money.fmt0(d.settings.currency, amt)}")
        }
    }
    fun dismissAdjust() { adjust = null }

    /** "Tu total" en Cubrir: sube el asignado de la categoría y su `cov`; el total baja lo mismo. */
    fun coverFromTotal(toId: String) {
        val d = data.value; val period = PeriodMath.of(d.settings, today)
        val env = d.envelopes.firstOrNull { it.id == toId } ?: return
        val deficit = Budget.deficit(env, d.txs, period)
        val (envs, used) = Budget.coverFromTotal(d.envelopes, toId, deficit, totalNow(), deficit)
        if (used <= 0) return
        viewModelScope.launch { repo.saveEnvelopes(envs); showToast("Cubriste ${Money.fmt0(d.settings.currency, used)} de ${env.name} con tu total") }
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

    // ---- Cierre del periodo ----
    /** "Pasar S/ X a mi total": el sobrante de las categorías (sin fijos pendientes) suma a `carry` y se cierra el periodo. Las metas no cambian. */
    fun closePeriod() {
        val d = data.value; val period = PeriodMath.of(d.settings, today)
        if (d.closes.any { it.key == period.key }) return
        val left = Budget.closeLeft(d.envelopes, d.txs, period)
        val result = Streak.resultFor(left)
        val cur = d.settings.currency
        val summary = if (left > 0) "${Money.fmt0(cur, left)} a tu total" else "Sin sobrante"
        viewModelScope.launch {
            repo.closePeriod(
                PeriodClose(period.key, period.start.toEpochDay(), PeriodMath.shortLabel(d.settings.freq, period), maxOf(0.0, left), result, summary),
                d.settings.copy(carry = d.settings.carry + left),
            )
        }
    }

    /** "Empezar nuevo periodo": solo después de cerrar. Ver [Budget.newPeriod]; el gastado se reinicia desde el último movimiento. */
    fun startNewPeriod(then: Route = Route.Home) {
        val d = data.value; val period = PeriodMath.of(d.settings, today)
        if (d.closes.none { it.key == period.key }) return
        val (s2, envs2) = Budget.newPeriod(d.settings, d.envelopes)
        val s3 = s2.copy(periodStart = today.toEpochDay(), periodCutoff = d.txs.maxOfOrNull { it.id } ?: 0L, periodSeq = d.settings.periodSeq + 1)
        viewModelScope.launch {
            repo.startPeriod(s3, envs2, Budget.archivedOf(d.envelopes))
            route = then
            showToast(if (d.settings.freq == Frequency.VARIA) "Nuevo periodo · reparte cuando entre dinero" else "Nuevo periodo empezado")
        }
    }

    // ---- Perfil ----
    fun setReminders(on: Boolean) {
        viewModelScope.launch { repo.saveSettings(data.value.settings.copy(remindersOn = on)) }
        Reminders.apply(getApplication(), on, data.value.settings.qaHour)
    }
    // ---- Acceso rápido ----
    fun setQaNotif(on: Boolean) = updateSettings { it.copy(qaNotif = on) }
    fun setQaHour(hour: Int) {
        updateSettings { it.copy(qaHour = hour) }
        if (data.value.settings.remindersOn) Reminders.apply(getApplication(), true, hour)
    }
    fun setQaMode(mode: String) = updateSettings { it.copy(qaMode = mode) }
    fun toggleQaPick(id: String) = updateSettings { it.copy(qaPick = QuickSpend.togglePick(it.qaPick, id)) }
    fun updateSettings(f: (AppSettings) -> AppSettings) {
        viewModelScope.launch {
            val d = data.value; val n = f(d.settings)
            repo.saveSettings(n)
            // Con el reparto en %, cambiar el ingreso reescala las categorías no fijas.
            if (n.pctMode && n.income != d.settings.income) repo.saveEnvelopes(Budget.rescale(d.envelopes, d.settings.income, n.income))
        }
    }
    fun setShared(on: Boolean) { viewModelScope.launch { repo.saveSettings(data.value.settings.copy(sharedOn = on)) } }
}
