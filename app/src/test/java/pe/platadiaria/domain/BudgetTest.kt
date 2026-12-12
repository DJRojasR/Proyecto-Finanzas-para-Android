package pe.platadiaria.domain

import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate

class BudgetTest {
    private val today = LocalDate.of(2026, 12, 11)
    private val period = PeriodMath.of(Frequency.MENSUAL, today)
    private val envs = listOf(Envelope("comida", "Comida", 100.0, 0, ""), Envelope("gym", "Gym", 100.0, 0, ""), Envelope("box", "Box", 100.0, 0, ""))
    private fun gasto(cat: String, a: Double, d: LocalDate = today) = Tx(0, TxType.GASTO, cat, a, "", d)

    @Test fun sinAsignarYAhorro() {
        val txs = listOf(gasto("comida", 118.0), gasto("gym", 100.0))
        assertEquals(400.0, Budget.unassigned(700.0, envs), 1e-9)
        assertEquals(482.0, Budget.savings(700.0, txs, period), 1e-9)
        assertEquals(-18.0, Budget.left(envs[0], txs, period), 1e-9)
    }

    @Test fun gastosFueraDelPeriodoNoCuentan() {
        val txs = listOf(gasto("comida", 50.0, LocalDate.of(2026, 11, 30)))
        assertEquals(0.0, Budget.spentIn(txs, period), 1e-9)
    }

    @Test fun cubrirMueveElMinimoEntreDeficitYSobrante() {
        val txs = listOf(gasto("comida", 118.0), gasto("gym", 90.0)) // comida -18, gym +10, box +100
        val (r1, m1) = Budget.cover(envs, txs, period, "comida", "gym")
        assertEquals(10.0, m1, 1e-9); assertEquals(110.0, r1.first { it.id == "comida" }.assigned, 1e-9); assertEquals(90.0, r1.first { it.id == "gym" }.assigned, 1e-9)
        val (r2, m2) = Budget.cover(envs, txs, period, "comida", "box")
        assertEquals(18.0, m2, 1e-9); assertEquals(82.0, r2.first { it.id == "box" }.assigned, 1e-9)
    }

    @Test fun repartoNoExcedeElAhorro() {
        val eq = Split.equal(listOf("a", "b", "c"), 100.0)
        assertEquals(100.0, eq.values.sum(), 1e-9)
        val s = Split.step(mapOf("a" to 90.0, "b" to 0.0), 100.0, "b", 50.0)
        assertEquals(10.0, s["b"]!!, 1e-9)
        assertEquals(0.0, Split.toAllocate(100.0, s), 1e-9)
    }

    @Test fun rachaSePierdeConAhorroCeroONegativo() {
        assertEquals(PeriodResult.LOST, Streak.resultFor(0.0)); assertEquals(PeriodResult.LOST, Streak.resultFor(-5.0)); assertEquals(PeriodResult.OK, Streak.resultFor(1.0))
        fun c(i: Long, r: PeriodResult) = PeriodClose("k$i", i, "", 0.0, r, "")
        assertEquals(2, Streak.count(listOf(c(1, PeriodResult.OK), c(2, PeriodResult.LOST), c(3, PeriodResult.OK), c(4, PeriodResult.OK))))
        assertEquals(0, Streak.count(listOf(c(1, PeriodResult.OK), c(2, PeriodResult.LOST))))
    }

    @Test fun peldanosDeLaEscalera() {
        val g = Goal("g", "g", 620.0, 1500.0, 0)
        assertEquals(4, Stairs.reached(g)); assertEquals(0.133, Stairs.partial(g), 0.01)
        assertEquals(10, Stairs.reached(g.copy(amount = 2000.0)))
    }

    @Test fun periodosQuincenalYSemanal() {
        val q = PeriodMath.of(Frequency.QUINCENAL, LocalDate.of(2026, 12, 20)); assertEquals(LocalDate.of(2026, 12, 16), q.start); assertEquals(LocalDate.of(2026, 12, 31), q.end)
        val s = PeriodMath.of(Frequency.SEMANAL, today); assertEquals(LocalDate.of(2026, 12, 7), s.start); assertTrue(s.contains(LocalDate.of(2026, 12, 13)))
    }

    @Test fun formatoDeDinero() { assertEquals("S/ 1,234.50", Money.fmt("S/", 1234.5)); assertEquals("S/ 700", Money.fmt0("S/", 700.0)) }
}
