package pl.sebastiankuzyk.playshelf.ui.deals

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pl.sebastiankuzyk.playshelf.AppContainer
import pl.sebastiankuzyk.playshelf.data.repository.DealRepository
import pl.sebastiankuzyk.playshelf.data.repository.LibraryRepository
import pl.sebastiankuzyk.playshelf.domain.DealItem
import pl.sebastiankuzyk.playshelf.domain.GameStatus
import pl.sebastiankuzyk.playshelf.domain.LibraryEntry
import pl.sebastiankuzyk.playshelf.domain.LoadError
import pl.sebastiankuzyk.playshelf.domain.Outcome
import pl.sebastiankuzyk.playshelf.domain.PriceQuote

data class WishlistPrice(
    val entry: LibraryEntry,
    val quote: PriceQuote?,
    val failed: Boolean
)

data class DealsUi(
    val loadingDeals: Boolean = true,
    val dealsError: LoadError? = null,
    val free: List<DealItem> = emptyList(),
    val cuts: List<DealItem> = emptyList(),
    val wishlist: List<WishlistPrice> = emptyList(),
    val wishlistLoading: Boolean = false
)

class DealsViewModel(
    private val deals: DealRepository,
    private val userId: Long,
    library: LibraryRepository
) : ViewModel() {
    private val _ui = MutableStateFlow(DealsUi())
    val ui: StateFlow<DealsUi> = _ui.asStateFlow()
    private var dealJob: Job? = null
    private var wishJob: Job? = null

    init {
        refreshDeals()
        viewModelScope.launch {
            library.observeAll(userId)
                .map { entries -> entries.filter { it.status == GameStatus.WISHLIST }.take(8) }
                .distinctUntilChanged { left, right ->
                    left.map { it.gameId to it.title } == right.map { it.gameId to it.title }
                }
                .collect { wish -> loadWishlist(wish) }
        }
    }

    fun refresh() {
        refreshDeals()
        loadWishlist(_ui.value.wishlist.map { it.entry })
    }

    private fun refreshDeals() {
        dealJob?.cancel()
        dealJob = viewModelScope.launch {
            _ui.update { it.copy(loadingDeals = true, dealsError = null) }
            when (val result = deals.hotDeals()) {
                is Outcome.Ok -> _ui.update {
                    it.copy(loadingDeals = false, free = result.value.free, cuts = result.value.cuts, dealsError = null)
                }
                is Outcome.Err -> _ui.update { it.copy(loadingDeals = false, dealsError = result.error) }
            }
        }
    }

    private fun loadWishlist(entries: List<LibraryEntry>) {
        wishJob?.cancel()
        wishJob = viewModelScope.launch {
            if (entries.isEmpty()) {
                _ui.update { it.copy(wishlist = emptyList(), wishlistLoading = false) }
                return@launch
            }
            _ui.update { it.copy(wishlistLoading = true, wishlist = entries.map { WishlistPrice(it, null, false) }) }
            val priced = mutableListOf<WishlistPrice>()
            for (entry in entries) {
                val row = try {
                    WishlistPrice(entry, deals.quoteFor(entry.title, entry.gameId), failed = false)
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Throwable) {
                    WishlistPrice(entry, null, failed = true)
                }
                priced += row
                val pending = entries.drop(priced.size).map { WishlistPrice(it, null, false) }
                _ui.update {
                    it.copy(wishlist = priced + pending, wishlistLoading = pending.isNotEmpty())
                }
            }
        }
    }

    companion object {
        fun factory(container: AppContainer, userId: Long): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return DealsViewModel(container.deals, userId, container.library) as T
                }
            }
    }
}
