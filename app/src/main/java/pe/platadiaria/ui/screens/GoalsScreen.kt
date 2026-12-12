package pe.platadiaria.ui.screens

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.layout.layout
import kotlinx.coroutines.delay
import pe.platadiaria.data.GoalStyle
import pe.platadiaria.data.GoalStylePrefs
import pe.platadiaria.domain.*
import pe.platadiaria.ui.components.*
import pe.platadiaria.ui.theme.*
import kotlin.math.cos
import kotlin.math.sin

/** Fondo de Metas: degradado cielo + sol + nubes que derivan. */
@Composable
fun SkyBackground(content: @Composable BoxScope.() -> Unit) {
    val t = rememberInfiniteTransition(label = "sky")
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0f to Color(0xFFFDE7DC), .38f to Color(0xFFF1E6F6), .75f to Color(0xFFDFE8FB), 1f to Color(0xFFE9EEF8)))) {
        Box(Modifier.offset(390.dp - 190.dp, 40.dp).size(260.dp).drawBehind {
            val r = size.minDimension / 2
            drawCircle(Brush.radialGradient(0f to Color(0xFFFFF6D6), .35f to Color(0x99FFD6A0), .7f to Color.Transparent, center = center, radius = r), r)
        })
        listOf(Triple(150, 52_000, .85f to .8f), Triple(260, 70_000, .6f to 1.1f), Triple(420, 60_000, .7f to .6f)).forEachIndexed { i, (top, dur, ao) ->
            val x by t.animateFloat(-160f, 460f, infiniteRepeatable(tween(dur, easing = LinearEasing), initialStartOffset = StartOffset(dur * (i + 1) / 4)), label = "cloud$i")
            Cloud(Modifier.offset(x.dp, top.dp).graphicsLayer { alpha = ao.first; scaleX = ao.second; scaleY = ao.second })
        }
        content()
    }
}

@Composable
private fun Cloud(modifier: Modifier) {
    Canvas(modifier.size(110.dp, 40.dp)) {
        val k = density
        drawRoundRect(Color.White, Offset(0f, 16f * k), Size(110f * k, 24f * k), CornerRadius(12f * k))
        drawOval(Color.White, Offset(18f * k, 0f), Size(40f * k, 32f * k))
        drawOval(Color.White, Offset(48f * k, -6f * k + 0f), Size(46f * k, 40f * k))
    }
}

/** Metas: escalera 3D o planta de dinero (a elección del usuario) por meta, aportes rápidos, confeti y vibración al desbloquear un peldaño. */
@Composable
fun GoalsScreen(data: CaudalData, selectedId: String?, onSelect: (String) -> Unit, onContribute: (String, Double) -> Unit, onNewGoal: () -> Unit) {
    val cur = data.settings.currency
    val g = data.goals.firstOrNull { it.id == selectedId } ?: data.goals.first()
    val color = c(g.color)
    val sv = Stairs.stepValue(g)
    val reached = Stairs.reached(g); val partial = Stairs.partial(g).toFloat()
    val streak = Streak.count(data.closes)
    var chip by remember { mutableIntStateOf(100) }
    var jump by remember { mutableIntStateOf(0) }
    var burst by remember { mutableLongStateOf(0L) }
    var burstTxt by remember { mutableStateOf("") }
    val ctx = LocalContext.current
    // Vista elegida para esta meta: escalera o planta de dinero (se recuerda por meta).
    val stylePrefs = remember { GoalStylePrefs(ctx) }
    var style by remember(g.id) { mutableStateOf(stylePrefs.get(g.id)) }
    val plant = style == GoalStyle.PLANTA

    // Detecta peldaños nuevos de la meta visible (aporte o cierre) → confeti + vibración + aviso.
    var lastReached by remember(g.id) { mutableIntStateOf(reached) }
    LaunchedEffect(reached, g.id) {
        if (reached > lastReached) {
            burst = System.currentTimeMillis(); burstTxt = when {
                reached >= Stairs.STEPS -> if (plant) "¡Tu planta floreció!" else "¡Cumbre alcanzada!"
                plant -> "¡Brotó la hoja $reached de 10!"
                else -> "¡Peldaño $reached de 10 desbloqueado!"
            }
            vibrate(ctx, reached >= Stairs.STEPS)
            delay(2300); burst = 0L
        }
        lastReached = reached
    }

    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(top = 6.dp, bottom = 120.dp).navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, top = 4.dp), verticalAlignment = Alignment.Bottom) {
                Column(Modifier.weight(1f)) {
                    Text(if (plant) "Planta para" else "Escalera hacia", style = CaudalType.Small)
                    Text(g.name, style = ct(30, 700, tracking = -.025f), maxLines = 1)
                }
                Row(Modifier.clip(CaudalShapes.Chip).background(Color.White.copy(alpha = .55f)).border(1.dp, Color.White.copy(alpha = .9f), CaudalShapes.Chip).padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    LIcon(Lucide.flame, CaudalColors.Flame, 14.dp, fill = true); Text("$streak", style = ct(13, 600))
                }
            }
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = 2.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                data.goals.forEach { gt ->
                    val on = gt.id == g.id
                    Row(Modifier.clip(RoundedCornerShape(20.dp)).background(Color.White.copy(alpha = if (on) .85f else .45f), RoundedCornerShape(20.dp)).border(1.dp, Color.White.copy(alpha = .85f), RoundedCornerShape(20.dp)).pressable(.96f) { onSelect(gt.id) }.padding(start = 10.dp, end = 14.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        Box(Modifier.size(9.dp).background(c(gt.color), CircleShape)); Text(gt.name, style = ct(13, if (on) 600 else 400))
                    }
                }
                Row(Modifier.clip(RoundedCornerShape(20.dp)).background(Color.White.copy(alpha = .3f), RoundedCornerShape(20.dp)).border(1.dp, Color.White.copy(alpha = .85f), RoundedCornerShape(20.dp)).pressable(.96f, onNewGoal).padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    LIcon(Lucide.plus, CaudalColors.Ink, 13.dp, 2.4f); Text("Nueva meta", style = ct(13, 600))
                }
            }

            Segmented(
                listOf(GoalStyle.ESCALERA to "Escalera", GoalStyle.PLANTA to "Planta de dinero"), style,
                { style = it; stylePrefs.set(g.id, it) }, track = Color.White.copy(alpha = .4f),
            )

            Box(Modifier.fillMaxWidth().offset(y = (-6).dp)) {
                Crossfade(style, animationSpec = tween(350), label = "goalStyle") { st ->
                    if (st == GoalStyle.PLANTA) MoneyPlant(color, (Stairs.fraction(g) / Stairs.STEPS).toFloat(), jump)
                    else Stair3D(color, reached, partial, List(10) { Money.fmt0("", sv * (it + 1)).trim() }, Money.fmt0(cur, g.target), cur, jump, Modifier)
                }
                Text(if (plant) (if (reached >= 10) "¡Floreció!" else "Hoja $reached de 10") else if (reached >= 10) "¡Cumbre!" else "Peldaño $reached de 10", style = ct(13, 600), modifier = Modifier.align(Alignment.TopStart).padding(start = 0.dp, top = 14.dp).clip(CaudalShapes.Chip).background(Color.White.copy(alpha = .6f)).padding(horizontal = 12.dp, vertical = 7.dp))
                Text("${minOf(100, Math.round(g.amount / g.target * 100).toInt())}%", style = ct(34, 700, tracking = -.04f), modifier = Modifier.align(Alignment.TopEnd).padding(top = 10.dp))
                if (!plant) Row(Modifier.align(Alignment.BottomCenter).padding(bottom = 6.dp).clip(RoundedCornerShape(14.dp)).background(Color.White.copy(alpha = .5f)).border(1.dp, Color.White.copy(alpha = .85f), RoundedCornerShape(14.dp)).padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    LIcon("M8 7 3 12l5 5 M16 7l5 5-5 5 M3 12h18", CaudalColors.Ink.copy(alpha = .7f), 14.dp); Text("Arrastra para girar", style = ct(12, 400, Color(0xB31D1D1F)))
                }
                if (burst != 0L) { Confetti(burst, Modifier.align(Alignment.Center)); BurstPill(burstTxt, Modifier.align(Alignment.TopCenter).padding(top = 18.dp)) }
            }

            GlassCard(shape = RoundedCornerShape(28.dp), padding = PaddingValues(horizontal = 18.dp, vertical = 16.dp)) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(Money.fmt0(cur, g.amount), style = ct(28, 600, tracking = -.03f), modifier = Modifier.weight(1f))
                    Text("de ${Money.fmt0(cur, g.target)}", style = ct(13, 400, CaudalColors.InkMute))
                }
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    val fr = Stairs.fraction(g)
                    for (i in 0 until 10) {
                        val w by animateFloatAsState((fr - i).coerceIn(0.0, 1.0).toFloat(), tween(800), label = "seg$i")
                        Box(Modifier.weight(1f).height(8.dp).clip(RoundedCornerShape(4.dp)).background(Color(0x141D1D1F))) { Box(Modifier.fillMaxWidth(w).fillMaxHeight().background(color, RoundedCornerShape(4.dp))) }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text(if (reached >= 10) (if (plant) "Meta cumplida. ¡Tu planta floreció!" else "Meta cumplida. ¡Elige tu próxima cima!") else "${if (plant) "Próxima hoja" else "Próximo peldaño"} en ${Money.fmt0(cur, Math.round(sv * (reached + 1)).toDouble())} · faltan ${Money.fmt0(cur, Math.ceil(sv * (reached + 1) - g.amount))}", style = ct(13, 400, Color(0xA61D1D1F)))
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(50, 100, 200, 500).forEach { v ->
                        val on = chip == v
                        Box(Modifier.weight(1f).clip(CaudalShapes.Chip).background(if (on) CaudalColors.Ink else Color.White.copy(alpha = .55f)).border(1.dp, Color.White.copy(alpha = .85f), CaudalShapes.Chip).pressable(.96f) { chip = v }.padding(vertical = 9.dp), contentAlignment = Alignment.Center) {
                            Text("+$v", style = ct(13, 600, if (on) Color.White else CaudalColors.Ink))
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth().height(54.dp).clip(RoundedCornerShape(27.dp)).background(CaudalColors.Ink).pressable(.97f) { jump++; onContribute(g.id, chip.toDouble()) },
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally)) {
                    Box(Modifier.size(20.dp).background(Brush.radialGradient(0f to Color(0xFFFFF6C9), .55f to Color(0xFFFFD35A), 1f to Color(0xFFE2A52A)), CircleShape))
                    Text("Aportar ${Money.fmt0(cur, chip.toDouble())}", style = ct(16, 600, Color.White))
                }
            }
        }
    }
}

@Composable
private fun BurstPill(text: String, modifier: Modifier) {
    val p = remember { Animatable(0f) }
    LaunchedEffect(Unit) { p.animateTo(1f, tween(2200, easing = LinearEasing)) }
    val v = p.value
    val a = when { v < .15f -> v / .15f; v < .85f -> 1f; else -> (1f - v) / .15f }
    val sc = when { v < .15f -> .6f + .46f * v / .15f; v < .25f -> 1.06f - .06f * (v - .15f) / .1f; else -> 1f }
    Row(modifier.graphicsLayer { alpha = a; scaleX = sc; scaleY = sc; translationY = (if (v < .15f) 12f * (1 - v / .15f) else if (v > .85f) -14f * (v - .85f) / .15f else 0f) * density }
        .softShadow(RoundedCornerShape(22.dp), 30.dp, 12.dp, Color(0x40000000)).background(Color(0xDB1D1D1F), RoundedCornerShape(22.dp)).padding(horizontal = 18.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.size(10.dp).background(Color(0xFFFFE08A), CircleShape)); Text(text, style = ct(15, 600, Color.White), maxLines = 1)
    }
}

private val confettiColors = listOf(0xFFFF7A59, 0xFF5B8CFF, 0xFFB07CFF, 0xFF2FC4A0, 0xFFFFC23D, 0xFFFF6FAE)

/** Confeti: 36 piezas que salen disparadas y caen (1.6 s). */
@Composable
fun Confetti(seed: Long, modifier: Modifier = Modifier) {
    val parts = remember(seed) {
        val r = java.util.Random(seed);         List(36) { val ang = r.nextFloat() * Math.PI.toFloat() * 2; val d = 70f + r.nextFloat() * 120f
            floatArrayOf(cos(ang) * d, sin(ang) * d - 60f, (r.nextFloat() - .5f) * 720f, r.nextFloat() * .25f, 5f + r.nextFloat() * 4f, 8f + r.nextFloat() * 6f, r.nextInt(confettiColors.size).toFloat()) }
    }
    val t = remember(seed) { Animatable(0f) }
    LaunchedEffect(seed) { t.animateTo(1f, tween(1900, easing = LinearEasing)) }
    Canvas(modifier.size(1.dp)) {
        parts.forEach { p ->
            val u = ((t.value * 1.9f - p[3]) / 1.6f).coerceIn(0f, 1f); if (u <= 0f) return@forEach
            val e = 1f - (1f - u) * (1f - u) * (1f - u)
            val x = p[0] * (if (u < .45f) e / .6f else 1f).coerceAtMost(1f).let { 0.8f * it + .2f * e }
            val y = if (u < .45f) p[1] * (u / .45f) else p[1] + 140f * ((u - .45f) / .55f)
            val a = if (u < .45f) 1f else 1f - (u - .45f) / .55f
            drawContext.canvas.save()
            drawContext.canvas.translate(x * density, y * density); drawContext.canvas.rotate(p[2] * u)
            drawRoundRect(Color(confettiColors[p[6].toInt()]).copy(alpha = a), Offset(-p[4] / 2 * density, -p[5] / 2 * density), Size(p[4] * density, p[5] * density), CornerRadius(2f * density))
            drawContext.canvas.restore()
        }
    }
}

@Suppress("DEPRECATION")
private fun vibrate(ctx: Context, big: Boolean) {
    val v: Vibrator = if (Build.VERSION.SDK_INT >= 31) (ctx.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator else ctx.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    if (!v.hasVibrator()) return
    v.vibrate(if (big) VibrationEffect.createWaveform(longArrayOf(0, 40, 60, 40, 60, 90), -1) else VibrationEffect.createWaveform(longArrayOf(0, 35, 70, 55), -1))
}
