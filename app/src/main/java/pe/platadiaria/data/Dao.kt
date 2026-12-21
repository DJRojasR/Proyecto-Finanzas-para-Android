package pe.platadiaria.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CaudalDao {
    @Query("SELECT * FROM settings WHERE id = 1") fun settings(): Flow<SettingsRow?>
    @Query("SELECT * FROM envelopes ORDER BY position") fun envelopes(): Flow<List<EnvelopeRow>>
    @Query("SELECT * FROM txs ORDER BY epochDay DESC, id DESC") fun txs(): Flow<List<TxRow>>
    @Query("SELECT * FROM goals ORDER BY position") fun goals(): Flow<List<GoalRow>>
    @Query("SELECT * FROM contributions ORDER BY epochDay DESC, id DESC") fun contributions(): Flow<List<ContributionRow>>
    @Query("SELECT * FROM closes ORDER BY startDay") fun closes(): Flow<List<CloseRow>>
    @Query("SELECT * FROM side_cats ORDER BY position, key") fun sideCats(): Flow<List<SideCatRow>>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun putSideCats(rows: List<SideCatRow>)
    @Query("SELECT COUNT(*) FROM side_cats WHERE kind = 'income'") suspend fun incomeCatCount(): Int
    @Query("DELETE FROM side_cats") suspend fun clearSideCats()

    @Query("SELECT COUNT(*) FROM txs WHERE epochDay = :day") suspend fun txCountOn(day: Long): Int
    @Query("SELECT remindersOn FROM settings WHERE id = 1") suspend fun remindersOn(): Boolean?
    @Query("SELECT COUNT(*) FROM goals") suspend fun goalCount(): Int
    @Query("SELECT COUNT(*) FROM settings") suspend fun settingsCount(): Int
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun putSettings(row: SettingsRow)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun putEnvelopes(rows: List<EnvelopeRow>)
    @Query("DELETE FROM envelopes") suspend fun clearEnvelopes()
    @Insert suspend fun addTx(row: TxRow): Long
    @Query("DELETE FROM txs WHERE id = :id") suspend fun deleteTx(id: Long)
    @Insert suspend fun addTxs(rows: List<TxRow>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun putGoals(rows: List<GoalRow>)
    @Query("UPDATE goals SET amount = amount + :delta WHERE id = :id") suspend fun addToGoal(id: String, delta: Double)
    @Insert suspend fun addContribution(row: ContributionRow)
    @Insert suspend fun addContributions(rows: List<ContributionRow>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun putClose(row: CloseRow)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun putCloses(rows: List<CloseRow>)

    @Query("DELETE FROM settings") suspend fun clearSettings()
    @Query("DELETE FROM txs") suspend fun clearTxs()
    @Query("DELETE FROM goals") suspend fun clearGoals()
    @Query("DELETE FROM contributions") suspend fun clearContributions()
    @Query("DELETE FROM closes") suspend fun clearCloses()
}
