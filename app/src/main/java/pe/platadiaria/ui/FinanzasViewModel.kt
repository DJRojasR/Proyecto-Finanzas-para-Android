package pe.platadiaria.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import pe.platadiaria.data.Account
import pe.platadiaria.data.AccountIds
import pe.platadiaria.data.AccountKind
import pe.platadiaria.data.AppDatabase
import pe.platadiaria.data.Debt
import pe.platadiaria.data.Goal
import pe.platadiaria.data.Movement
import pe.platadiaria.data.MovementType
import pe.platadiaria.data.Profile
import pe.platadiaria.data.RecurringPayment
import pe.platadiaria.data.ScheduleType
import pe.platadiaria.data.SettingsRepository
import pe.platadiaria.data.SettingsState
import pe.platadiaria.domain.Calculator
import pe.platadiaria.domain.Categories
import pe.platadiaria.domain.Dashboard
import pe.platadiaria.domain.ExtraKind
import pe.platadiaria.domain.Extras
import pe.platadiaria.domain.GoalProgress
import pe.platadiaria.domain.Money
import pe.platadiaria.domain.ParsedMovement
import pe.platadiaria.domain.PlanItem
import pe.platadiaria.domain.Questionnaire
import pe.platadiaria.domain.SpendingPlan
import pe.platadiaria.notify.NotifScheduler
import pe.platadiaria.domain.Recurring
import java.time.LocalDate

class FinanzasViewModel(app: Application) : AndroidViewModel(app) {

    private val db = AppDatabase.get(app)
    private val settingsRepo = SettingsRepository(app)

    val settings: StateFlow<SettingsState> = settingsRepo.state

    /** Todas las billeteras (incluye archivadas; las pantallas filtran). */
    val accounts: StateFlow<List<Account>> =
        db.accountDao().observeAll().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    init {
        // Usuario nuevo: crea las billeteras por defecto (Efectivo, Yape, Plin, Banco).
        viewModelScope.launch {
            if (db.accountDao().count() == 0) db.accountDao().upsertAll(AccountIds.defaults)
        }
        // Avisos diarios: se programan una vez (si ya estaban, se mantienen).
        NotifScheduler.schedule(app, settingsRepo.state.value, replace = false)
    }

    fun accountName(id: String): String = accounts.value.firstOrNull { it.id == id }?.name ?: AccountIds.label(id)

    /** Primera billetera activa del tipo pedido (o la primera que haya). */
    fun defaultAccountId(kind: AccountKind = AccountKind.CASH): String {
        val active = accounts.value.filter { !it.archived }
        return active.firstOrNull { it.kind == kind }?.id ?: active.firstOrNull()?.id ?: AccountIds.EFECTIVO
    }

    val movements: StateFlow<List<Movement>> =
        db.movementDao().observeAll().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val debts: StateFlow<List<Debt>> =
        db.debtDao().observeAll().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val goalList: StateFlow<List<Goal>> =
        db.goalDao().observeAll().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val goals: StateFlow<List<GoalProgress>> =
        combine(goalList, movements) { g, m -> Calculator.goals(g, m) }
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val recurring: StateFlow<List<RecurringPayment>> =
        db.recurringDao().observeAll().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val dashboard: StateFlow<Dashboard> =
        combine(accounts, movements, settings, recurring) { a, m, s, r -> Calculator.dashboard(a, m, s, recurring = r) }
            .stateIn(
                viewModelScope,
                SharingStarted.Eagerly,
                Calculator.dashboard(emptyList(), emptyList(), SettingsState()),
            )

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
        if (r.plan.isNotEmpty()) {
            val keep = settings.value.plan.filter { old -> r.plan.none { it.category == old.category } }
            settingsRepo.setPlan(keep + r.plan)
        }
        val existingGoals = goalList.value
        r.goal?.let { g ->
            if (existingGoals.none { it.iconKey == g.iconKey }) createGoal(g.name, g.iconKey, g.targetCents, null)
        }
        if (r.emergency && existingGoals.none { it.iconKey == "emergencia" }) {
            val planMonthly = SpendingPlan.monthlyTotal(settings.value.plan) + Recurring.monthlyTotal(recurring.value)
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

    // ---------- Mi plan de gastos y notificaciones ----------

    /** Guarda el plan; si [asBudget], también lo usa como presupuesto mensual. */
    fun setPlan(items: List<PlanItem>, asBudget: Boolean) {
        settingsRepo.setPlan(items)
        if (asBudget) settingsRepo.setBudgets(settings.value.budgets + SpendingPlan.toBudgets(items))
    }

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

    fun addMovement(
        type: MovementType,
        cents: Long,
        category: String,
        description: String,
        accountId: String,
        timestamp: Long = System.currentTimeMillis(),
    ) {
        if (cents <= 0) return
        viewModelScope.launch {
            db.movementDao().insertAll(
                listOf(
                    Movement(
                        type = type,
                        amountCents = cents,
                        category = category,
                        description = description.trim().ifBlank { category },
                        accountId = accountId,
                        timestamp = timestamp,
                    ),
                ),
            )
        }
    }

    /** Mover plata entre tus billeteras (no es gasto ni ingreso). */
    fun addTransfer(cents: Long, from: String, to: String, note: String, timestamp: Long = System.currentTimeMillis()) {
        if (cents <= 0 || from == to) return
        viewModelScope.launch {
            db.movementDao().insertAll(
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
