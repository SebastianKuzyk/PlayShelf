package pl.sebastiankuzyk.playshelf.data.remote

import retrofit2.http.GET
import retrofit2.http.Query

interface NbpApi {
    @GET("api/exchangerates/rates/a/usd/")
    suspend fun usd(@Query("format") format: String = "json"): NbpTableDto
}

data class NbpTableDto(
    val rates: List<NbpRateDto>? = null
)

data class NbpRateDto(
    val mid: Double? = null
)
