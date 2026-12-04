package pl.sebastiankuzyk.playshelf.domain

data class CommunityOpinion(
    val authorId: Long,
    val authorName: String,
    val gameId: Long,
    val title: String,
    val coverUrl: String?,
    val userRating: Int?,
    val review: String?,
    val updatedAt: Long,
    val likeCount: Int,
    val liked: Boolean,
    val commentCount: Int,
    val spoiler: Boolean = false
)

data class FriendMoment(
    val authorName: String,
    val gameId: Long,
    val title: String,
    val coverUrl: String?,
    val finished: Boolean,
    val at: Long
)

data class OpinionComment(
    val id: Long,
    val authorId: Long,
    val gameId: Long,
    val userId: Long,
    val userName: String,
    val parentId: Long?,
    val body: String,
    val createdAt: Long
)

data class CommunityTier(
    val id: Long,
    val name: String,
    val authorId: Long,
    val authorName: String,
    val createdAt: Long,
    val itemCount: Int
)
