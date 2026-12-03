package pl.sebastiankuzyk.playshelf

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import pl.sebastiankuzyk.playshelf.data.auth.PasswordHasher
import org.junit.Test
import pl.sebastiankuzyk.playshelf.data.sample.SampleCatalog
import pl.sebastiankuzyk.playshelf.domain.GameStatus
import pl.sebastiankuzyk.playshelf.domain.TitleCandidate
import pl.sebastiankuzyk.playshelf.domain.bestTitleMatch
import pl.sebastiankuzyk.playshelf.domain.formatSavings
import pl.sebastiankuzyk.playshelf.domain.formatUsd
import pl.sebastiankuzyk.playshelf.domain.GameSummary
import pl.sebastiankuzyk.playshelf.domain.LibraryEntry
import pl.sebastiankuzyk.playshelf.domain.PulpitFilter
import pl.sebastiankuzyk.playshelf.domain.fitsMinScore
import pl.sebastiankuzyk.playshelf.domain.gamesLabel
import pl.sebastiankuzyk.playshelf.domain.hasReview
import pl.sebastiankuzyk.playshelf.domain.latestCompleted
import pl.sebastiankuzyk.playshelf.domain.matches
import pl.sebastiankuzyk.playshelf.domain.normalizeTitle
import pl.sebastiankuzyk.playshelf.domain.polishCount
import pl.sebastiankuzyk.playshelf.domain.pulpitStats
import pl.sebastiankuzyk.playshelf.domain.SaleOffer
import pl.sebastiankuzyk.playshelf.domain.bestPromotion
import pl.sebastiankuzyk.playshelf.domain.promotionPercent
import pl.sebastiankuzyk.playshelf.domain.recommendPercent
import kotlin.math.roundToInt
import java.time.ZoneId
import java.time.ZonedDateTime

class PlayShelfLogicTest {
    @Test
    fun exactTitleBeatsSequelAndFuzzyJunk() {
        val match = bestTitleMatch(
            "Hades",
            listOf(
                TitleCandidate("2", "Hades II"),
                TitleCandidate("3", "Cool Shades"),
                TitleCandidate("4", "The Road to Hades"),
                TitleCandidate("1", "Hades")
            )
        )
        assertEquals("1", match?.id)
    }

    @Test
    fun remasterIsAcceptedWhenTheBaseListingIsMissing() {
        val match = bestTitleMatch(
            "The Witcher 3: Wild Hunt",
            listOf(TitleCandidate("332562", "The Witcher 3: Wild Hunt  Remastered"))
        )
        assertEquals("332562", match?.id)
    }

    @Test
    fun sequelNumberIsNotAMatch() {
        assertNull(
            bestTitleMatch(
                "Portal",
                listOf(TitleCandidate("p2", "Portal 2"), TitleCandidate("p", "Portal Stories: Mel"))
            )
        )
    }

    @Test
    fun portal2PrefersTheExactGame() {
        val match = bestTitleMatch(
            "Portal 2",
            listOf(TitleCandidate("p", "Portal"), TitleCandidate("p2", "Portal 2"))
        )
        assertEquals("p2", match?.id)
    }

    @Test
    fun polishLettersNormalize() {
        assertEquals("wiedzmin 3", normalizeTitle("Wiedźmin 3"))
    }

    @Test
    fun sampleSearchFindsWitcherByPolishAlias() {
        val found = SampleCatalog.search("wiedźmin")
        assertTrue(found.any { it.title.contains("Witcher") })
    }

    @Test
    fun priceAndPluralFormatting() {
        assertTrue(formatUsd(4.5).contains("4,50"))
        assertTrue(formatUsd(4.5).contains("USD"))
        assertEquals("−85%", formatSavings(85.04))
        assertEquals("1 gra", gamesLabel(1))
        assertEquals("2 gry", gamesLabel(2))
        assertEquals("5 gier", gamesLabel(5))
        assertEquals("12 gier", gamesLabel(12))
        assertEquals("22 gry", gamesLabel(22))
    }

    @Test
    fun pulpitFilterUsesGenreYearPlatformAndScore() {
        val rpg = shelfGame(
            genres = listOf("RPG"),
            platforms = listOf("PC"),
            released = "2020-12-10",
            metacritic = 90
        )
        assertTrue(rpg.matches(PulpitFilter()))
        assertTrue(rpg.matches(PulpitFilter(genres = setOf("RPG"), platforms = setOf("PC"), years = setOf("2020"))))
        assertFalse(rpg.matches(PulpitFilter(genres = setOf("Sport"))))
        assertFalse(rpg.matches(PulpitFilter(platforms = setOf("Mac"))))
        assertFalse(rpg.matches(PulpitFilter(years = setOf("2021"))))
        assertTrue(rpg.matches(PulpitFilter(minScore = 8)))
        assertFalse(rpg.matches(PulpitFilter(minScore = 10)))
        val rated = rpg.copy(userRating = 6)
        assertFalse(rated.matches(PulpitFilter(minScore = 8)))
        assertTrue(rated.matches(PulpitFilter(minScore = 6)))
        val bare = shelfGame()
        assertTrue(bare.matches(PulpitFilter()))
        assertFalse(bare.matches(PulpitFilter(genres = setOf("RPG"))))
        assertTrue(fitsMinScore(86, 8))
        assertFalse(fitsMinScore(86, 9))
        assertFalse(fitsMinScore(null, 8))
        assertTrue(fitsMinScore(null, null))
        val summary = GameSummary(
            id = 11,
            title = "Hades",
            coverUrl = null,
            released = "2020-09-17",
            rating = 4.6,
            metacritic = 93,
            platforms = listOf("PC"),
            genres = listOf("Akcja")
        )
        assertTrue(summary.matches(PulpitFilter(minScore = 9, genres = setOf("Akcja"))))
        assertFalse(summary.matches(PulpitFilter(minScore = 10)))
    }

    @Test
    fun pulpitStatsAndLatestCompletionFollowTheCalendar() {
        val zone = ZoneId.of("Europe/Warsaw")
        val now = ZonedDateTime.of(2026, 12, 3, 12, 0, 0, 0, zone).toInstant().toEpochMilli()
        val thisMonth = ZonedDateTime.of(2026, 12, 1, 10, 0, 0, 0, zone).toInstant().toEpochMilli()
        val june = ZonedDateTime.of(2026, 6, 2, 10, 0, 0, 0, zone).toInstant().toEpochMilli()
        val lastYear = ZonedDateTime.of(2025, 12, 1, 10, 0, 0, 0, zone).toInstant().toEpochMilli()
        val playingNow = shelfGame(id = 1, status = GameStatus.PLAYING, startedAt = thisMonth, updatedAt = thisMonth)
        val stillPlaying = shelfGame(id = 2, status = GameStatus.PLAYING, startedAt = lastYear, updatedAt = lastYear)
        val finishedInJune = shelfGame(
            id = 3,
            status = GameStatus.COMPLETED,
            startedAt = lastYear,
            completedAt = june,
            updatedAt = june
        )
        val finishedLastYear = shelfGame(
            id = 4,
            status = GameStatus.COMPLETED,
            startedAt = lastYear,
            completedAt = lastYear,
            updatedAt = lastYear,
            userRating = 9
        )
        val wishlist = shelfGame(id = 5, status = GameStatus.WISHLIST, updatedAt = thisMonth)
        val stats = pulpitStats(
            listOf(playingNow, stillPlaying, finishedInJune, finishedLastYear, wishlist),
            now,
            zone
        )
        assertEquals(2, stats.playedThisMonth)
        assertEquals(1, stats.startedThisMonth)
        assertEquals(1, stats.completedThisYear)
        assertEquals(3L, latestCompleted(listOf(finishedInJune, finishedLastYear))?.gameId)
        assertTrue(hasReview(finishedLastYear))
        assertFalse(hasReview(finishedInJune))
        assertEquals("1 ograna", polishCount(1, "ograna", "ograne", "ogranych"))
        assertEquals("2 zaczęte", polishCount(2, "zaczęta", "zaczęte", "zaczętych"))
        assertEquals("5 ukończonych", polishCount(5, "ukończona", "ukończone", "ukończonych"))
        assertEquals("12 ukończonych", polishCount(12, "ukończona", "ukończone", "ukończonych"))
        assertEquals("22 ukończone", polishCount(22, "ukończona", "ukończone", "ukończonych"))
    }

    @Test
    fun steamReviewPercentIsPositiveShare() {
        assertEquals(67, recommendPercent(100, 50))
        assertEquals(100, recommendPercent(10, 0))
        assertEquals(0, recommendPercent(0, 4))
        assertEquals(90, recommendPercent(363710, 42602))
        assertNull(recommendPercent(0, 0))
        assertNull(recommendPercent(-1, 3))
    }

    @Test
    fun bestPromotionPicksTheBiggestCut() {
        val full = SaleOffer("Steam", 59.99, 59.99, 0.0)
        val steam = SaleOffer("Steam", 17.99, 59.99, 70.011669)
        val shop = SaleOffer("GameBillet", 11.96, 59.99, 80.063344)
        val best = bestPromotion(listOf(full, steam, shop))
        assertEquals("GameBillet", best?.storeName)
        assertEquals(80, best?.let { promotionPercent(it).roundToInt() })
        assertNull(bestPromotion(listOf(full)))
        assertNull(bestPromotion(emptyList()))
        val free = SaleOffer("Epic", 0.0, 19.99, 100.0)
        assertEquals(100, bestPromotion(listOf(free))?.let { promotionPercent(it).roundToInt() })
    }

    private fun shelfGame(
        id: Long = 7,
        status: GameStatus = GameStatus.PLAYING,
        genres: List<String> = emptyList(),
        platforms: List<String> = emptyList(),
        released: String? = null,
        metacritic: Int? = null,
        userRating: Int? = null,
        startedAt: Long? = null,
        completedAt: Long? = null,
        updatedAt: Long = 0L
    ): LibraryEntry = LibraryEntry(
        gameId = id,
        title = "Gra $id",
        coverUrl = null,
        status = status,
        userRating = userRating,
        review = null,
        addedAt = 0L,
        updatedAt = updatedAt,
        released = released,
        metacritic = metacritic,
        genres = genres,
        platforms = platforms,
        startedAt = startedAt,
        completedAt = completedAt
    )

    @Test
    fun statusRoundTrip() {
        assertEquals(GameStatus.WISHLIST, GameStatus.fromKey("wishlist"))
        assertNull(GameStatus.fromKey("owned"))
    }

    @Test
    fun passwordHashRejectsADifferentSecret() {
        val salt = PasswordHasher.newSalt()
        val hash = PasswordHasher.hash("haslo1234", salt)
        assertTrue(PasswordHasher.matches("haslo1234", salt, hash))
        assertFalse(PasswordHasher.matches("innehaslo", salt, hash))
        assertFalse(PasswordHasher.matches("haslo1234", PasswordHasher.newSalt(), hash))
    }
}
