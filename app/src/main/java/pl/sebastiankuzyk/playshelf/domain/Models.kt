package pl.sebastiankuzyk.playshelf.domain

data class GameSummary(
    val id: Long,
    val title: String,
    val coverUrl: String?,
    val released: String?,
    val rating: Double?,
    val metacritic: Int?,
    val platforms: List<String>,
    val genres: List<String>,
    val playerPercent: Int? = null
)

data class GameDetails(
    val summary: GameSummary,
    val description: String?,
    val screenshots: List<String>,
    val developers: List<String>,
    val similar: List<GameSummary>,
    val playtimeHours: Int?,
    val partial: Boolean
)

data class LibraryEntry(
    val gameId: Long,
    val title: String,
    val coverUrl: String?,
    val status: GameStatus,
    val userRating: Int?,
    val review: String?,
    val addedAt: Long,
    val updatedAt: Long,
    val released: String? = null,
    val metacritic: Int? = null,
    val genres: List<String> = emptyList(),
    val platforms: List<String> = emptyList(),
    val startedAt: Long? = null,
    val completedAt: Long? = null,
    val upNext: Boolean = false,
    val favoriteRank: Int? = null,
    val reviewSpoiler: Boolean = false
) {
    fun toSummary(): GameSummary = GameSummary(
        id = gameId,
        title = title,
        coverUrl = coverUrl,
        released = released,
        rating = null,
        metacritic = metacritic,
        platforms = platforms,
        genres = genres
    )

    fun asPartialDetails(): GameDetails = GameDetails(
        summary = toSummary(),
        description = null,
        screenshots = emptyList(),
        developers = emptyList(),
        similar = emptyList(),
        playtimeHours = null,
        partial = true
    )
}

data class DiscoverRow(
    val shelf: CatalogShelf,
    val games: List<GameSummary>
)

data class StoreOffer(
    val storeName: String,
    val priceUsd: Double,
    val retailUsd: Double?,
    val savingsPercent: Double?,
    val dealId: String
)

data class PriceQuote(
    val matchedTitle: String,
    val cheapSharkGameId: String,
    val cheapestEverUsd: Double?,
    val cheapestEverEpochSec: Long?,
    val offers: List<StoreOffer>
)

data class DealItem(
    val dealId: String,
    val title: String,
    val storeName: String,
    val salePriceUsd: Double,
    val normalPriceUsd: Double,
    val savingsPercent: Double,
    val thumbUrl: String?,
    val metacritic: Int?
)

data class PriceSnapshot(
    val storeName: String,
    val priceUsd: Double,
    val fetchedAt: Long
)

data class TierListSummary(
    val id: Long,
    val name: String,
    val createdAt: Long,
    val itemCount: Int
)

data class TierPlacement(
    val gameId: Long,
    val title: String,
    val coverUrl: String?,
    val tier: String
)

data class CustomListSummary(
    val id: Long,
    val name: String,
    val createdAt: Long,
    val itemCount: Int
)

data class CustomListItem(
    val gameId: Long,
    val title: String,
    val coverUrl: String?,
    val addedAt: Long
)

data class TitleCandidate(
    val id: String,
    val title: String
)
