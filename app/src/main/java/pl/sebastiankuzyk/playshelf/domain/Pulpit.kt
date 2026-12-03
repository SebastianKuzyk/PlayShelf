package pl.sebastiankuzyk.playshelf.domain

import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId
import kotlin.math.roundToInt

data class PulpitFilter(
    val genres: Set<String> = emptySet(),
    val platforms: Set<String> = emptySet(),
    val years: Set<String> = emptySet(),
    val minScore: Int? = null
) {
    val restrictsLists: Boolean
        get() = genres.isNotEmpty() || platforms.isNotEmpty() || years.isNotEmpty() || minScore != null

    val restrictsOffers: Boolean
        get() = genres.isNotEmpty() || platforms.isNotEmpty() || years.isNotEmpty()
}

data class PulpitStats(
    val playedThisMonth: Int,
    val startedThisMonth: Int,
    val completedThisYear: Int
)

fun encodeTags(values: List<String>): String? {
    val joined = values.map { it.trim() }.filter { it.isNotEmpty() }.distinct().joinToString("|")
    return joined.ifBlank { null }
}

fun decodeTags(stored: String?): List<String> {
    if (stored.isNullOrBlank()) return emptyList()
    return stored.split('|').map { it.trim() }.filter { it.isNotEmpty() }
}

fun recommendPercent(positive: Int, negative: Int): Int? {
    if (positive < 0 || negative < 0) return null
    val total = positive.toLong() + negative.toLong()
    if (total == 0L) return null
    return ((positive * 100.0) / total).roundToInt()
}

fun scoreOutOfTen(userRating: Int?, metacritic: Int?, starsOutOfFive: Double?): Int? {
    if (userRating != null && userRating in 1..10) return userRating
    if (metacritic != null && metacritic in 1..100) {
        return (metacritic / 10.0).roundToInt().coerceIn(1, 10)
    }
    if (starsOutOfFive != null && starsOutOfFive > 0.0) {
        val scaled = if (starsOutOfFive <= 5.0) starsOutOfFive * 2.0 else starsOutOfFive
        return scaled.roundToInt().coerceIn(1, 10)
    }
    return null
}

fun matchesShelf(
    genres: List<String>,
    platforms: List<String>,
    released: String?,
    score: Int?,
    filter: PulpitFilter
): Boolean {
    if (filter.genres.isNotEmpty() && genres.none { it in filter.genres }) return false
    if (filter.platforms.isNotEmpty() && platforms.none { it in filter.platforms }) return false
    if (filter.years.isNotEmpty()) {
        val year = releaseYear(released) ?: return false
        if (year !in filter.years) return false
    }
    val minimum = filter.minScore
    if (minimum != null) {
        val value = score ?: return false
        if (value < minimum) return false
    }
    return true
}

fun LibraryEntry.matches(filter: PulpitFilter): Boolean = matchesShelf(
    genres = genres,
    platforms = platforms,
    released = released,
    score = scoreOutOfTen(userRating, metacritic, null),
    filter = filter
)

fun GameSummary.matches(filter: PulpitFilter): Boolean = matchesShelf(
    genres = genres,
    platforms = platforms,
    released = released,
    score = scoreOutOfTen(null, metacritic, rating),
    filter = filter
)

fun fitsMinScore(metacritic: Int?, minScore: Int?): Boolean {
    if (minScore == null) return true
    val score = metacritic ?: return false
    return score >= minScore * 10
}

fun pulpitStats(
    entries: List<LibraryEntry>,
    nowMillis: Long,
    zone: ZoneId = ZoneId.systemDefault()
): PulpitStats {
    val now = Instant.ofEpochMilli(nowMillis).atZone(zone)
    val month = YearMonth.from(now)
    val year = now.year
    fun inMonth(stamp: Long?): Boolean {
        if (stamp == null) return false
        return YearMonth.from(Instant.ofEpochMilli(stamp).atZone(zone)) == month
    }
    fun inYear(stamp: Long?): Boolean {
        if (stamp == null) return false
        return Instant.ofEpochMilli(stamp).atZone(zone).year == year
    }
    val played = entries.count { entry ->
        when (entry.status) {
            GameStatus.PLAYING -> true
            GameStatus.COMPLETED -> inMonth(entry.completedAt) || inMonth(entry.startedAt)
            else -> false
        }
    }
    val started = entries.count { inMonth(it.startedAt) }
    val completed = entries.count { it.status == GameStatus.COMPLETED && inYear(it.completedAt) }
    return PulpitStats(played, started, completed)
}

fun latestCompleted(entries: List<LibraryEntry>): LibraryEntry? {
    return entries
        .filter { it.status == GameStatus.COMPLETED }
        .maxWithOrNull(compareBy<LibraryEntry> { it.completedAt ?: 0L }.thenBy { it.updatedAt })
}

fun hasReview(entry: LibraryEntry): Boolean = entry.userRating != null

fun polishCount(count: Int, one: String, few: String, many: String): String {
    val form = when {
        count == 1 -> one
        count % 10 in 2..4 && count % 100 !in 12..14 -> few
        else -> many
    }
    return "$count $form"
}

private val platformRank = listOf("PC", "Mac", "Linux", "PlayStation", "Xbox", "Switch", "Mobile")

fun orderedPlatforms(found: Collection<String>): List<String> {
    val source = if (found.isEmpty()) listOf("PC", "Mac", "Linux") else found
    val rank = platformRank.withIndex().associate { it.value to it.index }
    return source.distinct().sortedBy { rank[it] ?: 100 }
}

fun yearChoices(found: Collection<String>, nowYear: Int): List<String> {
    val recent = (0..6).map { (nowYear - it).toString() }
    return (found + recent).filter { it.length == 4 && it.all(Char::isDigit) }.distinct().sortedDescending()
}

val pulpitGenres = listOf(
    "Akcja",
    "Przygodowa",
    "RPG",
    "Strzelanka",
    "Strategia",
    "Symulacja",
    "Indie",
    "Platformowa"
)

fun genreChoices(found: Collection<String>): List<String> = (found + pulpitGenres).distinct().sorted()
