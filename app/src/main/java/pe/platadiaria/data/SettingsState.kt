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
    /** Meses seguidos cerrando en neto >= 0 (no se tocó el fondo de emergencia). */
    val currentStreak: Int = 0,
    /** Último mes ya cerrado (yyyymm, ej. 202611). 0 = nunca se cerró ninguno (usuario nuevo). */
    val lastClosedMonth: Int = 0,
    /**
     * A dónde va automáticamente el sobrante/déficit de un cierre de mes, sin preguntar:
     * "ahorro" = meta "Ahorro general", "meta:<id>" = una meta concreta, "dividir" o "dividir:<id>"
     * = mitad a Ahorro general y mitad a esa meta (o a la más reciente si no se especifica ninguna).
     * null = preguntar siempre con [PeriodCloseSheet] (comportamiento por defecto).
     */
    val surplusSplitPreference: String? = null,
    /**
     * Congelamientos de racha disponibles (como el "streak freeze" de Duolingo): si un mes cierra en
     * déficit y hay al menos 1, se gasta uno y la racha no se rompe. Se gana 1 nuevo cada 3 meses
     * seguidos en positivo, con un tope acumulado de 2 (ver [FinanzasViewModel.closeMonth]).
     */
    val streakFreezesAvailable: Int = 0,
    /**
     * true = Inicio y el aviso de la mañana muestran "Hoy puedes gastar S/ X" (con pronóstico y
     * simulador). false = modo "solo sobres" del rediseño 2.0, sin monto diario. Se cambia en Ajustes.
     */
    val showDaily: Boolean = true,
    /** La intro animada (moneda) solo se muestra la primera vez que se abre la app. */
    val introSeen: Boolean = false,
    /** "Decidir después" en el cierre de mes: no vuelve a aparecer solo hasta este día (epochDay). */
    val closeSnoozedUntil: Long = 0,
) {
    val setupDone: Boolean get() = profile != null
}
