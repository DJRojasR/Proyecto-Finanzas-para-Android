package pe.platadiaria.domain

import java.time.LocalDate
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min

/** Reglas del presupuesto por periodo. Funciones puras: sin Android ni base de datos. */
object Budget {
    /** Id de "categoría" de los gastos pagados Del total (no pertenece a ningún sobre). */
    const val TOTAL_CAT = "__total"

    /** Gastado en el periodo. Los gastos "Del total" no cuentan: salen del total, no del reparto. */
    fun spentIn(txs: List<Tx>, period: Period, catId: String? = null) =
        txs.filter { it.type == TxType.GASTO && !it.fromTotal && period.has(it) && (catId == null || it.cat == catId) }.sumOf { it.amount }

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
        envs.filter { it.id != forId && isLendable(it) && left(it, txs, period) > 0.0 }

    /** Un fijo sin pagar está reservado: su asignado no es sobrante y no puede prestarse. */
    fun isLendable(e: Envelope) = !(e.fixed && !e.paid)

    /** Mueve min(déficit, sobrante) de `from` a `to`. Devuelve la lista nueva y el monto movido. */
    fun cover(envs: List<Envelope>, txs: List<Tx>, period: Period, toId: String, fromId: String): Pair<List<Envelope>, Double> {
        val to = envs.first { it.id == toId }; val from = envs.first { it.id == fromId }
        if (!isLendable(from)) return envs to 0.0
        val amt = min(deficit(to, txs, period), left(from, txs, period))
        if (amt <= 0.0) return envs to 0.0
        return envs.map { when (it.id) { fromId -> it.copy(assigned = it.assigned - amt); toId -> it.copy(assigned = it.assigned + amt); else -> it } } to amt
    }

    // ---- Total de Inicio ("ahorro hormiga") ----

    /** Reparto sin lo cubierto desde el total: Σ (asignado − cov). */
    fun base(envs: List<Envelope>) = envs.sumOf { it.assigned - it.cov }
    /** Lo usado del total para cubrir categorías: Σ cov. */
    fun covered(envs: List<Envelope>) = envs.sumOf { it.cov }
    /** Lo que no se asignó del ingreso (nunca negativo). */
    fun leftover(income: Double, envs: List<Envelope>) = max(0.0, income - base(envs))
    /** Ingresos registrados que NO se repartieron: van directo al total. */
    fun extraIncome(txs: List<Tx>) = txs.filter { it.type == TxType.INGRESO && !it.distributed }.sumOf { it.amount }
    /** Gastos pagados "Del total" (`spentT`). */
    fun spentFromTotal(txs: List<Tx>) = txs.filter { it.type == TxType.GASTO && it.fromTotal }.sumOf { it.amount }
    /** Neto pasado del total a metas (`moved`): sube al pasar, baja al retirar. El monto inicial de una meta no cuenta. */
    fun moved(contributions: List<Contribution>) = contributions.sumOf { it.amount }

    /**
     * Total de dinero de Inicio = lo que no asignaste + ahorro previo + ingresos sin repartir + sobrantes de periodos
     * − neto enviado a metas − cubierto desde el total − gastos Del total. Por defecto solo crece.
     */
    fun total(s: AppSettings, envs: List<Envelope>, txs: List<Tx>, contributions: List<Contribution>) =
        leftover(s.income, envs) + (if (s.hasSav) s.savings else 0.0) + extraIncome(txs) + s.carry -
            moved(contributions) - covered(envs) - spentFromTotal(txs)

    /** Cubre `amount` de una categoría con el total: sube su asignado y su `cov`. Devuelve el monto realmente usado. */
    fun coverFromTotal(envs: List<Envelope>, toId: String, amount: Double, totalNow: Double, deficit: Double): Pair<List<Envelope>, Double> {
        val amt = min(amount, min(deficit, totalNow))
        if (amt <= 0.0) return envs to 0.0
        return envs.map { if (it.id == toId) it.copy(assigned = it.assigned + amt, cov = it.cov + amt) else it } to amt
    }

    // ---- Pagos fijos y avisos ----

    /** Fijos por confirmar: no pagados este periodo (las archivadas no cuentan). */
    fun pendingFixed(envs: List<Envelope>) = envs.filter { it.fixed && !it.paid && !it.archived }

    /** Confirma el pago de un fijo: queda pagado y su monto entra al historial (últimos 3). El gasto real se registra como movimiento. */
    fun payFixed(envs: List<Envelope>, id: String, amount: Double) =
        envs.map { if (it.id == id) it.copy(paid = true, hist = (it.hist + amount).takeLast(3)) else it }

    /** Si los últimos 3 pagos son iguales y distintos de lo asignado, propone ajustar el asignado a ese monto. */
    fun adjustSuggestion(e: Envelope): Double? {
        if (e.hist.size < 3) return null
        val v = e.hist.last()
        return if (e.hist.all { kotlin.math.abs(it - v) < 0.005 } && kotlin.math.abs(v - e.assigned) >= 0.005) v else null
    }

    /** Un fijo tiene dinero reservado si su asignado es > 0 (en Varía queda en 0 al empezar el periodo). */
    fun hasReserve(e: Envelope) = e.assigned > 0.0

    /** Cubre un fijo sin reserva desde el total: sube su asignado y su `cov` por `amount`. Devuelve null si el total no alcanza. */
    fun reserveFromTotal(envs: List<Envelope>, id: String, amount: Double, totalNow: Double): List<Envelope>? {
        if (amount <= 0.0 || amount > totalNow + 1e-9) return null
        return envs.map { if (it.id == id) it.copy(assigned = it.assigned + amount, cov = it.cov + amount) else it }
    }

    /**
     * Al repartir un ingreso nuevo en Varía: los fijos en 0 se precargan con su estimado (último pago), en orden,
     * mientras quepan en el ingreso. Los demás montos no se tocan.
     */
    fun preloadFixed(envs: List<Envelope>, income: Double): List<Envelope> {
        var base = base(envs)
        return envs.map { e ->
            if (e.fixed && !e.archived && e.assigned <= 0.0 && e.estimate > 0.0 && base + e.estimate <= income + 1e-9) { base += e.estimate; e.copy(assigned = e.estimate) } else e
        }
    }

    /** Aviso de Inicio cuando las categorías se pasaron en conjunto (sobrante de cierre negativo). */
    fun overspendWarning(closeLeft: Double, cur: String): String? =
        if (closeLeft < -0.005) "Te pasaste ${Money.fmt0(cur, -closeLeft)} en categorías: saldrá de tu total al cerrar" else null

    fun setAssigned(envs: List<Envelope>, id: String, amount: Double) = envs.map { if (it.id == id) it.copy(assigned = amount) else it }

    /** Tope al que puede subir una categoría usando solo dinero sin repartir: su asignado + lo no asignado del ingreso. */
    fun maxAssignable(envs: List<Envelope>, income: Double, id: String) =
        (envs.firstOrNull { it.id == id }?.assigned ?: 0.0) + leftover(income, envs)

    /** "Sí, ajustar": cambia el asignado en soles. Subirlo sale del dinero sin repartir; si no alcanza devuelve null. Bajarlo siempre se puede. */
    fun adjustFixed(envs: List<Envelope>, income: Double, id: String, amount: Double): List<Envelope>? =
        if (amount > maxAssignable(envs, income, id) + 1e-9) null else setAssigned(envs, id, amount)

    /** Aviso al 80%: categoría no fija con gastado/asignado ≥ 0.8. `over` > 0 si ya se pasó. */
    data class Alert(val env: Envelope, val ratio: Double, val over: Double)

    fun alerts(envs: List<Envelope>, spentOf: (Envelope) -> Double): List<Alert> =
        envs.filter { !it.fixed && !it.archived && it.assigned > 0.0 }.mapNotNull { e ->
            val spent = spentOf(e); val r = spent / e.assigned
            if (r >= 0.8) Alert(e, r, max(0.0, spent - e.assigned)) else null
        }

    fun daysText(d: Int) = when (d) { 0 -> "es el último día"; 1 -> "queda 1 día"; else -> "quedan $d días" }

    /** Texto del aviso: "Te pasaste por S/ 18" (solo si superó lo asignado) o "Usaste el 85% · quedan 3 días". */
    fun alertMessage(a: Alert, cur: String, daysLeft: Int?) =
        if (a.ratio > 1.0) "Te pasaste por ${Money.fmt0(cur, a.over)}"
        else "Usaste el ${Math.round(a.ratio * 100)}%" + (if (daysLeft != null) " · ${daysText(daysLeft)}" else "")

    /** Categorías que se ofrecen en Agregar y en el reparto (sin las archivadas). */
    fun active(envs: List<Envelope>) = envs.filter { !it.archived }

    /**
     * Quita una categoría del reparto. Sin gastos en el periodo se borra. Con gastos NO se borra aún: queda archivada y
     * sigue contando este periodo (si no, su asignado pasaría a "sin asignar" y el total subiría por dinero ya gastado).
     * Devuelve la lista nueva y si quedó archivada.
     */
    fun removeCategory(envs: List<Envelope>, id: String, txs: List<Tx>, period: Period): Pair<List<Envelope>, Boolean> {
        if (envs.none { it.id == id }) return envs to false
        return if (spentIn(txs, period, id) > 0.0) envs.map { if (it.id == id) it.copy(archived = true) else it } to true
        else envs.filter { it.id != id } to false
    }

    /** Si cambia el ingreso con el reparto en %, las categorías NO fijas se reescalan; los fijos se quedan en soles. */
    fun rescale(envs: List<Envelope>, oldIncome: Double, newIncome: Double): List<Envelope> =
        if (oldIncome <= 0.0 || newIncome <= 0.0 || oldIncome == newIncome) envs
        else envs.map { if (it.fixed) it else it.copy(assigned = Math.round(it.assigned * newIncome / oldIncome * 100) / 100.0) }

    /** Máximo que se puede pasar del total a una meta (el total disponible, nunca negativo). */
    fun maxToGoal(totalNow: Double) = max(0.0, totalNow)
    /** Máximo que se puede retirar de una meta (lo que tiene). */
    fun maxFromGoal(g: Goal) = max(0.0, g.amount)

    /**
     * Sobrante del cierre: Σ (asignado − gastado) de las categorías, sin contar los fijos que aún no se pagaron
     * (esos quedan reservados). Un faltante en una categoría resta.
     */
    fun closeLeft(envs: List<Envelope>, txs: List<Tx>, period: Period) =
        envs.filter { !(it.fixed && !it.paid) }.sumOf { left(it, txs, period) }

    /**
     * Empezar nuevo periodo, en este orden:
     *  1) `carry += (ingreso − base) − Σ cov`: lo cubierto con el total se gastó de verdad, así que NO vuelve al total.
     *  2) `assigned −= cov; cov = 0`, y los fijos vuelven a pendientes (`paid = false`).
     *  3) Las categorías archivadas se quitan (quien llama las pasa a "eliminadas" para que Movimientos conserve su nombre).
     * Con Varía el periodo arranca en cero: `income` y todos los montos quedan en 0 y se reparte cuando entra dinero.
     * El total no cambia (solo suma el ingreso nuevo, si lo hay). El gastado se reinicia solo: se calcula desde el inicio del periodo.
     * Los ingresos sin repartir ya están en el total (se suman de siempre, una sola vez) y las metas no se tocan.
     */
    fun newPeriod(s: AppSettings, envs: List<Envelope>): Pair<AppSettings, List<Envelope>> {
        val carry = s.carry + leftover(s.income, envs) - covered(envs)
        val kept = envs.filter { !it.archived }.map { it.copy(assigned = it.assigned - it.cov, cov = 0.0, paid = false) }
        return if (s.freq == Frequency.VARIA) s.copy(carry = carry, income = 0.0) to kept.map { it.copy(assigned = 0.0) }
        else s.copy(carry = carry) to kept
    }

    /** Categorías archivadas que desaparecen al empezar el nuevo periodo (quien llama las pasa a "eliminadas" para Movimientos). */
    fun archivedOf(envs: List<Envelope>) = envs.filter { it.archived }

    fun lastDays(txs: List<Tx>, today: LocalDate, days: Int) = txs.filter { val a = today.toEpochDay() - it.date.toEpochDay(); a in 0 until days }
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
