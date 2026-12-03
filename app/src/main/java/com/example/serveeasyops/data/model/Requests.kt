package com.example.serveeasyops.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class StatusRequest(val status: String)

@Serializable
data class LocationRequest(
    val lat: Double,
    val lng: Double,
    @SerialName("booking_id") val bookingId: String,
    @SerialName("recorded_at") val recordedAt: String
)

@Serializable
data class DeviceRequest(val token: String)
