package pl.sebastiankuzyk.playshelf.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface UserDao {
    @Query("SELECT * FROM users WHERE id = :id")
    suspend fun get(id: Long): UserEntity?

    @Query("SELECT * FROM users WHERE email = :email LIMIT 1")
    suspend fun findByEmail(email: String): UserEntity?

    @Insert
    suspend fun insert(user: UserEntity): Long

    @Query(
        """
        SELECT id, displayName, email FROM users
        WHERE id != :me
        ORDER BY displayName COLLATE NOCASE
        """
    )
    fun observeOthers(me: Long): Flow<List<UserBrief>>
}

@Dao
interface FollowDao {
    @Query("SELECT followedId FROM follows WHERE followerId = :me")
    fun observeFollowingIds(me: Long): Flow<List<Long>>

    @Query("SELECT followerId FROM follows WHERE followedId = :me")
    fun observeFollowerIds(me: Long): Flow<List<Long>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(follow: FollowEntity)

    @Query("DELETE FROM follows WHERE followerId = :me AND followedId = :them")
    suspend fun delete(me: Long, them: Long)

    @Query("SELECT followedId FROM follows WHERE followerId = :me")
    suspend fun followingIds(me: Long): List<Long>
}

@Dao
interface LibraryDao {
    @Query("SELECT * FROM library_entries WHERE userId = :userId ORDER BY updatedAt DESC")
    fun observeAll(userId: Long): Flow<List<LibraryEntryEntity>>

    @Query("SELECT * FROM library_entries WHERE userId = :userId AND gameId = :id")
    fun observe(userId: Long, id: Long): Flow<LibraryEntryEntity?>

    @Query("SELECT * FROM library_entries WHERE userId = :userId AND gameId = :id")
    suspend fun get(userId: Long, id: Long): LibraryEntryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: LibraryEntryEntity)

    @Query("DELETE FROM library_entries WHERE userId = :userId AND gameId = :id")
    suspend fun delete(userId: Long, id: Long)

    @Query("SELECT * FROM library_entries WHERE userId = :userId")
    suspend fun all(userId: Long): List<LibraryEntryEntity>

    @Query("SELECT COUNT(*) FROM library_entries WHERE userId = :userId AND upNext != 0")
    suspend fun upNextCount(userId: Long): Int

    @Query(
        """
        SELECT favoriteRank FROM library_entries
        WHERE userId = :userId AND favoriteRank IS NOT NULL
        """
    )
    suspend fun favoriteRanks(userId: Long): List<Int>
}

@Dao
interface TierDao {
    @Query(
        """
        SELECT tier_lists.id, tier_lists.name, tier_lists.createdAt,
            (SELECT COUNT(*) FROM tier_items WHERE tierListId = tier_lists.id) AS itemCount
        FROM tier_lists
        WHERE tier_lists.userId = :userId
        ORDER BY createdAt DESC
        """
    )
    fun observeLists(userId: Long): Flow<List<TierListWithCount>>

    @Query(
        """
        SELECT tier_lists.id, tier_lists.name, tier_lists.createdAt,
            (SELECT COUNT(*) FROM tier_items WHERE tierListId = tier_lists.id) AS itemCount
        FROM tier_lists
        WHERE tier_lists.id = :id AND tier_lists.userId = :userId
        """
    )
    fun observeList(id: Long, userId: Long): Flow<TierListWithCount?>

    @Query("SELECT * FROM tier_lists WHERE id = :id")
    suspend fun getList(id: Long): TierListEntity?

    @Query("SELECT * FROM tier_items WHERE tierListId = :id")
    fun observeItems(id: Long): Flow<List<TierItemEntity>>

    @Query("SELECT * FROM tier_items WHERE tierListId = :id")
    suspend fun items(id: Long): List<TierItemEntity>

    @Query(
        """
        SELECT tier_items.gameId AS gameId, tier_items.title AS title, tier_items.coverUrl AS coverUrl
        FROM tier_items
        INNER JOIN tier_lists ON tier_lists.id = tier_items.tierListId
        WHERE tier_lists.userId = :userId
        """
    )
    fun observeOwned(userId: Long): Flow<List<ListedGameRow>>

    @Query(
        """
        SELECT tier_lists.id, tier_lists.name, tier_lists.createdAt, tier_lists.userId,
            users.displayName AS authorName,
            (SELECT COUNT(*) FROM tier_items WHERE tierListId = tier_lists.id) AS itemCount
        FROM tier_lists
        INNER JOIN users ON users.id = tier_lists.userId
        ORDER BY tier_lists.createdAt DESC
        """
    )
    fun observeCommunity(): Flow<List<CommunityTierRow>>

    @Insert
    suspend fun insertList(list: TierListEntity): Long

    @Query("DELETE FROM tier_lists WHERE id = :id AND userId = :userId")
    suspend fun deleteList(id: Long, userId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertItem(item: TierItemEntity)

    @Query("DELETE FROM tier_items WHERE tierListId = :listId AND gameId = :gameId")
    suspend fun deleteItem(listId: Long, gameId: Long)

    @Query("SELECT * FROM tier_lists WHERE userId = :userId")
    suspend fun owned(userId: Long): List<TierListEntity>
}

@Dao
interface CustomListDao {
    @Query(
        """
        SELECT custom_lists.id, custom_lists.name, custom_lists.createdAt,
            (SELECT COUNT(*) FROM custom_list_items WHERE listId = custom_lists.id) AS itemCount
        FROM custom_lists
        WHERE custom_lists.userId = :userId
        ORDER BY createdAt DESC
        """
    )
    fun observeLists(userId: Long): Flow<List<CustomListWithCount>>

    @Query(
        """
        SELECT custom_lists.id, custom_lists.name, custom_lists.createdAt,
            (SELECT COUNT(*) FROM custom_list_items WHERE listId = custom_lists.id) AS itemCount
        FROM custom_lists
        WHERE custom_lists.id = :id AND custom_lists.userId = :userId
        """
    )
    fun observeList(id: Long, userId: Long): Flow<CustomListWithCount?>

    @Query("SELECT * FROM custom_lists WHERE id = :id")
    suspend fun getList(id: Long): CustomListEntity?

    @Query("SELECT * FROM custom_list_items WHERE listId = :id ORDER BY addedAt DESC")
    fun observeItems(id: Long): Flow<List<CustomListItemEntity>>

    @Query(
        """
        SELECT custom_lists.id FROM custom_lists
        INNER JOIN custom_list_items ON custom_list_items.listId = custom_lists.id
        WHERE custom_lists.userId = :userId AND custom_list_items.gameId = :gameId
        """
    )
    fun observeMembership(userId: Long, gameId: Long): Flow<List<Long>>

    @Insert
    suspend fun insertList(list: CustomListEntity): Long

    @Query("DELETE FROM custom_lists WHERE id = :id AND userId = :userId")
    suspend fun deleteList(id: Long, userId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertItem(item: CustomListItemEntity)

    @Query("DELETE FROM custom_list_items WHERE listId = :listId AND gameId = :gameId")
    suspend fun deleteItem(listId: Long, gameId: Long)

    @Query("SELECT * FROM custom_lists WHERE userId = :userId")
    suspend fun owned(userId: Long): List<CustomListEntity>

    @Query("SELECT * FROM custom_list_items WHERE listId = :id")
    suspend fun items(id: Long): List<CustomListItemEntity>

    @Query(
        """
        SELECT custom_list_items.gameId AS gameId, custom_list_items.title AS title,
            custom_list_items.coverUrl AS coverUrl
        FROM custom_list_items
        INNER JOIN custom_lists ON custom_lists.id = custom_list_items.listId
        WHERE custom_lists.userId = :userId
        """
    )
    fun observeOwned(userId: Long): Flow<List<ListedGameRow>>
}

@Dao
interface MediaDao {
    @Query(
        """
        SELECT library_entries.userId AS authorId,
            users.displayName AS authorName,
            library_entries.gameId AS gameId,
            library_entries.title AS title,
            library_entries.coverUrl AS coverUrl,
            library_entries.userRating AS userRating,
            library_entries.review AS review,
            library_entries.updatedAt AS updatedAt,
            (SELECT COUNT(*) FROM review_likes
                WHERE authorId = library_entries.userId AND gameId = library_entries.gameId) AS likeCount,
            (SELECT COUNT(*) FROM review_likes
                WHERE likerId = :viewerId AND authorId = library_entries.userId
                AND gameId = library_entries.gameId) AS liked,
            (SELECT COUNT(*) FROM review_comments
                WHERE authorId = library_entries.userId AND gameId = library_entries.gameId) AS commentCount,
            library_entries.reviewSpoiler AS reviewSpoiler
        FROM library_entries
        INNER JOIN users ON users.id = library_entries.userId
        INNER JOIN follows ON follows.followerId = :viewerId AND follows.followedId = library_entries.userId
        WHERE (library_entries.review IS NOT NULL AND length(trim(library_entries.review)) > 0)
            OR library_entries.userRating IS NOT NULL
        ORDER BY likeCount DESC, library_entries.updatedAt DESC
        """
    )
    fun observeOpinions(viewerId: Long): Flow<List<OpinionRow>>

    @Query(
        """
        SELECT users.displayName AS authorName,
            library_entries.gameId AS gameId,
            library_entries.title AS title,
            library_entries.coverUrl AS coverUrl,
            library_entries.startedAt AS startedAt,
            library_entries.completedAt AS completedAt
        FROM library_entries
        INNER JOIN users ON users.id = library_entries.userId
        INNER JOIN follows ON follows.followerId = :viewerId AND follows.followedId = library_entries.userId
        WHERE library_entries.startedAt IS NOT NULL OR library_entries.completedAt IS NOT NULL
        ORDER BY COALESCE(library_entries.completedAt, library_entries.startedAt) DESC
        LIMIT 40
        """
    )
    fun observeActivity(viewerId: Long): Flow<List<ActivityRow>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLike(like: ReviewLikeEntity)

    @Query(
        """
        DELETE FROM review_likes
        WHERE likerId = :likerId AND authorId = :authorId AND gameId = :gameId
        """
    )
    suspend fun deleteLike(likerId: Long, authorId: Long, gameId: Long)

    @Query(
        """
        SELECT review_comments.id, review_comments.authorId, review_comments.gameId,
            review_comments.userId, review_comments.parentId, review_comments.body,
            review_comments.createdAt, users.displayName AS userName
        FROM review_comments
        INNER JOIN users ON users.id = review_comments.userId
        WHERE review_comments.authorId = :authorId AND review_comments.gameId = :gameId
        ORDER BY review_comments.createdAt ASC
        """
    )
    fun observeComments(authorId: Long, gameId: Long): Flow<List<CommentRow>>

    @Query("SELECT * FROM review_comments WHERE id = :id")
    suspend fun getComment(id: Long): ReviewCommentEntity?

    @Insert
    suspend fun insertComment(comment: ReviewCommentEntity): Long
}

@Dao
interface PriceDao {
    @Insert
    suspend fun insert(snapshot: PriceSnapshotEntity)

    @Query(
        """
        SELECT * FROM price_snapshots
        WHERE gameId = :gameId AND storeName = :storeName
        ORDER BY fetchedAt DESC
        LIMIT 1
        """
    )
    suspend fun latest(gameId: Long, storeName: String): PriceSnapshotEntity?

    @Query(
        """
        SELECT * FROM price_snapshots
        WHERE gameId = :gameId
        ORDER BY fetchedAt DESC
        LIMIT 12
        """
    )
    fun observeRecent(gameId: Long): Flow<List<PriceSnapshotEntity>>

    @Query(
        """
        DELETE FROM price_snapshots
        WHERE gameId = :gameId
        AND id NOT IN (
            SELECT id FROM price_snapshots
            WHERE gameId = :gameId
            ORDER BY fetchedAt DESC
            LIMIT 30
        )
        """
    )
    suspend fun trim(gameId: Long)
}

@Dao
interface TimeDao {
    @Query("SELECT * FROM time_to_beat WHERE gameId = :id")
    fun observe(id: Long): Flow<TimeToBeatEntity?>

    @Query("SELECT * FROM time_to_beat")
    suspend fun all(): List<TimeToBeatEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(row: TimeToBeatEntity)
}

@Dao
interface AlertDao {
    @Query("SELECT * FROM price_alerts WHERE userId = :userId")
    fun observeAll(userId: Long): Flow<List<PriceAlertEntity>>

    @Query("SELECT * FROM price_alerts WHERE userId = :userId AND gameId = :gameId")
    fun observe(userId: Long, gameId: Long): Flow<PriceAlertEntity?>

    @Query("SELECT * FROM price_alerts WHERE userId = :userId")
    suspend fun all(userId: Long): List<PriceAlertEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(row: PriceAlertEntity)

    @Query("DELETE FROM price_alerts WHERE userId = :userId AND gameId = :gameId")
    suspend fun delete(userId: Long, gameId: Long)
}
