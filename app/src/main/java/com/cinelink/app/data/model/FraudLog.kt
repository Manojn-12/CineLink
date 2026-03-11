package com.cinelink.app.data.model

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.ServerTimestamp

data class FraudLog(
    @DocumentId
    val logId: String = "",

    val userId: String = "",

    val reason: String = "", // multiple_devices, velocity_abuse, self_referral, suspicious_pattern

    val severity: String = "low", // low, medium, high, critical

    val evidence: FraudEvidence = FraudEvidence(),

    val actionTaken: String = "none", // none, warning_sent, account_flagged, wallet_frozen, account_suspended

    val reviewedBy: String? = null,

    val reviewedAt: Timestamp? = null,

    val notes: String = "",

    @ServerTimestamp
    val createdAt: Timestamp? = null
) {
    constructor() : this(logId = "")
}

data class FraudEvidence(
    val deviceHashes: List<String> = emptyList(),
    val ipAddresses: List<String> = emptyList(),
    val timestamps: List<Timestamp> = emptyList(),
    val referralCodes: List<String> = emptyList()
)