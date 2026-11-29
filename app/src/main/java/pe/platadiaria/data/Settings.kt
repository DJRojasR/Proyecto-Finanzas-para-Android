package pe.platadiaria.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import pe.platadiaria.domain.Profiles

class SettingsRepository(context: Context) {
    private val sp: SharedPreferences =
        context.getSharedPreferences("plata_diaria_prefs_v2", Context.MODE_PRIVATE)

    private val _state = MutableStateFlow(read())
    val state: StateFlow<SettingsState> = _state.asStateFlow()

    private fun read(): SettingsState = SettingsState(
        profile = sp.getString(K_PROFILE, null)?.let { runCatching { Profile.valueOf(it) }.getOrNull() },
        scheduleType = sp.getString(K_SCHEDULE_TYPE, null)
            ?.let { runCatching { ScheduleType.valueOf(it) }.getOrNull() } ?: ScheduleType.NONE,
        scheduleValue = sp.getLong(K_SCHEDULE_VALUE, 0L),
        balancesSet = sp.getBoolean(K_BALANCES_SET, false),
        scheduleSet = sp.getBoolean(K_SCHEDULE_SET, false),
        firstStepsDismissed = sp.getBoolean(K_FIRST_STEPS, false),
        fixedPendingCents = sp.getLong(K_FIXED, 0L),
        roadmapChecked = sp.getStringSet(K_ROADMAP, emptySet())?.toSet() ?: emptySet(),
        ideas = (sp.getString(K_IDEAS, "") ?: "").split(IDEA_SEPARATOR).filter { it.isNotBlank() },
    )

    private fun edit(block: SharedPreferences.Editor.() -> Unit) {
        sp.edit().apply(block).apply()
        _state.value = read()
    }

    /** Elegir (o cambiar) el tipo de persona. Si aún no configuró su calendario, se pone uno por defecto. */
    fun setProfile(profile: Profile) {
        val keepSchedule = sp.getBoolean(K_SCHEDULE_SET, false)
        val (type, value) = Profiles.defaultSchedule(profile)
        edit {
            putString(K_PROFILE, profile.name)
            if (!keepSchedule) {
                putString(K_SCHEDULE_TYPE, type.name)
                putLong(K_SCHEDULE_VALUE, value)
            }
        }
    }

    fun setSchedule(type: ScheduleType, value: Long) = edit {
        putString(K_SCHEDULE_TYPE, type.name)
        putLong(K_SCHEDULE_VALUE, value)
        putBoolean(K_SCHEDULE_SET, true)
    }

    fun markBalancesSet() = edit { putBoolean(K_BALANCES_SET, true) }

    fun dismissFirstSteps() = edit { putBoolean(K_FIRST_STEPS, true) }

    fun setFixedPending(cents: Long) = edit { putLong(K_FIXED, cents) }

    fun toggleRoadmap(id: String) {
        val current = _state.value.roadmapChecked
        val next = if (id in current) current - id else current + id
        edit { putStringSet(K_ROADMAP, next) }
    }

    fun addIdea(text: String) {
        val clean = text.replace(IDEA_SEPARATOR, " ").trim()
        if (clean.isEmpty()) return
        val list = _state.value.ideas + clean
        edit { putString(K_IDEAS, list.joinToString(IDEA_SEPARATOR)) }
    }

    fun removeIdea(index: Int) {
        val list = _state.value.ideas.toMutableList()
        if (index !in list.indices) return
        list.removeAt(index)
        edit { putString(K_IDEAS, list.joinToString(IDEA_SEPARATOR)) }
    }

    private companion object {
        const val K_PROFILE = "profile"
        const val K_SCHEDULE_TYPE = "schedule_type"
        const val K_SCHEDULE_VALUE = "schedule_value"
        const val K_BALANCES_SET = "balances_set"
        const val K_SCHEDULE_SET = "schedule_set"
        const val K_FIRST_STEPS = "first_steps_dismissed"
        const val K_FIXED = "fixed_pending_cents"
        const val K_ROADMAP = "roadmap_checked"
        const val K_IDEAS = "ideas"
        const val IDEA_SEPARATOR = "\n"
    }
}
