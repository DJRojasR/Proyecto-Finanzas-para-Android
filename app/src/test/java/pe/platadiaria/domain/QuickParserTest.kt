package pe.platadiaria.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import pe.platadiaria.data.Account
import pe.platadiaria.data.AccountIds
import pe.platadiaria.data.Movement
import pe.platadiaria.data.MovementType
import pe.platadiaria.data.Goal
import pe.platadiaria.data.ScheduleType
import pe.platadiaria.data.SettingsState
import java.time.LocalDate
import java.time.ZoneOffset

class QuickParserTest {

    @Test
    fun menuSimple() {
        val r = QuickParser.parse("menú 12")
        assertEquals(1, r.size)
        assertEquals(MovementType.GASTO, r[0].type)
        assertEquals(1200L, r[0].amountCents)
        assertEquals("Comida", r[0].category)
        assertEquals(AccountIds.EFECTIVO, r[0].accountId)
    }

    @Test
    fun pasajeConDecimales() {
        val r = QuickParser.parse("pasaje 2.50")
        assertEquals(250L, r[0].amountCents)
        assertEquals("Transporte", r[0].category)
    }

    @Test
    fun decimalConComa() {
        val r = QuickParser.parse("combi 2,50")
        assertEquals(1, r.size)
        assertEquals(250L, r[0].amountCents)
    }

    @Test
    fun papaMeDio() {
        val r = QuickParser.parse("papá me dio 50")
        assertEquals(MovementType.INGRESO, r[0].type)
        assertEquals("Padres", r[0].category)
        assertEquals(5000L, r[0].amountCents)
    }

    @Test
    fun fraseCompuesta() {
        val r = QuickParser.parse("Hoy mi papá me dio 20 soles, gasté 4 en pasajes y 8 en almuerzo")
        assertEquals(3, r.size)
        assertEquals(MovementType.INGRESO, r[0].type)
        assertEquals("Padres", r[0].category)
        assertEquals(MovementType.GASTO, r[1].type)
        assertEquals("Transporte", r[1].category)
        assertEquals(400L, r[1].amountCents)
        assertEquals(MovementType.GASTO, r[2].type)
        assertEquals("Comida", r[2].category)
        assertEquals(800L, r[2].amountCents)
    }

    @Test
    fun yapeIngreso() {
        val r = QuickParser.parse("me yapearon 30 por un cachuelo")
        assertEquals(MovementType.INGRESO, r[0].type)
        assertEquals("Cachuelo", r[0].category)
        assertEquals(AccountIds.YAPE, r[0].accountId)
    }

    @Test
    fun yapeGasto() {
        val r = QuickParser.parse("yapeé 15 de delivery")
        assertEquals(MovementType.GASTO, r[0].type)
        assertEquals("Delivery", r[0].category)
        assertEquals(AccountIds.YAPE, r[0].accountId)
    }

    @Test
    fun sinMonto() {
        assertEquals(0, QuickParser.parse("almuerzo").size)
    }

    @Test
    fun limiteDiario() {
        val today = LocalDate.of(2026, 11, 28)
        val zone = ZoneOffset.UTC
        val accounts = listOf(Account(AccountIds.EFECTIVO, 10000), Account(AccountIds.YAPE, 5000))
        val ms = today.atStartOfDay(zone).toInstant().toEpochMilli() + 3_600_000
        val movements = listOf(
            Movement(type = MovementType.GASTO, amountCents = 1200, category = "Comida", description = "Menú", accountId = AccountIds.EFECTIVO, timestamp = ms),
        )
        val settings = SettingsState(scheduleType = ScheduleType.DATE, scheduleValue = today.plusDays(4).toEpochDay(), fixedPendingCents = 3000)
        val d = Calculator.dashboard(accounts, movements, settings, today, zone)
        // (150 − 30) / 4 = 30 por día; gastó 12 → le quedan 18
        assertEquals(13800L, d.totalAvailableCents)
        assertEquals(4, d.daysLeft)
        assertEquals(3000L, d.todayLimitCents)
        assertEquals(1800L, d.remainingTodayCents)
    }

    @Test
    fun sueldoYCliente() {
        val a = QuickParser.parse("me pagaron el sueldo 2500")
        assertEquals(MovementType.INGRESO, a[0].type)
        assertEquals("Sueldo", a[0].category)
        val b = QuickParser.parse("me yapeó un cliente 300")
        assertEquals("Clientes", b[0].category)
        assertEquals(AccountIds.YAPE, b[0].accountId)
        val c = QuickParser.parse("gasté 10")
        assertEquals(MovementType.GASTO, c[0].type)
        assertEquals(Categories.OTROS_GASTOS, c[0].category)
    }

    @Test
    fun calendarios() {
        val sab = LocalDate.of(2026, 11, 28) // sábado
        assertEquals(LocalDate.of(2026, 11, 30), Calculator.nextIncome(ScheduleType.BIWEEKLY, 0, sab))
        assertEquals(LocalDate.of(2026, 12, 15), Calculator.nextIncome(ScheduleType.BIWEEKLY, 0, LocalDate.of(2026, 11, 30)))
        assertEquals(LocalDate.of(2026, 12, 4), Calculator.nextIncome(ScheduleType.WEEKLY, 5, sab)) // viernes
        assertEquals(LocalDate.of(2026, 12, 5), Calculator.nextIncome(ScheduleType.WEEKLY, 6, sab)) // sábado siguiente
        assertEquals(LocalDate.of(2026, 12, 1), Calculator.nextIncome(ScheduleType.MONTHLY, 1, sab))
        assertEquals(LocalDate.of(2026, 11, 30), Calculator.nextIncome(ScheduleType.MONTHLY, 31, sab))
        assertEquals(null, Calculator.nextIncome(ScheduleType.NONE, 0, sab))
    }

    @Test
    fun metas() {
        val goal = Goal(id = 7, name = "Laptop", iconKey = "laptop", targetCents = 200000, deadlineEpochDay = LocalDate.of(2026, 12, 26).toEpochDay(), createdAt = 0)
        val ms = listOf(
            Movement(type = MovementType.AHORRO, amountCents = 60000, category = "Ahorro", description = "", accountId = AccountIds.YAPE, timestamp = 1, goalId = 7),
            Movement(type = MovementType.RETIRO, amountCents = 10000, category = "Retiro", description = "", accountId = AccountIds.YAPE, timestamp = 2, goalId = 7),
        )
        val p = Calculator.goals(listOf(goal), ms).first()
        assertEquals(50000L, p.savedCents)
        assertEquals(25, p.percent)
        // faltan 1500 en 4 semanas → 375 por semana
        assertEquals(37500L, Calculator.weeklyNeeded(p, LocalDate.of(2026, 11, 28)))
        // el saldo de Yape baja 600 y sube 100
        assertEquals(-50000L, Calculator.balances(emptyList(), ms)[AccountIds.YAPE])
    }

    @Test
    fun money() {
        assertEquals(150050L, Money.parseCents("1,500.50"))
        assertEquals(150000L, Money.parseCents("1,500"))
        assertEquals(250L, Money.parseCents("2,5"))
        assertEquals("S/ 1,500.50", Money.format(150050))
        assertEquals("S/ 12", Money.short(1200))
    }
}
