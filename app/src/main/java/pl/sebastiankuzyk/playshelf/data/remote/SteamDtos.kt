package pl.sebastiankuzyk.playshelf.data.remote

import com.google.gson.annotations.SerializedName

data class SteamSearchResponse(
    val items: List<SteamSearchItem>?
)

data class SteamSearchItem(
    val type: String?,
    val name: String?,
    val id: Long?,
    @SerializedName("tiny_image") val tinyImage: String?,
    val metascore: String?
)

data class SteamFeaturedResponse(
    @SerializedName("top_sellers") val topSellers: SteamFeaturedList?,
    @SerializedName("new_releases") val newReleases: SteamFeaturedList?,
    @SerializedName("coming_soon") val comingSoon: SteamFeaturedList?,
    val specials: SteamFeaturedList?
)

data class SteamFeaturedList(
    val items: List<SteamFeaturedItem>?
)

data class SteamFeaturedItem(
    val id: Long?,
    val type: Int?,
    val name: String?,
    @SerializedName("large_capsule_image") val largeCapsule: String?,
    @SerializedName("header_image") val headerImage: String?,
    @SerializedName("small_capsule_image") val smallCapsule: String?
)

data class SteamAppEnvelope(
    val success: Boolean?,
    val data: SteamAppData?
)

data class SteamAppData(
    val name: String?,
    @SerializedName("short_description") val shortDescription: String?,
    @SerializedName("header_image") val headerImage: String?,
    val developers: List<String>?,
    val genres: List<SteamNamed>?,
    val screenshots: List<SteamShot>?,
    @SerializedName("release_date") val releaseDate: SteamRelease?,
    val metacritic: SteamMeta?,
    val platforms: SteamPlatforms?
)

data class SteamNamed(val description: String?)

data class SteamShot(@SerializedName("path_full") val pathFull: String?)

data class SteamRelease(val date: String?)

data class SteamMeta(val score: Int?)

data class SteamPlatforms(
    val windows: Boolean?,
    val mac: Boolean?,
    val linux: Boolean?
)

data class SteamHoverResponse(
    @SerializedName("ReviewSummary") val reviewSummary: SteamHoverReviews?
)

data class SteamHoverReviews(
    @SerializedName("cRecommendationsPositive") val positive: Int?,
    @SerializedName("cRecommendationsNegative") val negative: Int?
)
