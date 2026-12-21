package pe.platadiaria.domain

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.TextStyle
import java.time.temporal.TemporalAdjusters
import java.util.Locale

/** Periodo de cobro actual: rango de fechas y textos (adaptado de PER en el diseño). */
data class Period(
    val key: String, val start: LocalDate, val end: LocalDate, val title: String,
    val adj: String, val short: String, val the: String, val next: String, val a: String,
    val close: String, val closeBtn: String, val unit: Pair<String, String>,
    /** Los movimientos con id ≤ este valor son de un periodo anterior (se usa al "Empezar nuevo periodo"). */
    val minTxId: Long = 0,
    /** Varía: el periodo empieza al "Empezar nuevo periodo" y no tiene fecha de fin. */
    val open: Boolean = false,
) {
    fun contains(d: LocalDate) = !d.isBefore(start) && !d.isAfter(end)
    /** El movimiento pertenece a este periodo: dentro de las fechas y posterior al último inicio de periodo. */
    fun has(t: Tx) = contains(t.date) && (minTxId <= 0L || t.id > minTxId)
    fun dayText(today: LocalDate) = if (open) "Día ${today.toEpochDay() - start.toEpochDay() + 1}"
        else "Día ${today.toEpochDay() - start.toEpochDay() + 1} de ${end.toEpochDay() - start.toEpochDay() + 1}"
    /** Días que faltan para que termine el periodo (0 = hoy es el último). */
    fun daysLeft(today: LocalDate) = maxOf(0L, end.toEpochDay() - today.toEpochDay()).toInt()
    fun unitFor(n: Int) = if (n == 1) unit.first else unit.second
}

object PeriodMath {
    private val es = Locale("es")
    private val months = listOf("enero","febrero","marzo","abril","mayo","junio","julio","agosto","septiembre","octubre","noviembre","diciembre")
    val monAbbr = listOf("ene","feb","mar","abr","may","jun","jul","ago","sep","oct","nov","dic")
    val wdAbbr = mapOf(DayOfWeek.MONDAY to "Lun", DayOfWeek.TUESDAY to "Mar", DayOfWeek.WEDNESDAY to "Mié",
        DayOfWeek.THURSDAY to "Jue", DayOfWeek.FRIDAY to "Vie", DayOfWeek.SATURDAY to "Sáb", DayOfWeek.SUNDAY to "Dom")
    val wdFull = mapOf(DayOfWeek.MONDAY to "Lunes", DayOfWeek.TUESDAY to "Martes", DayOfWeek.WEDNESDAY to "Miércoles",
        DayOfWeek.THURSDAY to "Jueves", DayOfWeek.FRIDAY to "Viernes", DayOfWeek.SATURDAY to "Sábado", DayOfWeek.SUNDAY to "Domingo")

    fun monthName(d: LocalDate) = months[d.monthValue - 1]
    fun cap(s: String) = s.replaceFirstChar { it.uppercase() }

    /** Cómo empezó el periodo actual (ver [AppSettings.periodStart]). */
    data class PeriodStart(val startDay: Long = 0, val cutoffTxId: Long = 0, val seq: Int = 0)

    fun of(s: AppSettings, today: LocalDate) = of(s.freq, today, PeriodStart(s.periodStart, s.periodCutoff, s.periodSeq))

    fun of(freq: Frequency, today: LocalDate, st: PeriodStart = PeriodStart()): Period {
        val base = calendar(freq, today)
        val seq = if (st.seq > 0) "#${st.seq}" else ""
        if (freq != Frequency.VARIA) return base.copy(key = base.key + seq, close = "Cierre del periodo", minTxId = st.cutoffTxId)
        val start = if (st.startDay > 0) LocalDate.ofEpochDay(st.startDay) else base.start
        return Period(
            "V#${st.seq}", start, maxOf(today, start), if (st.startDay > 0) "Desde el ${start.dayOfMonth} ${monAbbr[start.monthValue - 1]}" else base.title,
            "variable", "periodo", "el periodo", "el próximo periodo", "un periodo", "Cierre del periodo", "Cerrar el periodo", "periodo" to "periodos",
            minTxId = st.cutoffTxId, open = true,
        )
    }

    private fun calendar(freq: Frequency, today: LocalDate): Period = when (freq) {
        Frequency.MENSUAL, Frequency.VARIA -> {
            val s = today.withDayOfMonth(1); val e = today.with(TemporalAdjusters.lastDayOfMonth())
            Period("${if (freq == Frequency.VARIA) "V" else "M"}${s.year}-${s.monthValue}", s, e, cap(monthName(today)), if (freq == Frequency.VARIA) "variable" else "mensual", monthName(today), "el mes", "el próximo mes",
                "un mes", "Cierre de ${monthName(today)}", "Cerrar el mes", "mes" to "meses")
        }
        Frequency.QUINCENAL -> {
            val first = today.dayOfMonth <= 15
            val s = if (first) today.withDayOfMonth(1) else today.withDayOfMonth(16)
            val e = if (first) today.withDayOfMonth(15) else today.with(TemporalAdjusters.lastDayOfMonth())
            Period("Q${s.year}-${s.monthValue}-${if (first) 1 else 2}", s, e,
                "${if (first) "1ª" else "2ª"} quincena de ${monAbbr[today.monthValue - 1]}", "quincenal", "quincena", "la quincena",
                "la próxima quincena", "una quincena", "Cierre de quincena", "Cerrar la quincena", "quincena" to "quincenas")
        }
        Frequency.SEMANAL -> {
            val s = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)); val e = s.plusDays(6)
            Period("S${s.year}-${s.dayOfYear}", s, e, "Semana del ${s.dayOfMonth} ${monAbbr[s.monthValue - 1]}", "semanal", "semana",
                "la semana", "la próxima semana", "una semana", "Cierre de semana", "Cerrar la semana", "semana" to "semanas")
        }
    }

    /** Etiqueta corta de un periodo para la fila de racha. */
    fun shortLabel(freq: Frequency, p: Period): String = when (freq) {
        Frequency.MENSUAL -> monAbbr[p.start.monthValue - 1]
        Frequency.VARIA -> "${p.start.dayOfMonth} ${monAbbr[p.start.monthValue - 1]}"
        Frequency.QUINCENAL -> "${if (p.start.dayOfMonth == 1) "1ª" else "2ª"} ${monAbbr[p.start.monthValue - 1]}"
        Frequency.SEMANAL -> "${p.start.dayOfMonth} ${monAbbr[p.start.monthValue - 1]}"
    }

    fun previous(freq: Frequency, p: Period): Period = of(freq, p.start.minusDays(1))

    /** "Hoy", "Ayer" o "Lun 8 dic". */
    fun dayLabel(d: LocalDate, today: LocalDate): String = when (today.toEpochDay() - d.toEpochDay()) {
        0L -> "Hoy"; 1L -> "Ayer"; else -> "${wdAbbr[d.dayOfWeek]} ${d.dayOfMonth} ${monAbbr[d.monthValue - 1]}"
    }
}
