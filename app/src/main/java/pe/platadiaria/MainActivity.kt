package pe.platadiaria

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import pe.platadiaria.ui.PlataApp
import pe.platadiaria.ui.theme.PlataTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        // Splash del sistema: se ve al tocar el ícono y da paso a la intro animada (ui/Intro.kt).
        installSplashScreen()
        // Íconos claros mientras dura la intro (fondo azul noche).
        // Al terminar, PlataApp cambia a íconos oscuros (fondo claro de la app).
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        setContent {
            PlataTheme {
                PlataApp()
            }
        }
    }
}
