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
import androidx.work.*
import pe.platadiaria.MainActivity
import pe.platadiaria.R
import pe.platadiaria.data.CaudalDatabase
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.util.concurrent.TimeUnit

/** Recordatorio diario (por defecto 9 p. m.) para registrar gastos. Solo avisa si hoy aún no hay movimientos. */
object Reminders {
    private const val WORK = "caudal_daily_reminder"
    const val CHANNEL = "recordatorios"
    const val DEFAULT_HOUR = 21
    /** Horas que se ofrecen en Ajustes: 8 a. m., 1 p. m., 7 p. m., 9 p. m., 10 p. m. */
    val HOURS = listOf(8 to "8 a. m.", 13 to "1 p. m.", 19 to "7 p. m.", 21 to "9 p. m.", 22 to "10 p. m.")

    /** Activa o cancela el recordatorio periódico a la hora elegida (0–23). */
    fun apply(ctx: Context, on: Boolean, hour: Int = DEFAULT_HOUR) {
        val wm = WorkManager.getInstance(ctx)
        if (!on) { wm.cancelUniqueWork(WORK); return }
        val now = LocalDateTime.now(); var first = now.with(LocalTime.of(hour.coerceIn(0, 23), 0))
        if (!first.isAfter(now)) first = first.plusDays(1)
        val delay = java.time.Duration.between(now, first).toMillis()
        val req = PeriodicWorkRequestBuilder<ReminderWorker>(24, TimeUnit.HOURS).setInitialDelay(delay, TimeUnit.MILLISECONDS).build()
        wm.enqueueUniquePeriodicWork(WORK, ExistingPeriodicWorkPolicy.UPDATE, req)
    }

    fun canNotify(ctx: Context) = Build.VERSION.SDK_INT < 33 ||
        ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    fun ensureChannel(ctx: Context) {
        if (Build.VERSION.SDK_INT >= 26) {
            val ch = NotificationChannel(CHANNEL, "Recordatorios", NotificationManager.IMPORTANCE_DEFAULT).apply { description = "Aviso diario para registrar tus gastos" }
            ctx.getSystemService(NotificationManager::class.java).createNotificationChannel(ch)
        }
    }
}

class ReminderWorker(private val ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        val dao = CaudalDatabase.get(ctx).dao()
        if (dao.remindersOn() != true) return Result.success()
        val today = LocalDate.now(ZoneId.systemDefault()).toEpochDay()
        if (dao.txCountOn(today) > 0 || !Reminders.canNotify(ctx)) return Result.success()
        Reminders.ensureChannel(ctx)
        val open = PendingIntent.getActivity(ctx, 0, Intent(ctx, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val n = NotificationCompat.Builder(ctx, Reminders.CHANNEL)
            .setSmallIcon(R.drawable.ic_notification).setContentTitle("¿Gastaste algo hoy?")
            .setContentText("Un minuto para anotar lo que gastaste y cuidar tu racha.")
            .setContentIntent(open).setAutoCancel(true).build()
        NotificationManagerCompat.from(ctx).notify(1001, n)
        return Result.success()
    }
}
