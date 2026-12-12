package pe.platadiaria.domain

import pe.platadiaria.data.Account
import pe.platadiaria.data.Goal
import pe.platadiaria.data.Movement
import pe.platadiaria.data.MovementType
import pe.platadiaria.data.RecurringPayment
import pe.platadiaria.data.SettingsState
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/** Un aviso listo para mostrar. [onceKey] != null = se manda una sola vez (se recuerda en ajustes). */
data class NotifMessage(
    val id: Int,
    val title: String,
    val text: String,
    /** "registrar" = botón "Registrar gasto" en la notificación. */
    val action: String? = null,
    val onceKey: String? = null,
)

/**
 * Arma los textos de las notificaciones según [SettingsState.notif]. Es lógica pura (sin Android)
 * para poder probarla: Notifier solo la llama y muestra el resultado.
 */
object NotifContent {
    const val SLOT_MORNING = "MORNING"
    const val SLOT_NIGHT = "NIGHT"
    const val SLOT_WEEKLY = "WEEKLY"

    const val ID_MORNING = 1
    const val ID_PAYMENTS = 2
    const val ID_EXTRA = 3
    const val ID_NIGHT = 4
    const val ID_PAYDAY = 5
    const val ID_BALANCES = 6
    const val ID_BUDGET = 7
    const val ID_WEEKLY = 8

    const val ACTION_REGISTER = "registrar"

    fun build(
        slot: String,
        settings: SettingsState,
        dash: Dashboard,
        accounts: List<Account>,
        movements: List<Movement>,
        recurring: List<RecurringPayment>,
        goals: List<Goal>,
        envLines: List<EnvelopeLine>,
        today: LocalDate = LocalDate.now(),
        zone: ZoneId = ZoneId.systemDefault(),
    ): List<NotifMessage> {
        if (settings.profile == null) return emptyList()
        val p = settings.notif
        val quiet = today.dayOfWeek.value in p.quietDays
        val name = settings.userName.trim().ifBlank { null }
        val out = mutableListOf<NotifMessage>()
        fun dateOf(m: Movement) = Instant.ofEpochMilli(m.timestamp).atZone(zone).toLocalDate()

        when (slot) {
            SLOT_MORNING -> {
                if (p.morning && !quiet) {
                    val parts = mutableListOf<String>()
                    if (settings.showDaily && p.morningLimit) {
                        parts += if (dash.fixedExceedsMoney) {
                            "Hoy mejor no gastes: tus pagos apartados se llevan tu plata."
                        } else {
                            "Hoy puedes gastar hasta ${Money.short(dash.todayLimitCents)}."
                        }
                    }
                    if (p.morningEnvelopes && envLines.isNotEmpty()) {
                        val left = envLines.sumOf { it.availableCents }
                        parts += if (left < 0) "Te pasaste ${Money.short(-left)} en tus sobres de este mes."
                        else "En tus sobres te quedan ${Money.short(left)} este mes."
                    }
                    if (settings.showDaily && p.morningForecast) {
                        val pr = Forecast.project(dash, movements, today, zone)
                        if (pr.enoughData && pr.projectedCents < 0) {
                            parts += "⚠️ A tu ritmo no llegas a tu próxima plata: te faltarían ${Money.short(-pr.projectedCents)}."
                        }
                    }
                    if (p.morningInsight) {
                        Insights.compute(movements, today, zone).firstOrNull { !it.good }?.let { parts += "${it.emoji} ${it.text}" }
                    }
                    out += NotifMessage(
                        ID_MORNING,
                        "Buenos días${name?.let { ", $it" } ?: ""} ☀️",
                        parts.joinToString("\n").ifBlank { "Registra tus gastos de hoy en Plata Diaria." },
                    )
                }

                // Pagos por vencer: avisan aunque sea un día de silencio (son importantes).
                val payLines = mutableListOf<String>()
                if (p.payments) {
                    Recurring.dueSoon(recurring, today, soonDays = p.paymentsDaysBefore).forEach { r ->
                        payLines += "${r.name} (${Money.short(r.amountCents)}) ${whenText(Recurring.nextDue(r, today), today)}"
                    }
                }
                if (p.cards) {
                    Calculator.cardsDue(accounts, dash.balances, today, soonDays = p.paymentsDaysBefore).forEach { (card, debt, due) ->
                        payLines += "${card.name} (${Money.short(debt)}) ${whenText(due, today)}"
                    }
                }
                if (payLines.isNotEmpty()) {
                    out += NotifMessage(ID_PAYMENTS, "Pagos por vencer 🧾", payLines.joinToString("\n"))
                }

                if (p.payday && !quiet) {
                    Calculator.pendingSalaryDay(settings, movements, today, zone)?.let { day ->
                        val save = Calculator.savingsForPeriod(Calculator.goals(goals, movements), today, dash.daysLeft)
                        val extra = if (save > 0) " y aparta ${Money.short(save)} para tus metas antes de gastar" else ""
                        out += NotifMessage(
                            ID_PAYDAY, "¡Hoy es día de pago! 💰",
                            "Registra tu sueldo$extra.",
                            onceKey = "payday-$day",
                        )
                    }
                }
                if (p.extras && !quiet) {
                    Extras.pending(settings, movements, today)?.let { kind ->
                        if (today.dayOfMonth == 1 || today.dayOfMonth == 10 || today.dayOfMonth == 15) {
                            out += NotifMessage(
                                ID_EXTRA,
                                "Este mes llega tu ${Extras.title(kind).lowercase()} 🎁",
                                "Regístrala en Plata Diaria y decide cómo repartirla.",
                            )
                        }
                    }
                }
                if (p.balances && !quiet && settings.balancesCheckedEpochDay > 0) {
                    val since = today.toEpochDay() - settings.balancesCheckedEpochDay
                    if (since >= 7 && since % 7 == 0L) {
                        out += NotifMessage(
                            ID_BALANCES, "¿Tus saldos siguen igual? 🔍",
                            "Hace $since días que no revisas tus saldos. Cuádralos en 30 segundos para que tu número del día sea real.",
                        )
                    }
                }
            }

            SLOT_NIGHT -> {
                if (quiet) return out
                val todays = movements.filter { dateOf(it) == today }
                val lastDay = movements.maxOfOrNull { dateOf(it) }
                val daysWithout = lastDay?.let { ChronoUnit.DAYS.between(it, today) } ?: 0L
                when {
                    todays.isEmpty() && p.inactivity && lastDay != null && daysWithout >= p.inactivityDays -> {
                        if (daysWithout % p.inactivityDays == 0L) {
                            out += NotifMessage(
                                ID_NIGHT, "Te extrañamos 👋",
                                "Hace $daysWithout días que no registras nada. ¿Cuánto tienes hoy? Con eso volvemos a calcular tu día, sin registrar todo lo de atrás.",
                                action = ACTION_REGISTER,
                            )
                        }
                    }
                    todays.isEmpty() && p.night ->
                        out += NotifMessage(
                            ID_NIGHT, "¿Registraste tus gastos de hoy? 💸",
                            "Toma 10 segundos y deja tu día al día.",
                            action = ACTION_REGISTER,
                        )
                    todays.isNotEmpty() && p.night && !p.nightSkipIfLogged -> {
                        val spent = todays.filter { it.type == MovementType.GASTO && it.recurringId == null }.sumOf { it.amountCents }
                        val text = buildString {
                            append("Hoy gastaste ${Money.short(spent)}.")
                            if (settings.showDaily) {
                                val left = dash.remainingTodayCents
                                append(if (left >= 0) " Te sobraron ${Money.short(left)}: pasan a mañana." else " Te pasaste ${Money.short(-left)}; mañana tu límite baja un poco.")
                            }
                        }
                        out += NotifMessage(ID_NIGHT, "Así te fue hoy 👏", text)
                    }
                }

                if (p.budget) {
                    val ym = Envelopes.yyyymm(today)
                    val hits = envLines.filter { it.allocatedCents > 0 }.mapNotNull { e ->
                        val budget = e.allocatedCents + e.adjustInCents - e.adjustOutCents
                        if (budget <= 0) return@mapNotNull null
                        val pct = (e.spentCents * 100 / budget).toInt()
                        val key = "sobre-$ym-${e.category}-${p.budgetThreshold}"
                        if (pct >= p.budgetThreshold && key !in settings.notifSent) Triple(e, pct, key) else null
                    }
                    if (hits.isNotEmpty()) {
                        out += NotifMessage(
                            ID_BUDGET, "Ojo con tus sobres 📦",
                            hits.joinToString("\n") { (e, pct, _) -> "${e.category}: usaste $pct% (${Money.short(e.spentCents)})." },
                            onceKey = hits.joinToString("|") { it.third },
                        )
                    }
                }
            }

            SLOT_WEEKLY -> {
                if (!p.weekly || quiet) return out
                val weekStart = today.minusDays(6)
                val prevStart = weekStart.minusDays(7)
                fun gastos(from: LocalDate, until: LocalDate) = movements.filter {
                    it.type == MovementType.GASTO && it.recurringId == null && dateOf(it).let { d -> !d.isBefore(from) && !d.isAfter(until) }
                }
                val now = gastos(weekStart, today)
                val before = gastos(prevStart, weekStart.minusDays(1))
                val total = now.sumOf { it.amountCents }
                val prevTotal = before.sumOf { it.amountCents }
                val daysLogged = movements.map { dateOf(it) }.filter { !it.isBefore(weekStart) && !it.isAfter(today) }.toSet().size
                val top = now.groupBy { it.category }.mapValues { (_, l) -> l.sumOf { it.amountCents } }.maxByOrNull { it.value }
                val lines = mutableListOf<String>()
                lines += when {
                    prevTotal == 0L -> "Esta semana gastaste ${Money.short(total)}."
                    total <= prevTotal -> "Esta semana gastaste ${Money.short(total)}: ${Money.short(prevTotal - total)} menos que la anterior 💪"
                    else -> "Esta semana gastaste ${Money.short(total)}: ${Money.short(total - prevTotal)} más que la anterior."
                }
                top?.let { lines += "Donde más se fue: ${it.key} (${Money.short(it.value)})." }
                lines += "Registraste $daysLogged de 7 días."
                out += NotifMessage(ID_WEEKLY, "Tu semana en 3 líneas 📊", lines.joinToString("\n"))
            }
        }
        return out
    }

    private fun whenText(due: LocalDate, today: LocalDate): String {
        val d = ChronoUnit.DAYS.between(today, due)
        return when {
            d < 0 -> "venció"
            d == 0L -> "vence hoy"
            d == 1L -> "vence mañana"
            else -> "vence en $d días"
        }
    }
}
