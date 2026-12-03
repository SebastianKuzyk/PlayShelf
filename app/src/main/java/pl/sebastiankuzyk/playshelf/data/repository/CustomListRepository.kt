package pl.sebastiankuzyk.playshelf.data.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import pl.sebastiankuzyk.playshelf.data.local.CustomListDao
import pl.sebastiankuzyk.playshelf.data.local.CustomListEntity
import pl.sebastiankuzyk.playshelf.data.local.CustomListItemEntity
import pl.sebastiankuzyk.playshelf.domain.CustomListItem
import pl.sebastiankuzyk.playshelf.domain.CustomListSummary
import pl.sebastiankuzyk.playshelf.domain.GameSummary
import pl.sebastiankuzyk.playshelf.domain.OwnedGame

class CustomListRepository(private val dao: CustomListDao) {
    fun observeLists(userId: Long): Flow<List<CustomListSummary>> = dao.observeLists(userId).map { rows ->
        rows.map { CustomListSummary(it.id, it.name, it.createdAt, it.itemCount) }
    }

    fun observeList(id: Long, userId: Long): Flow<CustomListSummary?> = dao.observeList(id, userId).map { row ->
        row?.let { CustomListSummary(it.id, it.name, it.createdAt, it.itemCount) }
    }

    fun observeItems(id: Long): Flow<List<CustomListItem>> = dao.observeItems(id).map { rows ->
        rows.map { CustomListItem(it.gameId, it.title, it.coverUrl, it.addedAt) }
    }

    fun observeOwned(userId: Long): Flow<List<OwnedGame>> = dao.observeOwned(userId).map { rows ->
        rows.map { OwnedGame(it.gameId, it.title, it.coverUrl) }
    }

    fun observeMembership(userId: Long, gameId: Long): Flow<Set<Long>> {
        return dao.observeMembership(userId, gameId).map { it.toSet() }
    }

    suspend fun create(userId: Long, name: String): Long {
        return dao.insertList(
            CustomListEntity(userId = userId, name = name.trim(), createdAt = System.currentTimeMillis())
        )
    }

    suspend fun delete(userId: Long, id: Long) {
        dao.deleteList(id, userId)
    }

    suspend fun add(userId: Long, listId: Long, game: GameSummary) {
        val owner = dao.getList(listId) ?: return
        if (owner.userId != userId) return
        dao.upsertItem(
            CustomListItemEntity(
                listId = listId,
                gameId = game.id,
                title = game.title,
                coverUrl = game.coverUrl,
                addedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun removeItem(userId: Long, listId: Long, gameId: Long) {
        val owner = dao.getList(listId) ?: return
        if (owner.userId != userId) return
        dao.deleteItem(listId, gameId)
    }
}
