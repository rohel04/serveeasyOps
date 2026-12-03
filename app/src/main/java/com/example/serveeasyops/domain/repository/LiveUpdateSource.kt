package com.example.serveeasyops.domain.repository

import com.example.serveeasyops.data.model.LiveEvent
import kotlinx.coroutines.flow.Flow

interface LiveUpdateSource {
    fun events(): Flow<LiveEvent>
}
