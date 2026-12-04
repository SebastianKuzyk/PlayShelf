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
        CustomListItemEntity::class,
        ReviewLikeEntity::class,
        ReviewCommentEntity::class,
        FollowEntity::class,
        TimeToBeatEntity::class,
        PriceAlertEntity::class
    ],
    version = 7,
    exportSchema = false
)
abstract class PlayShelfDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
    abstract fun libraryDao(): LibraryDao
    abstract fun tierDao(): TierDao
    abstract fun priceDao(): PriceDao
    abstract fun customListDao(): CustomListDao
    abstract fun mediaDao(): MediaDao
    abstract fun followDao(): FollowDao
    abstract fun timeDao(): TimeDao
    abstract fun alertDao(): AlertDao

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

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE library_entries ADD COLUMN released TEXT")
                db.execSQL("ALTER TABLE library_entries ADD COLUMN metacritic INTEGER")
                db.execSQL("ALTER TABLE library_entries ADD COLUMN genres TEXT")
                db.execSQL("ALTER TABLE library_entries ADD COLUMN platforms TEXT")
                db.execSQL("ALTER TABLE library_entries ADD COLUMN startedAt INTEGER")
                db.execSQL("ALTER TABLE library_entries ADD COLUMN completedAt INTEGER")
                db.execSQL(
                    """
                    UPDATE library_entries
                    SET startedAt = addedAt
                    WHERE status IN ('playing', 'completed') AND startedAt IS NULL
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    UPDATE library_entries
                    SET completedAt = updatedAt
                    WHERE status = 'completed' AND completedAt IS NULL
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `review_likes` (
                        `likerId` INTEGER NOT NULL,
                        `authorId` INTEGER NOT NULL,
                        `gameId` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        PRIMARY KEY(`likerId`, `authorId`, `gameId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_review_likes_authorId_gameId` ON `review_likes` (`authorId`, `gameId`)"
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `review_comments` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `authorId` INTEGER NOT NULL,
                        `gameId` INTEGER NOT NULL,
                        `userId` INTEGER NOT NULL,
                        `parentId` INTEGER,
                        `body` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_review_comments_authorId_gameId` ON `review_comments` (`authorId`, `gameId`)"
                )
            }
        }

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `follows` (
                        `followerId` INTEGER NOT NULL,
                        `followedId` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        PRIMARY KEY(`followerId`, `followedId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_follows_followedId` ON `follows` (`followedId`)"
                )
            }
        }

        private val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE library_entries ADD COLUMN upNext INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE library_entries ADD COLUMN favoriteRank INTEGER")
                db.execSQL("ALTER TABLE library_entries ADD COLUMN reviewSpoiler INTEGER NOT NULL DEFAULT 0")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `time_to_beat` (
                        `gameId` INTEGER NOT NULL,
                        `mainHours` REAL,
                        `extraHours` REAL,
                        `completeHours` REAL,
                        `fetchedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`gameId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `price_alerts` (
                        `userId` INTEGER NOT NULL,
                        `gameId` INTEGER NOT NULL,
                        `maxPln` REAL NOT NULL,
                        PRIMARY KEY(`userId`, `gameId`)
                    )
                    """.trimIndent()
                )
            }
        }

        fun create(context: Context): PlayShelfDatabase {
            return Room.databaseBuilder(
                context.applicationContext,
                PlayShelfDatabase::class.java,
                "playshelf.db"
            ).addMigrations(MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7)
                .fallbackToDestructiveMigration()
                .build()
        }
    }
}
