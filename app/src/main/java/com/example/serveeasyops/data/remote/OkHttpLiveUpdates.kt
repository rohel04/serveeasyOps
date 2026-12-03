package com.example.serveeasyops.data.remote

import com.example.serveeasyops.BuildConfig
import com.example.serveeasyops.data.model.LiveEvent
import com.example.serveeasyops.domain.repository.LiveUpdateSource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flow
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import java.io.IOException
import javax.inject.Inject

class OkHttpLiveUpdates @Inject constructor(
    private val client: OkHttpClient,
    private val json: Json
) : LiveUpdateSource {

    override fun events(): Flow<LiveEvent> = flow {
        var waitMs = START_DELAY_MS
        while (true) {
            try {
                connect { waitMs = START_DELAY_MS }.collect { emit(it) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                waitMs = waitMs.coerceAtLeast(START_DELAY_MS)
            }
            delay(waitMs)
            waitMs = (waitMs * 2).coerceAtMost(MAX_DELAY_MS)
        }
    }

    private fun connect(onOpened: () -> Unit): Flow<LiveEvent> = callbackFlow {
        val url = BuildConfig.BASE_URL.replaceFirst("http", "ws") + "ws/admin/bookings"
        val socket = client.newWebSocket(
            Request.Builder().url(url).build(),
            object : WebSocketListener() {
                override fun onOpen(webSocket: WebSocket, response: Response) = onOpened()

                override fun onMessage(webSocket: WebSocket, text: String) {
                    runCatching { json.decodeFromString<LiveEvent>(text) }
                        .onSuccess { trySend(it) }
                }

                override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                    close(IOException("Socket closed"))
                }

                override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                    close(t)
                }
            }
        )
        awaitClose { socket.cancel() }
    }

    private companion object {
        const val START_DELAY_MS = 1_000L
        const val MAX_DELAY_MS = 30_000L
    }
}
