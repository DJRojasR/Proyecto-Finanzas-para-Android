package pe.platadiaria.domain

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

/** Formato del diseño: "S/ 1,234.00". */
object Money {
    private fun sym() = DecimalFormatSymbols(Locale.US)
    private val two = DecimalFormat("#,##0.00", sym())
    private val zero = DecimalFormat("#,##0", sym())
    fun fmt(cur: String, n: Double) = "$cur ${two.format(n)}"
    fun fmt0(cur: String, n: Double) = "$cur ${zero.format(Math.round(n))}"
    /** Parte entera y decimales por separado (monto hero "1,240" + ".00"). */
    fun split(cur: String, n: Double): Pair<String, String> {
        val s = fmt(cur, n); val i = s.length - 3
        return s.substring(0, i) to s.substring(i)
    }
}
