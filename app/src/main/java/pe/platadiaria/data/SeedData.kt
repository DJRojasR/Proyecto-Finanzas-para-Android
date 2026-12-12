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

    fun presetEnvelopes(p: Profile): List<Envelope> =
        PRESETS.getValue(p).mapIndexed { i, (id, name, a) -> Envelope(id, name, a.toDouble(), ENV_COLORS[i % ENV_COLORS.size], id) }

    /** Única meta predeterminada: el resto las crea el usuario (ver GoalTemplates). */
    val DEFAULT_GOAL = Goal("fondo", "Fondo de emergencia", 0.0, 3000.0, 0xFF2FC4A0)

    class Seed(val settings: AppSettings, val envelopes: List<Envelope>, val goals: List<Goal>)

    /** Estado inicial real: sin movimientos, sin historial; solo la meta predeterminada y las categorías sugeridas del perfil. */
    fun initial(): Seed = Seed(AppSettings(dests = listOf(DEFAULT_GOAL.id)), presetEnvelopes(Profile.ESTUDIANTE), listOf(DEFAULT_GOAL))
}
