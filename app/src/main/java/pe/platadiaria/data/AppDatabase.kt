package pe.platadiaria.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
import androidx.room.Upsert
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

@Dao
interface AccountDao {
    @Query("SELECT * FROM accounts ORDER BY sortOrder ASC, name ASC")
    fun observeAll(): Flow<List<Account>>

    @Query("SELECT COUNT(*) FROM accounts")
    suspend fun count(): Int

    @Upsert
    suspend fun upsertAll(accounts: List<Account>)

    @Delete
    suspend fun delete(account: Account)
}

@Dao
interface MovementDao {
    @Query("SELECT COUNT(*) FROM movements WHERE accountId = :id OR toAccountId = :id")
    suspend fun countForAccount(id: String): Int

    @Query("SELECT * FROM movements ORDER BY timestamp DESC")
    fun observeAll(): Flow<List<Movement>>

    @Insert
    suspend fun insertAll(movements: List<Movement>): List<Long>

    @Query("DELETE FROM movements WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<Long>)

    @Update
    suspend fun update(movement: Movement)

    @Delete
    suspend fun delete(movement: Movement)
}

@Dao
interface GoalDao {
    @Query("SELECT * FROM goals ORDER BY createdAt ASC")
    fun observeAll(): Flow<List<Goal>>

    @Insert
    suspend fun insert(goal: Goal): Long

    @Update
    suspend fun update(goal: Goal)

    @Delete
    suspend fun delete(goal: Goal)
}

@Dao
interface RecurringDao {
    @Query("SELECT * FROM recurring ORDER BY active DESC, dayOfMonth ASC")
    fun observeAll(): Flow<List<RecurringPayment>>

    @Insert
    suspend fun insert(r: RecurringPayment): Long

    @Update
    suspend fun update(r: RecurringPayment)

    @Delete
    suspend fun delete(r: RecurringPayment)
}

@Dao
interface DebtDao {
    @Query("SELECT * FROM debts ORDER BY settled ASC, createdAt DESC")
    fun observeAll(): Flow<List<Debt>>

    @Insert
    suspend fun insert(debt: Debt)

    @Update
    suspend fun update(debt: Debt)

    @Delete
    suspend fun delete(debt: Debt)
}

@Dao
interface IncomeSourceDao {
    @Query("SELECT * FROM income_sources ORDER BY active DESC, name ASC")
    fun observeAll(): Flow<List<IncomeSource>>

    @Upsert
    suspend fun upsert(source: IncomeSource)

    @Delete
    suspend fun delete(source: IncomeSource)
}

@Dao
interface CategoryAllocationDao {
    @Query("SELECT * FROM category_allocations")
    fun observeAll(): Flow<List<CategoryAllocation>>

    @Upsert
    suspend fun upsertAll(allocations: List<CategoryAllocation>)
}

@Dao
interface EnvelopeAdjustmentDao {
    @Query("SELECT * FROM envelope_adjustments ORDER BY timestamp DESC")
    fun observeAll(): Flow<List<EnvelopeAdjustment>>

    @Insert
    suspend fun insert(adjustment: EnvelopeAdjustment)
}

@Dao
interface MonthCloseDao {
    @Query("SELECT * FROM month_closes ORDER BY yyyymm DESC")
    fun observeAll(): Flow<List<MonthClose>>

    @Insert
    suspend fun insert(close: MonthClose)

    @Update
    suspend fun update(close: MonthClose)
}

/**
 * Versión 2 → 3: transferencias entre billeteras y pagos fijos.
 * IMPORTANTE: desde ahora, cada cambio en las tablas necesita una Migration como esta
 * para no borrar los datos de los usuarios.
 */
val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `movements` ADD COLUMN `toAccountId` TEXT")
        db.execSQL("ALTER TABLE `movements` ADD COLUMN `recurringId` INTEGER")
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `recurring` (" +
                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`name` TEXT NOT NULL, " +
                "`category` TEXT NOT NULL, " +
                "`amountCents` INTEGER NOT NULL, " +
                "`dayOfMonth` INTEGER NOT NULL, " +
                "`accountId` TEXT NOT NULL, " +
                "`remainingInstallments` INTEGER, " +
                "`lastPaidMonth` INTEGER NOT NULL, " +
                "`active` INTEGER NOT NULL, " +
                "`createdAt` INTEGER NOT NULL)",
        )
    }
}

/**
 * Versión 3 → 4: billeteras con nombre, tipo (efectivo, billetera digital, banco, tarjeta de crédito),
 * color/ícono de catálogo, orden, archivado, línea y día de pago de tarjetas.
 * La tabla se recrea copiando los saldos; las 4 billeteras de antes conservan su id.
 */
val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `accounts_new` (" +
                "`id` TEXT NOT NULL, " +
                "`initialCents` INTEGER NOT NULL, " +
                "`name` TEXT NOT NULL, " +
                "`kind` TEXT NOT NULL, " +
                "`presetKey` TEXT NOT NULL, " +
                "`sortOrder` INTEGER NOT NULL, " +
                "`archived` INTEGER NOT NULL, " +
                "`creditLimitCents` INTEGER, " +
                "`payDay` INTEGER, " +
                "PRIMARY KEY(`id`))",
        )
        db.execSQL(
            "INSERT INTO `accounts_new` (`id`, `initialCents`, `name`, `kind`, `presetKey`, `sortOrder`, `archived`) " +
                "SELECT `id`, `initialCents`, " +
                "CASE `id` WHEN 'EFECTIVO' THEN 'Efectivo' WHEN 'YAPE' THEN 'Yape' WHEN 'PLIN' THEN 'Plin' WHEN 'BANCO' THEN 'Banco' ELSE `id` END, " +
                "CASE `id` WHEN 'EFECTIVO' THEN 'CASH' WHEN 'BANCO' THEN 'BANK' ELSE 'WALLET' END, " +
                "CASE `id` WHEN 'EFECTIVO' THEN 'efectivo' WHEN 'YAPE' THEN 'yape' WHEN 'PLIN' THEN 'plin' WHEN 'BANCO' THEN 'banco' ELSE 'custom' END, " +
                "CASE `id` WHEN 'EFECTIVO' THEN 0 WHEN 'YAPE' THEN 1 WHEN 'PLIN' THEN 2 WHEN 'BANCO' THEN 3 ELSE 9 END, " +
                "0 FROM `accounts`",
        )
        db.execSQL("DROP TABLE `accounts`")
        db.execSQL("ALTER TABLE `accounts_new` RENAME TO `accounts`")
        // Si alguna de las 4 billeteras no existía todavía (nunca se pusieron saldos), se crea en 0.
        db.execSQL(
            "INSERT OR IGNORE INTO `accounts` (`id`, `initialCents`, `name`, `kind`, `presetKey`, `sortOrder`, `archived`) VALUES " +
                "('EFECTIVO', 0, 'Efectivo', 'CASH', 'efectivo', 0, 0), " +
                "('YAPE', 0, 'Yape', 'WALLET', 'yape', 1, 0), " +
                "('PLIN', 0, 'Plin', 'WALLET', 'plin', 2, 0), " +
                "('BANCO', 0, 'Banco', 'BANK', 'banco', 3, 0)",
        )
    }
}

/**
 * Versión 4 → 5: fuentes de ingreso, sobres por mes (CategoryAllocation), reasignaciones
 * entre sobres y el historial de cierre de mes (racha).
 */
val MIGRATION_4_5 = object : Migration(4, 5) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `movements` ADD COLUMN `incomeSourceId` INTEGER")
        db.execSQL("ALTER TABLE `movements` ADD COLUMN `settled` INTEGER NOT NULL DEFAULT 1")
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `income_sources` (" +
                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`name` TEXT NOT NULL, " +
                "`category` TEXT NOT NULL, " +
                "`frequency` TEXT NOT NULL, " +
                "`expectedDay` INTEGER, " +
                "`active` INTEGER NOT NULL, " +
                "`createdAt` INTEGER NOT NULL)",
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `category_allocations` (" +
                "`yyyymm` INTEGER NOT NULL, " +
                "`category` TEXT NOT NULL, " +
                "`allocatedCents` INTEGER NOT NULL, " +
                "`isFixed` INTEGER NOT NULL, " +
                "PRIMARY KEY(`yyyymm`, `category`))",
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `envelope_adjustments` (" +
                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`yyyymm` INTEGER NOT NULL, " +
                "`fromCategory` TEXT NOT NULL, " +
                "`toCategory` TEXT NOT NULL, " +
                "`amountCents` INTEGER NOT NULL, " +
                "`note` TEXT NOT NULL, " +
                "`timestamp` INTEGER NOT NULL)",
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `month_closes` (" +
                "`yyyymm` INTEGER NOT NULL, " +
                "`netCents` INTEGER NOT NULL, " +
                "`streakAfter` INTEGER NOT NULL, " +
                "`closedAt` INTEGER NOT NULL, " +
                "PRIMARY KEY(`yyyymm`))",
        )
    }
}

/**
 * Versión 5 → 6: cierre de mes resoluble por el usuario (a dónde va el sobrante/déficit) y racha
 * con congelamientos. Los cierres que ya existían se dan por resueltos (ya se aplicaron
 * automáticamente al fondo de emergencia con el código viejo), por eso el default es 1.
 */
val MIGRATION_5_6 = object : Migration(5, 6) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `month_closes` ADD COLUMN `resolved` INTEGER NOT NULL DEFAULT 1")
        db.execSQL("ALTER TABLE `month_closes` ADD COLUMN `usedFreeze` INTEGER NOT NULL DEFAULT 0")
    }
}

/** Versión 6 → 7: color e ícono personalizables en cada billetera. */
val MIGRATION_6_7 = object : Migration(6, 7) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `accounts` ADD COLUMN `colorArgb` INTEGER")
        db.execSQL("ALTER TABLE `accounts` ADD COLUMN `iconKey` TEXT")
        // Yape y Plin ya no vienen por defecto (no existen en todos los países). Se quitan solo si
        // nunca se usaron: saldo inicial 0 y sin movimientos ni pagos fijos. Si se usaron, se quedan.
        db.execSQL(
            "DELETE FROM `accounts` WHERE `id` IN ('YAPE', 'PLIN') AND `initialCents` = 0 " +
                "AND `id` NOT IN (SELECT `accountId` FROM `movements`) " +
                "AND `id` NOT IN (SELECT `toAccountId` FROM `movements` WHERE `toAccountId` IS NOT NULL) " +
                "AND `id` NOT IN (SELECT `accountId` FROM `recurring`)",
        )
    }
}

@Database(
    entities = [
        Account::class, Movement::class, Goal::class, Debt::class, RecurringPayment::class,
        IncomeSource::class, CategoryAllocation::class, EnvelopeAdjustment::class, MonthClose::class,
    ],
    version = 7,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun accountDao(): AccountDao
    abstract fun movementDao(): MovementDao
    abstract fun goalDao(): GoalDao
    abstract fun debtDao(): DebtDao
    abstract fun recurringDao(): RecurringDao
    abstract fun incomeSourceDao(): IncomeSourceDao
    abstract fun categoryAllocationDao(): CategoryAllocationDao
    abstract fun envelopeAdjustmentDao(): EnvelopeAdjustmentDao
    abstract fun monthCloseDao(): MonthCloseDao

    companion object {
        @Volatile
        private var instance: AppDatabase? = null

        fun get(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "plata_diaria.db",
                )
                    // Desde la v2 los datos se conservan al actualizar (ver migraciones arriba).
                    .addMigrations(MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7)
                    // Solo la v1 (primera beta) se borra, porque su estructura era muy distinta.
                    .fallbackToDestructiveMigrationFrom(true, 1)
                    .build()
                    .also { instance = it }
            }
    }
}
