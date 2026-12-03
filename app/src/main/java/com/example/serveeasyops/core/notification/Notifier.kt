package com.example.serveeasyops.core.notification

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.net.toUri
import com.example.serveeasyops.MainActivity
import com.example.serveeasyops.R
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

object Channels {
    const val NEW_BOOKING = "new_booking"
    const val CANCELLED = "booking_cancelled"
    const val LOCATION = "location_sharing"
}

@Singleton
class Notifier @Inject constructor(@ApplicationContext private val context: Context) {

    fun createChannels() {
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(
                Channels.NEW_BOOKING,
                context.getString(R.string.channel_new_booking),
                NotificationManager.IMPORTANCE_HIGH
            )
        )
        manager.createNotificationChannel(
            NotificationChannel(
                Channels.CANCELLED,
                context.getString(R.string.channel_cancelled),
                NotificationManager.IMPORTANCE_DEFAULT
            )
        )
        manager.createNotificationChannel(
            NotificationChannel(
                Channels.LOCATION,
                context.getString(R.string.channel_location),
                NotificationManager.IMPORTANCE_LOW
            )
        )
    }

    fun showBooking(channel: String, title: String, text: String, bookingId: String) {
        val allowed = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        if (!allowed) return

        val intent = Intent(
            Intent.ACTION_VIEW,
            "serveeasyops://bookings/$bookingId".toUri(),
            context,
            MainActivity::class.java
        )
        val pending = PendingIntent.getActivity(
            context,
            bookingId.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(pending)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(context).notify(bookingId.hashCode(), notification)
    }
}
