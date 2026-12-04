package pl.sebastiankuzyk.playshelf.ui.pulpit

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.FilterAlt
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import pl.sebastiankuzyk.playshelf.AppContainer
import pl.sebastiankuzyk.playshelf.R
import pl.sebastiankuzyk.playshelf.domain.GameStatus
import pl.sebastiankuzyk.playshelf.domain.GameSummary
import pl.sebastiankuzyk.playshelf.domain.LibraryEntry
import pl.sebastiankuzyk.playshelf.domain.pickOne
import pl.sebastiankuzyk.playshelf.domain.formatDay
import pl.sebastiankuzyk.playshelf.domain.hasReview
import pl.sebastiankuzyk.playshelf.domain.polishCount
import pl.sebastiankuzyk.playshelf.domain.releaseYear
import pl.sebastiankuzyk.playshelf.domain.steamCovers
import pl.sebastiankuzyk.playshelf.ui.components.CenteredProgress
import pl.sebastiankuzyk.playshelf.ui.components.GamePosterCard
import pl.sebastiankuzyk.playshelf.ui.components.PosterFill
import pl.sebastiankuzyk.playshelf.ui.components.ShelfChip
import pl.sebastiankuzyk.playshelf.ui.deals.DealsScreen
import pl.sebastiankuzyk.playshelf.ui.media.MediaScreen
import pl.sebastiankuzyk.playshelf.ui.theme.ShelfColors
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PulpitScreen(
    container: AppContainer,
    onOpenGame: (Long) -> Unit,
    onOpenStatus: (GameStatus) -> Unit,
    onOpenTier: (Long) -> Unit
) {
    val userId = container.auth.currentUserId()
    val viewModel: PulpitViewModel = viewModel(
        key = "pulpit-$userId",
        factory = PulpitViewModel.factory(container, userId)
    )
    val state by viewModel.ui.collectAsStateWithLifecycle()
    val salesModel: SaleBellViewModel = viewModel(
        key = "sales-$userId",
        factory = SaleBellViewModel.factory(container, userId)
    )
    val sales by salesModel.ui.collectAsStateWithLifecycle()
    var modeName by rememberSaveable { mutableStateOf(PulpitMode.Games.name) }
    val mode = PulpitMode.entries.firstOrNull { it.name == modeName } ?: PulpitMode.Games
    var showFilter by rememberSaveable { mutableStateOf(false) }
    var showSales by rememberSaveable { mutableStateOf(false) }
    var reviewFor by remember { mutableStateOf<Long?>(null) }
    val reviewEntry = state.latest?.takeIf { it.gameId == reviewFor }

    Column(Modifier.fillMaxSize()) {
        TopBar(
            mode = mode,
            filterOn = state.filter.restrictsLists,
            saleCount = sales.hits.size,
            onMode = { modeName = it.name },
            onSales = { showSales = true },
            onFilter = { showFilter = true }
        )
        when (mode) {
            PulpitMode.Offers -> DealsScreen(
                container = container,
                onOpenGame = onOpenGame,
                embedded = true,
                filter = state.filter,
                modifier = Modifier.weight(1f)
            )
            PulpitMode.Media -> MediaScreen(
                container = container,
                onOpenGame = onOpenGame,
                onOpenTier = onOpenTier,
                modifier = Modifier.weight(1f)
            )
            PulpitMode.Games -> GamesBody(
                state = state,
                onOpenGame = onOpenGame,
                onOpenStatus = onOpenStatus,
                onComplete = viewModel::complete,
                onStart = viewModel::start,
                onReview = { reviewFor = it.gameId },
                modifier = Modifier.weight(1f)
            )
        }
    }

    if (showSales) {
        SaleDialog(
            state = sales,
            onClose = { showSales = false },
            onRefresh = salesModel::refresh,
            onOpenGame = { id ->
                showSales = false
                onOpenGame(id)
            }
        )
    }

    if (showFilter) {
        ModalBottomSheet(
            onDismissRequest = { showFilter = false },
            containerColor = ShelfColors.surface,
            contentColor = ShelfColors.text
        ) {
            FilterSheet(
                state = state,
                onChange = viewModel::updateFilter,
                onClear = viewModel::clearFilter
            )
        }
    }

    if (reviewEntry != null) {
        ReviewDialog(
            entry = reviewEntry,
            onDismiss = { reviewFor = null },
            onSave = { rating, text, spoiler ->
                viewModel.saveReview(reviewEntry, rating, text, spoiler)
                reviewFor = null
            }
        )
    }
}

private enum class PulpitMode { Games, Offers, Media }

@Composable
private fun TopBar(
    mode: PulpitMode,
    filterOn: Boolean,
    saleCount: Int,
    onMode: (PulpitMode) -> Unit,
    onSales: () -> Unit,
    onFilter: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(ShelfColors.surface)
                    .padding(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ModeChip(
                    selected = mode == PulpitMode.Games,
                    icon = Icons.Outlined.SportsEsports,
                    label = stringResource(R.string.pulpit_games),
                    onClick = { onMode(PulpitMode.Games) }
                )
                ModeChip(
                    selected = mode == PulpitMode.Offers,
                    icon = Icons.Outlined.LocalFireDepartment,
                    label = stringResource(R.string.pulpit_offers),
                    onClick = { onMode(PulpitMode.Offers) }
                )
                ModeChip(
                    selected = mode == PulpitMode.Media,
                    icon = Icons.Outlined.Forum,
                    label = stringResource(R.string.pulpit_media),
                    onClick = { onMode(PulpitMode.Media) }
                )
            }
        }
        Spacer(Modifier.width(6.dp))
        SaleBell(count = saleCount, onClick = onSales)
        Spacer(Modifier.width(6.dp))
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(if (filterOn) ShelfColors.accent else ShelfColors.surfaceHigh)
                .clickable(onClick = onFilter),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Outlined.FilterAlt,
                contentDescription = stringResource(R.string.cd_filter),
                tint = ShelfColors.text
            )
        }
    }
}

@Composable
private fun ModeChip(
    selected: Boolean,
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    val tint = if (selected) ShelfColors.text else ShelfColors.muted
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) ShelfColors.surfaceHigh else ShelfColors.surface)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
        Text(
            text = label,
            color = tint,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1,
            modifier = Modifier.padding(start = 6.dp)
        )
    }
}

@Composable
private fun GamesBody(
    state: PulpitUi,
    onOpenGame: (Long) -> Unit,
    onOpenStatus: (GameStatus) -> Unit,
    onComplete: (LibraryEntry) -> Unit,
    onStart: (LibraryEntry) -> Unit,
    onReview: (LibraryEntry) -> Unit,
    modifier: Modifier = Modifier
) {
    var showPick by remember { mutableStateOf(false) }
    var picked by remember { mutableStateOf<LibraryEntry?>(null) }
    if (showPick) {
        val choice = picked
        Dialog(onDismissRequest = { showPick = false }) {
            Column(
                Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(ShelfColors.surface)
                    .padding(16.dp)
            ) {
                Text(stringResource(R.string.pulpit_shuffle), color = ShelfColors.text, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Text(
                    text = choice?.title ?: stringResource(R.string.pulpit_shuffle_empty),
                    color = if (choice == null) ShelfColors.muted else ShelfColors.text,
                    modifier = Modifier.padding(top = 12.dp, bottom = 12.dp)
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = { showPick = false }) {
                        Text(stringResource(R.string.close), color = ShelfColors.muted)
                    }
                    if (choice != null) {
                        TextButton(onClick = {
                            picked = pickOne(state.wishlist, kotlin.random.Random.nextInt())
                        }) {
                            Text(stringResource(R.string.pulpit_shuffle_again), color = ShelfColors.accent)
                        }
                        Button(
                            onClick = {
                                showPick = false
                                onOpenGame(choice.gameId)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = ShelfColors.accent, contentColor = ShelfColors.text)
                        ) {
                            Text(stringResource(R.string.year_open))
                        }
                    }
                }
            }
        }
    }
    BoxWithConstraints(modifier.fillMaxSize()) {
        val playingWidth = ((maxWidth - 32.dp - 12.dp) / 2.05f).coerceIn(150.dp, 220.dp)
        val narrowWidth = ((maxWidth - 32.dp - 24.dp) / 3.35f).coerceIn(96.dp, 124.dp)
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 28.dp)
        ) {
            PulpitHeader(stringResource(R.string.pulpit_playing)) { onOpenStatus(GameStatus.PLAYING) }
            if (state.playing.isNotEmpty()) {
                LibraryStrip(state.playing, playingWidth, onOpenGame, actionBelow = false) { entry ->
                    RoundAction(Icons.Outlined.Check, stringResource(R.string.cd_complete)) {
                        onComplete(entry)
                    }
                }
            } else {
                RowMessage(
                    rawCount = state.playingAll,
                    filterOn = state.filter.restrictsLists,
                    enriching = state.enriching,
                    emptyText = stringResource(R.string.pulpit_playing_empty)
                )
            }

            Spacer(Modifier.height(18.dp))
            PulpitHeader(stringResource(R.string.pulpit_up_next))
            if (state.upNext.isNotEmpty()) {
                LibraryStrip(state.upNext, narrowWidth, onOpenGame, actionBelow = true) { entry ->
                    RoundAction(Icons.Outlined.Add, stringResource(R.string.cd_start)) {
                        onStart(entry)
                    }
                }
            } else {
                RowMessage(
                    rawCount = 0,
                    filterOn = state.filter.restrictsLists,
                    enriching = state.enriching,
                    emptyText = stringResource(R.string.pulpit_up_next_empty)
                )
            }

            Spacer(Modifier.height(18.dp))
            PulpitHeader(stringResource(R.string.pulpit_wishlist)) { onOpenStatus(GameStatus.WISHLIST) }
            TextButton(
                onClick = {
                    picked = pickOne(state.wishlist, kotlin.random.Random.nextInt())
                    showPick = true
                },
                modifier = Modifier.padding(horizontal = 8.dp)
            ) {
                Text(stringResource(R.string.pulpit_shuffle), color = ShelfColors.accent)
            }
            if (state.wishlist.isNotEmpty()) {
                LibraryStrip(state.wishlist, narrowWidth, onOpenGame, actionBelow = true) { entry ->
                    RoundAction(Icons.Outlined.Add, stringResource(R.string.cd_start)) {
                        onStart(entry)
                    }
                }
            } else {
                RowMessage(
                    rawCount = state.wishlistAll,
                    filterOn = state.filter.restrictsLists,
                    enriching = state.enriching,
                    emptyText = stringResource(R.string.pulpit_wishlist_empty)
                )
            }

            Spacer(Modifier.height(18.dp))
            StatsCard(state)

            Spacer(Modifier.height(18.dp))
            PulpitHeader(stringResource(R.string.pulpit_history)) { onOpenStatus(GameStatus.COMPLETED) }
            val latest = state.latest
            if (latest != null) {
                HistoryCard(latest, onOpen = { onOpenGame(latest.gameId) }, onReview = { onReview(latest) })
            } else {
                RowMessage(
                    rawCount = state.historyAll,
                    filterOn = state.filter.restrictsLists,
                    enriching = state.enriching,
                    emptyText = stringResource(R.string.pulpit_history_empty)
                )
            }

            Spacer(Modifier.height(18.dp))
            PulpitHeader(stringResource(R.string.pulpit_recommendations))
            when {
                state.loadingCatalog && state.recommendations.isEmpty() -> CenteredProgress()
                state.recommendations.isNotEmpty() -> CatalogStrip(
                    games = state.recommendations,
                    cardWidth = narrowWidth,
                    onOpen = onOpenGame,
                    showScore = true
                )
                else -> RowMessage(
                    rawCount = state.recommendationsAll,
                    filterOn = state.filter.restrictsLists,
                    enriching = state.enriching || state.loadingCatalog,
                    emptyText = stringResource(R.string.pulpit_catalog_empty)
                )
            }

            Spacer(Modifier.height(18.dp))
            PulpitHeader(stringResource(R.string.pulpit_premieres))
            when {
                state.loadingCatalog && state.premieres.isEmpty() -> CenteredProgress()
                state.premieres.isNotEmpty() -> CatalogStrip(state.premieres, narrowWidth, onOpenGame)
                else -> RowMessage(
                    rawCount = state.premieresAll,
                    filterOn = state.filter.restrictsLists,
                    enriching = state.enriching || state.loadingCatalog,
                    emptyText = stringResource(R.string.pulpit_catalog_empty)
                )
            }
            if (state.sample) {
                Text(
                    text = stringResource(R.string.sample_footer),
                    color = ShelfColors.muted,
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                )
            }
        }
    }
}

@Composable
private fun PulpitHeader(title: String, onOpen: (() -> Unit)? = null) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onOpen != null) Modifier.clickable(onClick = onOpen) else Modifier)
            .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            color = ShelfColors.text,
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp,
            modifier = Modifier.weight(1f)
        )
        if (onOpen != null) {
            Icon(
                Icons.Outlined.ChevronRight,
                contentDescription = stringResource(R.string.cd_open_list),
                tint = ShelfColors.muted
            )
        }
    }
}

@Composable
private fun RowMessage(rawCount: Int, filterOn: Boolean, enriching: Boolean, emptyText: String) {
    val text = when {
        rawCount == 0 -> emptyText
        enriching && filterOn -> stringResource(R.string.pulpit_filter_waiting)
        else -> stringResource(R.string.pulpit_filter_empty)
    }
    Text(
        text = text,
        color = ShelfColors.muted,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
    )
}

@Composable
private fun LibraryStrip(
    entries: List<LibraryEntry>,
    cardWidth: Dp,
    onOpen: (Long) -> Unit,
    actionBelow: Boolean,
    action: @Composable (LibraryEntry) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        entries.forEach { entry ->
            LibraryPoster(
                entry = entry,
                width = cardWidth,
                actionBelow = actionBelow,
                onOpen = { onOpen(entry.gameId) },
                action = { action(entry) }
            )
        }
    }
}

@Composable
private fun LibraryPoster(
    entry: LibraryEntry,
    width: Dp,
    actionBelow: Boolean,
    onOpen: () -> Unit,
    action: @Composable () -> Unit
) {
    val (cover, fallback) = steamCovers(entry.gameId, entry.coverUrl)
    Column(Modifier.width(width)) {
        PosterFill(
            title = entry.title,
            coverUrl = cover,
            fallbackUrl = fallback,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                .clip(RoundedCornerShape(14.dp))
                .clickable(onClick = onOpen)
        )
        Spacer(Modifier.height(8.dp))
        if (actionBelow) {
            Text(
                text = entry.title,
                color = ShelfColors.text,
                fontSize = 12.sp,
                lineHeight = 15.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpen)
            )
            action()
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = entry.title,
                    color = ShelfColors.text,
                    fontSize = 13.sp,
                    lineHeight = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClick = onOpen)
                )
                action()
            }
        }
    }
}

@Composable
private fun RoundAction(icon: ImageVector, description: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = description, tint = ShelfColors.text, modifier = Modifier.size(22.dp))
    }
}

@Composable
private fun StatsCard(state: PulpitUi) {
    val stats = state.stats
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(ShelfColors.surfaceHigh)
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.pulpit_stats_month), color = ShelfColors.muted, fontSize = 12.sp)
            Spacer(Modifier.height(4.dp))
            Text(
                polishCount(stats.playedThisMonth, "ograna", "ograne", "ogranych"),
                color = ShelfColors.text,
                fontWeight = FontWeight.SemiBold,
                fontSize = 16.sp
            )
            Text(
                polishCount(stats.startedThisMonth, "zaczęta", "zaczęte", "zaczętych"),
                color = ShelfColors.text,
                fontWeight = FontWeight.SemiBold,
                fontSize = 16.sp
            )
        }
        Box(
            Modifier
                .padding(horizontal = 12.dp)
                .width(1.dp)
                .height(42.dp)
                .background(ShelfColors.line)
        )
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.pulpit_stats_year), color = ShelfColors.muted, fontSize = 12.sp)
            Spacer(Modifier.height(4.dp))
            Text(
                polishCount(stats.completedThisYear, "ukończona", "ukończone", "ukończonych"),
                color = ShelfColors.text,
                fontWeight = FontWeight.SemiBold,
                fontSize = 16.sp
            )
        }
    }
}

@Composable
private fun HistoryCard(entry: LibraryEntry, onOpen: () -> Unit, onReview: () -> Unit) {
    val (cover, fallback) = steamCovers(entry.gameId, entry.coverUrl)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.Top
    ) {
        Column(Modifier.width(148.dp)) {
            PosterFill(
                title = entry.title,
                coverUrl = cover,
                fallbackUrl = fallback,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(2f / 3f)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(onClick = onOpen)
            )
            Spacer(Modifier.height(8.dp))
            if (hasReview(entry)) {
                Text(
                    stringResource(R.string.pulpit_reviewed),
                    color = ShelfColors.success,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            } else {
                Text(
                    stringResource(R.string.pulpit_add_review),
                    color = ShelfColors.accent,
                    fontSize = 13.sp,
                    lineHeight = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clickable(onClick = onReview)
                )
            }
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f).padding(top = 4.dp)) {
            Text(
                entry.title,
                color = ShelfColors.text,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                lineHeight = 22.sp
            )
            val finished = entry.completedAt
            if (finished != null) {
                Text(
                    stringResource(R.string.completed_on, formatDay(finished)),
                    color = ShelfColors.muted,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
        }
    }
}

@Composable
private fun CatalogStrip(
    games: List<GameSummary>,
    cardWidth: Dp,
    onOpen: (Long) -> Unit,
    showScore: Boolean = false
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        games.forEach { game ->
            val (cover, fallback) = steamCovers(game.id, game.coverUrl)
            val percent = game.playerPercent
            GamePosterCard(
                title = game.title,
                coverUrl = cover,
                fallbackUrl = fallback,
                width = cardWidth,
                subtitle = when {
                    showScore && percent != null -> stringResource(R.string.recommend_percent, percent)
                    showScore -> null
                    else -> releaseYear(game.released)
                },
                subtitleColor = if (showScore && percent != null) recommendTint(percent) else ShelfColors.muted,
                onClick = { onOpen(game.id) }
            )
        }
    }
}

private fun recommendTint(percent: Int) = when {
    percent >= 70 -> ShelfColors.success
    percent >= 40 -> ShelfColors.wishlist
    else -> ShelfColors.dropped
}

@Composable
private fun FilterSheet(
    state: PulpitUi,
    onChange: (pl.sebastiankuzyk.playshelf.domain.PulpitFilter) -> Unit,
    onClear: () -> Unit
) {
    val filter = state.filter
    Column(
        Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 4.dp)
    ) {
        Text(stringResource(R.string.filter_title), color = ShelfColors.text, fontWeight = FontWeight.Bold, fontSize = 20.sp)
        Spacer(Modifier.height(14.dp))
        Text(stringResource(R.string.filter_genre), color = ShelfColors.muted, fontSize = 13.sp)
        Spacer(Modifier.height(8.dp))
        ChipWrap(state.genres, filter.genres) { genre ->
            val next = if (genre in filter.genres) filter.genres - genre else filter.genres + genre
            onChange(filter.copy(genres = next))
        }
        Spacer(Modifier.height(14.dp))
        Text(stringResource(R.string.filter_availability), color = ShelfColors.muted, fontSize = 13.sp)
        Spacer(Modifier.height(8.dp))
        ChipWrap(state.platforms, filter.platforms) { platform ->
            val next = if (platform in filter.platforms) filter.platforms - platform else filter.platforms + platform
            onChange(filter.copy(platforms = next))
        }
        Spacer(Modifier.height(14.dp))
        Text(stringResource(R.string.filter_year), color = ShelfColors.muted, fontSize = 13.sp)
        Spacer(Modifier.height(8.dp))
        ChipWrap(state.years, filter.years) { year ->
            val next = if (year in filter.years) filter.years - year else filter.years + year
            onChange(filter.copy(years = next))
        }
        Spacer(Modifier.height(14.dp))
        Text(stringResource(R.string.filter_score), color = ShelfColors.muted, fontSize = 13.sp)
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(6, 7, 8, 9).forEach { score ->
                ShelfChip(
                    text = stringResource(R.string.filter_score_min, score),
                    selected = filter.minScore == score,
                    onClick = { onChange(filter.copy(minScore = if (filter.minScore == score) null else score)) }
                )
            }
        }
        if (filter.restrictsLists) {
            TextButton(onClick = onClear) {
                Text(stringResource(R.string.filter_clear), color = ShelfColors.accent)
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChipWrap(options: List<String>, selected: Set<String>, onToggle: (String) -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        options.forEach { option ->
            ShelfChip(text = option, selected = option in selected, onClick = { onToggle(option) })
        }
    }
}

@Composable
private fun ReviewDialog(entry: LibraryEntry, onDismiss: () -> Unit, onSave: (Int, String, Boolean) -> Unit) {
    var rating by rememberSaveable(entry.gameId) { mutableIntStateOf(entry.userRating ?: 0) }
    var text by rememberSaveable(entry.gameId) { mutableStateOf(entry.review.orEmpty()) }
    var spoiler by rememberSaveable(entry.gameId) { mutableStateOf(entry.reviewSpoiler) }
    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier
                .clip(RoundedCornerShape(16.dp))
                .background(ShelfColors.surface)
                .padding(16.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Text(entry.title, color = ShelfColors.text, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Text(
                text = if (rating == 0) stringResource(R.string.rating_none) else stringResource(R.string.rating_value, rating),
                color = ShelfColors.muted,
                fontSize = 13.sp,
                modifier = Modifier.padding(top = 8.dp)
            )
            Slider(
                value = rating.toFloat(),
                onValueChange = { rating = it.roundToInt() },
                valueRange = 0f..10f,
                steps = 9,
                colors = SliderDefaults.colors(
                    thumbColor = ShelfColors.accent,
                    activeTrackColor = ShelfColors.accent,
                    inactiveTrackColor = ShelfColors.surfaceHigh
                )
            )
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text(stringResource(R.string.review_hint)) },
                minLines = 3
            )
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp)) {
                Text(stringResource(R.string.review_spoiler), color = ShelfColors.text, modifier = Modifier.weight(1f))
                Switch(
                    checked = spoiler,
                    onCheckedChange = { spoiler = it },
                    colors = SwitchDefaults.colors(checkedTrackColor = ShelfColors.accent)
                )
            }
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.cancel), color = ShelfColors.muted)
                }
                Button(
                    onClick = { onSave(rating, text, spoiler) },
                    enabled = rating in 1..10,
                    colors = ButtonDefaults.buttonColors(containerColor = ShelfColors.accent, contentColor = ShelfColors.text)
                ) {
                    Text(stringResource(R.string.save_review))
                }
            }
        }
    }
}
