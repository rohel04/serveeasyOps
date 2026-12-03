package com.example.serveeasyops.domain.repository

import com.example.serveeasyops.data.model.Booking
import com.example.serveeasyops.data.model.LiveEvent
import com.example.serveeasyops.data.model.PendingChange
import com.example.serveeasyops.domain.model.BookingStatus
import com.example.serveeasyops.domain.model.DateRange
import kotlinx.coroutines.flow.Flow

interface BookingRepository {
    fun observeBookings(status: BookingStatus?, range: DateRange, query: String): Flow<List<Booking>>
    fun observeBooking(id: String): Flow<Booking?>
    fun observeToday(): Flow<List<Booking>>
    fun observePendingCount(): Flow<Int>
    fun observeLastSynced(): Flow<Long?>
    fun observeConflicts(): Flow<List<PendingChange>>
    suspend fun refresh(page: Int): Result<Boolean>
    suspend fun refreshOne(id: String): Result<Unit>
    suspend fun changeStatus(id: String, target: BookingStatus): Result<Unit>
    suspend fun dismissConflict(id: Long)
    suspend fun applyLive(event: LiveEvent)
    suspend fun syncPending(): Boolean
}
