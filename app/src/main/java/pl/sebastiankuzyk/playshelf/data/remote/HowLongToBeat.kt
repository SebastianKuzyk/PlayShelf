package pl.sebastiankuzyk.playshelf.data.remote

import android.annotation.SuppressLint
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.webkit.WebViewClient
import com.google.gson.Gson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import pl.sebastiankuzyk.playshelf.domain.BeatTimes
import pl.sebastiankuzyk.playshelf.domain.parseBeatSearch
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume

class HowLongToBeat(private val context: Context) {
    private val http = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()
    private val json = "application/json".toMediaType()
    private val gson = Gson()

    suspend fun search(title: String): BeatTimes? {
        val trimmed = title.trim()
        if (trimmed.isBlank()) return null
        val httpBody = withContext(Dispatchers.IO) { runCatching { postSearch(trimmed) }.getOrNull() }
        if (httpBody != null) return parseBeatSearch(httpBody, trimmed)
        val webBody = searchInPage(trimmed) ?: return null
        return parseBeatSearch(webBody, trimmed)
    }

    private fun postSearch(title: String): String? {
        val init = Request.Builder()
            .url("https://howlongtobeat.com/api/search/site/init?t=${System.currentTimeMillis()}")
            .header("User-Agent", CHROME)
            .header("Accept", "*/*")
            .header("Referer", "https://howlongtobeat.com/")
            .header("Sec-Fetch-Dest", "empty")
            .header("Sec-Fetch-Mode", "cors")
            .header("Sec-Fetch-Site", "same-origin")
            .build()
        val token = http.newCall(init).execute().use { response ->
            if (!response.isSuccessful) return null
            val body = response.body?.string().orEmpty()
            gson.fromJson(body, TokenResponse::class.java)?.token
        } ?: return null
        val payload = searchPayload(title)
        val search = Request.Builder()
            .url("https://howlongtobeat.com/api/search/site")
            .header("User-Agent", CHROME)
            .header("Accept", "*/*")
            .header("Origin", "https://howlongtobeat.com")
            .header("Referer", "https://howlongtobeat.com/")
            .header("Content-Type", "application/json")
            .header("x-auth-token", token)
            .header("Sec-Fetch-Dest", "empty")
            .header("Sec-Fetch-Mode", "cors")
            .header("Sec-Fetch-Site", "same-origin")
            .post(payload.toRequestBody(json))
            .build()
        return http.newCall(search).execute().use { response ->
            if (response.code == 200) response.body?.string() else null
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    private suspend fun searchInPage(title: String): String? = withContext(Dispatchers.Main) {
        withTimeoutOrNull(20_000) {
            suspendCancellableCoroutine { cont ->
                val web = WebView(context)
                var settled = false
                fun finish(body: String?) {
                    if (settled) return
                    settled = true
                    web.destroy()
                    if (cont.isActive) cont.resume(body)
                }
                cont.invokeOnCancellation {
                    Handler(Looper.getMainLooper()).post {
                        if (!settled) {
                            settled = true
                            web.destroy()
                        }
                    }
                }
                web.settings.javaScriptEnabled = true
                web.settings.domStorageEnabled = true
                web.settings.userAgentString = CHROME
                web.addJavascriptInterface(object {
                    @JavascriptInterface
                    fun onResult(body: String) {
                        val text = body.substringAfter('\n', "")
                        val status = body.substringBefore('\n').toIntOrNull() ?: 0
                        finish(text.takeIf { status == 200 && it.isNotBlank() })
                    }
                }, "Shelf")
                web.webViewClient = object : WebViewClient() {
                    override fun onPageFinished(view: WebView?, url: String?) {
                        if (settled) return
                        view?.evaluateJavascript(searchScript(title), null)
                    }
                }
                web.loadUrl("https://howlongtobeat.com/")
            }
        }
    }

    private fun searchPayload(title: String): String {
        val terms = title.split(Regex("\\s+")).filter { it.isNotBlank() }
        return gson.toJson(searchBody(terms))
    }

    private fun searchScript(title: String): String {
        val terms = gson.toJson(title.split(Regex("\\s+")).filter { it.isNotBlank() })
        return """
            (function() {
              var terms = $terms;
              fetch('/api/search/site/init?t=' + Date.now()).then(function(r) { return r.json(); }).then(function(tok) {
                var body = ${searchBodyPlaceholder()};
                body.searchTerms = terms;
                return fetch('/api/search/site', {
                  method: 'POST',
                  headers: {'Content-Type': 'application/json', 'x-auth-token': tok.token},
                  body: JSON.stringify(body)
                }).then(function(r) {
                  return r.text().then(function(text) { Shelf.onResult(r.status + '\n' + text); });
                });
              }).catch(function(e) { Shelf.onResult('0\n' + e); });
            })();
        """.trimIndent()
    }

    private fun searchBody(terms: List<String>): Map<String, Any?> = mapOf(
        "searchType" to "games",
        "searchTerms" to terms,
        "searchPage" to 1,
        "size" to 20,
        "searchOptions" to mapOf(
            "games" to mapOf(
                "userId" to 0,
                "platform" to filter(),
                "sortCategory" to "popular",
                "rangeCategory" to "main",
                "rangeTime" to mapOf("min" to null, "max" to null),
                "gameplay" to mapOf(
                    "perspective" to filter(),
                    "flow" to filter(),
                    "genre" to filter()
                ),
                "year" to filter(),
                "modifier" to ""
            ),
            "users" to mapOf("sortCategory" to "postcount"),
            "lists" to mapOf("sortCategory" to "follows"),
            "filter" to "",
            "sort" to 0,
            "randomizer" to 0
        ),
        "useCache" to true
    )

    private fun searchBodyPlaceholder(): String = gson.toJson(searchBody(emptyList()))

    private fun filter(): Map<String, Any> = mapOf("mode" to "include", "values" to emptyList<String>())

    private data class TokenResponse(val token: String?)

    companion object {
        private const val CHROME =
            "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/122.0.0.0 Mobile Safari/537.36"
    }
}
