package pl.sebastiankuzyk.playshelf.ui.media

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import pl.sebastiankuzyk.playshelf.AppContainer
import pl.sebastiankuzyk.playshelf.R
import pl.sebastiankuzyk.playshelf.domain.CommunityOpinion
import pl.sebastiankuzyk.playshelf.domain.CommunityTier
import pl.sebastiankuzyk.playshelf.domain.OpinionComment
import pl.sebastiankuzyk.playshelf.domain.steamCovers
import pl.sebastiankuzyk.playshelf.ui.components.PosterFill
import pl.sebastiankuzyk.playshelf.ui.theme.ShelfColors

@Composable
fun MediaScreen(
    container: AppContainer,
    onOpenGame: (Long) -> Unit,
    onOpenTier: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val userId = container.auth.currentUserId()
    val viewModel: MediaViewModel = viewModel(
        key = "media-$userId",
        factory = MediaViewModel.factory(container, userId)
    )
    val state by viewModel.ui.collectAsStateWithLifecycle()
    var newTier by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(
            start = 16.dp,
            end = 16.dp,
            bottom = 24.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = stringResource(R.string.media_note),
                color = ShelfColors.muted,
                fontSize = 13.sp
            )
        }
        item { SectionTitle(stringResource(R.string.media_activity)) }
        if (state.moments.isEmpty()) {
            item { EmptyLine(stringResource(R.string.media_activity_empty)) }
        } else {
            items(state.moments, key = { "${it.authorName}-${it.gameId}-${it.finished}-${it.at}" }) { moment ->
                Text(
                    text = stringResource(
                        if (moment.finished) R.string.media_finished else R.string.media_started,
                        moment.authorName,
                        moment.title
                    ),
                    color = ShelfColors.text,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(ShelfColors.surface)
                        .clickable { onOpenGame(moment.gameId) }
                        .padding(12.dp)
                )
            }
        }
        item { SectionTitle(stringResource(R.string.media_opinions)) }
        if (state.opinions.isEmpty()) {
            item { EmptyLine(stringResource(R.string.media_opinions_empty)) }
        } else {
            items(state.opinions, key = { "${it.authorId}-${it.gameId}" }) { opinion ->
                val open = state.thread?.authorId == opinion.authorId &&
                    state.thread?.gameId == opinion.gameId
                OpinionCard(
                    opinion = opinion,
                    open = open,
                    comments = if (open) state.comments else emptyList(),
                    onOpenGame = { onOpenGame(opinion.gameId) },
                    onLike = { viewModel.toggleLike(opinion) },
                    onToggleComments = { viewModel.toggleThread(opinion.authorId, opinion.gameId) },
                    onComment = { parentId, body ->
                        viewModel.comment(opinion.authorId, opinion.gameId, parentId, body)
                    }
                )
            }
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SectionTitle(stringResource(R.string.media_tiers), Modifier.weight(1f))
                TextButton(onClick = { newTier = "" }) {
                    Icon(Icons.Outlined.Add, contentDescription = null, tint = ShelfColors.accent)
                    Text(
                        stringResource(R.string.tiers_new),
                        color = ShelfColors.accent,
                        modifier = Modifier.padding(start = 4.dp)
                    )
                }
            }
        }
        if (state.tiers.isEmpty()) {
            item { EmptyLine(stringResource(R.string.media_tiers_empty)) }
        } else {
            items(state.tiers, key = { it.id }) { tier ->
                TierCard(
                    tier = tier,
                    mine = tier.authorId == userId,
                    onOpen = { onOpenTier(tier.id) },
                    onCopy = { viewModel.copyTier(tier.id, onOpenTier) }
                )
            }
        }
    }

    val draft = newTier
    if (draft != null) {
        TierNameDialog(
            value = draft,
            onValue = { newTier = it },
            onDismiss = { newTier = null },
            onConfirm = {
                viewModel.createTier(draft) { id ->
                    newTier = null
                    onOpenTier(id)
                }
            }
        )
    }
}

@Composable
private fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(text, color = ShelfColors.text, fontWeight = FontWeight.Bold, fontSize = 18.sp, modifier = modifier)
}

@Composable
private fun EmptyLine(text: String) {
    Text(text, color = ShelfColors.muted, fontSize = 14.sp)
}

@Composable
private fun OpinionCard(
    opinion: CommunityOpinion,
    open: Boolean,
    comments: List<OpinionComment>,
    onOpenGame: () -> Unit,
    onLike: () -> Unit,
    onToggleComments: () -> Unit,
    onComment: (Long?, String) -> Unit
) {
    var draft by remember(opinion.authorId, opinion.gameId) { mutableStateOf("") }
    var replyTo by remember(opinion.authorId, opinion.gameId) { mutableStateOf<OpinionComment?>(null) }
    val (portrait, fallback) = steamCovers(opinion.gameId, opinion.coverUrl)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(ShelfColors.surface)
            .padding(12.dp)
    ) {
        Row(verticalAlignment = Alignment.Top) {
            PosterFill(
                title = opinion.title,
                coverUrl = portrait,
                fallbackUrl = fallback,
                modifier = Modifier
                    .width(64.dp)
                    .height(96.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onOpenGame)
            )
            Column(Modifier.padding(start = 12.dp).weight(1f)) {
                Text(
                    opinion.title,
                    color = ShelfColors.text,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.clickable(onClick = onOpenGame)
                )
                Text(opinion.authorName, color = ShelfColors.muted, fontSize = 13.sp)
                opinion.userRating?.let { score ->
                    Text(
                        stringResource(R.string.media_score, score),
                        color = ShelfColors.wishlist,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp
                    )
                }
                opinion.review?.let { text ->
                    var shown by remember(opinion.authorId, opinion.gameId, opinion.updatedAt) {
                        mutableStateOf(!opinion.spoiler)
                    }
                    if (shown) {
                        Text(
                            text,
                            color = ShelfColors.text,
                            fontSize = 14.sp,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                    } else {
                        TextButton(onClick = { shown = true }) {
                            Text(stringResource(R.string.review_show_spoiler), color = ShelfColors.wishlist)
                        }
                    }
                }
            }
        }
        Row(
            modifier = Modifier.padding(top = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable(onClick = onLike)
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = if (opinion.liked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                    contentDescription = stringResource(if (opinion.liked) R.string.cd_unlike else R.string.cd_like),
                    tint = if (opinion.liked) ShelfColors.accent else ShelfColors.muted,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    opinion.likeCount.toString(),
                    color = ShelfColors.muted,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(start = 6.dp)
                )
            }
            Row(
                modifier = Modifier
                    .padding(start = 8.dp)
                    .clip(RoundedCornerShape(50))
                    .clickable(onClick = onToggleComments)
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Outlined.ChatBubbleOutline,
                    contentDescription = stringResource(R.string.cd_comments),
                    tint = if (open) ShelfColors.text else ShelfColors.muted,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    opinion.commentCount.toString(),
                    color = ShelfColors.muted,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(start = 6.dp)
                )
            }
        }
        if (open) {
            val roots = comments.filter { it.parentId == null }
            val replies = comments.filter { it.parentId != null }.groupBy { it.parentId }
            Spacer(Modifier.height(8.dp))
            roots.forEach { comment ->
                CommentLine(comment, onReply = { replyTo = comment })
                replies[comment.id].orEmpty().forEach { reply ->
                    CommentLine(reply, nested = true, onReply = {})
                }
            }
            val answering = replyTo
            val send = {
                if (draft.trim().isNotEmpty()) {
                    onComment(answering?.id, draft)
                    draft = ""
                    replyTo = null
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    modifier = Modifier.weight(1f),
                    placeholder = {
                        Text(
                            if (answering == null) stringResource(R.string.media_comment_hint)
                            else stringResource(R.string.media_reply_hint, answering.userName)
                        )
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = { send() }),
                    colors = fieldColors()
                )
                TextButton(onClick = send, enabled = draft.trim().isNotEmpty()) {
                    Text(stringResource(R.string.media_send), color = ShelfColors.accent)
                }
            }
            if (answering != null) {
                TextButton(onClick = { replyTo = null }) {
                    Text(stringResource(R.string.cancel), color = ShelfColors.muted)
                }
            }
        }
    }
}

@Composable
private fun CommentLine(
    comment: OpinionComment,
    nested: Boolean = false,
    onReply: () -> Unit
) {
    Column(Modifier.padding(start = if (nested) 16.dp else 0.dp, top = 8.dp)) {
        Text(comment.userName, color = ShelfColors.wishlist, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        Text(comment.body, color = ShelfColors.text, fontSize = 14.sp)
        if (!nested) {
            Text(
                stringResource(R.string.media_reply),
                color = ShelfColors.muted,
                fontSize = 12.sp,
                modifier = Modifier
                    .padding(top = 2.dp)
                    .clickable(onClick = onReply)
            )
        }
    }
}

@Composable
private fun TierCard(
    tier: CommunityTier,
    mine: Boolean,
    onOpen: () -> Unit,
    onCopy: () -> Unit
) {
    val games = pluralStringResource(R.plurals.media_games, tier.itemCount, tier.itemCount)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(ShelfColors.surface)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(tier.name, color = ShelfColors.text, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(
                stringResource(R.string.media_tier_by, tier.authorName, games),
                color = ShelfColors.muted,
                fontSize = 13.sp
            )
        }
        TextButton(onClick = if (mine) onOpen else onCopy) {
            Text(
                stringResource(if (mine) R.string.media_edit_tier else R.string.media_copy_tier),
                color = ShelfColors.accent
            )
        }
    }
}

@Composable
private fun TierNameDialog(
    value: String,
    onValue: (String) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ShelfColors.surface,
        title = { Text(stringResource(R.string.tiers_new), color = ShelfColors.text) },
        text = {
            OutlinedTextField(
                value = value,
                onValueChange = onValue,
                placeholder = { Text(stringResource(R.string.tiers_name_hint)) },
                singleLine = true,
                colors = fieldColors()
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

@Composable
private fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = ShelfColors.text,
    unfocusedTextColor = ShelfColors.text,
    focusedBorderColor = ShelfColors.accent,
    unfocusedBorderColor = ShelfColors.line,
    cursorColor = ShelfColors.accent,
    focusedPlaceholderColor = ShelfColors.muted,
    unfocusedPlaceholderColor = ShelfColors.muted
)
