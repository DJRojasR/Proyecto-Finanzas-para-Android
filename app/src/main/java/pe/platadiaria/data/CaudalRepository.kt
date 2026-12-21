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
    /** Guarda categorías de gasto eliminadas para que Movimientos conserve su nombre, color e icono. */
    suspend fun retireCategories(list: List<Envelope>)
    suspend fun addIncomeCategory(cat: Envelope)
    suspend fun addTx(type: TxType, cat: String, amount: Double, note: String, date: LocalDate, fromTotal: Boolean = false, distributed: Boolean = false): Long
    /** Deshace un gasto recién guardado (Deshacer del gasto rápido). */
    suspend fun deleteTx(id: Long)
    suspend fun addGoal(goal: Goal)
    suspend fun contribute(goalId: String, amount: Double, date: LocalDate)
    /** Cierra el periodo: guarda el cierre y el sobrante sumado al total (`carry`) en una sola transacción. Las metas no se tocan. */
    suspend fun closePeriod(close: PeriodClose, settings: AppSettings)
    /** Empieza un nuevo periodo: ajustes, categorías y categorías archivadas que se retiran, en una sola transacción. */
    suspend fun startPeriod(settings: AppSettings, envelopes: List<Envelope>, retired: List<Envelope>)
    suspend fun resetAll()
}

class RoomCaudalRepository(private val db: CaudalDatabase) : CaudalRepository {
    private val dao = db.dao()

    override val data: Flow<CaudalData> = combine(
        dao.settings(), dao.envelopes(), dao.txs(), dao.goals(), dao.contributions(), dao.closes(), dao.sideCats(),
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val s = values[0] as SettingsRow?
        val e = values[1] as List<EnvelopeRow>; val t = values[2] as List<TxRow>; val g = values[3] as List<GoalRow>
        val c = values[4] as List<ContributionRow>; val cl = values[5] as List<CloseRow>; val sc = values[6] as List<SideCatRow>
        CaudalData(
            settings = s?.toDomain() ?: AppSettings(),
            envelopes = e.map { Envelope(it.id, it.name, it.assigned, it.color, it.icon, it.fixed, it.payDay, it.paid, it.hist.toDoubles(), it.cov, it.archived) },
            txs = t.map { Tx(it.id, TxType.of(it.type), it.cat, it.amount, it.note, LocalDate.ofEpochDay(it.epochDay), it.fromTotal, it.distributed) },
            goals = g.map { Goal(it.id, it.name, it.amount, it.target, it.color) },
            contributions = c.map { Contribution(it.id, it.goalId, it.amount, LocalDate.ofEpochDay(it.epochDay)) },
            closes = cl.map { PeriodClose(it.key, it.startDay, it.label, it.saved, PeriodResult.valueOf(it.result), it.summary) },
            retired = sc.filter { it.kind == "retired" }.map { it.toCat() },
            incomeCats = sc.filter { it.kind == "income" }.map { it.toCat() },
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
    override suspend fun deleteTx(id: Long) = dao.deleteTx(id)

    override suspend fun saveEnvelopes(list: List<Envelope>) = db.withTransaction {
        dao.clearEnvelopes(); dao.putEnvelopes(list.mapIndexed { i, e -> e.toRow(i) })
    }

    override suspend fun retireCategories(list: List<Envelope>) =
        dao.putSideCats(list.map { SideCatRow("retired:${it.id}", "retired", it.id, it.name, it.color, it.icon) })

    override suspend fun addIncomeCategory(cat: Envelope) =
        dao.putSideCats(listOf(SideCatRow("income:${cat.id}", "income", cat.id, cat.name, cat.color, cat.icon, dao.incomeCatCount())))

    override suspend fun addTx(type: TxType, cat: String, amount: Double, note: String, date: LocalDate, fromTotal: Boolean, distributed: Boolean) =
        dao.addTx(TxRow(0, type.id, cat, amount, note, date.toEpochDay(), fromTotal, distributed))

    override suspend fun addGoal(goal: Goal) = dao.putGoals(listOf(goal.toRow(dao.goalCount())))

    override suspend fun contribute(goalId: String, amount: Double, date: LocalDate) = db.withTransaction {
        dao.addToGoal(goalId, amount); dao.addContribution(ContributionRow(0, goalId, amount, date.toEpochDay()))
    }

    override suspend fun closePeriod(close: PeriodClose, settings: AppSettings) = db.withTransaction {
        dao.putClose(close.toRow()); dao.putSettings(settings.toRow())
    }

    override suspend fun startPeriod(settings: AppSettings, envelopes: List<Envelope>, retired: List<Envelope>) = db.withTransaction {
        dao.putSettings(settings.toRow())
        dao.clearEnvelopes(); dao.putEnvelopes(envelopes.mapIndexed { i, e -> e.toRow(i) })
        if (retired.isNotEmpty()) dao.putSideCats(retired.map { SideCatRow("retired:${it.id}", "retired", it.id, it.name, it.color, it.icon) })
    }

    override suspend fun resetAll() = db.withTransaction {
        dao.clearSettings(); dao.clearEnvelopes(); dao.clearTxs(); dao.clearGoals(); dao.clearContributions(); dao.clearCloses(); dao.clearSideCats()
    }
}

private fun SideCatRow.toCat() = Envelope(catId, name, 0.0, color, icon)
private fun String.toDoubles() = split(",").mapNotNull { it.toDoubleOrNull() }
private fun String.toList() = split(",").filter { it.isNotBlank() }

private fun SettingsRow.toDomain() = AppSettings(onboarded, name, Frequency.of(freq), income, Profile.of(profile), currency,
    hasSav, savings, carry, pctMode, remindersOn, sharedOn, qaNotif, qaHour, qaMode, qaPick.toList(), periodStart, periodCutoff, periodSeq)
private fun AppSettings.toRow() = SettingsRow(1, onboarded, name, freq.id, income, profile.id, currency,
    hasSav, savings, carry, pctMode, remindersOn, sharedOn, qaNotif, qaHour, qaMode, qaPick.joinToString(","), periodStart, periodCutoff, periodSeq)
private fun Envelope.toRow(pos: Int) = EnvelopeRow(id, name, assigned, color, icon, pos, fixed, payDay, paid, hist.joinToString(","), cov, archived)
private fun Goal.toRow(pos: Int) = GoalRow(id, name, amount, target, color, pos)
private fun PeriodClose.toRow() = CloseRow(key, startDay, label, saved, result.name, summary)
