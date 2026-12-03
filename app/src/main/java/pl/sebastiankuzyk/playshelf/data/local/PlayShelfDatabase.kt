package pl.sebastiankuzyk.playshelf.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        UserEntity::class,
        LibraryEntryEntity::class,
        TierListEntity::class,
        TierItemEntity::class,
        PriceSnapshotEntity::class,
        CustomListEntity::class,
        CustomListItemEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class PlayShelfDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
    abstract fun libraryDao(): LibraryDao
    abstract fun tierDao(): TierDao
    abstract fun priceDao(): PriceDao
    abstract fun customListDao(): CustomListDao

    companion object {
        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `custom_lists` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `userId` INTEGER NOT NULL,
                        `name` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_custom_lists_userId` ON `custom_lists` (`userId`)"
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `custom_list_items` (
                        `listId` INTEGER NOT NULL,
                        `gameId` INTEGER NOT NULL,
                        `title` TEXT NOT NULL,
                        `coverUrl` TEXT,
                        `addedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`listId`, `gameId`),
                        FOREIGN KEY(`listId`) REFERENCES `custom_lists`(`id`)
                            ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_custom_list_items_listId` ON `custom_list_items` (`listId`)"
                )
            }
        }

        fun create(context: Context): PlayShelfDatabase {
            return Room.databaseBuilder(
                context.applicationContext,
                PlayShelfDatabase::class.java,
                "playshelf.db"
            ).addMigrations(MIGRATION_2_3).fallbackToDestructiveMigration().build()
        }
    }
}
