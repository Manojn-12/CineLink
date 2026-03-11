package com.cinelink.app.data.model

import com.cinelink.app.data.model.enums.UserRole
import com.cinelink.app.data.model.enums.BookingStatus
import com.google.firebase.Timestamp
import org.junit.Test
import org.junit.Assert.*

class ModelTests {

    @Test
    fun `user model creation test`() {
        val user = User(
            uid = "test123",
            name = "Test User",
            phone = "+919876543210",
            roleString = "user"
        )

        assertEquals("test123", user.uid)
        assertEquals("Test User", user.name)
        assertEquals(UserRole.USER, user.role)
        assertTrue(user.isActive)
    }

    @Test
    fun `referral code validation test`() {
        val now = Timestamp.now()
        val futureTime = Timestamp(now.seconds + 86400, 0) // +1 day
        val pastTime = Timestamp(now.seconds - 86400, 0) // -1 day

        val validCode = ReferralCode(
            codeId = "code1",
            code = "REF123",
            ownerUid = "user123",
            bookingId = "booking456",
            active = true,
            expiresAt = futureTime
        )

        val expiredCode = ReferralCode(
            codeId = "code2",
            code = "REF456",
            ownerUid = "user789",
            bookingId = "booking789",
            active = true,
            expiresAt = pastTime
        )

        assertTrue(validCode.isValid())
        assertFalse(validCode.isExpired())

        assertFalse(expiredCode.isValid())
        assertTrue(expiredCode.isExpired())
    }

    @Test
    fun `booking status enum test`() {
        val booking = Booking(
            bookingId = "booking123",
            statusString = "confirmed"
        )

        assertEquals(BookingStatus.CONFIRMED, booking.status)
    }
}