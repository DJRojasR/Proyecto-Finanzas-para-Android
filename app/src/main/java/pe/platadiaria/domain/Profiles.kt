package pe.platadiaria.domain

import pe.platadiaria.data.Profile
import pe.platadiaria.data.ScheduleType

/**
 * Todo lo que cambia según el tipo de persona.
 * Para adaptar la app a un perfil nuevo, se edita este archivo.
 */
object Profiles {

    fun title(p: Profile): String = when (p) {
        Profile.ESTUDIANTE -> "Estudio y recibo propina"
        Profile.SUELDO -> "Tengo sueldo fijo"
        Profile.INDEPENDIENTE -> "Trabajo independiente"
    }

    fun shortName(p: Profile): String = when (p) {
        Profile.ESTUDIANTE -> "Estudiante"
        Profile.SUELDO -> "Trabajador"
        Profile.INDEPENDIENTE -> "Independiente"
    }

    fun description(p: Profile): String = when (p) {
        Profile.ESTUDIANTE -> "Te dan tus papás, haces cachuelos o recibes propinas."
        Profile.SUELDO -> "Te pagan cada quincena o cada mes."
        Profile.INDEPENDIENTE -> "Clientes, ventas o proyectos. Tus ingresos varían."
    }

    /** Las 8 categorías de gasto que se ven en Inicio (la última siempre es "Otros"). */
    fun expenseGrid(p: Profile): List<String> = when (p) {
        Profile.ESTUDIANTE -> listOf("Transporte", "Comida", "Delivery", "Estudios", "Entretenimiento", "Personal", "Servicios", Categories.OTROS_GASTOS)
        Profile.SUELDO -> listOf("Transporte", "Comida", "Alquiler", "Servicios", "Casa y familia", "Salud", "Entretenimiento", Categories.OTROS_GASTOS)
        Profile.INDEPENDIENTE -> listOf("Transporte", "Comida", "Trabajo", "Servicios", "Alquiler", "Salud", "Entretenimiento", Categories.OTROS_GASTOS)
    }

    /** Cuadrícula de gastos con las categorías elegidas en el cuestionario primero (8 en total, "Otros" al final). */
    fun expenseGrid(p: Profile, preferred: List<String>): List<String> {
        if (preferred.isEmpty()) return expenseGrid(p)
        val base = expenseGrid(p).filter { it != Categories.OTROS_GASTOS }
        return ((preferred + base).filter { it != Categories.OTROS_GASTOS }.distinct().take(7)) + Categories.OTROS_GASTOS
    }

    /** Ingresos con los elegidos en el cuestionario primero ("Otros" al final). */
    fun incomeGrid(p: Profile, preferred: List<String>): List<String> {
        if (preferred.isEmpty()) return incomeGrid(p)
        val base = incomeGrid(p).filter { it != Categories.OTROS_INGRESOS }
        return (preferred + base).filter { it != Categories.OTROS_INGRESOS }.distinct().take(7) + Categories.OTROS_INGRESOS
    }

    fun incomeGrid(p: Profile): List<String> = when (p) {
        Profile.ESTUDIANTE -> listOf("Padres", "Familia", "Cachuelo", "Propina", "Ventas", Categories.OTROS_INGRESOS)
        Profile.SUELDO -> listOf("Sueldo", "Bonos", "Cachuelo", "Ventas", Categories.OTROS_INGRESOS)
        Profile.INDEPENDIENTE -> listOf("Clientes", "Cachuelo", "Ventas", Categories.OTROS_INGRESOS)
    }

    /** Calendario que se pone solo al elegir el perfil (lo puede cambiar después). */
    fun defaultSchedule(p: Profile): Pair<ScheduleType, Long> = when (p) {
        Profile.SUELDO -> ScheduleType.BIWEEKLY to 0L
        else -> ScheduleType.NONE to 0L
    }

    /** Opciones de calendario que tienen sentido para cada perfil, en orden. */
    fun scheduleOptions(p: Profile): List<ScheduleType> = when (p) {
        Profile.ESTUDIANTE -> listOf(ScheduleType.WEEKLY, ScheduleType.MONTHLY, ScheduleType.DATE, ScheduleType.NONE)
        Profile.SUELDO -> listOf(ScheduleType.BIWEEKLY, ScheduleType.MONTHLY, ScheduleType.WEEKLY)
        Profile.INDEPENDIENTE -> listOf(ScheduleType.DATE, ScheduleType.MONTHLY, ScheduleType.NONE)
    }

    fun scheduleLabel(t: ScheduleType, p: Profile): String = when (t) {
        ScheduleType.NONE -> if (p == Profile.INDEPENDIENTE) "Es irregular" else "No sé"
        ScheduleType.WEEKLY -> "Cada semana"
        ScheduleType.BIWEEKLY -> "Quincenal (15 y fin de mes)"
        ScheduleType.MONTHLY -> "Cada mes"
        ScheduleType.DATE -> "Fecha exacta"
    }

    fun nextIncomeQuestion(p: Profile): String = when (p) {
        Profile.ESTUDIANTE -> "¿Cuándo te dan tu próxima propina?"
        Profile.SUELDO -> "¿Cuándo te pagan?"
        Profile.INDEPENDIENTE -> "¿Cuándo esperas tu próximo pago?"
    }

    fun nextIncomeName(p: Profile): String = when (p) {
        Profile.ESTUDIANTE -> "tu próxima propina"
        Profile.SUELDO -> "tu próximo pago"
        Profile.INDEPENDIENTE -> "tu próximo cobro"
    }

    /** Pagos que no son de todos los meses (los mensuales van en "Pagos fijos"). */
    fun fixedLabel(p: Profile): String = when (p) {
        Profile.ESTUDIANTE -> "Otro pago pendiente (ej. una cuota de la U)"
        Profile.SUELDO -> "Otro pago pendiente que no sea mensual"
        Profile.INDEPENDIENTE -> "Otro pago pendiente (impuestos, proveedor…)"
    }

    fun quickHint(p: Profile): String = when (p) {
        Profile.ESTUDIANTE -> "menú 12, pasaje 2.50, papá me dio 50"
        Profile.SUELDO -> "almuerzo 15, taxi 12, me pagaron el sueldo 2500"
        Profile.INDEPENDIENTE -> "me yapeó un cliente 300, internet 89"
    }
}
