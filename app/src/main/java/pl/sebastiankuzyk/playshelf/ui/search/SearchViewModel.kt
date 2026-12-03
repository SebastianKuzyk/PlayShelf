package pl.sebastiankuzyk.playshelf.ui.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import pl.sebastiankuzyk.playshelf.AppContainer
import pl.sebastiankuzyk.playshelf.data.repository.GameRepository
import pl.sebastiankuzyk.playshelf.domain.GameSummary
import pl.sebastiankuzyk.playshelf.domain.LoadError
import pl.sebastiankuzyk.playshelf.domain.Outcome

data class SearchUi(
    val query: String = "",
    val loading: Boolean = false,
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
            if (trimmed.length < 2) {
                emit(SearchUi(query = raw, showHint = true))
                return@flow
            }
            delay(300)
            emit(SearchUi(query = raw, loading = true))
            when (val result = games.search(trimmed)) {
                is Outcome.Ok -> emit(SearchUi(query = raw, games = result.value))
                is Outcome.Err -> emit(SearchUi(query = raw, error = result.error))
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SearchUi())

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
