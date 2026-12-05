package pe.platadiaria.domain

import pe.platadiaria.data.CategoryAllocation
import pe.platadiaria.data.EnvelopeAdjustment
import pe.platadiaria.data.Movement
import pe.platadiaria.data.MovementType
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

/** Un "sobre": lo asignado a una categoría en un mes, lo gastado y lo que entró/salió por reasignación. */
data class EnvelopeLine(
    val category: String,
    val allocatedCents: Long,
    val spentCents: Long,
    val adjustInCents: Long,
    val adjustOutCents: Long,
    val isFixed: Boolean,
) {
    val availableCents: Long get() = allocatedCents + adjustInCents - adjustOutCents - spentCents
    val over: Boolean get() = availableCents < 0
}

object Envelopes {

    fun yyyymm(d: LocalDate): Int = d.year * 100 + d.monthValue

    /**
     * Sobres de [yyyymm]: cruza el presupuesto de ese mes, el gasto real y las reasignaciones.
     * El total de [EnvelopeLine.availableCents] (ver [monthNet]) no depende de cómo se reasignó
     * internamente: una reasignación entre dos categorías reales se cancela en la suma total,
     * solo cambia si en conjunto se gastó más o menos de lo asignado.
     */
    fun lines(
        yyyymm: Int,
        allocations: List<CategoryAllocation>,
        movements: List<Movement>,
        adjustments: List<EnvelopeAdjustment>,
        zone: ZoneId = ZoneId.systemDefault(),
    ): List<EnvelopeLine> {
        val monthAllocations = allocations.filter { it.yyyymm == yyyymm }
        val start = YearMonth.of(yyyymm / 100, yyyymm % 100).atDay(1)
        val end = start.plusMonths(1)
        fun dateOf(m: Movement) = Instant.ofEpochMilli(m.timestamp).atZone(zone).toLocalDate()
        val spent = movements
            .filter { it.type == MovementType.GASTO }
            .filter { val d = dateOf(it); !d.isBefore(start) && d.isBefore(end) }
            .groupBy { it.category }
            .mapValues { (_, l) -> l.sumOf { it.amountCents } }
        val monthAdjustments = adjustments.filter { it.yyyymm == yyyymm }
        val adjustIn = monthAdjustments.groupBy { it.toCategory }.mapValues { (_, l) -> l.sumOf { it.amountCents } }
        val adjustOut = monthAdjustments.groupBy { it.fromCategory }.mapValues { (_, l) -> l.sumOf { it.amountCents } }
        val categories = (monthAllocations.map { it.category } + adjustIn.keys + adjustOut.keys + spent.keys).distinct()

        return categories.map { cat ->
            val alloc = monthAllocations.firstOrNull { it.category == cat }
            EnvelopeLine(
                category = cat,
                allocatedCents = alloc?.allocatedCents ?: 0L,
                spentCents = spent[cat] ?: 0L,
                adjustInCents = adjustIn[cat] ?: 0L,
                adjustOutCents = adjustOut[cat] ?: 0L,
                isFixed = alloc?.isFixed ?: false,
            )
        }.sortedWith(compareBy({ !it.over }, { it.category }))
    }

    /**
     * Neto del mes: positivo si en total sobró, negativo si en total faltó.
     * [Categories.SIN_ASIGNAR] se excluye a propósito: es solo el "de dónde salió" contable de un
     * ingreso ocasional recién asignado a un sobre, no una categoría real con déficit.
     */
    fun monthNet(lines: List<EnvelopeLine>): Long =
        lines.filter { it.category != Categories.SIN_ASIGNAR }.sumOf { it.availableCents }
}
