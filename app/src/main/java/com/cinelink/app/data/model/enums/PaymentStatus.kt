package com.cinelink.app.data.model.enums

enum class PaymentStatus(val value: String) {
    CREATED("created"),
    AUTHORIZED("authorized"),
    CAPTURED("captured"),
    FAILED("failed"),
    REFUNDED("refunded");

    companion object {
        fun fromString(value: String): PaymentStatus {
            return values().find { it.value == value } ?: CREATED
        }
    }
}