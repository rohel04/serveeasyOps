package com.example.serveeasyops.features.map.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.serveeasyops.core.analytics.Analytics
import com.example.serveeasyops.data.model.Booking
import com.example.serveeasyops.domain.repository.BookingRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class MapViewModel @Inject constructor(
    repository: BookingRepository,
    analytics: Analytics
) : ViewModel() {

    val bookings: StateFlow<List<Booking>> = repository.observeToday()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        analytics.log("map_opened")
    }
}
