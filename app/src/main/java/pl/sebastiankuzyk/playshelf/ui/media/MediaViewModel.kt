package pl.sebastiankuzyk.playshelf.ui.media

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import pl.sebastiankuzyk.playshelf.AppContainer
import pl.sebastiankuzyk.playshelf.data.repository.MediaRepository
import pl.sebastiankuzyk.playshelf.data.repository.TierRepository
import pl.sebastiankuzyk.playshelf.domain.CommunityOpinion
import pl.sebastiankuzyk.playshelf.domain.CommunityTier
import pl.sebastiankuzyk.playshelf.domain.FriendMoment
import pl.sebastiankuzyk.playshelf.domain.OpinionComment

data class OpinionKey(val authorId: Long, val gameId: Long)

data class MediaUi(
    val moments: List<FriendMoment> = emptyList(),
    val opinions: List<CommunityOpinion> = emptyList(),
    val tiers: List<CommunityTier> = emptyList(),
    val thread: OpinionKey? = null,
    val comments: List<OpinionComment> = emptyList()
)

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class MediaViewModel(
    private val userId: Long,
    private val media: MediaRepository,
    private val tiers: TierRepository
) : ViewModel() {
    private val thread = MutableStateFlow<OpinionKey?>(null)

    val ui: StateFlow<MediaUi> = combine(
        media.observeActivity(userId),
        media.observeOpinions(userId),
        tiers.observeCommunity(),
        thread,
        thread.flatMapLatest { key ->
            if (key == null) flowOf(emptyList())
            else media.observeComments(key.authorId, key.gameId)
        }
    ) { moments, opinions, lists, open, comments ->
        MediaUi(moments = moments, opinions = opinions, tiers = lists, thread = open, comments = comments)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), MediaUi())

    fun toggleThread(authorId: Long, gameId: Long) {
        val next = OpinionKey(authorId, gameId)
        thread.value = if (thread.value == next) null else next
    }

    fun toggleLike(opinion: CommunityOpinion) {
        viewModelScope.launch {
            media.setLiked(userId, opinion.authorId, opinion.gameId, liked = !opinion.liked)
        }
    }

    fun comment(authorId: Long, gameId: Long, parentId: Long?, body: String) {
        viewModelScope.launch {
            media.addComment(userId, authorId, gameId, parentId, body)
        }
    }

    fun createTier(name: String, onCreated: (Long) -> Unit) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            val id = tiers.create(userId, trimmed)
            onCreated(id)
        }
    }

    fun copyTier(sourceId: Long, onCreated: (Long) -> Unit) {
        viewModelScope.launch {
            val id = tiers.copy(userId, sourceId) ?: return@launch
            onCreated(id)
        }
    }

    companion object {
        fun factory(container: AppContainer, userId: Long): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return MediaViewModel(userId, container.media, container.tiers) as T
                }
            }
    }
}
