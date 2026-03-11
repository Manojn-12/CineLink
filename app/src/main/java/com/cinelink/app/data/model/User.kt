package com.cinelink.app.data.model

import com.cinelink.app.data.model.enums.UserRole
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.ServerTimestamp

data class User(
    @DocumentId
    val uid: String = "",

    val name: String = "",

    val phone: String = "",

    val email: String? = null,

    @PropertyName("role")
    val roleString: String = UserRole.USER.value,

    val profilePicUrl: String? = null,

    val deviceHash: String? = null,

    val referredBy: String? = null,

    val referralCodes: List<String> = emptyList(),

    val walletBalance: Double = 0.0,

    val isActive: Boolean = true,

    val isVerified: Boolean = false,

    @ServerTimestamp
    val createdAt: Timestamp? = null,

    @ServerTimestamp
    val updatedAt: Timestamp? = null,

    val lastLoginAt: Timestamp? = null
) {
    // Computed property for enum
    val role: UserRole
        get() = UserRole.fromString(roleString)

    // No-arg constructor required for Firestore deserialization
    constructor() : this(uid = "")
}