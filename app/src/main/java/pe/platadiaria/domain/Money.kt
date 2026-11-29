package pe.platadiaria.domain

import java.math.BigDecimal
import java.math.RoundingMode
import java.util.Locale
import kotlin.math.abs

/** Todo el dinero se guarda en céntimos (Long) para evitar errores de redondeo. */
object Money {

    /** 150050 → "S/ 1,500.50" */
    fun format(cents: Long): String {
        val sign = if (cents < 0) "-" else ""
        val a = abs(cents)
        return sign + "S/ " + String.format(Locale.US, "%,d.%02d", a / 100, a % 100)
    }

    /** Igual que format pero sin decimales si son .00 → "S/ 12" o "S/ 2.50" */
    fun short(cents: Long): String =
        if (cents % 100 == 0L) {
            val sign = if (cents < 0) "-" else ""
            sign + "S/ " + String.format(Locale.US, "%,d", abs(cents) / 100)
        } else format(cents)

    /**
     * Convierte lo que escribe el usuario a céntimos.
     * "12" → 1200, "2.50" → 250, "2,5" → 250, "1,500" → 150000, "1,500.50" → 150050.
     * Devuelve null si no es un número válido.
     */
    fun parseCents(raw: String): Long? {
        var t = raw.trim().replace("S/", "", ignoreCase = true).replace(" ", "")
        if (t.isEmpty()) return null
        t = when {
            t.contains('.') && t.contains(',') -> t.replace(",", "")
            t.contains(',') -> {
                val after = t.substringAfterLast(',')
                if (t.count { it == ',' } == 1 && after.length in 1..2) t.replace(',', '.') else t.replace(",", "")
            }
            else -> t
        }
        return try {
            val bd = BigDecimal(t)
            if (bd.signum() < 0) null else bd.setScale(2, RoundingMode.HALF_UP).movePointRight(2).toLong()
        } catch (e: NumberFormatException) {
            null
        }
    }

    /** Para mostrar un monto dentro de un campo de texto editable: 1250 → "12.50", 1200 → "12" */
    fun toInput(cents: Long): String =
        if (cents % 100 == 0L) (cents / 100).toString()
        else String.format(Locale.US, "%d.%02d", cents / 100, cents % 100)
}
