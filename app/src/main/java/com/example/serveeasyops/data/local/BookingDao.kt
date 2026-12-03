package com.example.serveeasyops.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.example.serveeasyops.data.model.Booking
import kotlinx.coroutines.flow.Flow

@Dao
interface BookingDao {
    @Query(
        "SELECT * FROM bookings " +
            "WHERE (:status IS NULL OR status = :status) " +
            "AND substr(slot, 1, 10) BETWEEN :from AND :to " +
            "AND customerName LIKE '%' || :query || '%' " +
            "ORDER BY slot"
    )
    fun observe(status: String?, from: String, to: String, query: String): Flow<List<Booking>>

    @Query("SELECT * FROM bookings WHERE id = :id")
    fun observeOne(id: String): Flow<Booking?>

    @Query("SELECT * FROM bookings WHERE id = :id")
    suspend fun find(id: String): Booking?

    @Query("SELECT * FROM bookings WHERE substr(slot, 1, 10) = :date ORDER BY slot")
    fun observeDay(date: String): Flow<List<Booking>>

    @Query("SELECT COUNT(*) FROM bookings WHERE status = 'PENDING'")
    fun observePendingCount(): Flow<Int>

    @Upsert
    suspend fun upsert(bookings: List<Booking>)

    @Upsert
    suspend fun upsert(booking: Booking)

    @Query("UPDATE bookings SET status = :status WHERE id = :id")
    suspend fun setStatus(id: String, status: String)
}
