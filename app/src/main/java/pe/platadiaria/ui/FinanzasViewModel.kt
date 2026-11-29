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
import pe.platadiaria.data.AppDatabase
import pe.platadiaria.data.Debt
import pe.platadiaria.data.Goal
import pe.platadiaria.data.Movement
import pe.platadiaria.data.MovementType
import pe.platadiaria.data.Profile
import pe.platadiaria.data.ScheduleType
import pe.platadiaria.data.SettingsRepository
import pe.platadiaria.data.SettingsState
import pe.platadiaria.domain.Calculator
import pe.platadiaria.domain.Categories
import pe.platadiaria.domain.Dashboard
import pe.platadiaria.domain.GoalProgress
import pe.platadiaria.domain.ParsedMovement

class FinanzasViewModel(app: Application) : AndroidViewModel(app) {

    private val db = AppDatabase.get(app)
    private val settingsRepo = SettingsRepository(app)

    val settings: StateFlow<SettingsState> = settingsRepo.state

    private val accounts: StateFlow<List<Account>> =
        db.accountDao().observeAll().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val movements: StateFlow<List<Movement>> =
        db.movementDao().observeAll().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val debts: StateFlow<List<Debt>> =
        db.debtDao().observeAll().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val goalList: StateFlow<List<Goal>> =
        db.goalDao().observeAll().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val goals: StateFlow<List<GoalProgress>> =
        combine(goalList, movements) { g, m -> Calculator.goals(g, m) }
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val dashboard: StateFlow<Dashboard> =
        combine(accounts, movements, settings) { a, m, s -> Calculator.dashboard(a, m, s) }
            .stateIn(
                viewModelScope,
                SharingStarted.Eagerly,
                Calculator.dashboard(emptyList(), emptyList(), SettingsState()),
            )

    // ---------- Perfil y calendario ----------

    fun setProfile(p: Profile) = settingsRepo.setProfile(p)
    fun setSchedule(type: ScheduleType, value: Long) = settingsRepo.setSchedule(type, value)
    fun setFixedPending(cents: Long) = settingsRepo.setFixedPending(cents)
    fun dismissFirstSteps() = settingsRepo.dismissFirstSteps()

    /** Ajusta los saldos para que el saldo ACTUAL de cada billetera sea el que indica el usuario. */
    fun setCurrentBalances(current: Map<String, Long>) {
        val movementSum = Calculator.balances(emptyList(), movements.value)
        viewModelScope.launch {
            db.accountDao().upsertAll(
                AccountIds.ALL.map { id -> Account(id, (current[id] ?: 0L) - (movementSum[id] ?: 0L)) },
            )
            settingsRepo.markBalancesSet()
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

    fun addMovement(type: MovementType, cents: Long, category: String, description: String, accountId: String) {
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
                        timestamp = System.currentTimeMillis(),
                    ),
                ),
            )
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
                            accountId = AccountIds.EFECTIVO,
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
