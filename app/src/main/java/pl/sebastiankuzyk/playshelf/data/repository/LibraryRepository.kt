package pl.sebastiankuzyk.playshelf.data.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import pl.sebastiankuzyk.playshelf.data.local.LibraryDao
import pl.sebastiankuzyk.playshelf.data.local.LibraryEntryEntity
import pl.sebastiankuzyk.playshelf.domain.GameStatus
import pl.sebastiankuzyk.playshelf.domain.GameSummary
import pl.sebastiankuzyk.playshelf.domain.LibraryEntry
import pl.sebastiankuzyk.playshelf.domain.canPinUpNext
import pl.sebastiankuzyk.playshelf.domain.decodeTags
import pl.sebastiankuzyk.playshelf.domain.encodeTags
import pl.sebastiankuzyk.playshelf.domain.nextFavoriteRank

class LibraryRepository(private val dao: LibraryDao) {
    fun observeAll(userId: Long): Flow<List<LibraryEntry>> = dao.observeAll(userId).map { rows ->
        rows.mapNotNull { it.toDomain() }
    }

    fun observe(userId: Long, id: Long): Flow<LibraryEntry?> = dao.observe(userId, id).map { it?.toDomain() }

    suspend fun get(userId: Long, id: Long): LibraryEntry? = dao.get(userId, id)?.toDomain()

    suspend fun setStatus(userId: Long, game: GameSummary, status: GameStatus) {
        val existing = dao.get(userId, game.id)
        val now = System.currentTimeMillis()
        val startedAt = when (status) {
            GameStatus.PLAYING -> if (existing?.status == GameStatus.PLAYING.storageKey) {
                existing.startedAt ?: now
            } else {
                now
            }
            GameStatus.COMPLETED -> existing?.startedAt ?: now
            else -> existing?.startedAt
        }
        val completedAt = when (status) {
            GameStatus.COMPLETED -> now
            else -> existing?.completedAt
        }
        dao.upsert(
            LibraryEntryEntity(
                userId = userId,
                gameId = game.id,
                title = game.title,
                coverUrl = game.coverUrl ?: existing?.coverUrl,
                status = status.storageKey,
                userRating = existing?.userRating,
                review = existing?.review,
                addedAt = existing?.addedAt ?: now,
                updatedAt = now,
                released = game.released?.takeIf { it.isNotBlank() } ?: existing?.released,
                metacritic = game.metacritic ?: existing?.metacritic,
                genres = encodeTags(game.genres) ?: existing?.genres,
                platforms = encodeTags(game.platforms) ?: existing?.platforms,
                startedAt = startedAt,
                completedAt = completedAt,
                upNext = existing?.upNext ?: 0,
                favoriteRank = existing?.favoriteRank,
                reviewSpoiler = existing?.reviewSpoiler ?: 0
            )
        )
    }

    suspend fun saveReview(userId: Long, game: GameSummary, rating: Int?, review: String, spoiler: Boolean = false) {
        val existing = dao.get(userId, game.id)
        val now = System.currentTimeMillis()
        val text = review.trim().ifBlank { null }
        val safeRating = rating?.takeIf { it in 1..10 }
        if (existing == null) {
            dao.upsert(
                LibraryEntryEntity(
                    userId = userId,
                    gameId = game.id,
                    title = game.title,
                    coverUrl = game.coverUrl,
                    status = GameStatus.BACKLOG.storageKey,
                    userRating = safeRating,
                    review = text,
                    addedAt = now,
                    updatedAt = now,
                    released = game.released?.takeIf { it.isNotBlank() },
                    metacritic = game.metacritic,
                    genres = encodeTags(game.genres),
                    platforms = encodeTags(game.platforms),
                    reviewSpoiler = if (spoiler) 1 else 0
                )
            )
        } else {
            dao.upsert(
                existing.copy(
                    title = game.title,
                    coverUrl = game.coverUrl ?: existing.coverUrl,
                    userRating = safeRating,
                    review = text,
                    updatedAt = now,
                    reviewSpoiler = if (spoiler) 1 else 0,
                    released = game.released?.takeIf { it.isNotBlank() } ?: existing.released,
                    metacritic = game.metacritic ?: existing.metacritic,
                    genres = encodeTags(game.genres) ?: existing.genres,
                    platforms = encodeTags(game.platforms) ?: existing.platforms
                )
            )
        }
    }

    suspend fun refreshMetadata(userId: Long, game: GameSummary) {
        val existing = dao.get(userId, game.id) ?: return
        val updated = existing.copy(
            title = game.title.ifBlank { existing.title },
            coverUrl = game.coverUrl ?: existing.coverUrl,
            released = game.released?.takeIf { it.isNotBlank() } ?: existing.released,
            metacritic = game.metacritic ?: existing.metacritic,
            genres = encodeTags(game.genres) ?: existing.genres,
            platforms = encodeTags(game.platforms) ?: existing.platforms
        )
        if (updated == existing) return
        dao.upsert(updated)
    }

    suspend fun remove(userId: Long, gameId: Long) {
        dao.delete(userId, gameId)
    }

    suspend fun setUpNext(userId: Long, game: GameSummary, on: Boolean): Boolean {
        val existing = dao.get(userId, game.id)
        if (!on) {
            if (existing != null) dao.upsert(existing.copy(upNext = 0, updatedAt = System.currentTimeMillis()))
            return true
        }
        if (existing?.upNext != 0 && existing != null) return true
        if (!canPinUpNext(alreadyPinned = false, pinnedCount = dao.upNextCount(userId))) return false
        val now = System.currentTimeMillis()
        if (existing == null) {
            dao.upsert(fresh(userId, game, GameStatus.WISHLIST, now, upNext = 1, favoriteRank = null))
        } else {
            dao.upsert(existing.copy(upNext = 1, updatedAt = now))
        }
        return true
    }

    suspend fun toggleFavorite(userId: Long, game: GameSummary): Boolean {
        val existing = dao.get(userId, game.id)
        if (existing?.favoriteRank != null) {
            dao.upsert(existing.copy(favoriteRank = null))
            return true
        }
        val rank = nextFavoriteRank(current = null, taken = dao.favoriteRanks(userId).toSet()) ?: return false
        val now = System.currentTimeMillis()
        if (existing == null) {
            dao.upsert(fresh(userId, game, GameStatus.BACKLOG, now, upNext = 0, favoriteRank = rank))
        } else {
            dao.upsert(existing.copy(favoriteRank = rank, updatedAt = now))
        }
        return true
    }
}

private fun fresh(
    userId: Long,
    game: GameSummary,
    status: GameStatus,
    now: Long,
    upNext: Int,
    favoriteRank: Int?
): LibraryEntryEntity = LibraryEntryEntity(
    userId = userId,
    gameId = game.id,
    title = game.title,
    coverUrl = game.coverUrl,
    status = status.storageKey,
    userRating = null,
    review = null,
    addedAt = now,
    updatedAt = now,
    released = game.released?.takeIf { it.isNotBlank() },
    metacritic = game.metacritic,
    genres = encodeTags(game.genres),
    platforms = encodeTags(game.platforms),
    upNext = upNext,
    favoriteRank = favoriteRank
)

private fun LibraryEntryEntity.toDomain(): LibraryEntry? {
    val status = GameStatus.fromKey(this.status) ?: return null
    return LibraryEntry(
        gameId = gameId,
        title = title,
        coverUrl = coverUrl,
        status = status,
        userRating = userRating,
        review = review,
        addedAt = addedAt,
        updatedAt = updatedAt,
        released = released,
        metacritic = metacritic,
        genres = decodeTags(genres),
        platforms = decodeTags(platforms),
        startedAt = startedAt,
        completedAt = completedAt,
        upNext = upNext != 0,
        favoriteRank = favoriteRank,
        reviewSpoiler = reviewSpoiler != 0
    )
}
