package com.example.serveeasyops.core.notification

import com.example.serveeasyops.data.model.LiveEvent
import com.example.serveeasyops.domain.repository.BookingRepository
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import javax.inject.Inject

@AndroidEntryPoint
class ServeEasyMessagingService : FirebaseMessagingService() {

    @Inject lateinit var repository: BookingRepository
    @Inject lateinit var notifier: Notifier
    @Inject lateinit var registrar: DeviceRegistrar

    override fun onNewToken(token: String) {
        registrar.send(token)
    }

    override fun onMessageReceived(message: RemoteMessage) {
        val id = message.data["booking_id"] ?: return
        runBlocking(Dispatchers.IO) {
            when (message.data["type"]) {
                "new_booking" -> {
                    repository.refreshOne(id)
                    notifier.showBooking(
                        Channels.NEW_BOOKING,
                        "New booking",
                        message.data["customer"] ?: "A new booking needs confirmation",
                        id
                    )
                }

                "booking_cancelled" -> {
                    repository.applyLive(LiveEvent("status_changed", bookingId = id, status = "CANCELLED"))
                    notifier.showBooking(
                        Channels.CANCELLED,
                        "Booking cancelled",
                        "The customer cancelled booking $id",
                        id
                    )
                }
            }
        }
    }
}
