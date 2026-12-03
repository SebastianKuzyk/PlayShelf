package pl.sebastiankuzyk.playshelf.ui.tiers

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import pl.sebastiankuzyk.playshelf.AppContainer
import pl.sebastiankuzyk.playshelf.data.repository.LibraryRepository
import pl.sebastiankuzyk.playshelf.data.repository.TierRepository
import pl.sebastiankuzyk.playshelf.domain.LibraryEntry
import pl.sebastiankuzyk.playshelf.domain.TierListSummary

class TierListsViewModel(
    private val userId: Long,
    private val tiers: TierRepository
) : ViewModel() {
    val lists: StateFlow<List<TierListSummary>> = tiers.observeLists(userId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun create(name: String, onCreated: (Long) -> Unit) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            val id = tiers.create(userId, trimmed)
            onCreated(id)
        }
    }

    companion object {
        fun factory(container: AppContainer, userId: Long): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return TierListsViewModel(userId, container.tiers) as T
                }
            }
    }
}

data class TierEditorUi(
    val list: TierListSummary? = null,
    val items: List<pl.sebastiankuzyk.playshelf.domain.TierPlacement> = emptyList(),
    val collection: List<LibraryEntry> = emptyList(),
    val missing: Boolean = false
)

class TierEditorViewModel(
    private val userId: Long,
    private val listId: Long,
    private val tiers: TierRepository,
    library: LibraryRepository
) : ViewModel() {
    val ui: StateFlow<TierEditorUi> = kotlinx.coroutines.flow.combine(
        tiers.observeList(listId, userId),
        tiers.observeItems(listId),
        library.observeAll(userId)
    ) { list, items, collection ->
        TierEditorUi(list = list, items = items, collection = collection, missing = list == null)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TierEditorUi())

    fun assign(entry: LibraryEntry, tier: String) {
        viewModelScope.launch { tiers.assign(userId, listId, entry, tier) }
    }

    fun removeItem(gameId: Long) {
        viewModelScope.launch { tiers.removeItem(listId, gameId) }
    }

    fun delete(onDeleted: () -> Unit) {
        viewModelScope.launch {
            tiers.delete(userId, listId)
            onDeleted()
        }
    }

    companion object {
        fun factory(container: AppContainer, userId: Long, listId: Long): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return TierEditorViewModel(userId, listId, container.tiers, container.library) as T
                }
            }
    }
}
