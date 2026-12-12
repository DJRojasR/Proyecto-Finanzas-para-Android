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
) {
    fun contains(d: LocalDate) = !d.isBefore(start) && !d.isAfter(end)
    fun dayText(today: LocalDate) = "Día ${today.toEpochDay() - start.toEpochDay() + 1} de ${end.toEpochDay() - start.toEpochDay() + 1}"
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

    fun of(freq: Frequency, today: LocalDate): Period = when (freq) {
        Frequency.MENSUAL -> {
            val s = today.withDayOfMonth(1); val e = today.with(TemporalAdjusters.lastDayOfMonth())
            Period("M${s.year}-${s.monthValue}", s, e, cap(monthName(today)), "mensual", monthName(today), "el mes", "el próximo mes",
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
        Frequency.QUINCENAL -> "${if (p.start.dayOfMonth == 1) "1ª" else "2ª"} ${monAbbr[p.start.monthValue - 1]}"
        Frequency.SEMANAL -> "${p.start.dayOfMonth} ${monAbbr[p.start.monthValue - 1]}"
    }

    fun previous(freq: Frequency, p: Period): Period = of(freq, p.start.minusDays(1))

    /** "Hoy", "Ayer" o "Lun 8 dic". */
    fun dayLabel(d: LocalDate, today: LocalDate): String = when (today.toEpochDay() - d.toEpochDay()) {
        0L -> "Hoy"; 1L -> "Ayer"; else -> "${wdAbbr[d.dayOfWeek]} ${d.dayOfMonth} ${monAbbr[d.monthValue - 1]}"
    }
}
