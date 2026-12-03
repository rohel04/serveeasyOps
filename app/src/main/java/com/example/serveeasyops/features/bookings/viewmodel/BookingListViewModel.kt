package com.example.serveeasyops.features.bookings.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.serveeasyops.data.model.Booking
import com.example.serveeasyops.data.model.PendingChange
import com.example.serveeasyops.domain.model.BookingStatus
import com.example.serveeasyops.domain.model.DateRange
import com.example.serveeasyops.domain.repository.BookingRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class BookingListState(
    val bookings: List<Booking> = emptyList(),
    val query: String = "",
    val status: BookingStatus? = null,
    val range: DateRange = DateRange.ALL,
    val refreshing: Boolean = false,
    val canLoadMore: Boolean = false,
    val lastSynced: Long? = null,
    val conflicts: List<PendingChange> = emptyList()
)

private data class Filters(val query: String, val status: BookingStatus?, val range: DateRange)

private data class Paging(val refreshing: Boolean = false, val nextPage: Int = 1, val hasMore: Boolean = false)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class BookingListViewModel @Inject constructor(
    private val repository: BookingRepository,
    private val savedState: SavedStateHandle
) : ViewModel() {

    private val query = savedState.getStateFlow(KEY_QUERY, "")
    private val statusName = savedState.getStateFlow<String?>(KEY_STATUS, null)
    private val rangeName = savedState.getStateFlow(KEY_RANGE, DateRange.ALL.name)
    private val paging = MutableStateFlow(Paging())

    private val filters = combine(query, statusName, rangeName) { q, s, r ->
        Filters(q, s?.let { BookingStatus.from(it) }, DateRange.valueOf(r))
    }

    private val bookings = filters.flatMapLatest {
        repository.observeBookings(it.status, it.range, it.query)
    }

    val state: StateFlow<BookingListState> = combine(
        filters,
        bookings,
        paging,
        repository.observeLastSynced(),
        repository.observeConflicts()
    ) { filters, bookings, paging, lastSynced, conflicts ->
        BookingListState(
            bookings = bookings,
            query = filters.query,
            status = filters.status,
            range = filters.range,
            refreshing = paging.refreshing,
            canLoadMore = paging.hasMore,
            lastSynced = lastSynced,
            conflicts = conflicts
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), BookingListState())

    private val _events = Channel<String>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    init {
        refresh()
    }

    fun onQueryChange(value: String) {
        savedState[KEY_QUERY] = value
    }

    fun onStatusChange(status: BookingStatus?) {
        savedState[KEY_STATUS] = status?.name
    }

    fun onRangeChange(range: DateRange) {
        savedState[KEY_RANGE] = range.name
    }

    fun refresh() = load(page = 1)

    fun loadMore() = load(page = paging.value.nextPage)

    fun dismissConflict(id: Long) {
        viewModelScope.launch { repository.dismissConflict(id) }
    }

    private fun load(page: Int) {
        if (paging.value.refreshing) return
        paging.value = paging.value.copy(refreshing = true)
        viewModelScope.launch {
            repository.refresh(page)
                .onSuccess { hasMore ->
                    paging.value = Paging(nextPage = page + 1, hasMore = hasMore)
                }
                .onFailure {
                    paging.value = paging.value.copy(refreshing = false)
                    _events.send(it.message ?: "Sync failed")
                }
        }
    }

    private companion object {
        const val KEY_QUERY = "query"
        const val KEY_STATUS = "status"
        const val KEY_RANGE = "range"
    }
}
