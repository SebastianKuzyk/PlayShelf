package pl.sebastiankuzyk.playshelf.ui.tiers

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import pl.sebastiankuzyk.playshelf.AppContainer
import pl.sebastiankuzyk.playshelf.R
import pl.sebastiankuzyk.playshelf.domain.LibraryEntry
import pl.sebastiankuzyk.playshelf.domain.TierPlacement
import pl.sebastiankuzyk.playshelf.domain.Tiers
import pl.sebastiankuzyk.playshelf.domain.steamCovers
import pl.sebastiankuzyk.playshelf.domain.formatWhen
import pl.sebastiankuzyk.playshelf.domain.gamesLabel
import pl.sebastiankuzyk.playshelf.ui.components.EmptyHint
import pl.sebastiankuzyk.playshelf.ui.components.GamePosterCard
import pl.sebastiankuzyk.playshelf.ui.components.PosterFill
import pl.sebastiankuzyk.playshelf.ui.components.ShelfChip
import pl.sebastiankuzyk.playshelf.ui.components.tierColors
import pl.sebastiankuzyk.playshelf.ui.theme.ShelfColors

@Composable
fun TierListsScreen(
    container: AppContainer,
    onOpen: (Long) -> Unit
) {
    val userId = container.auth.currentUserId()
    val viewModel: TierListsViewModel = viewModel(
        key = "tiers-$userId",
        factory = TierListsViewModel.factory(container, userId)
    )
    val lists by viewModel.lists.collectAsStateWithLifecycle()
    var creating by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }

    Column(Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 4.dp, top = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                stringResource(R.string.tiers_title),
                color = ShelfColors.text,
                fontWeight = FontWeight.Black,
                fontSize = 28.sp,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = { creating = true }) {
                Icon(Icons.Outlined.Add, contentDescription = stringResource(R.string.tiers_new), tint = ShelfColors.text)
            }
        }
        if (lists.isEmpty()) {
            EmptyHint(
                title = stringResource(R.string.tiers_title),
                body = stringResource(R.string.tiers_empty),
                action = stringResource(R.string.tiers_new),
                onAction = { creating = true }
            )
        } else {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                lists.forEach { list ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpen(list.id) }
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Text(list.name, color = ShelfColors.text, fontWeight = FontWeight.SemiBold, fontSize = 18.sp)
                        Text(
                            "${gamesLabel(list.itemCount)} · ${formatWhen(list.createdAt)}",
                            color = ShelfColors.muted,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }
    }

    if (creating) {
        AlertDialog(
            onDismissRequest = { creating = false },
            containerColor = ShelfColors.surface,
            title = { Text(stringResource(R.string.tiers_new), color = ShelfColors.text) },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    placeholder = { Text(stringResource(R.string.tiers_name_hint)) },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.create(name) { id ->
                        name = ""
                        creating = false
                        onOpen(id)
                    }
                }) { Text(stringResource(R.string.create), color = ShelfColors.accent) }
            },
            dismissButton = {
                TextButton(onClick = { creating = false }) {
                    Text(stringResource(R.string.cancel), color = ShelfColors.muted)
                }
            }
        )
    }
}

@Composable
fun TierEditorScreen(
    container: AppContainer,
    listId: Long,
    onBack: () -> Unit
) {
    val userId = container.auth.currentUserId()
    val viewModel: TierEditorViewModel = viewModel(
        key = "tier-$userId-$listId",
        factory = TierEditorViewModel.factory(container, userId, listId)
    )
    val state by viewModel.ui.collectAsStateWithLifecycle()
    var target by remember { mutableStateOf("A") }
    var adding by remember { mutableStateOf(false) }
    var moving by remember { mutableStateOf<TierPlacement?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }
    val list = state.list

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 24.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.cd_back), tint = ShelfColors.text)
            }
            Text(
                text = list?.name ?: stringResource(R.string.tiers_title),
                color = ShelfColors.text,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = { confirmDelete = true }, enabled = list != null) {
                Icon(Icons.Outlined.Delete, contentDescription = stringResource(R.string.cd_delete), tint = ShelfColors.text)
            }
        }
        if (state.missing && list == null) {
            EmptyHint(title = stringResource(R.string.tiers_title), body = stringResource(R.string.error_not_found))
        } else {
        Text(
            stringResource(R.string.tier_target),
            color = ShelfColors.muted,
            fontSize = 13.sp,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
        )
        Row(
            Modifier
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Tiers.order.forEach { tier ->
                val colors = tierColors(tier)
                ShelfChip(
                    text = tier,
                    selected = target == tier,
                    onClick = { target = tier },
                    selectedColor = colors.first,
                    selectedText = colors.second
                )
            }
        }
        TextButton(onClick = { adding = true }, modifier = Modifier.padding(horizontal = 8.dp)) {
            Text(stringResource(R.string.add_from_collection), color = ShelfColors.accent)
        }
        Tiers.order.forEach { tier ->
            val colors = tierColors(tier)
            val lane = state.items.filter { it.tier == tier }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .padding(start = 12.dp)
                        .size(36.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(colors.first),
                    contentAlignment = Alignment.Center
                ) {
                    Text(tier, color = colors.second, fontWeight = FontWeight.Black)
                }
                Row(
                    Modifier
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (lane.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .width(88.dp)
                                .height(132.dp)
                                .border(1.dp, ShelfColors.line, RoundedCornerShape(8.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(stringResource(R.string.tier_empty), color = ShelfColors.muted, fontSize = 12.sp)
                        }
                    } else {
                        lane.forEach { item ->
                            val (cover, fallback) = steamCovers(item.gameId, item.coverUrl)
                            GamePosterCard(
                                title = item.title,
                                coverUrl = cover,
                                fallbackUrl = fallback,
                                width = 92.dp,
                                onClick = { moving = item }
                            )
                        }
                    }
                }
            }
        }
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
                            CollectionPickRow(entry, state.items.firstOrNull { it.gameId == entry.gameId }?.tier) {
                                viewModel.assign(entry, target)
                            }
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

    val selected = moving
    if (selected != null) {
        AlertDialog(
            onDismissRequest = { moving = null },
            containerColor = ShelfColors.surface,
            title = { Text(selected.title, color = ShelfColors.text) },
            text = {
                Column {
                    Text(stringResource(R.string.move_game), color = ShelfColors.muted, fontSize = 13.sp)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                        Tiers.order.forEach { tier ->
                            val colors = tierColors(tier)
                            ShelfChip(
                                text = tier,
                                selected = selected.tier == tier,
                                onClick = {
                                    val entry = state.collection.firstOrNull { it.gameId == selected.gameId }
                                        ?: LibraryEntry(
                                            gameId = selected.gameId,
                                            title = selected.title,
                                            coverUrl = selected.coverUrl,
                                            status = pl.sebastiankuzyk.playshelf.domain.GameStatus.BACKLOG,
                                            userRating = null,
                                            review = null,
                                            addedAt = 0L,
                                            updatedAt = 0L
                                        )
                                    viewModel.assign(entry, tier)
                                    moving = null
                                },
                                selectedColor = colors.first,
                                selectedText = colors.second
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.removeItem(selected.gameId)
                    moving = null
                }) { Text(stringResource(R.string.remove_from_list), color = ShelfColors.accent) }
            },
            dismissButton = {
                TextButton(onClick = { moving = null }) {
                    Text(stringResource(R.string.cancel), color = ShelfColors.muted)
                }
            }
        )
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            containerColor = ShelfColors.surface,
            title = { Text(stringResource(R.string.delete_list_title), color = ShelfColors.text) },
            text = { Text(stringResource(R.string.delete_list_body), color = ShelfColors.muted) },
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

@Composable
private fun CollectionPickRow(entry: LibraryEntry, currentTier: String?, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val (cover, fallback) = steamCovers(entry.gameId, entry.coverUrl)
        PosterFill(
            title = entry.title,
            coverUrl = cover,
            fallbackUrl = fallback,
            modifier = Modifier
                .size(width = 36.dp, height = 54.dp)
                .clip(RoundedCornerShape(4.dp))
        )
        Text(
            entry.title,
            color = ShelfColors.text,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 10.dp)
        )
        if (currentTier != null) {
            val colors = tierColors(currentTier)
            Text(
                currentTier,
                color = colors.second,
                fontWeight = FontWeight.Black,
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(colors.first)
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            )
        }
    }
}
