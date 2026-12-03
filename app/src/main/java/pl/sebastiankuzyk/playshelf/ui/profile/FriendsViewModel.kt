package pl.sebastiankuzyk.playshelf.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import pl.sebastiankuzyk.playshelf.AppContainer
import pl.sebastiankuzyk.playshelf.data.repository.CustomListRepository
import pl.sebastiankuzyk.playshelf.data.repository.FriendRepository
import pl.sebastiankuzyk.playshelf.data.repository.LibraryRepository
import pl.sebastiankuzyk.playshelf.data.repository.Person
import pl.sebastiankuzyk.playshelf.data.repository.TierRepository
import pl.sebastiankuzyk.playshelf.domain.GameStatus
import pl.sebastiankuzyk.playshelf.domain.LibraryEntry
import pl.sebastiankuzyk.playshelf.domain.PulpitStats
import pl.sebastiankuzyk.playshelf.domain.pulpitStats

data class FriendsUi(
    val query: String = "",
    val results: List<Person> = emptyList(),
    val following: List<Person> = emptyList(),
    val followers: List<Person> = emptyList()
)

class FriendsViewModel(
    private val me: Long,
    private val friends: FriendRepository
) : ViewModel() {
    private val query = MutableStateFlow("")

    val ui: StateFlow<FriendsUi> = combine(friends.observePeople(me), query) { people, text ->
        val needle = text.trim()
        FriendsUi(
            query = text,
            results = if (needle.isEmpty()) {
                emptyList()
            } else {
                people.filter { person ->
                    person.name.contains(needle, ignoreCase = true) ||
                        person.email.contains(needle, ignoreCase = true)
                }
            },
            following = people.filter { it.following },
            followers = people.filter { it.followsYou }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), FriendsUi())

    fun setQuery(value: String) {
        query.value = value
    }

    fun toggle(person: Person) {
        viewModelScope.launch {
            friends.setFollowing(me, person.id, on = !person.following)
        }
    }

    companion object {
        fun factory(container: AppContainer, me: Long): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return FriendsViewModel(me, container.friends) as T
                }
            }
    }
}

data class FriendListRow(
    val id: Long,
    val name: String,
    val count: Int,
    val tier: Boolean
) {
    val key: String get() = if (tier) "t:$id" else "c:$id"
}

data class FriendUi(
    val loading: Boolean = true,
    val missing: Boolean = false,
    val name: String = "",
    val email: String = "",
    val following: Boolean = false,
    val followsYou: Boolean = false,
    val stats: PulpitStats = PulpitStats(0, 0, 0),
    val playing: List<LibraryEntry> = emptyList(),
    val wishlist: List<LibraryEntry> = emptyList(),
    val finished: List<LibraryEntry> = emptyList(),
    val opinions: List<LibraryEntry> = emptyList(),
    val lists: List<FriendListRow> = emptyList(),
    val openKey: String? = null,
    val openItems: List<String> = emptyList()
)

private sealed interface Account {
    data class Ready(val name: String, val email: String) : Account
    data object Missing : Account
}

@OptIn(ExperimentalCoroutinesApi::class)
class FriendProfileViewModel(
    private val me: Long,
    private val friendId: Long,
    private val friends: FriendRepository,
    library: LibraryRepository,
    customLists: CustomListRepository,
    tiers: TierRepository
) : ViewModel() {
    private val account = MutableStateFlow<Account?>(null)
    private val opened = MutableStateFlow<String?>(null)
    private val openItems = itemTitles(opened, customLists, tiers)
    private val lists = combine(customLists.observeLists(friendId), tiers.observeLists(friendId)) { custom, ranked ->
        custom.map { FriendListRow(it.id, it.name, it.itemCount, tier = false) } +
            ranked.map { FriendListRow(it.id, it.name, it.itemCount, tier = true) }
    }

    val ui: StateFlow<FriendUi> = combine(
        account,
        friends.observePeople(me),
        library.observeAll(friendId),
        lists,
        combine(opened, openItems) { key, items -> key to items }
    ) { who, people, entries, shelf, openedItems ->
        val link = people.firstOrNull { it.id == friendId }
        val ready = who as? Account.Ready
        FriendUi(
            loading = who == null,
            missing = who == Account.Missing,
            name = ready?.name.orEmpty(),
            email = ready?.email.orEmpty(),
            following = link?.following == true,
            followsYou = link?.followsYou == true,
            stats = pulpitStats(entries, System.currentTimeMillis()),
            playing = entries.filter { it.status == GameStatus.PLAYING },
            wishlist = entries.filter { it.status == GameStatus.WISHLIST },
            finished = entries.filter { it.status == GameStatus.COMPLETED },
            opinions = entries.filter { it.userRating != null || !it.review.isNullOrBlank() },
            lists = shelf,
            openKey = openedItems.first,
            openItems = openedItems.second
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), FriendUi())

    init {
        viewModelScope.launch {
            val found = friends.person(friendId)
            account.value = if (found == null) Account.Missing else Account.Ready(found.displayName, found.email)
        }
    }

    fun toggleFollow() {
        val on = !ui.value.following
        viewModelScope.launch { friends.setFollowing(me, friendId, on) }
    }

    fun toggleList(row: FriendListRow) {
        opened.value = if (opened.value == row.key) null else row.key
    }

    companion object {
        fun factory(container: AppContainer, me: Long, friendId: Long): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return FriendProfileViewModel(
                        me = me,
                        friendId = friendId,
                        friends = container.friends,
                        library = container.library,
                        customLists = container.customLists,
                        tiers = container.tiers
                    ) as T
                }
            }
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
private fun itemTitles(
    opened: Flow<String?>,
    customLists: CustomListRepository,
    tiers: TierRepository
): Flow<List<String>> = opened.flatMapLatest { key ->
    val id = key?.substringAfter(':')?.toLongOrNull()
    when {
        key == null || id == null -> flowOf(emptyList())
        key.startsWith("t:") -> tiers.observeItems(id).map { rows -> rows.map { "${it.tier}  ${it.title}" } }
        else -> customLists.observeItems(id).map { rows -> rows.map { it.title } }
    }
}
