package pl.sebastiankuzyk.playshelf.ui.profile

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import pl.sebastiankuzyk.playshelf.AppContainer
import pl.sebastiankuzyk.playshelf.R
import pl.sebastiankuzyk.playshelf.data.remote.CheapSharkLinks
import pl.sebastiankuzyk.playshelf.domain.GameStatus
import pl.sebastiankuzyk.playshelf.domain.formatScore
import pl.sebastiankuzyk.playshelf.domain.formatWhen
import pl.sebastiankuzyk.playshelf.ui.components.InfoCard
import pl.sebastiankuzyk.playshelf.ui.components.SectionHeader
import pl.sebastiankuzyk.playshelf.ui.components.label
import pl.sebastiankuzyk.playshelf.ui.components.openUrl
import pl.sebastiankuzyk.playshelf.ui.theme.ShelfColors

@Composable
fun ProfileScreen(
    container: AppContainer,
    onOpenGame: (Long) -> Unit,
    onOpenFriend: (Long) -> Unit
) {
    val userId = container.auth.currentUserId()
    val viewModel: ProfileViewModel = viewModel(
        key = "profile-$userId",
        factory = ProfileViewModel.factory(container, userId)
    )
    val state by viewModel.ui.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val ratings = state.entries.mapNotNull { it.userRating }
    val reviews = state.entries.count { !it.review.isNullOrBlank() }
    val average = if (ratings.isEmpty()) "—" else formatScore(ratings.average())
    var friendsTab by rememberSaveable { mutableStateOf(false) }
    val stats = GameStatus.entries.map { status ->
        status.label() to state.entries.count { it.status == status }.toString()
    } + listOf(
        stringResource(R.string.profile_reviews) to reviews.toString(),
        stringResource(R.string.profile_avg) to average,
        stringResource(R.string.profile_lists) to state.listCount.toString()
    )

    Column(Modifier.fillMaxSize()) {
        Text(
            stringResource(R.string.profile_title),
            color = ShelfColors.text,
            fontWeight = FontWeight.Black,
            fontSize = 28.sp,
            modifier = Modifier.padding(start = 16.dp, top = 16.dp, end = 16.dp)
        )
        Row(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            ProfileTab(stringResource(R.string.profile_me), selected = !friendsTab) { friendsTab = false }
            Spacer(Modifier.width(8.dp))
            ProfileTab(stringResource(R.string.friends_title), selected = friendsTab) { friendsTab = true }
        }
        if (friendsTab) {
            FriendsPane(container = container, onOpenFriend = onOpenFriend, modifier = Modifier.weight(1f))
            return@Column
        }
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(bottom = 24.dp)
        ) {
        Text(
            stringResource(R.string.profile_subtitle),
            color = ShelfColors.muted,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
        )
        Spacer(Modifier.height(12.dp))
        stats.chunked(2).forEach { row ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                row.forEach { (label, value) ->
                    Column(
                        Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(ShelfColors.surface)
                            .padding(14.dp)
                    ) {
                        Text(value, color = ShelfColors.text, fontWeight = FontWeight.Black, fontSize = 22.sp)
                        Text(label, color = ShelfColors.muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
        InfoCard(
            title = state.displayName.ifBlank { stringResource(R.string.profile_account) },
            body = state.email.ifBlank { stringResource(R.string.profile_subtitle) },
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
        )
        Button(
            onClick = viewModel::logout,
            modifier = Modifier
                .padding(horizontal = 16.dp)
                .fillMaxWidth()
                .height(48.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = ShelfColors.surfaceHigh,
                contentColor = ShelfColors.text
            )
        ) {
            Text(stringResource(R.string.logout), fontWeight = FontWeight.SemiBold)
        }
        SectionHeader(stringResource(R.string.profile_recent), modifier = Modifier.padding(top = 16.dp, bottom = 8.dp))
        if (state.entries.isEmpty()) {
            Text(
                stringResource(R.string.profile_no_recent),
                color = ShelfColors.muted,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        } else {
            state.entries.take(6).forEach { entry ->
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clickable { onOpenGame(entry.gameId) }
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Text(entry.title, color = ShelfColors.text, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        "${entry.status.label()} · ${formatWhen(entry.updatedAt)}",
                        color = ShelfColors.muted,
                        fontSize = 12.sp
                    )
                }
            }
        }
        Row(Modifier.padding(horizontal = 4.dp, vertical = 8.dp)) {
            TextButton(onClick = { context.openUrl(CheapSharkLinks.STEAM) }) {
                Text(stringResource(R.string.attribution_steam), color = ShelfColors.muted)
            }
            TextButton(onClick = { context.openUrl(CheapSharkLinks.HOME) }) {
                Text(stringResource(R.string.attribution_cheap), color = ShelfColors.muted)
            }
        }
        }
    }
}

@Composable
private fun ProfileTab(label: String, selected: Boolean, onClick: () -> Unit) {
    Text(
        label,
        color = if (selected) ShelfColors.text else ShelfColors.muted,
        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) ShelfColors.surfaceHigh else ShelfColors.surface)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp)
    )
}
