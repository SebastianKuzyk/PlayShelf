package pl.sebastiankuzyk.playshelf.data.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import pl.sebastiankuzyk.playshelf.data.local.FollowDao
import pl.sebastiankuzyk.playshelf.data.local.FollowEntity
import pl.sebastiankuzyk.playshelf.data.local.UserBrief
import pl.sebastiankuzyk.playshelf.data.local.UserDao

data class Person(
    val id: Long,
    val name: String,
    val email: String,
    val following: Boolean,
    val followsYou: Boolean
)

class FriendRepository(
    private val users: UserDao,
    private val follows: FollowDao
) {
    fun observePeople(me: Long): Flow<List<Person>> = combine(
        users.observeOthers(me),
        follows.observeFollowingIds(me),
        follows.observeFollowerIds(me)
    ) { others, following, followers ->
        val outgoing = following.toSet()
        val incoming = followers.toSet()
        others.map { user ->
            Person(
                id = user.id,
                name = user.displayName,
                email = user.email,
                following = user.id in outgoing,
                followsYou = user.id in incoming
            )
        }
    }

    suspend fun person(id: Long): UserBrief? {
        val user = users.get(id) ?: return null
        return UserBrief(user.id, user.displayName, user.email)
    }

    suspend fun setFollowing(me: Long, them: Long, on: Boolean) {
        if (me == them || me <= 0L || them <= 0L) return
        if (on) {
            follows.insert(FollowEntity(followerId = me, followedId = them, createdAt = System.currentTimeMillis()))
        } else {
            follows.delete(me, them)
        }
    }
}
