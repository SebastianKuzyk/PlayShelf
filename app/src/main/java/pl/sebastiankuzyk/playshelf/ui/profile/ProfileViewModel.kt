package pl.sebastiankuzyk.playshelf.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import pl.sebastiankuzyk.playshelf.AppContainer
import pl.sebastiankuzyk.playshelf.data.auth.AuthRepository
import pl.sebastiankuzyk.playshelf.data.repository.LibraryRepository
import pl.sebastiankuzyk.playshelf.data.repository.TierRepository
import pl.sebastiankuzyk.playshelf.domain.LibraryEntry

data class ProfileUi(
    val displayName: String = "",
    val email: String = "",
    val entries: List<LibraryEntry> = emptyList(),
    val tierLists: Int = 0
)

class ProfileViewModel(
    userId: Long,
    displayName: String,
    email: String,
    library: LibraryRepository,
    tiers: TierRepository,
    private val auth: AuthRepository
) : ViewModel() {
    val ui: StateFlow<ProfileUi> = combine(library.observeAll(userId), tiers.observeLists(userId)) { entries, lists ->
        ProfileUi(displayName = displayName, email = email, entries = entries, tierLists = lists.size)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        ProfileUi(displayName = displayName, email = email)
    )

    fun logout() {
        auth.logout()
    }

    companion object {
        fun factory(container: AppContainer, userId: Long): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    val account = container.auth.account.value
                    return ProfileViewModel(
                        userId = userId,
                        displayName = account?.displayName.orEmpty(),
                        email = account?.email.orEmpty(),
                        library = container.library,
                        tiers = container.tiers,
                        auth = container.auth
                    ) as T
                }
            }
    }
}
