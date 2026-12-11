package pe.platadiaria.domain

import pe.platadiaria.data.Movement
import pe.platadiaria.data.MovementType
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** Cómo vas hoy, en una palabra: decide el color, el emoji y el mensaje de la tarjeta principal. */
enum class DayMood { GENIAL, BIEN, CUIDADO, LIMITE, PASASTE, SIN_PLATA }

data class DayStatus(val mood: DayMood, val chip: String, val message: String)

/** Veredicto del simulador "¿Puedo comprarlo?". */
enum class Verdict { SI, AJUSTA, NO }

data class Simulation(
    val priceCents: Long,
    val verdict: Verdict,
    /** Lo que te quedaría para hoy después de comprar (negativo = te comes plata de otros días). */
    val todayAfterCents: Long,
    /** Lo que podrías gastar cada día desde mañana si NO lo compras / si lo compras. null = mañana ya llega tu plata. */
    val nextDaysBeforeCents: Long?,
    val nextDaysAfterCents: Long?,
    /** Plata libre que te quedaría hasta tu próxima plata (negativo = te faltaría para tus pagos). */
    val leftUntilIncomeCents: Long,
    val title: String,
    val detail: String,
)

data class Projection(
    val endDate: LocalDate,
    val currentCents: Long,
    val reservedCents: Long,
    /** Lo que probablemente gastarás hasta [endDate], según tu ritmo de los últimos días. */
    val estimatedSpendCents: Long,
    val projectedCents: Long,
    val avgDailyCents: Long,
    /** false si todavía no hay días suficientes de registros para estimar tu ritmo. */
    val enoughData: Boolean,
    /** Si vas en negativo: el día en que te quedarías sin plata libre a este ritmo. */
    val runOutDate: LocalDate?,
)

object Forecast {

    /** Mensaje corto para la tarjeta "Hoy puedes gastar". */
    fun dayStatus(d: Dashboard): DayStatus {
        val limit = d.todayLimitCents
        val left = d.remainingTodayCents
        return when {
            d.fixedExceedsMoney || (limit <= 0 && d.spentTodayCents == 0L) ->
                DayStatus(DayMood.SIN_PLATA, "Ajustado ⚠️", "Tus pagos apartados se llevan toda tu plata. Hoy mejor no gastes.")
            left < 0 ->
                DayStatus(DayMood.PASASTE, "Te pasaste 😬", "Usaste ${Money.short(-left)} de otros días. Mañana tu límite baja un poco.")
            d.spentTodayCents == 0L ->
                DayStatus(DayMood.GENIAL, "Genial 😊", "Aún no gastas nada hoy. Lo que no uses pasa a mañana.")
            left == 0L ->
                DayStatus(DayMood.LIMITE, "Justo 🎯", "Llegaste exacto a tu límite de hoy.")
            left * 100 >= limit * 50 ->
                DayStatus(DayMood.BIEN, "Vas bien 🙂", "Estás dentro de tu límite. Sigue a este ritmo.")
            else ->
                DayStatus(DayMood.CUIDADO, "Cuidado 👀", "Te queda poco para hoy: ${Money.short(left)}.")
        }
    }

    /**
     * "¿Puedo comprarlo?": compara [priceCents] con lo que te queda hoy y con la plata libre
     * hasta tu próxima plata (ya sin los pagos apartados). Misma lógica que el límite diario:
     * lo que no gastas hoy se reparte en los días que faltan.
     */
    fun simulate(d: Dashboard, priceCents: Long): Simulation {
        val freeLeft = d.spendableCents - d.spentTodayCents
        val after = freeLeft - priceCents
        val todayAfter = d.remainingTodayCents - priceCents
        val daysAfterToday = d.daysLeft - 1
        val before = if (daysAfterToday > 0) (freeLeft.coerceAtLeast(0) / daysAfterToday) else null
        val nextAfter = if (daysAfterToday > 0) (after.coerceAtLeast(0) / daysAfterToday) else null
        val p = Money.short(priceCents)

        val (verdict, title, detail) = when {
            after < 0 -> Triple(
                Verdict.NO,
                "Mejor no por ahora",
                "Te faltarían ${Money.short(-after)} para cubrir tus pagos y tus días hasta tu próxima plata.",
            )
            todayAfter >= 0 -> Triple(
                Verdict.SI,
                "¡Sí, te alcanza!",
                "Entra en lo de hoy: después te quedarían ${Money.short(todayAfter)} para hoy.",
            )
            nextAfter == null -> Triple(
                Verdict.SI,
                "Sí, te alcanza",
                "Mañana ya llega tu plata y te sobrarían ${Money.short(after)}.",
            )
            before != null && before > 0 && nextAfter * 100 < before * 40 -> Triple(
                Verdict.AJUSTA,
                "Puedes, pero quedarías muy justo",
                "Desde mañana tendrías ${Money.short(nextAfter)} al día en vez de ${Money.short(before)}.",
            )
            else -> Triple(
                Verdict.AJUSTA,
                "Puedes, ajustando los próximos días",
                "Los $p se toman de otros días: desde mañana tendrías ${Money.short(nextAfter)} al día en vez de ${Money.short(before ?: 0)}.",
            )
        }
        return Simulation(priceCents, verdict, todayAfter, before, nextAfter, after, title, detail)
    }

    /**
     * Tu ritmo de gasto diario: promedio de los gastos del día a día (sin pagos fijos) de los
     * últimos [window] días, sin contar hoy. Devuelve el promedio y cuántos días de datos hubo.
     */
    fun averageDailySpend(
        movements: List<Movement>,
        today: LocalDate,
        zone: ZoneId = ZoneId.systemDefault(),
        window: Int = 28,
    ): Pair<Long, Int> {
        if (movements.isEmpty()) return 0L to 0
        fun dateOf(m: Movement) = Instant.ofEpochMilli(m.timestamp).atZone(zone).toLocalDate()
        val first = movements.minOf { dateOf(it) }
        val from = maxOf(first, today.minusDays(window.toLong()))
        val days = java.time.temporal.ChronoUnit.DAYS.between(from, today).toInt()
        if (days <= 0) return 0L to 0
        val spent = movements
            .filter { it.type == MovementType.GASTO && it.recurringId == null }
            .filter { val d = dateOf(it); !d.isBefore(from) && d.isBefore(today) }
            .sumOf { it.amountCents }
        return spent / days to days
    }

    /** Pronóstico: con cuánto llegarías a tu próxima plata (o a fin de mes) si sigues a tu ritmo. */
    fun project(
        d: Dashboard,
        movements: List<Movement>,
        today: LocalDate = LocalDate.now(),
        zone: ZoneId = ZoneId.systemDefault(),
    ): Projection {
        val end = d.targetDate ?: today.plusDays(d.daysLeft.toLong())
        val (avg, dataDays) = averageDailySpend(movements, today, zone)
        val enough = dataDays >= 3
        val restOfToday = (avg - d.spentTodayCents).coerceAtLeast(0)
        val estimated = if (enough) restOfToday + avg * (d.daysLeft - 1).coerceAtLeast(0) else 0L
        val free = d.totalAvailableCents - d.fixedPendingCents
        val projected = free - estimated
        val runOut = if (enough && projected < 0 && avg > 0) {
            val afterToday = free - restOfToday
            if (afterToday <= 0) today else today.plusDays(1 + afterToday / avg)
        } else null
        return Projection(end, d.totalAvailableCents, d.fixedPendingCents, estimated, projected, avg, enough, runOut)
    }
}

/** Un aviso "inteligente" sobre tus movimientos. [good] = buena noticia (verde) o alerta (ámbar). */
data class Insight(val emoji: String, val text: String, val good: Boolean)

object Insights {

    fun compute(
        movements: List<Movement>,
        today: LocalDate = LocalDate.now(),
        zone: ZoneId = ZoneId.systemDefault(),
    ): List<Insight> {
        fun dateOf(m: Movement) = Instant.ofEpochMilli(m.timestamp).atZone(zone).toLocalDate()
        fun inRange(m: Movement, from: LocalDate, until: LocalDate) = dateOf(m).let { !it.isBefore(from) && it.isBefore(until) }
        val tomorrow = today.plusDays(1)
        val gastos = movements.filter { it.type == MovementType.GASTO && it.recurringId == null }
        val out = mutableListOf<Insight>()

        // 1) Una categoría muy por encima de lo normal: últimos 7 días vs promedio semanal de las 4 anteriores.
        val weekStart = today.minusDays(6)
        val prevStart = weekStart.minusDays(28)
        val hasHistory = gastos.any { dateOf(it).isBefore(weekStart.minusDays(7)) }
        if (hasHistory) {
            val thisWeek = gastos.filter { inRange(it, weekStart, tomorrow) }.groupBy { it.category }
                .mapValues { (_, l) -> l.sumOf { it.amountCents } }
            val prevAvg = gastos.filter { inRange(it, prevStart, weekStart) }.groupBy { it.category }
                .mapValues { (_, l) -> l.sumOf { it.amountCents } / 4 }
            thisWeek.mapNotNull { (cat, cents) ->
                val usual = prevAvg[cat] ?: 0L
                if (usual > 0 && cents * 10 >= usual * 14 && cents - usual >= 2000) Triple(cat, cents, usual) else null
            }.maxByOrNull { it.second - it.third }?.let { (cat, cents, usual) ->
                out += Insight("📈", "Esta semana gastas más de lo normal en $cat: ${Money.short(cents)} (sueles gastar ${Money.short(usual)}).", false)
            }
        }

        // 2) Mes actual vs mismo tramo del mes pasado.
        val monthStart = today.withDayOfMonth(1)
        val prevMonthStart = monthStart.minusMonths(1)
        val prevSameDay = prevMonthStart.plusDays((today.dayOfMonth - 1).toLong()).let {
            if (it.monthValue != prevMonthStart.monthValue) monthStart else it.plusDays(1)
        }
        val hadPrevMonth = movements.any { dateOf(it).isBefore(monthStart) }
        if (hadPrevMonth && today.dayOfMonth >= 5) {
            val now = gastos.filter { inRange(it, monthStart, tomorrow) }.sumOf { it.amountCents }
            val before = gastos.filter { inRange(it, prevMonthStart, prevSameDay) }.sumOf { it.amountCents }
            if (before > 0) {
                when {
                    now * 100 <= before * 90 ->
                        out += Insight("💪", "Vas gastando ${Money.short(before - now)} menos que el mes pasado a estas alturas.", true)
                    now * 100 >= before * 125 && now - before >= 3000 ->
                        out += Insight("👀", "Vas gastando ${Money.short(now - before)} más que el mes pasado a estas alturas.", false)
                }
            }
        }

        // 3) Ahorro del mes vs el mes pasado completo.
        fun saved(from: LocalDate, until: LocalDate) = movements.filter { inRange(it, from, until) }.sumOf {
            when (it.type) {
                MovementType.AHORRO -> it.amountCents
                MovementType.RETIRO -> -it.amountCents
                else -> 0L
            }
        }
        val savedNow = saved(monthStart, tomorrow)
        val savedPrev = saved(prevMonthStart, monthStart)
        if (savedNow > 0 && savedNow > savedPrev) {
            out += Insight("🎉", "Este mes ya ahorraste ${Money.short(savedNow)}: más que todo el mes pasado.", true)
        }
        return out
    }
}
