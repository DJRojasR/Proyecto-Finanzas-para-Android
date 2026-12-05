package pe.platadiaria.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import pe.platadiaria.data.Profile
import pe.platadiaria.data.ScheduleType
import pe.platadiaria.domain.Money
import pe.platadiaria.domain.Profiles
import pe.platadiaria.domain.QOption
import pe.platadiaria.domain.QType
import pe.platadiaria.domain.Question
import pe.platadiaria.domain.QuizResult
import pe.platadiaria.domain.Questionnaire
import pe.platadiaria.ui.ConfettiBurst
import pe.platadiaria.ui.DayOfMonthPicker
import pe.platadiaria.ui.MoneyField
import pe.platadiaria.ui.PrimaryButton
import pe.platadiaria.ui.ProgressBar
import pe.platadiaria.ui.entrance
import pe.platadiaria.ui.fieldColors
import pe.platadiaria.ui.pressScale
import pe.platadiaria.ui.rememberEntranceState
import pe.platadiaria.ui.soles
import pe.platadiaria.ui.theme.Borde
import pe.platadiaria.ui.theme.FondoDegradado
import pe.platadiaria.ui.theme.Morado
import pe.platadiaria.ui.theme.MoradoSuave
import pe.platadiaria.ui.theme.Tarjeta
import pe.platadiaria.ui.theme.Texto
import pe.platadiaria.ui.theme.TextoSuave
import pe.platadiaria.ui.theme.Verde

/**
 * Cuestionario de bienvenida (también se puede volver a hacer desde Ajustes).
 * Casi todo se responde tocando botones; al elegir una opción avanza solo.
 * Las preguntas cambian según seas estudiante, trabajador o independiente.
 */
@Composable
fun QuizScreen(
    initial: Map<String, String>,
    editing: Boolean,
    onFinish: (Map<String, String>) -> Unit,
    onClose: (() -> Unit)?,
) {
    val answers = remember { mutableStateMapOf<String, String>().apply { putAll(initial) } }
    var index by remember { mutableIntStateOf(0) }
    var forward by remember { mutableStateOf(true) }
    val scope = rememberCoroutineScope()

    val steps = Questionnaire.steps(answers)
    val current = steps[index.coerceIn(0, steps.lastIndex)]

    fun next(delayMs: Long = 0) {
        scope.launch {
            if (delayMs > 0) delay(delayMs)
            forward = true
            index = (index + 1).coerceAtMost(Questionnaire.steps(answers).lastIndex)
        }
    }
    fun back() {
        forward = false
        index = (index - 1).coerceAtLeast(0)
    }

    val progress by animateFloatAsState(
        if (steps.size <= 1) 0f else index.toFloat() / (steps.size - 1),
        tween(400),
        label = "quizProgress",
    )

    Column(
        Modifier
            .fillMaxSize()
            .background(FondoDegradado)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 20.dp, vertical = 12.dp),
    ) {
        // Barra superior: atrás / cerrar, progreso
        Row(verticalAlignment = Alignment.CenterVertically) {
            when {
                index > 0 -> IconButton(onClick = { back() }) { Icon(Icons.Rounded.ArrowBack, contentDescription = "Atrás") }
                onClose != null -> IconButton(onClick = onClose) { Icon(Icons.Rounded.Close, contentDescription = "Cerrar") }
                else -> Spacer(Modifier.width(48.dp))
            }
            ProgressBar(progress, Modifier.weight(1f), height = 10.dp)
            Spacer(Modifier.width(12.dp))
            Text("${index + 1}/${steps.size}", style = MaterialTheme.typography.labelMedium, color = TextoSuave)
        }
        Spacer(Modifier.height(12.dp))

        AnimatedContent(
            targetState = current,
            transitionSpec = {
                (slideInHorizontally(tween(320)) { w -> if (forward) w / 2 else -w / 2 } + fadeIn(tween(260)))
                    .togetherWith(slideOutHorizontally(tween(240)) { w -> if (forward) -w / 3 else w / 3 } + fadeOut(tween(160)))
            },
            modifier = Modifier.weight(1f),
            label = "quizStep",
        ) { q ->
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                QuestionHeader(q)
                Spacer(Modifier.height(20.dp))
                when (q.type) {
                    QType.TEXT -> NameInput(answers[q.key].orEmpty(), { answers[q.key] = it }, onDone = { next() })
                    QType.SINGLE -> SingleChoice(q, answers[q.key]) { answers[q.key] = it; next(280) }
                    QType.MULTI -> MultiChoice(q, answers[q.key].orEmpty()) { answers[q.key] = it }
                    QType.AMOUNT -> AmountChoice(q, answers[q.key]) { value, auto -> answers[q.key] = value; if (auto) next(280) }
                    QType.WEEKDAY -> WeekdayChoice(answers[q.key]?.toIntOrNull()) { answers[q.key] = it.toString(); next(280) }
                    QType.DAY_MONTH -> DayOfMonthPicker(
                        day = answers[q.key]?.toIntOrNull() ?: java.time.LocalDate.now().dayOfMonth,
                        onDay = { answers[q.key] = it.toString() },
                    )
                    QType.BUDGET -> BudgetChoice(q, answers)
                    QType.SUMMARY -> Summary(Questionnaire.build(answers))
                }
            }
        }

        // Botón de abajo (solo en preguntas que no avanzan solas)
        val needsButton = current.type in setOf(QType.TEXT, QType.MULTI, QType.AMOUNT, QType.DAY_MONTH, QType.BUDGET, QType.SUMMARY)
        AnimatedVisibility(visible = needsButton) {
            Column {
                Spacer(Modifier.height(10.dp))
                val isLast = current.type == QType.SUMMARY
                PrimaryButton(
                    text = when {
                        isLast && editing -> "Guardar cambios"
                        isLast -> "¡Empezar! 🚀"
                        else -> "Continuar"
                    },
                    enabled = Questionnaire.isAnswered(current, answers) ||
                        (current.type == QType.DAY_MONTH),
                    onClick = {
                        if (current.type == QType.DAY_MONTH && answers[current.key].isNullOrBlank()) {
                            answers[current.key] = java.time.LocalDate.now().dayOfMonth.toString()
                        }
                        if (isLast) onFinish(answers.toMap()) else next()
                    },
                )
                if (current.type == QType.TEXT) {
                    TextButton(onClick = { answers[current.key] = ""; next() }, modifier = Modifier.fillMaxWidth()) {
                        Text("Prefiero no decirlo", color = TextoSuave)
                    }
                }
            }
        }
    }
}

/** Emoji grande con un "pop" + título y subtítulo. */
@Composable
private fun QuestionHeader(q: Question) {
    val pop = remember(q.key) { Animatable(0.3f) }
    LaunchedEffect(q.key) { pop.animateTo(1f, spring(dampingRatio = 0.4f, stiffness = 220f)) }
    Box(
        Modifier
            .graphicsLayer { scaleX = pop.value; scaleY = pop.value }
            .size(72.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(Tarjeta),
        contentAlignment = Alignment.Center,
    ) {
        Text(q.emoji, fontSize = 38.sp)
    }
    Spacer(Modifier.height(16.dp))
    Text(q.title, style = MaterialTheme.typography.headlineSmall)
    if (q.subtitle.isNotBlank()) {
        Spacer(Modifier.height(6.dp))
        Text(q.subtitle, style = MaterialTheme.typography.bodyMedium, color = TextoSuave)
    }
}

@Composable
private fun NameInput(value: String, onValue: (String) -> Unit, onDone: () -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = { if (it.length <= 24) onValue(it) },
        placeholder = { Text("Tu nombre", color = TextoSuave, fontSize = 22.sp) },
        singleLine = true,
        textStyle = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.SemiBold),
        shape = RoundedCornerShape(18.dp),
        colors = fieldColors(),
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
        keyboardActions = KeyboardActions(onNext = { onDone() }),
        modifier = Modifier.fillMaxWidth(),
    )
}

/** Opción grande con emoji, texto y una pista; se marca con borde morado y check. */
@Composable
private fun OptionCard(option: QOption, selected: Boolean, modifier: Modifier = Modifier, compact: Boolean = false, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val bg by animateColorAsState(if (selected) MoradoSuave else Tarjeta, tween(200), label = "optBg")
    val shape = RoundedCornerShape(20.dp)
    Row(
        modifier
            .pressScale(interaction, pressedScale = 0.95f)
            .fillMaxWidth()
            .clip(shape)
            .background(bg)
            .border(if (selected) 2.dp else 1.dp, if (selected) Morado else Borde, shape)
            .clickable(interactionSource = interaction, indication = LocalIndication.current, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = if (compact) 12.dp else 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (option.emoji.isNotBlank()) {
            Text(option.emoji, fontSize = if (compact) 22.sp else 28.sp)
            Spacer(Modifier.width(12.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(option.label, style = if (compact) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium, color = Texto)
            if (option.hint.isNotBlank()) Text(option.hint, style = MaterialTheme.typography.bodySmall)
        }
        AnimatedVisibility(visible = selected) {
            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = Morado)
        }
    }
}

@Composable
private fun SingleChoice(q: Question, selected: String?, onPick: (String) -> Unit) {
    val enter = rememberEntranceState()
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        q.options.forEachIndexed { i, o ->
            OptionCard(o, selected == o.value, Modifier.entrance(enter, i)) { onPick(o.value) }
        }
    }
}

/** Varias opciones en 2 columnas. "Ninguno" deja solo esa. */
@Composable
private fun MultiChoice(q: Question, raw: String, onChange: (String) -> Unit) {
    val enter = rememberEntranceState()
    val selected = raw.split(",").filter { it.isNotBlank() }.toSet()
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        q.options.chunked(2).forEachIndexed { r, row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.entrance(enter, r)) {
                row.forEach { o ->
                    OptionCard(o, o.value in selected, Modifier.weight(1f), compact = true) {
                        val next = when {
                            o.value == "ninguno" -> setOf("ninguno")
                            o.value in selected -> selected - o.value
                            else -> selected - "ninguno" + o.value
                        }
                        onChange(q.options.map { it.value }.filter { it in next }.joinToString(","))
                    }
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
        Text("Toca todas las que quieras", style = MaterialTheme.typography.bodySmall)
    }
}

/** Montos rápidos en 3 columnas + "Otro monto". */
@Composable
private fun AmountChoice(q: Question, selected: String?, onPick: (String, Boolean) -> Unit) {
    val enter = rememberEntranceState()
    val presetValues = q.options.map { it.value }
    var other by remember { mutableStateOf(selected != null && selected !in presetValues) }
    var otherText by remember { mutableStateOf(if (selected != null && selected !in presetValues) Money.toInput(selected.toLongOrNull() ?: 0L) else "") }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        q.options.chunked(3).forEachIndexed { r, row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.entrance(enter, r)) {
                row.forEach { o ->
                    val sel = !other && selected == o.value
                    val interaction = remember { MutableInteractionSource() }
                    val bg by animateColorAsState(if (sel) Morado else Tarjeta, tween(200), label = "amtBg")
                    Box(
                        Modifier
                            .weight(1f)
                            .pressScale(interaction, pressedScale = 0.92f)
                            .height(64.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(bg)
                            .border(1.dp, if (sel) Morado else Borde, RoundedCornerShape(18.dp))
                            .clickable(interactionSource = interaction, indication = LocalIndication.current) {
                                other = false
                                onPick(o.value, true)
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(o.label, style = MaterialTheme.typography.titleMedium, color = if (sel) Color.White else Texto)
                    }
                }
                repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
        OptionCard(QOption("otro", "Otro monto", "✏️"), other, Modifier.entrance(enter, 3), compact = true) { other = true }
        AnimatedVisibility(visible = other) {
            MoneyField(
                value = otherText,
                onValueChange = {
                    otherText = it
                    Money.parseCents(it)?.takeIf { c -> c > 0 }?.let { c -> onPick(c.toString(), false) }
                },
                label = "Escribe el monto",
            )
        }
    }
}

/** Un campo de monto por cada categoría: el usuario asigna lo que quiere, no se adivina nada. */
@Composable
private fun BudgetChoice(q: Question, answers: MutableMap<String, String>) {
    val enter = rememberEntranceState()
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        q.options.forEachIndexed { i, o ->
            val key = Questionnaire.budgetKey(o.value)
            var text by remember(key) { mutableStateOf(answers[key]?.toLongOrNull()?.takeIf { it > 0 }?.let { Money.toInput(it) } ?: "") }
            Column(Modifier.entrance(enter, i)) {
                MoneyField(
                    value = text,
                    onValueChange = { v ->
                        text = v
                        val cents = Money.parseCents(v)
                        if (cents != null) answers[key] = cents.toString() else answers.remove(key)
                    },
                    label = "${o.emoji} ${o.label}".trim(),
                )
            }
        }
        Text("Puedes dejarlo en S/ 0 y repartirlo después en Sobres.", style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun WeekdayChoice(selected: Int?, onPick: (Int) -> Unit) {
    val names = listOf("Lunes", "Martes", "Miércoles", "Jueves", "Viernes", "Sábado", "Domingo")
    val enter = rememberEntranceState()
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        names.chunked(2).forEachIndexed { r, row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.entrance(enter, r)) {
                row.forEach { n ->
                    val d = names.indexOf(n) + 1
                    OptionCard(QOption(d.toString(), n, ""), selected == d, Modifier.weight(1f), compact = true) { onPick(d) }
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

/** Resumen final: cada cosa configurada aparece con un check, una tras otra, y cae confeti. */
@Composable
private fun Summary(r: QuizResult) {
    val enter = rememberEntranceState()
    var confetti by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) { delay(350); confetti = 1 }

    val weekDays = listOf("lunes", "martes", "miércoles", "jueves", "viernes", "sábado", "domingo")
    val lines = buildList {
        add("👤 ${if (r.name.isBlank()) "Perfil" else r.name}: ${Profiles.shortName(r.profile)}")
        add(
            "📅 Tu plata llega " + when (r.scheduleType) {
                ScheduleType.WEEKLY -> "cada ${weekDays[(r.scheduleValue.toInt() - 1).coerceIn(0, 6)]}"
                ScheduleType.BIWEEKLY -> "cada quincena (15 y fin de mes)"
                ScheduleType.MONTHLY -> "cada mes el día ${r.scheduleValue}"
                ScheduleType.DATE -> "en la fecha que elegiste"
                ScheduleType.NONE -> "sin fecha fija: reparto tu plata hasta fin de mes"
            },
        )
        if (r.incomeCents > 0) {
            add("💰 Recibes ≈ ${soles(r.incomeCents)}" + if (r.scheduleType == ScheduleType.NONE) " al mes" else " cada vez")
        }
        if (r.budgets.isNotEmpty()) {
            add("🍛 Asignaste: " + r.budgets.entries.joinToString(" · ") { (cat, cents) -> "${cat.lowercase()} ${soles(cents)}" } + " al mes")
        }
        if (r.initialSavingsCents > 0) add("🐷 Ya tienes ${soles(r.initialSavingsCents)} ahorrados: los guardo en tu ahorro general")
        r.goal?.let { add("🎯 Meta: ${it.name} (${soles(it.targetCents)})") }
        if (r.emergency) add("🛡️ Fondo de emergencia de ${r.emergencyMonths} meses de gastos")
        if (r.gratiOn || r.ctsOn) add("🎁 Te aviso de tu " + listOfNotNull("gratificación".takeIf { r.gratiOn }, "CTS".takeIf { r.ctsOn }).joinToString(" y "))
        r.cardPreset?.let { add("💳 Agrego tu tarjeta de crédito (pon su día de pago en Billeteras)") }
        if (r.fixedSuggestions.isNotEmpty()) add("🧾 En Pagos fijos pon el monto de: ${r.fixedSuggestions.joinToString(", ")}")
        if (r.expenseOrder.isNotEmpty()) add("⭐ Primero verás: ${r.expenseOrder.joinToString(", ")}")
    }

    Box {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            lines.forEachIndexed { i, line ->
                Row(
                    Modifier
                        .entrance(enter, i)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Tarjeta)
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(line, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    Spacer(Modifier.width(8.dp))
                    Box(Modifier.size(24.dp).clip(CircleShape).background(Verde), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
        ConfettiBurst(confetti, Modifier.matchParentSize())
    }
}
