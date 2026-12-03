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
import pl.sebastiankuzyk.playshelf.domain.gamesLabel
import pl.sebastiankuzyk.playshelf.domain.normalizeTitle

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
