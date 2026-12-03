package com.example.serveeasyops.features

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import com.example.serveeasyops.FakeAnalytics
import com.example.serveeasyops.FakeApi
import com.example.serveeasyops.FakeBookingDao
import com.example.serveeasyops.FakePendingChangeDao
import com.example.serveeasyops.FakeScheduler
import com.example.serveeasyops.FakeSyncPrefs
import com.example.serveeasyops.booking
import com.example.serveeasyops.data.model.BookingPage
import com.example.serveeasyops.data.repository.BookingRepositoryImpl
import com.example.serveeasyops.domain.model.BookingStatus
import com.example.serveeasyops.features.bookings.viewmodel.BookingListViewModel
import com.example.serveeasyops.httpError
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class BookingListViewModelTest {

    private lateinit var api: FakeApi
    private lateinit var dao: FakeBookingDao
    private lateinit var repository: BookingRepositoryImpl

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        api = FakeApi()
        dao = FakeBookingDao()
        repository = BookingRepositoryImpl(
            api,
            dao,
            FakePendingChangeDao(),
            FakeSyncPrefs(),
            FakeScheduler(),
            FakeAnalytics()
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun initialLoadFillsTheListFromTheServer() = runTest {
        api.page = BookingPage(listOf(booking("b1"), booking("b2")), 1, 1)
        val vm = BookingListViewModel(repository, SavedStateHandle())

        vm.state.test {
            var latest = awaitItem()
            while (latest.bookings.size < 2) latest = awaitItem()
            assertEquals(2, latest.bookings.size)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun statusFilterNarrowsTheList() = runTest {
        api.page = BookingPage(
            listOf(booking("b1", "PENDING"), booking("b2", "CONFIRMED")),
            1,
            1
        )
        val vm = BookingListViewModel(repository, SavedStateHandle())

        vm.state.test {
            var latest = awaitItem()
            while (latest.bookings.size < 2) latest = awaitItem()
            vm.onStatusChange(BookingStatus.CONFIRMED)
            while (latest.bookings.size != 1) latest = awaitItem()
            assertEquals("b2", latest.bookings.single().id)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun searchFiltersByCustomerName() = runTest {
        api.page = BookingPage(listOf(booking("b1"), booking("b2")), 1, 1)
        val vm = BookingListViewModel(repository, SavedStateHandle())

        vm.state.test {
            var latest = awaitItem()
            while (latest.bookings.size < 2) latest = awaitItem()
            vm.onQueryChange("b2")
            while (latest.bookings.size != 1) latest = awaitItem()
            assertEquals("b2", latest.bookings.single().id)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun failedRefreshSendsAOneOffMessage() = runTest {
        api.pageError = httpError(500)
        val vm = BookingListViewModel(repository, SavedStateHandle())

        vm.events.test {
            assertEquals("Server error 500", awaitItem())
        }
    }
}
