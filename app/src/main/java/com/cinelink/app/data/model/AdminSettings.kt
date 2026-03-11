package com.cinelink.app.data.model

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.ServerTimestamp

data class AdminSettings(
    @DocumentId
    val settingId: String = "global",

    val serviceFeePercent: Double = 10.0,

    val referralPoolPercent: Double = 50.0,

    val companySharePercent: Double = 50.0,

    val referralExpiryDays: Int = 30,

    val referralDistribution: List<Double> = listOf(25.0, 20.0, 15.0, 12.0, 10.0, 8.0, 5.0, 2.0, 2.0, 1.0),

    val minBookingAmount: Double = 100.0,

    val maxWalletBalance: Double = 50000.0,

    val fraudThresholds: FraudThresholds = FraudThresholds(),

    val maintenanceMode: Boolean = false,

    val updatedBy: String? = null,

    @ServerTimestamp
    val updatedAt: Timestamp? = null
) {
    constructor() : this(settingId = "global")
}

data class FraudThresholds(
    val maxReferralsPerDay: Int = 10,
    val maxDevicesPerUser: Int = 3
)