package com.cinelink.app.data.model.enums

enum class UserRole(val value: String) {
    USER("user"),
    OWNER("owner"),
    ADMIN("admin");

    companion object {
        fun fromString(value: String): UserRole {
            return values().find { it.value == value } ?: USER
        }
    }
}