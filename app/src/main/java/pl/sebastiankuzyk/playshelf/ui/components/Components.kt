package pl.sebastiankuzyk.playshelf.ui.components

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import pl.sebastiankuzyk.playshelf.R
import pl.sebastiankuzyk.playshelf.domain.GameStatus
import pl.sebastiankuzyk.playshelf.domain.LoadError
import pl.sebastiankuzyk.playshelf.ui.theme.ShelfColors

@Composable
fun loadErrorText(error: LoadError): String = stringResource(
    when (error) {
        LoadError.Offline -> R.string.error_offline
        LoadError.RawgRejected -> R.string.error_key
        LoadError.RawgMissing -> R.string.error_key_missing
        LoadError.NotFound -> R.string.error_not_found
        LoadError.RateLimit -> R.string.error_rate
        LoadError.Other -> R.string.error_other
    }
)

@Composable
fun GameStatus.label(): String = stringResource(
    when (this) {
        GameStatus.PLAYING -> R.string.status_playing
        GameStatus.COMPLETED -> R.string.status_completed
        GameStatus.BACKLOG -> R.string.status_backlog
        GameStatus.DROPPED -> R.string.status_dropped
        GameStatus.WISHLIST -> R.string.status_wishlist
    }
)

fun GameStatus.color(): Color = when (this) {
    GameStatus.PLAYING -> ShelfColors.accent
    GameStatus.COMPLETED -> ShelfColors.success
    GameStatus.BACKLOG -> ShelfColors.backlog
    GameStatus.DROPPED -> ShelfColors.dropped
    GameStatus.WISHLIST -> ShelfColors.wishlist
}

fun tierColors(tier: String): Pair<Color, Color> = when (tier) {
    "S" -> Color(0xFFFFD166) to Color(0xFF1A1A1A)
    "A" -> ShelfColors.accent to Color.White
    "B" -> Color(0xFFF08A24) to Color(0xFF1A1A1A)
    "C" -> Color(0xFFE6C15A) to Color(0xFF1A1A1A)
    "D" -> Color(0xFF7F8EA3) to Color.White
    else -> Color(0xFF5C5C66) to Color.White
}

fun Context.openUrl(url: String) {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
    if (this !is Activity) intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { startActivity(intent) }
}

@Composable
fun Wordmark() {
    Row {
        Text("Play", color = ShelfColors.text, fontWeight = FontWeight.Black, fontSize = 28.sp)
        Text("Shelf", color = ShelfColors.accent, fontWeight = FontWeight.Black, fontSize = 28.sp)
    }
}

@Composable
fun SectionHeader(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        modifier = modifier.padding(horizontal = 16.dp),
        color = ShelfColors.text,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp
    )
}

@Composable
fun ShelfChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selectedColor: Color = ShelfColors.accent,
    selectedText: Color = Color.White
) {
    val background = if (selected) selectedColor else ShelfColors.surfaceHigh
    val foreground = if (selected) selectedText else ShelfColors.text
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(background)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Text(
            text = text,
            color = foreground,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
        )
    }
}

@Composable
fun GamePosterCard(
    title: String,
    coverUrl: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    width: Dp? = 118.dp,
    subtitle: String? = null,
    subtitleColor: Color = ShelfColors.muted,
    badge: String? = null,
    badgeColor: Color = ShelfColors.accent,
    fallbackUrl: String? = null
) {
    val widthMod = if (width != null) Modifier.width(width) else Modifier.fillMaxWidth()
    Column(
        modifier = modifier
            .then(widthMod)
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                .clip(RoundedCornerShape(8.dp))
        ) {
            PosterFill(
                title = title,
                coverUrl = coverUrl,
                fallbackUrl = fallbackUrl,
                modifier = Modifier.fillMaxSize()
            )
            if (badge != null) {
                Text(
                    text = badge,
                    color = Color.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .padding(6.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(badgeColor)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = title,
            color = ShelfColors.text,
            fontSize = 12.sp,
            lineHeight = 15.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.height(32.dp)
        )
        if (subtitle != null) {
            Text(
                text = subtitle,
                color = subtitleColor,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun PosterFill(
    title: String,
    coverUrl: String?,
    modifier: Modifier = Modifier,
    fallbackUrl: String? = null
) {
    val description = stringResource(R.string.cd_poster, title)
    var current by remember(coverUrl, fallbackUrl) { mutableStateOf(coverUrl) }
    Box(modifier) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.linearGradient(posterColors(title))),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = posterInitials(title),
                color = Color.White.copy(alpha = 0.92f),
                fontWeight = FontWeight.Black,
                fontSize = 28.sp
            )
        }
        if (!current.isNullOrBlank()) {
            AsyncImage(
                model = current,
                contentDescription = description,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                onError = {
                    val next = fallbackUrl
                    if (!next.isNullOrBlank() && current != next) current = next
                }
            )
        }
    }
}

@Composable
fun InfoCard(title: String, body: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(ShelfColors.surfaceHigh)
            .padding(14.dp)
    ) {
        Text(title, color = ShelfColors.accent, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(6.dp))
        Text(body, color = ShelfColors.text, fontSize = 14.sp, lineHeight = 20.sp)
    }
}

@Composable
fun EmptyHint(
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    action: String? = null,
    onAction: (() -> Unit)? = null
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(title, color = ShelfColors.text, fontWeight = FontWeight.SemiBold, fontSize = 18.sp)
        Spacer(Modifier.height(8.dp))
        Text(body, color = ShelfColors.muted, fontSize = 14.sp, lineHeight = 20.sp)
        if (action != null && onAction != null) {
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = onAction,
                colors = ButtonDefaults.buttonColors(
                    containerColor = ShelfColors.accent,
                    contentColor = Color.White
                )
            ) {
                Text(action)
            }
        }
    }
}

@Composable
fun CenteredProgress(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = ShelfColors.accent, modifier = Modifier.size(32.dp))
    }
}

@Composable
fun PosterRow(
    games: List<PosterItem>,
    onClick: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        games.forEach { game ->
            GamePosterCard(
                title = game.title,
                coverUrl = game.coverUrl,
                fallbackUrl = game.fallbackUrl,
                subtitle = game.subtitle,
                badge = game.badge,
                badgeColor = game.badgeColor,
                onClick = { onClick(game.id) }
            )
        }
    }
}

data class PosterItem(
    val id: Long,
    val title: String,
    val coverUrl: String?,
    val fallbackUrl: String? = null,
    val subtitle: String? = null,
    val badge: String? = null,
    val badgeColor: Color = ShelfColors.accent
)

private fun posterColors(title: String): List<Color> {
    val hue = (title.fold(0) { acc, char -> acc * 31 + char.code } and 0x7fffffff) % 360
    return listOf(
        Color.hsl(hue.toFloat(), 0.45f, 0.34f),
        Color.hsl(((hue + 24) % 360).toFloat(), 0.42f, 0.14f)
    )
}

private fun posterInitials(title: String): String {
    val words = title.split(' ').filter { word ->
        val cleaned = word.filter { it.isLetter() }
        cleaned.isNotBlank() && !cleaned.equals("the", ignoreCase = true)
    }
    val letters = words.take(2).map { it.first { char -> char.isLetter() }.uppercaseChar() }
    return letters.joinToString("").ifBlank { title.take(1).uppercase() }
}
