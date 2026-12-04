package pl.sebastiankuzyk.playshelf.data.repository

import pl.sebastiankuzyk.playshelf.data.local.AlertDao
import pl.sebastiankuzyk.playshelf.data.local.CustomListDao
import pl.sebastiankuzyk.playshelf.data.local.CustomListEntity
import pl.sebastiankuzyk.playshelf.data.local.CustomListItemEntity
import pl.sebastiankuzyk.playshelf.data.local.FollowDao
import pl.sebastiankuzyk.playshelf.data.local.FollowEntity
import pl.sebastiankuzyk.playshelf.data.local.LibraryDao
import pl.sebastiankuzyk.playshelf.data.local.LibraryEntryEntity
import pl.sebastiankuzyk.playshelf.data.local.PriceAlertEntity
import pl.sebastiankuzyk.playshelf.data.local.TierDao
import pl.sebastiankuzyk.playshelf.data.local.TierItemEntity
import pl.sebastiankuzyk.playshelf.data.local.TierListEntity
import pl.sebastiankuzyk.playshelf.data.local.UserDao
import pl.sebastiankuzyk.playshelf.domain.GameStatus
import pl.sebastiankuzyk.playshelf.domain.ShelfAlert
import pl.sebastiankuzyk.playshelf.domain.ShelfGame
import pl.sebastiankuzyk.playshelf.domain.ShelfListItem
import pl.sebastiankuzyk.playshelf.domain.ShelfNamedList
import pl.sebastiankuzyk.playshelf.domain.ShelfSnapshot
import pl.sebastiankuzyk.playshelf.domain.decodeShelf
import pl.sebastiankuzyk.playshelf.domain.decodeTags
import pl.sebastiankuzyk.playshelf.domain.encodeShelf
import pl.sebastiankuzyk.playshelf.domain.encodeTags

data class ImportCounts(
    val games: Int,
    val lists: Int,
    val follows: Int
)

class ShelfBackupRepository(
    private val users: UserDao,
    private val library: LibraryDao,
    private val customLists: CustomListDao,
    private val tiers: TierDao,
    private val follows: FollowDao,
    private val alerts: AlertDao
) {
    suspend fun export(userId: Long): String {
        val games = library.all(userId).map { row ->
            ShelfGame(
                gameId = row.gameId,
                title = row.title,
                coverUrl = row.coverUrl,
                status = row.status,
                userRating = row.userRating,
                review = row.review,
                reviewSpoiler = row.reviewSpoiler != 0,
                addedAt = row.addedAt,
                updatedAt = row.updatedAt,
                released = row.released,
                metacritic = row.metacritic,
                genres = decodeTags(row.genres),
                platforms = decodeTags(row.platforms),
                startedAt = row.startedAt,
                completedAt = row.completedAt,
                upNext = row.upNext != 0,
                favoriteRank = row.favoriteRank
            )
        }
        val custom = customLists.owned(userId).map { list ->
            ShelfNamedList(
                name = list.name,
                items = customLists.items(list.id).map { item ->
                    ShelfListItem(item.gameId, item.title, item.coverUrl)
                }
            )
        }
        val ranked = tiers.owned(userId).map { list ->
            ShelfNamedList(
                name = list.name,
                items = tiers.items(list.id).map { item ->
                    ShelfListItem(item.gameId, item.title, item.coverUrl, item.tier)
                }
            )
        }
        val emails = follows.followingIds(userId).mapNotNull { id -> users.get(id)?.email }
        val prices = alerts.all(userId).map { ShelfAlert(it.gameId, it.maxPln) }
        return encodeShelf(
            ShelfSnapshot(
                library = games,
                customLists = custom,
                tierLists = ranked,
                followEmails = emails,
                priceAlerts = prices
            )
        )
    }

    suspend fun import(userId: Long, raw: String): ImportCounts? {
        val snapshot = decodeShelf(raw) ?: return null
        var games = 0
        snapshot.library.forEach { game ->
            if (GameStatus.fromKey(game.status) == null || game.title.isBlank()) return@forEach
            library.upsert(game.toEntity(userId))
            games += 1
        }
        var lists = 0
        snapshot.customLists.forEach { list ->
            if (list.name.isBlank()) return@forEach
            val id = customId(userId, list.name)
            list.items.forEach { item ->
                if (item.title.isBlank()) return@forEach
                customLists.upsertItem(
                    CustomListItemEntity(id, item.gameId, item.title, item.coverUrl, System.currentTimeMillis())
                )
            }
            lists += 1
        }
        snapshot.tierLists.forEach { list ->
            if (list.name.isBlank()) return@forEach
            val id = tierId(userId, list.name)
            list.items.forEach { item ->
                if (item.title.isBlank()) return@forEach
                tiers.upsertItem(
                    TierItemEntity(id, item.gameId, item.title, item.coverUrl, item.tier?.takeIf { it.length == 1 } ?: "A")
                )
            }
            lists += 1
        }
        var linked = 0
        val me = users.get(userId)
        snapshot.followEmails.forEach { email ->
            val person = users.findByEmail(email.trim()) ?: return@forEach
            if (person.id == userId || person.email.equals(me?.email, ignoreCase = true)) return@forEach
            follows.insert(FollowEntity(userId, person.id, System.currentTimeMillis()))
            linked += 1
        }
        snapshot.priceAlerts.forEach { alert ->
            if (alert.maxPln > 0.0) alerts.upsert(PriceAlertEntity(userId, alert.gameId, alert.maxPln))
        }
        return ImportCounts(games, lists, linked)
    }

    private suspend fun customId(userId: Long, name: String): Long {
        val found = customLists.owned(userId).firstOrNull { it.name.equals(name, ignoreCase = true) }
        if (found != null) return found.id
        return customLists.insertList(CustomListEntity(userId = userId, name = name.trim(), createdAt = System.currentTimeMillis()))
    }

    private suspend fun tierId(userId: Long, name: String): Long {
        val found = tiers.owned(userId).firstOrNull { it.name.equals(name, ignoreCase = true) }
        if (found != null) return found.id
        return tiers.insertList(TierListEntity(userId = userId, name = name.trim(), createdAt = System.currentTimeMillis()))
    }
}

private fun ShelfGame.toEntity(userId: Long): LibraryEntryEntity = LibraryEntryEntity(
    userId = userId,
    gameId = gameId,
    title = title,
    coverUrl = coverUrl,
    status = status,
    userRating = userRating?.takeIf { it in 1..10 },
    review = review?.trim()?.ifBlank { null },
    addedAt = addedAt,
    updatedAt = updatedAt,
    released = released,
    metacritic = metacritic,
    genres = encodeTags(genres),
    platforms = encodeTags(platforms),
    startedAt = startedAt,
    completedAt = completedAt,
    upNext = if (upNext) 1 else 0,
    favoriteRank = favoriteRank?.takeIf { it in 1..5 },
    reviewSpoiler = if (reviewSpoiler) 1 else 0
)
