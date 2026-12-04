package pl.sebastiankuzyk.playshelf.data.remote

import android.content.Context
import okhttp3.Cache
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.io.File
import java.util.concurrent.TimeUnit

object Network {
    fun client(context: Context): OkHttpClient {
        val cacheDir = File(context.cacheDir, "http")
        return OkHttpClient.Builder()
            .cache(Cache(cacheDir, 10L * 1024L * 1024L))
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .addInterceptor { chain ->
                val request = chain.request().newBuilder()
                    .header("User-Agent", "PlayShelf/0.1.0 (Android student project)")
                    .header("Accept", "application/json")
                    .build()
                chain.proceed(request)
            }
            .build()
    }

    fun steam(client: OkHttpClient): SteamApi = retrofit(client, "https://store.steampowered.com/")

    fun cheapShark(client: OkHttpClient): CheapSharkApi = retrofit(client, "https://www.cheapshark.com/api/1.0/")

    fun nbp(client: OkHttpClient): NbpApi = retrofit(client, "https://api.nbp.pl/")

    private inline fun <reified T> retrofit(client: OkHttpClient, baseUrl: String): T {
        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(T::class.java)
    }
}
