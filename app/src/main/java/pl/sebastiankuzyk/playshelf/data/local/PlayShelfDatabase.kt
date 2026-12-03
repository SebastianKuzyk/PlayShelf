package pl.sebastiankuzyk.playshelf.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        LibraryEntryEntity::class,
        TierListEntity::class,
        TierItemEntity::class,
        PriceSnapshotEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class PlayShelfDatabase : RoomDatabase() {
    abstract fun libraryDao(): LibraryDao
    abstract fun tierDao(): TierDao
    abstract fun priceDao(): PriceDao

    companion object {
        fun create(context: Context): PlayShelfDatabase {
            return Room.databaseBuilder(
                context.applicationContext,
                PlayShelfDatabase::class.java,
                "playshelf.db"
            ).build()
        }
    }
}
