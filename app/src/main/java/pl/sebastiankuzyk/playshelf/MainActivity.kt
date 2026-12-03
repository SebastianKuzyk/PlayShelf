package pl.sebastiankuzyk.playshelf

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pl.sebastiankuzyk.playshelf.ui.auth.AuthScreen
import pl.sebastiankuzyk.playshelf.ui.nav.PlayShelfApp
import pl.sebastiankuzyk.playshelf.ui.theme.PlayShelfTheme
import pl.sebastiankuzyk.playshelf.ui.theme.ShelfColors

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
                val ready by container.auth.ready.collectAsStateWithLifecycle()
                val account by container.auth.account.collectAsStateWithLifecycle()
                when {
                    !ready -> Box(Modifier.fillMaxSize().background(ShelfColors.bg))
                    account == null -> AuthScreen(container)
                    else -> PlayShelfApp(container)
                }
            }
        }
    }
}
