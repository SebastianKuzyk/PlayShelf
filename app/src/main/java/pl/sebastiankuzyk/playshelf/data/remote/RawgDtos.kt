package pl.sebastiankuzyk.playshelf.data.remote

import com.google.gson.annotations.SerializedName

data class RawgPagedGames(
    val results: List<RawgGameDto>? = null
)

data class RawgGameDto(
    val id: Long? = null,
    val name: String? = null,
    @SerializedName("background_image") val backgroundImage: String? = null,
    val released: String? = null,
    val rating: Double? = null,
    val metacritic: Int? = null,
    val platforms: List<RawgPlatformEntry>? = null,
    val genres: List<RawgNamed>? = null,
    @SerializedName("description_raw") val descriptionRaw: String? = null,
    val description: String? = null,
    val developers: List<RawgNamed>? = null,
    val playtime: Int? = null
)

data class RawgPlatformEntry(
    val platform: RawgNamed? = null
)

data class RawgNamed(
    val name: String? = null
)

data class RawgScreenshots(
    val results: List<RawgShot>? = null
)

data class RawgShot(
    val image: String? = null
)
