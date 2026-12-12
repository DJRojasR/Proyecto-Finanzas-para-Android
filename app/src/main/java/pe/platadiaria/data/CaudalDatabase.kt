package pe.platadiaria.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [SettingsRow::class, EnvelopeRow::class, TxRow::class, GoalRow::class, ContributionRow::class, CloseRow::class],
    version = 1, exportSchema = false,
)
abstract class CaudalDatabase : RoomDatabase() {
    abstract fun dao(): CaudalDao

    companion object {
        @Volatile private var inst: CaudalDatabase? = null
        fun get(ctx: Context): CaudalDatabase = inst ?: synchronized(this) {
            inst ?: Room.databaseBuilder(ctx.applicationContext, CaudalDatabase::class.java, "caudal.db")
                .fallbackToDestructiveMigration(true)
                .build().also { inst = it }
        }
    }
}
