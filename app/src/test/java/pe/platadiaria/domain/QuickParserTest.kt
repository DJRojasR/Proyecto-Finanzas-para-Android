package pe.platadiaria.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import pe.platadiaria.data.Account
import pe.platadiaria.data.AccountIds
import pe.platadiaria.data.AccountKind
import pe.platadiaria.data.Movement
import pe.platadiaria.data.MovementType
import pe.platadiaria.data.Profile
import pe.platadiaria.data.RecurringPayment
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
    fun diaDePago() {
        val sab = LocalDate.of(2026, 11, 28)
        assertEquals(LocalDate.of(2026, 11, 15), Calculator.lastIncome(ScheduleType.BIWEEKLY, 0, sab))
        assertEquals(LocalDate.of(2026, 11, 30), Calculator.lastIncome(ScheduleType.BIWEEKLY, 0, LocalDate.of(2026, 11, 30)))
        assertEquals(LocalDate.of(2026, 10, 31), Calculator.lastIncome(ScheduleType.BIWEEKLY, 0, LocalDate.of(2026, 11, 3)))
        assertEquals(LocalDate.of(2026, 11, 27), Calculator.lastIncome(ScheduleType.WEEKLY, 5, sab))
        assertEquals(LocalDate.of(2026, 10, 30), Calculator.lastIncome(ScheduleType.MONTHLY, 30, sab))

        val zone = ZoneOffset.UTC
        val base = SettingsState(profile = Profile.SUELDO, scheduleType = ScheduleType.BIWEEKLY, salaryCents = 125000)
        val lun = LocalDate.of(2026, 11, 30)
        // Día de pago, sin registrar → proponer
        assertEquals(lun, Calculator.pendingSalaryDay(base, emptyList(), lun, zone))
        // Ya registró el sueldo ese día → no proponer
        val ms = listOf(Movement(type = MovementType.INGRESO, amountCents = 125000, category = "Sueldo", description = "Sueldo", accountId = AccountIds.BANCO, timestamp = lun.atStartOfDay(zone).toInstant().toEpochMilli() + 1000))
        assertEquals(null, Calculator.pendingSalaryDay(base, ms, lun, zone))
        // Dijo "ahora no" → no proponer
        assertEquals(null, Calculator.pendingSalaryDay(base.copy(salaryDismissedEpochDay = lun.toEpochDay()), emptyList(), lun, zone))
        // Más de 5 días después del pago → no proponer
        assertEquals(null, Calculator.pendingSalaryDay(base, emptyList(), LocalDate.of(2026, 11, 25), zone))
        // Estudiante → nunca
        assertEquals(null, Calculator.pendingSalaryDay(base.copy(profile = Profile.ESTUDIANTE), emptyList(), lun, zone))
    }

    @Test
    fun transferencias() {
        val accounts = listOf(Account(AccountIds.BANCO, 50000), Account(AccountIds.EFECTIVO, 1000))
        val t = Movement(type = MovementType.TRANSFERENCIA, amountCents = 20000, category = Categories.TRANSFERENCIA, description = "", accountId = AccountIds.BANCO, timestamp = 1, toAccountId = AccountIds.EFECTIVO)
        val b = Calculator.balances(accounts, listOf(t))
        assertEquals(30000L, b[AccountIds.BANCO])
        assertEquals(21000L, b[AccountIds.EFECTIVO])
        // el total no cambia y no cuenta como gasto
        assertEquals(51000L, b.values.sum())
        val w = Calculator.week(listOf(t.copy(timestamp = LocalDate.of(2026, 11, 28).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli())), LocalDate.of(2026, 11, 28), ZoneOffset.UTC)
        assertEquals(0L, w.expenseCents)
        assertEquals(0L, w.incomeCents)
    }

    @Test
    fun pagosFijos() {
        val today = LocalDate.of(2026, 11, 28)
        val alquiler = RecurringPayment(id = 1, name = "Alquiler", category = "Alquiler", amountCents = 60000, dayOfMonth = 1, accountId = AccountIds.BANCO, lastPaidMonth = 202611, createdAt = 0)
        val netflix = RecurringPayment(id = 2, name = "Netflix", category = "Entretenimiento", amountCents = 2990, dayOfMonth = 30, accountId = AccountIds.BANCO, lastPaidMonth = 202610, createdAt = 0)
        val celular = RecurringPayment(id = 3, name = "Cuota celular", category = "Personal", amountCents = 15000, dayOfMonth = 31, accountId = AccountIds.YAPE, remainingInstallments = 1, lastPaidMonth = 202610, createdAt = 0)

        assertEquals(LocalDate.of(2026, 12, 1), Recurring.nextDue(alquiler, today))
        assertEquals(LocalDate.of(2026, 11, 30), Recurring.nextDue(netflix, today))
        assertEquals(LocalDate.of(2026, 11, 30), Recurring.nextDue(celular, today)) // 31 → último día de noviembre
        assertEquals(DueStatus.PAGADO, Recurring.status(alquiler, today))
        assertEquals(DueStatus.PRONTO, Recurring.status(netflix, today))

        // Antes del 5/12: alquiler (1/12) + netflix (30/11) + celular (30/11)
        assertEquals(60000L + 2990L + 15000L, Recurring.pendingBefore(listOf(alquiler, netflix, celular), LocalDate.of(2026, 12, 5), today))
        // Antes del 30/11 (exclusivo): nada
        assertEquals(0L, Recurring.pendingBefore(listOf(alquiler, netflix, celular), LocalDate.of(2026, 11, 30), today))

        // Pagar la última cuota la termina
        val pagado = Recurring.afterPayment(celular, today)
        assertEquals(202611, pagado.lastPaidMonth)
        assertEquals(0, pagado.remainingInstallments)
        assertEquals(false, pagado.active)
        // Netflix sigue activo y su próximo vence en diciembre
        val n2 = Recurring.afterPayment(netflix, today)
        assertEquals(true, n2.active)
        assertEquals(LocalDate.of(2026, 12, 30), Recurring.nextDue(n2, today))
    }

    @Test
    fun pagarUnFijoNoEsPasarse() {
        val today = LocalDate.of(2026, 11, 28)
        val zone = ZoneOffset.UTC
        val accounts = listOf(Account(AccountIds.BANCO, 100000))
        val settings = SettingsState(scheduleType = ScheduleType.DATE, scheduleValue = today.plusDays(4).toEpochDay())
        val luz = RecurringPayment(id = 9, name = "Luz", category = "Servicios", amountCents = 20000, dayOfMonth = 28, accountId = AccountIds.BANCO, lastPaidMonth = 202610, createdAt = 0)
        val antes = Calculator.dashboard(accounts, emptyList(), settings, today, zone, listOf(luz))
        // (1000 − 200) / 4 = 200 por día
        assertEquals(20000L, antes.todayLimitCents)
        assertEquals(20000L, antes.fixedPendingCents)
        // Paga la luz hoy
        val pago = Movement(type = MovementType.GASTO, amountCents = 20000, category = "Servicios", description = "Luz", accountId = AccountIds.BANCO, timestamp = today.atStartOfDay(zone).toInstant().toEpochMilli() + 5000, recurringId = 9)
        val despues = Calculator.dashboard(accounts, listOf(pago), settings, today, zone, listOf(Recurring.afterPayment(luz, today)))
        assertEquals(20000L, despues.todayLimitCents)
        assertEquals(20000L, despues.remainingTodayCents) // no "te pasaste"
        assertEquals(0L, despues.fixedPendingCents)
    }

    @Test
    fun tarjetaDeCredito() {
        val today = LocalDate.of(2026, 11, 28)
        val zone = ZoneOffset.UTC
        val card = Account("CARD1", -30000, "Tarjeta BCP", AccountKind.CREDIT, "bcp", 5, creditLimitCents = 200000, payDay = 2)
        val accounts = listOf(Account(AccountIds.BANCO, 100000), card)
        // Compra con tarjeta hoy: la deuda sube y cuenta como gasto del día
        val compra = Movement(type = MovementType.GASTO, amountCents = 5000, category = "Comida", description = "Cena", accountId = "CARD1", timestamp = today.atStartOfDay(zone).toInstant().toEpochMilli() + 1000)
        val settings = SettingsState(scheduleType = ScheduleType.DATE, scheduleValue = today.plusDays(2).toEpochDay())
        val d = Calculator.dashboard(accounts, listOf(compra), settings, today, zone)
        assertEquals(35000L, d.creditDebtCents)
        assertEquals(100000L - 35000L, d.totalAvailableCents)
        // (650 + 50 gastado hoy) / 2 días = 350; gastó 50 → quedan 300
        assertEquals(35000L, d.todayLimitCents)
        assertEquals(30000L, d.remainingTodayCents)
        // Pagar la tarjeta desde el banco no cambia el total
        val pago = Movement(type = MovementType.TRANSFERENCIA, amountCents = 35000, category = Categories.TRANSFERENCIA, description = "", accountId = AccountIds.BANCO, timestamp = 5, toAccountId = "CARD1")
        val b = Calculator.balances(accounts, listOf(compra, pago))
        assertEquals(0L, b["CARD1"])
        assertEquals(65000L, b.values.sum())
        // Vence el 2 de diciembre (en 4 días) con deuda → aparece en "por pagar"
        val due = Calculator.cardsDue(accounts, Calculator.balances(accounts, listOf(compra)), today)
        assertEquals(1, due.size)
        assertEquals(35000L, due[0].second)
        assertEquals(LocalDate.of(2026, 12, 2), due[0].third)
    }

    @Test
    fun presupuestos() {
        val budgets = mapOf("Comida" to 40000L, "Transporte" to 10000L)
        assertEquals(null, Calculator.budgetAlert(budgets, "Comida", 20000, 5000))
        assertEquals(true, Calculator.budgetAlert(budgets, "Comida", 30000, 3000)!!.startsWith("Ojo: ya usaste 82%"))
        assertEquals(true, Calculator.budgetAlert(budgets, "Comida", 38000, 5000)!!.startsWith("Te pasaste"))
        assertEquals(null, Calculator.budgetAlert(budgets, "Salud", 0, 99999))
        val month = Calculator.month(
            listOf(Movement(type = MovementType.GASTO, amountCents = 12000, category = "Transporte", description = "", accountId = AccountIds.EFECTIVO, timestamp = LocalDate.of(2026, 11, 3).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli())),
            LocalDate.of(2026, 11, 28), LocalDate.of(2026, 11, 28), ZoneOffset.UTC,
        )
        val lines = Calculator.budgetLines(budgets, month)
        assertEquals("Transporte", lines[0].category)
        assertEquals(true, lines[0].over)
        assertEquals(120, lines[0].percent)
    }

    @Test
    fun gratificacionYCts() {
        val zone = ZoneOffset.UTC
        val s = SettingsState(profile = Profile.SUELDO, gratiEnabled = true, gratiCents = 250000, ctsEnabled = true, ctsCents = 125000)
        assertEquals(ExtraKind.GRATIFICACION, Extras.pending(s, emptyList(), LocalDate.of(2026, 12, 10), zone))
        assertEquals(ExtraKind.CTS, Extras.pending(s, emptyList(), LocalDate.of(2026, 11, 28), zone))
        assertEquals(null, Extras.pending(s, emptyList(), LocalDate.of(2026, 10, 10), zone))
        assertEquals("Gratificación de diciembre", Extras.label(ExtraKind.GRATIFICACION, LocalDate.of(2026, 12, 10)))
        // Ya registrada → no avisa
        val reg = Movement(type = MovementType.INGRESO, amountCents = 250000, category = "Bonos", description = "Gratificación de diciembre", accountId = AccountIds.BANCO, timestamp = LocalDate.of(2026, 12, 12).atStartOfDay(zone).toInstant().toEpochMilli())
        assertEquals(null, Extras.pending(s, listOf(reg), LocalDate.of(2026, 12, 20), zone))
        // Descartada → no avisa
        assertEquals(null, Extras.pending(s.copy(extrasDone = setOf("GRATIFICACION-202612")), emptyList(), LocalDate.of(2026, 12, 20), zone))
        // Reparto sugerido
        val split = Extras.suggestedSplit(250000, emergencyComplete = false, hasGoal = true)
        assertEquals(100000L, split.emergencyCents)
        assertEquals(75000L, split.goalCents)
        assertEquals(75000L, split.freeCents)
        // Fondo de emergencia: 3 meses de S/ 1,234.56 → S/ 3,800
        assertEquals(380000L, Calculator.emergencyTarget(123456, 3))
        assertEquals(250000L, Calculator.monthlySalary(SettingsState(scheduleType = ScheduleType.BIWEEKLY, salaryCents = 125000)))
    }

    @Test
    fun planDeGastos() {
        val plan = listOf(
            PlanItem("Comida", 1500, PlanFreq.DIA, 7),
            PlanItem("Transporte", 500, PlanFreq.DIA, 5),
            PlanItem("Delivery", 3000, PlanFreq.SEMANA),
            PlanItem("Servicios", 12000, PlanFreq.MES),
        )
        // 15×7×4.33 = 455.00 · 5×5×4.33 = 108.33 · 30×4.33 = 130.00 · 120
        assertEquals(45500L, SpendingPlan.monthly(plan[0]))
        assertEquals(10833L, SpendingPlan.monthly(plan[1]))
        assertEquals(13000L, SpendingPlan.monthly(plan[2]))
        assertEquals(12000L, SpendingPlan.monthly(plan[3]))
        assertEquals(81333L, SpendingPlan.monthlyTotal(plan))

        // Sábado: pasajes (5 días) no aplica; comida sí
        val zone = ZoneOffset.UTC
        val sab = LocalDate.of(2026, 11, 28)
        val menu = Movement(type = MovementType.GASTO, amountCents = 1200, category = "Comida", description = "Menú", accountId = AccountIds.EFECTIVO, timestamp = sab.atStartOfDay(zone).toInstant().toEpochMilli() + 1000)
        val hoy = SpendingPlan.today(plan, listOf(menu), sab, zone)
        assertEquals(1, hoy.size)
        assertEquals(1500L, hoy[0].plannedCents)
        assertEquals(1200L, hoy[0].spentCents)
        assertEquals(2, SpendingPlan.today(plan, emptyList(), LocalDate.of(2026, 11, 30), zone).size) // lunes

        // Presupuesto sugerido redondeado a S/ 10
        val b = SpendingPlan.toBudgets(plan)
        assertEquals(46000L, b["Comida"])
        assertEquals(11000L, b["Transporte"])

        // Guardar y leer
        assertEquals(plan, SpendingPlan.decode(SpendingPlan.encode(plan)))
        // "Viajes" se reconoce antes que Transporte
        assertEquals("Viajes", QuickParser.parse("pasaje de avión 350 viaje a Cusco")[0].category)
        assertEquals("Transporte", QuickParser.parse("pasaje 2.50")[0].category)
    }

    @Test
    fun cuestionario() {
        // Estudiante: le dan cada semana (viernes), combi, menú 5 días, quiere laptop
        val e = mapOf(
            "nombre" to "Ana", "perfil" to "ESTUDIANTE", "e_fuentes" to "Padres,Cachuelo",
            "e_frecuencia" to "semana", "e_dia" to "5", "e_monto" to "5000",
            "e_dias" to "5", "e_transporte" to "bus", "e_almuerzo" to "menu",
            "e_gastos" to "Delivery,Comida", "e_meta" to "laptop",
        )
        val steps = Questionnaire.steps(e).map { it.key }
        assertEquals(true, "e_dia" in steps && steps.last() == Questionnaire.SUMMARY_KEY)
        val r = Questionnaire.build(e)
        assertEquals(Profile.ESTUDIANTE, r.profile)
        assertEquals(ScheduleType.WEEKLY, r.scheduleType)
        assertEquals(5L, r.scheduleValue)
        assertEquals(5000L, r.incomeCents)
        assertEquals(listOf(PlanItem("Comida", 1200, PlanFreq.DIA, 5), PlanItem("Transporte", 400, PlanFreq.DIA, 5)), r.plan)
        assertEquals("laptop", r.goal?.iconKey)
        assertEquals(false, r.emergency)
        assertEquals(listOf("Padres", "Cachuelo"), r.incomeOrder)
        // La cuadrícula pone primero lo elegido
        assertEquals(listOf("Delivery", "Comida", "Transporte"), Profiles.expenseGrid(Profile.ESTUDIANTE, r.expenseOrder).take(3))
        assertEquals(Categories.OTROS_GASTOS, Profiles.expenseGrid(Profile.ESTUDIANTE, r.expenseOrder).last())

        // Trabajador: quincenal, grati sí, tarjeta BCP, sin ahorros, trabaja desde casa
        val t = mapOf(
            "perfil" to "SUELDO", "t_frecuencia" to "quincena", "t_monto" to "150000", "t_extras" to "grati",
            "t_dias" to "5", "t_transporte" to "casa", "t_almuerzo" to "casa", "t_fijos" to "Alquiler,Luz",
            "t_tarjeta" to "bcp", "t_emergencia" to "no",
        )
        val rt = Questionnaire.build(t)
        assertEquals(ScheduleType.BIWEEKLY, rt.scheduleType)
        assertEquals(true, rt.gratiOn)
        assertEquals(false, rt.ctsOn)
        assertEquals("bcp", rt.cardPreset)
        assertEquals(true, rt.emergency)
        assertEquals(emptyList<PlanItem>(), rt.plan)
        assertEquals(listOf("Alquiler", "Luz"), rt.fixedSuggestions)
        assertEquals(false, "t_dia" in Questionnaire.steps(t).map { it.key })
        assertEquals(true, "t_dia" in Questionnaire.steps(t + ("t_frecuencia" to "mes")).map { it.key })

        // Independiente con ingresos variables: sin fecha, fondo de 6 meses
        val ri = Questionnaire.build(mapOf("perfil" to "INDEPENDIENTE", "i_estabilidad" to "varian", "i_lugar" to "cliente", "i_dias" to "4", "i_colchon" to "poco"))
        assertEquals(ScheduleType.NONE, ri.scheduleType)
        assertEquals(6, ri.emergencyMonths)
        assertEquals(listOf(PlanItem("Transporte", 1500, PlanFreq.DIA, 4)), ri.plan)

        // Guardar y leer respuestas
        assertEquals(e, Questionnaire.decode(Questionnaire.encode(e)))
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
