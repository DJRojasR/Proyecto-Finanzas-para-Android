package pe.platadiaria.domain

import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate

class QuickSpendTest {
    private val today = LocalDate.of(2026, 12, 11)
    private val period = PeriodMath.of(Frequency.MENSUAL, today)
    private fun env(id: String, a: Double = 100.0, fixed: Boolean = false, archived: Boolean = false) = Envelope(id, id.replaceFirstChar { it.uppercase() }, a, 0, id, fixed = fixed, archived = archived)
    private var nextId = 1L
    private fun gasto(cat: String, a: Double, fromTotal: Boolean = false) = Tx(nextId++, TxType.GASTO, cat, a, "", today, fromTotal = fromTotal)

    private val envs = listOf(env("comida"), env("movilidad"), env("telefono", fixed = true), env("gym", archived = true), env("ocio"))

    @Test fun soloSeOfrecenCategoriasNoFijasYNoArchivadas() {
        assertEquals(listOf("comida", "movilidad", "ocio"), QuickSpend.eligible(envs).map { it.id })
    }

    @Test fun lasMasUsadasVanPrimeroYElTotalNoCuenta() {
        val txs = listOf(gasto("ocio", 5.0), gasto("ocio", 5.0), gasto("movilidad", 5.0), gasto("comida", 99.0, fromTotal = true))
        assertEquals(listOf("ocio", "movilidad"), QuickSpend.mostUsed(envs, txs, 2).map { it.id })
        assertEquals(listOf("comida", "movilidad", "ocio"), QuickSpend.mostUsed(envs, emptyList(), 3).map { it.id }) // sin uso: orden del reparto
        assertEquals(1, QuickSpend.mostUsed(envs, txs, 1).size)
    }

    @Test fun botonesDeLaNotificacionAutoYManual() {
        val txs = listOf(gasto("ocio", 5.0), gasto("ocio", 5.0), gasto("movilidad", 5.0))
        assertEquals(listOf("ocio", "movilidad"), QuickSpend.picks(AppSettings(), envs, txs).map { it.id })
        val manual = AppSettings(qaMode = QuickSpend.MANUAL, qaPick = listOf("comida", "ocio"))
        assertEquals(listOf("comida", "ocio"), QuickSpend.picks(manual, envs, txs).map { it.id })
        // una elegida que ya no es válida (archivada o fija) se reemplaza por las más usadas
        val rota = AppSettings(qaMode = QuickSpend.MANUAL, qaPick = listOf("gym", "telefono"))
        assertEquals(listOf("ocio", "movilidad"), QuickSpend.picks(rota, envs, txs).map { it.id })
        // con una sola elegida se completa
        val una = AppSettings(qaMode = QuickSpend.MANUAL, qaPick = listOf("comida"))
        assertEquals(listOf("comida", "ocio"), QuickSpend.picks(una, envs, txs).map { it.id })
    }

    @Test fun elegirMaximoDosCategorias() {
        assertEquals(listOf("a"), QuickSpend.togglePick(emptyList(), "a"))
        assertEquals(listOf("a", "b"), QuickSpend.togglePick(listOf("a"), "b"))
        assertEquals(listOf("b", "c"), QuickSpend.togglePick(listOf("a", "b"), "c")) // sale la más antigua
        assertEquals(listOf("b"), QuickSpend.togglePick(listOf("a", "b"), "a")) // desmarcar
    }

    @Test fun montoEscritoEnLaNotificacion() {
        assertEquals(18.0, QuickSpend.parseAmount("18")!!, 1e-9)
        assertEquals(18.5, QuickSpend.parseAmount("18,5")!!, 1e-9)
        assertEquals(12.0, QuickSpend.parseAmount("S/ 12")!!, 1e-9)
        assertEquals(12.0, QuickSpend.parseAmount(" s/12 ")!!, 1e-9)
        assertEquals(18.5, QuickSpend.parseAmount("18.50")!!, 1e-9)
        assertEquals(3.57, QuickSpend.parseAmount("3.567")!!, 1e-9) // 2 decimales
    }

    @Test fun montoInvalidoNoSeGuarda() {
        for (bad in listOf("abc", "0", "0.00", "", "   ", "-5", "-18", "12abc", "1.2.3", "S/", "S/ abc", "1e5", "99999999999")) assertNull("'$bad'", QuickSpend.parseAmount(bad))
        assertNull(QuickSpend.parseAmount(null))
        // y aunque llegara un monto inválido al validador, tampoco se guarda
        val envs = listOf(Envelope("comida", "Comida", 100.0, 0, "comida"))
        assertNull(QuickSpend.validate(envs, "comida", 0.0)); assertNull(QuickSpend.validate(envs, "comida", -18.0))
        assertNull(QuickSpend.validate(envs, "comida", QuickSpend.parseAmount("abc") ?: 0.0))
    }

    @Test fun sinConfiguracionTerminadaNoSeOfreceNada() {
        // Antes de terminar la configuración ya hay categorías sugeridas en la base, pero no deben mostrarse.
        assertFalse(QuickSpend.ready(AppSettings(onboarded = false), envs))
        assertTrue(QuickSpend.ready(AppSettings(onboarded = true), envs))
        // terminada pero sin categorías ofrecibles (solo fijas o archivadas): tampoco
        assertFalse(QuickSpend.ready(AppSettings(onboarded = true), listOf(env("telefono", fixed = true), env("gym", archived = true))))
        assertFalse(QuickSpend.ready(AppSettings(onboarded = true), emptyList()))
    }

    @Test fun validaConLasMismasReglasQueAgregar() {
        assertEquals("comida", QuickSpend.validate(envs, "comida", 18.0)?.id)
        assertNull(QuickSpend.validate(envs, "gym", 18.0))        // archivada: no se ofrece
        assertNull(QuickSpend.validate(envs, "telefono", 18.0))   // fija: se confirma con "Ya pagué"
        assertNull(QuickSpend.validate(envs, Budget.TOTAL_CAT, 18.0)) // "Del total" solo desde Agregar, en fechas especiales
        assertNull(QuickSpend.validate(envs, "inexistente", 18.0))
        assertNull(QuickSpend.validate(envs, "comida", 0.0)); assertNull(QuickSpend.validate(envs, "comida", -5.0))
    }

    @Test fun elGastoRapidoSeDescuentaComoUnMovimientoNormal() {
        val s = AppSettings(income = 700.0)
        val cat = listOf(env("comida", 100.0), env("movilidad", 100.0))
        val rapido = Tx(1, TxType.GASTO, "comida", 18.0, "", today) // lo mismo que guarda QuickExpense.save
        assertEquals(82.0, Budget.left(cat[0], listOf(rapido), period), 1e-9)
        assertEquals(18.0, Budget.spentIn(listOf(rapido), period, "comida"), 1e-9)
        // gasta de su categoría, no del total
        assertEquals(Budget.total(s, cat, emptyList(), emptyList()), Budget.total(s, cat, listOf(rapido), emptyList()), 1e-9)
    }

    @Test fun textoDeConfirmacion() {
        val comida = env("comida")
        assertEquals("✓ S/ 18 en Comida · te quedan S/ 82", QuickSpend.confirmation("S/", 18.0, comida, 82.0))
        assertEquals("✓ S/ 18.50 en Comida · te quedan S/ 81.50", QuickSpend.confirmation("S/", 18.5, comida, 81.5))
        assertEquals("✓ S/ 30 en Comida · te pasaste por S/ 5", QuickSpend.confirmation("S/", 30.0, comida, -5.0))
        assertEquals("S/ 82 libre", QuickSpend.free("S/", env("comida"), listOf(gasto("comida", 18.0)), period))
        assertEquals("S/ 0 libre", QuickSpend.free("S/", env("comida"), listOf(gasto("comida", 130.0)), period)) // nunca negativo
    }
}
