package pl.sebastiankuzyk.playshelf.ui.collection

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import pl.sebastiankuzyk.playshelf.AppContainer
import pl.sebastiankuzyk.playshelf.data.repository.LibraryRepository
import pl.sebastiankuzyk.playshelf.domain.GameStatus
import pl.sebastiankuzyk.playshelf.domain.LibraryEntry

data class CollectionUi(
    val filter: GameStatus? = null,
    val entries: List<LibraryEntry> = emptyList()
)

class CollectionViewModel(userId: Long, library: LibraryRepository) : ViewModel() {
    private val filter = MutableStateFlow<GameStatus?>(null)

    val ui: StateFlow<CollectionUi> = combine(filter, library.observeAll(userId)) { selected, entries ->
        CollectionUi(filter = selected, entries = entries)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CollectionUi())

    fun select(status: GameStatus?) {
        filter.value = status
    }

    companion object {
        fun factory(container: AppContainer, userId: Long): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return CollectionViewModel(userId, container.library) as T
                }
            }
    }
}
