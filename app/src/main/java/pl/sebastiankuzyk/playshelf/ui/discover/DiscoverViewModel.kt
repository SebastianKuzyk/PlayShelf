package pl.sebastiankuzyk.playshelf.ui.discover

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import pl.sebastiankuzyk.playshelf.AppContainer
import pl.sebastiankuzyk.playshelf.data.repository.GameRepository
import pl.sebastiankuzyk.playshelf.data.repository.LibraryRepository
import pl.sebastiankuzyk.playshelf.data.sample.SampleCatalog
import pl.sebastiankuzyk.playshelf.domain.CatalogShelf
import pl.sebastiankuzyk.playshelf.domain.DiscoverRow
import pl.sebastiankuzyk.playshelf.domain.GameStatus
import pl.sebastiankuzyk.playshelf.domain.LibraryEntry
import pl.sebastiankuzyk.playshelf.domain.Outcome

data class DiscoverUi(
    val loading: Boolean = true,
    val sample: Boolean = false,
    val playing: List<LibraryEntry> = emptyList(),
    val rows: List<DiscoverRow> = emptyList()
)

private sealed interface CatalogState {
    data object Loading : CatalogState
    data class Ready(val rows: List<DiscoverRow>, val sample: Boolean) : CatalogState
}

class DiscoverViewModel(
    private val games: GameRepository,
    private val userId: Long,
    library: LibraryRepository
) : ViewModel() {
    private val catalog = MutableStateFlow<CatalogState>(CatalogState.Loading)
    private var loadJob: Job? = null

    val ui: StateFlow<DiscoverUi> = combine(catalog, library.observeAll(userId)) { state, entries ->
        val playing = entries.filter { it.status == GameStatus.PLAYING }
        when (state) {
            CatalogState.Loading -> DiscoverUi(loading = true, playing = playing)
            is CatalogState.Ready -> DiscoverUi(
                loading = false,
                sample = state.sample,
                playing = playing,
                rows = state.rows
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DiscoverUi())

    init {
        refresh()
    }

    fun refresh() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            catalog.value = CatalogState.Loading
            when (val result = games.discover()) {
                is Outcome.Ok -> {
                    val sample = result.value.all { it.shelf == CatalogShelf.Sample }
                    catalog.value = CatalogState.Ready(result.value, sample)
                }
                is Outcome.Err -> catalog.value = CatalogState.Ready(
                    rows = listOf(DiscoverRow(CatalogShelf.Sample, SampleCatalog.summaries())),
                    sample = true
                )
            }
        }
    }

    companion object {
        fun factory(container: AppContainer, userId: Long): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return DiscoverViewModel(container.games, userId, container.library) as T
                }
            }
    }
}
