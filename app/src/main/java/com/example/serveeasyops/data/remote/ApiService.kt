package com.example.serveeasyops.data.remote

import com.example.serveeasyops.data.model.Booking
import com.example.serveeasyops.data.model.BookingPage
import com.example.serveeasyops.data.model.DeviceRequest
import com.example.serveeasyops.data.model.LocationRequest
import com.example.serveeasyops.data.model.LoginRequest
import com.example.serveeasyops.data.model.LoginResponse
import com.example.serveeasyops.data.model.StatusRequest
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface ApiService {
    @POST("auth/login")
    suspend fun login(@Body request: LoginRequest): LoginResponse

    @GET("admin/bookings")
    suspend fun getBookings(
        @Query("status") status: String? = null,
        @Query("from") from: String? = null,
        @Query("to") to: String? = null,
        @Query("q") query: String? = null,
        @Query("page") page: Int
    ): BookingPage

    @GET("admin/bookings/{id}")
    suspend fun getBooking(@Path("id") id: String): Booking

    @PATCH("admin/bookings/{id}/status")
    suspend fun updateStatus(@Path("id") id: String, @Body request: StatusRequest): Booking

    @POST("staff/location")
    suspend fun sendLocation(@Body request: LocationRequest)

    @POST("devices")
    suspend fun registerDevice(@Body request: DeviceRequest)
}
