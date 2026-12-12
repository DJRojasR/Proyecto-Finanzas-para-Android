package pe.platadiaria.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pe.platadiaria.data.SeedData
import pe.platadiaria.domain.*
import pe.platadiaria.ui.CaudalViewModel
import pe.platadiaria.ui.Route
import pe.platadiaria.ui.components.*
import pe.platadiaria.ui.theme.*

@Composable
private fun Progress(step: Int) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        repeat(2) { i -> Box(Modifier.weight(1f).height(4.dp).clip(RoundedCornerShape(2.dp)).background(if (i < step) CaudalColors.Ink else CaudalColors.Ink.copy(alpha = .15f))) }
    }
}

@Composable
private fun OnboardingFrame(bottomLabel: String, enabled: Boolean, onNext: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp), content = content,
        )
        Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().navigationBarsPadding().imePadding().padding(start = 16.dp, end = 16.dp, bottom = 28.dp)) {
            PrimaryButton(bottomLabel, enabled, height = 58.dp, radius = 29.dp, onClick = onNext)
        }
    }
}

// ---------------- p01 · Tu ingreso ----------------
@Composable
fun IncomeScreen(vm: CaudalViewModel, currency: String) {
    var text by remember { mutableStateOf(vm.draftIncome.let { if (it % 1.0 == 0.0) it.toLong().toString() else it.toString() }) }
    OnboardingFrame("Continuar", true, { vm.go(Route.Distribute) }) {
        Progress(1)
        Column(Modifier.padding(horizontal = 4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Paso 1 de 2", style = CaudalType.Small)
            Text("¿Cómo recibes tu dinero?", style = ct(30, 700, tracking = -.025f, lh = 33.sp))
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Frequency.entries.forEach { f ->
                val on = vm.draftFreq == f
                val ring by animateColorAsState(if (on) CaudalColors.Ink else CaudalColors.Ink.copy(alpha = .25f), tween(250), label = "ring")
                Row(
                    Modifier.fillMaxWidth().clip(CaudalShapes.Radio).then(if (on) Modifier.softShadow(CaudalShapes.Radio, 20.dp, 6.dp, Color(0x1F1E2850)) else Modifier)
                        .background(Color.White.copy(alpha = if (on) .88f else .4f)).border(1.dp, Color.White.copy(alpha = .85f), CaudalShapes.Radio)
                        .clickable(remember { MutableInteractionSource() }, null) { vm.setFreq(f) }.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Box(Modifier.size(22.dp).border(2.dp, ring, CircleShape), contentAlignment = Alignment.Center) {
                        Box(Modifier.size(10.dp).background(if (on) CaudalColors.Ink else Color.Transparent, CircleShape))
                    }
                    Column { Text(f.label, style = ct(16, 600)); Text(f.desc, style = CaudalType.Small.copy(color = CaudalColors.InkMute)) }
                }
            }
        }
        GlassCard(shape = CaudalShapes.CardS, padding = PaddingValues(18.dp)) {
            Text("¿Cuánto recibes cada vez?", style = ct(15, 600))
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth().drawUnderline(), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(currency, style = ct(24, 600, CaudalColors.Ink.copy(alpha = .45f)), modifier = Modifier.padding(bottom = 6.dp))
                BasicTextField(
                    text, { v ->
                        val clean = v.filter { it.isDigit() || it == '.' }.let { s -> if (s.count { it == '.' } > 1) text else s }.take(9)
                        text = clean; vm.setIncome(clean.toDoubleOrNull() ?: 0.0)
                    },
                    singleLine = true, textStyle = ct(44, 600, tracking = -.035f), cursorBrush = SolidColor(CaudalColors.Ink),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f),
                )
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(500, 700, 1000, 1500).forEach { v ->
                    val on = vm.draftIncome == v.toDouble()
                    Box(
                        Modifier.weight(1f).clip(CaudalShapes.Chip).background(if (on) CaudalColors.Ink else Color.White.copy(alpha = .5f)).border(1.dp, Color.White.copy(alpha = .85f), CaudalShapes.Chip)
                            .pressable(.96f) { text = v.toString(); vm.setIncome(v.toDouble()) }.padding(vertical = 9.dp),
                        contentAlignment = Alignment.Center,
                    ) { Text(Money.fmt0(currency, v.toDouble()), style = ct(13, 600, if (on) Color.White else CaudalColors.Ink)) }
                }
            }
        }
        GlassCard(shape = CaudalShapes.CardS, padding = PaddingValues(18.dp)) {
            Text("¿Qué te describe mejor?", style = ct(15, 600))
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Profile.entries.forEach { p ->
                    val on = vm.draftProfile == p
                    Box(
                        Modifier.clip(RoundedCornerShape(18.dp)).background(if (on) CaudalColors.Ink else Color.White.copy(alpha = .5f)).border(1.dp, Color.White.copy(alpha = .85f), RoundedCornerShape(18.dp))
                            .pressable(.96f) { vm.setProfile(p) }.padding(horizontal = 16.dp, vertical = 9.dp),
                    ) { Text(p.label, style = ct(14, 500, if (on) Color.White else CaudalColors.Ink)) }
                }
            }
            Spacer(Modifier.height(12.dp))
            Text("Te sugerimos: " + SeedData.PRESETS.getValue(vm.draftProfile).joinToString(", ") { it.second } + ". Podrás cambiarlas.", style = ct(13, 400, CaudalColors.InkSoft, lh = 19.sp))
        }
    }
}

private fun Modifier.drawUnderline(): Modifier = drawWithContent {
    drawContent()
    drawLine(Color(0x261D1D1F), Offset(0f, size.height - .75.dp.toPx()), Offset(size.width, size.height - .75.dp.toPx()), 1.5.dp.toPx())
}.padding(bottom = 6.dp)

// ---------------- p02 · Reparte tu dinero ----------------
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DistributeScreen(vm: CaudalViewModel, goals: List<Goal>, currency: String) {
    val period = PeriodMath.of(vm.draftFreq, vm.today)
    val envs = vm.draftEnvs
    val assigned = Budget.assigned(envs)
    val un = vm.draftUnassigned
    var newGoal by remember { mutableStateOf(false) }
    val destGoals = goals.filter { it.id in vm.draftDests }

    Box(Modifier.fillMaxSize()) {
        OnboardingFrame("Empezar ${period.short}", un >= 0, { vm.finishOnboarding() }) {
            Progress(2)
            Column(Modifier.padding(horizontal = 4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Paso 2 de 2 · ingreso ${period.adj}", style = CaudalType.Small)
                Text("Reparte tus ${Money.fmt0(currency, vm.draftIncome)}", style = ct(30, 700, tracking = -.025f, lh = 33.sp))
            }
            GlassCard(shape = CaudalShapes.CardS, padding = PaddingValues(horizontal = 18.dp, vertical = 16.dp)) {
                AllocationBar(envs, maxOf(0.0, un))
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
                    Column(Modifier.weight(1f)) {
                        Text(if (un >= 0) "Sin asignar" else "Te pasaste por", style = CaudalType.Tiny)
                        Text(Money.fmt0(currency, kotlin.math.abs(un)), style = ct(28, 600, if (un >= 0) CaudalColors.Ink else CaudalColors.Alert, tracking = -.03f))
                    }
                    Text("Asignado ${Money.fmt0(currency, assigned)}", style = CaudalType.Tiny)
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    when {
                        un < 0 -> "Baja alguna categoría para poder continuar."
                        destGoals.isNotEmpty() -> "Al cerrar ${period.the} se reparte entre ${joinNames(destGoals.map { it.name })}. Podrás ajustar cuánto va a cada una."
                        else -> "Elige al menos un destino para tu sobrante."
                    }, style = ct(13, 400, CaudalColors.Ink.copy(alpha = .65f), lh = 18.sp),
                )
            }
            GlassCard(shape = CaudalShapes.CardS, padding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)) {
                envs.forEach { e ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        IconDot(c(e.color), Lucide.forCategory(e.icon), 38.dp, 17.dp)
                        Column(Modifier.weight(1f)) {
                            Text(e.name, style = ct(15, 500))
                            Text("${if (vm.draftIncome > 0) Math.round(e.assigned / vm.draftIncome * 100) else 0}% del ingreso", style = ct(12, 400, CaudalColors.Ink.copy(alpha = .5f)))
                        }
                        Row(
                            Modifier.clip(RoundedCornerShape(18.dp)).background(Color.White.copy(alpha = .55f)).border(1.dp, Color.White.copy(alpha = .85f), RoundedCornerShape(18.dp)).padding(3.dp),
                            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            StepBtn(Lucide.minus) { vm.stepEnvelope(e.id, -10.0) }
                            Text(Money.fmt0(currency, e.assigned), style = ct(14, 600), modifier = Modifier.widthIn(min = 62.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                            StepBtn(Lucide.plus) { vm.stepEnvelope(e.id, 10.0) }
                        }
                    }
                }
                Row(
                    Modifier.fillMaxWidth().drawTopHairline().clickable(remember { MutableInteractionSource() }, null) { vm.addDraftEnvelope() }.padding(top = 13.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Canvas(Modifier.size(38.dp)) {
                        drawCircle(Color(0x4D1D1D1F), style = Stroke(1.5.dp.toPx(), pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx()))))
                        val m = size.width / 2; val a = 7.dp.toPx()
                        drawLine(CaudalColors.Ink, Offset(m - a, m), Offset(m + a, m), 1.8.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round)
                        drawLine(CaudalColors.Ink, Offset(m, m - a), Offset(m, m + a), 1.8.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round)
                    }
                    Text("Nueva categoría", style = ct(15, 500))
                }
            }
            Column(Modifier.padding(horizontal = 4.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("El sobrante se reparte entre (elige una o más)", style = CaudalType.Small)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    goals.forEach { g ->
                        val on = g.id in vm.draftDests
                        Row(
                            Modifier.then(if (on) Modifier.softShadow(RoundedCornerShape(18.dp), 14.dp, 4.dp, Color(0x1F1E2850)) else Modifier)
                                .clip(RoundedCornerShape(18.dp)).background(Color.White.copy(alpha = if (on) .9f else .35f)).border(1.dp, Color.White.copy(alpha = .85f), RoundedCornerShape(18.dp))
                                .clickable(remember { MutableInteractionSource() }, null) { vm.toggleDest(g.id) }.padding(start = 10.dp, end = 13.dp, top = 8.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp),
                        ) {
                            Box(Modifier.size(16.dp).background(c(g.color), CircleShape), contentAlignment = Alignment.Center) { if (on) LIcon(Lucide.check, Color.White, 10.dp, 3.4f) }
                            Text(g.name, style = ct(13, if (on) 600 else 400))
                        }
                    }
                    Row(
                        Modifier.clip(RoundedCornerShape(18.dp)).border(1.dp, CaudalColors.Ink.copy(alpha = .25f), RoundedCornerShape(18.dp))
                            .clickable(remember { MutableInteractionSource() }, null) { newGoal = true }.padding(horizontal = 13.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) { LIcon(Lucide.plus, CaudalColors.Ink, 13.dp, 2.4f); Text("Nueva meta", style = ct(13, 500)) }
                }
            }
        }
        NewGoalSheet(newGoal, currency, goals.size, { newGoal = false }) { n, t, col -> vm.createGoal(n, t, col) { vm.toggleDest(it) } }
    }
}

private fun joinNames(a: List<String>) = if (a.size <= 1) a.joinToString("") else a.dropLast(1).joinToString(", ") + " y " + a.last()

@Composable
private fun StepBtn(icon: String, onClick: () -> Unit) {
    Box(Modifier.size(30.dp).clip(CircleShape).background(CaudalColors.Ink.copy(alpha = .06f)).pressable(.9f, onClick), contentAlignment = Alignment.Center) { LIcon(icon, CaudalColors.Ink, 15.dp, 2.2f) }
}

private fun Modifier.drawTopHairline(): Modifier = drawBehind {
    drawLine(Color(0x121D1D1F), Offset(0f, 0f), Offset(size.width, 0f), 1.dp.toPx())
}

/** Barra segmentada de 14dp: color por categoría + tramo rayado de "sin asignar". */
@Composable
private fun AllocationBar(envs: List<Envelope>, unassigned: Double) {
    Row(Modifier.fillMaxWidth().height(14.dp).clip(RoundedCornerShape(7.dp)).background(CaudalColors.Ink.copy(alpha = .05f)), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        envs.filter { it.assigned > 0 }.forEach { e ->
            key(e.id) {
                val w by animateFloatAsState(e.assigned.toFloat(), tween(300), label = "seg")
                Box(Modifier.weight(w.coerceAtLeast(.0001f)).fillMaxHeight().background(c(e.color)))
            }
        }
        val u by animateFloatAsState(unassigned.toFloat(), tween(300), label = "un")
        Canvas(Modifier.weight(u.coerceAtLeast(.0001f)).fillMaxHeight()) {
            // repeating-linear-gradient(135deg, rgba(29,29,31,.12) 0 3px, transparent 3px 7px)
            val step = 7.dp.toPx(); var x = -size.height
            while (x < size.width) { drawLine(Color(0x1F1D1D1F), Offset(x, size.height), Offset(x + size.height, 0f), 3.dp.toPx()); x += step * 1.414f }
        }
    }
}
