package pl.sebastiankuzyk.playshelf.domain

enum class GameStatus(val storageKey: String) {
    PLAYING("playing"),
    COMPLETED("completed"),
    BACKLOG("backlog"),
    DROPPED("dropped"),
    WISHLIST("wishlist");

    companion object {
        fun fromKey(key: String): GameStatus? = entries.firstOrNull { it.storageKey == key }
    }
}

enum class CatalogShelf {
    Sample,
    Popular,
    TopRated,
    Fresh,
    Upcoming,
    Sale
}

enum class LoadError {
    Offline,
    RawgRejected,
    RawgMissing,
    NotFound,
    RateLimit,
    Other
}

enum class DetailNote {
    None,
    NeedKey,
    FetchFailed
}

sealed interface Outcome<out T> {
    data class Ok<T>(val value: T) : Outcome<T>
    data class Err(val error: LoadError) : Outcome<Nothing>
}

object Tiers {
    val order = listOf("S", "A", "B", "C", "D", "F")
}

object DefaultLists {
    val order = listOf(GameStatus.PLAYING, GameStatus.COMPLETED, GameStatus.WISHLIST)
}
