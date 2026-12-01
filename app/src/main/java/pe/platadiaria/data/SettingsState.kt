package pe.platadiaria.data

/** Ajustes simples del usuario (no necesitan base de datos). */
data class SettingsState(
    /** Nombre para saludar ("Hola, Ana"). Vacío = sin nombre. */
    val userName: String = "",
    /** null = todavía no eligió qué tipo de persona es → se muestra la bienvenida. */
    val profile: Profile? = null,
    /** Solo perfil SUELDO: cuánto recibe en cada pago (para proponer registrarlo el día de pago). */
    val salaryCents: Long = 0,
    /** Día de pago (epochDay) en que el usuario dijo "ahora no" a registrar el sueldo. */
    val salaryDismissedEpochDay: Long = 0,
    val scheduleType: ScheduleType = ScheduleType.NONE,
    /** Depende de scheduleType: día de semana, día del mes o epochDay. */
    val scheduleValue: Long = 0,
    /** Ya registró cuánto tiene en sus billeteras. */
    val balancesSet: Boolean = false,
    /** Ya respondió cuándo le llega su plata (aunque sea "no sé"). */
    val scheduleSet: Boolean = false,
    /** Cerró la tarjeta de "Primeros pasos". */
    val firstStepsDismissed: Boolean = false,
    /** Gastos que debe pagar sí o sí antes de su próxima plata. */
    val fixedPendingCents: Long = 0,
    /** Ítems de "Próximamente" marcados. */
    val roadmapChecked: Set<String> = emptySet(),
    /** Ideas propias anotadas en "Próximamente". */
    val ideas: List<String> = emptyList(),
    /** Presupuesto mensual por categoría de gasto (categoría → céntimos). */
    val budgets: Map<String, Long> = emptyMap(),
    /** Solo SUELDO: recibe gratificación (julio y diciembre) y cuánto. */
    val gratiEnabled: Boolean = false,
    val gratiCents: Long = 0,
    /** Solo SUELDO: recibe CTS (mayo y noviembre) y cuánto. */
    val ctsEnabled: Boolean = false,
    val ctsCents: Long = 0,
    /** Avisos de grati/CTS que ya se registraron o se descartaron (ej. "GRATIFICACION-202612"). */
    val extrasDone: Set<String> = emptySet(),
    /** Dijo "ahora no" a crear el fondo de emergencia. */
    val emergencyDismissed: Boolean = false,
    /** "Mi plan de gastos": cuánto suele gastar en cada categoría (ver domain/SpendingPlan.kt). */
    val plan: List<pe.platadiaria.domain.PlanItem> = emptyList(),
    /** Notificaciones. */
    val notifMorning: Boolean = true,
    val morningHour: Int = 8,
    val notifNight: Boolean = true,
    val nightHour: Int = 21,
    val notifPayments: Boolean = true,
    /** Ya se pidió el permiso de notificaciones (para no insistir). */
    val notifAsked: Boolean = false,
    /** Respuestas del cuestionario (para volver a responderlo con todo marcado). */
    val quizAnswers: Map<String, String> = emptyMap(),
    /** Categorías que eligió como "donde más gasta" / "de dónde sale su plata": se muestran primero. */
    val expenseOrder: List<String> = emptyList(),
    val incomeOrder: List<String> = emptyList(),
) {
    val setupDone: Boolean get() = profile != null
}
