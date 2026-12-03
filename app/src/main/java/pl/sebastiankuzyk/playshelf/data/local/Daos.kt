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

    @Insert
    suspend fun insertList(list: TierListEntity): Long

    @Query("DELETE FROM tier_lists WHERE id = :id AND userId = :userId")
    suspend fun deleteList(id: Long, userId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertItem(item: TierItemEntity)

    @Query("DELETE FROM tier_items WHERE tierListId = :listId AND gameId = :gameId")
    suspend fun deleteItem(listId: Long, gameId: Long)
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
