package com.example.serveeasyops.domain.model

import java.time.LocalDate

enum class DateRange(val label: String) {
    ALL("All dates"),
    TODAY("Today"),
    NEXT_7_DAYS("Next 7 days");

    fun from(today: LocalDate): String = when (this) {
        ALL -> "0000-01-01"
        else -> today.toString()
    }

    fun to(today: LocalDate): String = when (this) {
        ALL -> "9999-12-31"
        TODAY -> today.toString()
        NEXT_7_DAYS -> today.plusDays(7).toString()
    }
}
