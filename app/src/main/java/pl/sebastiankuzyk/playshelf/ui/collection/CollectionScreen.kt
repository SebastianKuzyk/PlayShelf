package pl.sebastiankuzyk.playshelf.ui.collection

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import pl.sebastiankuzyk.playshelf.AppContainer
import pl.sebastiankuzyk.playshelf.R
import pl.sebastiankuzyk.playshelf.domain.GameStatus
import pl.sebastiankuzyk.playshelf.domain.steamCovers
import pl.sebastiankuzyk.playshelf.ui.components.EmptyHint
import pl.sebastiankuzyk.playshelf.ui.components.GamePosterCard
import pl.sebastiankuzyk.playshelf.ui.components.ShelfChip
import pl.sebastiankuzyk.playshelf.ui.components.color
import pl.sebastiankuzyk.playshelf.ui.components.label
import pl.sebastiankuzyk.playshelf.ui.theme.ShelfColors

@Composable
fun CollectionScreen(
    container: AppContainer,
    onOpenGame: (Long) -> Unit,
    onOpenDiscover: () -> Unit
) {
    val userId = container.auth.currentUserId()
    val viewModel: CollectionViewModel = viewModel(
        key = "collection-$userId",
        factory = CollectionViewModel.factory(container, userId)
    )
    val state by viewModel.ui.collectAsStateWithLifecycle()
    val visible = state.entries.filter { state.filter == null || it.status == state.filter }

    Column(Modifier.fillMaxSize()) {
        Text(
            text = stringResource(R.string.collection_title),
            color = ShelfColors.text,
            fontWeight = FontWeight.Black,
            fontSize = 28.sp,
            modifier = Modifier.padding(start = 16.dp, top = 16.dp, end = 16.dp)
        )
        Text(
            text = stringResource(R.string.collection_local),
            color = ShelfColors.muted,
            fontSize = 13.sp,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
        )
        Row(
            modifier = Modifier
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ShelfChip(
                text = chipLabel(stringResource(R.string.filter_all), state.entries.size, state.filter == null),
                selected = state.filter == null,
                onClick = { viewModel.select(null) }
            )
            GameStatus.entries.forEach { status ->
                val count = state.entries.count { it.status == status }
                ShelfChip(
                    text = chipLabel(status.label(), count, state.filter == status),
                    selected = state.filter == status,
                    onClick = { viewModel.select(status) },
                    selectedColor = status.color()
                )
            }
        }
        when {
            state.entries.isEmpty() -> EmptyHint(
                title = stringResource(R.string.collection_title),
                body = stringResource(R.string.collection_empty),
                action = stringResource(R.string.go_discover),
                onAction = onOpenDiscover
            )
            visible.isEmpty() -> EmptyHint(
                title = state.filter?.label() ?: stringResource(R.string.collection_title),
                body = stringResource(R.string.collection_empty_filter)
            )
            else -> LazyVerticalGrid(
                columns = GridCells.Adaptive(112.dp),
                modifier = Modifier.fillMaxSize(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                items(visible, key = { it.gameId }) { entry ->
                    val (cover, fallback) = steamCovers(entry.gameId, entry.coverUrl)
                    GamePosterCard(
                        title = entry.title,
                        coverUrl = cover,
                        fallbackUrl = fallback,
                        width = null,
                        badge = entry.status.label(),
                        badgeColor = entry.status.color(),
                        onClick = { onOpenGame(entry.gameId) }
                    )
                }
            }
        }
    }
}

private fun chipLabel(name: String, count: Int, selected: Boolean): String {
    return if (selected || count > 0) "$name $count" else name
}
