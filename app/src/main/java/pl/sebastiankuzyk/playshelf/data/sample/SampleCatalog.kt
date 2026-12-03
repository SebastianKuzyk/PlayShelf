package pl.sebastiankuzyk.playshelf.data.sample

import pl.sebastiankuzyk.playshelf.domain.GameDetails
import pl.sebastiankuzyk.playshelf.domain.GameSummary
import pl.sebastiankuzyk.playshelf.domain.normalizeTitle
import pl.sebastiankuzyk.playshelf.domain.steamPortrait
import pl.sebastiankuzyk.playshelf.domain.titleTokens

data class SampleGame(
    val summary: GameSummary,
    val description: String,
    val developers: List<String>,
    val aliases: List<String>
)

object SampleCatalog {
    private val steamApps = mapOf(
        -1L to 292030L,
        -2L to 1091500L,
        -3L to 1145360L,
        -4L to 1086940L,
        -5L to 1245620L,
        -6L to 1174180L,
        -7L to 367520L,
        -8L to 413150L,
        -9L to 632470L,
        -10L to 504230L,
        -11L to 1593500L,
        -12L to 620L
    )

    val games: List<SampleGame> = listOf(
        sample(
            id = -1,
            title = "The Witcher 3: Wild Hunt",
            released = "2015-05-19",
            rating = 4.7,
            metacritic = 93,
            platforms = listOf("PC", "PlayStation", "Xbox", "Switch"),
            genres = listOf("RPG"),
            developers = listOf("CD PROJEKT RED"),
            description = "Geralt z Rivii szuka Ciri w otwartym świecie pełnym potworów i wyborów, które zostają na długo.",
            aliases = listOf("Wiedźmin 3", "Wiedzmin", "Witcher 3")
        ),
        sample(
            id = -2,
            title = "Cyberpunk 2077",
            released = "2020-12-10",
            rating = 4.2,
            metacritic = 86,
            platforms = listOf("PC", "PlayStation", "Xbox"),
            genres = listOf("RPG"),
            developers = listOf("CD PROJEKT RED"),
            description = "Night City, najemnik V i implanty, które kosztują więcej niż obiecują.",
            aliases = listOf("Cyberpunk")
        ),
        sample(
            id = -3,
            title = "Hades",
            released = "2020-09-17",
            rating = 4.6,
            metacritic = 93,
            platforms = listOf("PC", "Switch", "PlayStation", "Xbox"),
            genres = listOf("Akcja", "Indie"),
            developers = listOf("Supergiant Games"),
            description = "Zagreus przebija się z podziemi do wyjścia, a każda śmierć zostawia nową broń i rozmowę.",
            aliases = emptyList()
        ),
        sample(
            id = -4,
            title = "Baldur's Gate 3",
            released = "2023-08-03",
            rating = 4.8,
            metacritic = 96,
            platforms = listOf("PC", "PlayStation", "Xbox"),
            genres = listOf("RPG"),
            developers = listOf("Larian Studios"),
            description = "Towarzysze, kości i konsekwencje. Da się przegadać, okraść albo spalić prawie wszystko.",
            aliases = listOf("BG3", "Baldurs Gate 3")
        ),
        sample(
            id = -5,
            title = "Elden Ring",
            released = "2022-02-25",
            rating = 4.6,
            metacritic = 94,
            platforms = listOf("PC", "PlayStation", "Xbox"),
            genres = listOf("Akcja", "RPG"),
            developers = listOf("FromSoftware"),
            description = "Rozległe Międzyziemie, bossowie bez litości i mapa, która nagradza zboczenie ze szlaku.",
            aliases = emptyList()
        ),
        sample(
            id = -6,
            title = "Red Dead Redemption 2",
            released = "2018-10-26",
            rating = 4.7,
            metacritic = 97,
            platforms = listOf("PC", "PlayStation", "Xbox"),
            genres = listOf("Akcja", "Przygodowa"),
            developers = listOf("Rockstar Games"),
            description = "Arthur Morgan i koniec Dzikiego Zachodu. Wolna jazda konna, a potem historia, która nie puszcza.",
            aliases = listOf("RDR2", "Red Dead 2")
        ),
        sample(
            id = -7,
            title = "Hollow Knight",
            released = "2017-02-24",
            rating = 4.5,
            metacritic = 90,
            platforms = listOf("PC", "Switch", "PlayStation", "Xbox"),
            genres = listOf("Akcja", "Platformowa"),
            developers = listOf("Team Cherry"),
            description = "Mały rycerz w podziemnym królestwie owadów. Mapy, ławki i walka, która wymaga cierpliwości.",
            aliases = emptyList()
        ),
        sample(
            id = -8,
            title = "Stardew Valley",
            released = "2016-02-26",
            rating = 4.6,
            metacritic = 89,
            platforms = listOf("PC", "Switch", "PlayStation", "Xbox", "Mobile"),
            genres = listOf("Symulacja", "Indie"),
            developers = listOf("ConcernedApe"),
            description = "Farma po dziadku, miasteczko i sezon za sezonem. Spokojna pętla, która łatwo zjada wieczory.",
            aliases = emptyList()
        ),
        sample(
            id = -9,
            title = "Disco Elysium",
            released = "2019-10-15",
            rating = 4.6,
            metacritic = 91,
            platforms = listOf("PC", "PlayStation", "Xbox", "Switch"),
            genres = listOf("RPG"),
            developers = listOf("ZA/UM"),
            description = "Śledztwo, w którym największym przeciwnikiem jest własna głowa. Tu wygrywa dialog, nie celownik.",
            aliases = emptyList()
        ),
        sample(
            id = -10,
            title = "Celeste",
            released = "2018-01-25",
            rating = 4.4,
            metacritic = 94,
            platforms = listOf("PC", "Switch", "PlayStation", "Xbox"),
            genres = listOf("Platformowa", "Indie"),
            developers = listOf("Extremely OK Games"),
            description = "Madeline wspina się na górę, a gra traktuje lęk poważnie. Krótkie ekrany i trudne skoki.",
            aliases = emptyList()
        ),
        sample(
            id = -11,
            title = "God of War",
            released = "2018-04-20",
            rating = 4.6,
            metacritic = 94,
            platforms = listOf("PC", "PlayStation"),
            genres = listOf("Akcja", "Przygodowa"),
            developers = listOf("Santa Monica Studio"),
            description = "Kratos i Atreus w podróży przez nordyckie mity. Ojciec, syn i topór, który wraca do ręki.",
            aliases = emptyList()
        ),
        sample(
            id = -12,
            title = "Portal 2",
            released = "2011-04-19",
            rating = 4.6,
            metacritic = 95,
            platforms = listOf("PC", "PlayStation", "Xbox"),
            genres = listOf("Logiczna", "Przygodowa"),
            developers = listOf("Valve"),
            description = "Komory testowe, sarkazm GLaDOS i portal, który rozwiązuje zagadkę, jeśli staniesz we właściwym miejscu.",
            aliases = listOf("Portal")
        )
    )

    fun steamAppId(id: Long): Long? = if (id > 0) id else steamApps[id]

    fun summaries(): List<GameSummary> = games.map { it.summary }

    fun details(id: Long): GameDetails? {
        val game = games.firstOrNull { it.summary.id == id } ?: return null
        val similar = games.filter { it.summary.id != id }.map { it.summary }.take(8)
        val header = steamApps[id]?.let { app ->
            "https://cdn.cloudflare.steamstatic.com/steam/apps/$app/header.jpg"
        }
        return GameDetails(
            summary = game.summary,
            description = game.description,
            screenshots = listOfNotNull(header),
            developers = game.developers,
            similar = similar,
            playtimeHours = null,
            partial = false
        )
    }

    fun search(query: String): List<GameSummary> {
        val normalized = normalizeTitle(query)
        if (normalized.isBlank()) return summaries()
        val tokens = titleTokens(normalized)
        return games.filter { game ->
            val fields = listOf(game.summary.title) + game.aliases
            fields.any { field ->
                val name = normalizeTitle(field)
                name.contains(normalized) || (tokens.isNotEmpty() && titleTokens(name).containsAll(tokens))
            }
        }.map { it.summary }
    }

    private fun sample(
        id: Long,
        title: String,
        released: String,
        rating: Double,
        metacritic: Int,
        platforms: List<String>,
        genres: List<String>,
        developers: List<String>,
        description: String,
        aliases: List<String>
    ): SampleGame {
        return SampleGame(
            summary = GameSummary(
                id = id,
                title = title,
                coverUrl = steamApps[id]?.let(::steamPortrait),
                released = released,
                rating = rating,
                metacritic = metacritic,
                platforms = platforms,
                genres = genres
            ),
            description = description,
            developers = developers,
            aliases = aliases
        )
    }
}
