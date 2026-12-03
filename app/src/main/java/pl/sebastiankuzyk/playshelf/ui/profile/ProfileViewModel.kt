package pl.sebastiankuzyk.playshelf.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import pl.sebastiankuzyk.playshelf.AppContainer
import pl.sebastiankuzyk.playshelf.data.repository.GameRepository
import pl.sebastiankuzyk.playshelf.data.repository.LibraryRepository
import pl.sebastiankuzyk.playshelf.data.repository.TierRepository
import pl.sebastiankuzyk.playshelf.domain.LibraryEntry

data class ProfileUi(
    val entries: List<LibraryEntry> = emptyList(),
    val tierLists: Int = 0,
    val hasRawgKey: Boolean = false
)

class ProfileViewModel(
    library: LibraryRepository,
    tiers: TierRepository,
    games: GameRepository
) : ViewModel() {
    val ui: StateFlow<ProfileUi> = combine(library.observeAll(), tiers.observeLists()) { entries, lists ->
        ProfileUi(entries = entries, tierLists = lists.size, hasRawgKey = games.hasKey)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ProfileUi(hasRawgKey = games.hasKey))

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return ProfileViewModel(container.library, container.tiers, container.games) as T
            }
        }
    }
}
