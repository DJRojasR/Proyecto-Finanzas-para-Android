package pe.platadiaria.notify

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.RemoteInput
import androidx.work.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import pe.platadiaria.MainActivity
import pe.platadiaria.R
import pe.platadiaria.data.CaudalDatabase
import pe.platadiaria.data.RoomCaudalRepository
import pe.platadiaria.domain.*
import pe.platadiaria.ui.QuickSpendActivity
import pe.platadiaria.widget.CaudalWidget
import androidx.glance.appwidget.updateAll
import java.time.LocalDate
import java.util.concurrent.TimeUnit

/**
 * Acceso rápido: notificación fija "Gasto rápido" (2 categorías + "Otra…") que guarda sin abrir la app,
 * y el widget. Toda la lógica de qué se ofrece y cómo se guarda está en [QuickSpend] y [QuickExpense].
 */
object QuickAccess {
    const val CHANNEL = "gasto_rapido"
    private const val NOTIF_ID = 2001
    const val ACTION_SPEND = "pe.platadiaria.QUICK_SPEND"
    const val ACTION_UNDO = "pe.platadiaria.QUICK_UNDO"
    const val EXTRA_CAT = "cat"
    const val EXTRA_TX = "tx"
    const val KEY_AMOUNT = "amount"
    private const val RESET_WORK = "caudal_quick_reset"

    /** Cambia solo cuando hay algo que redibujar (total, categorías ofrecidas, libres, ajustes). Evita repintar de más. */
    fun signature(d: CaudalData, today: LocalDate = LocalDate.now()): String {
        val s = d.settings; val period = PeriodMath.of(s, today)
        val picks = QuickSpend.picks(s, d.envelopes, d.txs).joinToString(",") { it.id }
        val top = QuickSpend.mostUsed(d.envelopes, d.txs, 4).joinToString(",") { it.id + ":" + Math.round(Budget.left(it, d.txs, period)) }
        val total = Math.round(Budget.total(s, d.envelopes, d.txs, d.contributions))
        return "${s.onboarded}|${s.qaNotif}|${s.currency}|$total|$picks|$top"
    }

    fun ensureChannel(ctx: Context) {
        if (Build.VERSION.SDK_INT >= 26) {
            val ch = NotificationChannel(CHANNEL, "Gasto rápido", NotificationManager.IMPORTANCE_LOW).apply {
                description = "Anota un gasto sin abrir la app"; setShowBadge(false)
                lockscreenVisibility = android.app.Notification.VISIBILITY_PRIVATE // el total no se ve en la pantalla bloqueada
            }
            ctx.getSystemService(NotificationManager::class.java).createNotificationChannel(ch)
        }
    }

    /** Lee los datos y redibuja notificación y widget. `confirmation`/`undoTxId`: muestra "✓ S/ 18 en Comida · te quedan S/ 82" con Deshacer. */
    suspend fun refresh(ctx: Context, confirmation: String? = null, undoTxId: Long? = null) {
        val d = RoomCaudalRepository(CaudalDatabase.get(ctx)).data.first { it.loaded }
        render(ctx, d, confirmation, undoTxId)
        runCatching { CaudalWidget().updateAll(ctx) }
    }

    /** Redibuja notificación y widget con datos ya cargados (la app abierta los observa). */
    suspend fun sync(ctx: Context, d: CaudalData) { render(ctx, d); runCatching { CaudalWidget().updateAll(ctx) } }

    /** Muestra u oculta la notificación según Ajustes. Sin permiso (Android 13+) o sin configurar no se muestra. */
    fun render(ctx: Context, d: CaudalData, confirmation: String? = null, undoTxId: Long? = null) {
        val nm = NotificationManagerCompat.from(ctx)
        // Sin configuración terminada o sin categorías que ofrecer no se muestra nada (ni categorías vacías).
        if (!d.settings.qaNotif || !QuickSpend.ready(d.settings, d.envelopes) || !Reminders.canNotify(ctx)) { nm.cancel(NOTIF_ID); return }
        ensureChannel(ctx)
        val s = d.settings; val cur = s.currency
        val total = Budget.total(s, d.envelopes, d.txs, d.contributions)
        val b = NotificationCompat.Builder(ctx, CHANNEL)
            .setSmallIcon(R.drawable.ic_notification).setContentTitle("Caudal · Gasto rápido")
            .setContentText(confirmation ?: "Total ${Money.fmt0(cur, total)}")
            // Pantalla bloqueada: visibilidad privada; solo se ve "Gasto rápido", sin el total ni las confirmaciones.
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setPublicVersion(NotificationCompat.Builder(ctx, CHANNEL).setSmallIcon(R.drawable.ic_notification).setContentTitle("Gasto rápido").build())
            .setOngoing(true).setOnlyAlertOnce(true).setShowWhen(false).setCategory(NotificationCompat.CATEGORY_STATUS)
            .setContentIntent(PendingIntent.getActivity(ctx, 0, Intent(ctx, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT))
        // Una acción por categoría, con campo de monto dentro de la notificación (como "responder" de mensajería).
        QuickSpend.picks(s, d.envelopes, d.txs).forEachIndexed { i, e ->
            val ri = RemoteInput.Builder(KEY_AMOUNT).setLabel("Monto en ${e.name}").build()
            val intent = Intent(ctx, QuickSpendReceiver::class.java).setAction(ACTION_SPEND).putExtra(EXTRA_CAT, e.id).setData(Uri.parse("caudal://spend/${e.id}"))
            // RemoteInput necesita un PendingIntent mutable.
            val pi = PendingIntent.getBroadcast(ctx, 100 + i, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE)
            b.addAction(NotificationCompat.Action.Builder(R.drawable.ic_notification, e.name, pi).addRemoteInput(ri).setAllowGeneratedReplies(false).build())
        }
        if (undoTxId != null) {
            val intent = Intent(ctx, QuickSpendReceiver::class.java).setAction(ACTION_UNDO).putExtra(EXTRA_TX, undoTxId).setData(Uri.parse("caudal://undo/$undoTxId"))
            b.addAction(NotificationCompat.Action.Builder(R.drawable.ic_notification, "Deshacer", PendingIntent.getBroadcast(ctx, 200, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)).build())
        } else {
            val other = PendingIntent.getActivity(ctx, 201, Intent(ctx, QuickSpendActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            b.addAction(NotificationCompat.Action.Builder(R.drawable.ic_notification, "Otra…", other).build())
        }
        runCatching { nm.notify(NOTIF_ID, b.build()) }
    }

    /** Vuelve al aspecto normal pasados unos segundos de la confirmación. */
    fun scheduleReset(ctx: Context) {
        WorkManager.getInstance(ctx).enqueueUniqueWork(RESET_WORK, ExistingWorkPolicy.REPLACE,
            OneTimeWorkRequestBuilder<ResetWorker>().setInitialDelay(8, TimeUnit.SECONDS).build())
    }
}

class ResetWorker(private val ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result { QuickAccess.refresh(ctx); return Result.success() }
}

/** Recibe el monto escrito en la notificación (o "Deshacer") y guarda sin abrir la app. */
class QuickSpendReceiver : BroadcastReceiver() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onReceive(ctx: Context, intent: Intent) {
        // goAsync mantiene vivo el proceso hasta `finish()`, aunque la app esté cerrada. El guardado va primero y
        // el repintado después; el tope de tiempo asegura que `finish()` siempre se llame (el sistema da ~10 s).
        val pending = goAsync()
        scope.launch {
            try {
                withTimeoutOrNull(8_000) {
                when (intent.action) {
                    QuickAccess.ACTION_SPEND -> {
                        val amount = QuickSpend.parseAmount(RemoteInput.getResultsFromIntent(intent)?.getCharSequence(QuickAccess.KEY_AMOUNT))
                        val cat = intent.getStringExtra(QuickAccess.EXTRA_CAT)
                        val saved = if (amount != null && cat != null) QuickExpense.save(ctx, cat, amount) else null
                        when {
                            saved != null -> QuickAccess.refresh(ctx, saved.message, saved.txId)
                            amount == null -> QuickAccess.refresh(ctx, "No se guardó: escribe un monto válido, por ejemplo 18")
                            else -> QuickAccess.refresh(ctx, "No se guardó: esa categoría ya no está disponible")
                        }
                        QuickAccess.scheduleReset(ctx)
                    }
                    QuickAccess.ACTION_UNDO -> {
                        val id = intent.getLongExtra(QuickAccess.EXTRA_TX, -1L)
                        if (id > 0) QuickExpense.undo(ctx, id)
                        QuickAccess.refresh(ctx, "Gasto deshecho"); QuickAccess.scheduleReset(ctx)
                    }
                }
                }
            } finally { pending.finish() }
        }
    }
}

/** Al reiniciar el teléfono la notificación desaparece: se vuelve a mostrar. */
class BootReceiver : BroadcastReceiver() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    override fun onReceive(ctx: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val pending = goAsync()
        scope.launch { try { QuickAccess.refresh(ctx) } finally { pending.finish() } }
    }
}
