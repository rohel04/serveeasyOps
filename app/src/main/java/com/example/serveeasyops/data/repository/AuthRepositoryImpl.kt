package com.example.serveeasyops.data.repository

import com.example.serveeasyops.core.analytics.Analytics
import com.example.serveeasyops.core.notification.DeviceRegistrar
import com.example.serveeasyops.data.local.SessionStore
import com.example.serveeasyops.data.model.LoginRequest
import com.example.serveeasyops.data.model.Session
import com.example.serveeasyops.data.remote.ApiService
import com.example.serveeasyops.domain.model.Role
import com.example.serveeasyops.domain.repository.AuthRepository
import javax.inject.Inject

class AuthRepositoryImpl @Inject constructor(
    private val api: ApiService,
    private val store: SessionStore,
    private val registrar: DeviceRegistrar,
    private val analytics: Analytics
) : AuthRepository {

    override suspend fun login(email: String, password: String): Result<Unit> =
        safeCall(analytics) {
            val response = api.login(LoginRequest(email, password))
            if (!Role.isAllowed(response.user.role)) throw RoleNotAllowedException()
            store.save(
                Session(
                    token = response.accessToken,
                    role = response.user.role,
                    name = response.user.name,
                    expiresAt = System.currentTimeMillis() + response.expiresIn * 1000
                )
            )
            registrar.register()
        }

    override fun logout() = store.clear()
}
