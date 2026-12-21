package pe.platadiaria.domain

/**
 * Reglas del gasto rápido (notificación, widget y tile de Ajustes rápidos). Mismas reglas que Agregar:
 * es un gasto normal de una categoría del reparto, sin "Del total" (eso solo se hace desde Agregar, en fechas especiales)
 * y sin categorías archivadas. Además solo se ofrecen las no fijas (los fijos se confirman con "Ya pagué").
 */
object QuickSpend {
    const val MAX_AMOUNT = 9_999_999.0
    const val AUTO = "auto"
    const val MANUAL = "manual"

    /** Categorías que se pueden ofrecer: no fijas y no archivadas. */
    fun eligible(envs: List<Envelope>) = envs.filter { !it.fixed && !it.archived }

    /** Cuántos gastos tiene cada categoría (los "Del total" no cuentan: no pertenecen a ninguna). */
    fun usage(txs: List<Tx>): Map<String, Int> = txs.filter { it.type == TxType.GASTO && !it.fromTotal }.groupingBy { it.cat }.eachCount()

    /** Las `n` más usadas; en empate, el orden del reparto. */
    fun mostUsed(envs: List<Envelope>, txs: List<Tx>, n: Int): List<Envelope> {
        val u = usage(txs)
        return eligible(envs).withIndex().sortedWith(compareByDescending<IndexedValue<Envelope>> { u[it.value.id] ?: 0 }.thenBy { it.index }).map { it.value }.take(n)
    }

    /** Botones de la notificación: las elegidas ("Elegir yo", solo las que siguen siendo válidas) o las más usadas; si faltan, se completa con las más usadas. */
    fun picks(s: AppSettings, envs: List<Envelope>, txs: List<Tx>, n: Int = 2): List<Envelope> {
        val auto = mostUsed(envs, txs, n)
        if (s.qaMode != MANUAL) return auto
        val chosen = s.qaPick.mapNotNull { id -> eligible(envs).firstOrNull { it.id == id } }.distinct().take(n)
        return (chosen + auto.filter { a -> chosen.none { it.id == a.id } }).take(n)
    }

    /** Marca o desmarca una categoría de "Elegir yo": máximo 2; al marcar una tercera sale la más antigua. */
    fun togglePick(current: List<String>, id: String, max: Int = 2): List<String> =
        if (id in current) current - id else (current + id).takeLast(max)

    private val AMOUNT = Regex("""^\d{1,9}([.,]\d+)?$""")

    /**
     * Monto escrito en la notificación: "18", "18.50", "18,5" o con "S/" delante. Estricto: cualquier otra cosa
     * (vacío, 0, negativo, texto, "12abc", "1.2.3") es inválida y no se guarda.
     */
    fun parseAmount(text: CharSequence?): Double? {
        val t = text?.toString()?.trim()?.let { if (it.startsWith("S/", ignoreCase = true)) it.substring(2).trim() else it } ?: return null
        if (!AMOUNT.matches(t)) return null
        val v = t.replace(',', '.').toDoubleOrNull() ?: return null
        return if (v > 0 && v <= MAX_AMOUNT) Math.round(v * 100) / 100.0 else null
    }

    /**
     * Si el acceso rápido puede ofrecer categorías: la configuración inicial terminó y hay al menos una categoría no fija.
     * (Antes de terminarla ya existen categorías sugeridas en la base, pero no deben mostrarse.)
     */
    fun ready(s: AppSettings, envs: List<Envelope>) = s.onboarded && eligible(envs).isNotEmpty()

    /** La categoría si el gasto rápido es válido (categoría ofrecible y monto > 0), si no null. */
    fun validate(envs: List<Envelope>, catId: String, amount: Double): Envelope? =
        eligible(envs).firstOrNull { it.id == catId }?.takeIf { amount > 0 && amount <= MAX_AMOUNT }

    private fun short(cur: String, v: Double) = if (v % 1.0 == 0.0) Money.fmt0(cur, v) else Money.fmt(cur, v)

    /** "✓ S/ 18 en Comida · te quedan S/ 82" (o "te pasaste por S/ 5"). `left` = lo que queda de la categoría tras el gasto. */
    fun confirmation(cur: String, amount: Double, env: Envelope, left: Double) =
        "✓ ${short(cur, amount)} en ${env.name} · " + if (left >= 0) "te quedan ${short(cur, left)}" else "te pasaste por ${short(cur, -left)}"

    /** Lo libre de una categoría para mostrar ("S/ 82 libre"): nunca negativo. */
    fun free(cur: String, e: Envelope, txs: List<Tx>, period: Period) = "${Money.fmt0(cur, maxOf(0.0, Budget.left(e, txs, period)))} libre"
}
