package com.example.serveeasyops.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class LiveEvent(
    val type: String,
    val booking: Booking? = null,
    @SerialName("booking_id") val bookingId: String? = null,
    val status: String? = null
)
