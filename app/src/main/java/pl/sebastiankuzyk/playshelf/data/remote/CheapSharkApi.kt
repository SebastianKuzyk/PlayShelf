package pl.sebastiankuzyk.playshelf.data.remote

import retrofit2.http.GET
import retrofit2.http.Query

interface CheapSharkApi {
    @GET("deals")
    suspend fun deals(
        @Query("pageSize") pageSize: Int,
        @Query("pageNumber") pageNumber: Int = 0,
        @Query("sortBy") sortBy: String = "Savings",
        @Query("onSale") onSale: Int = 1,
        @Query("upperPrice") upperPrice: Int? = null,
        @Query("lowerPrice") lowerPrice: Int? = null,
        @Query("steamAppID") steamAppID: Long? = null
    ): List<CheapDealDto>

    @GET("games")
    suspend fun searchGames(
        @Query("title") title: String,
        @Query("limit") limit: Int = 20
    ): List<CheapGameSearchDto>

    @GET("games")
    suspend fun game(@Query("id") id: String): CheapGameLookupDto

    @GET("stores")
    suspend fun stores(): List<CheapStoreDto>
}

object CheapSharkLinks {
    const val HOME = "https://www.cheapshark.com"
    const val STEAM = "https://store.steampowered.com"

    fun redirect(dealId: String): String = "https://www.cheapshark.com/redirect?dealID=$dealId"

    fun steamApp(appId: Long): String {
        return if (appId > 0) "https://store.steampowered.com/app/$appId" else STEAM
    }
}
