package pe.platadiaria.notify

import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import pe.platadiaria.ui.QuickSpendActivity

/** Tile "Gasto Caudal" de Ajustes rápidos: abre el mismo panel de gasto rápido. */
class QuickTileService : TileService() {
    override fun onStartListening() {
        qsTile?.apply { state = Tile.STATE_ACTIVE; label = "Gasto Caudal"; updateTile() }
    }

    @Suppress("DEPRECATION")
    override fun onClick() {
        val intent = Intent(this, QuickSpendActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (Build.VERSION.SDK_INT >= 34) startActivityAndCollapse(PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT))
        else startActivityAndCollapse(intent)
    }
}
