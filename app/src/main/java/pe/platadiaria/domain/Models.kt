package pe.platadiaria.domain

import java.time.LocalDate

enum class Frequency(val id: String, val label: String, val desc: String) {
    SEMANAL("semanal", "Semanal", "Cada semana"),
    QUINCENAL("quincenal", "Quincenal", "Dos veces al mes"),
    MENSUAL("mensual", "Mensual", "Una vez al mes"),
    /** Ingreso irregular: se reparte cada vez que entra dinero. */
    VARIA("varia", "Varía", "No es fijo · repartes cada vez que entra");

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

/**
 * [fromTotal]: gasto pagado "Del total" (cat = [Budget.TOTAL_CAT]); no cuenta en ninguna categoría.
 * [distributed]: ingreso que ya se repartió (sumó a `income`); si es false, va directo al total.
 */
data class Tx(
    val id: Long, val type: TxType, val cat: String, val amount: Double, val note: String, val date: LocalDate,
    val fromTotal: Boolean = false, val distributed: Boolean = false,
)

/**
 * Categoría del reparto. El gastado NO se guarda: se deriva de los movimientos del periodo.
 * [fixed]/[payDay]: pago fijo y su día. [paid]: fijo ya pagado este periodo. [hist]: últimos 3 montos pagados.
 * [cov]: monto cubierto desde el total este periodo (ya sumado a [assigned]; se revierte al empezar nuevo periodo).
 */
data class Envelope(
    val id: String, val name: String, val assigned: Double, val color: Long, val icon: String,
    val fixed: Boolean = false, val payDay: Int = 15, val paid: Boolean = false, val hist: List<Double> = emptyList(), val cov: Double = 0.0,
    /** Eliminada con gastos este periodo: sigue contando hasta "Empezar nuevo periodo", pero no se ofrece en Agregar ni en el reparto nuevo. */
    val archived: Boolean = false,
) {
    /** Monto que se espera pagar de un fijo: lo asignado o, si quedó en 0 (Varía), el último pago. */
    val estimate: Double get() = if (assigned > 0.0) assigned else hist.lastOrNull() ?: 0.0
}

data class Goal(val id: String, val name: String, val amount: Double, val target: Double, val color: Long)

/** Movimiento entre el total y una meta: amount > 0 = pasar a la meta (depósito), amount < 0 = retirar al total. */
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
    /** Ahorro previo (solo cuenta si [hasSav]). Reemplaza al antiguo saldo inicial. */
    val hasSav: Boolean = false,
    val savings: Double = 0.0,
    /** Sobrantes acumulados de periodos cerrados. */
    val carry: Double = 0.0,
    /** Reparto en porcentaje (S/ | %). */
    val pctMode: Boolean = false,
    /** Recordatorio diario (`notif` en el documento). */
    val remindersOn: Boolean = true,
    val sharedOn: Boolean = false,
    /** Acceso rápido: notificación fija, hora del recordatorio, modo de categorías y las 2 elegidas. */
    val qaNotif: Boolean = true,
    val qaHour: Int = 21,
    val qaMode: String = "auto",
    val qaPick: List<String> = emptyList(),
    /**
     * Inicio del periodo actual: día (epoch), último id de movimiento al empezarlo y cuántos periodos se han empezado.
     * En Varía el periodo empieza aquí y no tiene fin; en el resto, el movimiento anterior al corte no cuenta aunque sea del mismo mes.
     */
    val periodStart: Long = 0,
    val periodCutoff: Long = 0,
    val periodSeq: Int = 0,
)

/** Todo lo que la UI necesita, tal como lo guarda la capa de datos. */
data class CaudalData(
    val settings: AppSettings = AppSettings(),
    val envelopes: List<Envelope> = emptyList(),
    val txs: List<Tx> = emptyList(),
    val goals: List<Goal> = emptyList(),
    val contributions: List<Contribution> = emptyList(),
    val closes: List<PeriodClose> = emptyList(),
    /** Categorías de gasto eliminadas: solo sirven para que Movimientos siga mostrando su nombre, color e icono. */
    val retired: List<Envelope> = emptyList(),
    /** Categorías de ingreso creadas por el usuario (además de las del sistema). */
    val incomeCats: List<Envelope> = emptyList(),
    val loaded: Boolean = false,
) {
    /** Todas las categorías con las que mostrar movimientos: activas, archivadas, eliminadas y de ingreso propias. */
    val cats: List<Envelope> get() = envelopes + retired.filter { r -> envelopes.none { it.id == r.id } } + incomeCats
}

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
