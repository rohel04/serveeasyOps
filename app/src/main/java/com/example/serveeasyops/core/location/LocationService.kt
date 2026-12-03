package com.example.serveeasyops.core.location

import android.Manifest
import android.annotation.SuppressLint
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.location.Location
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.example.serveeasyops.R
import com.example.serveeasyops.core.notification.Channels
import com.example.serveeasyops.data.model.LocationRequest
import com.example.serveeasyops.data.remote.ApiService
import com.example.serveeasyops.domain.repository.BookingRepository
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.Task
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import java.time.Instant
import javax.inject.Inject
import kotlin.coroutines.resume

@AndroidEntryPoint
class LocationService : Service() {

    @Inject lateinit var api: ApiService
    @Inject lateinit var repository: BookingRepository

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var job: Job? = null
    private var bookingId: String? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val id = intent?.getStringExtra(EXTRA_BOOKING_ID)
        if (intent?.action == ACTION_STOP) {
            if (id == null || id == bookingId) stopSharing()
            return START_NOT_STICKY
        }
        if (id == null || !LocationSharing.hasPermission(this)) {
            stopSelf()
            return START_NOT_STICKY
        }
        bookingId = id
        ServiceCompat.startForeground(
            this,
            NOTIFICATION_ID,
            buildNotification(),
            ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
        )
        job?.cancel()
        job = scope.launch {
            while (true) {
                val booking = repository.observeBooking(id).first()
                if (booking?.status != "IN_PROGRESS") {
                    stopSharing()
                    break
                }
                sendLocation(id)
                delay(INTERVAL_MS)
            }
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    private fun stopSharing() {
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    @SuppressLint("MissingPermission")
    private suspend fun sendLocation(id: String) {
        val client = LocationServices.getFusedLocationProviderClient(this)
        val location = client.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null).awaitOrNull()
            ?: return
        runCatching {
            api.sendLocation(
                LocationRequest(
                    lat = location.latitude,
                    lng = location.longitude,
                    bookingId = id,
                    recordedAt = Instant.now().toString()
                )
            )
        }
    }

    private fun buildNotification() = NotificationCompat.Builder(this, Channels.LOCATION)
        .setSmallIcon(R.mipmap.ic_launcher)
        .setContentTitle("Sharing your location")
        .setContentText("Booking $bookingId is in progress")
        .setOngoing(true)
        .addAction(0, "Stop", stopIntent())
        .build()

    private fun stopIntent(): PendingIntent {
        val intent = Intent(this, LocationService::class.java).setAction(ACTION_STOP)
        return PendingIntent.getService(
            this,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private suspend fun Task<Location>.awaitOrNull(): Location? =
        suspendCancellableCoroutine { continuation ->
            addOnSuccessListener { continuation.resume(it) }
            addOnFailureListener { continuation.resume(null) }
        }

    companion object {
        const val ACTION_STOP = "com.example.serveeasyops.STOP_LOCATION"
        const val EXTRA_BOOKING_ID = "booking_id"
        private const val NOTIFICATION_ID = 1001
        private const val INTERVAL_MS = 60_000L
    }
}

object LocationSharing {

    fun hasPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED

    fun start(context: Context, bookingId: String) {
        if (!hasPermission(context)) return
        val intent = Intent(context, LocationService::class.java)
            .putExtra(LocationService.EXTRA_BOOKING_ID, bookingId)
        ContextCompat.startForegroundService(context, intent)
    }

    fun stop(context: Context, bookingId: String) {
        val intent = Intent(context, LocationService::class.java)
            .setAction(LocationService.ACTION_STOP)
            .putExtra(LocationService.EXTRA_BOOKING_ID, bookingId)
        context.startService(intent)
    }
}
