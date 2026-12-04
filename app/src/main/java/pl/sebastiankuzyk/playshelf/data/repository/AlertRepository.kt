package pl.sebastiankuzyk.playshelf.data.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import pl.sebastiankuzyk.playshelf.data.local.AlertDao
import pl.sebastiankuzyk.playshelf.data.local.PriceAlertEntity

class AlertRepository(private val dao: AlertDao) {
    fun observe(userId: Long, gameId: Long): Flow<Double?> =
        dao.observe(userId, gameId).map { it?.maxPln }

    fun observeAll(userId: Long): Flow<Map<Long, Double>> =
        dao.observeAll(userId).map { rows -> rows.associate { it.gameId to it.maxPln } }

    suspend fun all(userId: Long): List<PriceAlertEntity> = dao.all(userId)

    suspend fun set(userId: Long, gameId: Long, maxPln: Double?) {
        if (maxPln == null) dao.delete(userId, gameId)
        else dao.upsert(PriceAlertEntity(userId, gameId, maxPln))
    }
}
