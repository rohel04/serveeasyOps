package com.example.serveeasyops.domain.model

enum class BookingStatus {
    PENDING, CONFIRMED, IN_PROGRESS, COMPLETED, CANCELLED;

    val next: List<BookingStatus>
        get() = when (this) {
            PENDING -> listOf(CONFIRMED, CANCELLED)
            CONFIRMED -> listOf(IN_PROGRESS, CANCELLED)
            IN_PROGRESS -> listOf(COMPLETED)
            COMPLETED -> emptyList()
            CANCELLED -> emptyList()
        }

    fun canMoveTo(target: BookingStatus): Boolean = target in next

    val isFinal: Boolean
        get() = next.isEmpty()

    companion object {
        fun from(value: String): BookingStatus? = entries.firstOrNull { it.name == value }
    }
}
