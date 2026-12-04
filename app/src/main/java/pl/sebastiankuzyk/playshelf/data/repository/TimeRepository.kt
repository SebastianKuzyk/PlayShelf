package pl.sebastiankuzyk.playshelf.data.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import pl.sebastiankuzyk.playshelf.data.local.TimeDao
import pl.sebastiankuzyk.playshelf.data.local.TimeToBeatEntity
import pl.sebastiankuzyk.playshelf.data.remote.HowLongToBeat
import pl.sebastiankuzyk.playshelf.domain.BeatTimes

class TimeRepository(
    private val dao: TimeDao,
    private val howLong: HowLongToBeat
) {
    fun observe(gameId: Long): Flow<BeatTimes?> = dao.observe(gameId).map { row ->
        row?.let {
            BeatTimes(it.mainHours, it.extraHours, it.completeHours).takeIf { times -> times.any() }
        }
    }

    suspend fun hoursByGame(): Map<Long, Double> = dao.all().mapNotNull { row ->
        val hours = row.mainHours ?: row.extraHours ?: return@mapNotNull null
        row.gameId to hours
    }.toMap()

    suspend fun load(gameId: Long, title: String) {
        val existing = dao.all().firstOrNull { it.gameId == gameId }
        val now = System.currentTimeMillis()
        if (existing != null && now - existing.fetchedAt < WEEK && (existing.mainHours != null || existing.extraHours != null || existing.completeHours != null)) {
            return
        }
        if (existing != null && now - existing.fetchedAt < DAY && existing.mainHours == null && existing.extraHours == null && existing.completeHours == null) {
            return
        }
        val found = runCatching { howLong.search(title) }.getOrNull()
        dao.upsert(
            TimeToBeatEntity(
                gameId = gameId,
                mainHours = found?.mainHours,
                extraHours = found?.extraHours,
                completeHours = found?.completeHours,
                fetchedAt = now
            )
        )
    }

    private companion object {
        const val DAY = 24L * 60L * 60L * 1000L
        const val WEEK = 7L * DAY
    }
}
