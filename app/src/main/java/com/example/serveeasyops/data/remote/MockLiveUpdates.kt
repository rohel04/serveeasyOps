package com.example.serveeasyops.data.remote

import com.example.serveeasyops.data.model.LiveEvent
import com.example.serveeasyops.domain.repository.LiveUpdateSource
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import javax.inject.Inject

class MockLiveUpdates @Inject constructor(private val server: MockServer) : LiveUpdateSource {
    override fun events(): Flow<LiveEvent> = flow {
        while (true) {
            delay(INTERVAL_MS)
            emit(server.nextEvent())
        }
    }

    private companion object {
        const val INTERVAL_MS = 25_000L
    }
}
