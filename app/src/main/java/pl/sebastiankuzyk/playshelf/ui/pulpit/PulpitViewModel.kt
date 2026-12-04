package pl.sebastiankuzyk.playshelf.ui.pulpit

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pl.sebastiankuzyk.playshelf.AppContainer
import pl.sebastiankuzyk.playshelf.data.repository.GameRepository
import pl.sebastiankuzyk.playshelf.data.repository.LibraryRepository
import pl.sebastiankuzyk.playshelf.data.sample.SampleCatalog
import pl.sebastiankuzyk.playshelf.domain.CatalogShelf
import pl.sebastiankuzyk.playshelf.domain.GameStatus
import pl.sebastiankuzyk.playshelf.domain.GameSummary
import pl.sebastiankuzyk.playshelf.domain.LibraryEntry
import pl.sebastiankuzyk.playshelf.domain.Outcome
import pl.sebastiankuzyk.playshelf.domain.PulpitFilter
import pl.sebastiankuzyk.playshelf.domain.PulpitStats
import pl.sebastiankuzyk.playshelf.domain.genreChoices
import pl.sebastiankuzyk.playshelf.domain.latestCompleted
import pl.sebastiankuzyk.playshelf.domain.matches
import pl.sebastiankuzyk.playshelf.domain.orderedPlatforms
import pl.sebastiankuzyk.playshelf.domain.pulpitStats
import pl.sebastiankuzyk.playshelf.domain.releaseYear
import pl.sebastiankuzyk.playshelf.domain.yearChoices
import java.time.Year

data class PulpitUi(
    val loadingCatalog: Boolean = true,
    val sample: Boolean = false,
    val enriching: Boolean = false,
    val playingAll: Int = 0,
    val playing: List<LibraryEntry> = emptyList(),
    val wishlistAll: Int = 0,
    val wishlist: List<LibraryEntry> = emptyList(),
    val upNext: List<LibraryEntry> = emptyList(),
    val stats: PulpitStats = PulpitStats(0, 0, 0),
    val historyAll: Int = 0,
    val latest: LibraryEntry? = null,
    val recommendationsAll: Int = 0,
    val recommendations: List<GameSummary> = emptyList(),
    val premieresAll: Int = 0,
    val premieres: List<GameSummary> = emptyList(),
    val genres: List<String> = emptyList(),
    val years: List<String> = emptyList(),
    val platforms: List<String> = emptyList(),
    val filter: PulpitFilter = PulpitFilter()
)

private sealed interface ShelfCatalog {
    data object Loading : ShelfCatalog
    data class Ready(
        val recommendations: List<GameSummary>,
        val premieres: List<GameSummary>,
        val sample: Boolean
    ) : ShelfCatalog
}

class PulpitViewModel(
    private val games: GameRepository,
    private val library: LibraryRepository,
    private val userId: Long
) : ViewModel() {
    private val catalog = MutableStateFlow<ShelfCatalog>(ShelfCatalog.Loading)
    private val extras = MutableStateFlow<Map<Long, GameSummary>>(emptyMap())
    private val filter = MutableStateFlow(PulpitFilter())
    private val enriching = MutableStateFlow(false)
    private val scores = MutableStateFlow<Map<Long, Int>>(emptyMap())
    private val seen = mutableSetOf<Long>()
    private val scored = mutableSetOf<Long>()
    private var inflight = 0

    private val shelfFlow = combine(
        library.observeAll(userId),
        catalog,
        extras,
        filter,
        enriching
    ) { entries, shelf, known, active, busy ->
        val playingSource = entries.filter { it.status == GameStatus.PLAYING }
        val nextSource = entries.filter { it.upNext }
        val wishlistSource = entries.filter { it.status == GameStatus.WISHLIST }
        val completedSource = entries.filter { it.status == GameStatus.COMPLETED }
        val visibleEntries = entries.filter { it.matches(active) }
        val (recommendations, premieres, sample) = when (shelf) {
            ShelfCatalog.Loading -> Triple(emptyList<GameSummary>(), emptyList(), false)
            is ShelfCatalog.Ready -> Triple(shelf.recommendations, shelf.premieres, shelf.sample)
        }
        val owned = entries.map { it.gameId }.toSet()
        val recommended = recommendations
            .filter { it.id !in owned }
            .map { it.withExtra(known[it.id]) }
        val upcoming = premieres.map { it.withExtra(known[it.id]) }
        val recommendedVisible = recommended.filter { it.matches(active) }
        val upcomingVisible = upcoming.filter { it.matches(active) }
        val genrePool = entries.flatMap { it.genres } + recommended.flatMap { it.genres } + upcoming.flatMap { it.genres }
        val yearPool = (entries.mapNotNull { releaseYear(it.released) } +
            recommended.mapNotNull { releaseYear(it.released) } +
            upcoming.mapNotNull { releaseYear(it.released) })
        val platformPool = entries.flatMap { it.platforms } + recommended.flatMap { it.platforms } + upcoming.flatMap { it.platforms }
        PulpitUi(
            loadingCatalog = shelf is ShelfCatalog.Loading,
            sample = sample,
            enriching = busy,
            playingAll = playingSource.size,
            playing = playingSource.filter { it.matches(active) },
            wishlistAll = wishlistSource.size,
            wishlist = wishlistSource.filter { it.matches(active) },
            upNext = nextSource.filter { it.matches(active) },
            stats = pulpitStats(visibleEntries, System.currentTimeMillis()),
            historyAll = completedSource.size,
            latest = latestCompleted(completedSource.filter { it.matches(active) }),
            recommendationsAll = recommended.size,
            recommendations = recommendedVisible.take(16),
            premieresAll = upcoming.size,
            premieres = upcomingVisible.take(16),
            genres = genreChoices(genrePool),
            years = yearChoices(yearPool, Year.now().value),
            platforms = orderedPlatforms(platformPool),
            filter = active
        )
    }

    val ui: StateFlow<PulpitUi> = combine(shelfFlow, scores) { base, scoreMap ->
        if (scoreMap.isEmpty()) {
            base
        } else {
            base.copy(
                recommendations = base.recommendations.map { game ->
                    val percent = scoreMap[game.id] ?: return@map game
                    if (game.playerPercent == percent) game else game.copy(playerPercent = percent)
                }
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PulpitUi())

    init {
        refresh()
        viewModelScope.launch {
            combine(library.observeAll(userId), catalog) { entries, shelf ->
                buildList {
                    entries.filter {
                        it.status == GameStatus.PLAYING ||
                            it.status == GameStatus.WISHLIST ||
                            it.status == GameStatus.COMPLETED
                    }
                        .filter { it.gameId > 0 && (it.genres.isEmpty() || it.released.isNullOrBlank()) }
                        .take(8)
                        .forEach { add(it.gameId) }
                    if (shelf is ShelfCatalog.Ready && !shelf.sample) {
                        addAll(shelf.recommendations.take(6).map { it.id })
                        addAll(shelf.premieres.take(6).map { it.id })
                    }
                }.filter { it > 0 }.distinct()
            }.distinctUntilChanged().collect { enrich(it) }
        }
        viewModelScope.launch {
            catalog.collect { shelf ->
                if (shelf is ShelfCatalog.Ready) {
                    loadScores(shelf.recommendations.map { it.id })
                }
            }
        }
    }

    fun refresh() {
        viewModelScope.launch {
            catalog.value = ShelfCatalog.Loading
            when (val result = games.discover()) {
                is Outcome.Ok -> {
                    val sample = result.value.all { it.shelf == CatalogShelf.Sample }
                    if (sample) {
                        val fallback = sampleShelves()
                        catalog.value = ShelfCatalog.Ready(fallback.first, fallback.second, sample = true)
                    } else {
                        val rows = result.value.associateBy { it.shelf }
                        val recommendations = (
                            rows[CatalogShelf.Popular]?.games.orEmpty() +
                                rows[CatalogShelf.Fresh]?.games.orEmpty() +
                                rows[CatalogShelf.TopRated]?.games.orEmpty()
                            ).distinctBy { it.id }
                        val premieres = rows[CatalogShelf.Upcoming]?.games.orEmpty().distinctBy { it.id }
                        catalog.value = ShelfCatalog.Ready(recommendations, premieres, sample = false)
                    }
                }
                is Outcome.Err -> {
                    val fallback = sampleShelves()
                    catalog.value = ShelfCatalog.Ready(fallback.first, fallback.second, sample = true)
                }
            }
        }
    }

    fun updateFilter(next: PulpitFilter) {
        filter.value = next
    }

    fun clearFilter() {
        filter.value = PulpitFilter()
    }

    fun complete(entry: LibraryEntry) {
        viewModelScope.launch { library.setStatus(userId, entry.toSummary(), GameStatus.COMPLETED) }
    }

    fun start(entry: LibraryEntry) {
        viewModelScope.launch { library.setStatus(userId, entry.toSummary(), GameStatus.PLAYING) }
    }

    fun saveReview(entry: LibraryEntry, rating: Int, text: String, spoiler: Boolean) {
        viewModelScope.launch {
            library.saveReview(userId, entry.toSummary(), rating.takeIf { it in 1..10 }, text, spoiler)
        }
    }

    private fun loadScores(ids: List<Long>) {
        val todo = ids.filter { it !in scored && SampleCatalog.steamAppId(it) != null }.distinct().take(24)
        if (todo.isEmpty()) return
        scored += todo
        viewModelScope.launch {
            todo.chunked(3).forEach { chunk ->
                coroutineScope {
                    chunk.map { id ->
                        async { id to games.playerScore(id) }
                    }.awaitAll().forEach { (id, percent) ->
                        if (percent != null) scores.update { it + (id to percent) }
                    }
                }
            }
        }
    }

    private fun enrich(ids: List<Long>) {
        val todo = ids.filter { it !in seen }
        if (todo.isEmpty()) return
        seen += todo
        viewModelScope.launch {
            inflight += 1
            enriching.value = true
            try {
                todo.chunked(3).forEach { chunk ->
                    coroutineScope {
                        chunk.map { id ->
                            async {
                                when (val result = games.details(id)) {
                                    is Outcome.Ok -> result.value.summary
                                    is Outcome.Err -> null
                                }
                            }
                        }.awaitAll().filterNotNull().forEach { summary ->
                            library.refreshMetadata(userId, summary)
                            extras.update { it + (summary.id to summary) }
                        }
                    }
                }
            } finally {
                inflight -= 1
                enriching.value = inflight > 0
            }
        }
    }

    companion object {
        fun factory(container: AppContainer, userId: Long): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return PulpitViewModel(container.games, container.library, userId) as T
                }
            }
    }
}

private fun sampleShelves(): Pair<List<GameSummary>, List<GameSummary>> {
    val sorted = SampleCatalog.summaries().sortedByDescending { it.released.orEmpty() }
    val premieres = sorted.take(4)
    val recommendations = sorted.drop(4).ifEmpty { sorted }
    return recommendations to premieres
}

private fun GameSummary.withExtra(extra: GameSummary?): GameSummary {
    if (extra == null) return this
    return copy(
        released = extra.released ?: released,
        rating = extra.rating ?: rating,
        metacritic = extra.metacritic ?: metacritic,
        platforms = extra.platforms.ifEmpty { platforms },
        genres = extra.genres.ifEmpty { genres },
        coverUrl = coverUrl ?: extra.coverUrl
    )
}
