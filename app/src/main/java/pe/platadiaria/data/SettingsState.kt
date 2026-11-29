package pe.platadiaria.data

/** Ajustes simples del usuario (no necesitan base de datos). */
data class SettingsState(
    /** null = todavía no eligió qué tipo de persona es → se muestra la bienvenida. */
    val profile: Profile? = null,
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
) {
    val setupDone: Boolean get() = profile != null
}
