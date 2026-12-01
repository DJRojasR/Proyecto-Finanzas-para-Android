package pe.platadiaria.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.Switch
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pe.platadiaria.data.Profile
import pe.platadiaria.data.ScheduleType
import pe.platadiaria.domain.Money
import pe.platadiaria.domain.Profiles
import pe.platadiaria.ui.IconTile
import pe.platadiaria.ui.MoneyField
import pe.platadiaria.ui.OnboardingResult
import pe.platadiaria.ui.PrimaryButton
import pe.platadiaria.ui.Styles
import pe.platadiaria.ui.entrance
import pe.platadiaria.ui.fieldColors
import pe.platadiaria.ui.pressScale
import pe.platadiaria.ui.rememberEntranceState
import pe.platadiaria.ui.theme.Borde
import pe.platadiaria.ui.theme.FondoDegradado
import pe.platadiaria.ui.theme.Morado
import pe.platadiaria.ui.theme.MoradoDegradado
import pe.platadiaria.ui.theme.MoradoSuave
import pe.platadiaria.ui.theme.Tarjeta
import pe.platadiaria.ui.theme.TextoSuave

/**
 * Bienvenida en pasos cortos (con animación al pasar de uno a otro):
 *   1. ¿Cómo te llamas?
 *   2. ¿Cómo recibes tu dinero?            → estudiante / sueldo fijo / independiente
 *   3. Solo si tiene sueldo: ¿cuánto recibes y cuándo te pagan?
 * Lo demás (saldos, metas) se pide después, desde Inicio.
 */
private enum class OnbStep { NAME, PROFILE, SALARY }

@Composable
fun OnboardingScreen(onFinish: (OnboardingResult) -> Unit) {
    var step by rememberSaveable { mutableStateOf(OnbStep.NAME) }
    var name by rememberSaveable { mutableStateOf("") }
    var selected by rememberSaveable { mutableStateOf<Profile?>(null) }
    var salary by rememberSaveable { mutableStateOf("") }
    var schedType by rememberSaveable { mutableStateOf(ScheduleType.BIWEEKLY) }
    var schedValue by rememberSaveable { mutableLongStateOf(0L) }
    var gratiOn by rememberSaveable { mutableStateOf(true) }
    var ctsOn by rememberSaveable { mutableStateOf(true) }
    var emergency by rememberSaveable { mutableStateOf(false) }

    val totalSteps = if (selected == Profile.SUELDO) 3 else 2

    fun finish(withSalary: Boolean) {
        val p = selected ?: return
        if (p == Profile.SUELDO && withSalary) {
            onFinish(
                OnboardingResult(
                    name = name,
                    profile = p,
                    salaryCents = Money.parseCents(salary) ?: 0L,
                    schedule = schedType to schedValue,
                    gratiOn = gratiOn,
                    ctsOn = ctsOn,
                    createEmergency = emergency,
                ),
            )
        } else {
            onFinish(OnboardingResult(name = name, profile = p))
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(FondoDegradado)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 24.dp, vertical = 16.dp),
    ) {
        StepDots(current = step.ordinal, total = totalSteps)
        Spacer(Modifier.height(8.dp))

        AnimatedContent(
            targetState = step,
            transitionSpec = {
                val forward = targetState.ordinal > initialState.ordinal
                (slideInHorizontally(tween(350)) { w -> if (forward) w / 2 else -w / 2 } + fadeIn(tween(300)))
                    .togetherWith(slideOutHorizontally(tween(280)) { w -> if (forward) -w / 3 else w / 3 } + fadeOut(tween(200)))
            },
            modifier = Modifier.weight(1f),
            label = "onboarding",
        ) { s ->
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                when (s) {
                    OnbStep.NAME -> NameStep(name, onName = { name = it }, onDone = { if (name.isNotBlank()) step = OnbStep.PROFILE })
                    OnbStep.PROFILE -> ProfileStep(name, selected, onSelect = { selected = it })
                    OnbStep.SALARY -> SalaryStep(
                        salary = salary,
                        onSalary = { salary = it },
                        schedType = schedType,
                        schedValue = schedValue,
                        onSchedule = { t, v -> schedType = t; schedValue = v },
                        gratiOn = gratiOn,
                        onGrati = { gratiOn = it },
                        ctsOn = ctsOn,
                        onCts = { ctsOn = it },
                        emergency = emergency,
                        onEmergency = { emergency = it },
                    )
                }
            }
        }

        // Botones de abajo
        Spacer(Modifier.height(12.dp))
        when (step) {
            OnbStep.NAME -> {
                PrimaryButton("Continuar", enabled = name.isNotBlank(), onClick = { step = OnbStep.PROFILE })
                TextButton(onClick = { name = ""; step = OnbStep.PROFILE }, modifier = Modifier.fillMaxWidth()) {
                    Text("Prefiero no decirlo", color = TextoSuave)
                }
            }
            OnbStep.PROFILE -> {
                PrimaryButton(
                    if (selected == Profile.SUELDO) "Continuar" else "Empezar",
                    enabled = selected != null,
                    onClick = { if (selected == Profile.SUELDO) step = OnbStep.SALARY else finish(false) },
                )
                TextButton(onClick = { step = OnbStep.NAME }, modifier = Modifier.fillMaxWidth()) {
                    Text("Atrás", color = TextoSuave)
                }
            }
            OnbStep.SALARY -> {
                PrimaryButton("Empezar", onClick = { finish(true) })
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    TextButton(onClick = { step = OnbStep.PROFILE }) { Text("Atrás", color = TextoSuave) }
                    TextButton(onClick = { finish(false) }) { Text("Omitir por ahora", color = TextoSuave) }
                }
            }
        }
    }
}

/** Puntitos de progreso; el actual se estira como píldora. */
@Composable
private fun StepDots(current: Int, total: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 8.dp)) {
        repeat(total) { i ->
            val width by animateDpAsState(if (i == current) 26.dp else 8.dp, label = "dotWidth")
            val color by animateColorAsState(if (i <= current) Morado else Borde, label = "dotColor")
            Box(Modifier.height(8.dp).width(width).clip(RoundedCornerShape(50)).background(color))
        }
    }
}

@Composable
private fun NameStep(name: String, onName: (String) -> Unit, onDone: () -> Unit) {
    val enter = rememberEntranceState()
    Spacer(Modifier.height(24.dp))
    Box(
        Modifier
            .entrance(enter, 0)
            .size(64.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(MoradoDegradado),
        contentAlignment = Alignment.Center,
    ) {
        Icon(Icons.Rounded.Savings, contentDescription = null, tint = Color.White, modifier = Modifier.size(34.dp))
    }
    Spacer(Modifier.height(20.dp))
    Text("Hola 👋", style = MaterialTheme.typography.titleLarge, color = TextoSuave, modifier = Modifier.entrance(enter, 1))
    Text("¿Cómo te llamas?", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.entrance(enter, 2))
    Spacer(Modifier.height(8.dp))
    Text(
        "Así te saludo cada día. Puedes cambiarlo en Ajustes.",
        style = MaterialTheme.typography.bodyMedium,
        color = TextoSuave,
        modifier = Modifier.entrance(enter, 3),
    )
    Spacer(Modifier.height(24.dp))
    OutlinedTextField(
        value = name,
        onValueChange = { if (it.length <= 24) onName(it) },
        placeholder = { Text("Tu nombre", color = TextoSuave, fontSize = 22.sp) },
        singleLine = true,
        textStyle = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.SemiBold),
        shape = RoundedCornerShape(18.dp),
        colors = fieldColors(),
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
        keyboardActions = KeyboardActions(onNext = { onDone() }),
        modifier = Modifier.fillMaxWidth().entrance(enter, 4),
    )
}

@Composable
private fun ProfileStep(name: String, selected: Profile?, onSelect: (Profile) -> Unit) {
    val enter = rememberEntranceState()
    Spacer(Modifier.height(24.dp))
    Text(
        if (name.isBlank()) "¡Bienvenido!" else "¡Hola, ${name.trim()}!",
        style = MaterialTheme.typography.titleLarge,
        color = Morado,
        modifier = Modifier.entrance(enter, 0),
    )
    Text("¿Cómo recibes tu dinero?", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.entrance(enter, 1))
    Spacer(Modifier.height(6.dp))
    Text(
        "Así adapto categorías y cálculos a ti. Puedes cambiarlo cuando quieras.",
        style = MaterialTheme.typography.bodyMedium,
        color = TextoSuave,
        modifier = Modifier.entrance(enter, 2),
    )
    Spacer(Modifier.height(20.dp))
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Profile.entries.forEachIndexed { i, p ->
            Box(Modifier.entrance(enter, 3 + i)) {
                ProfileOption(p, selected = selected == p, onClick = { onSelect(p) })
            }
        }
    }
}

@Composable
private fun SalaryStep(
    salary: String,
    onSalary: (String) -> Unit,
    schedType: ScheduleType,
    schedValue: Long,
    onSchedule: (ScheduleType, Long) -> Unit,
    gratiOn: Boolean,
    onGrati: (Boolean) -> Unit,
    ctsOn: Boolean,
    onCts: (Boolean) -> Unit,
    emergency: Boolean,
    onEmergency: (Boolean) -> Unit,
) {
    val enter = rememberEntranceState()
    Spacer(Modifier.height(24.dp))
    Box(Modifier.entrance(enter, 0)) { IconTile(Styles.category("Sueldo"), size = 56.dp, solid = true) }
    Spacer(Modifier.height(16.dp))
    Text("Cuéntame de tu sueldo", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.entrance(enter, 1))
    Spacer(Modifier.height(6.dp))
    Text(
        "Así te recuerdo registrarlo el día de pago y reparto tu plata hasta el siguiente. Es opcional.",
        style = MaterialTheme.typography.bodyMedium,
        color = TextoSuave,
        modifier = Modifier.entrance(enter, 2),
    )
    Spacer(Modifier.height(20.dp))
    Box(Modifier.entrance(enter, 3)) {
        MoneyField(
            value = salary,
            onValueChange = onSalary,
            label = "¿Cuánto recibes en cada pago?",
            supportingText = if (schedType == ScheduleType.BIWEEKLY) "Lo que te depositan cada quincena." else "Lo que te depositan cada vez.",
        )
    }
    Spacer(Modifier.height(16.dp))
    Text("¿Cuándo te pagan?", style = MaterialTheme.typography.titleMedium, modifier = Modifier.entrance(enter, 4))
    Spacer(Modifier.height(10.dp))
    Box(Modifier.entrance(enter, 5)) {
        ScheduleEditor(Profile.SUELDO, schedType, schedValue, onChange = onSchedule)
    }
    Spacer(Modifier.height(20.dp))
    Text("Extras", style = MaterialTheme.typography.titleMedium, modifier = Modifier.entrance(enter, 6))
    Spacer(Modifier.height(6.dp))
    Column(Modifier.entrance(enter, 7), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        SwitchRow("Recibo gratificación", "Julio y diciembre. Te aviso y te ayudo a repartirla.", gratiOn, onGrati)
        SwitchRow("Recibo CTS", "Mayo y noviembre.", ctsOn, onCts)
        SwitchRow("Crear mi fondo de emergencia (opcional)", "Una meta de 3 meses de sueldo para imprevistos.", emergency, onEmergency)
    }
}

@Composable
fun ProfileOption(p: Profile, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(24.dp)
    val interaction = remember { MutableInteractionSource() }
    Row(
        Modifier
            .pressScale(interaction, pressedScale = 0.96f)
            .fillMaxWidth()
            .clip(shape)
            .background(if (selected) MoradoSuave else Tarjeta)
            .border(if (selected) 2.dp else 1.dp, if (selected) Morado else Borde, shape)
            .clickable(interactionSource = interaction, indication = LocalIndication.current, onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconTile(Styles.profile(p), size = 52.dp, solid = true)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(Profiles.title(p), style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(2.dp))
            Text(Profiles.description(p), style = MaterialTheme.typography.bodySmall)
        }
        if (selected) {
            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = Morado)
        } else {
            Box(Modifier.size(22.dp).border(2.dp, Borde, CircleShape))
        }
    }
}

@Composable
private fun SwitchRow(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Tarjeta)
            .clickable { onChange(!checked) }
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall)
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
