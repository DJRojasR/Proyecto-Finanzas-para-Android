package pe.platadiaria.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [SettingsRow::class, EnvelopeRow::class, TxRow::class, GoalRow::class, ContributionRow::class, CloseRow::class, SideCatRow::class],
    version = 4, exportSchema = false,
)
abstract class CaudalDatabase : RoomDatabase() {
    abstract fun dao(): CaudalDao

    companion object {
        @Volatile private var inst: CaudalDatabase? = null
        fun get(ctx: Context): CaudalDatabase = inst ?: synchronized(this) {
            inst ?: Room.databaseBuilder(ctx.applicationContext, CaudalDatabase::class.java, "caudal.db")
                // TODO(antes de publicar): reemplazar por migraciones reales de Room (v2 agregó ahorro previo, carry, campos de
                //  pagos fijos/cov por categoría y fromTotal/distributed en movimientos; v3 agregó archived y la tabla side_cats; v4 quitó dests y agregó periodStart/periodCutoff/periodSeq). Hoy borra los datos de prueba.
                .fallbackToDestructiveMigration(true)
                .build().also { inst = it }
        }
    }
}
