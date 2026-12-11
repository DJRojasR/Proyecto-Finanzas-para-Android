package pe.platadiaria.notify

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import kotlinx.coroutines.flow.first
import pe.platadiaria.MainActivity
import pe.platadiaria.R
import pe.platadiaria.data.AppDatabase
import pe.platadiaria.data.MovementType
import pe.platadiaria.data.SettingsRepository
import pe.platadiaria.data.SettingsState
import pe.platadiaria.domain.Calculator
import pe.platadiaria.domain.Categories
import pe.platadiaria.domain.Envelopes
import pe.platadiaria.domain.Forecast
import pe.platadiaria.domain.Insights
import pe.platadiaria.domain.Extras
import pe.platadiaria.domain.Money
import pe.platadiaria.domain.Recurring
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit

/**
 * Notificaciones de Plata Diaria:
 *  - Mañana: "Hoy puedes gastar S/ X" + tu plan de hoy.
 *  - Mañana: pagos fijos o tarjetas que vencen hoy/mañana; gratificación o CTS del mes.
 *  - Noche: si no registraste nada, un recordatorio; si sí, cómo te fue frente a tu plan.
 *
 * Funcionan con WorkManager (una vez al día cada una, la hora es aproximada).
 */
object Notifier {
    const val CHANNEL_ID = "plata_diaria_avisos"
    private const val ID_MORNING = 1
    private const val ID_PAYMENTS = 2
    private const val ID_EXTRA = 3
    private const val ID_NIGHT = 4

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(CHANNEL_ID, "Avisos diarios", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "Cuánto puedes gastar hoy, recordatorios y pagos por vencer"
            }
            context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    /** ¿Podemos mostrar notificaciones? (en Android 13+ hace falta el permiso). */
    fun hasPermission(context: Context): Boolean {
        val granted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        return granted && NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    fun post(context: Context, id: Int, title: String, text: String) {
        if (!hasPermission(context)) return
        ensureChannel(context)
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pending = PendingIntent.getActivity(
            context, id, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(0xFF7B5CFA.toInt())
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(pending)
            .setAutoCancel(true)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(id, notification)
        } catch (e: SecurityException) {
            // El usuario quitó el permiso: no pasa nada.
        }
    }

    /** Arma y muestra los avisos de un momento del día. */
    suspend fun run(context: Context, slot: String) {
        val db = AppDatabase.get(context)
        val settings = SettingsRepository(context).state.value
        if (settings.profile == null) return
        val accounts = db.accountDao().observeAll().first()
        val movements = db.movementDao().observeAll().first()
        val recurring = db.recurringDao().observeAll().first()
        val today = LocalDate.now()
        val dash = Calculator.dashboard(accounts, movements, settings, today, recurring = recurring)
        val name = settings.userName.trim().ifBlank { null }
        val allocations = db.categoryAllocationDao().observeAll().first()
        val adjustments = db.envelopeAdjustmentDao().observeAll().first()
        val envLines = Envelopes.lines(Envelopes.yyyymm(today), allocations, movements, adjustments)
            .filter { it.category != Categories.SIN_ASIGNAR }

        if (slot == SLOT_MORNING) {
            if (settings.notifMorning) {
                val totalAvailable = envLines.sumOf { it.availableCents }
                val over = envLines.filter { it.over }
                val dailyText = if (settings.showDaily) "Hoy puedes gastar ${Money.short(dash.todayLimitCents)}." else ""
                val envText = when {
                    envLines.isEmpty() -> ""
                    totalAvailable < 0 -> "\nTe pasaste ${Money.short(-totalAvailable)} en tus sobres de este mes."
                    else -> "\nEn tus sobres te quedan ${Money.short(totalAvailable)} este mes."
                }
                val tightText = if (over.isEmpty()) "" else
                    "\nSobres ajustados: " + over.joinToString(", ") { it.category.lowercase() } + "."
                // Pronóstico y alertas "inteligentes": solo si hay algo que avisar.
                val projection = Forecast.project(dash, movements, today)
                val forecastText = if (settings.showDaily && projection.enoughData && projection.projectedCents < 0) {
                    "\n⚠️ A tu ritmo no llegas a tu próxima plata: te faltarían ${Money.short(-projection.projectedCents)}."
                } else ""
                val insightText = Insights.compute(movements, today).firstOrNull { !it.good }
                    ?.let { "\n${it.emoji} ${it.text}" } ?: ""
                post(
                    context, ID_MORNING,
                    "Buenos días${name?.let { ", $it" } ?: ""} ☀️",
                    "$dailyText$envText$tightText$forecastText$insightText".trim()
                        .ifBlank { "Registra tus gastos de hoy en Plata Diaria." },
                )
            }
            if (settings.notifPayments) {
                val bills = Recurring.dueSoon(recurring, today, soonDays = 1)
                    .map { "${it.name} (${Money.short(it.amountCents)})" }
                val cards = Calculator.cardsDue(accounts, dash.balances, today, soonDays = 1)
                    .map { (card, debt, _) -> "${card.name} (${Money.short(debt)})" }
                val all = bills + cards
                if (all.isNotEmpty()) {
                    post(context, ID_PAYMENTS, "Pagos por vencer", "Hoy o mañana vence: " + all.joinToString(", ") + ".")
                }
                Extras.pending(settings, movements, today)?.let { kind ->
                    if (today.dayOfMonth == 1 || today.dayOfMonth == 10 || today.dayOfMonth == 15) {
                        post(
                            context, ID_EXTRA,
                            "Este mes llega tu ${Extras.title(kind).lowercase()} 🎁",
                            "Regístrala en Plata Diaria y decide cómo repartirla.",
                        )
                    }
                }
            }
        } else if (slot == SLOT_NIGHT && settings.notifNight) {
            val start = today.atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
            val todayCount = movements.count { it.timestamp >= start }
            if (todayCount == 0) {
                post(context, ID_NIGHT, "¿Registraste tus gastos de hoy? 💸", "Toma 10 segundos y lleva al día tus sobres.")
            } else {
                val todaySpent = movements
                    .filter { it.type == MovementType.GASTO && it.timestamp >= start }
                    .sumOf { it.amountCents }
                val over = envLines.filter { it.over }
                val totalAvailable = envLines.sumOf { it.availableCents }
                val text = buildString {
                    append("Hoy gastaste ${Money.short(todaySpent)}.")
                    if (over.isNotEmpty()) {
                        append(" Este mes se te pasó en " + over.joinToString(", ") { "${it.category.lowercase()} (${Money.short(it.spentCents)} de ${Money.short(it.allocatedCents)})" } + ".")
                    } else {
                        append(" Te quedan ${Money.short(totalAvailable)} repartidos en tus sobres este mes.")
                    }
                }
                post(context, ID_NIGHT, if (over.isEmpty()) "Así te fue hoy 👏" else "Así te fue hoy", text)
            }
        }
    }

    const val SLOT_MORNING = "MORNING"
    const val SLOT_NIGHT = "NIGHT"
}

/** Trabajo que WorkManager ejecuta una vez al día (mañana o noche). */
class DailyWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        Notifier.run(applicationContext, inputData.getString("slot") ?: Notifier.SLOT_MORNING)
        return Result.success()
    }
}

/** Programa (o cancela) los avisos diarios según los ajustes. */
object NotifScheduler {
    private const val WORK_MORNING = "aviso_manana"
    private const val WORK_NIGHT = "aviso_noche"

    /** Minutos hasta la próxima vez que el reloj marque [hour]:00. */
    private fun delayUntil(hour: Int): Duration {
        val now = LocalDateTime.now()
        var next = now.toLocalDate().atTime(hour, 0)
        if (!next.isAfter(now)) next = next.plusDays(1)
        return Duration.between(now, next)
    }

    /**
     * [replace] = true cuando el usuario cambió horas o interruptores (se reprograma);
     * false al abrir la app (se mantiene lo ya programado).
     */
    fun schedule(context: Context, s: SettingsState, replace: Boolean) {
        Notifier.ensureChannel(context)
        val wm = WorkManager.getInstance(context)
        val policy = if (replace) ExistingPeriodicWorkPolicy.CANCEL_AND_REENQUEUE else ExistingPeriodicWorkPolicy.KEEP

        if (s.notifMorning || s.notifPayments) {
            val req = PeriodicWorkRequestBuilder<DailyWorker>(1, TimeUnit.DAYS)
                .setInitialDelay(delayUntil(s.morningHour).toMinutes(), TimeUnit.MINUTES)
                .setInputData(workDataOf("slot" to Notifier.SLOT_MORNING))
                .build()
            wm.enqueueUniquePeriodicWork(WORK_MORNING, policy, req)
        } else {
            wm.cancelUniqueWork(WORK_MORNING)
        }

        if (s.notifNight) {
            val req = PeriodicWorkRequestBuilder<DailyWorker>(1, TimeUnit.DAYS)
                .setInitialDelay(delayUntil(s.nightHour).toMinutes(), TimeUnit.MINUTES)
                .setInputData(workDataOf("slot" to Notifier.SLOT_NIGHT))
                .build()
            wm.enqueueUniquePeriodicWork(WORK_NIGHT, policy, req)
        } else {
            wm.cancelUniqueWork(WORK_NIGHT)
        }
    }

    /** "Probar ahora": muestra el aviso de la mañana y el de la noche en unos segundos. */
    fun testNow(context: Context) {
        val wm = WorkManager.getInstance(context)
        listOf(Notifier.SLOT_MORNING, Notifier.SLOT_NIGHT).forEach { slot ->
            wm.enqueue(OneTimeWorkRequestBuilder<DailyWorker>().setInputData(workDataOf("slot" to slot)).build())
        }
    }
}
