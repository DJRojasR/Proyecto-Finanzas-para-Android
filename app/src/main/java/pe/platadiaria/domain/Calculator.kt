package pe.platadiaria.domain

import pe.platadiaria.data.Account
import pe.platadiaria.data.AccountIds
import pe.platadiaria.data.AccountKind
import pe.platadiaria.data.Goal
import pe.platadiaria.data.Movement
import pe.platadiaria.data.RecurringPayment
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
    /** Total apartado: pagos fijos que vencen antes de tu próxima plata + otros pagos pendientes. */
    val fixedPendingCents: Long,
    /** Parte de lo apartado que viene de "Pagos fijos". */
    val recurringPendingCents: Long,
    /** Lo que debes en tarjetas de crédito (positivo). Ya está descontado de totalAvailableCents. */
    val creditDebtCents: Long,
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
    /** Plata para repartir al empezar el día (ya sin los pagos apartados). Puede ser negativa. */
    val spendableCents: Long = 0,
    /** Día hasta el que se reparte: tu próxima plata, o el 1 del mes siguiente si no hay fecha. */
    val targetDate: java.time.LocalDate? = null,
)

data class GoalProgress(
    val goal: Goal,
    val savedCents: Long,
) {
    val fraction: Float get() = if (goal.targetCents <= 0) 0f else (savedCents.toFloat() / goal.targetCents).coerceIn(0f, 1f)
    val percent: Int get() = (fraction * 100).toInt()
    val missingCents: Long get() = (goal.targetCents - savedCents).coerceAtLeast(0)
}

/** Presupuesto mensual de una categoría. */
data class BudgetLine(val category: String, val limitCents: Long, val spentCents: Long) {
    val fraction: Float get() = if (limitCents <= 0) 0f else spentCents.toFloat() / limitCents
    val percent: Int get() = (fraction * 100).toInt()
    val over: Boolean get() = spentCents > limitCents
    val leftCents: Long get() = limitCents - spentCents
}

object Calculator {

    /** Cómo afecta cada movimiento al saldo de su billetera. */
    /** Efecto en la billetera de origen (accountId). En una transferencia, el destino suma aparte. */
    fun signed(m: Movement): Long = when (m.type) {
        MovementType.INGRESO, MovementType.RETIRO -> m.amountCents
        MovementType.GASTO, MovementType.AHORRO, MovementType.TRANSFERENCIA -> -m.amountCents
    }

    fun balances(accounts: List<Account>, movements: List<Movement>): Map<String, Long> {
        val map = LinkedHashMap<String, Long>()
        accounts.forEach { a -> map[a.id] = a.initialCents }
        movements.forEach { m ->
            // AccountIds.VIRTUAL: movimientos automáticos (cierre de mes) que no salen de ninguna billetera real.
            if (m.accountId == AccountIds.VIRTUAL) return@forEach
            map[m.accountId] = (map[m.accountId] ?: 0L) + signed(m)
            val to = m.toAccountId
            if (m.type == MovementType.TRANSFERENCIA && to != null && to != AccountIds.VIRTUAL) {
                map[to] = (map[to] ?: 0L) + m.amountCents
            }
        }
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

    /** Último día de pago que ya llegó (hoy o antes), según tu calendario. null = no hay fecha fija. */
    fun lastIncome(type: ScheduleType, value: Long, today: LocalDate): LocalDate? = when (type) {
        ScheduleType.NONE -> null
        ScheduleType.WEEKLY -> today.with(TemporalAdjusters.previousOrSame(DayOfWeek.of(value.toInt().coerceIn(1, 7))))
        ScheduleType.BIWEEKLY -> listOf(
            today.withDayOfMonth(15),
            today.with(TemporalAdjusters.lastDayOfMonth()),
            today.minusMonths(1).with(TemporalAdjusters.lastDayOfMonth()),
        ).filter { !it.isAfter(today) }.maxOrNull()
        ScheduleType.MONTHLY -> {
            val day = value.toInt().coerceIn(1, 31)
            val thisMonth = today.withDayOfMonth(minOf(day, today.lengthOfMonth()))
            if (!thisMonth.isAfter(today)) thisMonth
            else {
                val prev = today.minusMonths(1)
                prev.withDayOfMonth(minOf(day, prev.lengthOfMonth()))
            }
        }
        ScheduleType.DATE -> LocalDate.ofEpochDay(value).takeIf { !it.isAfter(today) }
    }

    /**
     * Si corresponde, el día de pago para el que hay que proponer "¿registro tu sueldo?".
     * Se muestra hasta 5 días después del pago, si aún no registró un ingreso "Sueldo" desde ese día
     * y no dijo "ahora no" para ese mismo pago.
     */
    fun pendingSalaryDay(
        settings: SettingsState,
        movements: List<Movement>,
        today: LocalDate = LocalDate.now(),
        zone: ZoneId = ZoneId.systemDefault(),
    ): LocalDate? {
        if (settings.profile != pe.platadiaria.data.Profile.SUELDO || settings.salaryCents <= 0) return null
        val payday = lastIncome(settings.scheduleType, settings.scheduleValue, today) ?: return null
        if (ChronoUnit.DAYS.between(payday, today) > 5) return null
        if (settings.salaryDismissedEpochDay == payday.toEpochDay()) return null
        val since = payday.atStartOfDay(zone).toInstant().toEpochMilli()
        val already = movements.any { it.type == MovementType.INGRESO && it.category == "Sueldo" && it.timestamp >= since }
        return if (already) null else payday
    }

    /** Próximo día de pago de una tarjeta (hoy o después). */
    fun nextCardPayDay(payDay: Int, today: LocalDate): LocalDate {
        val d = payDay.coerceIn(1, 31)
        val thisMonth = today.withDayOfMonth(minOf(d, today.lengthOfMonth()))
        if (!thisMonth.isBefore(today)) return thisMonth
        val next = today.plusMonths(1)
        return next.withDayOfMonth(minOf(d, next.lengthOfMonth()))
    }

    /** Tarjetas con deuda cuyo pago vence en los próximos [soonDays] días: (tarjeta, deuda, fecha). */
    fun cardsDue(
        accounts: List<Account>,
        balances: Map<String, Long>,
        today: LocalDate,
        soonDays: Int = 5,
    ): List<Triple<Account, Long, LocalDate>> =
        accounts.filter { it.kind == AccountKind.CREDIT && !it.archived && it.payDay != null }
            .mapNotNull { a ->
                val debt = -(balances[a.id] ?: 0L)
                val due = nextCardPayDay(a.payDay ?: 1, today)
                if (debt > 0 && ChronoUnit.DAYS.between(today, due) <= soonDays) Triple(a, debt, due) else null
            }
            .sortedBy { it.third }

    /** Sueldo de un mes completo según el calendario (quincenal = 2 pagos, semanal ≈ 4). */
    fun monthlySalary(settings: SettingsState): Long = when (settings.scheduleType) {
        ScheduleType.BIWEEKLY -> settings.salaryCents * 2
        ScheduleType.WEEKLY -> settings.salaryCents * 4
        else -> settings.salaryCents
    }

    /**
     * Cuánto gastas al mes, aproximado: promedio de los 2 últimos meses completos con gastos;
     * si no hay historia, los pagos fijos × 1.5; si tampoco, el sueldo mensual.
     */
    fun monthlyExpenseEstimate(
        movements: List<Movement>,
        recurring: List<RecurringPayment>,
        settings: SettingsState,
        today: LocalDate = LocalDate.now(),
        zone: ZoneId = ZoneId.systemDefault(),
    ): Long {
        val months = (1..2).map { month(movements, today.minusMonths(it.toLong()), today, zone).expenseCents }.filter { it > 0 }
        if (months.isNotEmpty()) return months.sum() / months.size
        val fixed = Recurring.monthlyTotal(recurring)
        if (fixed > 0) return fixed * 3 / 2
        return monthlySalary(settings)
    }

    /** Meta recomendada para el fondo de emergencia: [months] meses de gastos, redondeado a S/ 100. */
    fun emergencyTarget(monthlyExpense: Long, months: Int = 3): Long {
        val raw = monthlyExpense * months
        return ((raw + 9_999) / 10_000) * 10_000
    }

    /** Estado del presupuesto de cada categoría con límite, en el mes de [monthSummary]. */
    fun budgetLines(budgets: Map<String, Long>, monthSummary: PeriodSummary): List<BudgetLine> {
        val spent = monthSummary.expenseByCategory.associate { it.category to it.cents }
        return budgets.filter { it.value > 0 }
            .map { (cat, limit) -> BudgetLine(cat, limit, spent[cat] ?: 0L) }
            .sortedByDescending { it.fraction }
    }

    /**
     * Mensaje de alerta si un gasto nuevo hace cruzar el 80 % o el 100 % del presupuesto de su categoría.
     * null = sin alerta.
     */
    fun budgetAlert(budgets: Map<String, Long>, category: String, spentBefore: Long, newCents: Long): String? {
        val limit = budgets[category] ?: return null
        if (limit <= 0) return null
        val after = spentBefore + newCents
        return when {
            after > limit && spentBefore <= limit ->
                "Te pasaste del presupuesto de ${category.lowercase()}: ${Money.short(after)} de ${Money.short(limit)}"
            after > limit -> "Sigues pasado en ${category.lowercase()}: ${Money.short(after)} de ${Money.short(limit)}"
            after * 100 >= limit * 80 && spentBefore * 100 < limit * 80 ->
                "Ojo: ya usaste ${(after * 100 / limit)}% de tu presupuesto de ${category.lowercase()}"
            else -> null
        }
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
        recurring: List<RecurringPayment> = emptyList(),
    ): Dashboard {
        val bal = balances(accounts, movements)
        // Total "neto": la deuda de tarjetas (saldo negativo) ya cuenta como plata comprometida.
        val total = bal.values.sum()
        val creditIds = accounts.filter { it.kind == AccountKind.CREDIT }.map { it.id }.toSet()
        val creditDebt = bal.filterKeys { it in creditIds }.values.sumOf { if (it < 0) -it else 0L }

        val startOfToday = today.atStartOfDay(zone).toInstant().toEpochMilli()
        val spentToday = movements
            .filter { it.timestamp >= startOfToday && it.type == MovementType.GASTO && it.recurringId == null }
            .sumOf { it.amountCents }
        val moneyAtStartOfDay = total + spentToday

        val next = nextIncome(settings.scheduleType, settings.scheduleValue, today)
        val outdated = next != null && !next.isAfter(today)
        val target = if (next != null && !outdated) next else today.with(TemporalAdjusters.lastDayOfMonth()).plusDays(1)
        val days = ChronoUnit.DAYS.between(today, target).toInt().coerceAtLeast(1)

        val recurringPending = Recurring.pendingBefore(recurring, target, today)
        val reserved = settings.fixedPendingCents + recurringPending
        val spendable = moneyAtStartOfDay - reserved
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
            fixedPendingCents = reserved,
            recurringPendingCents = recurringPending,
            creditDebtCents = creditDebt,
            nextIncome = next,
            nextIncomeOutdated = outdated,
            daysLeft = days,
            todayLimitCents = limit,
            spentTodayCents = spentToday,
            remainingTodayCents = limit - spentToday,
            fixedExceedsMoney = spendable < 0,
            savedInGoalsCents = savedInGoals,
            week = week(movements, today, zone),
            spendableCents = spendable,
            targetDate = target,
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
