package pe.platadiaria.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import pe.platadiaria.data.Account
import pe.platadiaria.data.AccountIds

/**
 * Billeteras del usuario, disponibles en cualquier pantalla sin pasarlas a mano.
 * Se llenan en PlataApp (MainShell).
 */
val LocalAccounts = compositionLocalOf { AccountIds.defaults }

/** Billeteras visibles (no archivadas). */
@Composable
fun activeAccounts(): List<Account> = LocalAccounts.current.filter { !it.archived }

@Composable
fun accountOf(id: String?): Account? = LocalAccounts.current.firstOrNull { it.id == id }

/** Nombre de una billetera por su id ("BCP", "Yape"…). */
@Composable
fun accountName(id: String?): String = accountOf(id)?.name ?: AccountIds.label(id ?: "")
