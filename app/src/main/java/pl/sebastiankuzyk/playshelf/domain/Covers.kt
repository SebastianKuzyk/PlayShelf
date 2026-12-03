package pl.sebastiankuzyk.playshelf.domain

fun steamPortrait(appId: Long): String {
    return "https://cdn.cloudflare.steamstatic.com/steam/apps/$appId/library_600x900.jpg"
}

fun steamCovers(id: Long, stored: String?): Pair<String?, String?> {
    if (id <= 0L) return stored to null
    val portrait = steamPortrait(id)
    val fallback = stored?.takeIf { it.isNotBlank() && it != portrait }
    return portrait to fallback
}
