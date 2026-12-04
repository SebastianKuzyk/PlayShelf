package pl.sebastiankuzyk.playshelf.ui.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import pl.sebastiankuzyk.playshelf.AppContainer
import pl.sebastiankuzyk.playshelf.R
import pl.sebastiankuzyk.playshelf.data.repository.Person
import pl.sebastiankuzyk.playshelf.domain.LibraryEntry
import pl.sebastiankuzyk.playshelf.domain.polishCount
import pl.sebastiankuzyk.playshelf.domain.steamCovers
import pl.sebastiankuzyk.playshelf.ui.components.CenteredProgress
import pl.sebastiankuzyk.playshelf.ui.components.PosterFill
import pl.sebastiankuzyk.playshelf.ui.components.SectionHeader
import pl.sebastiankuzyk.playshelf.ui.theme.ShelfColors

@Composable
fun FriendsPane(
    container: AppContainer,
    onOpenFriend: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val me = container.auth.currentUserId()
    val viewModel: FriendsViewModel = viewModel(
        key = "friends-$me",
        factory = FriendsViewModel.factory(container, me)
    )
    val state by viewModel.ui.collectAsStateWithLifecycle()
    LazyColumn(modifier.fillMaxSize(), contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 24.dp)) {
        item {
            Text(
                stringResource(R.string.friends_note),
                color = ShelfColors.muted,
                fontSize = 13.sp,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
            OutlinedTextField(
                value = state.query,
                onValueChange = viewModel::setQuery,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                singleLine = true,
                placeholder = { Text(stringResource(R.string.friends_search_hint)) },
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
        }
        if (state.query.isNotBlank()) {
            if (state.results.isEmpty()) {
                item {
                    Text(
                        stringResource(R.string.friends_empty_search),
                        color = ShelfColors.muted,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            } else {
                items(state.results, key = { "find-${it.id}" }) { person ->
                    PersonRow(person, onOpen = { onOpenFriend(person.id) }, onToggle = { viewModel.toggle(person) })
                }
            }
        } else {
            item { SectionHeader(stringResource(R.string.friends_following)) }
            if (state.following.isEmpty()) {
                item { Empty(stringResource(R.string.friends_none)) }
            } else {
                items(state.following, key = { "out-${it.id}" }) { person ->
                    PersonRow(person, onOpen = { onOpenFriend(person.id) }, onToggle = { viewModel.toggle(person) })
                }
            }
            item { SectionHeader(stringResource(R.string.friends_followers)) }
            if (state.followers.isEmpty()) {
                item { Empty(stringResource(R.string.friends_no_followers)) }
            } else {
                items(state.followers, key = { "in-${it.id}" }) { person ->
                    PersonRow(person, onOpen = { onOpenFriend(person.id) }, onToggle = { viewModel.toggle(person) })
                }
            }
        }
    }
}

@Composable
fun FriendProfileScreen(
    container: AppContainer,
    friendId: Long,
    onBack: () -> Unit,
    onOpenGame: (Long) -> Unit
) {
    val me = container.auth.currentUserId()
    val viewModel: FriendProfileViewModel = viewModel(
        key = "friend-$me-$friendId",
        factory = FriendProfileViewModel.factory(container, me, friendId)
    )
    val state by viewModel.ui.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxSize()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(
                    Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = stringResource(R.string.cd_back),
                    tint = ShelfColors.text
                )
            }
            Text(
                state.name.ifBlank { stringResource(R.string.friends_title) },
                color = ShelfColors.text,
                fontWeight = FontWeight.Black,
                fontSize = 22.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        when {
            state.loading -> CenteredProgress(Modifier.fillMaxSize())
            state.missing -> Text(
                stringResource(R.string.friend_missing),
                color = ShelfColors.muted,
                modifier = Modifier.padding(16.dp)
            )
            else -> Column(
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 24.dp)
            ) {
                Text(state.email, color = ShelfColors.muted, modifier = Modifier.padding(horizontal = 16.dp))
                if (state.followsYou) {
                    Text(
                        stringResource(R.string.friends_follows_you),
                        color = ShelfColors.wishlist,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                    )
                }
                Button(
                    onClick = viewModel::toggleFollow,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (state.following) ShelfColors.surfaceHigh else ShelfColors.accent,
                        contentColor = ShelfColors.text
                    )
                ) {
                    Text(
                        stringResource(if (state.following) R.string.friends_following_btn else R.string.friends_follow),
                        fontWeight = FontWeight.SemiBold
                    )
                }
                StatsRow(state.stats.playedThisMonth, state.stats.startedThisMonth, state.stats.completedThisYear)
                SectionHeader(stringResource(R.string.pulpit_playing))
                if (state.playing.isEmpty()) {
                    Empty(stringResource(R.string.friend_playing_empty))
                } else {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        state.playing.forEach { entry ->
                            PlayingCover(entry) { onOpenGame(entry.gameId) }
                        }
                    }
                }
                SectionHeader(stringResource(R.string.pulpit_wishlist))
                GameLines(state.wishlist, stringResource(R.string.friend_wishlist_empty), onOpenGame)
                SectionHeader(stringResource(R.string.status_completed))
                GameLines(state.finished, stringResource(R.string.friend_done_empty), onOpenGame)
                SectionHeader(stringResource(R.string.friend_opinions))
                if (state.opinions.isEmpty()) {
                    Empty(stringResource(R.string.friend_opinions_empty))
                } else {
                    state.opinions.forEach { entry ->
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .clickable { onOpenGame(entry.gameId) }
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                        ) {
                            Text(entry.title, color = ShelfColors.text, fontWeight = FontWeight.SemiBold)
                            entry.userRating?.let { score ->
                                Text(stringResource(R.string.media_score, score), color = ShelfColors.wishlist, fontSize = 13.sp)
                            }
                            entry.review?.takeIf { it.isNotBlank() }?.let { text ->
                                key(entry.gameId) {
                                var shown by remember(entry.updatedAt) { mutableStateOf(!entry.reviewSpoiler) }
                                if (shown) {
                                    Text(text, color = ShelfColors.text, fontSize = 14.sp)
                                } else {
                                    TextButton(onClick = { shown = true }) {
                                        Text(stringResource(R.string.review_show_spoiler), color = ShelfColors.wishlist)
                                    }
                                }
                                }
                            }
                        }
                    }
                }
                SectionHeader(stringResource(R.string.friend_lists))
                if (state.lists.isEmpty()) {
                    Empty(stringResource(R.string.friend_lists_empty))
                } else {
                    state.lists.forEach { row ->
                        val open = state.openKey == row.key
                        Column(Modifier.fillMaxWidth()) {
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .clickable { viewModel.toggleList(row) }
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(row.name, color = ShelfColors.text, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        if (row.tier) stringResource(R.string.tiers_title) else stringResource(R.string.friend_custom_list),
                                        color = ShelfColors.muted,
                                        fontSize = 12.sp
                                    )
                                }
                                Text(row.count.toString(), color = ShelfColors.muted)
                            }
                            if (open) {
                                if (state.openItems.isEmpty()) {
                                    Empty(stringResource(R.string.pulpit_catalog_empty))
                                } else {
                                    state.openItems.forEach { title ->
                                        Text(
                                            title,
                                            color = ShelfColors.text,
                                            modifier = Modifier.padding(start = 28.dp, end = 16.dp, bottom = 6.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PersonRow(person: Person, onOpen: () -> Unit, onToggle: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(person.name, color = ShelfColors.text, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(person.email, color = ShelfColors.muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (person.followsYou) {
                Text(stringResource(R.string.friends_follows_you), color = ShelfColors.wishlist, fontSize = 12.sp)
            }
        }
        TextButton(onClick = onToggle) {
            Text(
                stringResource(if (person.following) R.string.friends_following_btn else R.string.friends_follow),
                color = ShelfColors.accent
            )
        }
    }
}

@Composable
private fun PlayingCover(entry: LibraryEntry, onClick: () -> Unit) {
    val (portrait, fallback) = steamCovers(entry.gameId, entry.coverUrl)
    Column(Modifier.width(96.dp).clickable(onClick = onClick)) {
        PosterFill(
            title = entry.title,
            coverUrl = portrait,
            fallbackUrl = fallback,
            modifier = Modifier
                .width(96.dp)
                .height(144.dp)
                .clip(RoundedCornerShape(10.dp))
        )
        Text(
            entry.title,
            color = ShelfColors.text,
            fontSize = 12.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 4.dp)
        )
    }
}

@Composable
private fun GameLines(entries: List<LibraryEntry>, empty: String, onOpenGame: (Long) -> Unit) {
    if (entries.isEmpty()) {
        Empty(empty)
    } else {
        entries.forEach { entry ->
            Text(
                entry.title,
                color = ShelfColors.text,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenGame(entry.gameId) }
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            )
        }
    }
}

@Composable
private fun StatsRow(played: Int, started: Int, finished: Int) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(ShelfColors.surface)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.pulpit_stats_month), color = ShelfColors.muted, fontSize = 12.sp)
            Text(polishCount(played, "ograna", "ograne", "ogranych"), color = ShelfColors.text, fontWeight = FontWeight.SemiBold)
            Text(polishCount(started, "zaczęta", "zaczęte", "zaczętych"), color = ShelfColors.text, fontWeight = FontWeight.SemiBold)
        }
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.pulpit_stats_year), color = ShelfColors.muted, fontSize = 12.sp)
            Text(polishCount(finished, "ukończona", "ukończone", "ukończonych"), color = ShelfColors.text, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun Empty(text: String) {
    Text(text, color = ShelfColors.muted, fontSize = 14.sp, modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp))
}
