package pl.sebastiankuzyk.playshelf.data.remote

import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface SteamApi {
    @GET("api/storesearch/")
    suspend fun search(
        @Query("term") term: String,
        @Query("l") language: String = "polish",
        @Query("cc") country: String = "PL"
    ): SteamSearchResponse

    @GET("api/featuredcategories/")
    suspend fun featured(
        @Query("l") language: String = "polish",
        @Query("cc") country: String = "PL"
    ): SteamFeaturedResponse

    @GET("api/appdetails")
    suspend fun details(
        @Query("appids") appId: Long,
        @Query("l") language: String = "polish"
    ): Map<String, SteamAppEnvelope>

    @GET("apphoverpublic/{appId}")
    suspend fun hover(
        @Path("appId") appId: Long,
        @Query("l") language: String = "english",
        @Query("json") json: Int = 1
    ): SteamHoverResponse
}
