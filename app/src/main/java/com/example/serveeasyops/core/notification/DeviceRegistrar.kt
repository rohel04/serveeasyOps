package com.example.serveeasyops.core.notification

import android.content.Context
import com.example.serveeasyops.data.model.DeviceRequest
import com.example.serveeasyops.data.remote.ApiService
import com.google.firebase.FirebaseApp
import com.google.firebase.messaging.FirebaseMessaging
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DeviceRegistrar @Inject constructor(
    @ApplicationContext private val context: Context,
    private val api: ApiService
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun register() {
        if (FirebaseApp.getApps(context).isEmpty()) return
        FirebaseMessaging.getInstance().token.addOnSuccessListener { send(it) }
    }

    fun send(token: String) {
        scope.launch {
            runCatching { api.registerDevice(DeviceRequest(token)) }
        }
    }
}
