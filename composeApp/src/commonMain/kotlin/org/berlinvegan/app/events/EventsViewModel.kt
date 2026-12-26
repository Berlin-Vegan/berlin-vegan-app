package org.berlinvegan.app.events

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import org.berlinvegan.app.berlinTime
import org.berlinvegan.app.ignoringErrors

data class EventsUiState(
    val events: List<Event> = emptyList(),
    val showsMonth: Boolean = false,
    /** The day chosen in the month view. Null means today. */
    val selectedDay: LocalDate? = null,
    val isLoading: Boolean = true,
    val loadFailed: Boolean = false,
)

class EventsViewModel(
    private val repository: EventsRepository,
    private val now: () -> LocalDateTime = ::berlinTime,
) : ViewModel() {

    private val _uiState = MutableStateFlow(EventsUiState())
    val uiState: StateFlow<EventsUiState> = _uiState.asStateFlow()

    private var loading: Job? = null
    private var loadedOn: LocalDate? = null

    /**
     * Nothing happens before the first call, so nobody downloads the calendar without opening it. Later calls
     * download it again on the next day, after a failure or if the user asks for it with [force].
     */
    fun load(force: Boolean = false) {
        if (loading?.isActive == true) return
        loading = viewModelScope.launch {
            if (loadedOn == null) repository.storedEvents()?.let { show(it) }
            if (force || loadedOn != now().date) {
                _uiState.update { it.copy(isLoading = true) }
                val loaded = ignoringErrors("Loading events") { repository.loadEvents(now()) }
                loaded?.let { show(it) }
                _uiState.update { it.copy(loadFailed = loaded == null) }
            }
            _uiState.update { it.copy(isLoading = false) }
        }
    }

    private fun show(stored: StoredEvents) {
        loadedOn = stored.loadedOn
        _uiState.update { it.copy(events = stored.events) }
    }

    fun onViewSelected(showsMonth: Boolean) {
        _uiState.update { it.copy(showsMonth = showsMonth) }
    }

    fun onDaySelected(day: LocalDate) {
        _uiState.update { it.copy(selectedDay = day) }
    }
}
