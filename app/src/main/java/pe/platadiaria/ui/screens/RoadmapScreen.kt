package pe.platadiaria.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import pe.platadiaria.ui.AppCard
import pe.platadiaria.ui.CircleIconButton
import pe.platadiaria.ui.FinanzasViewModel
import pe.platadiaria.ui.Nav
import pe.platadiaria.ui.PrimaryButton
import pe.platadiaria.ui.fieldColors
import pe.platadiaria.ui.theme.Borde
import pe.platadiaria.ui.theme.Morado
import pe.platadiaria.ui.theme.MoradoSuave
import pe.platadiaria.ui.theme.Tarjeta
import pe.platadiaria.ui.theme.TextoSuave
import pe.platadiaria.ui.theme.Verde

/**
 * PANTALLA "PRÓXIMAMENTE": recordatorio de lo que viene después de la beta.
 * Para cambiar la lista, edita [roadmap] (y ROADMAP.md en la raíz del proyecto).
 */
data class RoadmapItem(val id: String, val title: String, val detail: String = "")
data class RoadmapSection(val title: String, val subtitle: String, val items: List<RoadmapItem>, val highlight: Boolean = false)

/** Lo que ya se hizo en la versión 0.2 (se muestra con check verde). */
val doneInThisVersion = listOf(
    "Elegir tipo de persona al entrar (estudiante, sueldo fijo, independiente)",
    "Categorías y textos que cambian según el perfil",
    "Calendario de pago: semanal, quincenal, mensual o fecha exacta",
    "Varias metas de ahorro con aportes y retiros",
    "Editar y eliminar movimientos",
    "Análisis semanal y mensual con gráfico de dona",
    "Intro animada y splash al abrir la app (0.3)",
    "Animaciones: tarjetas que entran, montos que cuentan, botones con rebote (0.3)",
    "Aviso flotante y vibración al guardar; confeti al completar una meta (0.3)",
    "Registro por pasos: gasto o ingreso → categoría → monto, todo animado (0.4)",
    "Tu nombre en el saludo; se puede cambiar en Ajustes (0.5)",
    "Sueldo: monto y día de pago al empezar; aviso para registrarlo con un toque (0.5)",
    "\"¿Recibiste plata?\" en un bloque verde con cuadritos grandes (0.5)",
    "Pagos fijos mensuales y deudas en cuotas, con botón Pagar y aviso en Inicio (0.6)",
    "Mover plata entre billeteras (cajero, pasar a Yape) sin contar como gasto (0.6)",
    "Elegir la fecha del gasto: hoy, ayer u otra (0.6)",
    "Los datos ya no se borran al actualizar la app (0.6)",
    "Botón Gastos | Ingresos animado en Inicio (0.7)",
    "Bancos y billeteras de Perú + propias, y tarjetas de crédito con deuda y día de pago (0.7)",
    "Presupuesto mensual por categoría con avisos al 80 % y al pasarte (0.7)",
    "Gratificación y CTS: aviso, registro y reparto; fondo de emergencia opcional (0.7)",
    "Mi plan de gastos: cuánto gastas al día, semana o mes en cada cosa (0.8)",
    "Notificaciones: mañana, noche, pagos por vencer, gratificación y CTS (0.8)",
    "Cuestionario interactivo por perfil (estudiante, trabajador, independiente) que arma la app (0.9)",
    "Sobres por categoría, fuentes de ingreso, cierre de mes y racha con congelamientos (2.0)",
    "Inicio claro: \"Hoy puedes gastar\" en grande, con un mensaje según cómo vas (0.10)",
    "¿Puedo comprarlo?: escribe un precio y mira cómo te deja hoy y los próximos días (0.10)",
    "Pronóstico: con cuánto llegas a tu próxima plata si sigues a tu ritmo (0.10)",
    "Avisos inteligentes: gastas más de lo normal en algo, vas mejor que el mes pasado (0.10)",
    "Interruptor en Ajustes para usar solo sobres, sin monto diario (0.10)",
    "Campanita de avisos al lado de Ajustes (0.10)",
    "Billeteras personalizables: tu nombre, color e ícono; Yape y Plin ya no vienen por defecto (0.11)",
    "Exportar movimientos a CSV (Excel / Google Sheets) desde Ajustes (0.12)",
    "Deshacer después de guardar un gasto o ingreso (0.12)",
    "Cierre de mes con \"Decidir después\" (0.12)",
    "La animación de entrada solo la primera vez y colores con mejor contraste (0.12)",
)

val roadmap = listOf(
    RoadmapSection(
        title = "Versión 2: más para quien tiene sueldo fijo",
        subtitle = "Presupuesto, gratificación, CTS y fondo de emergencia ya están. Lo que sigue:",
        highlight = true,
        items = listOf(
            RoadmapItem("v2_cuotas_tarjeta", "Compras en cuotas con tarjeta", "Ver cuánto pagas cada mes por compras en cuotas."),
            RoadmapItem("v2_estado_cuenta", "Fecha de cierre de la tarjeta", "Separar lo que va en este estado de cuenta y en el siguiente."),
            RoadmapItem("v2_presupuesto_total", "Límite total del mes", "Además de los límites por categoría."),
        ),
    ),
    RoadmapSection(
        title = "Mejoras para todos",
        subtitle = "Para que registrar sea aún más fácil.",
        items = listOf(
            RoadmapItem("b_voz", "Registro por voz", "Dictar \"menú 12\" sin escribir."),
            RoadmapItem("b_cobro", "Recordatorios de cobro", "Avisar cuándo deben devolverte plata."),
            RoadmapItem("b_retos", "Retos", "Una semana sin delivery, ahorrar S/ 100 en un mes."),
            RoadmapItem("b_calendario", "Calendario financiero", "Ver en qué días recibiste y gastaste."),
            RoadmapItem("b_exportar", "Exportar a Excel o PDF"),
            RoadmapItem("b_ia", "Registro con IA", "Entender frases más libres que las reglas actuales."),
            RoadmapItem("b_oscuro", "Modo oscuro"),
            RoadmapItem("b_racha", "Racha de días registrando", "🔥 5 días seguidos: motiva a volver cada día."),
            RoadmapItem("b_logros", "Logros e insignias", "Primera meta, semana sin delivery, 30 días registrando…"),
            RoadmapItem("b_widget", "Widget en la pantalla del celular", "Ver \"Hoy puedes gastar\" sin abrir la app."),
        ),
    ),
    RoadmapSection(
        title = "Futuro",
        subtitle = "Más grande; solo si la beta funciona.",
        items = listOf(
            RoadmapItem("f_compartido", "Cuentas compartidas", "Familia o pareja registrando juntos."),
            RoadmapItem("f_nube", "Respaldo en la nube y varios dispositivos"),
            RoadmapItem("f_banco", "Sincronización bancaria"),
        ),
    ),
)

@Composable
fun RoadmapScreen(vm: FinanzasViewModel, nav: Nav) {
    val settings by vm.settings.collectAsState()
    var idea by remember { mutableStateOf("") }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 40.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Row(
                Modifier.statusBarsPadding().padding(top = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CircleIconButton(Icons.Rounded.ArrowBack, "Volver", onClick = nav.back)
                Spacer(Modifier.width(14.dp))
                Column {
                    Text("Próximamente", style = MaterialTheme.typography.titleLarge)
                    Text("Marca lo que ya decidiste hacer.", style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        item {
            AppCard(Modifier.fillMaxWidth()) {
                Text("Listo hasta ahora", style = MaterialTheme.typography.titleMedium, color = Verde)
                Spacer(Modifier.height(8.dp))
                doneInThisVersion.forEach {
                    Row(Modifier.padding(vertical = 4.dp)) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = Verde, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(it, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }

        roadmap.forEach { section ->
            item(key = section.title) {
                AppCard(Modifier.fillMaxWidth(), color = if (section.highlight) MoradoSuave else Tarjeta) {
                    Text(section.title, style = MaterialTheme.typography.titleMedium, color = if (section.highlight) Morado else MaterialTheme.colorScheme.onSurface)
                    Text(section.subtitle, style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(8.dp))
                    section.items.forEach { ri ->
                        val checked = ri.id in settings.roadmapChecked
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { vm.toggleRoadmap(ri.id) }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(if (checked) Morado else Color.White)
                                    .border(1.5.dp, if (checked) Morado else Borde, CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (checked) Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(ri.title, style = MaterialTheme.typography.titleSmall)
                                if (ri.detail.isNotBlank()) Text(ri.detail, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }

        item {
            AppCard(Modifier.fillMaxWidth()) {
                Text("Mis ideas", style = MaterialTheme.typography.titleMedium)
                Text("Anota lo que se te ocurra mientras pruebas la beta.", style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = idea,
                    onValueChange = { idea = it },
                    placeholder = { Text("Ej: que avise si gasto mucho en taxi", color = TextoSuave) },
                    shape = RoundedCornerShape(16.dp),
                    colors = fieldColors(),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(10.dp))
                PrimaryButton("Anotar idea", onClick = { vm.addIdea(idea); idea = "" }, enabled = idea.isNotBlank())
            }
        }

        itemsIndexed(settings.ideas) { index, text ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("• $text", modifier = Modifier.weight(1f).padding(start = 8.dp))
                IconButton(onClick = { vm.removeIdea(index) }) {
                    Icon(Icons.Rounded.Delete, contentDescription = "Borrar idea", tint = TextoSuave)
                }
            }
        }
    }
}
