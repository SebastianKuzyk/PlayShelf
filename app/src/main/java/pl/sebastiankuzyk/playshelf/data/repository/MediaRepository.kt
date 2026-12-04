package pl.sebastiankuzyk.playshelf.data.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import pl.sebastiankuzyk.playshelf.data.local.MediaDao
import pl.sebastiankuzyk.playshelf.data.local.ReviewCommentEntity
import pl.sebastiankuzyk.playshelf.data.local.ReviewLikeEntity
import pl.sebastiankuzyk.playshelf.domain.ActivityStamp
import pl.sebastiankuzyk.playshelf.domain.CommunityOpinion
import pl.sebastiankuzyk.playshelf.domain.FriendMoment
import pl.sebastiankuzyk.playshelf.domain.OpinionComment
import pl.sebastiankuzyk.playshelf.domain.friendMoments

class MediaRepository(private val dao: MediaDao) {
    fun observeOpinions(viewerId: Long): Flow<List<CommunityOpinion>> =
        dao.observeOpinions(viewerId).map { rows ->
            rows.map { row ->
                CommunityOpinion(
                    authorId = row.authorId,
                    authorName = row.authorName,
                    gameId = row.gameId,
                    title = row.title,
                    coverUrl = row.coverUrl,
                    userRating = row.userRating,
                    review = row.review?.trim()?.ifBlank { null },
                    updatedAt = row.updatedAt,
                    likeCount = row.likeCount,
                    liked = row.liked > 0,
                    commentCount = row.commentCount,
                    spoiler = row.reviewSpoiler != 0
                )
            }
        }

    fun observeActivity(viewerId: Long): Flow<List<FriendMoment>> =
        dao.observeActivity(viewerId).map { rows ->
            friendMoments(
                rows.map { row ->
                    ActivityStamp(
                        authorName = row.authorName,
                        gameId = row.gameId,
                        title = row.title,
                        coverUrl = row.coverUrl,
                        startedAt = row.startedAt,
                        completedAt = row.completedAt
                    )
                }
            )
        }

    fun observeComments(authorId: Long, gameId: Long): Flow<List<OpinionComment>> =
        dao.observeComments(authorId, gameId).map { rows ->
            rows.map { row ->
                OpinionComment(
                    id = row.id,
                    authorId = row.authorId,
                    gameId = row.gameId,
                    userId = row.userId,
                    userName = row.userName,
                    parentId = row.parentId,
                    body = row.body,
                    createdAt = row.createdAt
                )
            }
        }

    suspend fun setLiked(viewerId: Long, authorId: Long, gameId: Long, liked: Boolean) {
        if (liked) {
            dao.upsertLike(
                ReviewLikeEntity(
                    likerId = viewerId,
                    authorId = authorId,
                    gameId = gameId,
                    createdAt = System.currentTimeMillis()
                )
            )
        } else {
            dao.deleteLike(viewerId, authorId, gameId)
        }
    }

    suspend fun addComment(
        viewerId: Long,
        authorId: Long,
        gameId: Long,
        parentId: Long?,
        body: String
    ): Boolean {
        val text = body.trim()
        if (text.isEmpty() || text.length > 500) return false
        if (parentId != null) {
            val parent = dao.getComment(parentId) ?: return false
            if (parent.authorId != authorId || parent.gameId != gameId || parent.parentId != null) return false
        }
        dao.insertComment(
            ReviewCommentEntity(
                authorId = authorId,
                gameId = gameId,
                userId = viewerId,
                parentId = parentId,
                body = text,
                createdAt = System.currentTimeMillis()
            )
        )
        return true
    }
}
