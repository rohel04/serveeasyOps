package com.example.serveeasyops.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.example.serveeasyops.data.model.Booking
import com.example.serveeasyops.data.model.PendingChange

@Database(entities = [Booking::class, PendingChange::class], version = 1, exportSchema = false)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun bookingDao(): BookingDao
    abstract fun pendingChangeDao(): PendingChangeDao
}
