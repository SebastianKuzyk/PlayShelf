package pl.sebastiankuzyk.playshelf.domain

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

private val polish = Locale("pl", "PL")

fun formatUsd(value: Double): String {
    val symbols = DecimalFormatSymbols(polish)
    val fmt = DecimalFormat("#,##0.00", symbols)
    return "${fmt.format(value)} USD"
}

fun formatPln(value: Double): String {
    val symbols = DecimalFormatSymbols(polish)
    val fmt = DecimalFormat("#,##0.00", symbols)
    return "${fmt.format(value)} zł"
}

fun formatMoney(usd: Double, usdToPln: Double?): String {
    if (usd <= 0.0) return "Za darmo"
    val rate = usdToPln
    return if (rate != null && rate > 0.0) formatPln(usd * rate) else formatUsd(usd)
}

fun formatHours(hours: Double): String {
    val symbols = DecimalFormatSymbols(polish)
    return "${DecimalFormat("#,##0.0", symbols).format(hours)} godz."
}

fun formatPrice(value: Double): String = if (value <= 0.0) "Za darmo" else formatUsd(value)

fun formatSavings(percent: Double): String = "−${percent.roundToInt()}%"

fun formatScore(value: Double): String {
    val symbols = DecimalFormatSymbols(polish)
    return DecimalFormat("0.0", symbols).format(value)
}

fun releaseYear(iso: String?): String? =
    iso?.take(4)?.takeIf { it.length == 4 && it.all(Char::isDigit) }

fun formatRelease(iso: String?): String? {
    if (iso.isNullOrBlank()) return null
    return try {
        LocalDate.parse(iso.take(10))
            .format(DateTimeFormatter.ofPattern("d MMM yyyy", polish))
    } catch (_: DateTimeParseException) {
        iso
    }
}

fun formatWhen(epochMillis: Long): String {
    val fmt = DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm", polish)
    return Instant.ofEpochMilli(epochMillis).atZone(ZoneId.systemDefault()).format(fmt)
}

fun formatDay(epochMillis: Long): String {
    val fmt = DateTimeFormatter.ofPattern("d MMM yyyy", polish)
    return Instant.ofEpochMilli(epochMillis).atZone(ZoneId.systemDefault()).format(fmt)
}

fun gamesLabel(count: Int): String {
    val word = when {
        count == 1 -> "gra"
        count % 10 in 2..4 && count % 100 !in 12..14 -> "gry"
        else -> "gier"
    }
    return "$count $word"
}

fun samePrice(left: Double, right: Double): Boolean = abs(left - right) < 0.001

fun stripHtml(html: String): String {
    return html
        .replace(Regex("(?i)<br\\s*/?>"), "\n")
        .replace(Regex("(?i)</p>"), "\n")
        .replace(Regex("<[^>]+>"), " ")
        .replace("&nbsp;", " ")
        .replace("&amp;", "&")
        .replace("&quot;", "\"")
        .replace("&#39;", "'")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace(Regex("[ \\t]+"), " ")
        .replace(Regex("\\n{3,}"), "\n\n")
        .trim()
}

private val genrePl = mapOf(
    "Action" to "Akcja",
    "Adventure" to "Przygodowa",
    "Przygodowe" to "Przygodowa",
    "RPG" to "RPG",
    "Shooter" to "Strzelanka",
    "Strategy" to "Strategia",
    "Strategie" to "Strategia",
    "Puzzle" to "Logiczna",
    "Racing" to "Wyścigi",
    "Wyścigowe" to "Wyścigi",
    "Sports" to "Sport",
    "Sportowe" to "Sport",
    "Fighting" to "Bijatyka",
    "Platformer" to "Platformowa",
    "Platformówka" to "Platformowa",
    "Simulation" to "Symulacja",
    "Symulacje" to "Symulacja",
    "Arcade" to "Zręcznościowa",
    "Casual" to "Casual",
    "Rekreacyjne" to "Casual",
    "Indie" to "Indie",
    "Niezależne" to "Indie",
    "Massively Multiplayer" to "MMO",
    "Family" to "Familijna",
    "Board Games" to "Planszowa",
    "Educational" to "Edukacyjna",
    "Card" to "Karciana",
    "Early Access" to "",
    "Wczesny dostęp" to ""
)

fun translateGenre(name: String): String = genrePl[name] ?: name
