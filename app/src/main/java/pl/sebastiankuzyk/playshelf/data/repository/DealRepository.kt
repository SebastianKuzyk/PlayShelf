package pl.sebastiankuzyk.playshelf.data.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import pl.sebastiankuzyk.playshelf.data.local.PriceDao
import pl.sebastiankuzyk.playshelf.data.local.PriceSnapshotEntity
import pl.sebastiankuzyk.playshelf.data.local.TierDao
import pl.sebastiankuzyk.playshelf.data.local.TierItemEntity
import pl.sebastiankuzyk.playshelf.data.local.TierListEntity
import pl.sebastiankuzyk.playshelf.data.remote.CheapDealDto
import pl.sebastiankuzyk.playshelf.data.remote.CheapSharkApi
import pl.sebastiankuzyk.playshelf.data.runLoad
import pl.sebastiankuzyk.playshelf.data.sample.SampleCatalog
import pl.sebastiankuzyk.playshelf.domain.CommunityTier
import pl.sebastiankuzyk.playshelf.domain.OwnedGame
import pl.sebastiankuzyk.playshelf.domain.SaleHit
import pl.sebastiankuzyk.playshelf.domain.SaleOffer
import pl.sebastiankuzyk.playshelf.domain.bestPromotion
import pl.sebastiankuzyk.playshelf.domain.promotionPercent
import pl.sebastiankuzyk.playshelf.domain.DealItem
import pl.sebastiankuzyk.playshelf.domain.LibraryEntry
import pl.sebastiankuzyk.playshelf.domain.Outcome
import pl.sebastiankuzyk.playshelf.domain.PriceQuote
import pl.sebastiankuzyk.playshelf.domain.PriceSnapshot
import pl.sebastiankuzyk.playshelf.domain.StoreOffer
import pl.sebastiankuzyk.playshelf.domain.Tiers
import pl.sebastiankuzyk.playshelf.domain.TierListSummary
import pl.sebastiankuzyk.playshelf.domain.TierPlacement
import pl.sebastiankuzyk.playshelf.domain.TitleCandidate
import pl.sebastiankuzyk.playshelf.domain.bestTitleMatch
import pl.sebastiankuzyk.playshelf.domain.normalizeTitle
import pl.sebastiankuzyk.playshelf.domain.samePrice
import java.util.concurrent.ConcurrentHashMap

class TierRepository(private val dao: TierDao) {
    fun observeLists(userId: Long): Flow<List<TierListSummary>> = dao.observeLists(userId).map { rows ->
        rows.map { TierListSummary(it.id, it.name, it.createdAt, it.itemCount) }
    }

    fun observeList(id: Long, userId: Long): Flow<TierListSummary?> = dao.observeList(id, userId).map { row ->
        row?.let { TierListSummary(it.id, it.name, it.createdAt, it.itemCount) }
    }

    fun observeItems(id: Long): Flow<List<TierPlacement>> = dao.observeItems(id).map { rows ->
        rows.map { TierPlacement(it.gameId, it.title, it.coverUrl, it.tier) }
    }

    suspend fun create(userId: Long, name: String): Long {
        return dao.insertList(
            TierListEntity(userId = userId, name = name.trim(), createdAt = System.currentTimeMillis())
        )
    }

    suspend fun delete(userId: Long, id: Long) {
        dao.deleteList(id, userId)
    }

    suspend fun assign(userId: Long, listId: Long, entry: LibraryEntry, tier: String) {
        val owner = dao.getList(listId) ?: return
        if (owner.userId != userId) return
        val safeTier = tier.takeIf { it in Tiers.order } ?: "A"
        dao.upsertItem(
            TierItemEntity(
                tierListId = listId,
                gameId = entry.gameId,
                title = entry.title,
                coverUrl = entry.coverUrl,
                tier = safeTier
            )
        )
    }

    suspend fun removeItem(listId: Long, gameId: Long) {
        dao.deleteItem(listId, gameId)
    }

    fun observeOwned(userId: Long): Flow<List<OwnedGame>> = dao.observeOwned(userId).map { rows ->
        rows.map { OwnedGame(it.gameId, it.title, it.coverUrl) }
    }

    fun observeCommunity(): Flow<List<CommunityTier>> = dao.observeCommunity().map { rows ->
        rows.map {
            CommunityTier(
                id = it.id,
                name = it.name,
                authorId = it.userId,
                authorName = it.authorName,
                createdAt = it.createdAt,
                itemCount = it.itemCount
            )
        }
    }

    suspend fun copy(userId: Long, sourceId: Long): Long? {
        val source = dao.getList(sourceId) ?: return null
        val name = source.name.trim().ifBlank { return null }
        val id = create(userId, name)
        dao.items(sourceId).forEach { item ->
            dao.upsertItem(item.copy(tierListId = id))
        }
        return id
    }
}

class DealRepository(
    private val api: CheapSharkApi,
    private val prices: PriceDao
) {
    private val storeNames = ConcurrentHashMap<String, String>()
    private var storesLoaded = false
    private val quoteCache = ConcurrentHashMap<String, CachedQuote>()
    private val saleCache = ConcurrentHashMap<Long, CachedSale>()

    fun observeHistory(gameId: Long): Flow<List<PriceSnapshot>> {
        return prices.observeRecent(gameId).map { rows ->
            rows.map { PriceSnapshot(it.storeName, it.priceUsd, it.fetchedAt) }
        }
    }

    suspend fun hotDeals(): Outcome<HotDeals> = runLoad {
        ensureStores()
        val freeResult = runCatching {
            api.deals(pageSize = 30, upperPrice = 0).mapNotNull { it.toItem() }
        }
        val cutResult = runCatching {
            api.deals(pageSize = 40, lowerPrice = 1).mapNotNull { it.toItem() }
        }
        if (freeResult.isFailure && cutResult.isFailure) {
            throw freeResult.exceptionOrNull() ?: IllegalStateException("deals")
        }
        val free = freeResult.getOrDefault(emptyList())
        val cuts = cutResult.getOrDefault(emptyList())
        HotDeals(
            free = free.filter { it.salePriceUsd <= 0.0 }.deduped().take(20),
            cuts = cuts.filter { it.salePriceUsd > 0.0 && it.savingsPercent >= 50.0 }.deduped().take(20)
        )
    }

    suspend fun saleFor(game: OwnedGame): SaleHit? {
        val now = System.currentTimeMillis()
        val cached = saleCache[game.gameId]
        if (cached != null && now - cached.at < THIRTY_MINUTES) return cached.hit
        ensureStores()
        val appId = SampleCatalog.steamAppId(game.gameId)
        val offers = if (appId != null) {
            api.deals(pageSize = 15, sortBy = "Savings", onSale = 1, steamAppID = appId)
                .mapNotNull { it.toOffer() }
        } else {
            quoteFor(game.title, game.gameId)?.offers.orEmpty().map { offer ->
                SaleOffer(
                    storeName = offer.storeName,
                    salePriceUsd = offer.priceUsd,
                    normalPriceUsd = offer.retailUsd ?: offer.priceUsd,
                    savingsPercent = offer.savingsPercent ?: 0.0
                )
            }
        }
        val best = bestPromotion(offers)
        val ever = if (best != null) {
            runCatching { quoteFor(game.title, game.gameId)?.cheapestEverUsd }.getOrNull()
        } else {
            null
        }
        val hit = best?.let {
            SaleHit(
                gameId = game.gameId,
                title = game.title,
                coverUrl = game.coverUrl,
                storeName = it.storeName,
                salePriceUsd = it.salePriceUsd,
                normalPriceUsd = it.normalPriceUsd,
                savingsPercent = promotionPercent(it),
                cheapestEverUsd = ever
            )
        }
        saleCache[game.gameId] = CachedSale(hit, now)
        return hit
    }

    suspend fun quoteFor(title: String, libraryGameId: Long?): PriceQuote? {
        ensureStores()
        val key = normalizeTitle(title)
        if (key.isBlank()) return null
        val cached = quoteCache[key]
        val quote = if (cached != null) {
            cached.quote
        } else {
            val fresh = fetchQuote(title)
            quoteCache[key] = CachedQuote(fresh)
            fresh
        }
        if (quote != null && libraryGameId != null) {
            remember(libraryGameId, quote)
        }
        return quote
    }

    private suspend fun fetchQuote(title: String): PriceQuote? {
        val found = api.searchGames(title = title, limit = 20)
        val candidates = found.mapNotNull { dto ->
            val id = dto.gameID ?: return@mapNotNull null
            val name = dto.external ?: return@mapNotNull null
            TitleCandidate(id, name)
        }
        val match = bestTitleMatch(title, candidates) ?: return null
        val lookup = api.game(match.id)
        val offers = lookup.deals.orEmpty().mapNotNull { deal ->
            val dealId = deal.dealID ?: return@mapNotNull null
            val price = deal.price?.toDoubleOrNull() ?: return@mapNotNull null
            StoreOffer(
                storeName = storeName(deal.storeID),
                priceUsd = price,
                retailUsd = deal.retailPrice?.toDoubleOrNull(),
                savingsPercent = deal.savings?.toDoubleOrNull(),
                dealId = dealId
            )
        }.sortedBy { it.priceUsd }
        val ever = lookup.cheapestPriceEver
        return PriceQuote(
            matchedTitle = lookup.info?.title ?: match.title,
            cheapSharkGameId = match.id,
            cheapestEverUsd = ever?.price?.toDoubleOrNull(),
            cheapestEverEpochSec = ever?.date?.toLong()?.takeIf { it > 0L },
            offers = offers
        )
    }

    private suspend fun remember(gameId: Long, quote: PriceQuote) {
        val now = System.currentTimeMillis()
        for (offer in quote.offers) {
            val last = prices.latest(gameId, offer.storeName)
            if (last != null && samePrice(last.priceUsd, offer.priceUsd) && now - last.fetchedAt < TWELVE_HOURS) {
                continue
            }
            prices.insert(
                PriceSnapshotEntity(
                    gameId = gameId,
                    storeName = offer.storeName,
                    priceUsd = offer.priceUsd,
                    fetchedAt = now
                )
            )
        }
        prices.trim(gameId)
    }

    private suspend fun ensureStores() {
        if (storesLoaded) return
        val loaded = runCatching {
            api.stores().mapNotNull { store ->
                val id = store.storeID ?: return@mapNotNull null
                val name = store.storeName ?: return@mapNotNull null
                if (store.isActive == 0) return@mapNotNull null
                id to name
            }.toMap()
        }.getOrDefault(emptyMap())
        if (loaded.isNotEmpty()) {
            storeNames.clear()
            storeNames.putAll(loaded)
        } else if (storeNames.isEmpty()) {
            storeNames.putAll(FALLBACK_STORES)
        }
        storesLoaded = true
    }

    private fun storeName(id: String?): String {
        if (id == null) return "Sklep"
        return storeNames[id] ?: FALLBACK_STORES[id] ?: "Sklep $id"
    }

    private fun CheapDealDto.toOffer(): SaleOffer? {
        val sale = salePrice?.toDoubleOrNull() ?: return null
        val normal = normalPrice?.toDoubleOrNull() ?: sale
        return SaleOffer(
            storeName = storeName(storeID),
            salePriceUsd = sale,
            normalPriceUsd = normal,
            savingsPercent = savings?.toDoubleOrNull() ?: 0.0
        )
    }

    private fun CheapDealDto.toItem(): DealItem? {
        val id = dealID ?: return null
        val safeTitle = title?.takeIf { it.isNotBlank() } ?: return null
        if (isJunkTitle(safeTitle)) return null
        val sale = salePrice?.toDoubleOrNull() ?: return null
        val normal = normalPrice?.toDoubleOrNull() ?: sale
        val steam = steamRatingPercent?.toDoubleOrNull() ?: 0.0
        if (steam in 1.0..49.0) return null
        return DealItem(
            dealId = id,
            title = safeTitle,
            storeName = storeName(storeID),
            salePriceUsd = sale,
            normalPriceUsd = normal,
            savingsPercent = savings?.toDoubleOrNull() ?: 0.0,
            thumbUrl = thumb?.takeIf { it.isNotBlank() },
            metacritic = metacriticScore?.toIntOrNull()?.takeIf { it > 0 }
        )
    }

    private data class CachedQuote(val quote: PriceQuote?)

    private data class CachedSale(val hit: SaleHit?, val at: Long)

    companion object {
        private const val TWELVE_HOURS = 12L * 60L * 60L * 1000L
        private const val THIRTY_MINUTES = 30L * 60L * 1000L

        private fun isJunkTitle(title: String): Boolean {
            val value = title.lowercase()
            return value.contains("soundtrack") || value.contains("season pass") || value.contains(" demo")
        }

        private fun List<DealItem>.deduped(): List<DealItem> {
            return groupBy { normalizeTitle(it.title) }
                .values
                .mapNotNull { group -> group.maxByOrNull { it.savingsPercent } }
                .sortedByDescending { it.savingsPercent }
        }

        private val FALLBACK_STORES = mapOf(
            "1" to "Steam",
            "2" to "GamersGate",
            "3" to "GreenManGaming",
            "4" to "Amazon",
            "5" to "GameStop",
            "6" to "Direct2Drive",
            "7" to "GOG",
            "8" to "Origin",
            "9" to "Get Games",
            "10" to "Shiny Loot",
            "11" to "Humble Store",
            "12" to "Desura",
            "13" to "Uplay",
            "14" to "IndieGameStand",
            "15" to "Fanatical",
            "16" to "Gamesrocket",
            "17" to "Games Republic",
            "18" to "SilaGames",
            "19" to "Playfield",
            "20" to "ImperialGames",
            "21" to "WinGameStore",
            "22" to "FunStockDigital",
            "23" to "GameBillet",
            "24" to "Voidu",
            "25" to "Epic Games Store",
            "26" to "Razer Game Store",
            "27" to "Gamesplanet",
            "28" to "Gamesload",
            "29" to "2Game",
            "30" to "IndieGala",
            "31" to "Blizzard Shop",
            "32" to "AllYouPlay",
            "33" to "DLGamer",
            "34" to "Noctre",
            "35" to "DreamGame"
        )
    }
}

data class HotDeals(
    val free: List<DealItem>,
    val cuts: List<DealItem>
)
