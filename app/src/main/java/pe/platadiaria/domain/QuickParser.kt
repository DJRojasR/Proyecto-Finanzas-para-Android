package pe.platadiaria.domain

import pe.platadiaria.data.AccountIds
import pe.platadiaria.data.MovementType
import java.text.Normalizer

/** Movimiento propuesto a partir del texto; el usuario lo confirma antes de guardarlo. */
data class ParsedMovement(
    val type: MovementType,
    val amountCents: Long,
    val category: String,
    val description: String,
    val accountId: String,
)

/**
 * Registro rápido por texto. Entiende frases como:
 *  - "menú 12"
 *  - "pasaje 2.50"
 *  - "papá me dio 50"
 *  - "hoy mi papá me dio 20, gasté 4 en pasajes y 8 en almuerzo"  → 3 movimientos
 *  - "me yapearon 30 por un cachuelo"                              → ingreso en Yape
 *
 * Sin IA: reglas simples y predecibles. La IA queda para "Próximamente".
 */
object QuickParser {

    private val numberRegex = Regex("""\d+(?:[.,]\d{1,2})?""")

    /** Separa por comas (que no sean decimales), punto y coma, saltos de línea, " y ", " luego ", " después ". */
    private val splitRegex = Regex(
        """(?<!\d),|,(?!\d)|;|\n|\s+y\s+|\s+luego\s+|\s+despu[eé]s\s+""",
        RegexOption.IGNORE_CASE,
    )

    private val expenseVerbs = listOf(
        "gaste", "gastamos", "pague", "compre", "me compre", "yapee", "plinee", "invite", "aporte",
    )

    private val incomePhrases = listOf(
        "me dio", "me dieron", "me pago", "me pagaron", "me yapeo", "me yapearon", "me plineo",
        "me plinearon", "me deposito", "me depositaron", "me transfirio", "me transfirieron",
        "me regalo", "me regalaron", "me cayo", "cobre", "recibi", "gane", "vendi",
    )

    private val bankWords = listOf(
        "tarjeta", "banco", "cuenta", "bcp", "interbank", "bbva", "scotiabank", "transferencia",
        "transfirio", "transfirieron", "deposit",
    )

    /** Palabras que se quitan al armar la descripción. */
    private val stopWords = setOf(
        "hoy", "ayer", "gaste", "gastamos", "pague", "compre", "yapee", "plinee", "en", "de", "del", "un",
        "una", "el", "la", "los", "las", "me", "mi", "mis", "por", "para", "con", "s/", "s/.", "sol",
        "soles", "dio", "dieron", "pago", "pagaron", "yapeo", "yapearon", "plineo", "plinearon",
        "deposito", "depositaron", "transfirio", "transfirieron", "cobre", "recibi", "gane", "cayo",
        "yape", "plin", "efectivo", "tarjeta", "al", "a", "y", "que",
    )

    fun parse(text: String): List<ParsedMovement> {
        val pieces = text.split(splitRegex).map { it.trim() }.filter { it.isNotEmpty() }

        // Une los trozos sin número al siguiente trozo (o al anterior si es el último).
        val segments = mutableListOf<String>()
        var carry = ""
        for (p in pieces) {
            val joined = if (carry.isEmpty()) p else "$carry $p"
            if (numberRegex.containsMatchIn(p)) {
                segments += joined
                carry = ""
            } else {
                carry = joined
            }
        }
        if (carry.isNotEmpty() && segments.isNotEmpty()) {
            segments[segments.lastIndex] = segments.last() + " " + carry
        }

        val result = mutableListOf<ParsedMovement>()
        var lastType: MovementType? = null
        for (seg in segments) {
            val parsed = parseSegment(seg, lastType) ?: continue
            result += parsed
            lastType = parsed.type
        }
        return result
    }

    private fun parseSegment(segment: String, previousType: MovementType?): ParsedMovement? {
        val match = numberRegex.find(segment) ?: return null
        val amount = Money.parseCents(match.value) ?: return null
        if (amount <= 0) return null

        val norm = normalize(segment)
        val expenseCategory = findCategory(norm, Categories.expense)
        val incomeCategory = findCategory(norm, Categories.income)

        val type = when {
            norm.trimStart().startsWith("+") -> MovementType.INGRESO
            norm.trimStart().startsWith("-") -> MovementType.GASTO
            expenseVerbs.any { hasWord(norm, it) } -> MovementType.GASTO
            incomePhrases.any { hasWord(norm, it) } -> MovementType.INGRESO
            expenseCategory != null -> MovementType.GASTO
            incomeCategory != null -> MovementType.INGRESO
            else -> previousType ?: MovementType.GASTO
        }

        val category = when (type) {
            MovementType.INGRESO -> incomeCategory ?: Categories.OTROS_INGRESOS
            else -> expenseCategory ?: Categories.OTROS_GASTOS
        }

        val account = when {
            hasWord(norm, "yape") -> AccountIds.YAPE
            hasWord(norm, "plin") -> AccountIds.PLIN
            bankWords.any { hasWord(norm, it) } -> AccountIds.BANCO
            else -> AccountIds.EFECTIVO
        }

        return ParsedMovement(
            type = type,
            amountCents = amount,
            category = category,
            description = buildDescription(segment, match.value).ifBlank { category },
            accountId = account,
        )
    }

    private fun buildDescription(segment: String, amountText: String): String {
        val words = segment.replace(amountText, " ")
            .split(Regex("\\s+"))
            .map { it.trim(',', '.', ';', ':', '!', '¡', '?', '¿', '+', '-') }
            .filter { it.isNotEmpty() }
            .filter { normalize(it) !in stopWords }
            .filter { !it.all { c -> c.isDigit() || c == '.' || c == ',' } }
        val text = words.joinToString(" ")
        return text.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
    }

    private fun findCategory(norm: String, table: List<Pair<String, List<String>>>): String? =
        table.firstOrNull { (_, keywords) -> keywords.any { hasWord(norm, it) } }?.first

    /** true si kw aparece al inicio de una palabra (no en medio de otra). */
    private fun hasWord(text: String, kw: String): Boolean {
        var i = text.indexOf(kw)
        while (i >= 0) {
            if (i == 0 || !text[i - 1].isLetter()) return true
            i = text.indexOf(kw, i + 1)
        }
        return false
    }

    fun normalize(s: String): String =
        Normalizer.normalize(s.lowercase(), Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), "")
}
