package com.example.serveeasyops.features.bookings.viewmodel

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.serveeasyops.core.analytics.Analytics
import com.example.serveeasyops.core.location.LocationSharing
import com.example.serveeasyops.core.ui.UIState
import com.example.serveeasyops.data.model.Booking
import com.example.serveeasyops.domain.model.BookingStatus
import com.example.serveeasyops.domain.repository.BookingRepository
import com.example.serveeasyops.navigation.Routes
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class BookingDetailViewModel @Inject constructor(
    savedState: SavedStateHandle,
    private val repository: BookingRepository,
    private val analytics: Analytics,
    @ApplicationContext private val context: Context
) : ViewModel() {

    private val id: String = checkNotNull(savedState[Routes.BOOKING_ID])
    private val loadError = MutableStateFlow<String?>(null)

    val state: StateFlow<UIState<Booking>> = combine(
        repository.observeBooking(id),
        loadError
    ) { booking, error ->
        when {
            booking != null -> UIState.Success(booking)
            error != null -> UIState.Error(error)
            else -> UIState.Loading
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UIState.Loading)

    private val _events = Channel<String>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    init {
        viewModelScope.launch {
            repository.refreshOne(id).onFailure { loadError.value = it.message }
        }
    }

    fun changeStatus(target: BookingStatus) {
        viewModelScope.launch {
            val before = (state.value as? UIState.Success)?.data?.status.orEmpty()
            repository.changeStatus(id, target)
                .onSuccess {
                    analytics.log(
                        "booking_status_changed",
                        mapOf("from" to before, "to" to target.name)
                    )
                    when (target) {
                        BookingStatus.IN_PROGRESS -> LocationSharing.start(context, id)
                        BookingStatus.COMPLETED, BookingStatus.CANCELLED -> LocationSharing.stop(context, id)
                        else -> Unit
                    }
                }
                .onFailure { _events.send(it.message ?: "Could not change status") }
        }
    }
}
