package com.example.serveeasyops.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
@Entity(tableName = "bookings")
data class Booking(
    @PrimaryKey val id: String,
    @SerialName("customer_name") val customerName: String,
    @SerialName("service_name") val serviceName: String,
    val slot: String,
    val address: String,
    val lat: Double,
    val lng: Double,
    val notes: String = "",
    val status: String,
    val history: List<StatusChange> = emptyList()
)

@Serializable
data class StatusChange(val status: String, val at: String)

@Serializable
data class BookingPage(
    val items: List<Booking>,
    val page: Int,
    @SerialName("total_pages") val totalPages: Int
)
