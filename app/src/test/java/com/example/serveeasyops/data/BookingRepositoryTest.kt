package com.example.serveeasyops.data

import com.example.serveeasyops.FakeAnalytics
import com.example.serveeasyops.FakeApi
import com.example.serveeasyops.FakeBookingDao
import com.example.serveeasyops.FakePendingChangeDao
import com.example.serveeasyops.FakeScheduler
import com.example.serveeasyops.FakeSyncPrefs
import com.example.serveeasyops.booking
import com.example.serveeasyops.data.model.BookingPage
import com.example.serveeasyops.data.model.LiveEvent
import com.example.serveeasyops.data.repository.BookingRepositoryImpl
import com.example.serveeasyops.domain.model.BookingStatus
import com.example.serveeasyops.httpError
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class BookingRepositoryTest {

    private lateinit var api: FakeApi
    private lateinit var dao: FakeBookingDao
    private lateinit var pending: FakePendingChangeDao
    private lateinit var scheduler: FakeScheduler
    private lateinit var analytics: FakeAnalytics
    private lateinit var repository: BookingRepositoryImpl

    @Before
    fun setUp() {
        api = FakeApi()
        dao = FakeBookingDao()
        pending = FakePendingChangeDao()
        scheduler = FakeScheduler()
        analytics = FakeAnalytics()
        repository = BookingRepositoryImpl(api, dao, pending, FakeSyncPrefs(), scheduler, analytics)
    }

    @Test
    fun refreshStoresBookingsInTheDatabase() = runTest {
        api.page = BookingPage(listOf(booking("b1"), booking("b2")), page = 1, totalPages = 2)

        val result = repository.refresh(1)

        assertEquals(true, result.getOrNull())
        assertEquals(2, dao.rows.value.size)
    }

    @Test
    fun refreshFailureBecomesAFriendlyMessageAndIsReported() = runTest {
        api.pageError = httpError(500)

        val result = repository.refresh(1)

        assertTrue(result.isFailure)
        assertEquals("Server error 500", result.exceptionOrNull()?.message)
        assertEquals(1, analytics.errors.size)
    }

    @Test
    fun changeStatusUpdatesRoomAndQueuesTheChange() = runTest {
        dao.upsert(booking("b1", "PENDING"))

        val result = repository.changeStatus("b1", BookingStatus.CONFIRMED)

        assertTrue(result.isSuccess)
        assertEquals("CONFIRMED", dao.find("b1")?.status)
        assertEquals(1, pending.waiting().size)
        assertEquals(1, scheduler.scheduled)
    }

    @Test
    fun changeStatusRejectsATransitionTheRulesDoNotAllow() = runTest {
        dao.upsert(booking("b1", "PENDING"))

        val result = repository.changeStatus("b1", BookingStatus.COMPLETED)

        assertTrue(result.isFailure)
        assertEquals("PENDING", dao.find("b1")?.status)
        assertTrue(pending.waiting().isEmpty())
        assertEquals(0, scheduler.scheduled)
    }

    @Test
    fun syncSendsQueuedChangesAndClearsTheQueue() = runTest {
        dao.upsert(booking("b1", "PENDING"))
        repository.changeStatus("b1", BookingStatus.CONFIRMED)

        val done = repository.syncPending()

        assertTrue(done)
        assertEquals(listOf("b1" to "CONFIRMED"), api.statusCalls)
        assertTrue(pending.rows.value.isEmpty())
        assertEquals("CONFIRMED", dao.find("b1")?.status)
    }

    @Test
    fun conflictRollsBackTheLocalStatusAndKeepsTheFailureForTheUser() = runTest {
        dao.upsert(booking("b1", "PENDING"))
        repository.changeStatus("b1", BookingStatus.CONFIRMED)
        api.statusError = httpError(409)

        val done = repository.syncPending()

        assertTrue(done)
        assertEquals("PENDING", dao.find("b1")?.status)
        val failed = pending.rows.value.single()
        assertTrue(failed.failed)
        assertTrue(failed.reason.contains("409"))
    }

    @Test
    fun laterChangesOnTheSameBookingFailWithTheRejectedOne() = runTest {
        dao.upsert(booking("b1", "PENDING"))
        repository.changeStatus("b1", BookingStatus.CONFIRMED)
        repository.changeStatus("b1", BookingStatus.IN_PROGRESS)
        api.statusError = httpError(409)

        repository.syncPending()

        assertEquals("PENDING", dao.find("b1")?.status)
        assertEquals(2, pending.rows.value.count { it.failed })
        assertEquals(1, api.statusCalls.size)
    }

    @Test
    fun serverErrorKeepsTheQueueForARetry() = runTest {
        dao.upsert(booking("b1", "PENDING"))
        repository.changeStatus("b1", BookingStatus.CONFIRMED)
        api.statusError = httpError(500)

        val done = repository.syncPending()

        assertFalse(done)
        assertEquals(1, pending.waiting().size)
        assertEquals("CONFIRMED", dao.find("b1")?.status)
    }

    @Test
    fun refreshDoesNotOverwriteAStatusThatIsStillWaitingToSync() = runTest {
        dao.upsert(booking("b1", "PENDING"))
        repository.changeStatus("b1", BookingStatus.CONFIRMED)
        api.page = BookingPage(listOf(booking("b1", "PENDING")), 1, 1)

        repository.refresh(1)

        assertEquals("CONFIRMED", dao.find("b1")?.status)
    }

    @Test
    fun liveEventsUpdateTheDatabase() = runTest {
        dao.upsert(booking("b1", "PENDING"))

        repository.applyLive(LiveEvent("booking_created", booking = booking("b2")))
        repository.applyLive(LiveEvent("status_changed", bookingId = "b1", status = "CONFIRMED"))

        assertEquals(2, dao.rows.value.size)
        assertEquals("CONFIRMED", dao.find("b1")?.status)
    }
}
