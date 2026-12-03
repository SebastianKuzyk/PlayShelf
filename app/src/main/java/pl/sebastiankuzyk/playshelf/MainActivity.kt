package pl.sebastiankuzyk.playshelf

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import pl.sebastiankuzyk.playshelf.ui.nav.PlayShelfApp
import pl.sebastiankuzyk.playshelf.ui.theme.PlayShelfTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        val container = (application as PlayShelfApplication).container
        setContent {
            PlayShelfTheme {
                PlayShelfApp(container)
            }
        }
    }
}
