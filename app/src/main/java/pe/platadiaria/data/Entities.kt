package pe.platadiaria.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * INGRESO / GASTO: movimientos normales.
 * AHORRO: sacas plata de una billetera y la guardas en una meta.
 * RETIRO: sacas plata de una meta y vuelve a una billetera.
 * TRANSFERENCIA: mueves plata entre tus billeteras (no es gasto ni ingreso).
 */
enum class MovementType { INGRESO, GASTO, AHORRO, RETIRO, TRANSFERENCIA }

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

/** Tipo de billetera. CREDIT = tarjeta de crédito (su saldo negativo es deuda). */
enum class AccountKind { CASH, WALLET, BANK, CREDIT }

/** Ids de las 4 billeteras que vienen por defecto (las demás las crea el usuario). */
object AccountIds {
    const val EFECTIVO = "EFECTIVO"
    const val YAPE = "YAPE"
    const val PLIN = "PLIN"
    const val BANCO = "BANCO"
    val ALL = listOf(EFECTIVO, YAPE, PLIN, BANCO)

    /** Nombre por defecto (en pantalla se usa el nombre guardado en la billetera). */
    fun label(id: String): String = when (id) {
        EFECTIVO -> "Efectivo"
        YAPE -> "Yape"
        PLIN -> "Plin"
        BANCO -> "Banco"
        else -> id
    }

    /** Billeteras iniciales de un usuario nuevo. */
    val defaults: List<Account> = listOf(
        Account(EFECTIVO, 0, "Efectivo", AccountKind.CASH, "efectivo", 0),
        Account(YAPE, 0, "Yape", AccountKind.WALLET, "yape", 1),
        Account(PLIN, 0, "Plin", AccountKind.WALLET, "plin", 2),
        Account(BANCO, 0, "Banco", AccountKind.BANK, "banco", 3),
    )
}

/**
 * Billetera: efectivo, Yape, un banco, una tarjeta de crédito…
 * El saldo actual = initialCents + movimientos. En una tarjeta, saldo negativo = lo que debes.
 */
@Entity(tableName = "accounts")
data class Account(
    @PrimaryKey val id: String,
    val initialCents: Long,
    val name: String = AccountIds.label(id),
    val kind: AccountKind = AccountKind.CASH,
    /** Clave del catálogo (bcp, yape, interbank…) o "custom". Define ícono y color. */
    val presetKey: String = "custom",
    val sortOrder: Int = 0,
    /** Oculta (ya no se usa). Solo se permite con saldo 0. */
    val archived: Boolean = false,
    /** Solo tarjetas: línea de crédito (opcional). */
    val creditLimitCents: Long? = null,
    /** Solo tarjetas: día del mes en que hay que pagar. */
    val payDay: Int? = null,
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
    /** Solo para TRANSFERENCIA: billetera de destino (accountId es el origen). */
    val toAccountId: String? = null,
    /** Si este gasto es el pago de un "pago fijo": ya estaba apartado, no cuenta como gasto del día. */
    val recurringId: Long? = null,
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

/**
 * Pago fijo de cada mes: alquiler, pensión, Netflix, recarga…
 * Si tiene cuotas (remainingInstallments), es una deuda que se termina sola al pagar la última.
 */
@Entity(tableName = "recurring")
data class RecurringPayment(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val category: String,
    val amountCents: Long,
    /** Día del mes en que vence (1–31; si el mes es más corto, el último día). */
    val dayOfMonth: Int,
    val accountId: String,
    /** null = sin fin. Número = cuotas que faltan pagar. */
    val remainingInstallments: Int? = null,
    /** Último mes pagado como yyyyMM (ej. 202611). 0 = nunca. */
    val lastPaidMonth: Int = 0,
    val active: Boolean = true,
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
