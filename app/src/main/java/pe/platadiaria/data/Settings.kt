package pe.platadiaria.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import pe.platadiaria.domain.Profiles
import pe.platadiaria.domain.Questionnaire

class SettingsRepository(context: Context) {
    private val sp: SharedPreferences =
        context.getSharedPreferences("plata_diaria_prefs_v2", Context.MODE_PRIVATE)

    private val _state = MutableStateFlow(read())
    val state: StateFlow<SettingsState> = _state.asStateFlow()

    private fun read(): SettingsState = SettingsState(
        userName = sp.getString(K_NAME, "") ?: "",
        salaryCents = sp.getLong(K_SALARY, 0L),
        salaryDismissedEpochDay = sp.getLong(K_SALARY_DISMISSED, 0L),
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
        budgets = decodeBudgets(sp.getString(K_BUDGETS, "") ?: ""),
        gratiEnabled = sp.getBoolean(K_GRATI_ON, false),
        gratiCents = sp.getLong(K_GRATI, 0L),
        ctsEnabled = sp.getBoolean(K_CTS_ON, false),
        ctsCents = sp.getLong(K_CTS, 0L),
        extrasDone = sp.getStringSet(K_EXTRAS_DONE, emptySet())?.toSet() ?: emptySet(),
        emergencyDismissed = sp.getBoolean(K_EMERGENCY_DISMISSED, false),
        notifMorning = sp.getBoolean(K_N_MORNING, true),
        morningHour = sp.getInt(K_N_MORNING_H, 8),
        notifNight = sp.getBoolean(K_N_NIGHT, true),
        nightHour = sp.getInt(K_N_NIGHT_H, 21),
        notifPayments = sp.getBoolean(K_N_PAY, true),
        notifAsked = sp.getBoolean(K_N_ASKED, false),
        quizAnswers = Questionnaire.decode(sp.getString(K_QUIZ, "") ?: ""),
        expenseOrder = (sp.getString(K_EXP_ORDER, "") ?: "").split(",").filter { it.isNotBlank() },
        incomeOrder = (sp.getString(K_INC_ORDER, "") ?: "").split(",").filter { it.isNotBlank() },
        currentStreak = sp.getInt(K_STREAK, 0),
        lastClosedMonth = sp.getInt(K_LAST_CLOSED, 0),
        surplusSplitPreference = sp.getString(K_SURPLUS_PREF, null),
        streakFreezesAvailable = sp.getInt(K_STREAK_FREEZES, 0),
        showDaily = sp.getBoolean(K_SHOW_DAILY, true),
        introSeen = sp.getBoolean(K_INTRO_SEEN, false),
        closeSnoozedUntil = sp.getLong(K_CLOSE_SNOOZE, 0),
    )

    fun setQuiz(answers: Map<String, String>, expenseOrder: List<String>, incomeOrder: List<String>) = edit {
        putString(K_QUIZ, Questionnaire.encode(answers))
        putString(K_EXP_ORDER, expenseOrder.joinToString(","))
        putString(K_INC_ORDER, incomeOrder.joinToString(","))
    }

    fun setNotifications(morning: Boolean, morningHour: Int, night: Boolean, nightHour: Int, payments: Boolean) = edit {
        putBoolean(K_N_MORNING, morning)
        putInt(K_N_MORNING_H, morningHour.coerceIn(5, 12))
        putBoolean(K_N_NIGHT, night)
        putInt(K_N_NIGHT_H, nightHour.coerceIn(17, 23))
        putBoolean(K_N_PAY, payments)
    }

    fun markNotifAsked() = edit { putBoolean(K_N_ASKED, true) }

    private fun decodeBudgets(raw: String): Map<String, Long> =
        raw.split("\n").mapNotNull { line ->
            val parts = line.split("\t")
            if (parts.size == 2) parts[1].toLongOrNull()?.let { parts[0] to it } else null
        }.filter { it.second > 0 }.toMap()

    /** Guarda todos los presupuestos (0 o ausente = sin presupuesto). */
    fun setBudgets(budgets: Map<String, Long>) = edit {
        putString(K_BUDGETS, budgets.filter { it.value > 0 }.entries.joinToString("\n") { "${it.key}\t${it.value}" })
    }

    fun setExtras(gratiOn: Boolean, gratiCents: Long, ctsOn: Boolean, ctsCents: Long) = edit {
        putBoolean(K_GRATI_ON, gratiOn)
        putLong(K_GRATI, gratiCents)
        putBoolean(K_CTS_ON, ctsOn)
        putLong(K_CTS, ctsCents)
    }

    fun markExtraDone(key: String) = edit { putStringSet(K_EXTRAS_DONE, _state.value.extrasDone + key) }

    fun dismissEmergency() = edit { putBoolean(K_EMERGENCY_DISMISSED, true) }

    fun setStreak(streak: Int) = edit { putInt(K_STREAK, streak) }

    fun setLastClosedMonth(yyyymm: Int) = edit { putInt(K_LAST_CLOSED, yyyymm) }

    /** Null = volver a preguntar siempre en el próximo cierre de mes (ver [PeriodCloseSheet]). */
    fun setSurplusSplitPreference(pref: String?) = edit {
        if (pref == null) remove(K_SURPLUS_PREF) else putString(K_SURPLUS_PREF, pref)
    }

    fun setShowDaily(on: Boolean) = edit { putBoolean(K_SHOW_DAILY, on) }

    fun markIntroSeen() = edit { putBoolean(K_INTRO_SEEN, true) }

    fun snoozeClose(untilEpochDay: Long) = edit { putLong(K_CLOSE_SNOOZE, untilEpochDay) }

    fun setStreakFreezes(count: Int) = edit { putInt(K_STREAK_FREEZES, count.coerceIn(0, 2)) }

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

    /** Termina la bienvenida: nombre, perfil y (si tiene sueldo) monto y calendario de pago. */
    fun completeOnboarding(name: String, profile: Profile, salaryCents: Long, schedule: Pair<ScheduleType, Long>?) {
        val (defType, defValue) = Profiles.defaultSchedule(profile)
        edit {
            putString(K_NAME, name.trim())
            putString(K_PROFILE, profile.name)
            putLong(K_SALARY, salaryCents)
            if (schedule != null) {
                putString(K_SCHEDULE_TYPE, schedule.first.name)
                putLong(K_SCHEDULE_VALUE, schedule.second)
                putBoolean(K_SCHEDULE_SET, true)
            } else if (!sp.getBoolean(K_SCHEDULE_SET, false)) {
                putString(K_SCHEDULE_TYPE, defType.name)
                putLong(K_SCHEDULE_VALUE, defValue)
            }
        }
    }

    fun setName(name: String) = edit { putString(K_NAME, name.trim()) }

    fun setSalary(cents: Long) = edit { putLong(K_SALARY, cents) }

    fun dismissSalary(paydayEpochDay: Long) = edit { putLong(K_SALARY_DISMISSED, paydayEpochDay) }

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
        const val K_NAME = "user_name"
        const val K_SALARY = "salary_cents"
        const val K_SALARY_DISMISSED = "salary_dismissed_day"
        const val K_PROFILE = "profile"
        const val K_SCHEDULE_TYPE = "schedule_type"
        const val K_SCHEDULE_VALUE = "schedule_value"
        const val K_BALANCES_SET = "balances_set"
        const val K_SCHEDULE_SET = "schedule_set"
        const val K_FIRST_STEPS = "first_steps_dismissed"
        const val K_FIXED = "fixed_pending_cents"
        const val K_ROADMAP = "roadmap_checked"
        const val K_IDEAS = "ideas"
        const val K_BUDGETS = "budgets"
        const val K_GRATI_ON = "grati_on"
        const val K_GRATI = "grati_cents"
        const val K_CTS_ON = "cts_on"
        const val K_CTS = "cts_cents"
        const val K_EXTRAS_DONE = "extras_done"
        const val K_EMERGENCY_DISMISSED = "emergency_dismissed"
        const val K_QUIZ = "quiz_answers"
        const val K_EXP_ORDER = "expense_order"
        const val K_INC_ORDER = "income_order"
        const val K_N_MORNING = "notif_morning"
        const val K_N_MORNING_H = "notif_morning_hour"
        const val K_N_NIGHT = "notif_night"
        const val K_N_NIGHT_H = "notif_night_hour"
        const val K_N_PAY = "notif_payments"
        const val K_N_ASKED = "notif_asked"
        const val K_STREAK = "envelope_streak"
        const val K_LAST_CLOSED = "envelope_last_closed_month"
        const val K_SURPLUS_PREF = "surplus_split_preference"
        const val K_STREAK_FREEZES = "streak_freezes_available"
        const val K_SHOW_DAILY = "show_daily"
        const val K_INTRO_SEEN = "intro_seen"
        const val K_CLOSE_SNOOZE = "close_snoozed_until"
        const val IDEA_SEPARATOR = "\n"
    }
}
