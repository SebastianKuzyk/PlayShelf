package pl.sebastiankuzyk.playshelf.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "users",
    indices = [Index(value = ["email"], unique = true)]
)
data class UserEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val email: String,
    val displayName: String,
    val passwordHash: String,
    val passwordSalt: String,
    val createdAt: Long
)

@Entity(
    tableName = "follows",
    primaryKeys = ["followerId", "followedId"],
    indices = [Index("followedId")]
)
data class FollowEntity(
    val followerId: Long,
    val followedId: Long,
    val createdAt: Long
)

data class UserBrief(
    val id: Long,
    val displayName: String,
    val email: String
)

@Entity(
    tableName = "library_entries",
    primaryKeys = ["userId", "gameId"],
    indices = [Index("userId")]
)
data class LibraryEntryEntity(
    val userId: Long,
    val gameId: Long,
    val title: String,
    val coverUrl: String?,
    val status: String,
    val userRating: Int?,
    val review: String?,
    val addedAt: Long,
    val updatedAt: Long,
    val released: String? = null,
    val metacritic: Int? = null,
    val genres: String? = null,
    val platforms: String? = null,
    val startedAt: Long? = null,
    val completedAt: Long? = null,
    val upNext: Int = 0,
    val favoriteRank: Int? = null,
    val reviewSpoiler: Int = 0
)

@Entity(
    tableName = "review_likes",
    primaryKeys = ["likerId", "authorId", "gameId"],
    indices = [Index(value = ["authorId", "gameId"])]
)
data class ReviewLikeEntity(
    val likerId: Long,
    val authorId: Long,
    val gameId: Long,
    val createdAt: Long
)

@Entity(
    tableName = "review_comments",
    indices = [Index(value = ["authorId", "gameId"])]
)
data class ReviewCommentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val authorId: Long,
    val gameId: Long,
    val userId: Long,
    val parentId: Long? = null,
    val body: String,
    val createdAt: Long
)

@Entity(
    tableName = "tier_lists",
    indices = [Index("userId")]
)
data class TierListEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long,
    val name: String,
    val createdAt: Long
)

@Entity(
    tableName = "tier_items",
    primaryKeys = ["tierListId", "gameId"],
    foreignKeys = [
        ForeignKey(
            entity = TierListEntity::class,
            parentColumns = ["id"],
            childColumns = ["tierListId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("tierListId")]
)
data class TierItemEntity(
    val tierListId: Long,
    val gameId: Long,
    val title: String,
    val coverUrl: String?,
    val tier: String
)

@Entity(
    tableName = "price_snapshots",
    indices = [Index("gameId")]
)
data class PriceSnapshotEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val gameId: Long,
    val storeName: String,
    val priceUsd: Double,
    val fetchedAt: Long
)

data class TierListWithCount(
    val id: Long,
    val name: String,
    val createdAt: Long,
    val itemCount: Int
)

@Entity(
    tableName = "custom_lists",
    indices = [Index("userId")]
)
data class CustomListEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long,
    val name: String,
    val createdAt: Long
)

@Entity(
    tableName = "custom_list_items",
    primaryKeys = ["listId", "gameId"],
    foreignKeys = [
        ForeignKey(
            entity = CustomListEntity::class,
            parentColumns = ["id"],
            childColumns = ["listId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("listId")]
)
data class CustomListItemEntity(
    val listId: Long,
    val gameId: Long,
    val title: String,
    val coverUrl: String?,
    val addedAt: Long
)

data class CustomListWithCount(
    val id: Long,
    val name: String,
    val createdAt: Long,
    val itemCount: Int
)

data class OpinionRow(
    val authorId: Long,
    val authorName: String,
    val gameId: Long,
    val title: String,
    val coverUrl: String?,
    val userRating: Int?,
    val review: String?,
    val updatedAt: Long,
    val likeCount: Int,
    val liked: Int,
    val commentCount: Int,
    val reviewSpoiler: Int
)

data class ActivityRow(
    val authorName: String,
    val gameId: Long,
    val title: String,
    val coverUrl: String?,
    val startedAt: Long?,
    val completedAt: Long?
)

@Entity(
    tableName = "time_to_beat"
)
data class TimeToBeatEntity(
    @PrimaryKey val gameId: Long,
    val mainHours: Double?,
    val extraHours: Double?,
    val completeHours: Double?,
    val fetchedAt: Long
)

@Entity(
    tableName = "price_alerts",
    primaryKeys = ["userId", "gameId"]
)
data class PriceAlertEntity(
    val userId: Long,
    val gameId: Long,
    val maxPln: Double
)

data class CommentRow(
    val id: Long,
    val authorId: Long,
    val gameId: Long,
    val userId: Long,
    val parentId: Long?,
    val body: String,
    val createdAt: Long,
    val userName: String
)

data class ListedGameRow(
    val gameId: Long,
    val title: String,
    val coverUrl: String?
)

data class CommunityTierRow(
    val id: Long,
    val name: String,
    val createdAt: Long,
    val userId: Long,
    val authorName: String,
    val itemCount: Int
)
