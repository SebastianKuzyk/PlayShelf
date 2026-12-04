package pl.sebastiankuzyk.playshelf.ui.profile

import android.content.ContentResolver
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import pl.sebastiankuzyk.playshelf.AppContainer
import pl.sebastiankuzyk.playshelf.data.auth.AuthRepository
import pl.sebastiankuzyk.playshelf.data.repository.CustomListRepository
import pl.sebastiankuzyk.playshelf.data.repository.LibraryRepository
import pl.sebastiankuzyk.playshelf.data.repository.ShelfBackupRepository
import pl.sebastiankuzyk.playshelf.data.repository.SteamImportRepository
import pl.sebastiankuzyk.playshelf.data.repository.SteamImportResult
import pl.sebastiankuzyk.playshelf.data.repository.TierRepository
import pl.sebastiankuzyk.playshelf.domain.LibraryEntry

sealed interface ProfileNote {
    data object None : ProfileNote
    data object Exported : ProfileNote
    data class Imported(val games: Int, val follows: Int) : ProfileNote
    data object ImportBroken : ProfileNote
    data class SteamAdded(val added: Int, val skipped: Int) : ProfileNote
    data object SteamEmpty : ProfileNote
    data object SteamBlocked : ProfileNote
    data object SteamBadName : ProfileNote
}

data class ProfileUi(
    val displayName: String = "",
    val email: String = "",
    val entries: List<LibraryEntry> = emptyList(),
    val listCount: Int = 0,
    val note: ProfileNote = ProfileNote.None,
    val busy: Boolean = false
)

class ProfileViewModel(
    private val userId: Long,
    displayName: String,
    email: String,
    library: LibraryRepository,
    tiers: TierRepository,
    customLists: CustomListRepository,
    private val auth: AuthRepository,
    private val backup: ShelfBackupRepository,
    private val steam: SteamImportRepository
) : ViewModel() {
    private val note = MutableStateFlow<ProfileNote>(ProfileNote.None)
    private val busy = MutableStateFlow(false)

    val ui: StateFlow<ProfileUi> = combine(
        library.observeAll(userId),
        tiers.observeLists(userId),
        customLists.observeLists(userId),
        note,
        busy
    ) { entries, tierLists, custom, message, working ->
        ProfileUi(
            displayName = displayName,
            email = email,
            entries = entries,
            listCount = tierLists.size + custom.size,
            note = message,
            busy = working
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        ProfileUi(displayName = displayName, email = email)
    )

    fun logout() {
        auth.logout()
    }

    fun writeExport(resolver: ContentResolver, uri: Uri) {
        viewModelScope.launch {
            busy.value = true
            val json = backup.export(userId)
            val wrote = runCatching {
                resolver.openOutputStream(uri)?.use { it.write(json.toByteArray()) }
            }.isSuccess
            note.value = if (wrote) ProfileNote.Exported else ProfileNote.ImportBroken
            busy.value = false
        }
    }

    fun readImport(resolver: ContentResolver, uri: Uri) {
        viewModelScope.launch {
            busy.value = true
            val raw = runCatching {
                resolver.openInputStream(uri)?.use { it.readBytes().toString(Charsets.UTF_8) }
            }.getOrNull()
            val counts = if (raw == null) null else backup.import(userId, raw)
            note.value = if (counts == null) ProfileNote.ImportBroken else ProfileNote.Imported(counts.games, counts.follows)
            busy.value = false
        }
    }

    fun importSteam(name: String) {
        viewModelScope.launch {
            busy.value = true
            note.value = when (val result = steam.import(userId, name)) {
                is SteamImportResult.Added -> ProfileNote.SteamAdded(result.added, result.skipped)
                SteamImportResult.Empty -> ProfileNote.SteamEmpty
                SteamImportResult.Blocked -> ProfileNote.SteamBlocked
                SteamImportResult.BadName -> ProfileNote.SteamBadName
            }
            busy.value = false
        }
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
                        customLists = container.customLists,
                        auth = container.auth,
                        backup = container.backup,
                        steam = container.steamImport
                    ) as T
                }
            }
    }
}
