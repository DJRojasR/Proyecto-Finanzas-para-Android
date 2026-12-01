package pe.platadiaria.domain

import pe.platadiaria.data.Movement
import pe.platadiaria.data.MovementType
import java.time.LocalDate
import java.time.ZoneId

/** Cada cuánto se gasta en algo. */
enum class PlanFreq { DIA, SEMANA, MES }

/**
 * Una línea del plan: "Comida, S/ 15 al día, 5 días por semana", "Servicios, S/ 120 al mes"…
 * [daysPerWeek] solo importa si la frecuencia es DIA (ej. pasajes solo de lunes a viernes = 5).
 */
data class PlanItem(
    val category: String,
    val amountCents: Long,
    val freq: PlanFreq,
    val daysPerWeek: Int = 7,
)

/** Lo planeado para hoy en una categoría frente a lo que ya gastaste hoy. */
data class TodayPlanLine(val category: String, val plannedCents: Long, val spentCents: Long)

/** Lógica del "Mi plan de gastos" (sin Android: se prueba en QuickParserTest). */
object SpendingPlan {

    private const val WEEKS_PER_MONTH = 52.0 / 12.0 // ≈ 4.33

    /** Cuánto suma una línea del plan en un mes. */
    fun monthly(item: PlanItem): Long = when (item.freq) {
        PlanFreq.DIA -> Math.round(item.amountCents * item.daysPerWeek.coerceIn(1, 7) * WEEKS_PER_MONTH)
        PlanFreq.SEMANA -> Math.round(item.amountCents * WEEKS_PER_MONTH)
        PlanFreq.MES -> item.amountCents
    }

    fun monthlyTotal(items: List<PlanItem>): Long = items.sumOf { monthly(it) }

    /** ¿La línea diaria aplica hoy? Con 5 días por semana: de lunes a viernes; con 6: lunes a sábado. */
    fun activeOn(item: PlanItem, date: LocalDate): Boolean =
        item.freq == PlanFreq.DIA && date.dayOfWeek.value <= item.daysPerWeek.coerceIn(1, 7)

    /** Plan de hoy por categoría (solo las líneas "al día" que aplican hoy) con lo gastado hoy. */
    fun today(
        items: List<PlanItem>,
        movements: List<Movement>,
        today: LocalDate = LocalDate.now(),
        zone: ZoneId = ZoneId.systemDefault(),
    ): List<TodayPlanLine> {
        val start = today.atStartOfDay(zone).toInstant().toEpochMilli()
        val end = today.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val spent = movements
            .filter { it.type == MovementType.GASTO && it.timestamp in start until end }
            .groupBy { it.category }
            .mapValues { (_, l) -> l.sumOf { it.amountCents } }
        return items.filter { activeOn(it, today) }
            .map { TodayPlanLine(it.category, it.amountCents, spent[it.category] ?: 0L) }
    }

    /**
     * Presupuesto mensual sugerido a partir del plan: el total del mes de cada categoría,
     * redondeado hacia arriba a S/ 10.
     */
    fun toBudgets(items: List<PlanItem>): Map<String, Long> =
        items.groupBy { it.category }
            .mapValues { (_, l) -> l.sumOf { monthly(it) } }
            .mapValues { (_, c) -> ((c + 999) / 1000) * 1000 }
            .filterValues { it > 0 }

    /** Para guardar en ajustes: una línea por ítem, separada por tabs. */
    fun encode(items: List<PlanItem>): String =
        items.joinToString("\n") { "${it.category}\t${it.amountCents}\t${it.freq.name}\t${it.daysPerWeek}" }

    fun decode(raw: String): List<PlanItem> = raw.split("\n").mapNotNull { line ->
        val p = line.split("\t")
        if (p.size < 4) return@mapNotNull null
        val amount = p[1].toLongOrNull() ?: return@mapNotNull null
        val freq = runCatching { PlanFreq.valueOf(p[2]) }.getOrNull() ?: return@mapNotNull null
        PlanItem(p[0], amount, freq, p[3].toIntOrNull() ?: 7)
    }.filter { it.amountCents > 0 }

    fun freqLabel(f: PlanFreq): String = when (f) {
        PlanFreq.DIA -> "al día"
        PlanFreq.SEMANA -> "a la semana"
        PlanFreq.MES -> "al mes"
    }

    /** Frecuencia más común para cada categoría (para precargar el formulario). */
    fun defaultFreq(category: String): PlanFreq = when (category) {
        "Comida", "Transporte" -> PlanFreq.DIA
        "Delivery", "Entretenimiento", "Personal" -> PlanFreq.SEMANA
        else -> PlanFreq.MES
    }

    fun defaultDays(category: String): Int = if (category == "Transporte") 5 else 7
}
