package com.example.serveeasyops

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.serveeasyops.data.local.AppDatabase
import com.example.serveeasyops.data.local.BookingDao
import com.example.serveeasyops.data.model.Booking
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BookingDaoTest {

    private lateinit var db: AppDatabase
    private lateinit var dao: BookingDao

    private fun booking(id: String, name: String, status: String, slot: String) = Booking(
        id = id,
        customerName = name,
        serviceName = "AC Repair",
        slot = slot,
        address = "Kathmandu",
        lat = 27.7,
        lng = 85.3,
        status = status
    )

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        dao = db.bookingDao()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun observeFiltersByStatusDateAndCustomerName() = runBlocking {
        dao.upsert(
            listOf(
                booking("1", "Anita Sharma", "PENDING", "2026-12-02T09:00"),
                booking("2", "Bikash Thapa", "CONFIRMED", "2026-12-02T10:00"),
                booking("3", "Anita Rai", "PENDING", "2026-12-09T10:00")
            )
        )

        val all = dao.observe(null, "0000-01-01", "9999-12-31", "").first()
        val pendingToday = dao.observe("PENDING", "2026-12-02", "2026-12-02", "").first()
        val byName = dao.observe(null, "0000-01-01", "9999-12-31", "anita").first()

        assertEquals(3, all.size)
        assertEquals(listOf("1"), pendingToday.map { it.id })
        assertEquals(listOf("1", "3"), byName.map { it.id })
    }

    @Test
    fun setStatusChangesOnlyThatBooking() = runBlocking {
        dao.upsert(
            listOf(
                booking("1", "Anita", "PENDING", "2026-12-02T09:00"),
                booking("2", "Bikash", "PENDING", "2026-12-02T10:00")
            )
        )

        dao.setStatus("1", "CONFIRMED")

        assertEquals("CONFIRMED", dao.find("1")?.status)
        assertEquals("PENDING", dao.find("2")?.status)
    }
}
