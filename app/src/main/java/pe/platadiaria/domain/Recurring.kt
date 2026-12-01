package pe.platadiaria.domain

import pe.platadiaria.data.RecurringPayment
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit

/** Estado de un pago fijo respecto a hoy. */
enum class DueStatus { PAGADO, VENCIDO, HOY, PRONTO, MAS_ADELANTE }

/** Lógica de los pagos fijos (sin Android: se prueba en QuickParserTest). */
object Recurring {

    fun yyyymm(m: YearMonth): Int = m.year * 100 + m.monthValue
    fun yyyymm(d: LocalDate): Int = yyyymm(YearMonth.from(d))

    private fun dueIn(m: YearMonth, day: Int): LocalDate = m.atDay(minOf(day.coerceIn(1, 31), m.lengthOfMonth()))

    /** Próximo vencimiento que todavía no se pagó (puede ser una fecha pasada = vencido). */
    fun nextDue(r: RecurringPayment, today: LocalDate): LocalDate {
        var m = YearMonth.from(today)
        while (yyyymm(m) <= r.lastPaidMonth) m = m.plusMonths(1)
        return dueIn(m, r.dayOfMonth)
    }

    /** ¿Ya está pagado el vencimiento de este mes? */
    fun paidThisMonth(r: RecurringPayment, today: LocalDate): Boolean = r.lastPaidMonth >= yyyymm(today)

    fun status(r: RecurringPayment, today: LocalDate, soonDays: Int = 3): DueStatus {
        if (paidThisMonth(r, today)) return DueStatus.PAGADO
        val due = nextDue(r, today)
        val days = ChronoUnit.DAYS.between(today, due)
        return when {
            days < 0 -> DueStatus.VENCIDO
            days == 0L -> DueStatus.HOY
            days <= soonDays -> DueStatus.PRONTO
            else -> DueStatus.MAS_ADELANTE
        }
    }

    /**
     * Cuánto hay que apartar para pagos fijos que vencen antes de [until] (exclusivo)
     * y que aún no se pagaron. Se usa en "Hoy puedes gastar".
     */
    fun pendingBefore(list: List<RecurringPayment>, until: LocalDate, today: LocalDate): Long =
        list.filter { it.active }.sumOf { r ->
            if (nextDue(r, today).isBefore(until)) r.amountCents else 0L
        }

    /** Pagos activos que vencen pronto (o ya vencieron) y no están pagados. */
    fun dueSoon(list: List<RecurringPayment>, today: LocalDate, soonDays: Int = 3): List<RecurringPayment> =
        list.filter { it.active }
            .filter { status(it, today, soonDays) in setOf(DueStatus.VENCIDO, DueStatus.HOY, DueStatus.PRONTO) }
            .sortedBy { nextDue(it, today) }

    /** Total al mes de todos los pagos fijos activos. */
    fun monthlyTotal(list: List<RecurringPayment>): Long = list.filter { it.active }.sumOf { it.amountCents }

    /** Cómo queda el pago fijo después de pagar su próximo vencimiento. */
    fun afterPayment(r: RecurringPayment, today: LocalDate): RecurringPayment {
        val paidMonth = yyyymm(nextDue(r, today))
        val left = r.remainingInstallments?.let { (it - 1).coerceAtLeast(0) }
        return r.copy(
            lastPaidMonth = paidMonth,
            remainingInstallments = left,
            active = left == null || left > 0,
        )
    }

    /** Al crear: si el día ya pasó este mes, se asume pagado este mes (o según lo que diga el usuario). */
    fun initialLastPaid(alreadyPaidThisMonth: Boolean, today: LocalDate): Int =
        if (alreadyPaidThisMonth) yyyymm(today) else yyyymm(YearMonth.from(today).minusMonths(1))
}
