package org.berlinvegan.app.events

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import org.berlinvegan.app.DailyLoader
import org.berlinvegan.app.LoadState
import org.berlinvegan.app.berlinTime

data class EventsUiState(
    val events: List<Event> = emptyList(),
    val showsMonth: Boolean = false,
    /** The day chosen in the month view. Null means today. */
    val selectedDay: LocalDate? = null,
    val loadState: LoadState = LoadState.Loading,
    /** False until the stored data from the last download was read, if there is any. */
    val isRestored: Boolean = false,
)

class EventsViewModel(
    repository: EventsRepository,
    now: () -> LocalDateTime = ::berlinTime,
) : ViewModel() {

    private val _uiState = MutableStateFlow(EventsUiState())
    val uiState: StateFlow<EventsUiState> = _uiState.asStateFlow()

    private val loader =
        DailyLoader(viewModelScope, now, repository::storedEvents, repository::loadEvents) { events, state ->
            _uiState.update { it.copy(events = events, loadState = state, isRestored = true) }
        }

    /** Downloads the calendar at most once a day, or if the user asks for it with [force]. */
    fun load(force: Boolean = false) = loader.load(force)

    fun onViewSelected(showsMonth: Boolean) {
        _uiState.update { it.copy(showsMonth = showsMonth) }
    }

    fun onDaySelected(day: LocalDate) {
        _uiState.update { it.copy(selectedDay = day) }
    }
}
