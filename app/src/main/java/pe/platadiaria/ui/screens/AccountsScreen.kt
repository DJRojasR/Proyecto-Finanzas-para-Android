package pe.platadiaria.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import pe.platadiaria.data.Account
import pe.platadiaria.data.AccountKind
import pe.platadiaria.domain.AccountCatalog
import pe.platadiaria.domain.AccountPreset
import pe.platadiaria.domain.Money
import pe.platadiaria.ui.DayOfMonthPicker
import pe.platadiaria.ui.FinanzasViewModel
import pe.platadiaria.ui.IconTile
import pe.platadiaria.ui.MoneyField
import pe.platadiaria.ui.PillTabs
import pe.platadiaria.ui.PrimaryButton
import pe.platadiaria.ui.Styles
import pe.platadiaria.ui.activeAccounts
import pe.platadiaria.ui.entrance
import pe.platadiaria.ui.fieldColors
import pe.platadiaria.ui.pressScale
import pe.platadiaria.ui.rememberEntranceState
import pe.platadiaria.ui.soles
import pe.platadiaria.ui.theme.Morado
import pe.platadiaria.ui.theme.MoradoSuave
import pe.platadiaria.ui.theme.Rojo
import pe.platadiaria.ui.theme.TextoSuave

/** Qué se está mostrando dentro de la hoja. */
private sealed interface AccMode {
    data object List : AccMode
    data object Pick : AccMode
    /** Nueva billetera desde el catálogo (o propia si preset.key == "custom"). */
    data class New(val preset: AccountPreset) : AccMode
    data class Edit(val account: Account) : AccMode
}

private fun AccMode.depth() = when (this) {
    AccMode.List -> 0
    AccMode.Pick -> 1
    else -> 2
}

/** Hoja "Mis billeteras": ver, agregar (catálogo de Perú, tarjetas, propias), editar y quitar. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountsSheet(vm: FinanzasViewModel, onDismiss: () -> Unit, onToast: (String) -> Unit) {
    var mode by remember { mutableStateOf<AccMode>(AccMode.List) }
    val dash by vm.dashboard.collectAsState()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color.White,
    ) {
        AnimatedContent(
            targetState = mode,
            transitionSpec = {
                val forward = targetState.depth() >= initialState.depth()
                (slideInHorizontally(tween(300)) { w -> if (forward) w / 2 else -w / 2 } + fadeIn(tween(250)))
                    .togetherWith(slideOutHorizontally(tween(250)) { w -> if (forward) -w / 3 else w / 3 } + fadeOut(tween(160)))
                    .using(SizeTransform(clip = false))
            },
            label = "accountsSheet",
        ) { m ->
            Column(
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .imePadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                when (m) {
                    AccMode.List -> AccountList(
                        balances = dash.balances,
                        onEdit = { mode = AccMode.Edit(it) },
                        onAdd = { mode = AccMode.Pick },
                    )
                    AccMode.Pick -> PresetPicker(
                        onBack = { mode = AccMode.List },
                        onPick = { mode = AccMode.New(it) },
                    )
                    is AccMode.New -> AccountForm(
                        title = if (m.preset.kind == AccountKind.CREDIT) "Nueva tarjeta" else "Nueva billetera",
                        initial = null,
                        preset = m.preset,
                        currentBalance = 0L,
                        onBack = { mode = AccMode.Pick },
                        onSave = { name, kind, current, limit, payDay, color, icon ->
                            vm.addAccount(name, kind, m.preset.key, current, limit, payDay, color, icon)
                            onToast("$name agregada")
                            mode = AccMode.List
                        },
                        onRemove = null,
                    )
                    is AccMode.Edit -> AccountForm(
                        title = "Editar ${m.account.name}",
                        initial = m.account,
                        preset = AccountPreset(m.account.presetKey, m.account.name, m.account.kind),
                        currentBalance = dash.balances[m.account.id] ?: 0L,
                        onBack = { mode = AccMode.List },
                        onSave = { name, kind, current, limit, payDay, color, icon ->
                            vm.updateAccount(
                                m.account.copy(
                                    name = name.trim(), kind = kind, creditLimitCents = limit, payDay = payDay,
                                    colorArgb = color, iconKey = icon,
                                ),
                            )
                            // "current" es lo que tiene ahora (en tarjetas, lo que debe en positivo)
                            vm.setCurrentBalances(mapOf(m.account.id to if (kind == AccountKind.CREDIT) -current else current))
                            onToast("Cambios guardados")
                            mode = AccMode.List
                        },
                        onRemove = {
                            vm.removeAccount(m.account) { msg -> onToast(msg) }
                            mode = AccMode.List
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun AccountList(balances: Map<String, Long>, onEdit: (Account) -> Unit, onAdd: () -> Unit) {
    val enter = rememberEntranceState()
    Text("Mis billeteras", style = MaterialTheme.typography.titleLarge, modifier = Modifier.entrance(enter, 0))
    Text("Toca una para editarla.", style = MaterialTheme.typography.bodySmall)
    activeAccounts().forEachIndexed { i, a ->
        val bal = balances[a.id] ?: 0L
        val interaction = remember { MutableInteractionSource() }
        Row(
            Modifier
                .entrance(enter, i + 1)
                .pressScale(interaction, pressedScale = 0.97f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(Color(0xFFF6F5FB))
                .clickable(interactionSource = interaction, indication = LocalIndication.current) { onEdit(a) }
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconTile(Styles.account(a), size = 44.dp, solid = true)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(a.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(AccountCatalog.kindLabel(a.kind), style = MaterialTheme.typography.bodySmall)
            }
            if (a.kind == AccountKind.CREDIT) {
                Text(
                    if (bal < 0) "Debes ${soles(-bal)}" else "Sin deuda",
                    style = MaterialTheme.typography.titleSmall,
                    color = if (bal < 0) Rojo else TextoSuave,
                )
            } else {
                Text(soles(bal), style = MaterialTheme.typography.titleSmall)
            }
        }
    }
    Spacer(Modifier.height(4.dp))
    PrimaryButton("+ Agregar billetera o tarjeta", onClick = onAdd)
}

@Composable
private fun PresetPicker(onBack: () -> Unit, onPick: (AccountPreset) -> Unit) {
    val enter = rememberEntranceState()
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.entrance(enter, 0)) {
        IconButton(onClick = onBack) { Icon(Icons.Rounded.ArrowBack, contentDescription = "Volver") }
        Text("¿Qué quieres agregar?", style = MaterialTheme.typography.titleLarge)
    }

    Section("Crea la tuya", Modifier.entrance(enter, 1)) {
        Text(
            "Ponle el nombre, color e ícono que quieras. Sirve para cualquier banco o app de cualquier país.",
            style = MaterialTheme.typography.bodySmall,
        )
        PresetGrid(
            listOf(
                AccountPreset("custom", "Billetera o app", AccountKind.WALLET),
                AccountPreset("custom", "Cuenta de banco", AccountKind.BANK),
                AccountPreset("efectivo", "Efectivo", AccountKind.CASH),
            ),
            onPick,
        )
    }
    Section("Billeteras digitales", Modifier.entrance(enter, 2)) {
        PresetGrid(AccountCatalog.wallets, onPick)
    }
    Section("Bancos y cajas de Perú", Modifier.entrance(enter, 2)) {
        PresetGrid(AccountCatalog.banks, onPick)
    }
    Section("Tarjeta de crédito", Modifier.entrance(enter, 3)) {
        val cards = AccountCatalog.cardBanks.mapNotNull { AccountCatalog.find(it) }
            .map { AccountPreset(it.key, "Tarjeta ${it.name}", AccountKind.CREDIT) } +
            AccountPreset("custom", "Otra tarjeta", AccountKind.CREDIT)
        PresetGrid(cards, onPick)
    }
}

@Composable
private fun Section(title: String, modifier: Modifier, content: @Composable () -> Unit) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, style = MaterialTheme.typography.titleSmall, color = TextoSuave)
        content()
    }
}

/** Cuadrícula de 3 columnas con las opciones del catálogo. */
@Composable
private fun PresetGrid(items: List<AccountPreset>, onPick: (AccountPreset) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items.chunked(3).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { p ->
                    val look = Styles.look(p.kind, p.key)
                    val interaction = remember { MutableInteractionSource() }
                    Column(
                        Modifier
                            .weight(1f)
                            .pressScale(interaction)
                            .clip(RoundedCornerShape(16.dp))
                            .background(look.color.copy(alpha = 0.10f))
                            .clickable(interactionSource = interaction, indication = LocalIndication.current) { onPick(p) }
                            .padding(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(Modifier.size(34.dp).clip(CircleShape).background(look.color), contentAlignment = Alignment.Center) {
                            Icon(look.icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(p.name, style = MaterialTheme.typography.labelMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
                repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

/** Formulario para crear o editar una billetera/tarjeta. */
@Composable
private fun AccountForm(
    title: String,
    initial: Account?,
    preset: AccountPreset,
    currentBalance: Long,
    onBack: () -> Unit,
    onSave: (name: String, kind: AccountKind, current: Long, limit: Long?, payDay: Int?, colorArgb: Long?, iconKey: String?) -> Unit,
    onRemove: (() -> Unit)?,
) {
    val enter = rememberEntranceState()
    var name by remember { mutableStateOf(initial?.name ?: if (preset.key == "custom") "" else preset.name) }
    var kind by remember { mutableStateOf(initial?.kind ?: preset.kind) }
    val isCredit = kind == AccountKind.CREDIT
    var amount by remember {
        mutableStateOf(
            when {
                initial == null -> ""
                isCredit -> if (currentBalance < 0) Money.toInput(-currentBalance) else "0"
                else -> Money.toInput(currentBalance)
            },
        )
    }
    var limit by remember { mutableStateOf(initial?.creditLimitCents?.let { Money.toInput(it) } ?: "") }
    var payDay by remember { mutableIntStateOf(initial?.payDay ?: 5) }
    val canChooseKind = initial == null && preset.key == "custom" && preset.kind != AccountKind.CREDIT
    var colorArgb by remember { mutableStateOf(initial?.colorArgb) }
    var iconKey by remember { mutableStateOf(initial?.iconKey) }
    val look = Styles.account(
        Account(
            id = "preview", initialCents = 0, name = name, kind = kind, presetKey = preset.key,
            colorArgb = colorArgb, iconKey = iconKey,
        ),
    )
    val baseLook = Styles.look(kind, preset.key)

    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.entrance(enter, 0)) {
        IconButton(onClick = onBack) { Icon(Icons.Rounded.ArrowBack, contentDescription = "Volver") }
        Text(title, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }

    // Vista previa: así se verá en "Mis billeteras"
    Box(Modifier.fillMaxWidth().entrance(enter, 0), contentAlignment = Alignment.Center) {
        WalletPreview(look, name.ifBlank { preset.name.ifBlank { "Mi billetera" } }, AccountCatalog.kindLabel(kind))
    }

    OutlinedTextField(
        value = name,
        onValueChange = { if (it.length <= 28) name = it },
        label = { Text("Nombre") },
        placeholder = { Text("Ej: Ahorros BCP, Caja de mi mamá") },
        singleLine = true,
        shape = RoundedCornerShape(16.dp),
        colors = fieldColors(),
        modifier = Modifier.fillMaxWidth().entrance(enter, 1),
    )

    if (canChooseKind) {
        PillTabs(
            options = listOf("Billetera", "Banco", "Efectivo"),
            selected = when (kind) { AccountKind.BANK -> 1; AccountKind.CASH -> 2; else -> 0 },
            onSelect = { kind = when (it) { 1 -> AccountKind.BANK; 2 -> AccountKind.CASH; else -> AccountKind.WALLET } },
            modifier = Modifier.fillMaxWidth(),
        )
    }

    Column(Modifier.entrance(enter, 2)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Color", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
            if (colorArgb != null) {
                Text(
                    "Usar el original",
                    style = MaterialTheme.typography.labelMedium,
                    color = Morado,
                    modifier = Modifier.clickable { colorArgb = null },
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        ColorPicker(
            selected = colorArgb,
            original = baseLook.color,
            onPick = { colorArgb = it },
        )
    }

    Column(Modifier.entrance(enter, 2)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Ícono", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
            if (iconKey != null) {
                Text(
                    "Usar el original",
                    style = MaterialTheme.typography.labelMedium,
                    color = Morado,
                    modifier = Modifier.clickable { iconKey = null },
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        IconPicker(selected = iconKey, color = look.color, onPick = { iconKey = it })
    }

    Box(Modifier.entrance(enter, 2)) {
        MoneyField(
            value = amount,
            onValueChange = { amount = it },
            label = if (isCredit) "¿Cuánto debes ahora?" else "¿Cuánto tienes ahora?",
            supportingText = if (isCredit) "Lo que ya gastaste con la tarjeta y aún no pagas." else null,
        )
    }

    if (isCredit) {
        Box(Modifier.entrance(enter, 3)) {
            MoneyField(value = limit, onValueChange = { limit = it }, label = "Línea de crédito (opcional)")
        }
        Column(Modifier.entrance(enter, 4)) {
            Text("¿Qué día pagas la tarjeta cada mes?", style = MaterialTheme.typography.titleSmall)
            Text("Te avisamos unos días antes.", style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.height(8.dp))
            DayOfMonthPicker(day = payDay, onDay = { payDay = it })
        }
        Text(
            "Lo que compres con la tarjeta cuenta como gasto del día, y la deuda se descuenta de lo que tienes. " +
                "Para pagarla, usa \"Mover\" desde tu banco a la tarjeta.",
            style = MaterialTheme.typography.bodySmall,
        )
    }

    Box(Modifier.entrance(enter, 5)) {
        PrimaryButton(
            text = if (initial == null) "Agregar" else "Guardar",
            enabled = name.isNotBlank(),
            onClick = {
                onSave(
                    name,
                    kind,
                    Money.parseCents(amount) ?: 0L,
                    if (isCredit) Money.parseCents(limit)?.takeIf { it > 0 } else null,
                    if (isCredit) payDay else null,
                    colorArgb,
                    iconKey,
                )
            },
        )
    }
    if (onRemove != null) {
        TextButton(onClick = onRemove, modifier = Modifier.fillMaxWidth()) {
            Text("Quitar esta billetera", color = Rojo)
        }
    }
}

@Composable
private fun MiniStep(icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    Box(
        Modifier.size(38.dp).clip(CircleShape).background(MoradoSuave).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = Morado)
    }
}

/** Tarjetita de vista previa con el color y el ícono elegidos. */
@Composable
private fun WalletPreview(look: pe.platadiaria.ui.Look, name: String, kindLabel: String) {
    Column(
        Modifier
            .width(150.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(Brush.verticalGradient(listOf(look.color.copy(alpha = 0.18f), Color.White)))
            .border(1.dp, look.color.copy(alpha = 0.25f), RoundedCornerShape(22.dp))
            .padding(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier.size(48.dp).clip(CircleShape).background(look.color),
            contentAlignment = Alignment.Center,
        ) { Icon(look.icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp)) }
        Spacer(Modifier.height(8.dp))
        Text(name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(kindLabel, style = MaterialTheme.typography.bodySmall, maxLines = 1)
    }
}

/** Paleta de colores: 8 por fila; el elegido lleva un check. */
@Composable
private fun ColorPicker(selected: Long?, original: Color, onPick: (Long) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Styles.accountColors.chunked(8).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                row.forEach { argb ->
                    val c = Color(argb.toInt())
                    val isOn = selected == argb || (selected == null && c == original)
                    Box(
                        Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(c)
                            .border(if (isOn) 3.dp else 0.dp, if (isOn) Color.White else Color.Transparent, CircleShape)
                            .clickable { onPick(argb) },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (isOn) Icon(Icons.Rounded.Check, contentDescription = "Elegido", tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

/** Íconos para elegir: 8 por fila, pintados con el color actual. */
@Composable
private fun IconPicker(selected: String?, color: Color, onPick: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Styles.accountIcons.chunked(8).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                row.forEach { (key, icon) ->
                    val isOn = selected == key
                    Box(
                        Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(if (isOn) color else color.copy(alpha = 0.10f))
                            .clickable { onPick(key) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(icon, contentDescription = key, tint = if (isOn) Color.White else color, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}
