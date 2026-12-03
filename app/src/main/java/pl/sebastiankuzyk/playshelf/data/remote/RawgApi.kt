package pl.sebastiankuzyk.playshelf.data.remote

import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface RawgApi {
    @GET("games")
    suspend fun games(
        @Query("key") key: String,
        @Query("page_size") pageSize: Int = 20,
        @Query("search") search: String? = null,
        @Query("ordering") ordering: String? = null,
        @Query("dates") dates: String? = null,
        @Query("metacritic") metacritic: String? = null
    ): RawgPagedGames

    @GET("games/{id}")
    suspend fun game(
        @Path("id") id: Long,
        @Query("key") key: String
    ): RawgGameDto

    @GET("games/{id}/screenshots")
    suspend fun screenshots(
        @Path("id") id: Long,
        @Query("key") key: String
    ): RawgScreenshots

    @GET("games/{id}/suggested")
    suspend fun suggested(
        @Path("id") id: Long,
        @Query("key") key: String,
        @Query("page_size") pageSize: Int = 8
    ): RawgPagedGames
}
