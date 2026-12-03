package pl.sebastiankuzyk.playshelf.data.repository

import pl.sebastiankuzyk.playshelf.data.remote.SteamApi
import pl.sebastiankuzyk.playshelf.data.remote.SteamAppData
import pl.sebastiankuzyk.playshelf.data.remote.SteamFeaturedItem
import pl.sebastiankuzyk.playshelf.data.remote.SteamFeaturedList
import pl.sebastiankuzyk.playshelf.data.remote.SteamSearchItem
import pl.sebastiankuzyk.playshelf.data.runLoad
import pl.sebastiankuzyk.playshelf.data.toLoadError
import pl.sebastiankuzyk.playshelf.data.sample.SampleCatalog
import pl.sebastiankuzyk.playshelf.domain.CatalogShelf
import pl.sebastiankuzyk.playshelf.domain.DiscoverRow
import pl.sebastiankuzyk.playshelf.domain.GameDetails
import pl.sebastiankuzyk.playshelf.domain.GameSummary
import pl.sebastiankuzyk.playshelf.domain.LoadError
import pl.sebastiankuzyk.playshelf.domain.Outcome
import pl.sebastiankuzyk.playshelf.domain.stripHtml
import pl.sebastiankuzyk.playshelf.domain.recommendPercent
import pl.sebastiankuzyk.playshelf.domain.translateGenre

class GameRepository(private val api: SteamApi) {
    suspend fun discover(): Outcome<List<DiscoverRow>> = runLoad {
        val featured = api.featured()
        val rows = listOf(
            DiscoverRow(CatalogShelf.Popular, featured.topSellers.toSummaries()),
            DiscoverRow(CatalogShelf.Sale, featured.specials.toSummaries()),
            DiscoverRow(CatalogShelf.Fresh, featured.newReleases.toSummaries()),
            DiscoverRow(CatalogShelf.Upcoming, featured.comingSoon.toSummaries())
        ).filter { it.games.isNotEmpty() }
        if (rows.isEmpty()) {
            listOf(DiscoverRow(CatalogShelf.Sample, SampleCatalog.summaries()))
        } else {
            rows
        }
    }

    suspend fun search(query: String): Outcome<List<GameSummary>> {
        val trimmed = query.trim()
        if (trimmed.length < 2) return Outcome.Ok(emptyList())
        return runLoad {
            api.search(term = trimmed).items.orEmpty()
                .mapNotNull { it.toSummary() }
                .distinctBy { it.id }
                .take(20)
        }
    }

    suspend fun details(id: Long): Outcome<GameDetails> {
        if (id < 0) {
            val sample = SampleCatalog.details(id)
            return if (sample != null) Outcome.Ok(sample) else Outcome.Err(LoadError.NotFound)
        }
        val envelope = try {
            api.details(id)[id.toString()]
        } catch (cancelled: kotlinx.coroutines.CancellationException) {
            throw cancelled
        } catch (error: Throwable) {
            return Outcome.Err(error.toLoadError())
        }
        val data = envelope?.data
        if (envelope?.success != true || data == null) return Outcome.Err(LoadError.NotFound)
        return runLoad { data.toDetails(id) }
    }

    suspend fun playerScore(id: Long): Int? {
        val appId = SampleCatalog.steamAppId(id) ?: return null
        return try {
            val summary = api.hover(appId).reviewSummary ?: return null
            recommendPercent(summary.positive ?: 0, summary.negative ?: 0)
        } catch (cancelled: kotlinx.coroutines.CancellationException) {
            throw cancelled
        } catch (_: Throwable) {
            null
        }
    }
}

private fun SteamFeaturedList?.toSummaries(): List<GameSummary> {
    val games = this?.items.orEmpty().mapNotNull { it.toSummary() }.distinctBy { it.id }
    return games.withoutAddons().take(18)
}

private fun List<GameSummary>.withoutAddons(): List<GameSummary> {
    val names = map { it.title.lowercase() }
    return filter { game ->
        val name = game.title.lowercase()
        names.none { other -> other.length >= 4 && other != name && name.startsWith("$other ") }
    }
}

private fun SteamFeaturedItem.toSummary(): GameSummary? {
    val appId = id ?: return null
    if (type != null && type != 0) return null
    val title = name?.takeIf { it.isNotBlank() } ?: return null
    if (isJunkTitle(title)) return null
    val image = largeCapsule ?: headerImage ?: smallCapsule
    return GameSummary(
        id = appId,
        title = title,
        coverUrl = image,
        released = null,
        rating = null,
        metacritic = null,
        platforms = emptyList(),
        genres = emptyList()
    )
}

private fun SteamSearchItem.toSummary(): GameSummary? {
    if (type != null && type != "app") return null
    val appId = id ?: return null
    val title = name?.takeIf { it.isNotBlank() } ?: return null
    if (isJunkTitle(title)) return null
    return GameSummary(
        id = appId,
        title = title,
        coverUrl = tinyImage,
        released = null,
        rating = null,
        metacritic = metascore?.toIntOrNull()?.takeIf { it in 1..100 },
        platforms = emptyList(),
        genres = emptyList()
    )
}

private fun SteamAppData.toDetails(appId: Long): GameDetails {
    val title = name?.takeIf { it.isNotBlank() } ?: "Gra $appId"
    val genres = genres.orEmpty().mapNotNull { named ->
        named.description?.takeIf { it.isNotBlank() }?.let(::translateGenre)?.takeIf { it.isNotBlank() }
    }
    val platforms = buildList {
        if (platforms?.windows == true) add("PC")
        if (platforms?.mac == true) add("Mac")
        if (platforms?.linux == true) add("Linux")
    }
    val shots = screenshots.orEmpty().mapNotNull { it.pathFull?.takeIf { url -> url.isNotBlank() } }.take(8)
    val blurb = shortDescription?.let(::stripHtml)?.ifBlank { null }
    return GameDetails(
        summary = GameSummary(
            id = appId,
            title = title,
            coverUrl = headerImage,
            released = releaseDate?.date?.takeIf { it.isNotBlank() },
            rating = null,
            metacritic = metacritic?.score?.takeIf { it in 1..100 },
            platforms = platforms,
            genres = genres
        ),
        description = blurb,
        screenshots = shots,
        developers = developers.orEmpty().filter { it.isNotBlank() },
        similar = emptyList(),
        playtimeHours = null,
        partial = false
    )
}

private fun isJunkTitle(title: String): Boolean {
    val value = title.lowercase()
    if (value.contains("soundtrack") || value.contains("sound track") || value.contains("season pass") || value.contains("artbook")) {
        return true
    }
    val words = value.split(Regex("[^\\p{L}\\p{N}]+")).filter { it.isNotEmpty() }
    return words.any { it == "demo" || it == "dlc" }
}
