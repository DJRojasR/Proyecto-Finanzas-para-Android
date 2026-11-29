package pe.platadiaria.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * INGRESO / GASTO: movimientos normales.
 * AHORRO: sacas plata de una billetera y la guardas en una meta.
 * RETIRO: sacas plata de una meta y vuelve a una billetera.
 */
enum class MovementType { INGRESO, GASTO, AHORRO, RETIRO }

/** Tipo de persona: decide categorías, textos y cómo se calcula tu próxima plata. */
enum class Profile { ESTUDIANTE, SUELDO, INDEPENDIENTE }

/** Cada cuánto llega tu plata. */
enum class ScheduleType {
    /** No sé / irregular: se calcula hasta fin de mes. */
    NONE,
    /** Cada semana, un día fijo (valor = 1 lunes … 7 domingo). */
    WEEKLY,
    /** Quincenal: el 15 y el último día del mes. */
    BIWEEKLY,
    /** Mensual, un día fijo (valor = día del mes). */
    MONTHLY,
    /** Una fecha exacta (valor = epochDay). */
    DATE,
}

/** Las 4 billeteras. El id es fijo. */
object AccountIds {
    const val EFECTIVO = "EFECTIVO"
    const val YAPE = "YAPE"
    const val PLIN = "PLIN"
    const val BANCO = "BANCO"
    val ALL = listOf(EFECTIVO, YAPE, PLIN, BANCO)

    fun label(id: String): String = when (id) {
        EFECTIVO -> "Efectivo"
        YAPE -> "Yape"
        PLIN -> "Plin"
        BANCO -> "Banco"
        else -> id
    }
}

/** Saldo inicial de cada billetera (el saldo actual se calcula sumando movimientos). */
@Entity(tableName = "accounts")
data class Account(
    @PrimaryKey val id: String,
    val initialCents: Long,
)

@Entity(tableName = "movements")
data class Movement(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: MovementType,
    val amountCents: Long,
    val category: String,
    val description: String,
    val accountId: String,
    val timestamp: Long,
    /** Solo para AHORRO / RETIRO: a qué meta pertenece. */
    val goalId: Long? = null,
)

/** Meta de ahorro ("pocket"): laptop, viaje, emergencia… */
@Entity(tableName = "goals")
data class Goal(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val iconKey: String,
    val targetCents: Long,
    val deadlineEpochDay: Long? = null,
    val createdAt: Long,
)

/** Cuaderno de deudas: iOwe = true → yo le debo; false → me deben. */
@Entity(tableName = "debts")
data class Debt(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val person: String,
    val amountCents: Long,
    val iOwe: Boolean,
    val createdAt: Long,
    val settled: Boolean = false,
)
