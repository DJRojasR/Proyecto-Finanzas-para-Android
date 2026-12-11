package pe.platadiaria.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import pe.platadiaria.data.Account
import pe.platadiaria.data.AccountIds
import pe.platadiaria.data.AccountKind
import pe.platadiaria.data.AppDatabase
import pe.platadiaria.data.CategoryAllocation
import pe.platadiaria.data.Debt
import pe.platadiaria.data.EnvelopeAdjustment
import pe.platadiaria.data.Goal
import pe.platadiaria.data.IncomeSource
import pe.platadiaria.data.Movement
import pe.platadiaria.data.MovementType
import pe.platadiaria.data.MonthClose
import pe.platadiaria.data.Profile
import pe.platadiaria.data.RecurringPayment
import pe.platadiaria.data.ScheduleType
import pe.platadiaria.data.SettingsRepository
import pe.platadiaria.data.SettingsState
import pe.platadiaria.domain.Calculator
import pe.platadiaria.domain.Categories
import pe.platadiaria.domain.Dashboard
import pe.platadiaria.domain.EnvelopeLine
import pe.platadiaria.domain.Envelopes
import pe.platadiaria.domain.ExtraKind
import pe.platadiaria.domain.Extras
import pe.platadiaria.domain.GoalProgress
import pe.platadiaria.domain.Money
import pe.platadiaria.domain.ParsedMovement
import pe.platadiaria.domain.Questionnaire
import pe.platadiaria.notify.NotifScheduler
import pe.platadiaria.domain.Recurring
import java.time.LocalDate
import java.time.YearMonth

class FinanzasViewModel(app: Application) : AndroidViewModel(app) {

    private val db = AppDatabase.get(app)
    private val settingsRepo = SettingsRepository(app)

    val settings: StateFlow<SettingsState> = settingsRepo.state

    /**
     * Qué tablas ya llegaron de la base de datos. Los StateFlow arrancan con listas vacías y la BD
     * responde un instante después: el cierre de mes tiene que esperar los datos reales, si no
     * cerraría el mes con 0 movimientos o pisaría los sobres ya guardados.
     */
    private val loaded = MutableStateFlow(emptySet<String>())

    private fun <T> Flow<T>.track(key: String): Flow<T> = onEach {
        if (key !in loaded.value) loaded.value = loaded.value + key
    }

    /** Todas las billeteras (incluye archivadas; las pantallas filtran). */
    val accounts: StateFlow<List<Account>> =
        db.accountDao().observeAll().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    init {
        // Usuario nuevo: crea las billeteras por defecto (Efectivo, Yape, Plin, Banco).
        viewModelScope.launch {
            if (db.accountDao().count() == 0) db.accountDao().upsertAll(AccountIds.starter)
        }
        // Avisos diarios: se programan una vez (si ya estaban, se mantienen).
        NotifScheduler.schedule(app, settingsRepo.state.value, replace = false)
        // OJO: checkMonthClose() NO va aquí. Este init corre antes de que existan movements,
        // categoryAllocations, etc. (Kotlin inicializa en el orden del archivo) y la app se cerraba
        // al abrir con NullPointerException. Se llama en el init del final de la clase.
    }

    fun accountName(id: String): String = accounts.value.firstOrNull { it.id == id }?.name ?: AccountIds.label(id)

    /** Primera billetera activa del tipo pedido (o la primera que haya). */
    fun defaultAccountId(kind: AccountKind = AccountKind.CASH): String {
        val active = accounts.value.filter { !it.archived }
        return active.firstOrNull { it.kind == kind }?.id ?: active.firstOrNull()?.id ?: AccountIds.EFECTIVO
    }

    val movements: StateFlow<List<Movement>> =
        db.movementDao().observeAll().track("movements").stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val debts: StateFlow<List<Debt>> =
        db.debtDao().observeAll().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val goalList: StateFlow<List<Goal>> =
        db.goalDao().observeAll().track("goals").stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val goals: StateFlow<List<GoalProgress>> =
        combine(goalList, movements) { g, m -> Calculator.goals(g, m) }
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val recurring: StateFlow<List<RecurringPayment>> =
        db.recurringDao().observeAll().track("recurring").stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val dashboard: StateFlow<Dashboard> =
        combine(accounts, movements, settings, recurring) { a, m, s, r -> Calculator.dashboard(a, m, s, recurring = r) }
            .stateIn(
                viewModelScope,
                SharingStarted.Eagerly,
                Calculator.dashboard(emptyList(), emptyList(), SettingsState()),
            )

    // ---------- Sobres (presupuesto por categoría, persistido por mes) ----------

    val incomeSources: StateFlow<List<IncomeSource>> =
        db.incomeSourceDao().observeAll().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val categoryAllocations: StateFlow<List<CategoryAllocation>> =
        db.categoryAllocationDao().observeAll().track("allocations").stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val envelopeAdjustments: StateFlow<List<EnvelopeAdjustment>> =
        db.envelopeAdjustmentDao().observeAll().track("adjustments").stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val monthCloses: StateFlow<List<MonthClose>> =
        db.monthCloseDao().observeAll().track("closes").stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** Cierres de mes cuyo sobrante/déficit el usuario todavía no decidió a dónde va. */
    val pendingCloses: StateFlow<List<MonthClose>> =
        monthCloses.map { list -> list.filter { !it.resolved }.sortedBy { it.yyyymm } }
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** Sobres del mes actual, sin la categoría "de paso" de ingresos ocasionales recién asignados. */
    val envelopes: StateFlow<List<EnvelopeLine>> =
        combine(categoryAllocations, movements, envelopeAdjustments) { a, m, adj ->
            Envelopes.lines(Envelopes.yyyymm(LocalDate.now()), a, m, adj).filter { it.category != Categories.SIN_ASIGNAR }
        }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** Ingresos ocasionales (propinas, extras…) que el usuario marcó para decidir su destino después. */
    val unassignedIncome: StateFlow<List<Movement>> =
        movements.map { list -> list.filter { it.type == MovementType.INGRESO && !it.settled } }
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    // ---------- Perfil y calendario ----------

    fun setProfile(p: Profile) = settingsRepo.setProfile(p)
    fun setName(name: String) = settingsRepo.setName(name)
    fun setSalary(cents: Long) = settingsRepo.setSalary(cents)

    /**
     * Aplica el cuestionario (primera vez o al volver a responderlo desde Ajustes).
     * No borra nada: actualiza perfil, calendario y orden de categorías; suma al plan;
     * crea la meta, el fondo de emergencia o la tarjeta solo si no existían.
     */
    fun applyQuiz(answers: Map<String, String>) {
        val r = Questionnaire.build(answers)
        settingsRepo.completeOnboarding(r.name, r.profile, r.incomeCents, r.scheduleType to r.scheduleValue)
        settingsRepo.setQuiz(answers, r.expenseOrder, r.incomeOrder)
        val monthly = Calculator.monthlySalary(settings.value)
        if (r.profile == Profile.SUELDO) {
            settingsRepo.setExtras(
                r.gratiOn, Extras.suggestedAmount(ExtraKind.GRATIFICACION, monthly),
                r.ctsOn, Extras.suggestedAmount(ExtraKind.CTS, monthly),
            )
        }
        if (r.budgets.isNotEmpty()) settingsRepo.setBudgets(settings.value.budgets + r.budgets)
        val existingGoals = goalList.value
        r.goal?.let { g ->
            if (existingGoals.none { it.iconKey == g.iconKey }) createGoal(g.name, g.iconKey, g.targetCents, null)
        }
        // Ahorro que ya tenía antes de usar la app: se registra una sola vez (si vuelve a responder el
        // cuestionario y la meta "Ahorro general" ya existe, no se duplica el movimiento).
        if (r.initialSavingsCents > 0 && existingGoals.none { it.iconKey == "ahorro_general" }) {
            addInitialSavings(r.initialSavingsCents)
        }
        if (r.emergency && existingGoals.none { it.iconKey == "emergencia" }) {
            val planMonthly = r.budgets.values.sum() + Recurring.monthlyTotal(recurring.value)
            val estimate = when {
                planMonthly > 0 -> planMonthly
                monthly > 0 -> monthly * 8 / 10
                else -> 50_000L
            }
            createEmergencyFund(Calculator.emergencyTarget(estimate, r.emergencyMonths))
        }
        r.cardPreset?.let { key ->
            if (accounts.value.none { it.kind == AccountKind.CREDIT && it.presetKey == key }) {
                val bank = pe.platadiaria.domain.AccountCatalog.find(key)?.name
                addAccount(if (bank != null) "Tarjeta $bank" else "Tarjeta de crédito", AccountKind.CREDIT, key, 0L, null, 5)
            }
        }
    }

    fun completeOnboarding(r: OnboardingResult) {
        settingsRepo.completeOnboarding(r.name, r.profile, r.salaryCents, r.schedule)
        if (r.profile == Profile.SUELDO && r.salaryCents > 0) {
            val monthly = Calculator.monthlySalary(settings.value)
            settingsRepo.setExtras(
                r.gratiOn, Extras.suggestedAmount(ExtraKind.GRATIFICACION, monthly),
                r.ctsOn, Extras.suggestedAmount(ExtraKind.CTS, monthly),
            )
            if (r.createEmergency) createEmergencyFund(Calculator.emergencyTarget(monthly, 3))
        }
    }

    /** Registra el sueldo con un toque (entra al Banco). */
    fun registerSalary(cents: Long) = addMovement(MovementType.INGRESO, cents, "Sueldo", "Sueldo", defaultAccountId(AccountKind.BANK))

    /** "Ahora no" para el sueldo de ese día de pago. */
    fun dismissSalary(payday: java.time.LocalDate) = settingsRepo.dismissSalary(payday.toEpochDay())
    fun setSchedule(type: ScheduleType, value: Long) = settingsRepo.setSchedule(type, value)
    fun setFixedPending(cents: Long) = settingsRepo.setFixedPending(cents)
    fun dismissFirstSteps() = settingsRepo.dismissFirstSteps()

    /** Ajusta los saldos para que el saldo ACTUAL de cada billetera sea el que indica el usuario. */
    fun setCurrentBalances(current: Map<String, Long>) {
        val movementSum = Calculator.balances(emptyList(), movements.value)
        viewModelScope.launch {
            db.accountDao().upsertAll(
                accounts.value.filter { it.id in current }.map { a ->
                    a.copy(initialCents = (current[a.id] ?: 0L) - (movementSum[a.id] ?: 0L))
                },
            )
            settingsRepo.markBalancesSet()
        }
    }

    // ---------- Billeteras ----------

    /**
     * Crea una billetera. [currentCents] es lo que tiene ahora (para tarjetas, lo que debe, en positivo).
     */
    fun addAccount(
        name: String,
        kind: AccountKind,
        presetKey: String,
        currentCents: Long,
        creditLimitCents: Long? = null,
        payDay: Int? = null,
        colorArgb: Long? = null,
        iconKey: String? = null,
    ) {
        if (name.isBlank()) return
        val order = (accounts.value.maxOfOrNull { it.sortOrder } ?: 0) + 1
        viewModelScope.launch {
            db.accountDao().upsertAll(
                listOf(
                    Account(
                        id = "ACC" + System.currentTimeMillis(),
                        initialCents = if (kind == AccountKind.CREDIT) -currentCents else currentCents,
                        name = name.trim(),
                        kind = kind,
                        presetKey = presetKey,
                        sortOrder = order,
                        creditLimitCents = creditLimitCents,
                        payDay = payDay,
                        colorArgb = colorArgb,
                        iconKey = iconKey,
                    ),
                ),
            )
        }
    }

    fun updateAccount(a: Account) {
        viewModelScope.launch { db.accountDao().upsertAll(listOf(a)) }
    }

    /**
     * Quita una billetera: si nunca se usó, se borra; si tiene movimientos pero saldo 0, se archiva.
     * Devuelve por [onResult] el mensaje para mostrar.
     */
    fun removeAccount(a: Account, onResult: (String) -> Unit) {
        val balance = Calculator.balances(accounts.value, movements.value)[a.id] ?: 0L
        viewModelScope.launch {
            val used = db.movementDao().countForAccount(a.id)
            when {
                used == 0 -> { db.accountDao().delete(a); onResult("${a.name} eliminada") }
                balance == 0L -> { db.accountDao().upsertAll(listOf(a.copy(archived = true))); onResult("${a.name} archivada") }
                else -> onResult("Primero deja ${a.name} en S/ 0 (muévela a otra billetera)")
            }
        }
    }

    // ---------- Presupuesto, gratificación, CTS, fondo de emergencia ----------

    fun setBudgets(budgets: Map<String, Long>) = settingsRepo.setBudgets(budgets)

    fun setShowDaily(on: Boolean) = settingsRepo.setShowDaily(on)

    /** Avisos de la campanita que ya se vieron en esta sesión (para apagar el globito rojo). */
    private val _seenAlerts = MutableStateFlow(emptySet<String>())
    val seenAlerts: StateFlow<Set<String>> = _seenAlerts

    fun markAlertsSeen(keys: Collection<String>) {
        _seenAlerts.value = _seenAlerts.value + keys
    }

    // ---------- Fuentes de ingreso ----------

    fun saveIncomeSource(source: IncomeSource) {
        if (source.name.isBlank()) return
        viewModelScope.launch { db.incomeSourceDao().upsert(source) }
    }

    fun deleteIncomeSource(source: IncomeSource) {
        viewModelScope.launch { db.incomeSourceDao().delete(source) }
    }

    // ---------- Sobres ----------

    /** Mueve sobrante de [fromCategory] a [toCategory] dentro del mes actual (no toca ninguna cuenta real). */
    fun adjustEnvelope(fromCategory: String, toCategory: String, cents: Long, note: String = "") {
        if (cents <= 0 || fromCategory == toCategory) return
        viewModelScope.launch {
            db.envelopeAdjustmentDao().insert(
                EnvelopeAdjustment(
                    yyyymm = Envelopes.yyyymm(LocalDate.now()),
                    fromCategory = fromCategory,
                    toCategory = toCategory,
                    amountCents = cents,
                    note = note,
                    timestamp = System.currentTimeMillis(),
                ),
            )
        }
    }

    /** Decide el destino de un ingreso ocasional (propina, extra…) que había quedado "sin asignar". */
    fun assignUnassignedIncome(movement: Movement, destination: UnassignedDestination) {
        viewModelScope.launch {
            when (destination) {
                is UnassignedDestination.FreeSpend -> Unit
                is UnassignedDestination.ToGoal -> db.movementDao().insertAll(
                    listOf(
                        Movement(
                            type = MovementType.AHORRO,
                            amountCents = movement.amountCents,
                            category = Categories.AHORRO,
                            description = "${movement.description} → ${goalList.value.firstOrNull { it.id == destination.goalId }?.name ?: "meta"}",
                            accountId = movement.accountId,
                            timestamp = System.currentTimeMillis(),
                            goalId = destination.goalId,
                        ),
                    ),
                )
                is UnassignedDestination.ToEnvelope -> db.envelopeAdjustmentDao().insert(
                    EnvelopeAdjustment(
                        yyyymm = Envelopes.yyyymm(LocalDate.now()),
                        fromCategory = Categories.SIN_ASIGNAR,
                        toCategory = destination.category,
                        amountCents = movement.amountCents,
                        note = movement.description,
                        timestamp = System.currentTimeMillis(),
                    ),
                )
            }
            db.movementDao().update(movement.copy(settled = true))
        }
    }

    /**
     * Si corresponde, cierra el/los mes(es) pendientes: calcula el neto de sus sobres, suma o
     * rompe la racha, manda el sobrante al fondo de emergencia (o retira el déficit de ahí), y
     * siembra los sobres del mes nuevo. La primera vez que el usuario tiene perfil (lastClosedMonth
     * == 0) solo siembra el mes actual, porque no hay un mes anterior real que cerrar.
     */
    private fun checkMonthClose() {
        viewModelScope.launch {
            // Espera a que la BD entregue los datos reales (ver [loaded]).
            loaded.first { it.containsAll(MONTH_CLOSE_TABLES) }
            val s = settings.value
            if (s.profile == null) return@launch
            val today = LocalDate.now()
            val currentYyyymm = Envelopes.yyyymm(today)
            if (s.lastClosedMonth == 0) {
                seedMonth(currentYyyymm)
                settingsRepo.setLastClosedMonth(currentYyyymm)
                return@launch
            }
            var closingMonth = YearMonth.of(s.lastClosedMonth / 100, s.lastClosedMonth % 100)
            val currentYm = YearMonth.of(today.year, today.monthValue)
            while (closingMonth.isBefore(currentYm)) {
                closeMonth(Envelopes.yyyymm(closingMonth.atDay(1)))
                closingMonth = closingMonth.plusMonths(1)
                settingsRepo.setLastClosedMonth(Envelopes.yyyymm(closingMonth.atDay(1)))
            }
            seedMonth(currentYyyymm)
        }
    }

    /**
     * Calcula el neto de [closingYyyymm], actualiza la racha (con congelamientos) y, si hay una
     * preferencia guardada ([SettingsState.surplusSplitPreference]), manda el sobrante/déficit a
     * donde el usuario eligió; si no hay preferencia, deja el cierre "pendiente de resolver" (ver
     * [pendingCloses] y [resolvePendingClose]) en vez de asumir un destino.
     *
     * Regla de racha elegida para esta app (como el "streak freeze" de Duolingo): cada 3 meses
     * seguidos en positivo se gana 1 congelamiento nuevo, con tope acumulado de 2. Si un mes cierra
     * en déficit: con un congelamiento disponible, se gasta 1 y la racha se mantiene igual (no sube
     * ni baja ese mes); sin congelamientos, la racha se rompe a 0 como antes.
     */
    private suspend fun closeMonth(closingYyyymm: Int) {
        val lines = Envelopes.lines(closingYyyymm, categoryAllocations.value, movements.value, envelopeAdjustments.value)
            .filter { it.category != Categories.SIN_ASIGNAR }
        val net = Envelopes.monthNet(lines)
        val prevStreak = settings.value.currentStreak
        val prevFreezes = settings.value.streakFreezesAvailable
        val now = System.currentTimeMillis()

        var newStreak = prevStreak
        var newFreezes = prevFreezes
        var usedFreeze = false
        if (net >= 0) {
            newStreak = prevStreak + 1
            if (newStreak % 3 == 0) newFreezes = (prevFreezes + 1).coerceAtMost(2)
        } else if (prevFreezes > 0) {
            newFreezes = prevFreezes - 1
            usedFreeze = true
        } else {
            newStreak = 0
        }

        val preference = settings.value.surplusSplitPreference
        val resolved = when {
            net == 0L -> true
            preference != null -> { applySurplusDestination(net, preference, now); true }
            else -> false
        }

        db.monthCloseDao().insert(
            MonthClose(yyyymm = closingYyyymm, netCents = net, streakAfter = newStreak, closedAt = now, resolved = resolved, usedFreeze = usedFreeze),
        )
        settingsRepo.setStreak(newStreak)
        settingsRepo.setStreakFreezes(newFreezes)
    }

    /**
     * Decisión del usuario sobre un cierre de mes que había quedado pendiente: aplica el Movement
     * AHORRO/RETIRO al destino elegido, marca el cierre como resuelto y, si pidió recordarlo, lo
     * guarda como preferencia para los próximos cierres automáticos.
     */
    fun resolvePendingClose(yyyymm: Int, destino: String, guardarComoPreferencia: Boolean) {
        viewModelScope.launch {
            val close = monthCloses.value.firstOrNull { it.yyyymm == yyyymm && !it.resolved } ?: return@launch
            applySurplusDestination(close.netCents, destino, System.currentTimeMillis())
            db.monthCloseDao().update(close.copy(resolved = true))
            if (guardarComoPreferencia) settingsRepo.setSurplusSplitPreference(destino)
        }
    }

    /**
     * Manda el neto de un cierre de mes a [destino]: "ahorro" → meta "Ahorro general" (se crea si no
     * existe, mismo patrón que [addInitialSavings]); "meta:<id>" → esa meta; "dividir" o
     * "dividir:<id>" → mitad a Ahorro general y mitad a la meta <id> (o, si no se especifica una, a
     * la meta más reciente que no sea Ahorro general ni Fondo de emergencia; si no hay ninguna otra,
     * todo va a Ahorro general).
     */
    private suspend fun applySurplusDestination(net: Long, destino: String, now: Long) {
        if (net == 0L) return
        when {
            destino == "ahorro" -> {
                val (id, name) = ensureGoalByIconKey("ahorro_general", "Ahorro general", net, now)
                moveNetAmount(net, id, name, now)
            }
            destino.startsWith("meta:") -> {
                val goalId = destino.removePrefix("meta:").toLongOrNull() ?: return
                val name = goalList.value.firstOrNull { it.id == goalId }?.name ?: return
                moveNetAmount(net, goalId, name, now)
            }
            destino == "dividir" || destino.startsWith("dividir:") -> {
                val half = net / 2
                val rest = net - half
                val (ahorroId, ahorroName) = ensureGoalByIconKey("ahorro_general", "Ahorro general", half, now)
                moveNetAmount(half, ahorroId, ahorroName, now)
                val explicitId = destino.removePrefix("dividir:").toLongOrNull()
                val target = explicitId?.let { id -> goalList.value.firstOrNull { it.id == id } }
                    ?: goalList.value.filter { it.iconKey != "ahorro_general" && it.iconKey != "emergencia" }.maxByOrNull { it.createdAt }
                if (target != null) moveNetAmount(rest, target.id, target.name, now) else moveNetAmount(rest, ahorroId, ahorroName, now)
            }
        }
    }

    /** Busca una meta por [iconKey] (ej. "ahorro_general") o la crea si no existe. */
    private suspend fun ensureGoalByIconKey(iconKey: String, defaultName: String, amountCents: Long, now: Long): Pair<Long, String> {
        goalList.value.firstOrNull { it.iconKey == iconKey }?.let { return it.id to it.name }
        val id = db.goalDao().insert(Goal(name = defaultName, iconKey = iconKey, targetCents = kotlin.math.abs(amountCents).coerceAtLeast(1), createdAt = now))
        return id to defaultName
    }

    /** AHORRO si [amountCents] > 0 (sobrante), RETIRO (acotado a lo guardado) si < 0 (déficit). */
    private suspend fun moveNetAmount(amountCents: Long, goalId: Long, goalName: String, now: Long) {
        if (amountCents > 0) {
            db.movementDao().insertAll(
                listOf(
                    Movement(
                        type = MovementType.AHORRO,
                        amountCents = amountCents,
                        category = Categories.AHORRO,
                        description = "Cierre de mes: sobrante a $goalName",
                        accountId = AccountIds.VIRTUAL,
                        timestamp = now,
                        goalId = goalId,
                    ),
                ),
            )
        } else if (amountCents < 0) {
            val saved = Calculator.goalSaved(goalId, movements.value)
            val withdraw = minOf(-amountCents, saved)
            if (withdraw > 0) {
                db.movementDao().insertAll(
                    listOf(
                        Movement(
                            type = MovementType.RETIRO,
                            amountCents = withdraw,
                            category = Categories.RETIRO,
                            description = "Cierre de mes: déficit cubierto por $goalName",
                            accountId = AccountIds.VIRTUAL,
                            timestamp = now,
                            goalId = goalId,
                        ),
                    ),
                )
            }
        }
    }

    /**
     * Pone los sobres del mes [targetYyyymm]: pagos fijos activos primero (isFixed=true), luego el
     * presupuesto manual (settings.budgets) encima; si una categoría tiene ambos, se suman y queda
     * isFixed=true (parte de lo asignado es un pago que sí o sí hay que pagar). No hace nada si el
     * mes ya tiene sobres (para no pisar reasignaciones que el usuario ya hizo este mes).
     */
    private suspend fun seedMonth(targetYyyymm: Int) {
        if (categoryAllocations.value.any { it.yyyymm == targetYyyymm }) return
        val merged = LinkedHashMap<String, Pair<Long, Boolean>>()
        recurring.value.filter { it.active }.forEach { r ->
            val prev = merged[r.category]
            merged[r.category] = ((prev?.first ?: 0L) + r.amountCents) to true
        }
        settings.value.budgets.forEach { (cat, cents) ->
            val prev = merged[cat]
            merged[cat] = ((prev?.first ?: 0L) + cents) to (prev?.second ?: false)
        }
        if (merged.isEmpty()) return
        db.categoryAllocationDao().upsertAll(
            merged.map { (cat, v) -> CategoryAllocation(yyyymm = targetYyyymm, category = cat, allocatedCents = v.first, isFixed = v.second) },
        )
    }

    // ---------- Notificaciones ----------

    fun setNotifications(morning: Boolean, morningHour: Int, night: Boolean, nightHour: Int, payments: Boolean) {
        settingsRepo.setNotifications(morning, morningHour, night, nightHour, payments)
        NotifScheduler.schedule(getApplication(), settings.value, replace = true)
    }

    fun markNotifAsked() = settingsRepo.markNotifAsked()

    fun testNotifications() = NotifScheduler.testNow(getApplication())

    fun setExtras(gratiOn: Boolean, gratiCents: Long, ctsOn: Boolean, ctsCents: Long) =
        settingsRepo.setExtras(gratiOn, gratiCents, ctsOn, ctsCents)

    fun dismissExtra(kind: ExtraKind) = settingsRepo.markExtraDone(Extras.key(kind, LocalDate.now()))

    fun dismissEmergency() = settingsRepo.dismissEmergency()

    /** Meta recomendada para el fondo de emergencia (3 meses de gastos). */
    fun emergencyTarget(months: Int = 3): Long =
        Calculator.emergencyTarget(
            Calculator.monthlyExpenseEstimate(movements.value, recurring.value, settings.value),
            months,
        )

    fun createEmergencyFund(targetCents: Long) =
        createGoal("Fondo de emergencia", "emergencia", targetCents, null)

    /**
     * Ahorro que el usuario ya tenía antes de usar la app (lo dijo en el cuestionario).
     * No hay "ahorro libre" sin meta en el modelo actual (AHORRO/RETIRO siempre van a un goalId),
     * así que se guarda en una meta implícita "Ahorro general" (mismo patrón que el fondo de
     * emergencia de [closeMonth]: se busca por iconKey y se crea solo si no existe).
     * accountId = VIRTUAL porque es plata que ya tenía, no sale de ninguna billetera ya contada.
     */
    private fun addInitialSavings(cents: Long) {
        if (cents <= 0) return
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val savingsGoalId = goalList.value.firstOrNull { it.iconKey == "ahorro_general" }?.id
                ?: db.goalDao().insert(Goal(name = "Ahorro general", iconKey = "ahorro_general", targetCents = cents, createdAt = now))
            db.movementDao().insertAll(
                listOf(
                    Movement(
                        type = MovementType.AHORRO,
                        amountCents = cents,
                        category = Categories.AHORRO,
                        description = "Ahorro que ya tenías",
                        accountId = AccountIds.VIRTUAL,
                        timestamp = now,
                        goalId = savingsGoalId,
                    ),
                ),
            )
        }
    }

    /**
     * Registra la gratificación/CTS y la reparte: una parte al fondo de emergencia (lo crea si no existe),
     * otra a una meta, y el resto queda libre.
     */
    fun distributeExtra(
        kind: ExtraKind,
        totalCents: Long,
        accountId: String,
        emergencyCents: Long,
        goalId: Long?,
        goalCents: Long,
    ) {
        if (totalCents <= 0) return
        val today = LocalDate.now()
        val label = Extras.label(kind, today)
        val target = emergencyTarget()
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            db.movementDao().insertAll(
                listOf(Movement(type = MovementType.INGRESO, amountCents = totalCents, category = "Bonos", description = label, accountId = accountId, timestamp = now)),
            )
            if (emergencyCents > 0) {
                val emergencyId = goalList.value.firstOrNull { it.iconKey == "emergencia" }?.id
                    ?: db.goalDao().insert(Goal(name = "Fondo de emergencia", iconKey = "emergencia", targetCents = target.coerceAtLeast(emergencyCents), createdAt = now))
                db.movementDao().insertAll(
                    listOf(Movement(type = MovementType.AHORRO, amountCents = emergencyCents, category = Categories.AHORRO, description = "$label → fondo de emergencia", accountId = accountId, timestamp = now + 1, goalId = emergencyId)),
                )
            }
            if (goalId != null && goalCents > 0) {
                val name = goalList.value.firstOrNull { it.id == goalId }?.name ?: "meta"
                db.movementDao().insertAll(
                    listOf(Movement(type = MovementType.AHORRO, amountCents = goalCents, category = Categories.AHORRO, description = "$label → $name", accountId = accountId, timestamp = now + 2, goalId = goalId)),
                )
            }
            settingsRepo.markExtraDone(Extras.key(kind, today))
        }
    }

    // ---------- Movimientos ----------

    fun saveParsed(items: List<ParsedMovement>) {
        if (items.isEmpty()) return
        val now = System.currentTimeMillis()
        viewModelScope.launch {
            db.movementDao().insertAll(
                items.mapIndexed { i, p ->
                    Movement(
                        type = p.type,
                        amountCents = p.amountCents,
                        category = p.category,
                        description = p.description,
                        accountId = p.accountId,
                        timestamp = now + i,
                    )
                },
            )
        }
    }

    // ---------- Deshacer el último registro (botón en el aviso flotante) ----------

    private val _undoable = MutableStateFlow<List<Long>>(emptyList())
    /** Ids del último gasto/ingreso/movimiento guardado que todavía se puede deshacer. */
    val undoable: StateFlow<List<Long>> = _undoable

    fun clearUndo() {
        _undoable.value = emptyList()
    }

    fun undoLastSave(onDone: () -> Unit = {}) {
        val ids = _undoable.value
        if (ids.isEmpty()) return
        _undoable.value = emptyList()
        viewModelScope.launch {
            db.movementDao().deleteByIds(ids)
            onDone()
        }
    }

    // ---------- Tus datos: exportar a CSV ----------

    /**
     * Escribe todos los movimientos en un CSV que abre Excel/Google Sheets (UTF-8 con BOM para las
     * tildes). Los gastos van en negativo. Devuelve cuántas filas escribió, o -1 si falló.
     */
    fun exportCsv(resolver: android.content.ContentResolver, uri: android.net.Uri, onDone: (Int) -> Unit) {
        val list = movements.value.sortedBy { it.timestamp }
        val names = accounts.value.associate { it.id to it.name }
        viewModelScope.launch {
            val ok = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                runCatching {
                    val out = resolver.openOutputStream(uri) ?: error("sin archivo")
                    out.use {
                        it.write(byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()))
                        it.write(
                            pe.platadiaria.domain.CsvExport.build(list) { id -> names[id] ?: AccountIds.label(id) }
                                .toByteArray(Charsets.UTF_8),
                        )
                    }
                }.isSuccess
            }
            onDone(if (ok) list.size else -1)
        }
    }

    // ---------- Intro y cierre de mes ----------

    fun markIntroSeen() = settingsRepo.markIntroSeen()

    /** "Decidir después": el cierre de mes no vuelve a aparecer solo hasta mañana (queda en la campanita). */
    fun snoozeClose() = settingsRepo.snoozeClose(LocalDate.now().plusDays(1).toEpochDay())

    /** Desde la campanita: volver a mostrar el cierre de mes ahora. */
    fun unsnoozeClose() = settingsRepo.snoozeClose(0)

    fun addMovement(
        type: MovementType,
        cents: Long,
        category: String,
        description: String,
        accountId: String,
        timestamp: Long = System.currentTimeMillis(),
        incomeSourceId: Long? = null,
        settled: Boolean = true,
    ) {
        if (cents <= 0) return
        viewModelScope.launch {
            _undoable.value = db.movementDao().insertAll(
                listOf(
                    Movement(
                        type = type,
                        amountCents = cents,
                        category = category,
                        description = description.trim().ifBlank { category },
                        accountId = accountId,
                        timestamp = timestamp,
                        incomeSourceId = incomeSourceId,
                        settled = settled,
                    ),
                ),
            )
        }
    }

    /** Mover plata entre tus billeteras (no es gasto ni ingreso). */
    fun addTransfer(cents: Long, from: String, to: String, note: String, timestamp: Long = System.currentTimeMillis()) {
        if (cents <= 0 || from == to) return
        viewModelScope.launch {
            _undoable.value = db.movementDao().insertAll(
                listOf(
                    Movement(
                        type = MovementType.TRANSFERENCIA,
                        amountCents = cents,
                        category = Categories.TRANSFERENCIA,
                        description = note.trim().ifBlank { "${accountName(from)} → ${accountName(to)}" },
                        accountId = from,
                        toAccountId = to,
                        timestamp = timestamp,
                    ),
                ),
            )
        }
    }

    // ---------- Pagos fijos ----------

    fun saveRecurring(r: RecurringPayment) {
        if (r.name.isBlank() || r.amountCents <= 0) return
        viewModelScope.launch {
            if (r.id == 0L) db.recurringDao().insert(r) else db.recurringDao().update(r)
        }
    }

    fun deleteRecurring(r: RecurringPayment) {
        viewModelScope.launch { db.recurringDao().delete(r) }
    }

    /**
     * Paga el próximo vencimiento: crea el gasto (marcado como pago fijo) y avanza al mes siguiente.
     * Devuelve el mensaje para el aviso.
     */
    fun payRecurring(r: RecurringPayment): String {
        val today = LocalDate.now()
        val updated = Recurring.afterPayment(r, today)
        viewModelScope.launch {
            db.movementDao().insertAll(
                listOf(
                    Movement(
                        type = MovementType.GASTO,
                        amountCents = r.amountCents,
                        category = r.category,
                        description = r.name,
                        accountId = r.accountId,
                        timestamp = System.currentTimeMillis(),
                        recurringId = r.id,
                    ),
                ),
            )
            db.recurringDao().update(updated)
        }
        return when {
            !updated.active -> "¡Terminaste de pagar ${r.name}! 🎉"
            updated.remainingInstallments != null -> "${r.name} pagado · faltan ${updated.remainingInstallments} cuotas"
            else -> "${r.name} pagado · ${Money.short(r.amountCents)}"
        }
    }

    fun updateMovement(m: Movement) {
        viewModelScope.launch { db.movementDao().update(m) }
    }

    fun deleteMovement(m: Movement) {
        viewModelScope.launch { db.movementDao().delete(m) }
    }

    // ---------- Metas ----------

    fun createGoal(name: String, iconKey: String, targetCents: Long, deadlineEpochDay: Long?) {
        if (name.isBlank() || targetCents <= 0) return
        viewModelScope.launch {
            db.goalDao().insert(
                Goal(
                    name = name.trim(),
                    iconKey = iconKey,
                    targetCents = targetCents,
                    deadlineEpochDay = deadlineEpochDay,
                    createdAt = System.currentTimeMillis(),
                ),
            )
        }
    }

    fun contributeToGoal(goal: Goal, cents: Long, accountId: String) =
        goalMovement(goal, cents, accountId, MovementType.AHORRO, "Aporte a ${goal.name}")

    fun withdrawFromGoal(goal: Goal, cents: Long, accountId: String) =
        goalMovement(goal, cents, accountId, MovementType.RETIRO, "Retiro de ${goal.name}")

    private fun goalMovement(goal: Goal, cents: Long, accountId: String, type: MovementType, text: String) {
        if (cents <= 0) return
        viewModelScope.launch {
            db.movementDao().insertAll(
                listOf(
                    Movement(
                        type = type,
                        amountCents = cents,
                        category = Categories.defaultFor(type),
                        description = text,
                        accountId = accountId,
                        timestamp = System.currentTimeMillis(),
                        goalId = goal.id,
                    ),
                ),
            )
        }
    }

    /** Elimina la meta. Si tenía plata guardada, vuelve a Efectivo. */
    fun deleteGoal(progress: GoalProgress) {
        viewModelScope.launch {
            if (progress.savedCents > 0) {
                db.movementDao().insertAll(
                    listOf(
                        Movement(
                            type = MovementType.RETIRO,
                            amountCents = progress.savedCents,
                            category = Categories.RETIRO,
                            description = "Cierre de ${progress.goal.name}",
                            accountId = defaultAccountId(AccountKind.CASH),
                            timestamp = System.currentTimeMillis(),
                            goalId = progress.goal.id,
                        ),
                    ),
                )
            }
            db.goalDao().delete(progress.goal)
        }
    }

    // ---------- Deudas ----------

    fun addDebt(person: String, cents: Long, iOwe: Boolean) {
        if (person.isBlank() || cents <= 0) return
        viewModelScope.launch {
            db.debtDao().insert(Debt(person = person.trim(), amountCents = cents, iOwe = iOwe, createdAt = System.currentTimeMillis()))
        }
    }

    fun toggleDebtSettled(debt: Debt) {
        viewModelScope.launch { db.debtDao().update(debt.copy(settled = !debt.settled)) }
    }

    fun deleteDebt(debt: Debt) {
        viewModelScope.launch { db.debtDao().delete(debt) }
    }

    // ---------- Próximamente ----------

    fun toggleRoadmap(id: String) = settingsRepo.toggleRoadmap(id)
    fun addIdea(text: String) = settingsRepo.addIdea(text)
    fun removeIdea(index: Int) = settingsRepo.removeIdea(index)

    // Tiene que ser el ÚLTIMO bloque de la clase: aquí ya están creados todos los StateFlow.
    init {
        checkMonthClose()
    }

    private companion object {
        val MONTH_CLOSE_TABLES = setOf("movements", "goals", "recurring", "allocations", "adjustments", "closes")
    }
}

/** A dónde puede ir un ingreso ocasional que estaba "sin asignar". */
sealed interface UnassignedDestination {
    data object FreeSpend : UnassignedDestination
    data class ToGoal(val goalId: Long) : UnassignedDestination
    data class ToEnvelope(val category: String) : UnassignedDestination
}

/** Lo que se responde en la bienvenida. */
data class OnboardingResult(
    val name: String,
    val profile: Profile,
    val salaryCents: Long = 0,
    val schedule: Pair<ScheduleType, Long>? = null,
    val gratiOn: Boolean = false,
    val ctsOn: Boolean = false,
    val createEmergency: Boolean = false,
)
