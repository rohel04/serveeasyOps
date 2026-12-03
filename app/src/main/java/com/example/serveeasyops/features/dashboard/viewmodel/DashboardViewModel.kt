package com.example.serveeasyops.features.dashboard.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.serveeasyops.core.flutter.CatalogueBridge
import com.example.serveeasyops.domain.model.BookingStatus
import com.example.serveeasyops.domain.repository.AuthRepository
import com.example.serveeasyops.domain.repository.BookingRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class DashboardState(
    val pending: Int = 0,
    val confirmed: Int = 0,
    val inProgress: Int = 0,
    val lastSynced: Long? = null
)

@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val repository: BookingRepository,
    private val auth: AuthRepository,
    private val catalogueBridge: CatalogueBridge
) : ViewModel() {

    val state: StateFlow<DashboardState> = combine(
        repository.observeToday(),
        repository.observeLastSynced()
    ) { today, lastSynced ->
        val counts = today.groupingBy { it.status }.eachCount()
        DashboardState(
            pending = counts[BookingStatus.PENDING.name] ?: 0,
            confirmed = counts[BookingStatus.CONFIRMED.name] ?: 0,
            inProgress = counts[BookingStatus.IN_PROGRESS.name] ?: 0,
            lastSynced = lastSynced
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DashboardState())

    private val _events = Channel<String>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    init {
        refresh()
        viewModelScope.launch { catalogueBridge.serviceSaved.collect { refresh() } }
    }

    fun refresh() {
        viewModelScope.launch {
            var page = 1
            do {
                val result = repository.refresh(page++)
                result.onFailure { _events.send(it.message ?: "Sync failed") }
            } while (result.getOrDefault(false))
        }
    }

    fun logout() = auth.logout()
}
