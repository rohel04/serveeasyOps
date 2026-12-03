package com.example.serveeasyops.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "pending_changes")
data class PendingChange(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bookingId: String,
    val newStatus: String,
    val oldStatus: String,
    val failed: Boolean = false,
    val reason: String = ""
)
