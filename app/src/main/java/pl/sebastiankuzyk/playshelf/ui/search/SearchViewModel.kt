package pl.sebastiankuzyk.playshelf.ui.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.delay
import pl.sebastiankuzyk.playshelf.AppContainer
import pl.sebastiankuzyk.playshelf.data.repository.GameRepository
import pl.sebastiankuzyk.playshelf.data.sample.SampleCatalog
import pl.sebastiankuzyk.playshelf.domain.GameSummary
import pl.sebastiankuzyk.playshelf.domain.LoadError
import pl.sebastiankuzyk.playshelf.domain.Outcome

data class SearchUi(
    val query: String = "",
    val loading: Boolean = false,
    val sample: Boolean = false,
    val showHint: Boolean = true,
    val games: List<GameSummary> = emptyList(),
    val error: LoadError? = null
)

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class SearchViewModel(private val games: GameRepository) : ViewModel() {
    private val query = MutableStateFlow("")

    val ui: StateFlow<SearchUi> = query.flatMapLatest { raw ->
        flow {
            val trimmed = raw.trim()
            if (trimmed.isEmpty()) {
                emit(
                    SearchUi(
                        query = raw,
                        games = if (games.hasKey) emptyList() else SampleCatalog.summaries(),
                        sample = !games.hasKey,
                        showHint = true
                    )
                )
                return@flow
            }
            if (games.hasKey && trimmed.length < 2) {
                emit(SearchUi(query = raw, showHint = true))
                return@flow
            }
            if (games.hasKey) delay(300)
            emit(SearchUi(query = raw, loading = true, sample = !games.hasKey))
            if (!games.hasKey) {
                emit(SearchUi(query = raw, games = SampleCatalog.search(trimmed), sample = true))
                return@flow
            }
            when (val result = games.search(trimmed)) {
                is Outcome.Ok -> emit(SearchUi(query = raw, games = result.value))
                is Outcome.Err -> emit(SearchUi(query = raw, error = result.error))
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SearchUi(sample = !games.hasKey))

    fun onQueryChange(value: String) {
        query.value = value
    }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = SearchViewModel(container.games) as T
        }
    }
}
