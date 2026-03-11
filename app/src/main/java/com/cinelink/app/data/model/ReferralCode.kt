package com.cinelink.app.data.model

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.ServerTimestamp

data class ReferralCode(
    @DocumentId
    val codeId: String = "",

    val code: String = "",

    val ownerUid: String = "",

    val bookingId: String = "",

    @ServerTimestamp
    val createdAt: Timestamp? = null,

    val expiresAt: Timestamp? = null,

    val active: Boolean = true,

    val usageCount: Int = 0,

    val maxUsage: Int? = null,

    val metadata: Map<String, String> = emptyMap()
) {
    constructor() : this(codeId = "")

    fun isExpired(): Boolean {
        val now = Timestamp.now()
        return expiresAt != null && expiresAt < now
    }

    fun isValid(): Boolean {
        return active && !isExpired() && (maxUsage == null || usageCount < maxUsage)
    }
}