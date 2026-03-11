package com.cinelink.app.data.model.enums

enum class TransactionType(val value: String) {
    CREDIT("credit"),
    DEBIT("debit");

    companion object {
        fun fromString(value: String): TransactionType {
            return values().find { it.value == value } ?: CREDIT
        }
    }
}