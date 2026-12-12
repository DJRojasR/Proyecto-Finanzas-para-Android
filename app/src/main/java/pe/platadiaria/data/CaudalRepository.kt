package pe.platadiaria.data

import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import pe.platadiaria.domain.*
import java.time.LocalDate

/**
 * Único punto de acceso a los datos. La UI solo conoce esta interfaz:
 * para conectar un backend basta con otra implementación (o una que sincronice sobre la local).
 */
interface CaudalRepository {
    val data: Flow<CaudalData>
    suspend fun seedIfEmpty(today: LocalDate)
    suspend fun saveSettings(s: AppSettings)
    suspend fun saveEnvelopes(list: List<Envelope>)
    suspend fun addTx(type: TxType, cat: String, amount: Double, note: String, date: LocalDate): Long
    suspend fun addGoal(goal: Goal)
    suspend fun contribute(goalId: String, amount: Double, date: LocalDate)
    /** Cierra el periodo: guarda el cierre y aplica los aportes a las metas en una sola transacción. */
    suspend fun closePeriod(close: PeriodClose, contributions: Map<String, Double>, date: LocalDate)
    suspend fun resetAll()
}

class RoomCaudalRepository(private val db: CaudalDatabase) : CaudalRepository {
    private val dao = db.dao()

    override val data: Flow<CaudalData> = combine(
        dao.settings(), dao.envelopes(), dao.txs(), dao.goals(), dao.contributions(), dao.closes(),
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val s = values[0] as SettingsRow?
        val e = values[1] as List<EnvelopeRow>; val t = values[2] as List<TxRow>; val g = values[3] as List<GoalRow>
        val c = values[4] as List<ContributionRow>; val cl = values[5] as List<CloseRow>
        CaudalData(
            settings = s?.toDomain() ?: AppSettings(),
            envelopes = e.map { Envelope(it.id, it.name, it.assigned, it.color, it.icon) },
            txs = t.map { Tx(it.id, TxType.of(it.type), it.cat, it.amount, it.note, LocalDate.ofEpochDay(it.epochDay)) },
            goals = g.map { Goal(it.id, it.name, it.amount, it.target, it.color) },
            contributions = c.map { Contribution(it.id, it.goalId, it.amount, LocalDate.ofEpochDay(it.epochDay)) },
            closes = cl.map { PeriodClose(it.key, it.startDay, it.label, it.saved, PeriodResult.valueOf(it.result), it.summary) },
            loaded = true,
        )
    }

    override suspend fun seedIfEmpty(today: LocalDate) {
        if (dao.settingsCount() > 0) return
        db.withTransaction {
            val s = SeedData.initial()
            dao.putSettings(s.settings.toRow()); dao.putEnvelopes(s.envelopes.mapIndexed { i, e -> e.toRow(i) })
            dao.putGoals(s.goals.mapIndexed { i, g -> g.toRow(i) })
        }
    }

    override suspend fun saveSettings(s: AppSettings) = dao.putSettings(s.toRow())

    override suspend fun saveEnvelopes(list: List<Envelope>) = db.withTransaction {
        dao.clearEnvelopes(); dao.putEnvelopes(list.mapIndexed { i, e -> e.toRow(i) })
    }

    override suspend fun addTx(type: TxType, cat: String, amount: Double, note: String, date: LocalDate) =
        dao.addTx(TxRow(0, type.id, cat, amount, note, date.toEpochDay()))

    override suspend fun addGoal(goal: Goal) = dao.putGoals(listOf(goal.toRow(dao.goalCount())))

    override suspend fun contribute(goalId: String, amount: Double, date: LocalDate) = db.withTransaction {
        dao.addToGoal(goalId, amount); dao.addContribution(ContributionRow(0, goalId, amount, date.toEpochDay()))
    }

    override suspend fun closePeriod(close: PeriodClose, contributions: Map<String, Double>, date: LocalDate) = db.withTransaction {
        dao.putClose(close.toRow())
        contributions.filterValues { it > 0 }.forEach { (id, v) ->
            dao.addToGoal(id, v); dao.addContribution(ContributionRow(0, id, v, date.toEpochDay()))
        }
    }

    override suspend fun resetAll() = db.withTransaction {
        dao.clearSettings(); dao.clearEnvelopes(); dao.clearTxs(); dao.clearGoals(); dao.clearContributions(); dao.clearCloses()
    }
}

private fun SettingsRow.toDomain() = AppSettings(onboarded, name, Frequency.of(freq), income, Profile.of(profile), currency,
    dests.split(",").filter { it.isNotBlank() }, openingBalance, remindersOn, sharedOn)
private fun AppSettings.toRow() = SettingsRow(1, onboarded, name, freq.id, income, profile.id, currency, dests.joinToString(","), openingBalance, remindersOn, sharedOn)
private fun Envelope.toRow(pos: Int) = EnvelopeRow(id, name, assigned, color, icon, pos)
private fun Tx.toRow() = TxRow(0, type.id, cat, amount, note, date.toEpochDay())
private fun Goal.toRow(pos: Int) = GoalRow(id, name, amount, target, color, pos)
private fun PeriodClose.toRow() = CloseRow(key, startDay, label, saved, result.name, summary)
