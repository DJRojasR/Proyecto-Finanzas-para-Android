package pe.platadiaria.domain

import pe.platadiaria.data.Movement
import pe.platadiaria.data.MovementType
import pe.platadiaria.data.Profile
import pe.platadiaria.data.SettingsState
import java.time.LocalDate
import java.time.ZoneId

/** Ingresos extra del Perú para quien tiene sueldo fijo. */
enum class ExtraKind { GRATIFICACION, CTS }

/** Cómo repartir un ingreso extra (en céntimos). */
data class ExtraSplit(val emergencyCents: Long, val goalCents: Long, val freeCents: Long)

object Extras {

    /** Gratificación: julio y diciembre. CTS: mayo y noviembre. */
    fun months(kind: ExtraKind): List<Int> = when (kind) {
        ExtraKind.GRATIFICACION -> listOf(7, 12)
        ExtraKind.CTS -> listOf(5, 11)
    }

    private val monthNames = listOf(
        "enero", "febrero", "marzo", "abril", "mayo", "junio",
        "julio", "agosto", "setiembre", "octubre", "noviembre", "diciembre",
    )

    fun title(kind: ExtraKind): String = when (kind) {
        ExtraKind.GRATIFICACION -> "Gratificación"
        ExtraKind.CTS -> "CTS"
    }

    /** "Gratificación de diciembre" / "CTS de mayo" (también es la descripción del ingreso). */
    fun label(kind: ExtraKind, date: LocalDate): String = "${title(kind)} de ${monthNames[date.monthValue - 1]}"

    /** Clave única por mes, para no avisar dos veces. */
    fun key(kind: ExtraKind, date: LocalDate): String = "${kind.name}-${date.year * 100 + date.monthValue}"

    fun amount(kind: ExtraKind, settings: SettingsState): Long = when (kind) {
        ExtraKind.GRATIFICACION -> settings.gratiCents
        ExtraKind.CTS -> settings.ctsCents
    }

    /** Valores sugeridos: gratificación ≈ 1 sueldo; CTS ≈ medio sueldo (cada depósito). */
    fun suggestedAmount(kind: ExtraKind, monthlySalary: Long): Long = when (kind) {
        ExtraKind.GRATIFICACION -> monthlySalary
        ExtraKind.CTS -> monthlySalary / 2
    }

    /**
     * ¿Hay que mostrar el aviso de gratificación o CTS este mes?
     * Solo para sueldo fijo, si lo activó, con monto, en su mes, y si aún no lo registró ni lo descartó.
     */
    fun pending(
        settings: SettingsState,
        movements: List<Movement>,
        today: LocalDate = LocalDate.now(),
        zone: ZoneId = ZoneId.systemDefault(),
    ): ExtraKind? {
        if (settings.profile != Profile.SUELDO) return null
        val monthStart = today.withDayOfMonth(1).atStartOfDay(zone).toInstant().toEpochMilli()
        return ExtraKind.entries.firstOrNull { kind ->
            val enabled = if (kind == ExtraKind.GRATIFICACION) settings.gratiEnabled else settings.ctsEnabled
            enabled &&
                amount(kind, settings) > 0 &&
                today.monthValue in months(kind) &&
                key(kind, today) !in settings.extrasDone &&
                movements.none {
                    it.type == MovementType.INGRESO && it.timestamp >= monthStart && it.description.startsWith(title(kind))
                }
        }
    }

    /**
     * Reparto sugerido: si el fondo de emergencia no está completo, 40 % ahí;
     * si hay metas, 30 % a una meta; el resto, libre para ti.
     */
    fun suggestedSplit(totalCents: Long, emergencyComplete: Boolean, hasGoal: Boolean): ExtraSplit {
        val emergency = if (emergencyComplete) 0L else totalCents * 40 / 100
        val goal = if (hasGoal) totalCents * 30 / 100 else 0L
        return ExtraSplit(emergency, goal, totalCents - emergency - goal)
    }
}
