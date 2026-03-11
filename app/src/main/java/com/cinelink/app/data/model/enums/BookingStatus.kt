package com.cinelink.app.data.model.enums

enum class BookingStatus(val value: String) {
    PENDING("pending"),
    CONFIRMED("confirmed"),
    CANCELLED("cancelled"),
    REFUNDED("refunded");

    companion object {
        fun fromString(value: String): BookingStatus {
            return values().find { it.value == value } ?: PENDING
        }
    }
}