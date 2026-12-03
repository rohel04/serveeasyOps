package com.example.serveeasyops.data.repository

import com.example.serveeasyops.data.local.SessionStore
import com.example.serveeasyops.domain.repository.BookingRepository
import com.example.serveeasyops.domain.repository.LiveUpdateSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LiveSync @Inject constructor(
    private val source: LiveUpdateSource,
    private val repository: BookingRepository,
    private val store: SessionStore
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun start() {
        scope.launch {
            store.session.map { it != null }.distinctUntilChanged().collectLatest { loggedIn ->
                if (loggedIn) {
                    source.events().collect { repository.applyLive(it) }
                }
            }
        }
    }
}
