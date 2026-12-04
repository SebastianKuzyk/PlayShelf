package pl.sebastiankuzyk.playshelf.data.repository

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import pl.sebastiankuzyk.playshelf.domain.GameStatus
import pl.sebastiankuzyk.playshelf.domain.GameSummary
import pl.sebastiankuzyk.playshelf.domain.parseSteamLibrary
import pl.sebastiankuzyk.playshelf.domain.steamLibraryBlocked
import pl.sebastiankuzyk.playshelf.domain.steamLibraryUrl
import java.util.concurrent.TimeUnit

sealed interface SteamImportResult {
    data class Added(val added: Int, val skipped: Int) : SteamImportResult
    data object Empty : SteamImportResult
    data object Blocked : SteamImportResult
    data object BadName : SteamImportResult
}

class SteamImportRepository(
    private val library: LibraryRepository
) {
    private val http = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .build()

    suspend fun import(userId: Long, rawName: String): SteamImportResult = withContext(Dispatchers.IO) {
        val url = steamLibraryUrl(rawName) ?: return@withContext SteamImportResult.BadName
        val body = runCatching {
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/122.0.0.0 Mobile Safari/537.36")
                .header("Accept", "text/html,application/xml")
                .build()
            http.newCall(request).execute().use { it.body?.string().orEmpty() }
        }.getOrDefault("")
        val games = parseSteamLibrary(body).take(250)
        if (steamLibraryBlocked(body, games) || body.isBlank()) return@withContext SteamImportResult.Blocked
        if (games.isEmpty()) return@withContext SteamImportResult.Empty
        var added = 0
        var skipped = 0
        games.forEach { game ->
            if (library.get(userId, game.appId) != null) {
                skipped += 1
            } else {
                library.setStatus(
                    userId,
                    GameSummary(
                        id = game.appId,
                        title = game.title,
                        coverUrl = null,
                        released = null,
                        rating = null,
                        metacritic = null,
                        platforms = listOf("PC"),
                        genres = emptyList()
                    ),
                    GameStatus.BACKLOG
                )
                added += 1
            }
        }
        SteamImportResult.Added(added, skipped)
    }
}
