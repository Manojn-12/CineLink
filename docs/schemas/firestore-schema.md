**# Firestore Database Schema

## Collections Overview

| Collection           | Purpose                          | Key Fields                          |
|----------------------|----------------------------------|-------------------------------------|
| `users`              | User profiles & roles            | uid, name, phone, role, wallet      |
| `theatres`           | Theatre information              | name, owner, screens, location      |
| `movies`             | Movie catalog                    | title, poster, genres, runtime      |
| `shows`              | Showtimes                        | movieId, theatreId, datetime, price |
| `bookings`           | Ticket bookings                  | userId, showId, seats, referralCode |
| `payments`           | Payment records                  | bookingId, amount, razorpayOrderId  |
| `referralCodes`      | Generated referral codes         | code, owner, bookingId, expiry      |
| `referrals`          | Referral relationships           | referrer, referred, bookingId       |
| `mlm_transactions`   | MLM distribution audit           | bookingId, level, amount, toUser    |
| `wallets`            | User wallet balances             | userId, balance                     |
| `wallet_transactions`| Wallet ledger                    | walletOwner, amount, type, source   |
| `fraud_logs`         | Suspicious activity              | userId, reason, evidence            |
| `admin_settings`     | Global configuration             | referralPercentages, expiry         |

---

## Detailed Schema

### 1. `users/{userId}`
```json
{
  "uid": "string (Firebase Auth UID)",
  "name": "string",
  "phone": "string (+91XXXXXXXXXX)",
  "email": "string (optional)",
  "role": "enum (user | owner | admin)",
  "profilePicUrl": "string (optional)",
  "deviceHash": "string (SHA256 of device ID)",
  "referredBy": "string (userId of referrer, null if none)",
  "referralCodes": ["array of referralCode IDs"],
  "walletBalance": "number (denormalized for quick access)",
  "isActive": "boolean",
  "isVerified": "boolean",
  "createdAt": "timestamp",
  "updatedAt": "timestamp",
  "lastLoginAt": "timestamp"
}
```
**Indexes:**
- `role` (single field)
- `phone` (single field, unique via rules)
- `referredBy` (single field)

---

### 2. `theatres/{theatreId}`
```json
{
  "theatreId": "string (auto-generated)",
  "name": "string",
  "ownerUid": "string (userId)",
  "address": {
    "street": "string",
    "city": "string",
    "state": "string",
    "pincode": "string",
    "coordinates": {
      "lat": "number",
      "lng": "number"
    }
  },
  "screens": [
    {
      "screenId": "string",
      "name": "string (Screen 1, IMAX, etc.)",
      "totalSeats": "number",
      "seatLayout": {
        "rows": 10,
        "columns": 15,
        "seats": [
          {
            "row": "A",
            "number": 1,
            "type": "enum (regular | premium | recliner)",
            "available": "boolean"
          }
        ]
      }
    }
  ],
  "facilities": ["array (parking, food court, 3D, etc.)"],
  "approved": "boolean (admin approval required)",
  "isActive": "boolean",
  "createdAt": "timestamp",
  "updatedAt": "timestamp"
}
```
**Indexes:**
- `ownerUid` (single field)
- `approved` (single field)
- Composite: `approved ASC, city ASC`

---

### 3. `movies/{movieId}`
```json
{
  "movieId": "string (auto-generated)",
  "title": "string",
  "titleHindi": "string (optional)",
  "description": "string",
  "posterUrl": "string",
  "trailerUrl": "string (YouTube)",
  "genres": ["array (Action, Comedy, etc.)"],
  "languages": ["array (Hindi, English, etc.)"],
  "duration": "number (minutes)",
  "certification": "string (U, UA, A, etc.)",
  "releaseDate": "timestamp",
  "cast": [
    {
      "name": "string",
      "role": "string"
    }
  ],
  "director": "string",
  "rating": "number (0-10)",
  "isActive": "boolean",
  "createdAt": "timestamp",
  "updatedAt": "timestamp"
}
```
**Indexes:**
- `releaseDate DESC`
- `isActive ASC, releaseDate DESC`
- Array: `genres`

---

### 4. `shows/{showId}`
```json
{
  "showId": "string (auto-generated)",
  "movieId": "string",
  "theatreId": "string",
  "screenId": "string",
  "datetime": "timestamp",
  "basePrice": "number (set by theatre owner)",
  "availableSeats": "number (real-time count)",
  "lockedSeats": [
    {
      "seatId": "string (A1, B5, etc.)",
      "lockedBy": "string (userId)",
      "lockedUntil": "timestamp (5 min TTL)"
    }
  ],
  "bookedSeats": ["array of seat IDs"],
  "isActive": "boolean",
  "createdAt": "timestamp",
  "updatedAt": "timestamp"
}
```
**Indexes:**
- Composite: `movieId ASC, datetime ASC`
- Composite: `theatreId ASC, datetime ASC`
- `datetime ASC` (for cleanup)

---

### 5. `bookings/{bookingId}`
```json
{
  "bookingId": "string (auto-generated)",
  "userUid": "string",
  "userName": "string (denormalized)",
  "showId": "string",
  "movieTitle": "string (denormalized)",
  "theatreName": "string (denormalized)",
  "screenName": "string",
  "datetime": "timestamp",
  "seats": [
    {
      "seatId": "string",
      "type": "string",
      "price": "number"
    }
  ],
  "basePrice": "number (total for all seats)",
  "serviceFee": "number (10% of basePrice)",
  "convenienceFee": "number (optional)",
  "totalAmount": "number (basePrice + fees)",
  "referralCodeUsed": "string (codeId, null if none)",
  "referrerUid": "string (owner of referralCode, null if none)",
  "paymentId": "string (reference to payments collection)",
  "status": "enum (pending | confirmed | cancelled | refunded)",
  "qrCode": "string (base64 encoded QR for entry)",
  "bookingReference": "string (6-digit alphanumeric)",
  "createdAt": "timestamp",
  "confirmedAt": "timestamp",
  "cancelledAt": "timestamp (optional)"
}
```
**Indexes:**
- `userUid ASC, createdAt DESC`
- `showId ASC, status ASC`
- `referrerUid ASC, createdAt DESC`
- `status ASC, createdAt DESC`

---

### 6. `payments/{paymentId}`
```json
{
  "paymentId": "string (auto-generated)",
  "bookingId": "string",
  "userUid": "string",
  "amount": "number",
  "currency": "string (INR)",
  "razorpayOrderId": "string",
  "razorpayPaymentId": "string (after success)",
  "razorpaySignature": "string",
  "method": "string (card, upi, netbanking, wallet)",
  "status": "enum (created | authorized | captured | failed | refunded)",
  "failureReason": "string (optional)",
  "refundId": "string (optional)",
  "refundAmount": "number (optional)",
  "createdAt": "timestamp",
  "updatedAt": "timestamp"
}
```
**Indexes:**
- `bookingId` (single field)
- `razorpayOrderId` (single field)
- `userUid ASC, createdAt DESC`

---

### 7. `referralCodes/{codeId}`
```json
{
  "codeId": "string (auto-generated)",
  "code": "string (unique, e.g., REF_USER123_BOOKING456)",
  "ownerUid": "string (userId who got this code)",
  "bookingId": "string (booking that generated this code)",
  "createdAt": "timestamp",
  "expiresAt": "timestamp (createdAt + 30 days)",
  "active": "boolean (false after expiry)",
  "usageCount": "number (how many times used)",
  "maxUsage": "number (null = unlimited)",
  "metadata": {
    "campaign": "string (optional)",
    "notes": "string (optional)"
  }
}
```
**Indexes:**
- `code` (single field, unique)
- `ownerUid ASC, createdAt DESC`
- Composite: `active ASC, expiresAt ASC` (for cleanup)

---

### 8. `referrals/{referralId}`
```json
{
  "referralId": "string (auto-generated)",
  "referrerUid": "string (who shared the code)",
  "referredUid": "string (who used the code)",
  "bookingId": "string (booking where code was used)",
  "referralCodeId": "string",
  "level": "number (1-10, relative to referred user)",
  "amount": "number (earned by referrer)",
  "percentage": "number (25, 20, 15, etc.)",
  "status": "enum (pending | credited | reverted)",
  "createdAt": "timestamp",
  "creditedAt": "timestamp"
}
```
**Indexes:**
- `referrerUid ASC, createdAt DESC`
- `referredUid ASC`
- `bookingId ASC`

---

### 9. `mlm_transactions/{mlmTxnId}`
```json
{
  "mlmTxnId": "string (auto-generated)",
  "bookingId": "string",
  "fromUser": "string (userId who booked)",
  "toUser": "string (userId who earned)",
  "level": "number (1-10)",
  "amount": "number",
  "percentage": "number",
  "referralPool": "number (total pool for this booking)",
  "walletTxnId": "string (reference to wallet_transactions)",
  "timestamp": "timestamp",
  "metadata": {
    "basePrice": "number",
    "serviceFee": "number"
  }
}
```
**Indexes:**
- `bookingId ASC, level ASC`
- `toUser ASC, timestamp DESC`
- `fromUser ASC`

---

### 10. `wallets/{walletId}`
**Note:** `walletId` = `userId` (one-to-one)
```json
{
  "walletId": "string (same as userId)",
  "userId": "string",
  "balance": "number (₹, 2 decimal places)",
  "totalEarned": "number (lifetime earnings)",
  "totalSpent": "number (lifetime spending)",
  "currency": "string (INR)",
  "lastTransactionAt": "timestamp",
  "createdAt": "timestamp",
  "updatedAt": "timestamp"
}
```
**Indexes:**
- `userId` (single field, unique)

---

### 11. `wallet_transactions/{txnId}`
```json
{
  "txnId": "string (auto-generated)",
  "walletOwner": "string (userId)",
  "amount": "number (positive for credit, stored as absolute)",
  "type": "enum (credit | debit)",
  "source": "enum (referral_level_1 | booking | refund | admin_adjustment)",
  "bookingId": "string (optional)",
  "mlmTxnId": "string (optional)",
  "referenceId": "string (generic reference)",
  "description": "string",
  "balanceAfter": "number (snapshot after this txn)",
  "timestamp": "timestamp",
  "metadata": {
    "level": "number (for referrals)",
    "fromUser": "string"
  }
}
```
**Indexes:**
- `walletOwner ASC, timestamp DESC`
- `bookingId ASC`
- `type ASC, timestamp DESC`

---

### 12. `fraud_logs/{logId}`
```json
{
  "logId": "string (auto-generated)",
  "userId": "string",
  "reason": "enum (multiple_devices | velocity_abuse | self_referral | suspicious_pattern)",
  "severity": "enum (low | medium | high | critical)",
  "evidence": {
    "deviceHashes": ["array"],
    "ipAddresses": ["array"],
    "timestamps": ["array"],
    "referralCodes": ["array"]
  },
  "actionTaken": "enum (none | warning_sent | account_flagged | wallet_frozen | account_suspended)",
  "reviewedBy": "string (admin userId, optional)",
  "reviewedAt": "timestamp (optional)",
  "notes": "string",
  "createdAt": "timestamp"
}
```
**Indexes:**
- `userId ASC, createdAt DESC`
- `severity ASC, actionTaken ASC`

---

### 13. `admin_settings/{settingId}`
**Note:** Single document with `settingId = "global"`
```json
{
  "settingId": "string (global)",
  "serviceFeePercent": "number (default: 10)",
  "referralPoolPercent": "number (default: 50)",
  "companySharePercent": "number (default: 50)",
  "referralExpiryDays": "number (default: 30)",
  "referralDistribution": [25, 20, 15, 12, 10, 8, 5, 2, 2, 1],
  "minBookingAmount": "number (₹, e.g., 100)",
  "maxWalletBalance": "number (₹, e.g., 50000)",
  "fraudThresholds": {
    "maxReferralsPerDay": "number (e.g., 10)",
    "maxDevicesPerUser": "number (e.g., 3)"
  },
  "maintenanceMode": "boolean (false)",
  "updatedBy": "string (admin userId)",
  "updatedAt": "timestamp"
}
```
**Indexes:** None (single document)**