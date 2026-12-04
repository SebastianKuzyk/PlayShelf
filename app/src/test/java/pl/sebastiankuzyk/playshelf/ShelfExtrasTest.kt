package pl.sebastiankuzyk.playshelf

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import pl.sebastiankuzyk.playshelf.domain.ActivityStamp
import pl.sebastiankuzyk.playshelf.domain.GameStatus
import pl.sebastiankuzyk.playshelf.domain.LibraryEntry
import pl.sebastiankuzyk.playshelf.domain.PulpitFilter
import pl.sebastiankuzyk.playshelf.domain.ShelfGame
import pl.sebastiankuzyk.playshelf.domain.ShelfSnapshot
import pl.sebastiankuzyk.playshelf.domain.belowPriceAlert
import pl.sebastiankuzyk.playshelf.domain.canPinUpNext
import pl.sebastiankuzyk.playshelf.domain.decodeShelf
import pl.sebastiankuzyk.playshelf.domain.encodeShelf
import pl.sebastiankuzyk.playshelf.domain.formatMoney
import pl.sebastiankuzyk.playshelf.domain.friendMoments
import pl.sebastiankuzyk.playshelf.domain.hoursFromSeconds
import pl.sebastiankuzyk.playshelf.domain.nextFavoriteRank
import pl.sebastiankuzyk.playshelf.domain.parseBeatSearch
import pl.sebastiankuzyk.playshelf.domain.parsePln
import pl.sebastiankuzyk.playshelf.domain.parseSteamLibrary
import pl.sebastiankuzyk.playshelf.domain.pickOne
import pl.sebastiankuzyk.playshelf.domain.steamLibraryBlocked
import pl.sebastiankuzyk.playshelf.domain.steamLibraryUrl
import pl.sebastiankuzyk.playshelf.domain.yearNumbers
import java.time.ZoneId

class ShelfExtrasTest {
    @Test
    fun moneyUsesTheNbpRate() {
        assertEquals("73,76 zł", formatMoney(17.99, 4.1002))
        assertEquals("Za darmo", formatMoney(0.0, 4.1))
        assertTrue(formatMoney(10.0, null).endsWith("USD"))
    }

    @Test
    fun thresholdComparesSaleInZloty() {
        assertTrue(belowPriceAlert(9.75, 4.0, 40.0))
        assertFalse(belowPriceAlert(17.99, 4.1002, 40.0))
        assertFalse(belowPriceAlert(9.0, null, 40.0))
    }

    @Test
    fun plnFieldAcceptsAComma() {
        assertEquals(40.5, parsePln("40,5 zł")!!, 0.001)
        assertNull(parsePln("0"))
        assertNull(parsePln("dużo"))
    }

    @Test
    fun shuffleStaysInsideTheFilteredWishlist() {
        val rpg = game(1, GameStatus.WISHLIST, listOf("RPG"))
        val shooter = game(2, GameStatus.WISHLIST, listOf("Shooter"))
        val playing = game(3, GameStatus.PLAYING, listOf("RPG"))
        val pool = listOf(rpg, shooter, playing).filter { entry ->
            entry.status == GameStatus.WISHLIST && entry.genres.any { it in PulpitFilter(genres = setOf("RPG")).genres }
        }
        assertEquals(1L, pickOne(pool, 4)?.gameId)
        assertNull(pickOne(emptyList(), 1))
    }

    @Test
    fun favoritesAndUpNextHaveACap() {
        assertEquals(5, nextFavoriteRank(null, setOf(1, 2, 3, 4)))
        assertNull(nextFavoriteRank(2, emptySet()))
        assertNull(nextFavoriteRank(null, setOf(1, 2, 3, 4, 5)))
        assertFalse(canPinUpNext(alreadyPinned = false, pinnedCount = 5))
        assertTrue(canPinUpNext(alreadyPinned = true, pinnedCount = 5))
    }

    @Test
    fun beatTimesComeFromHowLongToBeatSeconds() {
        val json = """
            {"count":1,"data":[
              {"game_id":1,"game_name":"Hades II","game_type":"game","comp_main":0,"comp_plus":0,"comp_100":0},
              {"game_id":2,"game_name":"Hades","game_type":"game","comp_main":180000,"comp_plus":216000,"comp_100":252000}
            ]}
        """.trimIndent()
        val times = parseBeatSearch(json, "Hades")
        assertEquals(50.0, times?.mainHours!!, 0.01)
        assertEquals(60.0, times.extraHours!!, 0.01)
        assertEquals(70.0, times.completeHours!!, 0.01)
        assertNull(hoursFromSeconds(0))
    }

    @Test
    fun steamLibraryReadsXmlAndAPublicName() {
        val body = "<games><game><appID>730</appID><name><![CDATA[Counter-Strike 2]]></name></game></games>"
        val games = parseSteamLibrary(body)
        assertEquals(730L, games.single().appId)
        assertEquals("Counter-Strike 2", games.single().title)
        assertEquals(
            "https://steamcommunity.com/id/gaben/games?tab=all&xml=1",
            steamLibraryUrl("https://steamcommunity.com/id/gaben")
        )
        assertTrue(steamLibraryUrl("76561197960287930")!!.contains("/profiles/"))
        assertNull(steamLibraryUrl("zła nazwa"))
        assertTrue(steamLibraryBlocked("<html>login</html>", emptyList()))
        assertFalse(steamLibraryBlocked(body, games))
    }

    @Test
    fun yearUsesCompletionDatesAlreadyStored() {
        val zone = ZoneId.of("Europe/Warsaw")
        val june = java.time.ZonedDateTime.of(2026, 6, 20, 12, 0, 0, 0, zone).toInstant().toEpochMilli()
        val start = june - 10L * 86_400_000L
        val older = java.time.ZonedDateTime.of(2025, 1, 2, 12, 0, 0, 0, zone).toInstant().toEpochMilli()
        val numbers = yearNumbers(
            listOf(
                game(1, GameStatus.COMPLETED, listOf("RPG"), rating = 9, started = start, completed = june),
                game(2, GameStatus.COMPLETED, listOf("RPG"), rating = 7, started = start, completed = june - 86_400_000L),
                game(3, GameStatus.COMPLETED, listOf("Akcja"), rating = 10, started = older, completed = older)
            ),
            year = 2026,
            zone = zone,
            hours = mapOf(1L to 40.0)
        )
        assertEquals(2, numbers.completed)
        assertEquals("RPG" to 2, numbers.genres.first())
        assertEquals(1L, numbers.longest?.gameId)
        assertEquals("40,0 godz.", numbers.longest?.detail)
        assertEquals(1L, numbers.best?.gameId)
    }

    @Test
    fun shelfFileRoundTripsListsReviewsAndFriends() {
        val snapshot = ShelfSnapshot(
            library = listOf(
                ShelfGame(
                    gameId = 10,
                    title = "Hades",
                    coverUrl = null,
                    status = "completed",
                    userRating = 10,
                    review = "Sekret",
                    reviewSpoiler = true,
                    addedAt = 1,
                    updatedAt = 2,
                    released = "2020-09-17",
                    metacritic = 93,
                    genres = listOf("RPG"),
                    platforms = listOf("PC"),
                    startedAt = 3,
                    completedAt = 4,
                    upNext = true,
                    favoriteRank = 1
                )
            ),
            followEmails = listOf("ania@playshelf.test"),
            priceAlerts = emptyList()
        )
        val back = decodeShelf(encodeShelf(snapshot))
        assertEquals("Hades", back?.library?.single()?.title)
        assertTrue(back?.library?.single()?.reviewSpoiler == true)
        assertEquals(listOf("ania@playshelf.test"), back?.followEmails)
        assertNull(decodeShelf("{"))
    }

    @Test
    fun friendFeedIncludesStartsAndFinishes() {
        val moments = friendMoments(
            listOf(
                ActivityStamp("Ania", 5, "Hades", null, startedAt = 10, completedAt = 30),
                ActivityStamp("Ania", 6, "Hades II", null, startedAt = 20, completedAt = null)
            )
        )
        assertEquals(listOf(true, false, false), moments.map { it.finished })
        assertEquals(listOf(30L, 20L, 10L), moments.map { it.at })
    }

    private fun game(
        id: Long,
        status: GameStatus,
        genres: List<String>,
        rating: Int? = null,
        started: Long? = null,
        completed: Long? = null
    ) = LibraryEntry(
        gameId = id,
        title = "Gra $id",
        coverUrl = null,
        status = status,
        userRating = rating,
        review = null,
        addedAt = 0,
        updatedAt = 0,
        genres = genres,
        startedAt = started,
        completedAt = completed
    )
}
