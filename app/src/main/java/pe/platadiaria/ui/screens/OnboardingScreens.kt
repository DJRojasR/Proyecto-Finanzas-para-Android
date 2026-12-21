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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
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

private fun fmtNum(v: Double) = if (v % 1.0 == 0.0) v.toLong().toString() else v.toString()

/** Campo de monto libre con subrayado (ingreso y ahorro previo). */
@Composable
private fun AmountField(text: String, currency: String, big: Boolean, onChange: (String) -> Unit) {
    Row(Modifier.fillMaxWidth().drawUnderline(), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(currency, style = ct(if (big) 24 else 20, 600, CaudalColors.Ink.copy(alpha = .45f)), modifier = Modifier.padding(bottom = 6.dp))
        BasicTextField(
            text, { v ->
                val clean = v.filter { it.isDigit() || it == '.' }.let { s -> if (s.count { it == '.' } > 1) text else s }.take(9)
                onChange(clean)
            },
            singleLine = true, textStyle = ct(if (big) 44 else 32, 600, tracking = -.035f), cursorBrush = SolidColor(CaudalColors.Ink),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f),
        )
    }
}

// ---------------- p01 · Tu ingreso ----------------
@Composable
fun IncomeScreen(vm: CaudalViewModel, currency: String) {
    var text by remember { mutableStateOf(fmtNum(vm.draftIncome)) }
    var savText by remember { mutableStateOf(if (vm.draftSavings > 0) fmtNum(vm.draftSavings) else "") }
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
            Text("¿Cuánto tienes para repartir ahora?", style = ct(15, 600))
            Text("Lo que recibes o lo que tienes hoy. Cada persona es distinta.", style = ct(13, 400, CaudalColors.InkSoft, lh = 19.sp), modifier = Modifier.padding(top = 2.dp))
            Spacer(Modifier.height(12.dp))
            AmountField(text, currency, big = true) { text = it; vm.setIncome(it.toDoubleOrNull() ?: 0.0) }
        }
        GlassCard(shape = CaudalShapes.CardS, padding = PaddingValues(18.dp)) {
            Text("¿Ya tienes algo ahorrado?", style = ct(15, 600))
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(false to "No", true to "Sí").forEach { (v, label) ->
                    val on = vm.draftHasSav == v
                    Box(
                        Modifier.clip(RoundedCornerShape(18.dp)).background(if (on) CaudalColors.Ink else Color.White.copy(alpha = .5f)).border(1.dp, Color.White.copy(alpha = .85f), RoundedCornerShape(18.dp))
                            .pressable(.96f) { vm.setHasSav(v) }.padding(horizontal = 20.dp, vertical = 9.dp),
                    ) { Text(label, style = ct(14, 500, if (on) Color.White else CaudalColors.Ink)) }
                }
            }
            if (vm.draftHasSav) {
                Spacer(Modifier.height(14.dp))
                AmountField(savText, currency, big = false) { savText = it; vm.setSavings(it.toDoubleOrNull() ?: 0.0) }
            }
            Spacer(Modifier.height(12.dp))
            Text(
                if (vm.draftHasSav) "Este dinero no se reparte en categorías: va directo a tu total en Inicio."
                else "No pasa nada: empiezas con lo que te sobre al repartir.",
                style = ct(13, 400, CaudalColors.InkSoft, lh = 19.sp),
            )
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
@Composable
fun DistributeScreen(vm: CaudalViewModel, currency: String) {
    val period = PeriodMath.of(vm.draftFreq, vm.today)
    Box(Modifier.fillMaxSize()) {
        OnboardingFrame("Empezar ${period.short}", vm.draftUnassigned >= 0, { vm.finishOnboarding() }) {
            Progress(2)
            Column(Modifier.padding(horizontal = 4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Paso 2 de 2 · ingreso ${period.adj}", style = CaudalType.Small)
                Text("Reparte tus ${Money.fmt0(currency, vm.draftIncome)}", style = ct(30, 700, tracking = -.025f, lh = 33.sp))
            }
            SplitCards(vm, currency)
        }
        SplitOverlays(vm)
    }
}

// ---------------- p11 · Editar reparto ----------------
@Composable
fun EditSplitScreen(vm: CaudalViewModel, currency: String) {
    Box(Modifier.fillMaxSize()) {
        OnboardingFrame("Guardar cambios", vm.draftUnassigned >= 0, { vm.saveEditSplit() }) {
            Column(Modifier.padding(horizontal = 4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Editar reparto", style = ct(30, 700, tracking = -.025f, lh = 33.sp))
                Text("Agrega, quita o cambia montos cuando quieras.", style = CaudalType.Small)
            }
            SplitCards(vm, currency)
        }
        SplitOverlays(vm)
    }
}

/** Contenido compartido por "Reparte tu dinero" y "Editar reparto": barra, selector S/ | %, filas y "Nueva categoría". */
@Composable
private fun SplitCards(vm: CaudalViewModel, currency: String) {
    val envs = vm.draftEnvs
    val assigned = Budget.assigned(envs)
    val un = vm.draftUnassigned
    val pct = vm.draftPct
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
            if (un < 0) "Baja alguna categoría para poder continuar." else "Lo que no asignes va a tu total de Inicio. Desde Balance decides cuánto pasar a tus metas.",
            style = ct(13, 400, CaudalColors.Ink.copy(alpha = .65f), lh = 18.sp),
        )
    }
    Segmented(listOf(false to "S/", true to "%"), pct, { vm.setPct(it) })
    GlassCard(shape = CaudalShapes.CardS, padding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)) {
        envs.forEach { e ->
            key(e.id) {
                val share = if (vm.draftIncome > 0) Math.round(e.assigned / vm.draftIncome * 100) else 0
                val fixedInSoles = pct && e.fixed
                if (e.archived) {
                    // Eliminada con gastos: sigue contando este periodo y se quita al empezar el nuevo.
                    Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(Modifier.alpha(.5f)) { IconDot(c(e.color), Lucide.forCategory(e.icon), 38.dp, 17.dp) }
                        Column(Modifier.weight(1f)) {
                            Text("${e.name} · ${Money.fmt0(currency, e.assigned)}", style = ct(15, 500, CaudalColors.Ink.copy(alpha = .55f)), maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                            Text("Tiene gastos este periodo: se quitará al empezar el nuevo periodo", style = ct(12, 400, CaudalColors.Ink.copy(alpha = .5f), lh = 16.sp))
                        }
                        TagChip("Restaurar", false) { vm.restoreArchived(e.id) }
                    }
                } else {
                Column(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        IconDot(c(e.color), Lucide.forCategory(e.icon), 38.dp, 17.dp)
                        Column(Modifier.weight(1f)) {
                            Text(e.name, style = ct(15, 500), maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                            Text(if (fixedInSoles) "fijo en soles" else "$share% del ingreso", style = ct(12, 400, CaudalColors.Ink.copy(alpha = .5f)))
                        }
                        Row(
                            Modifier.clip(RoundedCornerShape(18.dp)).background(Color.White.copy(alpha = .55f)).border(1.dp, Color.White.copy(alpha = .85f), RoundedCornerShape(18.dp)).padding(3.dp),
                            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            StepBtn(Lucide.minus) { vm.stepEnvelope(e.id, -1) }
                            Column(Modifier.widthIn(min = 62.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                if (pct && !e.fixed) {
                                    Text("$share%", style = ct(14, 600))
                                    Text(Money.fmt0(currency, e.assigned), style = ct(10, 400, CaudalColors.Ink.copy(alpha = .5f)))
                                } else Text(Money.fmt0(currency, e.assigned), style = ct(14, 600))
                            }
                            StepBtn(Lucide.plus) { vm.stepEnvelope(e.id, 1) }
                        }
                    }
                    Row(Modifier.padding(start = 50.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TagChip("Fijo", e.fixed) { vm.toggleFixed(e.id) }
                        if (e.fixed) {
                            TagChip("día ${e.payDay}", true) { vm.cyclePayDay(e.id) }
                            Text("· estimado", style = ct(12, 400, CaudalColors.Ink.copy(alpha = .5f)))
                        }
                        Spacer(Modifier.weight(1f))
                        val canDelete = envs.count { !it.archived } > 1
                        Box(
                            Modifier.size(32.dp).alpha(if (canDelete) 1f else .3f).clip(CircleShape).then(if (canDelete) Modifier.pressable(.9f) { vm.removeDraftCategory(e.id) } else Modifier),
                            contentAlignment = Alignment.Center,
                        ) { LIcon(Lucide.trash, CaudalColors.Ink.copy(alpha = .55f), 17.dp, 2f) }
                    }
                }
                }
            }
        }
        Row(
            Modifier.fillMaxWidth().drawTopHairline().clickable(remember { MutableInteractionSource() }, null) { vm.catSheet = true }.padding(top = 13.dp, bottom = 10.dp),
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
}

/** Panel "Nueva categoría" y barra "Eliminaste X · Deshacer". */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SplitOverlays(vm: CaudalViewModel) {
    var name by remember { mutableStateOf("") }
    LaunchedEffect(vm.catSheet) { if (vm.catSheet) name = "" }
    val create = { if (vm.addDraftCategory(name)) name = "" }

    vm.undo?.let { u ->
        Box(Modifier.fillMaxSize().navigationBarsPadding().padding(start = 16.dp, end = 16.dp, bottom = 100.dp), contentAlignment = Alignment.BottomCenter) {
            Row(
                Modifier.fillMaxWidth().softShadow(RoundedCornerShape(22.dp), 24.dp, 8.dp, Color(0x33000000)).background(CaudalColors.Ink.copy(alpha = .9f), RoundedCornerShape(22.dp)).padding(start = 18.dp, end = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f).padding(vertical = 10.dp)) {
                    Text("Eliminaste ${u.env.name}", style = ct(14, 500, Color.White), maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                    if (u.archived) Text("Tiene gastos este periodo: se quitará al empezar el nuevo periodo", style = ct(12, 400, Color.White.copy(alpha = .75f), lh = 16.sp))
                }
                Text("Deshacer", style = ct(14, 700, Color.White), modifier = Modifier.clip(RoundedCornerShape(16.dp)).pressable(.96f) { vm.undoRemove() }.padding(horizontal = 14.dp, vertical = 13.dp))
            }
        }
    }

    GlassSheet(vm.catSheet, { vm.catSheet = false }) {
        Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Nueva categoría", style = ct(20, 700, tracking = -.02f))
                Text("Elige una o crea la tuya.", style = CaudalType.Small)
            }
            Box(Modifier.size(36.dp).clip(CircleShape).background(Color.White.copy(alpha = .7f)).border(1.dp, Color.White.copy(alpha = .9f), CircleShape)
                .clickable(remember { MutableInteractionSource() }, null) { vm.catSheet = false }, contentAlignment = Alignment.Center) { LIcon(Lucide.x, CaudalColors.Ink, 16.dp) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            BasicTextField(
                name, { name = it.take(20) }, singleLine = true, textStyle = ct(15), cursorBrush = SolidColor(CaudalColors.Ink), modifier = Modifier.weight(1f),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done), keyboardActions = KeyboardActions(onDone = { create() }),
                decorationBox = { inner ->
                    Box(Modifier.fillMaxWidth().clip(CaudalShapes.Inner).background(Color.White.copy(alpha = .6f)).border(1.dp, Color.White.copy(alpha = .9f), CaudalShapes.Inner).padding(horizontal = 16.dp, vertical = 13.dp)) {
                        if (name.isEmpty()) Text("Nombre propio, ej. Suscripciones", style = ct(15, 400, CaudalColors.Ink.copy(alpha = .4f)))
                        inner()
                    }
                },
            )
            val ok = name.isNotBlank()
            Box(
                Modifier.clip(CaudalShapes.Chip).background(CaudalColors.Ink.copy(alpha = if (ok) 1f else .3f)).then(if (ok) Modifier.pressable(.96f) { create() } else Modifier).padding(horizontal = 18.dp, vertical = 14.dp),
            ) { Text("Crear", style = ct(14, 600, Color.White)) }
        }
        val available = SeedData.suggestedExpense(vm.draftEnvs)
        val archivedHit = SeedData.archivedMatch(name, null, vm.draftEnvs)
        if (archivedHit != null) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("${archivedHit.name} ya existe: la archivaste porque tiene gastos este periodo.", style = ct(13, 400, CaudalColors.InkSoft, lh = 18.sp), modifier = Modifier.weight(1f))
            TagChip("Restaurar", true) { vm.restoreArchived(archivedHit.id) }
        }
        if (available.isEmpty()) Text("Ya agregaste todas las sugeridas. Crea una con tu propio nombre.", style = ct(14, 400, CaudalColors.InkSoft, lh = 20.sp))
        else FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            available.forEach { (id, n) ->
                Text(n, style = ct(14, 500), modifier = Modifier.clip(CaudalShapes.Chip).background(Color.White.copy(alpha = .6f)).border(1.dp, Color.White.copy(alpha = .9f), CaudalShapes.Chip)
                    .pressable(.96f) { vm.addDraftCategory(n, id) }.padding(horizontal = 14.dp, vertical = 9.dp))
            }
        }
    }
}

@Composable
private fun TagChip(label: String, on: Boolean, onClick: () -> Unit) {
    Text(
        label, style = ct(12, 600, if (on) Color.White else CaudalColors.Ink.copy(alpha = .6f)),
        modifier = Modifier.clip(RoundedCornerShape(14.dp)).background(if (on) CaudalColors.Ink else Color.White.copy(alpha = .5f)).border(1.dp, Color.White.copy(alpha = .85f), RoundedCornerShape(14.dp))
            .pressable(.95f, onClick).padding(horizontal = 12.dp, vertical = 6.dp),
    )
}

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
