package pl.sebastiankuzyk.playshelf.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import pl.sebastiankuzyk.playshelf.AppContainer
import pl.sebastiankuzyk.playshelf.data.repository.LibraryRepository
import pl.sebastiankuzyk.playshelf.data.repository.TimeRepository
import pl.sebastiankuzyk.playshelf.domain.YearNumbers
import pl.sebastiankuzyk.playshelf.domain.yearNumbers
import java.time.Year
import java.time.ZoneId

data class YearUi(
    val numbers: YearNumbers = YearNumbers(Year.now().value, 0, emptyList(), null, null),
    val years: List<Int> = listOf(Year.now().value)
)

class YearViewModel(
    library: LibraryRepository,
    private val times: TimeRepository,
    userId: Long
) : ViewModel() {
    private val year = MutableStateFlow(Year.now().value)
    private val hours = MutableStateFlow<Map<Long, Double>>(emptyMap())

    val ui: StateFlow<YearUi> = combine(library.observeAll(userId), year, hours) { entries, selected, known ->
        val zone = ZoneId.systemDefault()
        val available = entries.mapNotNull { entry ->
            entry.completedAt?.let { java.time.Instant.ofEpochMilli(it).atZone(zone).year }
        }.distinct().sortedDescending().ifEmpty { listOf(selected) }
        YearUi(
            numbers = yearNumbers(entries, selected, zone, known),
            years = if (selected in available) available else listOf(selected) + available
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), YearUi())

    init {
        viewModelScope.launch { hours.value = times.hoursByGame() }
    }

    fun select(value: Int) {
        year.value = value
    }

    companion object {
        fun factory(container: AppContainer, userId: Long): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return YearViewModel(container.library, container.times, userId) as T
                }
            }
    }
}
