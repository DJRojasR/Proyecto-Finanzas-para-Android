package pe.platadiaria.domain

import pe.platadiaria.data.Account
import pe.platadiaria.data.AccountIds
import pe.platadiaria.data.Goal
import pe.platadiaria.data.Movement
import pe.platadiaria.data.MovementType
import pe.platadiaria.data.ScheduleType
import pe.platadiaria.data.SettingsState
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters

data class CategoryTotal(val category: String, val cents: Long)

/** Resumen de un periodo (semana o mes). */
data class PeriodSummary(
    val start: LocalDate,
    /** Exclusivo. */
    val end: LocalDate,
    val incomeCents: Long,
    val expenseCents: Long,
    /** Ahorro neto (aportes − retiros). */
    val savedCents: Long,
    val previousExpenseCents: Long,
    val expenseByCategory: List<CategoryTotal>,
    val incomeByCategory: List<CategoryTotal>,
    /** Gasto de cada día del periodo. */
    val dailyExpense: List<Long>,
    val messages: List<String>,
) {
    /** % de cambio del gasto vs el periodo anterior, o null si no hay con qué comparar. */
    val changeVsPrevious: Int?
        get() = if (previousExpenseCents <= 0) null
        else (((expenseCents - previousExpenseCents) * 100) / previousExpenseCents).toInt()
}

data class Dashboard(
    val balances: Map<String, Long>,
    val totalAvailableCents: Long,
    val fixedPendingCents: Long,
    val nextIncome: LocalDate?,
    /** true si la fecha exacta del próximo ingreso ya pasó: hay que actualizarla. */
    val nextIncomeOutdated: Boolean,
    val daysLeft: Int,
    /** Lo que podías gastar hoy al empezar el día. */
    val todayLimitCents: Long,
    val spentTodayCents: Long,
    /** Lo que te queda por gastar hoy (negativo = te pasaste). */
    val remainingTodayCents: Long,
    val fixedExceedsMoney: Boolean,
    /** Total guardado en todas las metas. */
    val savedInGoalsCents: Long,
    val week: PeriodSummary,
)

data class GoalProgress(
    val goal: Goal,
    val savedCents: Long,
) {
    val fraction: Float get() = if (goal.targetCents <= 0) 0f else (savedCents.toFloat() / goal.targetCents).coerceIn(0f, 1f)
    val percent: Int get() = (fraction * 100).toInt()
    val missingCents: Long get() = (goal.targetCents - savedCents).coerceAtLeast(0)
}

object Calculator {

    /** Cómo afecta cada movimiento al saldo de su billetera. */
    fun signed(m: Movement): Long = when (m.type) {
        MovementType.INGRESO, MovementType.RETIRO -> m.amountCents
        MovementType.GASTO, MovementType.AHORRO -> -m.amountCents
    }

    fun balances(accounts: List<Account>, movements: List<Movement>): Map<String, Long> {
        val map = LinkedHashMap<String, Long>()
        AccountIds.ALL.forEach { id -> map[id] = accounts.firstOrNull { it.id == id }?.initialCents ?: 0L }
        movements.forEach { m -> map[m.accountId] = (map[m.accountId] ?: 0L) + signed(m) }
        return map
    }

    /** Próxima fecha en que te llega plata, según tu calendario. null = no sabemos (se usa fin de mes). */
    fun nextIncome(type: ScheduleType, value: Long, today: LocalDate): LocalDate? = when (type) {
        ScheduleType.NONE -> null
        ScheduleType.WEEKLY -> {
            val dow = DayOfWeek.of(value.toInt().coerceIn(1, 7))
            today.with(TemporalAdjusters.next(dow))
        }
        ScheduleType.BIWEEKLY -> {
            val candidates = listOf(
                today.withDayOfMonth(15),
                today.with(TemporalAdjusters.lastDayOfMonth()),
                today.plusMonths(1).withDayOfMonth(15),
            )
            candidates.first { it.isAfter(today) }
        }
        ScheduleType.MONTHLY -> {
            val day = value.toInt().coerceIn(1, 31)
            val thisMonth = today.withDayOfMonth(minOf(day, today.lengthOfMonth()))
            if (thisMonth.isAfter(today)) thisMonth
            else {
                val next = today.plusMonths(1)
                next.withDayOfMonth(minOf(day, next.lengthOfMonth()))
            }
        }
        ScheduleType.DATE -> LocalDate.ofEpochDay(value)
    }

    fun goalSaved(goalId: Long, movements: List<Movement>): Long =
        movements.filter { it.goalId == goalId }.sumOf {
            when (it.type) {
                MovementType.AHORRO -> it.amountCents
                MovementType.RETIRO -> -it.amountCents
                else -> 0L
            }
        }

    fun goals(goals: List<Goal>, movements: List<Movement>): List<GoalProgress> =
        goals.map { GoalProgress(it, goalSaved(it.id, movements)) }

    /** Cuánto debes guardar por semana para llegar a la meta en su fecha límite. */
    fun weeklyNeeded(progress: GoalProgress, today: LocalDate): Long? {
        val deadline = progress.goal.deadlineEpochDay?.let { LocalDate.ofEpochDay(it) } ?: return null
        if (progress.missingCents == 0L) return 0L
        val days = ChronoUnit.DAYS.between(today, deadline)
        if (days <= 0) return null
        val weeks = ((days + 6) / 7).coerceAtLeast(1)
        return (progress.missingCents + weeks - 1) / weeks
    }

    /**
     * La promesa central: "¿cuánto puedo gastar hoy?"
     *
     *   límite de hoy = (dinero al empezar el día − gastos fijos pendientes) ÷ días hasta tu próxima plata
     *   te queda hoy  = límite de hoy − lo que ya gastaste hoy
     */
    fun dashboard(
        accounts: List<Account>,
        movements: List<Movement>,
        settings: SettingsState,
        today: LocalDate = LocalDate.now(),
        zone: ZoneId = ZoneId.systemDefault(),
    ): Dashboard {
        val bal = balances(accounts, movements)
        val total = bal.values.sum()

        val startOfToday = today.atStartOfDay(zone).toInstant().toEpochMilli()
        val spentToday = movements
            .filter { it.timestamp >= startOfToday && it.type == MovementType.GASTO }
            .sumOf { it.amountCents }
        val moneyAtStartOfDay = total + spentToday

        val next = nextIncome(settings.scheduleType, settings.scheduleValue, today)
        val outdated = next != null && !next.isAfter(today)
        val target = if (next != null && !outdated) next else today.with(TemporalAdjusters.lastDayOfMonth()).plusDays(1)
        val days = ChronoUnit.DAYS.between(today, target).toInt().coerceAtLeast(1)

        val spendable = moneyAtStartOfDay - settings.fixedPendingCents
        val limit = (spendable / days).coerceAtLeast(0)

        val savedInGoals = movements.sumOf {
            when (it.type) {
                MovementType.AHORRO -> it.amountCents
                MovementType.RETIRO -> -it.amountCents
                else -> 0L
            }
        }

        return Dashboard(
            balances = bal,
            totalAvailableCents = total,
            fixedPendingCents = settings.fixedPendingCents,
            nextIncome = next,
            nextIncomeOutdated = outdated,
            daysLeft = days,
            todayLimitCents = limit,
            spentTodayCents = spentToday,
            remainingTodayCents = limit - spentToday,
            fixedExceedsMoney = spendable < 0,
            savedInGoalsCents = savedInGoals,
            week = week(movements, today, zone),
        )
    }

    fun week(movements: List<Movement>, today: LocalDate, zone: ZoneId = ZoneId.systemDefault()): PeriodSummary {
        val monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        return period(movements, monday, monday.plusDays(7), monday.minusDays(7), today, zone, "la semana pasada")
    }

    fun month(movements: List<Movement>, anyDayOfMonth: LocalDate, today: LocalDate = LocalDate.now(), zone: ZoneId = ZoneId.systemDefault()): PeriodSummary {
        val first = anyDayOfMonth.withDayOfMonth(1)
        return period(movements, first, first.plusMonths(1), first.minusMonths(1), today, zone, "el mes pasado")
    }

    fun period(
        movements: List<Movement>,
        start: LocalDate,
        end: LocalDate,
        previousStart: LocalDate,
        today: LocalDate,
        zone: ZoneId,
        previousName: String,
    ): PeriodSummary {
        fun dateOf(m: Movement): LocalDate = Instant.ofEpochMilli(m.timestamp).atZone(zone).toLocalDate()

        val current = movements.filter { val d = dateOf(it); !d.isBefore(start) && d.isBefore(end) }
        val previous = movements.filter { val d = dateOf(it); !d.isBefore(previousStart) && d.isBefore(start) }

        val expenses = current.filter { it.type == MovementType.GASTO }
        val incomes = current.filter { it.type == MovementType.INGRESO }
        val expense = expenses.sumOf { it.amountCents }
        val income = incomes.sumOf { it.amountCents }
        val saved = current.sumOf {
            when (it.type) {
                MovementType.AHORRO -> it.amountCents
                MovementType.RETIRO -> -it.amountCents
                else -> 0L
            }
        }
        val prevExpense = previous.filter { it.type == MovementType.GASTO }.sumOf { it.amountCents }

        fun group(list: List<Movement>) = list.groupBy { it.category }
            .map { (cat, l) -> CategoryTotal(cat, l.sumOf { it.amountCents }) }
            .sortedByDescending { it.cents }

        val byCategory = group(expenses)
        val days = ChronoUnit.DAYS.between(start, end).toInt()
        val daily = (0 until days).map { i ->
            val day = start.plusDays(i.toLong())
            expenses.filter { dateOf(it) == day }.sumOf { it.amountCents }
        }

        val messages = buildList {
            if (expense == 0L && income == 0L) {
                add("Aún no hay movimientos aquí. Empieza con tu próximo pasaje o almuerzo.")
            }
            byCategory.firstOrNull()?.let {
                add("Donde más se te fue: ${it.category.lowercase()} (${Money.short(it.cents)}).")
            }
            if (prevExpense > 0) {
                val diff = expense - prevExpense
                val finished = !today.isBefore(end.minusDays(1))
                when {
                    diff > 0 -> add("Llevas ${Money.short(diff)} más que en $previousName.")
                    diff < 0 && finished -> add("Gastaste ${Money.short(-diff)} menos que en $previousName. ¡Bien!")
                }
            }
            byCategory.firstOrNull { it.category == "Delivery" }?.let {
                add("En delivery van ${Money.short(it.cents)}. ¿Te animas a un reto sin delivery?")
            }
            if (saved > 0) add("Guardaste ${Money.short(saved)} para tus metas. Sigue así.")
        }

        return PeriodSummary(start, end, income, expense, saved, prevExpense, byCategory, group(incomes), daily, messages)
    }
}
