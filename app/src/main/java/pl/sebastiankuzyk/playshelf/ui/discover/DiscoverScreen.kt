package pl.sebastiankuzyk.playshelf.ui.discover

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import pl.sebastiankuzyk.playshelf.AppContainer
import pl.sebastiankuzyk.playshelf.R
import pl.sebastiankuzyk.playshelf.data.remote.CheapSharkLinks
import pl.sebastiankuzyk.playshelf.domain.CatalogShelf
import pl.sebastiankuzyk.playshelf.domain.releaseYear
import pl.sebastiankuzyk.playshelf.domain.steamCovers
import pl.sebastiankuzyk.playshelf.ui.components.CenteredProgress
import pl.sebastiankuzyk.playshelf.ui.components.PosterItem
import pl.sebastiankuzyk.playshelf.ui.components.PosterRow
import pl.sebastiankuzyk.playshelf.ui.components.SectionHeader
import pl.sebastiankuzyk.playshelf.ui.components.Wordmark
import pl.sebastiankuzyk.playshelf.ui.components.color
import pl.sebastiankuzyk.playshelf.ui.components.label
import pl.sebastiankuzyk.playshelf.ui.components.openUrl
import pl.sebastiankuzyk.playshelf.ui.theme.ShelfColors

@Composable
fun DiscoverScreen(
    container: AppContainer,
    onSearch: () -> Unit,
    onOpenGame: (Long) -> Unit
) {
    val userId = container.auth.currentUserId()
    val viewModel: DiscoverViewModel = viewModel(
        key = "discover-$userId",
        factory = DiscoverViewModel.factory(container, userId)
    )
    val state by viewModel.ui.collectAsStateWithLifecycle()
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 24.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 4.dp, top = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Wordmark()
            Spacer(Modifier.weight(1f))
            IconButton(onClick = viewModel::refresh) {
                Icon(Icons.Outlined.Refresh, contentDescription = stringResource(R.string.cd_refresh), tint = ShelfColors.text)
            }
        }
        SearchField(onClick = onSearch, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
        if (state.playing.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            SectionHeader(stringResource(R.string.row_playing))
            Spacer(Modifier.height(8.dp))
            PosterRow(
                games = state.playing.map { entry ->
                    val (cover, fallback) = steamCovers(entry.gameId, entry.coverUrl)
                    PosterItem(
                        id = entry.gameId,
                        title = entry.title,
                        coverUrl = cover,
                        fallbackUrl = fallback,
                        badge = entry.status.label(),
                        badgeColor = entry.status.color()
                    )
                },
                onClick = onOpenGame
            )
        }
        when {
            state.loading -> CenteredProgress()
            else -> {
                state.rows.forEach { row ->
                    Spacer(Modifier.height(16.dp))
                    SectionHeader(row.shelf.title())
                    Spacer(Modifier.height(8.dp))
                    PosterRow(
                        games = row.games.map { game ->
                            val (cover, fallback) = steamCovers(game.id, game.coverUrl)
                            PosterItem(
                                id = game.id,
                                title = game.title,
                                coverUrl = cover,
                                fallbackUrl = fallback,
                                subtitle = releaseYear(game.released)
                            )
                        },
                        onClick = onOpenGame
                    )
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        if (state.sample) {
            Text(
                text = stringResource(R.string.sample_footer),
                color = ShelfColors.muted,
                fontSize = 12.sp,
                lineHeight = 17.sp,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
        }
        TextButton(onClick = { context.openUrl(CheapSharkLinks.STEAM) }) {
            Text(stringResource(R.string.attribution_steam), color = ShelfColors.muted)
        }
    }
}

@Composable
private fun SearchField(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(ShelfColors.surfaceHigh)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Outlined.Search, contentDescription = null, tint = ShelfColors.muted)
        Text(
            text = stringResource(R.string.search_hint),
            color = ShelfColors.muted,
            modifier = Modifier.padding(start = 8.dp)
        )
    }
}

@Composable
private fun CatalogShelf.title(): String = stringResource(
    when (this) {
        CatalogShelf.Sample -> R.string.sample_row
        CatalogShelf.Popular -> R.string.row_popular
        CatalogShelf.TopRated -> R.string.row_top
        CatalogShelf.Fresh -> R.string.row_new
        CatalogShelf.Upcoming -> R.string.row_upcoming
        CatalogShelf.Sale -> R.string.row_sale
    }
)
