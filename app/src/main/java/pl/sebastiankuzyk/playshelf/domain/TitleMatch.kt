package pl.sebastiankuzyk.playshelf.domain

import java.text.Normalizer
import java.util.Locale

private val stopWords = setOf("the", "a", "an", "of", "and", "to", "for")

private val editionWords = setOf(
    "remastered", "goty", "complete", "definitive", "edition", "enhanced",
    "directors", "director", "cut", "final", "hd", "game"
)

private val rejectedExtras = setOf(
    "ii", "iii", "iv", "vi", "remake", "soundtrack", "dlc", "pack",
    "expansion", "demo", "beta", "ost", "bundle", "season", "pass"
)

fun normalizeTitle(raw: String): String {
    val replaced = raw.lowercase(Locale.ROOT)
        .replace('ł', 'l')
        .replace('ø', 'o')
        .replace('đ', 'd')
        .replace("æ", "ae")
        .replace("œ", "oe")
        .replace("ß", "ss")
    val stripped = Normalizer.normalize(replaced, Normalizer.Form.NFD)
        .replace(Regex("\\p{Mn}+"), "")
    return stripped.replace(Regex("[^a-z0-9]+"), " ").trim()
}

fun titleTokens(normalized: String): Set<String> {
    return normalized.split(' ')
        .filter { token ->
            token.isNotBlank() && token !in stopWords && (token.length > 1 || token.all(Char::isDigit))
        }
        .toSet()
}

fun bestTitleMatch(query: String, candidates: List<TitleCandidate>): TitleCandidate? {
    val normalizedQuery = normalizeTitle(query)
    if (normalizedQuery.isBlank() || candidates.isEmpty()) return null
    candidates.firstOrNull { normalizeTitle(it.title) == normalizedQuery }?.let { return it }

    val queryTokens = titleTokens(normalizedQuery)
    if (queryTokens.isEmpty()) return null

    val viable = candidates.mapNotNull { candidate ->
        val candidateTokens = titleTokens(normalizeTitle(candidate.title))
        if (!candidateTokens.containsAll(queryTokens)) return@mapNotNull null
        val extras = candidateTokens - queryTokens
        val rejected = extras.any { extra ->
            extra in rejectedExtras || extra.all(Char::isDigit) || extra !in editionWords
        }
        if (rejected) return@mapNotNull null
        candidate to extras.size
    }
    return viable.minByOrNull { it.second }?.first
}
