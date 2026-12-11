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

/** Cada cuánto llega una fuente de ingreso. VARIABLE = sin fecha fija, se registra cuando llega. */
enum class IncomeFrequency { WEEKLY, BIWEEKLY, MONTHLY, VARIABLE }

/** Ids de las 4 billeteras que vienen por defecto (las demás las crea el usuario). */
object AccountIds {
    const val EFECTIVO = "EFECTIVO"
    const val YAPE = "YAPE"
    const val PLIN = "PLIN"
    const val BANCO = "BANCO"
    val ALL = listOf(EFECTIVO, YAPE, PLIN, BANCO)

    /** Movimientos automáticos (cierre de mes) que no salen de ninguna billetera real. */
    const val VIRTUAL = "VIRTUAL"

    /** Nombre por defecto (en pantalla se usa el nombre guardado en la billetera). */
    fun label(id: String): String = when (id) {
        EFECTIVO -> "Efectivo"
        YAPE -> "Yape"
        PLIN -> "Plin"
        BANCO -> "Banco"
        VIRTUAL -> "General"
        else -> id
    }

    /**
     * Billeteras iniciales de un usuario nuevo: solo Efectivo y una cuenta bancaria genérica,
     * porque Yape/Plin no existen en todos los países. Cada quien agrega las suyas desde el catálogo
     * o crea las propias (con su nombre, color e ícono).
     */
    val starter: List<Account> = listOf(
        Account(EFECTIVO, 0, "Efectivo", AccountKind.CASH, "efectivo", 0),
        Account(BANCO, 0, "Cuenta bancaria", AccountKind.BANK, "banco", 1),
    )

    /** Las 4 billeteras que traían las versiones hasta la 0.10 (solo para compatibilidad). */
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
    /** Color elegido por el usuario (ARGB). null = el color del catálogo o del tipo. */
    val colorArgb: Long? = null,
    /** Ícono elegido por el usuario (ver Styles.accountIcons). null = el del catálogo o del tipo. */
    val iconKey: String? = null,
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
    /** Solo INGRESO: de qué fuente vino (papá, medio tiempo, propinas…). */
    val incomeSourceId: Long? = null,
    /** Solo INGRESO: false = ingreso ocasional que aún no se asignó a ningún sobre/meta/gasto libre. */
    val settled: Boolean = true,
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

/** Fuente de ingreso (papá, medio tiempo, propinas…), para diferenciar varios ingresos al mes. */
@Entity(tableName = "income_sources")
data class IncomeSource(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val category: String,
    val frequency: IncomeFrequency = IncomeFrequency.VARIABLE,
    /** Solo si frequency != VARIABLE: día de semana (1 lunes…7 domingo) o día del mes (1-31). */
    val expectedDay: Int? = null,
    val active: Boolean = true,
    val createdAt: Long,
)

/**
 * Presupuesto de una categoría en un mes concreto (yyyymm): el "sobre".
 * Reemplaza a SettingsState.budgets como fuente de verdad mes a mes (ese mapa ahora es solo
 * la "plantilla" con la que se siembra el mes nuevo). isFixed = true cuando viene de un pago fijo.
 */
@Entity(tableName = "category_allocations", primaryKeys = ["yyyymm", "category"])
data class CategoryAllocation(
    val yyyymm: Int,
    val category: String,
    val allocatedCents: Long,
    val isFixed: Boolean = false,
)

/**
 * Reasignación manual de sobrante entre sobres de un mismo mes.
 * No mueve plata real de ninguna cuenta: es solo reorganización contable entre categorías.
 */
@Entity(tableName = "envelope_adjustments")
data class EnvelopeAdjustment(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val yyyymm: Int,
    val fromCategory: String,
    val toCategory: String,
    val amountCents: Long,
    val note: String = "",
    val timestamp: Long,
)

/**
 * Historial de cierre de mes: neto de los sobres y racha resultante.
 * [resolved] = false cuando el usuario todavía no decidió a dónde va el sobrante/déficit (no había
 * una preferencia guardada en [SettingsState.surplusSplitPreference]); en ese caso el Movement de
 * AHORRO/RETIRO del cierre aún no existe y se crea cuando se llama a resolvePendingClose().
 * [usedFreeze] = true cuando ese mes cerró en déficit pero se cubrió con un congelamiento de racha
 * (ver SettingsState.streakFreezesAvailable) en vez de romper la racha.
 */
@Entity(tableName = "month_closes")
data class MonthClose(
    @PrimaryKey val yyyymm: Int,
    val netCents: Long,
    val streakAfter: Int,
    val closedAt: Long,
    val resolved: Boolean = false,
    val usedFreeze: Boolean = false,
)
