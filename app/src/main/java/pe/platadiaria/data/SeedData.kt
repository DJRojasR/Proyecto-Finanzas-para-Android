package pe.platadiaria.data

import pe.platadiaria.domain.*

/** Valores iniciales y sugerencias del onboarding (no hay datos de ejemplo). */
object SeedData {
    val ENV_COLORS = listOf(0xFF5B8CFF, 0xFFFF7A59, 0xFF2FC4A0, 0xFFB07CFF, 0xFFFFC23D, 0xFFFF6FAE, 0xFF7CC6FF, 0xFFA9A4AD)

    /** Categorías sugeridas por perfil: (id, nombre, monto sugerido). El usuario las edita en "Reparte tu dinero". */
    val PRESETS: Map<Profile, List<Triple<String, String, Int>>> = mapOf(
        Profile.ESTUDIANTE to listOf(Triple("movilidad", "Movilidad", 100), Triple("comida", "Comida", 100), Triple("telefono", "Teléfono", 50), Triple("gym", "Gym", 100), Triple("box", "Box", 100)),
        Profile.TRABAJADOR to listOf(Triple("vivienda", "Vivienda", 250), Triple("comida", "Comida", 150), Triple("movilidad", "Movilidad", 80), Triple("servicios", "Servicios", 70), Triple("ocio", "Ocio", 50)),
        Profile.FREELANCE to listOf(Triple("herramientas", "Herramientas", 60), Triple("comida", "Comida", 150), Triple("movilidad", "Movilidad", 60), Triple("servicios", "Servicios", 80), Triple("impuestos", "Impuestos", 100)),
    )

    /** Catálogo de categorías sugeridas (id, nombre) para "Nueva categoría". */
    val CATALOG = listOf(
        "ocio" to "Ocio", "salud" to "Salud", "ropa" to "Ropa", "regalos" to "Regalos", "mascota" to "Mascota", "vivienda" to "Vivienda",
        "comida" to "Comida", "movilidad" to "Movilidad", "servicios" to "Servicios", "telefono" to "Teléfono", "gym" to "Gym", "estudio" to "Estudio",
        "personal" to "Personal", "herramientas" to "Herramientas", "impuestos" to "Impuestos", "box" to "Box",
    )
    /** Sugeridas de gasto que se pueden ofrecer: no incluye las que ya existen (activas o archivadas). */
    fun suggestedExpense(taken: List<Envelope>) = CATALOG.filter { (id, n) -> taken.none { it.id == id || it.name.equals(n, ignoreCase = true) } }

    /** Categoría archivada que coincide con ese nombre o id: se ofrece "Restaurar" en vez de duplicarla. */
    fun archivedMatch(name: String, catalogId: String?, envs: List<Envelope>): Envelope? {
        val n = name.trim()
        return envs.firstOrNull { it.archived && ((catalogId != null && it.id == catalogId) || (n.isNotEmpty() && it.name.equals(n, ignoreCase = true))) }
    }

    /** Sugeridas de ingreso para "+ Nueva". */
    val INCOME_CATALOG = listOf("propinas" to "Propinas", "bono" to "Bono", "alquiler" to "Alquiler", "beca" to "Beca", "prestamo" to "Préstamo devuelto", "reembolso" to "Reembolso")
    /** Categorías de ingreso del sistema (id, nombre). */
    val BASE_INCOME = listOf("salario" to "Salario", "freelance" to "Freelance", "ventas" to "Ventas", "regalo" to "Regalo", "inversion" to "Inversión", "otros" to "Otros")

    /**
     * Crea una categoría de gasto nueva (monto 0). `taken` = las del reparto (incluye archivadas); `retired` = las eliminadas,
     * cuyos ids no se reutilizan para que sus movimientos no cambien de nombre. Devuelve null si el nombre está vacío o repetido.
     */
    fun newExpenseCategory(name: String, catalogId: String?, taken: List<Envelope>, retired: List<Envelope>): Envelope? {
        val n = name.trim().take(20); if (n.isEmpty()) return null
        if (taken.any { it.name.equals(n, ignoreCase = true) }) return null
        val id = catalogId ?: CATALOG.firstOrNull { it.second.equals(n, ignoreCase = true) }?.first
            ?: generateSequence(taken.size) { it + 1 }.map { "nueva$it" }.first { c -> taken.none { it.id == c } && retired.none { it.id == c } }
        if (taken.any { it.id == id }) return null
        val color = ENV_COLORS.firstOrNull { col -> taken.none { it.color == col } } ?: ENV_COLORS[taken.size % ENV_COLORS.size]
        return Envelope(id, n, 0.0, color, id)
    }

    /** Crea una categoría de ingreso propia. `custom` = las ya creadas. Devuelve null si el nombre está vacío o ya existe. */
    fun newIncomeCategory(name: String, catalogId: String?, custom: List<Envelope>): Envelope? {
        val n = name.trim().take(20); if (n.isEmpty()) return null
        if (BASE_INCOME.any { it.second.equals(n, ignoreCase = true) } || custom.any { it.name.equals(n, ignoreCase = true) }) return null
        val id = catalogId ?: INCOME_CATALOG.firstOrNull { it.second.equals(n, ignoreCase = true) }?.first
            ?: generateSequence(custom.size) { it + 1 }.map { "ing$it" }.first { c -> custom.none { it.id == c } }
        if (custom.any { it.id == id }) return null
        return Envelope(id, n, 0.0, ENV_COLORS[(BASE_INCOME.size + custom.size) % ENV_COLORS.size], id)
    }

    val PAY_DAYS = listOf(1, 5, 10, 15, 20, 25, 28)

    fun presetEnvelopes(p: Profile): List<Envelope> =
        PRESETS.getValue(p).mapIndexed { i, (id, name, a) -> Envelope(id, name, a.toDouble(), ENV_COLORS[i % ENV_COLORS.size], id) }

    /** Única meta predeterminada: el resto las crea el usuario (ver GoalTemplates). */
    val DEFAULT_GOAL = Goal("fondo", "Fondo de emergencia", 0.0, 3000.0, 0xFF2FC4A0)

    class Seed(val settings: AppSettings, val envelopes: List<Envelope>, val goals: List<Goal>)

    /** Estado inicial real: sin movimientos, sin historial; solo la meta predeterminada y las categorías sugeridas del perfil. */
    fun initial(): Seed = Seed(AppSettings(), presetEnvelopes(Profile.ESTUDIANTE), listOf(DEFAULT_GOAL))
}
