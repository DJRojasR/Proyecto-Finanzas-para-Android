package pe.platadiaria.domain

import java.time.LocalDate
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min

/** Reglas del presupuesto por periodo. Funciones puras: sin Android ni base de datos. */
object Budget {
    fun spentIn(txs: List<Tx>, period: Period, catId: String? = null) =
        txs.filter { it.type == TxType.GASTO && period.contains(it.date) && (catId == null || it.cat == catId) }.sumOf { it.amount }

    fun assigned(envs: List<Envelope>) = envs.sumOf { it.assigned }
    /** Sin asignar = ingreso − Σ asignado (puede ser negativo). */
    fun unassigned(income: Double, envs: List<Envelope>) = income - assigned(envs)
    /** Ahorro del periodo = ingreso − Σ gastado. */
    fun savings(income: Double, txs: List<Tx>, period: Period) = income - spentIn(txs, period)
    fun left(env: Envelope, txs: List<Tx>, period: Period) = env.assigned - spentIn(txs, period, env.id)
    /** Sobrante (o faltante) neto de todas las categorías. */
    fun categoriesLeft(envs: List<Envelope>, txs: List<Tx>, period: Period) = envs.sumOf { left(it, txs, period) }

    /** Lo que falta en una categoría pasada (0 si no se pasó). */
    fun deficit(env: Envelope, txs: List<Tx>, period: Period) = max(0.0, -left(env, txs, period))
    /** Categorías que pueden prestar sobrante para cubrir `forId`. */
    fun coverSources(envs: List<Envelope>, txs: List<Tx>, period: Period, forId: String) =
        envs.filter { it.id != forId && left(it, txs, period) > 0.0 }

    /** Mueve min(déficit, sobrante) de `from` a `to`. Devuelve la lista nueva y el monto movido. */
    fun cover(envs: List<Envelope>, txs: List<Tx>, period: Period, toId: String, fromId: String): Pair<List<Envelope>, Double> {
        val to = envs.first { it.id == toId }; val from = envs.first { it.id == fromId }
        val amt = min(deficit(to, txs, period), left(from, txs, period))
        if (amt <= 0.0) return envs to 0.0
        return envs.map { when (it.id) { fromId -> it.copy(assigned = it.assigned - amt); toId -> it.copy(assigned = it.assigned + amt); else -> it } } to amt
    }

    /** Total de dinero = saldo inicial + ingresos − gastos (de siempre). */
    fun total(opening: Double, txs: List<Tx>) =
        opening + txs.filter { it.type == TxType.INGRESO }.sumOf { it.amount } - txs.filter { it.type == TxType.GASTO }.sumOf { it.amount }

    fun lastDays(txs: List<Tx>, today: LocalDate, days: Int) = txs.filter { val a = today.toEpochDay() - it.date.toEpochDay(); a in 0 until days }
}

/** Reparto del ahorro entre metas al cerrar el periodo. */
object Split {
    /** Partes iguales en pasos de 10; el resto va a la primera. */
    fun equal(goalIds: List<String>, savings: Double): Map<String, Double> {
        val out = goalIds.associateWith { 0.0 }.toMutableMap()
        if (goalIds.isEmpty() || savings <= 0) return out
        val base = floor(savings / goalIds.size / 10) * 10
        goalIds.forEach { out[it] = base }
        out[goalIds[0]] = out.getValue(goalIds[0]) + (savings - base * goalIds.size)
        return out
    }

    fun toAllocate(savings: Double, split: Map<String, Double>) = max(0.0, savings) - split.values.sum()

    /** Sube o baja una meta en `delta` sin pasarse de lo que queda por repartir. */
    fun step(split: Map<String, Double>, savings: Double, goalId: String, delta: Double): Map<String, Double> {
        val cur = split[goalId] ?: 0.0
        var nv = cur + delta
        if (delta > 0) nv = min(nv, cur + toAllocate(savings, split))
        return split + (goalId to max(0.0, nv))
    }
}

/** Racha: se suma un periodo con ahorro > 0; si es ≤ 0 vuelve a cero. */
object Streak {
    fun count(closes: List<PeriodClose>): Int {
        var n = 0
        for (c in closes.sortedBy { it.startDay }.asReversed()) if (c.result == PeriodResult.OK) n++ else break
        return n
    }
    fun resultFor(savings: Double) = if (savings > 0.0) PeriodResult.OK else PeriodResult.LOST
}

/** Escalera: 10 peldaños, cada uno 1/10 de la meta. */
object Stairs {
    const val STEPS = 10
    fun stepValue(g: Goal) = g.target / STEPS
    fun fraction(g: Goal) = min(STEPS.toDouble(), g.amount / stepValue(g))
    fun reached(g: Goal) = min(STEPS, floor(g.amount / stepValue(g) + 1e-9).toInt())
    fun partial(g: Goal): Double { val r = reached(g); return if (r >= STEPS) 0.0 else fraction(g) - r }
}
