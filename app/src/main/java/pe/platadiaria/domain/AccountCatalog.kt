package pe.platadiaria.domain

import pe.platadiaria.data.AccountKind

/** Una opción del catálogo de billeteras (el color e ícono están en ui/Styles.kt). */
data class AccountPreset(val key: String, val name: String, val kind: AccountKind)

/**
 * Catálogo de billeteras de Perú para elegir rápido.
 * Si falta alguna, el usuario puede crear una con nombre libre ("custom").
 */
object AccountCatalog {

    val wallets = listOf(
        AccountPreset("yape", "Yape", AccountKind.WALLET),
        AccountPreset("plin", "Plin", AccountKind.WALLET),
        AccountPreset("mercadopago", "Mercado Pago", AccountKind.WALLET),
        AccountPreset("bim", "BIM", AccountKind.WALLET),
        AccountPreset("paypal", "PayPal", AccountKind.WALLET),
    )

    val banks = listOf(
        AccountPreset("bcp", "BCP", AccountKind.BANK),
        AccountPreset("interbank", "Interbank", AccountKind.BANK),
        AccountPreset("bbva", "BBVA", AccountKind.BANK),
        AccountPreset("scotiabank", "Scotiabank", AccountKind.BANK),
        AccountPreset("bn", "Banco de la Nación", AccountKind.BANK),
        AccountPreset("banbif", "BanBif", AccountKind.BANK),
        AccountPreset("pichincha", "Banco Pichincha", AccountKind.BANK),
        AccountPreset("falabella", "Banco Falabella", AccountKind.BANK),
        AccountPreset("ripley", "Banco Ripley", AccountKind.BANK),
        AccountPreset("mibanco", "Mibanco", AccountKind.BANK),
        AccountPreset("cajaarequipa", "Caja Arequipa", AccountKind.BANK),
        AccountPreset("cajahuancayo", "Caja Huancayo", AccountKind.BANK),
        AccountPreset("cajapiura", "Caja Piura", AccountKind.BANK),
        AccountPreset("cajacusco", "Caja Cusco", AccountKind.BANK),
    )

    /** Tarjetas de crédito: se arma con el nombre del banco ("Tarjeta BCP"). */
    val cardBanks = listOf("bcp", "interbank", "bbva", "scotiabank", "falabella", "ripley", "banbif", "pichincha")

    val all: List<AccountPreset> = wallets + banks

    fun find(key: String): AccountPreset? = all.firstOrNull { it.key == key }

    fun kindLabel(kind: AccountKind): String = when (kind) {
        AccountKind.CASH -> "Efectivo"
        AccountKind.WALLET -> "Billetera digital"
        AccountKind.BANK -> "Cuenta bancaria"
        AccountKind.CREDIT -> "Tarjeta de crédito"
    }
}
