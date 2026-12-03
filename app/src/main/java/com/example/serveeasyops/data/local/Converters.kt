package com.example.serveeasyops.data.local

import androidx.room.TypeConverter
import com.example.serveeasyops.data.model.StatusChange
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

class Converters {
    @TypeConverter
    fun fromHistory(history: List<StatusChange>): String =
        Json.encodeToString(ListSerializer(StatusChange.serializer()), history)

    @TypeConverter
    fun toHistory(value: String): List<StatusChange> =
        Json.decodeFromString(ListSerializer(StatusChange.serializer()), value)
}
