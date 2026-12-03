package com.example.serveeasyops.domain.model

enum class Role {
    ADMIN, STAFF;

    companion object {
        fun isAllowed(value: String): Boolean = entries.any { it.name == value }
    }
}
