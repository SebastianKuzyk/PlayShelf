package pl.sebastiankuzyk.playshelf.data.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import pl.sebastiankuzyk.playshelf.data.local.LibraryDao
import pl.sebastiankuzyk.playshelf.data.local.LibraryEntryEntity
import pl.sebastiankuzyk.playshelf.domain.GameStatus
import pl.sebastiankuzyk.playshelf.domain.GameSummary
import pl.sebastiankuzyk.playshelf.domain.LibraryEntry

class LibraryRepository(private val dao: LibraryDao) {
    fun observeAll(): Flow<List<LibraryEntry>> = dao.observeAll().map { rows ->
        rows.mapNotNull { it.toDomain() }
    }

    fun observe(id: Long): Flow<LibraryEntry?> = dao.observe(id).map { it?.toDomain() }

    suspend fun get(id: Long): LibraryEntry? = dao.get(id)?.toDomain()

    suspend fun setStatus(game: GameSummary, status: GameStatus) {
        val existing = dao.get(game.id)
        val now = System.currentTimeMillis()
        dao.upsert(
            LibraryEntryEntity(
                gameId = game.id,
                title = game.title,
                coverUrl = game.coverUrl ?: existing?.coverUrl,
                status = status.storageKey,
                userRating = existing?.userRating,
                review = existing?.review,
                addedAt = existing?.addedAt ?: now,
                updatedAt = now
            )
        )
    }

    suspend fun saveReview(game: GameSummary, rating: Int?, review: String) {
        val existing = dao.get(game.id)
        val now = System.currentTimeMillis()
        val text = review.trim().ifBlank { null }
        val safeRating = rating?.takeIf { it in 1..10 }
        if (existing == null) {
            dao.upsert(
                LibraryEntryEntity(
                    gameId = game.id,
                    title = game.title,
                    coverUrl = game.coverUrl,
                    status = GameStatus.BACKLOG.storageKey,
                    userRating = safeRating,
                    review = text,
                    addedAt = now,
                    updatedAt = now
                )
            )
        } else {
            dao.upsert(
                existing.copy(
                    title = game.title,
                    coverUrl = game.coverUrl ?: existing.coverUrl,
                    userRating = safeRating,
                    review = text,
                    updatedAt = now
                )
            )
        }
    }

    suspend fun refreshMetadata(game: GameSummary) {
        val existing = dao.get(game.id) ?: return
        val cover = game.coverUrl ?: existing.coverUrl
        if (existing.title == game.title && existing.coverUrl == cover) return
        dao.upsert(existing.copy(title = game.title, coverUrl = cover))
    }

    suspend fun remove(gameId: Long) {
        dao.delete(gameId)
    }
}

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
        updatedAt = updatedAt
    )
}
