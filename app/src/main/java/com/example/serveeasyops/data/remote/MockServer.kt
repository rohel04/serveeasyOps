package com.example.serveeasyops.data.remote

import com.example.serveeasyops.data.model.Booking
import com.example.serveeasyops.data.model.BookingPage
import com.example.serveeasyops.data.model.LiveEvent
import com.example.serveeasyops.data.model.LoginRequest
import com.example.serveeasyops.data.model.LoginResponse
import com.example.serveeasyops.data.model.StatusChange
import com.example.serveeasyops.data.model.StatusRequest
import com.example.serveeasyops.data.model.UserInfo
import com.example.serveeasyops.domain.model.BookingStatus
import kotlinx.serialization.json.Json
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import java.time.LocalDate
import java.time.LocalDateTime
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MockServer @Inject constructor(private val json: Json) : Interceptor {

    private val bookings = seed().toMutableList()
    private var nextNumber = bookings.size + 1
    private var tick = 0

    override fun intercept(chain: Interceptor.Chain): Response {
        Thread.sleep(LATENCY_MS)
        return handle(chain.request())
    }

    @Synchronized
    fun nextEvent(): LiveEvent {
        tick++
        val movable = bookings.filter { it.id != STALE_ID && BookingStatus.from(it.status)?.isFinal == false }
        if (tick % 2 == 1 || movable.isEmpty()) {
            val booking = newBooking()
            bookings.add(booking)
            return LiveEvent(type = "booking_created", booking = booking)
        }
        val target = movable.random()
        val next = BookingStatus.from(target.status)!!.next.first()
        bookings[bookings.indexOf(target)] = target.withStatus(next)
        return LiveEvent(type = "status_changed", bookingId = target.id, status = next.name)
    }

    @Synchronized
    private fun handle(request: Request): Response {
        val parts = request.url.encodedPath.trim('/').split("/")
        val method = request.method

        if (method == "POST" && parts == listOf("auth", "login")) return login(request)

        val role = roleOf(request) ?: return fail(request, 401, "Missing or invalid token")
        if (role != "ADMIN" && role != "STAFF") return fail(request, 403, "Role not allowed")

        return when {
            method == "GET" && parts == listOf("admin", "bookings") -> list(request)
            method == "GET" && parts.size == 3 && parts[1] == "bookings" -> detail(request, parts[2])
            method == "PATCH" && parts.size == 4 && parts[3] == "status" ->
                updateStatus(request, parts[2])

            method == "POST" && parts == listOf("staff", "location") -> ok(request, "{}")
            method == "POST" && parts == listOf("devices") -> ok(request, "{}")
            else -> fail(request, 404, "Unknown endpoint")
        }
    }

    private fun login(request: Request): Response {
        val body = runCatching {
            json.decodeFromString<LoginRequest>(readBody(request))
        }.getOrNull() ?: return fail(request, 400, "Invalid body")

        val user = when (body.email to body.password) {
            "admin@serveeasy.com" to "admin123" -> UserInfo("u-1", "Asha Admin", "ADMIN")
            "staff@serveeasy.com" to "staff123" -> UserInfo("u-2", "Sam Staff", "STAFF")
            "customer@serveeasy.com" to "customer123" ->
                return fail(request, 403, "Role not allowed")

            else -> return fail(request, 401, "Invalid credentials")
        }
        val response = LoginResponse("mock-token-${user.role}", 3600, user)
        return ok(request, json.encodeToString(LoginResponse.serializer(), response))
    }

    private fun list(request: Request): Response {
        val url = request.url
        val query = url.queryParameter("q").orEmpty()
        if (query == "error500") return fail(request, 500, "Server exploded")
        val status = url.queryParameter("status")
        val from = url.queryParameter("from") ?: "0000-01-01"
        val to = url.queryParameter("to") ?: "9999-12-31"
        val page = url.queryParameter("page")?.toIntOrNull() ?: 1

        val filtered = bookings
            .filter { status == null || it.status == status }
            .filter { it.slot.take(10) in from..to }
            .filter { it.customerName.contains(query, ignoreCase = true) }
            .sortedBy { it.slot }
        val totalPages = maxOf(1, (filtered.size + PAGE_SIZE - 1) / PAGE_SIZE)
        val items = filtered.drop((page - 1) * PAGE_SIZE).take(PAGE_SIZE)
        return ok(request, json.encodeToString(BookingPage.serializer(), BookingPage(items, page, totalPages)))
    }

    private fun detail(request: Request, id: String): Response {
        val booking = bookings.firstOrNull { it.id == id } ?: return fail(request, 404, "Booking not found")
        return ok(request, json.encodeToString(Booking.serializer(), booking))
    }

    private fun updateStatus(request: Request, id: String): Response {
        val body = runCatching {
            json.decodeFromString<StatusRequest>(readBody(request))
        }.getOrNull() ?: return fail(request, 400, "Invalid body")
        val target = BookingStatus.from(body.status) ?: return fail(request, 400, "Unknown status")
        val index = bookings.indexOfFirst { it.id == id }
        if (index < 0) return fail(request, 404, "Booking not found")

        val current = BookingStatus.from(bookings[index].status)!!
        if (id == STALE_ID || !current.canMoveTo(target)) {
            return fail(request, 409, "Booking was changed by someone else")
        }
        bookings[index] = bookings[index].withStatus(target)
        return ok(request, json.encodeToString(Booking.serializer(), bookings[index]))
    }

    private fun roleOf(request: Request): String? {
        val header = request.header("Authorization") ?: return null
        val token = header.removePrefix("Bearer ")
        return if (token.startsWith(TOKEN_PREFIX)) token.removePrefix(TOKEN_PREFIX) else null
    }

    private fun readBody(request: Request): String {
        val buffer = Buffer()
        request.body?.writeTo(buffer)
        return buffer.readUtf8()
    }

    private fun ok(request: Request, body: String) = respond(request, 200, body)

    private fun fail(request: Request, code: Int, message: String) =
        respond(request, code, "{\"message\":\"$message\"}")

    private fun respond(request: Request, code: Int, body: String): Response =
        Response.Builder()
            .request(request)
            .protocol(Protocol.HTTP_1_1)
            .code(code)
            .message(if (code < 400) "OK" else "Error")
            .body(body.toResponseBody("application/json".toMediaType()))
            .build()

    private fun Booking.withStatus(status: BookingStatus) = copy(
        status = status.name,
        history = history + StatusChange(status.name, LocalDateTime.now().withNano(0).toString())
    )

    private fun newBooking(): Booking {
        val number = nextNumber++
        val slot = LocalDate.now().atTime(9 + number % 8, 0).toString()
        return Booking(
            id = "b-%02d".format(number),
            customerName = "New Customer $number",
            serviceName = "Deep Cleaning",
            slot = slot,
            address = "Lazimpat, Kathmandu",
            lat = 27.7172 + (number % 5) * 0.004,
            lng = 85.3240 + (number % 5) * 0.004,
            notes = "Created by the mock server",
            status = "PENDING",
            history = listOf(StatusChange("PENDING", LocalDateTime.now().withNano(0).toString()))
        )
    }

    private fun seed(): List<Booking> {
        val today = LocalDate.now()
        fun booking(
            number: Int,
            customer: String,
            service: String,
            dayOffset: Long,
            hour: Int,
            status: String,
            address: String,
            lat: Double,
            lng: Double,
            notes: String = ""
        ): Booking {
            val slot = today.plusDays(dayOffset).atTime(hour, 0).toString()
            val history = buildList {
                add(StatusChange("PENDING", today.plusDays(dayOffset - 1).atTime(8, 0).toString()))
                if (status != "PENDING") add(StatusChange(status, slot))
            }
            return Booking("b-%02d".format(number), customer, service, slot, address, lat, lng, notes, status, history)
        }
        return listOf(
            booking(1, "Anita Sharma", "AC Repair", 0, 9, "PENDING", "Baneshwor, Kathmandu", 27.6915, 85.3420, "Gate code 4421"),
            booking(2, "Bikash Thapa", "Deep Cleaning", 0, 10, "PENDING", "Thamel, Kathmandu", 27.7154, 85.3123),
            booking(3, "Chandra Rai", "Plumbing", 0, 11, "CONFIRMED", "Patan, Lalitpur", 27.6710, 85.3188, "Bring spare valve"),
            booking(4, "Deepa Gurung", "AC Repair", 0, 13, "CONFIRMED", "Boudha, Kathmandu", 27.7215, 85.3620),
            booking(5, "Eshan Joshi", "Electrical", 0, 14, "IN_PROGRESS", "Koteshwor, Kathmandu", 27.6780, 85.3490),
            booking(6, "Farida Khan", "Deep Cleaning", 0, 16, "PENDING", "Kalanki, Kathmandu", 27.6933, 85.2810),
            booking(7, "Gita Basnet", "Plumbing", 0, 17, "CONFIRMED", "Maharajgunj, Kathmandu", 27.7396, 85.3300, "Stale demo: server rejects with 409"),
            booking(8, "Hari Karki", "AC Repair", 1, 9, "PENDING", "Bhaktapur", 27.6710, 85.4298),
            booking(9, "Ishwor Lama", "Electrical", 1, 12, "CONFIRMED", "Jorpati, Kathmandu", 27.7200, 85.3790),
            booking(10, "Januka Poudel", "Deep Cleaning", 2, 10, "PENDING", "Kirtipur", 27.6780, 85.2780),
            booking(11, "Kamal Adhikari", "Plumbing", -1, 15, "COMPLETED", "Sanepa, Lalitpur", 27.6830, 85.3050),
            booking(12, "Laxmi Maharjan", "AC Repair", -2, 11, "CANCELLED", "Balaju, Kathmandu", 27.7340, 85.3040)
        )
    }

    private companion object {
        const val LATENCY_MS = 400L
        const val PAGE_SIZE = 5
        const val TOKEN_PREFIX = "mock-token-"
        const val STALE_ID = "b-07"
    }
}
