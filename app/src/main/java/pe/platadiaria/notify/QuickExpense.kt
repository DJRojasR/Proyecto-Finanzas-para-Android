package pe.platadiaria.notify

import android.content.Context
import kotlinx.coroutines.flow.first
import pe.platadiaria.data.CaudalDatabase
import pe.platadiaria.data.RoomCaudalRepository
import pe.platadiaria.domain.*
import java.time.LocalDate

/** Guarda un gasto rápido como un movimiento normal (igual que Agregar) y permite deshacerlo. */
object QuickExpense {
    class Saved(val txId: Long, val message: String)

    private fun repo(ctx: Context) = RoomCaudalRepository(CaudalDatabase.get(ctx))

    /** null si no es válido: sin configurar, categoría no ofrecible (fija o archivada) o monto inválido. */
    suspend fun save(ctx: Context, catId: String, amount: Double): Saved? {
        val repo = repo(ctx); val d = repo.data.first { it.loaded }
        if (!d.settings.onboarded) return null
        val env = QuickSpend.validate(d.envelopes, catId, amount) ?: return null
        val today = LocalDate.now()
        val id = repo.addTx(TxType.GASTO, env.id, amount, "", today)
        val left = Budget.left(env, d.txs, PeriodMath.of(d.settings, today)) - amount // d.txs aún no incluye este gasto
        return Saved(id, QuickSpend.confirmation(d.settings.currency, amount, env, left))
    }

    suspend fun undo(ctx: Context, txId: Long) = repo(ctx).deleteTx(txId)
}
