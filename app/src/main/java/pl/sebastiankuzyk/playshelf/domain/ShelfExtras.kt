package pl.sebastiankuzyk.playshelf.domain

import com.google.gson.Gson
import java.time.Instant
import java.time.ZoneId
import kotlin.math.abs

const val UP_NEXT_CAP = 5
const val FAVORITE_CAP = 5

data class BeatTimes(
    val mainHours: Double?,
    val extraHours: Double?,
    val completeHours: Double?
) {
    fun any(): Boolean = mainHours != null || extraHours != null || completeHours != null
}

data class YearGame(
    val gameId: Long,
    val title: String,
    val detail: String
)

data class YearNumbers(
    val year: Int,
    val completed: Int,
    val genres: List<Pair<String, Int>>,
    val longest: YearGame?,
    val best: YearGame?
)

data class ShelfGame(
    val gameId: Long,
    val title: String,
    val coverUrl: String?,
    val status: String,
    val userRating: Int?,
    val review: String?,
    val reviewSpoiler: Boolean,
    val addedAt: Long,
    val updatedAt: Long,
    val released: String?,
    val metacritic: Int?,
    val genres: List<String>,
    val platforms: List<String>,
    val startedAt: Long?,
    val completedAt: Long?,
    val upNext: Boolean,
    val favoriteRank: Int?
)

data class ShelfListItem(
    val gameId: Long,
    val title: String,
    val coverUrl: String?,
    val tier: String? = null
)

data class ShelfNamedList(
    val name: String,
    val items: List<ShelfListItem>
)

data class ShelfAlert(
    val gameId: Long,
    val maxPln: Double
)

data class ShelfSnapshot(
    val version: Int = 1,
    val library: List<ShelfGame> = emptyList(),
    val customLists: List<ShelfNamedList> = emptyList(),
    val tierLists: List<ShelfNamedList> = emptyList(),
    val followEmails: List<String> = emptyList(),
    val priceAlerts: List<ShelfAlert> = emptyList()
)

data class SteamOwnedGame(
    val appId: Long,
    val title: String
)

fun pickOne(pool: List<LibraryEntry>, roll: Int): LibraryEntry? {
    if (pool.isEmpty()) return null
    return pool[Math.floorMod(roll, pool.size)]
}

fun nextFavoriteRank(current: Int?, taken: Set<Int>): Int? {
    if (current != null) return null
    return (1..FAVORITE_CAP).firstOrNull { it !in taken }
}

fun canPinUpNext(alreadyPinned: Boolean, pinnedCount: Int): Boolean {
    return alreadyPinned || pinnedCount < UP_NEXT_CAP
}

fun belowPriceAlert(saleUsd: Double, usdToPln: Double?, maxPln: Double?): Boolean {
    val rate = usdToPln
    val cap = maxPln
    if (rate == null || rate <= 0.0 || cap == null) return false
    return saleUsd * rate <= cap + 0.009
}

fun parsePln(raw: String): Double? {
    val cleaned = raw.trim()
        .replace("zł", "", ignoreCase = true)
        .replace(" ", "")
        .replace(",", ".")
    val value = cleaned.toDoubleOrNull() ?: return null
    if (value <= 0.0 || value > 20_000.0) return null
    return value
}

fun hoursFromSeconds(seconds: Number?): Double? {
    val value = seconds?.toDouble() ?: return null
    if (value <= 0.0) return null
    val hours = value / 3600.0
    if (hours > 10_000.0) return null
    return hours
}

fun parseBeatSearch(json: String, query: String): BeatTimes? {
    val root = runCatching { Gson().fromJson(json, com.google.gson.JsonObject::class.java) }.getOrNull()
        ?: return null
    val data = root.get("data")?.takeIf { it.isJsonArray }?.asJsonArray ?: return null
    val rows = data.mapNotNull { element ->
        val obj = element.asJsonObject
        val name = obj.get("game_name")?.asString ?: return@mapNotNull null
        val id = obj.get("game_id")?.takeIf { !it.isJsonNull }?.asLong?.toString() ?: return@mapNotNull null
        Triple(TitleCandidate(id, name), obj, obj.get("game_type")?.asString)
    }
    val games = rows.filter { it.third == null || it.third == "game" }.ifEmpty { rows }
    val match = bestTitleMatch(query, games.map { it.first }) ?: return null
    val obj = games.first { it.first.id == match.id }.second
    return BeatTimes(
        mainHours = hoursFromSeconds(obj.get("comp_main")?.asDouble),
        extraHours = hoursFromSeconds(obj.get("comp_plus")?.asDouble),
        completeHours = hoursFromSeconds(obj.get("comp_100")?.asDouble)
    )
}

fun steamLibraryUrl(raw: String): String? {
    val id = raw.trim().trim('/').substringAfterLast('/').substringBefore('?').substringBefore('#')
    if (id.isEmpty() || id.length > 64) return null
    if (!id.matches(Regex("[A-Za-z0-9_\\-]+"))) return null
    return if (id.length >= 16 && id.all(Char::isDigit)) {
        "https://steamcommunity.com/profiles/$id/games?tab=all&xml=1"
    } else if (id.any(Char::isLetter)) {
        "https://steamcommunity.com/id/$id/games?tab=all&xml=1"
    } else {
        null
    }
}

fun parseSteamLibrary(body: String): List<SteamOwnedGame> {
    val xml = Regex("(?is)<appID>\\s*(\\d+)\\s*</appID>\\s*<name>\\s*(?:<!\\[CDATA\\[)?(.*?)(?:\\]\\]>)?\\s*</name>")
    val fromXml = xml.findAll(body).mapNotNull { match ->
        val id = match.groupValues[1].toLongOrNull() ?: return@mapNotNull null
        val title = match.groupValues[2].trim()
        if (title.isEmpty()) null else SteamOwnedGame(id, title)
    }.toList()
    if (fromXml.isNotEmpty()) return fromXml.distinctBy { it.appId }
    val html = Regex(""""appid"\s*:\s*(\d+)\s*,\s*"name"\s*:\s*"((?:\\.|[^"\\])*)"""")
    return html.findAll(body).mapNotNull { match ->
        val id = match.groupValues[1].toLongOrNull() ?: return@mapNotNull null
        val title = match.groupValues[2].replace("\\\"", "\"").replace("\\\\", "\\").trim()
        if (title.isEmpty()) null else SteamOwnedGame(id, title)
    }.distinctBy { it.appId }.toList()
}

fun steamLibraryBlocked(body: String, games: List<SteamOwnedGame>): Boolean {
    if (games.isNotEmpty()) return false
    val lower = body.lowercase()
    return "login" in lower || "sign in" in lower
}

data class ActivityStamp(
    val authorName: String,
    val gameId: Long,
    val title: String,
    val coverUrl: String?,
    val startedAt: Long?,
    val completedAt: Long?
)

fun friendMoments(rows: List<ActivityStamp>, limit: Int = 30): List<FriendMoment> {
    return rows.flatMap { row ->
        listOfNotNull(
            row.startedAt?.let {
                FriendMoment(row.authorName, row.gameId, row.title, row.coverUrl, finished = false, at = it)
            },
            row.completedAt?.let {
                FriendMoment(row.authorName, row.gameId, row.title, row.coverUrl, finished = true, at = it)
            }
        )
    }.sortedByDescending { it.at }.take(limit)
}

fun yearNumbers(
    entries: List<LibraryEntry>,
    year: Int,
    zone: ZoneId,
    hours: Map<Long, Double> = emptyMap()
): YearNumbers {
    val done = entries.filter { entry ->
        entry.status == GameStatus.COMPLETED && entry.completedAt != null &&
            Instant.ofEpochMilli(entry.completedAt).atZone(zone).year == year
    }
    val genres = done.flatMap { it.genres }
        .map { translateGenre(it) }
        .filter { it.isNotBlank() }
        .groupingBy { it }
        .eachCount()
        .entries
        .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
        .take(6)
        .map { it.key to it.value }
    val withHours = done.mapNotNull { entry ->
        hours[entry.gameId]?.let { entry to it }
    }
    val longest = if (withHours.isNotEmpty()) {
        val (entry, span) = withHours.maxBy { it.second }
        YearGame(entry.gameId, entry.title, formatHours(span))
    } else {
        val spanned = done.mapNotNull { entry ->
            val start = entry.startedAt ?: return@mapNotNull null
            val end = entry.completedAt ?: return@mapNotNull null
            val days = (end - start) / 86_400_000L
            if (days < 0) null else entry to days
        }
        spanned.maxByOrNull { it.second }?.let { (entry, days) ->
            YearGame(entry.gameId, entry.title, "$days dni")
        }
    }
    val best = done.filter { it.userRating != null }
        .maxWithOrNull(compareBy({ it.userRating }, { it.completedAt }))
        ?.let { YearGame(it.gameId, it.title, "${it.userRating}/10") }
    return YearNumbers(year, done.size, genres, longest, best)
}

fun sameMoney(left: Double, right: Double): Boolean = abs(left - right) < 0.02

private val shelfJson = Gson()

fun encodeShelf(snapshot: ShelfSnapshot): String = shelfJson.toJson(snapshot)

fun decodeShelf(raw: String): ShelfSnapshot? {
    return runCatching { shelfJson.fromJson(raw, ShelfSnapshot::class.java) }
        .getOrNull()
        ?.takeIf { it.version in 1..1 }
}
