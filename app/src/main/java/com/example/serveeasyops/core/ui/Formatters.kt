package com.example.serveeasyops.core.ui

import androidx.compose.ui.graphics.Color
import com.example.serveeasyops.ui.theme.StatusCancelled
import com.example.serveeasyops.ui.theme.StatusCompleted
import com.example.serveeasyops.ui.theme.StatusConfirmed
import com.example.serveeasyops.ui.theme.StatusInProgress
import com.example.serveeasyops.ui.theme.StatusPending
import java.text.DateFormat
import java.util.Date

fun statusColor(status: String): Color = when (status) {
    "PENDING" -> StatusPending
    "CONFIRMED" -> StatusConfirmed
    "IN_PROGRESS" -> StatusInProgress
    "COMPLETED" -> StatusCompleted
    else -> StatusCancelled
}

fun statusLabel(status: String): String =
    status.replace("_", " ").lowercase().replaceFirstChar { it.uppercase() }

fun syncedText(time: Long?): String =
    if (time == null) "Not synced yet"
    else "Last synced " + DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(time))
