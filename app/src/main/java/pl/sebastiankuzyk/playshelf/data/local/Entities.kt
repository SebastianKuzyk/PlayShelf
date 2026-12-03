package pl.sebastiankuzyk.playshelf.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "library_entries")
data class LibraryEntryEntity(
    @PrimaryKey val gameId: Long,
    val title: String,
    val coverUrl: String?,
    val status: String,
    val userRating: Int?,
    val review: String?,
    val addedAt: Long,
    val updatedAt: Long
)

@Entity(tableName = "tier_lists")
data class TierListEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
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
