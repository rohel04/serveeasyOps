package com.example.serveeasyops.data.repository

import com.example.serveeasyops.core.analytics.Analytics
import com.example.serveeasyops.data.local.BookingDao
import com.example.serveeasyops.data.local.PendingChangeDao
import com.example.serveeasyops.data.local.SyncPrefs
import com.example.serveeasyops.data.model.Booking
import com.example.serveeasyops.data.model.LiveEvent
import com.example.serveeasyops.data.model.PendingChange
import com.example.serveeasyops.data.model.StatusRequest
import com.example.serveeasyops.data.remote.ApiService
import com.example.serveeasyops.domain.model.BookingStatus
import com.example.serveeasyops.domain.model.DateRange
import com.example.serveeasyops.domain.repository.BookingRepository
import com.example.serveeasyops.domain.repository.SyncScheduler
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import retrofit2.HttpException
import java.io.IOException
import java.time.LocalDate
import javax.inject.Inject

class BookingRepositoryImpl @Inject constructor(
    private val api: ApiService,
    private val dao: BookingDao,
    private val pendingDao: PendingChangeDao,
    private val prefs: SyncPrefs,
    private val scheduler: SyncScheduler,
    private val analytics: Analytics
) : BookingRepository {

    override fun observeBookings(
        status: BookingStatus?,
        range: DateRange,
        query: String
    ): Flow<List<Booking>> {
        val today = LocalDate.now()
        return dao.observe(status?.name, range.from(today), range.to(today), query)
    }

    override fun observeBooking(id: String): Flow<Booking?> = dao.observeOne(id)

    override fun observeToday(): Flow<List<Booking>> = dao.observeDay(LocalDate.now().toString())

    override fun observePendingCount(): Flow<Int> = dao.observePendingCount()

    override fun observeLastSynced(): Flow<Long?> = prefs.lastSynced

    override fun observeConflicts(): Flow<List<PendingChange>> = pendingDao.observeFailed()

    override suspend fun refresh(page: Int): Result<Boolean> = safeCall(analytics) {
        val result = api.getBookings(page = page)
        dao.upsert(merge(result.items))
        if (page == 1) prefs.markSynced()
        result.page < result.totalPages
    }

    override suspend fun refreshOne(id: String): Result<Unit> = safeCall(analytics) {
        val booking = api.getBooking(id)
        dao.upsert(merge(listOf(booking)))
    }

    override suspend fun changeStatus(id: String, target: BookingStatus): Result<Unit> {
        val booking = dao.find(id)
            ?: return Result.failure(Exception("Booking not found"))
        val current = BookingStatus.from(booking.status)
            ?: return Result.failure(Exception("Unknown status"))
        if (!current.canMoveTo(target)) {
            return Result.failure(Exception("Cannot move from $current to $target"))
        }
        dao.setStatus(id, target.name)
        pendingDao.insert(
            PendingChange(bookingId = id, newStatus = target.name, oldStatus = current.name)
        )
        scheduler.schedule()
        return Result.success(Unit)
    }

    override suspend fun dismissConflict(id: Long) = pendingDao.delete(id)

    override suspend fun applyLive(event: LiveEvent) {
        val booking = event.booking
        val id = event.bookingId
        val status = event.status
        if (booking != null) {
            dao.upsert(merge(listOf(booking)))
        } else if (id != null && status != null) {
            val hasWaiting = pendingDao.waiting().any { it.bookingId == id }
            if (!hasWaiting) dao.setStatus(id, status)
        }
    }

    override suspend fun syncPending(): Boolean {
        val failedBookings = mutableSetOf<String>()
        for (change in pendingDao.waiting()) {
            if (change.bookingId in failedBookings) {
                pendingDao.markFailed(change.id, "Skipped after an earlier change was rejected")
                continue
            }
            try {
                val updated = api.updateStatus(change.bookingId, StatusRequest(change.newStatus))
                pendingDao.delete(change.id)
                dao.upsert(merge(listOf(updated)))
            } catch (e: CancellationException) {
                throw e
            } catch (e: HttpException) {
                analytics.recordError(e)
                if (e.code() == 401) return true
                if (e.code() >= 500) return false
                dao.setStatus(change.bookingId, change.oldStatus)
                pendingDao.markFailed(
                    change.id,
                    "Change to ${change.newStatus} was rejected (${e.code()}). " +
                        "Reverted to ${change.oldStatus}."
                )
                failedBookings += change.bookingId
            } catch (e: IOException) {
                return false
            }
        }
        return true
    }

    private suspend fun merge(items: List<Booking>): List<Booking> {
        val waiting = pendingDao.waiting().associateBy { it.bookingId }
        return items.map { item ->
            val old = dao.find(item.id)
            item.copy(
                status = waiting[item.id]?.newStatus ?: item.status,
                history = item.history.ifEmpty { old?.history.orEmpty() }
            )
        }
    }
}
