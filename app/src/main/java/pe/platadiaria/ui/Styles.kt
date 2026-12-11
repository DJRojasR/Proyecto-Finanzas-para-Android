package pe.platadiaria.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.BusinessCenter
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.DeliveryDining
import androidx.compose.material.icons.rounded.DirectionsBus
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.FamilyRestroom
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Handyman
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Laptop
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Paid
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.VolunteerActivism
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.Work
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import pe.platadiaria.data.Account
import pe.platadiaria.data.AccountIds
import pe.platadiaria.data.AccountKind
import pe.platadiaria.data.Profile
import pe.platadiaria.domain.Categories

/** Ícono + color de cada categoría. */
data class Look(val icon: ImageVector, val color: Color)

object Styles {

    fun category(name: String): Look = when (name) {
        // Gastos
        "Transporte" -> Look(Icons.Rounded.DirectionsBus, Color(0xFF2F6BFF))
        "Viajes" -> Look(Icons.Rounded.Flight, Color(0xFF0EA5E9))
        "Comida" -> Look(Icons.Rounded.Restaurant, Color(0xFFFF8A00))
        "Delivery" -> Look(Icons.Rounded.DeliveryDining, Color(0xFFFF3D71))
        "Estudios" -> Look(Icons.Rounded.School, Color(0xFF7B5CFA))
        "Alquiler" -> Look(Icons.Rounded.Home, Color(0xFF1F3A93))
        "Salud" -> Look(Icons.Rounded.LocalHospital, Color(0xFF17B890))
        "Trabajo" -> Look(Icons.Rounded.Handyman, Color(0xFF5E6AD2))
        "Entretenimiento" -> Look(Icons.Rounded.SportsEsports, Color(0xFFE53E9C))
        "Personal" -> Look(Icons.Rounded.Checkroom, Color(0xFFB45CE8))
        "Servicios" -> Look(Icons.Rounded.Wifi, Color(0xFF13A8C9))
        "Casa y familia" -> Look(Icons.Rounded.FamilyRestroom, Color(0xFFF2B705))
        Categories.OTROS_GASTOS -> Look(Icons.Rounded.MoreHoriz, Color(0xFF8A8AA3))
        // Ingresos
        "Padres" -> Look(Icons.Rounded.VolunteerActivism, Color(0xFF1FA463))
        "Familia" -> Look(Icons.Rounded.FamilyRestroom, Color(0xFF3BB273))
        "Sueldo" -> Look(Icons.Rounded.Payments, Color(0xFF1FA463))
        "Bonos" -> Look(Icons.Rounded.EmojiEvents, Color(0xFFF2B705))
        "Clientes" -> Look(Icons.Rounded.BusinessCenter, Color(0xFF2F6BFF))
        "Cachuelo" -> Look(Icons.Rounded.Work, Color(0xFF13A8C9))
        "Propina" -> Look(Icons.Rounded.Paid, Color(0xFF17B890))
        "Ventas" -> Look(Icons.Rounded.Storefront, Color(0xFFFF8A00))
        "Regalos" -> Look(Icons.Rounded.CardGiftcard, Color(0xFFE53E9C))
        Categories.OTROS_INGRESOS -> Look(Icons.Rounded.MoreHoriz, Color(0xFF1FA463))
        // Metas
        Categories.AHORRO, Categories.RETIRO -> Look(Icons.Rounded.Savings, Color(0xFF7B5CFA))
        Categories.TRANSFERENCIA -> Look(Icons.Rounded.SwapHoriz, Color(0xFF3D63F5))
        else -> Look(Icons.Rounded.MoreHoriz, Color(0xFF8A8AA3))
    }

    /** Color de cada opción del catálogo (colores aproximados de cada marca, sin logos). */
    private fun presetColor(key: String): Color? = when (key) {
        "efectivo" -> Color(0xFF1FA463)
        "yape" -> Color(0xFF742284)
        "plin" -> Color(0xFF00A6C8)
        "mercadopago" -> Color(0xFF00A0E3)
        "bim" -> Color(0xFFF08A00)
        "paypal" -> Color(0xFF003087)
        "banco" -> Color(0xFF2F6BFF)
        "bcp" -> Color(0xFF0033A0)
        "interbank" -> Color(0xFF00A651)
        "bbva" -> Color(0xFF004481)
        "scotiabank" -> Color(0xFFEC111A)
        "bn" -> Color(0xFFB71C1C)
        "banbif" -> Color(0xFF0062AE)
        "pichincha" -> Color(0xFFE0A800)
        "falabella" -> Color(0xFF2E7D32)
        "ripley" -> Color(0xFF5B2C83)
        "mibanco" -> Color(0xFF00A859)
        "cajaarequipa" -> Color(0xFFD32F2F)
        "cajahuancayo" -> Color(0xFFC62828)
        "cajapiura" -> Color(0xFF1565C0)
        "cajacusco" -> Color(0xFF8D1B3D)
        else -> null
    }

    private fun kindIcon(kind: AccountKind) = when (kind) {
        AccountKind.CASH -> Icons.Rounded.AccountBalanceWallet
        AccountKind.WALLET -> Icons.Rounded.Smartphone
        AccountKind.BANK -> Icons.Rounded.AccountBalance
        AccountKind.CREDIT -> Icons.Rounded.CreditCard
    }

    private fun kindColor(kind: AccountKind) = when (kind) {
        AccountKind.CASH -> Color(0xFF1FA463)
        AccountKind.WALLET -> Color(0xFF742284)
        AccountKind.BANK -> Color(0xFF2F6BFF)
        AccountKind.CREDIT -> Color(0xFF26265E)
    }

    /**
     * Ícono y color de una billetera. Manda lo que eligió el usuario (color/ícono propios);
     * si no eligió nada, se usa el del catálogo o, si es propia, el de su tipo.
     */
    fun account(a: Account?): Look {
        if (a == null) return Look(Icons.Rounded.AccountBalanceWallet, Color(0xFF8A8AA3))
        val base = look(a.kind, a.presetKey)
        return Look(
            icon = a.iconKey?.let { key -> accountIcons.firstOrNull { it.first == key }?.second } ?: base.icon,
            color = a.colorArgb?.let { Color(it.toInt()) } ?: base.color,
        )
    }

    /** Íconos que el usuario puede elegir para sus billeteras. */
    val accountIcons: List<Pair<String, ImageVector>> = listOf(
        "billetera" to Icons.Rounded.AccountBalanceWallet,
        "banco" to Icons.Rounded.AccountBalance,
        "celular" to Icons.Rounded.Smartphone,
        "tarjeta" to Icons.Rounded.CreditCard,
        "chanchito" to Icons.Rounded.Savings,
        "billetes" to Icons.Rounded.Payments,
        "moneda" to Icons.Rounded.Paid,
        "tienda" to Icons.Rounded.Storefront,
        "trabajo" to Icons.Rounded.Work,
        "casa" to Icons.Rounded.Home,
        "regalo" to Icons.Rounded.CardGiftcard,
        "estrella" to Icons.Rounded.EmojiEvents,
        "escudo" to Icons.Rounded.Shield,
        "viaje" to Icons.Rounded.Flight,
        "familia" to Icons.Rounded.FamilyRestroom,
        "estudios" to Icons.Rounded.School,
    )

    /** Colores que el usuario puede elegir para sus billeteras. */
    val accountColors: List<Long> = listOf(
        0xFF7B5CFA, 0xFF4F46E5, 0xFF2F6BFF, 0xFF0EA5E9, 0xFF00A6A6, 0xFF1FA463,
        0xFF65A30D, 0xFFE0A800, 0xFFF97316, 0xFFE11D48, 0xFFEC4899, 0xFFA21CAF,
        0xFF742284, 0xFF8D6E63, 0xFF26265E, 0xFF475569,
    )

    fun look(kind: AccountKind, presetKey: String): Look {
        val icon = if (presetKey == "plin") Icons.Rounded.PhoneAndroid else kindIcon(kind)
        return Look(icon, presetColor(presetKey) ?: kindColor(kind))
    }

    /** Compatibilidad: ícono por id de las 4 billeteras por defecto. */
    fun account(id: String): Look = account(AccountIds.defaults.firstOrNull { it.id == id })

    /** Íconos disponibles para las metas. */
    val goalIcons: List<Pair<String, String>> = listOf(
        "viaje" to "Viaje",
        "laptop" to "Laptop",
        "celular" to "Celular",
        "emergencia" to "Emergencia",
        "estudios" to "Estudios",
        "casa" to "Casa",
        "auto" to "Auto/moto",
        "regalo" to "Regalo",
        "otro" to "Otro",
    )

    fun goal(key: String): Look = when (key) {
        "viaje" -> Look(Icons.Rounded.Flight, Color(0xFF2F6BFF))
        "laptop" -> Look(Icons.Rounded.Laptop, Color(0xFF7B5CFA))
        "celular" -> Look(Icons.Rounded.Smartphone, Color(0xFFE53E9C))
        "emergencia" -> Look(Icons.Rounded.Shield, Color(0xFFE5484D))
        "estudios" -> Look(Icons.Rounded.School, Color(0xFFFF8A00))
        "casa" -> Look(Icons.Rounded.Home, Color(0xFF1F3A93))
        "auto" -> Look(Icons.Rounded.DirectionsCar, Color(0xFF13A8C9))
        "regalo" -> Look(Icons.Rounded.CardGiftcard, Color(0xFFF2B705))
        else -> Look(Icons.Rounded.Savings, Color(0xFF1FA463))
    }

    fun profile(p: Profile): Look = when (p) {
        Profile.ESTUDIANTE -> Look(Icons.Rounded.School, Color(0xFF7B5CFA))
        Profile.SUELDO -> Look(Icons.Rounded.Payments, Color(0xFF1FA463))
        Profile.INDEPENDIENTE -> Look(Icons.Rounded.BusinessCenter, Color(0xFF2F6BFF))
    }
}
