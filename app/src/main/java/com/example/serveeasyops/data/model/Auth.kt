package com.example.serveeasyops.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class LoginRequest(val email: String, val password: String)

@Serializable
data class UserInfo(val id: String, val name: String, val role: String)

@Serializable
data class LoginResponse(
    @SerialName("access_token") val accessToken: String,
    @SerialName("expires_in") val expiresIn: Long,
    val user: UserInfo
)

data class Session(val token: String, val role: String, val name: String, val expiresAt: Long)
