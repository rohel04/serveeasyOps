package com.example.serveeasyops.navigation

object Routes {
    const val LOGIN = "login"
    const val DASHBOARD = "dashboard"
    const val BOOKINGS = "bookings"
    const val MAP = "map"
    const val SERVICES = "services"
    const val BOOKING_ID = "id"
    const val BOOKING_DETAIL = "booking/{id}"
    const val DEEP_LINK = "serveeasyops://bookings/{id}"

    fun bookingDetail(id: String) = "booking/$id"
}
