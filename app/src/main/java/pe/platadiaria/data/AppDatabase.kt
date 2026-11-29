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
import kotlinx.coroutines.flow.Flow

@Dao
interface AccountDao {
    @Query("SELECT * FROM accounts")
    fun observeAll(): Flow<List<Account>>

    @Upsert
    suspend fun upsertAll(accounts: List<Account>)
}

@Dao
interface MovementDao {
    @Query("SELECT * FROM movements ORDER BY timestamp DESC")
    fun observeAll(): Flow<List<Movement>>

    @Insert
    suspend fun insertAll(movements: List<Movement>)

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

@Database(
    entities = [Account::class, Movement::class, Goal::class, Debt::class],
    version = 2,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun accountDao(): AccountDao
    abstract fun movementDao(): MovementDao
    abstract fun goalDao(): GoalDao
    abstract fun debtDao(): DebtDao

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
                    // Beta: si cambia la estructura, se borran los datos de prueba.
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { instance = it }
            }
    }
}
