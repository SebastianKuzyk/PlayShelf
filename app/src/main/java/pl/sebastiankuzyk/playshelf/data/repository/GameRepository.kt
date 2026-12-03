package pl.sebastiankuzyk.playshelf.data.repository

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.supervisorScope
import pl.sebastiankuzyk.playshelf.data.remote.RawgApi
import pl.sebastiankuzyk.playshelf.data.remote.RawgGameDto
import pl.sebastiankuzyk.playshelf.data.runLoad
import pl.sebastiankuzyk.playshelf.data.sample.SampleCatalog
import pl.sebastiankuzyk.playshelf.domain.CatalogShelf
import pl.sebastiankuzyk.playshelf.domain.DiscoverRow
import pl.sebastiankuzyk.playshelf.domain.GameDetails
import pl.sebastiankuzyk.playshelf.domain.GameSummary
import pl.sebastiankuzyk.playshelf.domain.LoadError
import pl.sebastiankuzyk.playshelf.domain.Outcome
import pl.sebastiankuzyk.playshelf.domain.stripHtml
import pl.sebastiankuzyk.playshelf.domain.translateGenre
import java.time.LocalDate

class GameRepository(
    private val api: RawgApi,
    private val apiKey: String
) {
    val hasKey: Boolean = apiKey.isNotBlank()

    suspend fun discover(): Outcome<List<DiscoverRow>> {
        if (!hasKey) {
            return Outcome.Ok(listOf(DiscoverRow(CatalogShelf.Sample, SampleCatalog.summaries())))
        }
        return runLoad {
            val today = LocalDate.now()
            supervisorScope {
                val popular = async { row(CatalogShelf.Popular, ordering = "-added") }
                val top = async {
                    row(
                        CatalogShelf.TopRated,
                        ordering = "-metacritic",
                        dates = "${today.minusYears(8)},$today",
                        metacritic = "80,100"
                    )
                }
                val fresh = async {
                    row(
                        CatalogShelf.Fresh,
                        ordering = "-released",
                        dates = "${today.minusMonths(8)},$today"
                    )
                }
                val upcoming = async {
                    row(
                        CatalogShelf.Upcoming,
                        ordering = "released",
                        dates = "${today.plusDays(1)},${today.plusYears(1)}"
                    )
                }
                val results = listOf(popular, top, fresh, upcoming).map { deferred ->
                    try {
                        Result.success(deferred.await())
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (error: Throwable) {
                        Result.failure(error)
                    }
                }
                val rows = results.mapNotNull { it.getOrNull() }.filter { it.games.isNotEmpty() }
                if (rows.isEmpty()) {
                    val failure = results.firstNotNullOfOrNull { it.exceptionOrNull() }
                    if (failure != null) throw failure
                }
                rows
            }
        }
    }

    suspend fun search(query: String): Outcome<List<GameSummary>> {
        val trimmed = query.trim()
        if (!hasKey) return Outcome.Ok(SampleCatalog.search(trimmed))
        if (trimmed.length < 2) return Outcome.Ok(emptyList())
        return runLoad {
            api.games(key = apiKey, search = trimmed, pageSize = 20)
                .results
                .orEmpty()
                .mapNotNull { it.toSummary() }
        }
    }

    suspend fun details(id: Long): Outcome<GameDetails> {
        if (id < 0) {
            val sample = SampleCatalog.details(id)
            return if (sample != null) Outcome.Ok(sample) else Outcome.Err(LoadError.NotFound)
        }
        if (!hasKey) return Outcome.Err(LoadError.RawgMissing)
        return runLoad {
            val game = api.game(id, apiKey)
            val shots = runCatching {
                api.screenshots(id, apiKey).results.orEmpty().mapNotNull { it.image }
            }.getOrDefault(emptyList())
            val similar = runCatching {
                api.suggested(id, apiKey, pageSize = 8).results.orEmpty().mapNotNull { it.toSummary() }
            }.getOrDefault(emptyList())
            game.toDetails(shots, similar) ?: throw IllegalStateException("empty game")
        }
    }

    private suspend fun row(
        shelf: CatalogShelf,
        ordering: String,
        dates: String? = null,
        metacritic: String? = null
    ): DiscoverRow {
        val games = api.games(
            key = apiKey,
            pageSize = 20,
            ordering = ordering,
            dates = dates,
            metacritic = metacritic
        ).results.orEmpty().mapNotNull { it.toSummary() }.distinctBy { it.id }
        return DiscoverRow(shelf, games)
    }
}

private fun RawgGameDto.toSummary(): GameSummary? {
    val safeId = id ?: return null
    val safeTitle = name?.takeIf { it.isNotBlank() } ?: return null
    return GameSummary(
        id = safeId,
        title = safeTitle,
        coverUrl = backgroundImage?.takeIf { it.isNotBlank() },
        released = released?.takeIf { it.isNotBlank() },
        rating = rating?.takeIf { it > 0.0 },
        metacritic = metacritic?.takeIf { it > 0 },
        platforms = platforms.orEmpty().mapNotNull { it.platform?.name }.distinct(),
        genres = genres.orEmpty().mapNotNull { it.name?.let(::translateGenre) }.distinct()
    )
}

private fun RawgGameDto.toDetails(screenshots: List<String>, similar: List<GameSummary>): GameDetails? {
    val summary = toSummary() ?: return null
    val text = descriptionRaw?.trim()?.takeIf { it.isNotEmpty() }
        ?: description?.let(::stripHtml)?.takeIf { it.isNotEmpty() }
    return GameDetails(
        summary = summary,
        description = text,
        screenshots = screenshots.filter { it.isNotBlank() }.distinct().take(8),
        developers = developers.orEmpty().mapNotNull { it.name }.distinct(),
        similar = similar.filter { it.id != summary.id }.take(8),
        playtimeHours = playtime?.takeIf { it > 0 },
        partial = false
    )
}
