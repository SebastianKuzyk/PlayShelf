package pl.sebastiankuzyk.playshelf.ui.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import pl.sebastiankuzyk.playshelf.AppContainer
import pl.sebastiankuzyk.playshelf.R
import pl.sebastiankuzyk.playshelf.domain.YearGame
import pl.sebastiankuzyk.playshelf.ui.components.ShelfChip
import pl.sebastiankuzyk.playshelf.ui.theme.ShelfColors

@Composable
fun YearScreen(
    container: AppContainer,
    onBack: () -> Unit,
    onOpenGame: (Long) -> Unit
) {
    val userId = container.auth.currentUserId()
    val viewModel: YearViewModel = viewModel(
        key = "year-$userId",
        factory = YearViewModel.factory(container, userId)
    )
    val state by viewModel.ui.collectAsStateWithLifecycle()
    val numbers = state.numbers
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 28.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(end = 16.dp)) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.cd_back), tint = ShelfColors.text)
            }
            Text(
                stringResource(R.string.year_title, numbers.year),
                color = ShelfColors.text,
                fontWeight = FontWeight.Black,
                fontSize = 26.sp
            )
        }
        Row(
            Modifier
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            state.years.forEach { value ->
                ShelfChip(
                    text = value.toString(),
                    selected = value == numbers.year,
                    onClick = { viewModel.select(value) }
                )
            }
        }
        Text(
            stringResource(R.string.year_count, numbers.completed),
            color = ShelfColors.text,
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
        )
        if (numbers.genres.isEmpty()) {
            Text(
                stringResource(R.string.year_empty),
                color = ShelfColors.muted,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        } else {
            numbers.genres.forEach { (name, count) ->
                Text(
                    stringResource(R.string.year_genre, name, count),
                    color = ShelfColors.text,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 3.dp)
                )
            }
        }
        YearLine(stringResource(R.string.year_longest), numbers.longest, onOpenGame)
        YearLine(stringResource(R.string.year_best), numbers.best, onOpenGame)
    }
}

@Composable
private fun YearLine(label: String, game: YearGame?, onOpenGame: (Long) -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(ShelfColors.surface)
            .padding(14.dp)
    ) {
        Text(label, color = ShelfColors.muted, fontSize = 12.sp)
        if (game == null) {
            Text("—", color = ShelfColors.text, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        } else {
            Text(
                game.title,
                color = ShelfColors.text,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                modifier = Modifier.padding(top = 4.dp)
            )
            Text(game.detail, color = ShelfColors.wishlist, fontSize = 13.sp)
            androidx.compose.material3.TextButton(onClick = { onOpenGame(game.gameId) }) {
                Text(stringResource(R.string.year_open), color = ShelfColors.accent)
            }
        }
    }
}
