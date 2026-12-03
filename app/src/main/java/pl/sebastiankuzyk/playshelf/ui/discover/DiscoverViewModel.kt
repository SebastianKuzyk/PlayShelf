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
import pl.sebastiankuzyk.playshelf.domain.LoadError
import pl.sebastiankuzyk.playshelf.domain.Outcome

data class DiscoverUi(
    val loading: Boolean = true,
    val keyMissing: Boolean = false,
    val sample: Boolean = false,
    val error: LoadError? = null,
    val playing: List<LibraryEntry> = emptyList(),
    val rows: List<DiscoverRow> = emptyList()
)

private sealed interface CatalogState {
    data object Loading : CatalogState
    data class Ready(val rows: List<DiscoverRow>, val sample: Boolean, val keyMissing: Boolean) : CatalogState
    data class Failed(val error: LoadError, val keyMissing: Boolean) : CatalogState
}

class DiscoverViewModel(
    private val games: GameRepository,
    library: LibraryRepository
) : ViewModel() {
    private val catalog = MutableStateFlow<CatalogState>(CatalogState.Loading)
    private var loadJob: Job? = null

    val ui: StateFlow<DiscoverUi> = combine(catalog, library.observeAll()) { state, entries ->
        val playing = entries.filter { it.status == GameStatus.PLAYING }
        when (state) {
            CatalogState.Loading -> DiscoverUi(loading = true, playing = playing)
            is CatalogState.Ready -> DiscoverUi(
                loading = false,
                keyMissing = state.keyMissing,
                sample = state.sample,
                playing = playing,
                rows = state.rows
            )
            is CatalogState.Failed -> DiscoverUi(
                loading = false,
                keyMissing = state.keyMissing,
                error = state.error,
                playing = playing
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
            if (!games.hasKey) {
                catalog.value = CatalogState.Ready(
                    rows = listOf(DiscoverRow(CatalogShelf.Sample, SampleCatalog.summaries())),
                    sample = true,
                    keyMissing = true
                )
                return@launch
            }
            when (val result = games.discover()) {
                is Outcome.Ok -> catalog.value = CatalogState.Ready(result.value, sample = false, keyMissing = false)
                is Outcome.Err -> catalog.value = CatalogState.Failed(result.error, keyMissing = false)
            }
        }
    }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return DiscoverViewModel(container.games, container.library) as T
            }
        }
    }
}
