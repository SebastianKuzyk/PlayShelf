package pl.sebastiankuzyk.playshelf.ui.lists

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import pl.sebastiankuzyk.playshelf.AppContainer
import pl.sebastiankuzyk.playshelf.R
import pl.sebastiankuzyk.playshelf.domain.GameStatus
import pl.sebastiankuzyk.playshelf.domain.LibraryEntry
import pl.sebastiankuzyk.playshelf.domain.gamesLabel
import pl.sebastiankuzyk.playshelf.domain.steamCovers
import pl.sebastiankuzyk.playshelf.ui.components.EmptyHint
import pl.sebastiankuzyk.playshelf.ui.components.GamePosterCard
import pl.sebastiankuzyk.playshelf.ui.components.SectionHeader
import pl.sebastiankuzyk.playshelf.ui.components.label
import pl.sebastiankuzyk.playshelf.ui.theme.ShelfColors

@Composable
fun ListsScreen(
    container: AppContainer,
    onOpenDefault: (GameStatus) -> Unit,
    onOpenCustom: (Long) -> Unit,
    onOpenTier: (Long) -> Unit
) {
    val userId = container.auth.currentUserId()
    val viewModel: ListsHomeViewModel = viewModel(
        key = "lists-$userId",
        factory = ListsHomeViewModel.factory(container, userId)
    )
    val state by viewModel.ui.collectAsStateWithLifecycle()
    var customName by remember { mutableStateOf<String?>(null) }
    var tierName by remember { mutableStateOf<String?>(null) }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 24.dp)
    ) {
        Text(
            stringResource(R.string.lists_title),
            color = ShelfColors.text,
            fontWeight = FontWeight.Black,
            fontSize = 28.sp,
            modifier = Modifier.padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 12.dp)
        )
        SectionHeader(stringResource(R.string.lists_defaults))
        Spacer(Modifier.height(4.dp))
        DefaultRow(stringResource(R.string.status_playing), state.playing) { onOpenDefault(GameStatus.PLAYING) }
        DefaultRow(stringResource(R.string.status_completed), state.done) { onOpenDefault(GameStatus.COMPLETED) }
        DefaultRow(stringResource(R.string.status_wishlist), state.want) { onOpenDefault(GameStatus.WISHLIST) }

        SectionTitle(
            title = stringResource(R.string.lists_custom),
            action = stringResource(R.string.lists_custom_new),
            onAction = { customName = "" }
        )
        if (state.custom.isEmpty()) {
            Text(
                stringResource(R.string.lists_custom_empty),
                color = ShelfColors.muted,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )
        } else {
            state.custom.forEach { list ->
                ListRow(list.name, gamesLabel(list.itemCount)) { onOpenCustom(list.id) }
            }
        }

        SectionTitle(
            title = stringResource(R.string.tiers_title),
            action = stringResource(R.string.tiers_new),
            onAction = { tierName = "" }
        )
        if (state.tiers.isEmpty()) {
            Text(
                stringResource(R.string.tiers_empty),
                color = ShelfColors.muted,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )
        } else {
            state.tiers.forEach { list ->
                ListRow(list.name, gamesLabel(list.itemCount)) { onOpenTier(list.id) }
            }
        }
    }

    val customDraft = customName
    if (customDraft != null) {
        NameDialog(
            title = stringResource(R.string.lists_custom_new),
            hint = stringResource(R.string.lists_custom_hint),
            value = customDraft,
            onValue = { customName = it },
            onDismiss = { customName = null },
            onConfirm = {
                viewModel.createCustom(customDraft) { id ->
                    customName = null
                    onOpenCustom(id)
                }
            }
        )
    }
    val tierDraft = tierName
    if (tierDraft != null) {
        NameDialog(
            title = stringResource(R.string.tiers_new),
            hint = stringResource(R.string.tiers_name_hint),
            value = tierDraft,
            onValue = { tierName = it },
            onDismiss = { tierName = null },
            onConfirm = {
                viewModel.createTier(tierDraft) { id ->
                    tierName = null
                    onOpenTier(id)
                }
            }
        )
    }
}

@Composable
fun DefaultListScreen(
    container: AppContainer,
    status: GameStatus,
    onBack: () -> Unit,
    onOpenGame: (Long) -> Unit
) {
    val userId = container.auth.currentUserId()
    val viewModel: DefaultListViewModel = viewModel(
        key = "shelf-$userId-${status.storageKey}",
        factory = DefaultListViewModel.factory(container, userId, status)
    )
    val state by viewModel.ui.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxSize()) {
        ListTopBar(title = status.label(), onBack = onBack)
        if (state.entries.isEmpty()) {
            EmptyHint(
                title = status.label(),
                body = stringResource(R.string.default_list_empty)
            )
        } else {
            PosterGrid(
                state.entries.map { PosterGame(it.gameId, it.title, it.coverUrl) },
                onOpenGame,
                Modifier.weight(1f)
            )
        }
    }
}

@Composable
fun CustomListScreen(
    container: AppContainer,
    listId: Long,
    onBack: () -> Unit,
    onOpenGame: (Long) -> Unit
) {
    val userId = container.auth.currentUserId()
    val viewModel: CustomListViewModel = viewModel(
        key = "custom-$userId-$listId",
        factory = CustomListViewModel.factory(container, userId, listId)
    )
    val state by viewModel.ui.collectAsStateWithLifecycle()
    var adding by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    val list = state.list

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, top = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.cd_back), tint = ShelfColors.text)
            }
            Text(
                list?.name ?: stringResource(R.string.lists_custom),
                color = ShelfColors.text,
                fontWeight = FontWeight.Black,
                fontSize = 22.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = { adding = true }, enabled = list != null) {
                Icon(Icons.Outlined.Add, contentDescription = stringResource(R.string.add_from_collection), tint = ShelfColors.text)
            }
            IconButton(onClick = { confirmDelete = true }, enabled = list != null) {
                Icon(Icons.Outlined.Delete, contentDescription = stringResource(R.string.delete), tint = ShelfColors.muted)
            }
        }
        when {
            state.missing -> EmptyHint(
                title = stringResource(R.string.lists_custom),
                body = stringResource(R.string.error_not_found)
            )
            state.items.isEmpty() -> EmptyHint(
                title = list?.name ?: stringResource(R.string.lists_custom),
                body = stringResource(R.string.custom_list_empty),
                action = stringResource(R.string.add_from_collection),
                onAction = { adding = true }
            )
            else -> PosterGrid(
                state.items.map { PosterGame(it.gameId, it.title, it.coverUrl) },
                onOpenGame,
                Modifier.weight(1f)
            )
        }
    }

    if (adding) {
        AlertDialog(
            onDismissRequest = { adding = false },
            containerColor = ShelfColors.surface,
            title = { Text(stringResource(R.string.add_from_collection), color = ShelfColors.text) },
            text = {
                if (state.collection.isEmpty()) {
                    Text(stringResource(R.string.collection_needed), color = ShelfColors.muted)
                } else {
                    Column(Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState())) {
                        state.collection.forEach { entry ->
                            val onList = state.items.any { it.gameId == entry.gameId }
                            CollectionToggleRow(entry, onList) { viewModel.toggle(entry) }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { adding = false }) {
                    Text(stringResource(R.string.close), color = ShelfColors.accent)
                }
            }
        )
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            containerColor = ShelfColors.surface,
            title = { Text(stringResource(R.string.delete_custom_title), color = ShelfColors.text) },
            text = { Text(stringResource(R.string.delete_custom_body), color = ShelfColors.muted) },
            confirmButton = {
                TextButton(onClick = { viewModel.delete(onBack) }) {
                    Text(stringResource(R.string.delete), color = ShelfColors.accent)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) {
                    Text(stringResource(R.string.cancel), color = ShelfColors.muted)
                }
            }
        )
    }
}

private data class PosterGame(val id: Long, val title: String, val coverUrl: String?)

@Composable
private fun PosterGrid(games: List<PosterGame>, onOpenGame: (Long) -> Unit, modifier: Modifier = Modifier) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(112.dp),
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        items(games, key = { it.id }) { game ->
            val (cover, fallback) = steamCovers(game.id, game.coverUrl)
            GamePosterCard(
                title = game.title,
                coverUrl = cover,
                fallbackUrl = fallback,
                width = null,
                onClick = { onOpenGame(game.id) }
            )
        }
    }
}

@Composable
private fun ListTopBar(title: String, onBack: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(start = 4.dp, end = 16.dp, top = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.cd_back), tint = ShelfColors.text)
        }
        Text(
            title,
            color = ShelfColors.text,
            fontWeight = FontWeight.Black,
            fontSize = 22.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SectionTitle(title: String, action: String, onAction: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp, top = 18.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, color = ShelfColors.text, fontWeight = FontWeight.SemiBold, fontSize = 18.sp, modifier = Modifier.weight(1f))
        IconButton(onClick = onAction) {
            Icon(Icons.Outlined.Add, contentDescription = action, tint = ShelfColors.text)
        }
    }
}

@Composable
private fun DefaultRow(title: String, count: Int, onClick: () -> Unit) {
    ListRow(title, gamesLabel(count), onClick)
}

@Composable
private fun ListRow(title: String, subtitle: String, onClick: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Text(title, color = ShelfColors.text, fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
        Text(subtitle, color = ShelfColors.muted, fontSize = 13.sp)
    }
}

@Composable
private fun CollectionToggleRow(entry: LibraryEntry, onList: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            entry.title,
            color = ShelfColors.text,
            modifier = Modifier.weight(1f),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        if (onList) {
            Text(stringResource(R.string.on_list), color = ShelfColors.accent, fontSize = 12.sp)
        }
    }
}

@Composable
private fun NameDialog(
    title: String,
    hint: String,
    value: String,
    onValue: (String) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ShelfColors.surface,
        title = { Text(title, color = ShelfColors.text) },
        text = {
            OutlinedTextField(
                value = value,
                onValueChange = onValue,
                placeholder = { Text(hint) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = ShelfColors.text,
                    unfocusedTextColor = ShelfColors.text,
                    focusedBorderColor = ShelfColors.accent,
                    unfocusedBorderColor = ShelfColors.line,
                    cursorColor = ShelfColors.accent,
                    focusedPlaceholderColor = ShelfColors.muted,
                    unfocusedPlaceholderColor = ShelfColors.muted
                )
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm, enabled = value.trim().isNotEmpty()) {
                Text(stringResource(R.string.create), color = ShelfColors.accent)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel), color = ShelfColors.muted)
            }
        }
    )
}
