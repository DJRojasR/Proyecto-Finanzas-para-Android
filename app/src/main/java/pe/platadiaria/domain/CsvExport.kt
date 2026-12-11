package pe.platadiaria.domain

import pe.platadiaria.data.Movement
import pe.platadiaria.data.MovementType
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** Arma el CSV de "Exportar movimientos" (se abre en Excel o Google Sheets). */
object CsvExport {
    private val dateFmt = DateTimeFormatter.ofPattern("yyyy-MM-dd")
    private val timeFmt = DateTimeFormatter.ofPattern("HH:mm")

    fun build(
        movements: List<Movement>,
        zone: ZoneId = ZoneId.systemDefault(),
        accountName: (String) -> String,
    ): String = buildString {
        append("Fecha,Hora,Tipo,Categoría,Descripción,Billetera,Hacia,Monto (S/)\r\n")
        movements.forEach { m ->
            val t = Instant.ofEpochMilli(m.timestamp).atZone(zone)
            val tipo = when (m.type) {
                MovementType.GASTO -> "Gasto"
                MovementType.INGRESO -> "Ingreso"
                MovementType.AHORRO -> "Ahorro"
                MovementType.RETIRO -> "Retiro de ahorro"
                MovementType.TRANSFERENCIA -> "Movimiento entre billeteras"
            }
            val signed = if (m.type == MovementType.GASTO) -m.amountCents else m.amountCents
            listOf(
                t.format(dateFmt),
                t.format(timeFmt),
                tipo,
                m.category,
                m.description,
                accountName(m.accountId),
                m.toAccountId?.let(accountName) ?: "",
                amount(signed),
            ).joinTo(this, ",") { cell(it) }
            append("\r\n")
        }
    }

    /** Monto con punto decimal y sin separador de miles: "-12.50". */
    fun amount(cents: Long): String {
        val sign = if (cents < 0) "-" else ""
        val abs = kotlin.math.abs(cents)
        return "$sign${abs / 100}.${(abs % 100).toString().padStart(2, '0')}"
    }

    /** Pone comillas si el texto tiene coma, comillas o saltos de línea. */
    fun cell(s: String): String =
        if (s.any { it == ',' || it == '"' || it == '\n' || it == '\r' }) "\"" + s.replace("\"", "\"\"") + "\"" else s
}
