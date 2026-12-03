package pl.sebastiankuzyk.playshelf.ui.lists

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import pl.sebastiankuzyk.playshelf.AppContainer
import pl.sebastiankuzyk.playshelf.data.repository.CustomListRepository
import pl.sebastiankuzyk.playshelf.data.repository.LibraryRepository
import pl.sebastiankuzyk.playshelf.data.repository.TierRepository
import pl.sebastiankuzyk.playshelf.domain.CustomListItem
import pl.sebastiankuzyk.playshelf.domain.CustomListSummary
import pl.sebastiankuzyk.playshelf.domain.GameStatus
import pl.sebastiankuzyk.playshelf.domain.LibraryEntry
import pl.sebastiankuzyk.playshelf.domain.TierListSummary

data class ListsHomeUi(
    val playing: Int = 0,
    val done: Int = 0,
    val want: Int = 0,
    val custom: List<CustomListSummary> = emptyList(),
    val tiers: List<TierListSummary> = emptyList()
)

class ListsHomeViewModel(
    private val userId: Long,
    library: LibraryRepository,
    private val customLists: CustomListRepository,
    private val tiers: TierRepository
) : ViewModel() {
    val ui: StateFlow<ListsHomeUi> = combine(
        library.observeAll(userId),
        customLists.observeLists(userId),
        tiers.observeLists(userId)
    ) { entries, custom, tierLists ->
        ListsHomeUi(
            playing = entries.count { it.status == GameStatus.PLAYING },
            done = entries.count { it.status == GameStatus.COMPLETED },
            want = entries.count { it.status == GameStatus.WISHLIST },
            custom = custom,
            tiers = tierLists
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ListsHomeUi())

    fun createCustom(name: String, onCreated: (Long) -> Unit) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            onCreated(customLists.create(userId, trimmed))
        }
    }

    fun createTier(name: String, onCreated: (Long) -> Unit) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            onCreated(tiers.create(userId, trimmed))
        }
    }

    companion object {
        fun factory(container: AppContainer, userId: Long): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return ListsHomeViewModel(
                        userId,
                        container.library,
                        container.customLists,
                        container.tiers
                    ) as T
                }
            }
    }
}

data class DefaultListUi(
    val entries: List<LibraryEntry> = emptyList()
)

class DefaultListViewModel(
    status: GameStatus,
    userId: Long,
    library: LibraryRepository
) : ViewModel() {
    val ui: StateFlow<DefaultListUi> = library.observeAll(userId)
        .map { entries -> DefaultListUi(entries.filter { it.status == status }) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DefaultListUi())

    companion object {
        fun factory(container: AppContainer, userId: Long, status: GameStatus): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return DefaultListViewModel(status, userId, container.library) as T
                }
            }
    }
}

data class CustomListUi(
    val list: CustomListSummary? = null,
    val items: List<CustomListItem> = emptyList(),
    val collection: List<LibraryEntry> = emptyList(),
    val missing: Boolean = false
)

class CustomListViewModel(
    private val userId: Long,
    private val listId: Long,
    private val lists: CustomListRepository,
    library: LibraryRepository
) : ViewModel() {
    val ui: StateFlow<CustomListUi> = combine(
        lists.observeList(listId, userId),
        lists.observeItems(listId),
        library.observeAll(userId)
    ) { list, items, collection ->
        CustomListUi(list = list, items = items, collection = collection, missing = list == null)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CustomListUi())

    fun toggle(entry: LibraryEntry) {
        viewModelScope.launch {
            val present = ui.value.items.any { it.gameId == entry.gameId }
            if (present) {
                lists.removeItem(userId, listId, entry.gameId)
            } else {
                lists.add(userId, listId, entry.toSummary())
            }
        }
    }

    fun delete(onDeleted: () -> Unit) {
        viewModelScope.launch {
            lists.delete(userId, listId)
            onDeleted()
        }
    }

    companion object {
        fun factory(container: AppContainer, userId: Long, listId: Long): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return CustomListViewModel(userId, listId, container.customLists, container.library) as T
                }
            }
    }
}
