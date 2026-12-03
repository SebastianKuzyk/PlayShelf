package pl.sebastiankuzyk.playshelf.ui.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pl.sebastiankuzyk.playshelf.AppContainer
import pl.sebastiankuzyk.playshelf.data.repository.CustomListRepository
import pl.sebastiankuzyk.playshelf.data.repository.DealRepository
import pl.sebastiankuzyk.playshelf.data.repository.GameRepository
import pl.sebastiankuzyk.playshelf.data.repository.LibraryRepository
import pl.sebastiankuzyk.playshelf.domain.CustomListSummary
import pl.sebastiankuzyk.playshelf.data.toLoadError
import pl.sebastiankuzyk.playshelf.domain.DetailNote
import pl.sebastiankuzyk.playshelf.domain.GameDetails
import pl.sebastiankuzyk.playshelf.domain.GameStatus
import pl.sebastiankuzyk.playshelf.domain.LibraryEntry
import pl.sebastiankuzyk.playshelf.domain.LoadError
import pl.sebastiankuzyk.playshelf.domain.Outcome
import pl.sebastiankuzyk.playshelf.domain.PriceQuote
import pl.sebastiankuzyk.playshelf.domain.PriceSnapshot

sealed interface PriceState {
    data object Loading : PriceState
    data class Ready(val quote: PriceQuote?) : PriceState
    data class Failed(val error: LoadError) : PriceState
}

data class DetailUi(
    val loadingGame: Boolean = true,
    val game: GameDetails? = null,
    val note: DetailNote = DetailNote.None,
    val gameError: LoadError? = null,
    val entry: LibraryEntry? = null,
    val priceState: PriceState = PriceState.Loading,
    val history: List<PriceSnapshot> = emptyList(),
    val reviewSaved: Boolean = false,
    val customLists: List<CustomListSummary> = emptyList(),
    val listMembership: Set<Long> = emptySet()
)

class GameDetailViewModel(
    private val userId: Long,
    private val gameId: Long,
    private val games: GameRepository,
    private val library: LibraryRepository,
    private val deals: DealRepository,
    private val customLists: CustomListRepository
) : ViewModel() {
    private val _ui = MutableStateFlow(DetailUi())
    val ui: StateFlow<DetailUi> = _ui.asStateFlow()

    init {
        viewModelScope.launch {
            library.observe(userId, gameId).collect { entry ->
                _ui.update { it.copy(entry = entry) }
            }
        }
        viewModelScope.launch {
            deals.observeHistory(gameId).collect { history ->
                _ui.update { it.copy(history = history) }
            }
        }
        viewModelScope.launch {
            combine(
                customLists.observeLists(userId),
                customLists.observeMembership(userId, gameId)
            ) { lists, member -> lists to member }
                .collect { (lists, member) ->
                    _ui.update { it.copy(customLists = lists, listMembership = member) }
                }
        }
        load()
    }

    fun toggleList(listId: Long) {
        val game = _ui.value.game ?: return
        val onList = listId in _ui.value.listMembership
        viewModelScope.launch {
            if (onList) customLists.removeItem(userId, listId, gameId)
            else customLists.add(userId, listId, game.summary)
        }
    }

    fun load() {
        viewModelScope.launch {
            _ui.update { it.copy(loadingGame = true, gameError = null) }
            val saved = library.get(userId, gameId)
            when (val result = games.details(gameId)) {
                is Outcome.Ok -> {
                    library.refreshMetadata(userId, result.value.summary)
                    _ui.update {
                        it.copy(loadingGame = false, game = result.value, note = DetailNote.None, gameError = null)
                    }
                    loadPrices(result.value.summary.title)
                }
                is Outcome.Err -> {
                    val partial = saved?.asPartialDetails()
                    if (partial != null) {
                        val note = if (result.error == LoadError.RawgMissing) DetailNote.NeedKey else DetailNote.FetchFailed
                        _ui.update {
                            it.copy(loadingGame = false, game = partial, note = note, gameError = null)
                        }
                        loadPrices(partial.summary.title)
                    } else {
                        _ui.update {
                            it.copy(loadingGame = false, game = null, gameError = result.error, priceState = PriceState.Failed(result.error))
                        }
                    }
                }
            }
        }
    }

    fun setStatus(status: GameStatus) {
        val game = _ui.value.game ?: return
        viewModelScope.launch {
            library.setStatus(userId, game.summary, status)
            _ui.update { it.copy(reviewSaved = false) }
        }
    }

    fun remove() {
        viewModelScope.launch { library.remove(userId, gameId) }
    }

    fun saveReview(rating: Int, text: String) {
        val game = _ui.value.game ?: return
        viewModelScope.launch {
            library.saveReview(userId, game.summary, rating.takeIf { it in 1..10 }, text)
            _ui.update { it.copy(reviewSaved = true) }
        }
    }

    private fun loadPrices(title: String) {
        viewModelScope.launch {
            _ui.update { it.copy(priceState = PriceState.Loading) }
            try {
                val quote = deals.quoteFor(title, gameId)
                _ui.update { it.copy(priceState = PriceState.Ready(quote)) }
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (error: Throwable) {
                _ui.update { it.copy(priceState = PriceState.Failed(error.toLoadError())) }
            }
        }
    }

    companion object {
        fun factory(container: AppContainer, userId: Long, gameId: Long): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return GameDetailViewModel(
                        userId,
                        gameId,
                        container.games,
                        container.library,
                        container.deals,
                        container.customLists
                    ) as T
                }
            }
    }
}
