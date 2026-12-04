package pl.sebastiankuzyk.playshelf.ui.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import pl.sebastiankuzyk.playshelf.AppContainer
import pl.sebastiankuzyk.playshelf.R
import pl.sebastiankuzyk.playshelf.data.remote.CheapSharkLinks
import pl.sebastiankuzyk.playshelf.domain.DetailNote
import pl.sebastiankuzyk.playshelf.domain.GameStatus
import pl.sebastiankuzyk.playshelf.domain.BeatTimes
import pl.sebastiankuzyk.playshelf.domain.formatHours
import pl.sebastiankuzyk.playshelf.domain.formatMoney
import pl.sebastiankuzyk.playshelf.domain.formatPln
import pl.sebastiankuzyk.playshelf.ui.LocalPlnRate
import pl.sebastiankuzyk.playshelf.domain.formatRelease
import pl.sebastiankuzyk.playshelf.domain.formatSavings
import pl.sebastiankuzyk.playshelf.domain.formatScore
import pl.sebastiankuzyk.playshelf.domain.formatUsd
import pl.sebastiankuzyk.playshelf.domain.formatWhen
import pl.sebastiankuzyk.playshelf.domain.normalizeTitle
import pl.sebastiankuzyk.playshelf.domain.steamCovers
import pl.sebastiankuzyk.playshelf.ui.components.CenteredProgress
import pl.sebastiankuzyk.playshelf.ui.components.EmptyHint
import pl.sebastiankuzyk.playshelf.ui.components.InfoCard
import pl.sebastiankuzyk.playshelf.ui.components.PosterFill
import pl.sebastiankuzyk.playshelf.ui.components.PosterRow
import pl.sebastiankuzyk.playshelf.ui.components.PosterItem
import pl.sebastiankuzyk.playshelf.ui.components.SectionHeader
import pl.sebastiankuzyk.playshelf.ui.components.ShelfChip
import pl.sebastiankuzyk.playshelf.ui.components.color
import pl.sebastiankuzyk.playshelf.ui.components.label
import pl.sebastiankuzyk.playshelf.ui.components.loadErrorText
import pl.sebastiankuzyk.playshelf.ui.components.openUrl
import pl.sebastiankuzyk.playshelf.ui.theme.ShelfColors
import kotlin.math.roundToInt

@Composable
fun GameDetailScreen(
    container: AppContainer,
    gameId: Long,
    onBack: () -> Unit,
    onOpenGame: (Long) -> Unit
) {
    val userId = container.auth.currentUserId()
    val viewModel: GameDetailViewModel = viewModel(
        key = "game-$userId-$gameId",
        factory = GameDetailViewModel.factory(container, userId, gameId)
    )
    val state by viewModel.ui.collectAsStateWithLifecycle()
    val rate = LocalPlnRate.current
    val context = LocalContext.current
    val game = state.game

    Box(Modifier.fillMaxSize()) {
        if (game == null) {
            Column(Modifier.fillMaxSize()) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.cd_back), tint = ShelfColors.text)
                }
                if (state.loadingGame) {
                    CenteredProgress(Modifier.fillMaxSize())
                } else {
                    EmptyHint(
                        title = stringResource(R.string.catalog_failed),
                        body = state.gameError?.let { loadErrorText(it) } ?: stringResource(R.string.error_other),
                        action = stringResource(R.string.retry),
                        onAction = viewModel::load
                    )
                }
            }
        } else {
            val entry = state.entry
            var rating by remember(entry?.gameId, entry?.updatedAt) { mutableIntStateOf(entry?.userRating ?: 0) }
            var review by remember(entry?.gameId, entry?.updatedAt) { mutableStateOf(entry?.review.orEmpty()) }
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .imePadding()
                    .padding(bottom = 28.dp)
            ) {
                Box(Modifier.fillMaxWidth().height(280.dp)) {
                    val (cover, fallback) = steamCovers(game.summary.id, game.summary.coverUrl)
                    PosterFill(
                        title = game.summary.title,
                        coverUrl = cover,
                        fallbackUrl = fallback,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color(0xCC0E0E10),
                                        Color.Transparent,
                                        Color.Transparent,
                                        ShelfColors.bg
                                    )
                                )
                            )
                    )
                    Column(Modifier.align(Alignment.BottomStart).padding(start = 16.dp, end = 16.dp, bottom = 12.dp)) {
                        Text(
                            game.summary.title,
                            color = ShelfColors.text,
                            fontWeight = FontWeight.Black,
                            fontSize = 28.sp,
                            lineHeight = 32.sp
                        )
                        val meta = listOfNotNull(
                            formatRelease(game.summary.released),
                            game.summary.genres.take(3).joinToString(" · ").ifBlank { null }
                        ).joinToString(" · ")
                        if (meta.isNotBlank()) {
                            Text(meta, color = ShelfColors.muted, fontSize = 13.sp)
                        }
                    }
                    IconButton(onClick = onBack, modifier = Modifier.align(Alignment.TopStart)) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.cd_back), tint = ShelfColors.text)
                    }
                }
                if (state.note != DetailNote.None) {
                    InfoCard(
                        title = stringResource(
                            if (state.note == DetailNote.NeedKey) R.string.key_missing_title else R.string.catalog_failed
                        ),
                        body = stringResource(
                            if (state.note == DetailNote.NeedKey) R.string.detail_need_key else R.string.detail_fetch_failed
                        ),
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
                ScoreRow(game.summary.rating, game.summary.metacritic, game.playtimeHours)
                BeatRow(state.beat, state.beatChecked)
                if (game.summary.platforms.isNotEmpty()) {
                    MetaLine(stringResource(R.string.platforms), game.summary.platforms.take(6).joinToString(" · "))
                }
                if (game.developers.isNotEmpty()) {
                    MetaLine(stringResource(R.string.developers), game.developers.joinToString(" · "))
                }
                Text(
                    stringResource(R.string.your_status),
                    color = ShelfColors.text,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(start = 16.dp, top = 16.dp, bottom = 8.dp)
                )
                Row(
                    Modifier
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GameStatus.entries.forEach { status ->
                        ShelfChip(
                            text = status.label(),
                            selected = entry?.status == status,
                            onClick = { viewModel.setStatus(status) },
                            selectedColor = status.color()
                        )
                    }
                }
                Row(
                    Modifier
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ShelfChip(
                        text = stringResource(if (entry?.upNext == true) R.string.up_next_on else R.string.up_next_off),
                        selected = entry?.upNext == true,
                        onClick = viewModel::toggleUpNext
                    )
                    val rank = entry?.favoriteRank
                    ShelfChip(
                        text = if (rank != null) stringResource(R.string.favorite_on, rank) else stringResource(R.string.favorite_off),
                        selected = rank != null,
                        onClick = viewModel::toggleFavorite
                    )
                }
                when (state.hint) {
                    ShelfHint.FavoritesFull -> Text(
                        stringResource(R.string.favorite_full),
                        color = ShelfColors.wishlist,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    ShelfHint.UpNextFull -> Text(
                        stringResource(R.string.up_next_full),
                        color = ShelfColors.wishlist,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    ShelfHint.None -> Unit
                }
                if (entry != null) {
                    TextButton(onClick = viewModel::remove, modifier = Modifier.padding(horizontal = 8.dp)) {
                        Text(stringResource(R.string.remove_from_collection), color = ShelfColors.muted)
                    }
                }
                Text(
                    stringResource(R.string.your_lists),
                    color = ShelfColors.text,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(start = 16.dp, top = 8.dp, bottom = 8.dp)
                )
                if (state.customLists.isEmpty()) {
                    Text(
                        stringResource(R.string.no_custom_lists),
                        color = ShelfColors.muted,
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                } else {
                    Row(
                        Modifier
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        state.customLists.forEach { list ->
                            ShelfChip(
                                text = list.name,
                                selected = list.id in state.listMembership,
                                onClick = { viewModel.toggleList(list.id) }
                            )
                        }
                    }
                }
                Text(
                    stringResource(R.string.your_review),
                    color = ShelfColors.text,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(start = 16.dp, top = 8.dp)
                )
                Text(
                    text = if (rating == 0) stringResource(R.string.rating_none) else stringResource(R.string.rating_value, rating),
                    color = ShelfColors.muted,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )
                Slider(
                    value = rating.toFloat(),
                    onValueChange = { rating = it.roundToInt() },
                    valueRange = 0f..10f,
                    steps = 9,
                    modifier = Modifier.padding(horizontal = 12.dp),
                    colors = SliderDefaults.colors(
                        thumbColor = ShelfColors.accent,
                        activeTrackColor = ShelfColors.accent,
                        inactiveTrackColor = ShelfColors.surfaceHigh
                    )
                )
                var spoiler by remember(entry?.gameId, entry?.reviewSpoiler) { mutableStateOf(entry?.reviewSpoiler == true) }
                OutlinedTextField(
                    value = review,
                    onValueChange = { review = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    placeholder = { Text(stringResource(R.string.review_hint)) },
                    minLines = 3,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Default),
                    shape = RoundedCornerShape(12.dp),
                    colors = fieldColors()
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                ) {
                    Text(stringResource(R.string.review_spoiler), color = ShelfColors.text, modifier = Modifier.weight(1f))
                    Switch(
                        checked = spoiler,
                        onCheckedChange = { spoiler = it },
                        colors = SwitchDefaults.colors(checkedTrackColor = ShelfColors.accent)
                    )
                }
                Text(
                    stringResource(R.string.review_adds_backlog),
                    color = ShelfColors.muted,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                )
                Button(
                    onClick = { viewModel.saveReview(rating, review, spoiler) },
                    modifier = Modifier.padding(horizontal = 16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ShelfColors.accent, contentColor = Color.White)
                ) {
                    Text(stringResource(R.string.save_review))
                }
                if (state.reviewSaved) {
                    Text(
                        stringResource(R.string.review_saved),
                        color = ShelfColors.success,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                    )
                }
                SectionHeader(stringResource(R.string.about), modifier = Modifier.padding(top = 18.dp, bottom = 8.dp))
                Text(
                    text = game.description?.takeIf { it.isNotBlank() } ?: stringResource(R.string.no_description),
                    color = if (game.description.isNullOrBlank()) ShelfColors.muted else ShelfColors.text,
                    fontSize = 15.sp,
                    lineHeight = 22.sp,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                if (game.screenshots.isNotEmpty()) {
                    SectionHeader(stringResource(R.string.screenshots), modifier = Modifier.padding(top = 18.dp, bottom = 8.dp))
                    Row(
                        Modifier
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        game.screenshots.forEach { shot ->
                            PosterFill(
                                title = game.summary.title,
                                coverUrl = shot,
                                modifier = Modifier
                                    .size(width = 220.dp, height = 124.dp)
                                    .clip(RoundedCornerShape(8.dp))
                            )
                        }
                    }
                }
                SectionHeader(stringResource(R.string.prices_title), modifier = Modifier.padding(top = 18.dp, bottom = 8.dp))
                Text(
                    stringResource(R.string.prices_note),
                    color = ShelfColors.muted,
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )
                when (val prices = state.priceState) {
                    PriceState.Loading -> CenteredProgress()
                    is PriceState.Failed -> Text(
                        loadErrorText(prices.error),
                        color = ShelfColors.muted,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                    is PriceState.Ready -> {
                        val quote = prices.quote
                        if (quote == null || quote.offers.isEmpty()) {
                            Text(
                                stringResource(R.string.prices_empty),
                                color = ShelfColors.muted,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                            )
                        } else {
                            if (normalizeTitle(quote.matchedTitle) != normalizeTitle(game.summary.title)) {
                                Text(
                                    stringResource(R.string.matched_offer, quote.matchedTitle),
                                    color = ShelfColors.muted,
                                    fontSize = 12.sp,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                                )
                            }
                            val ever = quote.cheapestEverUsd
                            if (ever != null) {
                                val label = quote.cheapestEverEpochSec?.let { seconds ->
                                    stringResource(R.string.cheapest_ever_date, formatMoney(ever, rate), formatWhen(seconds * 1000))
                                } ?: stringResource(R.string.cheapest_ever, formatMoney(ever, rate))
                                Text(label, color = ShelfColors.text, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp))
                            }
                            quote.offers.forEach { offer ->
                                Row(
                                    Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(offer.storeName, color = ShelfColors.text, fontWeight = FontWeight.SemiBold)
                                        Row {
                                            Text(formatMoney(offer.priceUsd, rate), color = ShelfColors.text, fontWeight = FontWeight.Bold)
                                            val retail = offer.retailUsd
                                            if (retail != null && retail > offer.priceUsd) {
                                                Text(
                                                    formatMoney(retail, rate),
                                                    color = ShelfColors.muted,
                                                    fontSize = 12.sp,
                                                    textDecoration = TextDecoration.LineThrough,
                                                    modifier = Modifier.padding(start = 8.dp)
                                                )
                                            }
                                        }
                                    }
                                    val savings = offer.savingsPercent
                                    if (savings != null && savings >= 1.0) {
                                        Text(formatSavings(savings), color = ShelfColors.accent, fontWeight = FontWeight.Bold)
                                        Spacer(Modifier.width(8.dp))
                                    }
                                    TextButton(onClick = { context.openUrl(CheapSharkLinks.redirect(offer.dealId)) }) {
                                        Text(stringResource(R.string.see_offer), color = ShelfColors.accent)
                                    }
                                }
                            }
                        }
                    }
                }
                AlertEditor(
                    current = state.alertPln,
                    onSave = viewModel::saveAlert,
                    onClear = viewModel::clearAlert
                )
                SectionHeader(stringResource(R.string.price_history), modifier = Modifier.padding(top = 8.dp, bottom = 8.dp))
                if (state.history.isEmpty()) {
                    Text(
                        stringResource(R.string.history_empty),
                        color = ShelfColors.muted,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                } else {
                    state.history.take(8).forEach { snap ->
                        Text(
                            "${snap.storeName} · ${formatMoney(snap.priceUsd, rate)} · ${formatWhen(snap.fetchedAt)}",
                            color = ShelfColors.text,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 3.dp)
                        )
                    }
                }
                if (game.similar.isNotEmpty()) {
                    SectionHeader(stringResource(R.string.similar), modifier = Modifier.padding(top = 18.dp, bottom = 8.dp))
                    PosterRow(
                        games = game.similar.map { item ->
                            val (cover, fallback) = steamCovers(item.id, item.coverUrl)
                            PosterItem(item.id, item.title, cover, fallbackUrl = fallback)
                        },
                        onClick = onOpenGame
                    )
                }
                TextButton(onClick = { context.openUrl(CheapSharkLinks.steamApp(game.summary.id)) }) {
                    Text(stringResource(R.string.attribution_steam), color = ShelfColors.muted)
                }
            }
        }
    }
}

@Composable
private fun BeatRow(times: BeatTimes?, checked: Boolean) {
    Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
        Text(stringResource(R.string.beat_title), color = ShelfColors.text, fontWeight = FontWeight.SemiBold)
        when {
            times != null -> Row(horizontalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.padding(top = 6.dp)) {
                BeatCell(stringResource(R.string.beat_main), times.mainHours)
                BeatCell(stringResource(R.string.beat_extra), times.extraHours)
                BeatCell(stringResource(R.string.beat_full), times.completeHours)
            }
            !checked -> Text(stringResource(R.string.beat_loading), color = ShelfColors.muted, fontSize = 13.sp)
            else -> Text(stringResource(R.string.beat_empty), color = ShelfColors.muted, fontSize = 13.sp)
        }
    }
}

@Composable
private fun BeatCell(label: String, hours: Double?) {
    Column {
        Text(label, color = ShelfColors.muted, fontSize = 12.sp)
        Text(
            hours?.let { formatHours(it) } ?: "—",
            color = ShelfColors.text,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun AlertEditor(current: Double?, onSave: (String) -> Unit, onClear: () -> Unit) {
    var draft by remember(current) { mutableStateOf(current?.let { formatPln(it).removeSuffix(" zł") }.orEmpty()) }
    val permission = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
    ) { onSave(draft) }
    Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
        Text(stringResource(R.string.alert_title), color = ShelfColors.text, fontWeight = FontWeight.SemiBold)
        Text(stringResource(R.string.alert_body), color = ShelfColors.muted, fontSize = 12.sp)
        if (current != null) {
            Text(
                stringResource(R.string.alert_set, formatPln(current)),
                color = ShelfColors.success,
                fontSize = 13.sp,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 6.dp)) {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                modifier = Modifier.weight(1f),
                singleLine = true,
                placeholder = { Text(stringResource(R.string.alert_hint)) },
                shape = RoundedCornerShape(12.dp),
                colors = fieldColors()
            )
            TextButton(onClick = {
                if (android.os.Build.VERSION.SDK_INT >= 33) {
                    permission.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    onSave(draft)
                }
            }) {
                Text(stringResource(R.string.alert_save), color = ShelfColors.accent)
            }
        }
        if (current != null) {
            TextButton(onClick = onClear) {
                Text(stringResource(R.string.alert_clear), color = ShelfColors.muted)
            }
        }
    }
}

@Composable
private fun ScoreRow(rating: Double?, metacritic: Int?, playtime: Int?) {
    if (rating == null && metacritic == null && playtime == null) return
    Row(
        Modifier
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (rating != null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Star, contentDescription = null, tint = ShelfColors.wishlist, modifier = Modifier.size(16.dp))
                Text(
                    "${formatScore(rating)}/5",
                    color = ShelfColors.text,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(start = 4.dp)
                )
            }
        }
        if (metacritic != null) {
            val color = when {
                metacritic >= 75 -> ShelfColors.success
                metacritic >= 50 -> ShelfColors.wishlist
                else -> ShelfColors.accent
            }
            Text(
                text = metacritic.toString(),
                color = Color(0xFF101014),
                fontWeight = FontWeight.Black,
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(color)
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            )
            Text(stringResource(R.string.metacritic), color = ShelfColors.muted, fontSize = 12.sp)
        }
        if (playtime != null) {
            Text(stringResource(R.string.playtime, playtime), color = ShelfColors.muted, fontSize = 12.sp)
        }
    }
}

@Composable
private fun MetaLine(label: String, value: String) {
    Text(
        text = "$label: $value",
        color = ShelfColors.muted,
        fontSize = 13.sp,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
    )
}

@Composable
private fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = ShelfColors.accent,
    unfocusedBorderColor = ShelfColors.line,
    focusedTextColor = ShelfColors.text,
    unfocusedTextColor = ShelfColors.text,
    cursorColor = ShelfColors.accent,
    focusedContainerColor = ShelfColors.surface,
    unfocusedContainerColor = ShelfColors.surface,
    focusedPlaceholderColor = ShelfColors.muted,
    unfocusedPlaceholderColor = ShelfColors.muted
)
