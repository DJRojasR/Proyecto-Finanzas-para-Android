package pe.platadiaria.data

import android.content.Context

/** Cómo se dibuja una meta: escalera 3D (por defecto) o planta de dinero. */
enum class GoalStyle { ESCALERA, PLANTA }

/**
 * Preferencia de vista por meta. Se guarda en SharedPreferences (no en Room) para no tocar
 * el esquema de la base de datos ni disparar la migración destructiva.
 * La última vista elegida se usa como predeterminada para metas nuevas.
 */
class GoalStylePrefs(ctx: Context) {
    private val sp = ctx.applicationContext.getSharedPreferences("caudal_ui", Context.MODE_PRIVATE)

    private fun parse(v: String?): GoalStyle? = v?.let { runCatching { GoalStyle.valueOf(it) }.getOrNull() }

    fun get(goalId: String): GoalStyle = parse(sp.getString("style_$goalId", null)) ?: parse(sp.getString("style_default", null)) ?: GoalStyle.ESCALERA

    fun set(goalId: String, style: GoalStyle) {
        sp.edit().putString("style_$goalId", style.name).putString("style_default", style.name).apply()
    }
}
