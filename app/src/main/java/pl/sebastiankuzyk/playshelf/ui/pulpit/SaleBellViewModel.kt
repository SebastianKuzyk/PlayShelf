package pl.sebastiankuzyk.playshelf.ui.pulpit

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.stateIn
import pl.sebastiankuzyk.playshelf.AppContainer
import pl.sebastiankuzyk.playshelf.data.repository.AlertRepository
import pl.sebastiankuzyk.playshelf.data.repository.CustomListRepository
import pl.sebastiankuzyk.playshelf.data.repository.DealRepository
import pl.sebastiankuzyk.playshelf.data.repository.LibraryRepository
import pl.sebastiankuzyk.playshelf.data.repository.RateRepository
import pl.sebastiankuzyk.playshelf.data.repository.TierRepository
import pl.sebastiankuzyk.playshelf.domain.OwnedGame
import pl.sebastiankuzyk.playshelf.domain.SaleHit
import pl.sebastiankuzyk.playshelf.domain.belowPriceAlert

data class SaleUi(
    val hits: List<SaleHit> = emptyList(),
    val loading: Boolean = false,
    val failed: Boolean = false
)

class SaleBellViewModel(
    private val deals: DealRepository,
    library: LibraryRepository,
    customLists: CustomListRepository,
    tiers: TierRepository,
    alerts: AlertRepository,
    rates: RateRepository,
    userId: Long
) : ViewModel() {
    private val hits = MutableStateFlow<List<SaleHit>>(emptyList())
    private val loading = MutableStateFlow(false)
    private val failed = MutableStateFlow(false)
    private var owned: List<OwnedGame> = emptyList()
    private var job: Job? = null

    val ui: StateFlow<SaleUi> = combine(
        hits,
        loading,
        failed,
        alerts.observeAll(userId),
        rates.usdPln
    ) { found, busy, broke, alertMap, usdRate ->
        SaleUi(
            hits = found.map { hit ->
                val max = alertMap[hit.gameId]
                hit.copy(
                    alertMaxPln = max,
                    belowAlert = belowPriceAlert(hit.salePriceUsd, usdRate, max)
                )
            },
            loading = busy,
            failed = broke
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SaleUi())

    init {
        viewModelScope.launch {
            combine(
                library.observeAll(userId),
                customLists.observeOwned(userId),
                tiers.observeOwned(userId)
            ) { shelf, custom, ranked ->
                val games = linkedMapOf<Long, OwnedGame>()
                shelf.forEach { games[it.gameId] = OwnedGame(it.gameId, it.title, it.coverUrl) }
                custom.forEach { if (it.gameId !in games) games[it.gameId] = it }
                ranked.forEach { if (it.gameId !in games) games[it.gameId] = it }
                games.values.toList()
            }.distinctUntilChanged { left, right ->
                left.map { it.gameId } == right.map { it.gameId }
            }.collect { games ->
                owned = games
                load(games)
            }
        }
    }

    fun refresh() {
        load(owned)
    }

    private fun load(games: List<OwnedGame>) {
        job?.cancel()
        val ids = games.map { it.gameId }.toSet()
        hits.value = hits.value.filter { it.gameId in ids }
        job = viewModelScope.launch {
            if (games.isEmpty()) {
                hits.value = emptyList()
                loading.value = false
                failed.value = false
                return@launch
            }
            loading.value = true
            failed.value = false
            val found = mutableListOf<SaleHit>()
            var broke = false
            for (chunk in games.take(40).chunked(3)) {
                val part = coroutineScope {
                    chunk.map { game ->
                        async {
                            try {
                                deals.saleFor(game)?.let { Lookup.Found(it) } ?: Lookup.Clear
                            } catch (cancelled: CancellationException) {
                                throw cancelled
                            } catch (_: Exception) {
                                Lookup.Failed
                            }
                        }
                    }.awaitAll()
                }
                broke = broke || part.any { it is Lookup.Failed }
                found += part.filterIsInstance<Lookup.Found>().map { it.hit }
                hits.value = found.sortedByDescending { it.savingsPercent }
            }
            loading.value = false
            failed.value = broke && found.isEmpty()
        }
    }

    private sealed interface Lookup {
        data class Found(val hit: SaleHit) : Lookup
        data object Clear : Lookup
        data object Failed : Lookup
    }

    companion object {
        fun factory(container: AppContainer, userId: Long): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return SaleBellViewModel(
                        container.deals,
                        container.library,
                        container.customLists,
                        container.tiers,
                        container.alerts,
                        container.rates,
                        userId
                    ) as T
                }
            }
    }
}
