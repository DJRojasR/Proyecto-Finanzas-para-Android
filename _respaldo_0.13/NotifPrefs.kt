package pe.platadiaria.data

/**
 * Qué avisos quiere el usuario, a qué hora y con qué contenido (Ajustes → Notificaciones).
 * Todo es opcional; los valores por defecto son prudentes: un aviso en la mañana, uno en la
 * noche y pagos por vencer con 1 día de anticipación.
 */
data class NotifPrefs(
    // Mañana
    val morning: Boolean = true,
    val morningHour: Int = 8,
    val morningMinute: Int = 0,
    val morningLimit: Boolean = true,      // "Hoy puedes gastar S/ X"
    val morningEnvelopes: Boolean = true,  // cómo van tus sobres
    val morningForecast: Boolean = true,   // aviso si a tu ritmo no llegas
    val morningInsight: Boolean = true,    // "gastas más de lo normal en…"
    // Noche
    val night: Boolean = true,
    val nightHour: Int = 21,
    val nightMinute: Int = 0,
    /** true = si ya registraste algo hoy, la noche no te escribe. */
    val nightSkipIfLogged: Boolean = false,
    // Pagos
    val payments: Boolean = true,
    /** Con cuántos días de anticipación avisar un pago fijo o tarjeta (0 = el mismo día). */
    val paymentsDaysBefore: Int = 1,
    val cards: Boolean = true,
    // Momentos de plata
    val payday: Boolean = true,            // día de pago: registrar sueldo y apartar ahorro
    val extras: Boolean = true,            // gratificación y CTS
    // Alertas
    val budget: Boolean = true,
    /** Avisar cuando un sobre llegue a este % (50, 80 o 100). */
    val budgetThreshold: Int = 80,
    val inactivity: Boolean = true,
    /** Días sin registrar antes del recordatorio amable. */
    val inactivityDays: Int = 3,
    val balances: Boolean = true,          // "tus saldos no se revisan hace 7 días"
    // Resumen semanal
    val weekly: Boolean = true,
    /** 1 = lunes … 7 = domingo. */
    val weeklyDay: Int = 7,
    val weeklyHour: Int = 19,
    /** Días de la semana (1..7) sin avisos. Los pagos por vencer igual avisan. */
    val quietDays: Set<Int> = emptySet(),
) {
    val anyOn: Boolean get() = morning || night || payments || cards || payday || extras || budget || inactivity || balances || weekly

    companion object {
        val DAYS_BEFORE_OPTIONS = listOf(0, 1, 2, 3, 5)
        val THRESHOLD_OPTIONS = listOf(50, 80, 100)
        val INACTIVITY_OPTIONS = listOf(2, 3, 5, 7)

        fun clampHour(h: Int) = h.coerceIn(0, 23)
        fun clampMinute(m: Int) = ((m.coerceIn(0, 59)) / 15) * 15

        /** "8:30" */
        fun time(h: Int, m: Int) = "$h:${m.toString().padStart(2, '0')}"
    }
}
