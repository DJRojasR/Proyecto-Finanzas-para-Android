package pe.platadiaria.domain

import pe.platadiaria.data.Profile
import pe.platadiaria.data.ScheduleType

/** Tipo de pregunta: cómo se responde en pantalla. */
enum class QType {
    /** Escribir (solo el nombre). */
    TEXT,
    /** Un botón grande; al tocarlo avanza solo. */
    SINGLE,
    /** Varios chips; luego "Continuar". */
    MULTI,
    /** Montos rápidos (S/ 50, 100…) o "Otro". */
    AMOUNT,
    /** Día de la semana (L…D). */
    WEEKDAY,
    /** Día del mes en un calendario. */
    DAY_MONTH,
    /** Resumen final de lo que se armó. */
    SUMMARY,
}

data class QOption(val value: String, val label: String, val emoji: String = "", val hint: String = "")

data class Question(
    val key: String,
    val type: QType,
    val emoji: String,
    val title: String,
    val subtitle: String = "",
    val options: List<QOption> = emptyList(),
)

/** Meta sugerida por el cuestionario. */
data class QuizGoal(val iconKey: String, val name: String, val targetCents: Long)

/** Todo lo que la app configura con las respuestas. */
data class QuizResult(
    val name: String,
    val profile: Profile,
    val scheduleType: ScheduleType,
    val scheduleValue: Long,
    /** Plata que recibe en cada pago (o al mes si es irregular). */
    val incomeCents: Long,
    val gratiOn: Boolean,
    val ctsOn: Boolean,
    val expenseOrder: List<String>,
    val incomeOrder: List<String>,
    val plan: List<PlanItem>,
    val goal: QuizGoal?,
    val emergency: Boolean,
    val emergencyMonths: Int,
    /** Clave del banco de la tarjeta de crédito, si usa una. */
    val cardPreset: String?,
    /** Pagos fijos que dijo tener (para sugerirlos en "Pagos fijos"). */
    val fixedSuggestions: List<String>,
)

/**
 * Cuestionario de bienvenida, distinto para cada tipo de persona.
 * Las respuestas se guardan como texto (clave → valor; en MULTI, valores separados por coma)
 * para poder volver a responderlo desde Ajustes con todo ya marcado.
 */
object Questionnaire {

    const val SUMMARY_KEY = "resumen"

    // ---------------- Preguntas comunes ----------------

    private val qName = Question("nombre", QType.TEXT, "👋", "¡Hola! ¿Cómo te llamas?", "Así te saludo cada día.")

    private val qWho = Question(
        "perfil", QType.SINGLE, "✨", "¿Qué te describe mejor?", "Cada uno tiene sus propias preguntas.",
        listOf(
            QOption(Profile.ESTUDIANTE.name, "Estudiante", "🎓", "Estudio; me dan plata o hago cachuelos"),
            QOption(Profile.SUELDO.name, "Trabajador", "💼", "Tengo sueldo fijo"),
            QOption(Profile.INDEPENDIENTE.name, "Independiente", "🧑‍💻", "Freelance, negocio o ventas"),
        ),
    )

    private fun qDays(key: String, title: String) = Question(
        key, QType.SINGLE, "📅", title, "",
        listOf(
            QOption("3", "3 días", "3️⃣"),
            QOption("4", "4 días", "4️⃣"),
            QOption("5", "5 días", "5️⃣", "lunes a viernes"),
            QOption("6", "6 días", "6️⃣", "lunes a sábado"),
            QOption("7", "Todos los días", "7️⃣"),
        ),
    )

    private fun qTransport(key: String, title: String, homeLabel: String) = Question(
        key, QType.SINGLE, "🚌", title, "Así calculo tus pasajes del día.",
        listOf(
            QOption("bus", "Combi o bus", "🚌", "≈ S/ 4 al día"),
            QOption("metro", "Metropolitano o tren", "🚇", "≈ S/ 6 al día"),
            QOption("taxi", "Taxi o app", "🚕", "≈ S/ 20 al día"),
            QOption("camino", "Camino o bici", "🚶", "S/ 0"),
            QOption("casa", homeLabel, "🏠", "S/ 0"),
        ),
    )

    private fun qLunch(key: String) = Question(
        key, QType.SINGLE, "🍱", "¿Dónde almuerzas esos días?", "Así calculo tu comida del día.",
        listOf(
            QOption("menu", "Compro menú", "🍛", "≈ S/ 12 al día"),
            QOption("mixto", "Llevo y a veces compro", "🥪", "≈ S/ 5 al día"),
            QOption("casa", "En casa", "🏠", "S/ 0"),
        ),
    )

    private fun qSpend(key: String, cats: List<String>) = Question(
        key, QType.MULTI, "💸", "¿En qué se te va más la plata?", "Elige las que quieras: aparecerán primero.",
        cats.map { QOption(it, it, emojiFor(it)) },
    )

    private fun qAmount(key: String, title: String, subtitle: String, values: List<Int>) = Question(
        key, QType.AMOUNT, "💰", title, subtitle,
        values.map { QOption((it * 100L).toString(), "S/ ${String.format(java.util.Locale.US, "%,d", it)}") },
    )

    private fun qEmergency(key: String, title: String) = Question(
        key, QType.SINGLE, "🛡️", title, "Te puedo ayudar a armar un fondo para imprevistos.",
        listOf(
            QOption("si", "Sí, suficiente", "😎"),
            QOption("poco", "Un poco", "🙂"),
            QOption("no", "Nada aún", "😅"),
        ),
    )

    fun emojiFor(category: String): String = when (category) {
        "Comida" -> "🍔"; "Transporte" -> "🚌"; "Delivery" -> "🛵"; "Estudios" -> "📚"
        "Entretenimiento" -> "🎮"; "Personal" -> "👕"; "Servicios" -> "📶"; "Viajes" -> "✈️"
        "Alquiler" -> "🏠"; "Salud" -> "💊"; "Casa y familia" -> "🛒"; "Trabajo" -> "🧰"
        "Padres" -> "👨‍👩‍👧"; "Familia" -> "👵"; "Cachuelo" -> "🔧"; "Propina" -> "🪙"
        "Ventas" -> "🏪"; "Sueldo" -> "💵"; "Clientes" -> "🤝"; "Bonos" -> "🏆"
        else -> "•"
    }

    /** Lista de preguntas según lo respondido hasta ahora (cambia al elegir perfil o frecuencia). */
    fun steps(a: Map<String, String>): List<Question> {
        val list = mutableListOf(qName, qWho)
        when (a[qWho.key]) {
            Profile.ESTUDIANTE.name -> {
                list += Question(
                    "e_fuentes", QType.MULTI, "🤲", "¿De dónde sale tu plata?", "Puedes elegir varias.",
                    listOf(
                        QOption("Padres", "Mis papás", "👨‍👩‍👧"),
                        QOption("Familia", "Otros familiares", "👵"),
                        QOption("Cachuelo", "Cachuelos", "🔧"),
                        QOption("Propina", "Propinas", "🪙"),
                        QOption("Ventas", "Vendo cosas", "🏪"),
                        QOption("Sueldo", "Trabajo de medio tiempo", "💵"),
                    ),
                )
                list += Question(
                    "e_frecuencia", QType.SINGLE, "⏰", "¿Cada cuánto te llega esa plata?", "",
                    listOf(
                        QOption("semana", "Cada semana", "📆"),
                        QOption("mes", "Cada mes", "🗓️"),
                        QOption("irregular", "Cuando lo necesito", "🤷", "sin fecha fija"),
                    ),
                )
                when (a["e_frecuencia"]) {
                    "semana" -> list += Question("e_dia", QType.WEEKDAY, "📆", "¿Qué día de la semana?")
                    "mes" -> list += Question("e_dia", QType.DAY_MONTH, "🗓️", "¿Qué día del mes?", "Tócalo en el calendario.")
                }
                list += when (a["e_frecuencia"]) {
                    "semana" -> qAmount("e_monto", "¿Cuánto te dan a la semana?", "Más o menos.", listOf(20, 30, 50, 80, 100, 150))
                    "mes" -> qAmount("e_monto", "¿Cuánto te dan al mes?", "Más o menos.", listOf(100, 200, 300, 500, 800, 1000))
                    else -> qAmount("e_monto", "¿Cuánto recibes en un mes?", "Más o menos, sumando todo.", listOf(100, 200, 300, 500, 800, 1000))
                }
                list += qDays("e_dias", "¿Cuántos días a la semana sales a clases?")
                list += qTransport("e_transporte", "¿Cómo vas a clases?", "Clases virtuales")
                list += qLunch("e_almuerzo")
                list += qSpend("e_gastos", listOf("Comida", "Transporte", "Delivery", "Estudios", "Entretenimiento", "Personal", "Servicios", "Viajes"))
                list += Question(
                    "e_meta", QType.SINGLE, "🎯", "¿Para qué te gustaría ahorrar?", "Creo tu primera meta.",
                    listOf(
                        QOption("laptop", "Laptop", "💻", "S/ 2,500"),
                        QOption("celular", "Celular", "📱", "S/ 1,200"),
                        QOption("viaje", "Un viaje", "✈️", "S/ 800"),
                        QOption("estudios", "Cursos o estudios", "📚", "S/ 1,000"),
                        QOption("emergencia", "Emergencias", "🛡️"),
                        QOption("ninguna", "Todavía no sé", "🤷"),
                    ),
                )
            }

            Profile.SUELDO.name -> {
                list += Question(
                    "t_frecuencia", QType.SINGLE, "⏰", "¿Cada cuánto te pagan?", "",
                    listOf(
                        QOption("quincena", "Quincenal", "📆", "el 15 y fin de mes"),
                        QOption("mes", "Mensual", "🗓️"),
                        QOption("semana", "Semanal", "📅"),
                    ),
                )
                when (a["t_frecuencia"]) {
                    "mes" -> list += Question("t_dia", QType.DAY_MONTH, "🗓️", "¿Qué día te pagan?", "Tócalo en el calendario.")
                    "semana" -> list += Question("t_dia", QType.WEEKDAY, "📅", "¿Qué día te pagan?")
                }
                list += qAmount(
                    "t_monto", "¿Cuánto recibes en cada pago?", "Lo que te depositan, más o menos.",
                    if (a["t_frecuencia"] == "semana") listOf(200, 300, 400, 500, 700, 1000) else listOf(500, 1000, 1500, 2000, 3000, 5000),
                )
                list += Question(
                    "t_extras", QType.MULTI, "🎁", "¿Recibes alguno de estos?", "Te aviso en su mes y te ayudo a repartirlo.",
                    listOf(
                        QOption("grati", "Gratificación", "🎁", "julio y diciembre"),
                        QOption("cts", "CTS", "🏦", "mayo y noviembre"),
                        QOption("ninguno", "Ninguno", "➖"),
                    ),
                )
                list += qDays("t_dias", "¿Cuántos días a la semana vas a trabajar?")
                list += qTransport("t_transporte", "¿Cómo vas al trabajo?", "Trabajo desde casa")
                list += qLunch("t_almuerzo")
                list += Question(
                    "t_fijos", QType.MULTI, "🧾", "¿Qué pagas todos los meses?", "Luego les pones el monto en Pagos fijos.",
                    listOf(
                        QOption("Alquiler", "Alquiler", "🏠"),
                        QOption("Luz", "Luz", "💡"),
                        QOption("Agua", "Agua", "🚰"),
                        QOption("Internet", "Internet", "📶"),
                        QOption("Celular", "Plan de celular", "📱"),
                        QOption("Streaming", "Netflix / Spotify", "🎬"),
                        QOption("Préstamo", "Cuota de préstamo", "🏦"),
                        QOption("Gimnasio", "Gimnasio", "🏋️"),
                    ),
                )
                list += Question(
                    "t_tarjeta", QType.SINGLE, "💳", "¿Usas tarjeta de crédito?", "La agrego a tus billeteras.",
                    listOf(
                        QOption("no", "No uso", "🙅"),
                        QOption("bcp", "BCP", "💳"),
                        QOption("interbank", "Interbank", "💳"),
                        QOption("bbva", "BBVA", "💳"),
                        QOption("scotiabank", "Scotiabank", "💳"),
                        QOption("custom", "Otra", "💳"),
                    ),
                )
                list += qEmergency("t_emergencia", "¿Tienes plata guardada para emergencias?")
            }

            Profile.INDEPENDIENTE.name -> {
                list += Question(
                    "i_fuentes", QType.MULTI, "🤝", "¿Cómo ganas tu plata?", "Puedes elegir varias.",
                    listOf(
                        QOption("Clientes", "Clientes / proyectos", "🤝"),
                        QOption("Ventas", "Ventas", "🏪"),
                        QOption("Cachuelo", "Cachuelos", "🔧"),
                        QOption("Otros ingresos", "Otro", "➕"),
                    ),
                )
                list += Question(
                    "i_estabilidad", QType.SINGLE, "📈", "¿Cómo son tus ingresos?", "",
                    listOf(
                        QOption("parecidos", "Parecidos cada mes", "📊", "suelen llegar en fecha"),
                        QOption("varian", "Varían mucho", "🎢", "sin fecha fija"),
                    ),
                )
                if (a["i_estabilidad"] == "parecidos") {
                    list += Question("i_dia", QType.DAY_MONTH, "🗓️", "¿Qué día del mes te suele llegar?", "Tócalo en el calendario.")
                }
                list += qAmount("i_monto", "¿Cuánto ganas en un mes normal?", "Más o menos.", listOf(500, 1000, 1500, 2500, 4000, 6000))
                list += qDays("i_dias", "¿Cuántos días a la semana sales a trabajar?")
                list += Question(
                    "i_lugar", QType.SINGLE, "📍", "¿Dónde trabajas?", "Así calculo tus pasajes.",
                    listOf(
                        QOption("casa", "Desde casa", "🏠", "S/ 0"),
                        QOption("oficina", "Coworking u oficina", "🏢", "≈ S/ 8 al día"),
                        QOption("cliente", "Voy donde mis clientes", "🚗", "≈ S/ 15 al día"),
                    ),
                )
                list += qLunch("i_almuerzo")
                list += qSpend("i_gastos", listOf("Comida", "Transporte", "Trabajo", "Servicios", "Alquiler", "Salud", "Entretenimiento", "Viajes"))
                list += qEmergency("i_colchon", "¿Tienes un colchón para los meses flojos?")
            }
        }
        if (a[qWho.key] != null) {
            list += Question(SUMMARY_KEY, QType.SUMMARY, "🎉", "¡Listo! Esto armé para ti", "Todo se puede cambiar después en Ajustes.")
        }
        return list
    }

    private fun multi(a: Map<String, String>, key: String): List<String> =
        a[key].orEmpty().split(",").map { it.trim() }.filter { it.isNotEmpty() }

    private fun transportCents(v: String?): Long = when (v) {
        "bus" -> 400; "metro" -> 600; "taxi" -> 2000; "oficina" -> 800; "cliente" -> 1500
        else -> 0
    }

    private fun lunchCents(v: String?): Long = when (v) {
        "menu" -> 1200; "mixto" -> 500
        else -> 0
    }

    /** Convierte las respuestas en la configuración de la app. */
    fun build(a: Map<String, String>): QuizResult {
        val profile = runCatching { Profile.valueOf(a[qWho.key] ?: "") }.getOrDefault(Profile.ESTUDIANTE)
        val p = when (profile) {
            Profile.ESTUDIANTE -> "e"
            Profile.SUELDO -> "t"
            Profile.INDEPENDIENTE -> "i"
        }
        val day = a["${p}_dia"]?.toLongOrNull()

        val (type, value) = when (profile) {
            Profile.ESTUDIANTE -> when (a["e_frecuencia"]) {
                "semana" -> ScheduleType.WEEKLY to (day ?: 5L)
                "mes" -> ScheduleType.MONTHLY to (day ?: 30L)
                else -> ScheduleType.NONE to 0L
            }
            Profile.SUELDO -> when (a["t_frecuencia"]) {
                "mes" -> ScheduleType.MONTHLY to (day ?: 30L)
                "semana" -> ScheduleType.WEEKLY to (day ?: 5L)
                else -> ScheduleType.BIWEEKLY to 0L
            }
            Profile.INDEPENDIENTE ->
                if (a["i_estabilidad"] == "parecidos") ScheduleType.MONTHLY to (day ?: 30L) else ScheduleType.NONE to 0L
        }

        val days = a["${p}_dias"]?.toIntOrNull()?.coerceIn(1, 7) ?: 5
        val transport = transportCents(a[if (profile == Profile.INDEPENDIENTE) "i_lugar" else "${p}_transporte"])
        val lunch = lunchCents(a["${p}_almuerzo"])
        val plan = buildList {
            if (lunch > 0) add(PlanItem("Comida", lunch, PlanFreq.DIA, days))
            if (transport > 0) add(PlanItem("Transporte", transport, PlanFreq.DIA, days))
        }

        val goal = when (a["e_meta"]) {
            "laptop" -> QuizGoal("laptop", "Laptop", 250_000)
            "celular" -> QuizGoal("celular", "Celular", 120_000)
            "viaje" -> QuizGoal("viaje", "Viaje", 80_000)
            "estudios" -> QuizGoal("estudios", "Cursos y estudios", 100_000)
            else -> null
        }
        val emergencyAnswer = a["t_emergencia"] ?: a["i_colchon"]
        val emergency = a["e_meta"] == "emergencia" || emergencyAnswer == "no" || emergencyAnswer == "poco"

        val extras = multi(a, "t_extras")
        val card = a["t_tarjeta"]?.takeIf { it != "no" }

        return QuizResult(
            name = a[qName.key].orEmpty().trim(),
            profile = profile,
            scheduleType = type,
            scheduleValue = value,
            incomeCents = a["${p}_monto"]?.toLongOrNull() ?: 0L,
            gratiOn = profile == Profile.SUELDO && "grati" in extras,
            ctsOn = profile == Profile.SUELDO && "cts" in extras,
            expenseOrder = multi(a, "${p}_gastos"),
            incomeOrder = when (profile) {
                Profile.ESTUDIANTE -> multi(a, "e_fuentes")
                Profile.INDEPENDIENTE -> multi(a, "i_fuentes")
                Profile.SUELDO -> listOf("Sueldo")
            },
            plan = plan,
            goal = goal,
            emergency = emergency,
            emergencyMonths = if (profile == Profile.INDEPENDIENTE) 6 else 3,
            cardPreset = card,
            fixedSuggestions = multi(a, "t_fijos"),
        )
    }

    /** ¿Ya se puede pasar de esta pregunta? */
    fun isAnswered(q: Question, a: Map<String, String>): Boolean = when (q.type) {
        QType.TEXT, QType.SUMMARY -> true
        QType.MULTI -> multi(a, q.key).isNotEmpty()
        else -> !a[q.key].isNullOrBlank()
    }

    // ---------------- Guardar respuestas ----------------

    fun encode(a: Map<String, String>): String = a.entries.joinToString("\n") { "${it.key}\t${it.value}" }

    fun decode(raw: String): Map<String, String> = raw.split("\n").mapNotNull { line ->
        val i = line.indexOf('\t')
        if (i <= 0) null else line.substring(0, i) to line.substring(i + 1)
    }.toMap()
}
