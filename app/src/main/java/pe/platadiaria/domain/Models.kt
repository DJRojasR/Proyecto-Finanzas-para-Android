package pe.platadiaria.domain

import java.time.LocalDate

enum class Frequency(val id: String, val label: String, val desc: String) {
    SEMANAL("semanal", "Semanal", "Cada semana"),
    QUINCENAL("quincenal", "Quincenal", "Dos veces al mes"),
    MENSUAL("mensual", "Mensual", "Una vez al mes");

    companion object { fun of(id: String) = entries.firstOrNull { it.id == id } ?: MENSUAL }
}

enum class Profile(val id: String, val label: String) {
    ESTUDIANTE("estudiante", "Estudiante"),
    TRABAJADOR("trabajador", "Trabajador"),
    FREELANCE("freelance", "Freelance");

    companion object { fun of(id: String) = entries.firstOrNull { it.id == id } ?: ESTUDIANTE }
}

enum class TxType(val id: String) {
    GASTO("gasto"), INGRESO("ingreso");

    companion object { fun of(id: String) = if (id == "ingreso") INGRESO else GASTO }
}

data class Tx(val id: Long, val type: TxType, val cat: String, val amount: Double, val note: String, val date: LocalDate)

/** Categoría de gasto con monto asignado en el periodo. El gastado se deriva de los movimientos. */
data class Envelope(val id: String, val name: String, val assigned: Double, val color: Long, val icon: String)

data class Goal(val id: String, val name: String, val amount: Double, val target: Double, val color: Long)

data class Contribution(val id: Long, val goalId: String, val amount: Double, val date: LocalDate)

enum class PeriodResult { OK, LOST }

data class PeriodClose(val key: String, val startDay: Long, val label: String, val saved: Double, val result: PeriodResult, val summary: String)

/** Estado de configuración (una sola fila). */
data class AppSettings(
    val onboarded: Boolean = false,
    val name: String = "Alex",
    val freq: Frequency = Frequency.MENSUAL,
    val income: Double = 700.0,
    val profile: Profile = Profile.ESTUDIANTE,
    val currency: String = "S/",
    val dests: List<String> = emptyList(),
    val openingBalance: Double = 0.0,
    val remindersOn: Boolean = true,
    val sharedOn: Boolean = false,
)

/** Todo lo que la UI necesita, tal como lo guarda la capa de datos. */
data class CaudalData(
    val settings: AppSettings = AppSettings(),
    val envelopes: List<Envelope> = emptyList(),
    val txs: List<Tx> = emptyList(),
    val goals: List<Goal> = emptyList(),
    val contributions: List<Contribution> = emptyList(),
    val closes: List<PeriodClose> = emptyList(),
    val loaded: Boolean = false,
)

/** Plantilla sugerida al crear una meta: nombre, objetivo y color. El usuario puede editarlos. */
data class GoalTemplate(val name: String, val target: Double, val color: Long)

object GoalTemplates {
    val all = listOf(
        GoalTemplate("Viaje a la costa", 1500.0, 0xFF5B8CFF),
        GoalTemplate("Laptop nueva", 1200.0, 0xFFFF7A59),
        GoalTemplate("Celular nuevo", 900.0, 0xFFB07CFF),
        GoalTemplate("Regalo", 300.0, 0xFFFF6FAE),
    )
    val colors = listOf(0xFF2FC4A0, 0xFF5B8CFF, 0xFFFF7A59, 0xFFB07CFF, 0xFFFFC23D, 0xFFFF6FAE)
    fun nextColor(existing: Int) = colors[existing % colors.size]
}
