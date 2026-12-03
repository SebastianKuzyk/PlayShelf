package pl.sebastiankuzyk.playshelf.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface LibraryDao {
    @Query("SELECT * FROM library_entries ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<LibraryEntryEntity>>

    @Query("SELECT * FROM library_entries WHERE gameId = :id")
    fun observe(id: Long): Flow<LibraryEntryEntity?>

    @Query("SELECT * FROM library_entries WHERE gameId = :id")
    suspend fun get(id: Long): LibraryEntryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: LibraryEntryEntity)

    @Query("DELETE FROM library_entries WHERE gameId = :id")
    suspend fun delete(id: Long)
}

@Dao
interface TierDao {
    @Query(
        """
        SELECT tier_lists.id, tier_lists.name, tier_lists.createdAt,
            (SELECT COUNT(*) FROM tier_items WHERE tierListId = tier_lists.id) AS itemCount
        FROM tier_lists
        ORDER BY createdAt DESC
        """
    )
    fun observeLists(): Flow<List<TierListWithCount>>

    @Query(
        """
        SELECT tier_lists.id, tier_lists.name, tier_lists.createdAt,
            (SELECT COUNT(*) FROM tier_items WHERE tierListId = tier_lists.id) AS itemCount
        FROM tier_lists
        WHERE tier_lists.id = :id
        """
    )
    fun observeList(id: Long): Flow<TierListWithCount?>

    @Query("SELECT * FROM tier_items WHERE tierListId = :id")
    fun observeItems(id: Long): Flow<List<TierItemEntity>>

    @Insert
    suspend fun insertList(list: TierListEntity): Long

    @Query("DELETE FROM tier_lists WHERE id = :id")
    suspend fun deleteList(id: Long)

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
