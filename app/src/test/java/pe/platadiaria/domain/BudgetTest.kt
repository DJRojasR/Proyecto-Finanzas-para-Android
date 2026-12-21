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

    // ---- Total de Inicio (ahorro hormiga) ----
    private fun env(id: String, a: Double, cov: Double = 0.0, fixed: Boolean = false, paid: Boolean = false) = Envelope(id, id, a, 0, "", fixed = fixed, paid = paid, cov = cov)
    private fun dep(goal: String, a: Double) = Contribution(0, goal, a, today)
    private fun total(s: AppSettings, e: List<Envelope>, txs: List<Tx> = emptyList(), c: List<Contribution> = emptyList()) = Budget.total(s, e, txs, c)

    /** Reparto de 450: 150 + 150 + 150. */
    private val reparto450 = listOf(env("a", 150.0), env("b", 150.0), env("c", 150.0))

    @Test fun sinAhorro_totalEsLoQueNoSeAsigno() {
        val s = AppSettings(income = 700.0)
        assertEquals(250.0, total(s, reparto450), 1e-9)
    }

    @Test fun sinAhorro_cierreConSobranteSumaAlTotal() {
        // gastó 90 de 150 en "a" y todo en las demás → sobran 60 en las categorías
        val txs = listOf(gasto("a", 90.0), gasto("b", 150.0), gasto("c", 150.0))
        val left = Budget.closeLeft(reparto450, txs, period)
        assertEquals(60.0, left, 1e-9)
        val s = AppSettings(income = 700.0, carry = left)
        assertEquals(310.0, total(s, reparto450, txs), 1e-9)
    }

    @Test fun sinAhorro_pasarAMetaBajaElTotal() {
        val s = AppSettings(income = 700.0, carry = 60.0)
        assertEquals(210.0, total(s, reparto450, c = listOf(dep("fondo", 100.0))), 1e-9)
    }

    @Test fun conAhorro_totalIncluyeAhorroPrevio() {
        val s = AppSettings(income = 700.0, hasSav = true, savings = 1200.0)
        val e = listOf(env("a", 200.0), env("b", 200.0), env("c", 200.0)) // reparto 600
        assertEquals(1300.0, total(s, e), 1e-9)
        val c = listOf(dep("fondo", 500.0), dep("viaje", 300.0))
        assertEquals(500.0, total(s, e, c = c), 1e-9)
        // ingreso nuevo de 150 sin repartir
        val ing = Tx(1, TxType.INGRESO, "salario", 150.0, "", today)
        assertEquals(650.0, total(s, e, listOf(ing), c), 1e-9)
        // retirar 200 de una meta (retiro = aporte negativo)
        assertEquals(850.0, total(s, e, listOf(ing), c + dep("fondo", -200.0)), 1e-9)
        assertEquals(600.0, Budget.moved(c + dep("fondo", -200.0)), 1e-9)
    }

    @Test fun ahorroPrevioSoloCuentaSiHasSav() {
        assertEquals(250.0, total(AppSettings(income = 700.0, hasSav = false, savings = 999.0), reparto450), 1e-9)
    }

    @Test fun ingresoRepartidoNoSumaDirectoAlTotal() {
        val s = AppSettings(income = 700.0)
        val repartido = Tx(1, TxType.INGRESO, "salario", 150.0, "", today, distributed = true)
        assertEquals(250.0, total(s, reparto450, listOf(repartido)), 1e-9)
    }

    @Test fun gastoDelTotalBajaElTotalYNoCuentaEnCategorias() {
        val s = AppSettings(income = 700.0)
        val g = Tx(1, TxType.GASTO, Budget.TOTAL_CAT, 40.0, "", today, fromTotal = true)
        assertEquals(210.0, total(s, reparto450, listOf(g)), 1e-9)
        assertEquals(0.0, Budget.spentIn(listOf(g), period), 1e-9)
    }

    @Test fun cubrirConElTotal_bajaElTotalYSubeLaCategoria_yNuevoPeriodoRevierte() {
        val s = AppSettings(income = 700.0)
        val txs = listOf(gasto("a", 180.0)) // "a" se pasó por 30
        val e0 = reparto450
        val t0 = total(s, e0, txs)
        assertEquals(250.0, t0, 1e-9)
        assertEquals(30.0, Budget.deficit(e0[0], txs, period), 1e-9)

        val (e1, used) = Budget.coverFromTotal(e0, "a", 30.0, t0, Budget.deficit(e0[0], txs, period))
        assertEquals(30.0, used, 1e-9)
        assertEquals(180.0, e1[0].assigned, 1e-9); assertEquals(30.0, e1[0].cov, 1e-9)
        assertEquals(0.0, Budget.deficit(e1[0], txs, period), 1e-9)
        assertEquals(t0 - 30.0, total(s, e1, txs), 1e-9)

        // Nuevo periodo: carry += (700 − 450) − 30. Lo cubierto se gastó de verdad: NO vuelve al total.
        val (s2, e2) = Budget.newPeriod(s, e1)
        assertEquals(150.0, e2[0].assigned, 1e-9); assertEquals(0.0, e2[0].cov, 1e-9)
        assertEquals(220.0, s2.carry, 1e-9)
        assertEquals(470.0, total(s2, e2), 1e-9) // 220 guardados + 250 nuevos
        assertTrue(e2.none { it.paid })
    }

    @Test fun cubrirYCerrarConSobranteEnLaCategoria() {
        val s = AppSettings(income = 700.0)
        val txs = listOf(gasto("a", 170.0), gasto("b", 150.0), gasto("c", 150.0))
        val e1 = Budget.coverFromTotal(reparto450, "a", 30.0, 250.0, 30.0).first // "a": 180 asignado, cov 30
        assertEquals(10.0, Budget.left(e1[0], txs, period), 1e-9) // termina con 10 sin gastar
        val left = Budget.closeLeft(e1, txs, period)
        assertEquals(10.0, left, 1e-9)
        val cerrado = s.copy(carry = s.carry + left)
        assertEquals(230.0, total(cerrado, e1, txs), 1e-9) // 250 + 10 − 30
        val (s2, e2) = Budget.newPeriod(cerrado, e1)
        assertEquals(230.0, s2.carry, 1e-9)
        assertEquals(480.0, total(s2, e2), 1e-9) // 230 guardados + 250 nuevos
    }

    @Test fun cubrirConElTotalNoPasaDelTotalNiDelDeficit() {
        val (_, a) = Budget.coverFromTotal(reparto450, "a", 100.0, totalNow = 20.0, deficit = 50.0)
        assertEquals(20.0, a, 1e-9)
        val (_, b) = Budget.coverFromTotal(reparto450, "a", 100.0, totalNow = 500.0, deficit = 50.0)
        assertEquals(50.0, b, 1e-9)
        val (same, c) = Budget.coverFromTotal(reparto450, "a", 10.0, totalNow = 0.0, deficit = 50.0)
        assertEquals(0.0, c, 1e-9); assertEquals(reparto450, same)
    }

    @Test fun cierreNoCuentaFijosPendientes() {
        val e = listOf(env("a", 100.0), env("tel", 50.0, fixed = true, paid = false), env("gym", 100.0, fixed = true, paid = true))
        val txs = listOf(gasto("a", 40.0), gasto("gym", 90.0))
        assertEquals(60.0 + 10.0, Budget.closeLeft(e, txs, period), 1e-9)
    }

    @Test fun periodoVariaEsAbiertoYArrancaDondeSeEmpezo() {
        val p = PeriodMath.of(Frequency.VARIA, today) // sin periodo empezado aún: desde el 1 del mes, sin fin
        assertEquals(LocalDate.of(2026, 12, 1), p.start); assertEquals(today, p.end); assertTrue(p.open)
        assertEquals(Frequency.VARIA, Frequency.of("varia"))
    }

    @Test fun alCambiarElIngresoEnPorcentajeSoloSeReescalanLosNoFijos() {
        val e = listOf(env("a", 70.0), env("tel", 50.0, fixed = true), env("b", 140.0)) // ingreso 700 → 10%, fijo, 20%
        val r = Budget.rescale(e, 700.0, 1000.0)
        assertEquals(100.0, r[0].assigned, 1e-9); assertEquals(50.0, r[1].assigned, 1e-9); assertEquals(200.0, r[2].assigned, 1e-9)
        assertEquals(e, Budget.rescale(e, 0.0, 1000.0)) // sin ingreso previo no hay base para escalar
    }

    // ---- Borrar una categoría a mitad del periodo ----
    @Test fun categoriaSinGastosSeBorraNormal() {
        val s = AppSettings(income = 700.0)
        val txs = listOf(gasto("a", 40.0)) // "c" no tiene gastos este periodo
        val (e, archived) = Budget.removeCategory(reparto450, "c", txs, period)
        assertFalse(archived)
        assertEquals(listOf("a", "b"), e.map { it.id })
        assertEquals(400.0, total(s, e, txs), 1e-9) // sin gastos: su asignado (150) vuelve a "sin asignar", y nada se había gastado de él
    }

    @Test fun categoriaConGastosQuedaArchivadaYElTotalNoSube() {
        val s = AppSettings(income = 700.0)
        val txs = listOf(gasto("c", 40.0)) // asignado 150, gastado 40 → quedaban 110
        val antes = total(s, reparto450, txs)
        val (e, archived) = Budget.removeCategory(reparto450, "c", txs, period)
        assertTrue(archived)
        assertEquals(3, e.size); assertTrue(e.first { it.id == "c" }.archived)
        assertEquals(antes, total(s, e, txs), 1e-9) // sigue contando este periodo: el total no sube
        assertEquals(110.0, Budget.left(e.first { it.id == "c" }, txs, period), 1e-9)
        assertEquals(listOf("a", "b"), Budget.active(e).map { it.id }.filter { it != "c" })
        assertFalse(Budget.active(e).any { it.id == "c" })

        // Al empezar el nuevo periodo desaparece, y su asignado ya no cuenta como reparto.
        val (s2, e2) = Budget.newPeriod(s, e)
        assertEquals(listOf("a", "b"), e2.map { it.id })
        assertEquals(listOf("c"), Budget.archivedOf(e).map { it.id })
        assertEquals(250.0, s2.carry, 1e-9) // lo no asignado de este periodo se guarda
        assertEquals(250.0 + 400.0, total(s2, e2), 1e-9) // 250 guardados + (700 − 300) del nuevo reparto
    }

    @Test fun elGastoDeUnaCategoriaEliminadaNoDesapareceDeMovimientos() {
        val tx = Tx(1, TxType.GASTO, "c", 40.0, "", today)
        val retirada = listOf(Envelope("c", "Gym", 0.0, 0xFF5B8CFF, "gym"))
        val v = pe.platadiaria.ui.components.txVisual(tx, retirada)
        assertEquals("Gym", v.label)
    }

    @Test fun nuevaCategoriaNoReutilizaIdDeUnaEliminada() {
        val retired = listOf(Envelope("nueva2", "Vieja", 0.0, 0, ""))
        val taken = listOf(env("a", 100.0), env("b", 100.0))
        val e = pe.platadiaria.data.SeedData.newExpenseCategory("Suscripciones", null, taken, retired)!!
        assertNotEquals("nueva2", e.id); assertEquals(0.0, e.assigned, 1e-9)
        assertNull(pe.platadiaria.data.SeedData.newExpenseCategory("a", null, taken, retired))
    }

    @Test fun categoriaArchivadaNoSeSugiereComoNuevaYSeOfreceRestaurar() {
        val gym = Envelope("gym", "Gym", 100.0, 0, "gym", archived = true)
        val taken = listOf(env("comida", 100.0), gym)
        val sug = pe.platadiaria.data.SeedData.suggestedExpense(taken).map { it.first }
        assertFalse("gym" in sug); assertFalse("comida" in sug); assertTrue("box" in sug)
        // Escribir su nombre (en cualquier mayúscula) no la duplica: se ofrece restaurar la misma.
        assertNull(pe.platadiaria.data.SeedData.newExpenseCategory("gym", null, taken, emptyList()))
        assertEquals("gym", pe.platadiaria.data.SeedData.archivedMatch(" GYM ", null, taken)?.id)
        assertEquals("gym", pe.platadiaria.data.SeedData.archivedMatch("", "gym", taken)?.id)
        assertNull(pe.platadiaria.data.SeedData.archivedMatch("Comida", null, taken)) // activa, no archivada
    }

    // ---- Pagos fijos y avisos ----
    @Test fun pagarUnFijoGuardaLosUltimos3() {
        var e = listOf(env("tel", 50.0, fixed = true))
        assertEquals(1, Budget.pendingFixed(e).size)
        listOf(48.0, 50.0, 52.0, 52.0).forEach { e = Budget.payFixed(e, "tel", it) }
        assertEquals(listOf(50.0, 52.0, 52.0), e[0].hist); assertTrue(e[0].paid)
        assertTrue(Budget.pendingFixed(e).isEmpty())
    }

    @Test fun sugiereSubirElFijoSoloSiLos3UltimosPagosSonIguales() {
        val base = Envelope("tel", "Teléfono", 50.0, 0, "", fixed = true)
        assertEquals(52.0, Budget.adjustSuggestion(base.copy(hist = listOf(52.0, 52.0, 52.0)))!!, 1e-9)
        assertNull(Budget.adjustSuggestion(base.copy(hist = listOf(52.0, 52.0)))) // menos de 3
        assertNull(Budget.adjustSuggestion(base.copy(hist = listOf(50.0, 52.0, 52.0)))) // distintos
        assertNull(Budget.adjustSuggestion(base.copy(hist = listOf(50.0, 50.0, 50.0)))) // igual a lo asignado
        val ajustado = Budget.setAssigned(listOf(base), "tel", 52.0)
        assertEquals(52.0, ajustado[0].assigned, 1e-9)
    }

    @Test fun avisosAl80SoloNoFijasYConSuTexto() {
        val e = listOf(env("a", 100.0), env("b", 100.0), env("c", 100.0), env("fijo", 100.0, fixed = true), Envelope("old", "x", 100.0, 0, "", archived = true))
        val spent = mapOf("a" to 79.0, "b" to 80.0, "c" to 118.0, "fijo" to 100.0, "old" to 100.0)
        val al = Budget.alerts(e) { spent.getValue(it.id) }
        assertEquals(listOf("b", "c"), al.map { it.env.id }) // a no llega al 80%; el fijo y la archivada no avisan
        assertEquals(0.0, al[0].over, 1e-9); assertEquals(18.0, al[1].over, 1e-9)
        assertEquals(0.8, al[0].ratio, 1e-9)
    }

    @Test fun diasQueFaltan() {
        assertEquals(20, period.daysLeft(today)) // 11 → 31 de diciembre
        assertEquals(0, period.daysLeft(LocalDate.of(2026, 12, 31)))
    }

    // ---- Revisión del paso 4 ----
    @Test fun pagarUnFijoNoCambiaElTotalAunqueElMontoDifiera() {
        val s = AppSettings(income = 700.0)
        val fijos = listOf(env("tel", 50.0, fixed = true), env("a", 200.0), env("b", 200.0)) // reparto 450
        val antes = total(s, fijos)
        // paga 52 (más que lo asignado): solo gasta de su categoría
        val pagado = Tx(1, TxType.GASTO, "tel", 52.0, "Teléfono (fijo)", today)
        val e1 = Budget.payFixed(fijos, "tel", 52.0)
        assertEquals(antes, total(s, e1, listOf(pagado)), 1e-9)
        assertEquals(50.0, e1[0].assigned, 1e-9) // lo asignado no cambia solo
        assertEquals(-2.0, Budget.left(e1[0], listOf(pagado), period), 1e-9) // la diferencia queda en su categoría
        // paga 47 (menos): el sobrante queda en su categoría, el total tampoco se mueve
        val menos = Tx(2, TxType.GASTO, "tel", 47.0, "Teléfono (fijo)", today)
        assertEquals(antes, total(s, Budget.payFixed(fijos, "tel", 47.0), listOf(menos)), 1e-9)
        assertEquals(3.0, Budget.left(fijos[0], listOf(menos), period), 1e-9)
    }

    @Test fun ajustarUnFijoSaleDelDineroSinRepartir() {
        val fijos = listOf(env("tel", 50.0, fixed = true), env("a", 600.0)) // reparto 650 de 700 → sin repartir 50
        assertEquals(100.0, Budget.maxAssignable(fijos, 700.0, "tel"), 1e-9)
        val ok = Budget.adjustFixed(fijos, 700.0, "tel", 100.0)!!
        assertEquals(100.0, ok[0].assigned, 1e-9)
        assertEquals(700.0 - 700.0, Budget.leftover(700.0, ok), 1e-9) // se gastó todo lo sin repartir
        assertNull(Budget.adjustFixed(fijos, 700.0, "tel", 101.0)) // no alcanza: se rechaza
        assertEquals(30.0, Budget.adjustFixed(fijos, 700.0, "tel", 30.0)!![0].assigned, 1e-9) // bajar siempre se puede
        // el ajuste baja el total exactamente lo subido (el dinero pasó de "sin repartir" a la categoría)
        val s = AppSettings(income = 700.0)
        assertEquals(total(s, fijos) - 50.0, total(s, ok), 1e-9)
    }

    @Test fun ajusteDeFijoEnModoPorcentajeSigueEnSoles() {
        val fijos = listOf(env("tel", 50.0, fixed = true), env("a", 140.0))
        val ajustado = Budget.adjustFixed(fijos, 700.0, "tel", 52.0)!!
        val reescalado = Budget.rescale(ajustado, 700.0, 1000.0)
        assertEquals(52.0, reescalado[0].assigned, 1e-9) // el fijo no se reescala
        assertEquals(200.0, reescalado[1].assigned, 1e-9)
    }

    @Test fun retirarDeUnaMetaSubeElTotalExactamenteEseMonto() {
        val s = AppSettings(income = 700.0)
        val meta = Goal("fondo", "Fondo", 300.0, 3000.0, 0)
        val aportes = listOf(dep("fondo", 300.0))
        val antes = total(s, reparto450, c = aportes)
        assertEquals(300.0, Budget.maxFromGoal(meta), 1e-9) // el máximo es lo que hay en la meta
        val despues = total(s, reparto450, c = aportes + dep("fondo", -120.0))
        assertEquals(antes + 120.0, despues, 1e-9)
        // retirar todo deja el total como antes de pasar
        assertEquals(total(s, reparto450), total(s, reparto450, c = aportes + dep("fondo", -300.0)), 1e-9)
        assertEquals(0.0, Budget.maxFromGoal(meta.copy(amount = -5.0)), 1e-9)
    }

    @Test fun pasarAMetaNoPasaDelTotal() {
        assertEquals(250.0, Budget.maxToGoal(250.0), 1e-9)
        assertEquals(0.0, Budget.maxToGoal(-40.0), 1e-9)
    }

    @Test fun sugerenciaTras3PagosIgualesDeUnFijo() {
        var e = listOf(Envelope("tel", "Teléfono", 50.0, 0, "", fixed = true))
        repeat(2) { e = Budget.payFixed(e, "tel", 52.0).map { it.copy(paid = false) } } // nuevo periodo entre pagos
        assertNull(Budget.adjustSuggestion(e[0])) // con 2 pagos aún no
        e = Budget.payFixed(e, "tel", 52.0)
        assertEquals(52.0, Budget.adjustSuggestion(e[0])!!, 1e-9)
        assertNull(Budget.adjustSuggestion(Budget.setAssigned(e, "tel", 52.0)[0])) // ya ajustado: no insiste
    }

    @Test fun textosDeLosAvisos() {
        val e = env("a", 100.0)
        assertEquals("Usaste el 85% · quedan 3 días", Budget.alertMessage(Budget.Alert(e, .85, 0.0), "S/", 3))
        assertEquals("Usaste el 80% · queda 1 día", Budget.alertMessage(Budget.Alert(e, .8, 0.0), "S/", 1))
        assertEquals("Usaste el 100% · es el último día", Budget.alertMessage(Budget.Alert(e, 1.0, 0.0), "S/", 0)) // justo 100% no es "te pasaste"
        assertEquals("Te pasaste por S/ 18", Budget.alertMessage(Budget.Alert(e, 1.18, 18.0), "S/", 5))
    }

    @Test fun avisoAparecePorUnCentavoSobreElUmbral() {
        val e = listOf(env("a", 100.0))
        assertTrue(Budget.alerts(e) { 79.99 }.isEmpty())
        assertEquals(1, Budget.alerts(e) { 80.0 }.size)
        assertEquals(18.0, Budget.alerts(e) { 118.0 }[0].over, 1e-9)
        assertTrue(Budget.alerts(listOf(env("a", 0.0))) { 10.0 }.isEmpty()) // sin asignado no hay %
    }

    // ---- Paso 6: cierre y nuevo periodo ----
    private val variaS = AppSettings(income = 700.0, freq = Frequency.VARIA)
    private fun fijo(id: String, a: Double, paid: Boolean = false) = env(id, a, fixed = true, paid = paid)

    @Test fun totalNoCambiaAlEmpezarPeriodoEnVaria() {
        val txs = listOf(gasto("a", 120.0), gasto("b", 150.0), gasto("c", 150.0))
        val e = listOf(env("a", 150.0), env("b", 150.0), env("c", 150.0))
        val left = Budget.closeLeft(e, txs, period)
        assertEquals(30.0, left, 1e-9)
        val cerrado = variaS.copy(carry = left)
        val antes = total(cerrado, e, txs)
        assertEquals(280.0, antes, 1e-9) // 250 sin asignar + 30 sobrante
        val (s2, e2) = Budget.newPeriod(cerrado, e)
        assertEquals(antes, total(s2, e2, txs), 1e-9) // el total queda igual
        assertEquals(0.0, s2.income, 1e-9); assertTrue(e2.all { it.assigned == 0.0 })
    }

    @Test fun totalNoCambiaConCoberturaEnVaria() {
        val e0 = reparto450
        val txs = listOf(gasto("a", 180.0), gasto("b", 150.0), gasto("c", 150.0))
        val (e1, _) = Budget.coverFromTotal(e0, "a", 30.0, 250.0, 30.0)
        val antes = total(variaS, e1, txs)
        assertEquals(220.0, antes, 1e-9)
        val (s2, e2) = Budget.newPeriod(variaS, e1)
        assertEquals(antes, total(s2, e2, txs), 1e-9) // 220 → 220: lo cubierto no vuelve al total
    }

    @Test fun conIngresoNuevoSoloSumaElIngresoDelPeriodo() {
        // Mensual: 30 cubiertos → 470 (220 guardados + 250 nuevos); con 10 sin gastar → 480.
        val s = AppSettings(income = 700.0)
        val (e1, _) = Budget.coverFromTotal(reparto450, "a", 30.0, 250.0, 30.0)
        val antes = total(s, e1)
        val (s2, e2) = Budget.newPeriod(s, e1)
        assertEquals(470.0, total(s2, e2), 1e-9); assertEquals(antes + 250.0, total(s2, e2), 1e-9)
        val txs = listOf(gasto("a", 170.0), gasto("b", 150.0), gasto("c", 150.0))
        val cerrado = s.copy(carry = Budget.closeLeft(e1, txs, period)) // sobran 10
        val (s3, e3) = Budget.newPeriod(cerrado, e1)
        assertEquals(480.0, total(s3, e3), 1e-9)
    }

    @Test fun elSobranteVaAlTotalYNoALasMetas() {
        val txs = listOf(gasto("a", 90.0), gasto("b", 150.0), gasto("c", 150.0))
        val left = Budget.closeLeft(reparto450, txs, period)
        val metas = listOf(dep("fondo", 100.0))
        val antes = total(AppSettings(income = 700.0), reparto450, txs, metas)
        val despues = total(AppSettings(income = 700.0, carry = left), reparto450, txs, metas)
        assertEquals(60.0, despues - antes, 1e-9) // todo el sobrante entra al total
        assertEquals(100.0, Budget.moved(metas), 1e-9) // las metas no cambian en el cierre
    }

    @Test fun archivadaSuSobranteVaAlTotalYSaleDelRepartoSinPerderSuNombre() {
        val gym = Envelope("gym", "Gym", 100.0, 0xFF5B8CFF, "gym", archived = true)
        val e = listOf(env("a", 150.0), gym)
        val txs = listOf(gasto("gym", 40.0), gasto("a", 150.0))
        val left = Budget.closeLeft(e, txs, period)
        assertEquals(60.0, left, 1e-9) // 60 sin gastar de la archivada
        val cerrado = variaS.copy(carry = left)
        val antes = total(cerrado, e, txs)
        val (s2, e2) = Budget.newPeriod(cerrado, e)
        assertEquals(listOf("a"), e2.map { it.id }) // sale del reparto
        assertEquals(antes, total(s2, e2, txs), 1e-9)
        // sus gastos viejos siguen mostrando su nombre (se guarda en side_cats)
        val retirada = Budget.archivedOf(e)
        assertEquals("Gym", pe.platadiaria.ui.components.txVisual(txs[0], retirada).label)
    }

    @Test fun ingresosSinRepartirSeCuentanUnaSolaVezAlCambiarDePeriodo() {
        val ing = Tx(1, TxType.INGRESO, "salario", 150.0, "", today)          // sin repartir
        val rep = Tx(2, TxType.INGRESO, "salario", 80.0, "", today, distributed = true) // repartido: no va directo al total
        val e = listOf(env("a", 100.0))
        val s = AppSettings(income = 100.0, freq = Frequency.VARIA)
        val antes = total(s, e, listOf(ing, rep))
        assertEquals(150.0, antes, 1e-9)
        val (s2, e2) = Budget.newPeriod(s, e)
        assertEquals(antes, total(s2, e2, listOf(ing, rep)), 1e-9)
        val (s3, e3) = Budget.newPeriod(s2, e2) // otro periodo más: sigue siendo 150, no se duplica
        assertEquals(antes, total(s3, e3, listOf(ing, rep)), 1e-9)
    }

    @Test fun variaEmpiezaEnCeroYLosFijosVuelvenAPorPagar() {
        val e = listOf(fijo("tel", 50.0, paid = true).copy(hist = listOf(50.0, 50.0, 52.0), payDay = 10), env("a", 200.0))
        val (s2, e2) = Budget.newPeriod(variaS, e)
        assertEquals(0.0, s2.income, 1e-9)
        assertTrue(e2.all { it.assigned == 0.0 && it.cov == 0.0 })
        val tel = e2.first { it.id == "tel" }
        assertTrue(tel.fixed); assertFalse(tel.paid); assertEquals(10, tel.payDay)
        assertEquals(52.0, tel.estimate, 1e-9) // el estimado sale del último pago
    }

    @Test fun fueraDeVariaElIngresoYLosMontosSeConservan() {
        val (s2, e2) = Budget.newPeriod(AppSettings(income = 700.0), listOf(fijo("tel", 50.0, paid = true), env("a", 200.0)))
        assertEquals(700.0, s2.income, 1e-9); assertEquals(listOf(50.0, 200.0), e2.map { it.assigned })
        assertFalse(e2.first { it.id == "tel" }.paid)
    }

    @Test fun losFijosPendientesNoCuentanComoSobranteDelCierre() {
        val e = listOf(env("a", 100.0), fijo("tel", 50.0))
        assertEquals(100.0, Budget.closeLeft(e, emptyList(), period), 1e-9)
    }

    @Test fun elPeriodoNuevoNoCuentaMovimientosAnterioresAunqueSeanDelMismoDia() {
        val viejo = Tx(5, TxType.GASTO, "a", 40.0, "", today)
        val nuevo = Tx(9, TxType.GASTO, "a", 10.0, "", today)
        val p = PeriodMath.of(Frequency.VARIA, today, PeriodMath.PeriodStart(today.toEpochDay(), cutoffTxId = 5, seq = 1))
        assertEquals(10.0, Budget.spentIn(listOf(viejo, nuevo), p, "a"), 1e-9)
        assertEquals("V#1", p.key)
        val mensual = PeriodMath.of(Frequency.MENSUAL, today, PeriodMath.PeriodStart(today.toEpochDay(), cutoffTxId = 5, seq = 1))
        assertEquals(10.0, Budget.spentIn(listOf(viejo, nuevo), mensual, "a"), 1e-9)
        assertNotEquals(PeriodMath.of(Frequency.MENSUAL, today).key, mensual.key) // se puede cerrar de nuevo
    }

    @Test fun avisoSinDiasEnPeriodoAbierto() {
        assertEquals("Usaste el 85%", Budget.alertMessage(Budget.Alert(env("a", 100.0), .85, 0.0), "S/", null))
    }

    // ---- Cubrir desde otra categoría (revisión del paso 5) ----
    @Test fun cubrirNoTomaMasDeAsignadoMenosGastado() {
        val e = listOf(env("a", 100.0), env("b", 100.0))
        val txs = listOf(gasto("a", 150.0), gasto("b", 70.0)) // a: faltan 50; b: sobran 30
        val (r, moved) = Budget.cover(e, txs, period, "a", "b")
        assertEquals(30.0, moved, 1e-9) // no más que lo que sobra (asignado − gastado)
        assertEquals(70.0, r.first { it.id == "b" }.assigned, 1e-9) // b queda justo en lo gastado
        assertEquals(0.0, Budget.left(r.first { it.id == "b" }, txs, period), 1e-9)
    }

    @Test fun unFijoSinPagarNoEsSobranteNiPuedePrestar() {
        val e = listOf(env("a", 100.0), fijo("tel", 50.0), env("b", 100.0))
        val txs = listOf(gasto("a", 130.0))
        assertEquals(listOf("b"), Budget.coverSources(e, txs, period, "a").map { it.id }) // "tel" reservado, no aparece
        val (r, moved) = Budget.cover(e, txs, period, "a", "tel")
        assertEquals(0.0, moved, 1e-9); assertEquals(e, r)
        // una vez pagado, lo que sobre sí puede prestarse
        val pagado = Budget.payFixed(e, "tel", 40.0)
        val txs2 = txs + gasto("tel", 40.0)
        assertTrue(Budget.coverSources(pagado, txs2, period, "a").any { it.id == "tel" })
    }

    // ---- Ajustes previos al paso 7 ----
    @Test fun fijoSinReservaSeCubreDesdeElTotal() {
        val s = variaS.copy(carry = 300.0)
        val e = listOf(fijo("tel", 0.0).copy(hist = listOf(50.0, 50.0, 52.0)), env("a", 0.0))
        assertFalse(Budget.hasReserve(e[0]))
        val antes = total(s.copy(income = 0.0), e)
        assertEquals(300.0, antes, 1e-9)
        val cubierto = Budget.reserveFromTotal(e, "tel", 52.0, antes)!!
        assertEquals(52.0, cubierto[0].assigned, 1e-9); assertEquals(52.0, cubierto[0].cov, 1e-9)
        val pagado = Budget.payFixed(cubierto, "tel", 52.0)
        val tx = Tx(1, TxType.GASTO, "tel", 52.0, "Teléfono (fijo)", today)
        assertEquals(antes - 52.0, total(s.copy(income = 0.0), pagado, listOf(tx)), 1e-9) // el total baja lo pagado
        assertEquals(0.0, Budget.left(pagado[0], listOf(tx), period), 1e-9) // la categoría queda cuadrada, sin déficit
        assertTrue(pagado[0].paid)
        assertNull(Budget.reserveFromTotal(e, "tel", 52.0, 40.0)) // el total no alcanza
        assertNull(Budget.reserveFromTotal(e, "tel", 0.0, 100.0))
    }

    @Test fun unFijoConReservaNoNecesitaCubrirse() {
        assertTrue(Budget.hasReserve(fijo("tel", 50.0)))
    }

    @Test fun alRepartirUnIngresoEnVariaSePrecarganLosFijosConSuEstimado() {
        val e = listOf(
            fijo("tel", 0.0).copy(hist = listOf(50.0, 52.0, 52.0)), fijo("gym", 0.0).copy(hist = listOf(100.0)),
            fijo("nuevo", 0.0), env("a", 0.0),
        )
        val r = Budget.preloadFixed(e, 160.0)
        assertEquals(52.0, r[0].assigned, 1e-9)   // estimado = último pago
        assertEquals(100.0, r[1].assigned, 1e-9)  // cabe: 52 + 100 ≤ 160
        assertEquals(0.0, r[2].assigned, 1e-9)    // sin historial: no hay estimado
        assertEquals(0.0, r[3].assigned, 1e-9)    // lo que no es fijo no se toca
        val corto = Budget.preloadFixed(e, 120.0) // solo cabe el primero
        assertEquals(listOf(52.0, 0.0), corto.take(2).map { it.assigned })
        // un fijo que ya tiene monto no se pisa
        assertEquals(30.0, Budget.preloadFixed(listOf(fijo("tel", 30.0).copy(hist = listOf(52.0))), 500.0)[0].assigned, 1e-9)
    }

    @Test fun avisoDeSobranteNegativo() {
        assertEquals("Te pasaste S/ 18 en categorías: saldrá de tu total al cerrar", Budget.overspendWarning(-18.0, "S/"))
        assertNull(Budget.overspendWarning(0.0, "S/")); assertNull(Budget.overspendWarning(25.0, "S/"))
        // el sobrante negativo se descuenta del total, sin tope en 0
        val txs = listOf(gasto("a", 168.0), gasto("b", 150.0), gasto("c", 150.0))
        val left = Budget.closeLeft(reparto450, txs, period)
        assertEquals(-18.0, left, 1e-9)
        assertEquals(232.0, total(AppSettings(income = 700.0, carry = left), reparto450, txs), 1e-9)
    }
}
