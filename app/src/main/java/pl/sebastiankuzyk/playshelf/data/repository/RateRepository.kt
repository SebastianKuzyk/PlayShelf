package pl.sebastiankuzyk.playshelf.data.repository

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import pl.sebastiankuzyk.playshelf.data.remote.NbpApi

class RateRepository(private val api: NbpApi) {
    private val rate = MutableStateFlow<Double?>(null)
    val usdPln: StateFlow<Double?> = rate.asStateFlow()
    private var fetchedAt = 0L

    suspend fun refresh() {
        val now = System.currentTimeMillis()
        if (rate.value != null && now - fetchedAt < TWELVE_HOURS) return
        val mid = runCatching { api.usd().rates?.firstOrNull()?.mid }.getOrNull()
        if (mid != null && mid > 0.0) {
            rate.value = mid
            fetchedAt = now
        }
    }

    fun current(): Double? = rate.value

    private companion object {
        const val TWELVE_HOURS = 12L * 60L * 60L * 1000L
    }
}
