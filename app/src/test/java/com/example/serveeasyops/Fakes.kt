package com.example.serveeasyops

import com.example.serveeasyops.core.analytics.Analytics
import com.example.serveeasyops.data.local.BookingDao
import com.example.serveeasyops.data.local.PendingChangeDao
import com.example.serveeasyops.data.local.SyncPrefs
import com.example.serveeasyops.data.model.Booking
import com.example.serveeasyops.data.model.BookingPage
import com.example.serveeasyops.data.model.DeviceRequest
import com.example.serveeasyops.data.model.LocationRequest
import com.example.serveeasyops.data.model.LoginRequest
import com.example.serveeasyops.data.model.LoginResponse
import com.example.serveeasyops.data.model.PendingChange
import com.example.serveeasyops.data.model.StatusRequest
import com.example.serveeasyops.data.remote.ApiService
import com.example.serveeasyops.domain.repository.SyncScheduler
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import retrofit2.HttpException
import retrofit2.Response

fun booking(id: String, status: String = "PENDING", slot: String = "2026-12-02T10:00") = Booking(
    id = id,
    customerName = "Customer $id",
    serviceName = "AC Repair",
    slot = slot,
    address = "Kathmandu",
    lat = 27.7,
    lng = 85.3,
    status = status
)

fun httpError(code: Int) = HttpException(
    Response.error<Any>(code, "{}".toResponseBody("application/json".toMediaType()))
)

class FakeBookingDao : BookingDao {
    val rows = MutableStateFlow<List<Booking>>(emptyList())

    override fun observe(status: String?, from: String, to: String, query: String): Flow<List<Booking>> =
        rows.map { list ->
            list.filter { status == null || it.status == status }
                .filter { it.slot.take(10) in from..to }
                .filter { it.customerName.contains(query, ignoreCase = true) }
        }

    override fun observeOne(id: String): Flow<Booking?> = rows.map { list -> list.firstOrNull { it.id == id } }

    override suspend fun find(id: String): Booking? = rows.value.firstOrNull { it.id == id }

    override fun observeDay(date: String): Flow<List<Booking>> =
        rows.map { list -> list.filter { it.slot.take(10) == date } }

    override fun observePendingCount(): Flow<Int> =
        rows.map { list -> list.count { it.status == "PENDING" } }

    override suspend fun upsert(bookings: List<Booking>) {
        bookings.forEach { upsert(it) }
    }

    override suspend fun upsert(booking: Booking) {
        rows.value = rows.value.filter { it.id != booking.id } + booking
    }

    override suspend fun setStatus(id: String, status: String) {
        rows.value = rows.value.map { if (it.id == id) it.copy(status = status) else it }
    }
}

class FakePendingChangeDao : PendingChangeDao {
    val rows = MutableStateFlow<List<PendingChange>>(emptyList())
    private var nextId = 1L

    override suspend fun insert(change: PendingChange) {
        rows.value = rows.value + change.copy(id = nextId++)
    }

    override suspend fun waiting(): List<PendingChange> = rows.value.filter { !it.failed }

    override fun observeFailed(): Flow<List<PendingChange>> = rows.map { list -> list.filter { it.failed } }

    override suspend fun delete(id: Long) {
        rows.value = rows.value.filter { it.id != id }
    }

    override suspend fun markFailed(id: Long, reason: String) {
        rows.value = rows.value.map { if (it.id == id) it.copy(failed = true, reason = reason) else it }
    }
}

class FakeSyncPrefs : SyncPrefs {
    private val synced = MutableStateFlow<Long?>(null)
    override val lastSynced: Flow<Long?> = synced

    override suspend fun markSynced() {
        synced.value = 1L
    }
}

class FakeScheduler : SyncScheduler {
    var scheduled = 0

    override fun schedule() {
        scheduled++
    }
}

class FakeAnalytics : Analytics {
    val errors = mutableListOf<Throwable>()
    val events = mutableListOf<String>()

    override fun log(event: String, params: Map<String, String>) {
        events += event
    }

    override fun recordError(error: Throwable) {
        errors += error
    }
}

class FakeApi : ApiService {
    var statusResult: (String, String) -> Booking = { id, status -> booking(id, status) }
    var statusError: Throwable? = null
    var page = BookingPage(emptyList(), 1, 1)
    var pageError: Throwable? = null
    val statusCalls = mutableListOf<Pair<String, String>>()

    override suspend fun login(request: LoginRequest): LoginResponse = error("not used")

    override suspend fun getBookings(
        status: String?,
        from: String?,
        to: String?,
        query: String?,
        page: Int
    ): BookingPage {
        pageError?.let { throw it }
        return this.page
    }

    override suspend fun getBooking(id: String): Booking = booking(id)

    override suspend fun updateStatus(id: String, request: StatusRequest): Booking {
        statusCalls += id to request.status
        statusError?.let { throw it }
        return statusResult(id, request.status)
    }

    override suspend fun sendLocation(request: LocationRequest) = Unit

    override suspend fun registerDevice(request: DeviceRequest) = Unit
}
