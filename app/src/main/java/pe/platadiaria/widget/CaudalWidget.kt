package pe.platadiaria.widget

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.*
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import kotlinx.coroutines.flow.first
import pe.platadiaria.data.CaudalDatabase
import pe.platadiaria.data.RoomCaudalRepository
import pe.platadiaria.domain.*
import pe.platadiaria.notify.QuickAccess
import pe.platadiaria.ui.QuickSpendActivity
import java.time.LocalDate

private val Ink = Color(0xFF1D1D1F)
private val Mute = Color(0x991D1D1F)

/** Widget "Caudal · Gasto rápido": el total y las 4 categorías no fijas más usadas ("S/ X libre"). Tocar una abre el panel de monto. */
class CaudalWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val d = RoomCaudalRepository(CaudalDatabase.get(context)).data.first { it.loaded }
        val s = d.settings; val period = PeriodMath.of(s, LocalDate.now())
        val total = Budget.total(s, d.envelopes, d.txs, d.contributions)
        val top = if (QuickSpend.ready(s, d.envelopes)) QuickSpend.mostUsed(d.envelopes, d.txs, 4) else emptyList()
        provideContent {
            Column(GlanceModifier.fillMaxSize().background(ColorProvider(Color(0xFFF8F8FB))).cornerRadius(24.dp).padding(12.dp)) {
                Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Caudal · Gasto rápido", style = TextStyle(fontSize = 12.sp, color = ColorProvider(Mute)), modifier = GlanceModifier.defaultWeight())
                    if (s.onboarded) Text("Total ${Money.fmt0(s.currency, total)}", style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Bold, color = ColorProvider(Ink)))
                }
                Spacer(GlanceModifier.height(8.dp))
                if (top.isEmpty()) Text(if (s.onboarded) "Aún no tienes categorías para gasto rápido." else "Abre Caudal para configurar tu reparto.",
                    style = TextStyle(fontSize = 13.sp, color = ColorProvider(Ink)))
                else top.chunked(2).forEach { row ->
                    Row(GlanceModifier.fillMaxWidth().defaultWeight()) {
                        row.forEach { e ->
                            val intent = Intent(context, QuickSpendActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                .putExtra(QuickAccess.EXTRA_CAT, e.id).setData(Uri.parse("caudal://widget/${e.id}"))
                            Column(
                                GlanceModifier.defaultWeight().fillMaxHeight().padding(2.dp)
                            ) {
                                Column(
                                    GlanceModifier.fillMaxSize().background(ColorProvider(Color(0xFFFFFFFF))).cornerRadius(16.dp).padding(horizontal = 10.dp, vertical = 6.dp).clickable(actionStartActivity(intent)),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(e.name, maxLines = 1, style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Medium, color = ColorProvider(Ink)))
                                    Text(QuickSpend.free(s.currency, e, d.txs, period), maxLines = 1, style = TextStyle(fontSize = 11.sp, color = ColorProvider(Mute)))
                                }
                            }
                        }
                        if (row.size == 1) Spacer(GlanceModifier.defaultWeight())
                    }
                }
            }
        }
    }
}

class CaudalWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = CaudalWidget()
}
