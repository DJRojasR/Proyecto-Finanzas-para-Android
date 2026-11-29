package pe.platadiaria.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.BusinessCenter
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Checkroom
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
import androidx.compose.material.icons.rounded.VolunteerActivism
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.Work
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import pe.platadiaria.data.AccountIds
import pe.platadiaria.data.Profile
import pe.platadiaria.domain.Categories

/** Ícono + color de cada categoría. */
data class Look(val icon: ImageVector, val color: Color)

object Styles {

    fun category(name: String): Look = when (name) {
        // Gastos
        "Transporte" -> Look(Icons.Rounded.DirectionsBus, Color(0xFF2F6BFF))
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
        else -> Look(Icons.Rounded.MoreHoriz, Color(0xFF8A8AA3))
    }

    fun account(id: String): Look = when (id) {
        AccountIds.EFECTIVO -> Look(Icons.Rounded.AccountBalanceWallet, Color(0xFF1FA463))
        AccountIds.YAPE -> Look(Icons.Rounded.Smartphone, Color(0xFF742284))
        AccountIds.PLIN -> Look(Icons.Rounded.PhoneAndroid, Color(0xFF00A6C8))
        AccountIds.BANCO -> Look(Icons.Rounded.AccountBalance, Color(0xFF2F6BFF))
        else -> Look(Icons.Rounded.AccountBalanceWallet, Color(0xFF8A8AA3))
    }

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
