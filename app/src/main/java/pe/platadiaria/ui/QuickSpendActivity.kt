package pe.platadiaria.ui

import android.graphics.Color as AColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import pe.platadiaria.data.CaudalDatabase
import pe.platadiaria.data.RoomCaudalRepository
import pe.platadiaria.domain.*
import pe.platadiaria.notify.QuickAccess
import pe.platadiaria.notify.QuickExpense
import pe.platadiaria.ui.components.*
import pe.platadiaria.ui.screens.Keypad
import pe.platadiaria.ui.theme.*
import java.time.LocalDate

/**
 * Panel de gasto rápido sobre cualquier pantalla: lo abren el widget (con una categoría), "Otra…" de la notificación
 * y el tile de Ajustes rápidos (sin categoría: se elige de la lista de las no fijas).
 */
class QuickSpendActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(AColor.TRANSPARENT, AColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(AColor.TRANSPARENT, AColor.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        val cat = intent.getStringExtra(QuickAccess.EXTRA_CAT)
        setContent { QuickSpendPanel(cat) { finish() } }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QuickSpendPanel(initialCat: String?, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val repo = remember { RoomCaudalRepository(CaudalDatabase.get(ctx)) }
    val data by repo.data.collectAsState(CaudalData())
    val scope = rememberCoroutineScope()
    var catId by remember { mutableStateOf(initialCat) }
    var amt by remember { mutableStateOf("") }
    var saved by remember { mutableStateOf<QuickExpense.Saved?>(null) }
    var busy by remember { mutableStateOf(false) }

    val s = data.settings; val cur = s.currency
    val period = PeriodMath.of(s, LocalDate.now())
    val cats = if (QuickSpend.ready(data.settings, data.envelopes)) QuickSpend.mostUsed(data.envelopes, data.txs, 99) else emptyList()
    val env = cats.firstOrNull { it.id == catId }
    val total = Budget.total(s, data.envelopes, data.txs, data.contributions)
    val n = amt.toDoubleOrNull() ?: 0.0
    LaunchedEffect(saved) { if (saved != null) { delay(4500); onClose() } }

    Box(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize().background(Color(0xFF14161E).copy(alpha = .35f)).clickable(remember { MutableInteractionSource() }, null) { onClose() })
        val shape = RoundedCornerShape(topStart = 36.dp, topEnd = 36.dp)
        Column(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().clip(shape).background(Color(0xFFF8F8FB)).border(1.dp, Color.White.copy(alpha = .9f), shape)
                .navigationBarsPadding().padding(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 18.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(Modifier.width(38.dp).height(5.dp).align(Alignment.CenterHorizontally).background(Color(0x261D1D1F), RoundedCornerShape(3.dp)))
            when {
                !data.loaded -> Spacer(Modifier.height(120.dp))
                !s.onboarded -> Text("Abre Caudal para configurar tu reparto y poder anotar gastos rápidos.", style = ct(15, 500, lh = 21.sp))
                saved != null -> {
                    val sv = saved!!
                    Text(sv.message, style = ct(17, 600, lh = 24.sp))
                    Box(Modifier.fillMaxWidth().height(52.dp).clip(RoundedCornerShape(26.dp)).background(Color.White.copy(alpha = .8f)).border(1.dp, Color.White, RoundedCornerShape(26.dp))
                        .pressable(.98f) { scope.launch { QuickExpense.undo(ctx, sv.txId); QuickAccess.refresh(ctx); onClose() } }, contentAlignment = Alignment.Center) {
                        Text("Deshacer", style = ct(16, 600))
                    }
                }
                env == null -> {
                    Text("Gasto rápido", style = ct(20, 700, tracking = -.02f))
                    Text("Total ${Money.fmt(cur, total)} · elige una categoría", style = CaudalType.Small)
                    if (cats.isEmpty()) Text("Aún no tienes categorías para gasto rápido. Agrégalas en Editar reparto.", style = ct(14, 400, CaudalColors.InkSoft, lh = 20.sp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        cats.forEach { e ->
                            Row(
                                Modifier.clip(RoundedCornerShape(20.dp)).background(Color.White.copy(alpha = .8f)).border(1.dp, Color.White, RoundedCornerShape(20.dp))
                                    .pressable(.96f) { catId = e.id; amt = "" }.padding(start = 8.dp, end = 14.dp, top = 8.dp, bottom = 8.dp),
                                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                IconDot(c(e.color), Lucide.forCategory(e.icon), 30.dp, 14.dp)
                                Column { Text(e.name, style = ct(14, 600)); Text(QuickSpend.free(cur, e, data.txs, period), style = ct(11, 400, CaudalColors.InkMute)) }
                            }
                        }
                    }
                }
                else -> {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        IconDot(c(env.color), Lucide.forCategory(env.icon), 38.dp, 18.dp)
                        Column(Modifier.weight(1f)) { Text(env.name, style = ct(16, 600)); Text(QuickSpend.free(cur, env, data.txs, period), style = CaudalType.Tiny) }
                    }
                    Text("− $cur ${amt.ifEmpty { "0" }}", style = CaudalType.Hero, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(5, 10, 20).forEach { v ->
                            Box(Modifier.weight(1f).clip(CaudalShapes.Chip).background(Color.White.copy(alpha = .6f)).border(1.dp, Color.White.copy(alpha = .9f), CaudalShapes.Chip).pressable(.96f) { amt = v.toString() }.padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                                Text(Money.fmt0(cur, v.toDouble()), style = ct(14, 600))
                            }
                        }
                    }
                    Keypad(amt) { amt = it }
                    PrimaryButton("Guardar gasto", enabled = n > 0 && !busy) {
                        busy = true
                        scope.launch {
                            val r = QuickExpense.save(ctx, env.id, n)
                            if (r != null) { saved = r; QuickAccess.refresh(ctx) } else busy = false
                        }
                    }
                }
            }
        }
    }
}
