package pl.sebastiankuzyk.playshelf.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object ShelfColors {
    val bg = Color(0xFF0E0E10)
    val surface = Color(0xFF16161A)
    val surfaceHigh = Color(0xFF222228)
    val accent = Color(0xFFED1C24)
    val text = Color(0xFFF4F4F5)
    val muted = Color(0xFF9C9CA6)
    val line = Color(0xFF2E2E36)
    val success = Color(0xFF3DDC97)
    val wishlist = Color(0xFFE6B450)
    val backlog = Color(0xFF8EB4FF)
    val dropped = Color(0xFF8A8A93)
}

private val scheme = darkColorScheme(
    primary = ShelfColors.accent,
    onPrimary = Color.White,
    secondary = ShelfColors.wishlist,
    onSecondary = Color(0xFF1A1A1A),
    background = ShelfColors.bg,
    onBackground = ShelfColors.text,
    surface = ShelfColors.surface,
    onSurface = ShelfColors.text,
    surfaceVariant = ShelfColors.surfaceHigh,
    onSurfaceVariant = ShelfColors.muted,
    outline = ShelfColors.line,
    error = ShelfColors.accent,
    onError = Color.White
)

@Composable
fun PlayShelfTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = scheme,
        typography = Typography(),
        content = content
    )
}
