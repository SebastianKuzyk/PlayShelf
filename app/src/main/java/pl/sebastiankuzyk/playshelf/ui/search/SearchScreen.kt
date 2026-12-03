package pl.sebastiankuzyk.playshelf.ui.search

import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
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
import pl.sebastiankuzyk.playshelf.domain.releaseYear
import pl.sebastiankuzyk.playshelf.ui.components.CenteredProgress
import pl.sebastiankuzyk.playshelf.ui.components.EmptyHint
import pl.sebastiankuzyk.playshelf.ui.components.PosterFill
import pl.sebastiankuzyk.playshelf.ui.components.loadErrorText
import pl.sebastiankuzyk.playshelf.ui.theme.ShelfColors

@Composable
fun SearchScreen(
    container: AppContainer,
    onBack: () -> Unit,
    onOpenGame: (Long) -> Unit
) {
    val viewModel: SearchViewModel = viewModel(factory = SearchViewModel.factory(container))
    val state by viewModel.ui.collectAsStateWithLifecycle()
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }

    Column(Modifier.fillMaxSize()) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(end = 16.dp)) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.cd_back), tint = ShelfColors.text)
            }
            OutlinedTextField(
                value = state.query,
                onValueChange = viewModel::onQueryChange,
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(focus),
                placeholder = { Text(stringResource(R.string.search_hint)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions.Default,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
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
            )
        }
        if (state.sample) {
            Text(
                text = stringResource(R.string.search_sample_note),
                color = ShelfColors.muted,
                fontSize = 12.sp,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
        }
        when {
            state.loading -> CenteredProgress()
            state.error != null -> EmptyHint(
                title = stringResource(R.string.catalog_failed),
                body = loadErrorText(state.error!!)
            )
            state.showHint && state.games.isEmpty() -> EmptyHint(
                title = stringResource(R.string.search_title),
                body = stringResource(R.string.search_prompt)
            )
            state.games.isEmpty() -> EmptyHint(
                title = stringResource(R.string.search_empty),
                body = stringResource(R.string.search_prompt)
            )
            else -> LazyColumn(Modifier.fillMaxSize()) {
                items(state.games, key = { it.id }) { game ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenGame(game.id) }
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PosterFill(
                            title = game.title,
                            coverUrl = game.coverUrl,
                            modifier = Modifier
                                .size(width = 54.dp, height = 80.dp)
                                .clip(RoundedCornerShape(6.dp))
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                game.title,
                                color = ShelfColors.text,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            val meta = listOfNotNull(
                                releaseYear(game.released),
                                game.genres.take(2).joinToString(" · ").ifBlank { null }
                            ).joinToString(" · ")
                            if (meta.isNotBlank()) {
                                Spacer(Modifier.height(2.dp))
                                Text(meta, color = ShelfColors.muted, fontSize = 12.sp, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
    }
}
