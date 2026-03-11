# MLM Referral Distribution Flow

## High-Level Flow
```
User A books ticket → Uses referral code REF_B (owned by User B)
  → Payment confirmed → Cloud Function triggered
    → Walk up referral tree from User B (10 levels max)
      → Distribute referral pool according to percentages
        → Credit wallet for each upline
          → Create audit entries
            → Send FCM notifications
```

## Detailed Step-by-Step

### Step 1: User Books Ticket
```
┌─────────────────────────────────────────┐
│ User A selects movie, seats, theatre    │
│ Base Price: ₹250 × 2 seats = ₹500      │
│ Service Fee: 10% = ₹50                 │
│ Total: ₹550                             │
└───────────────────┬─────────────────────┘
                    │
                    ▼
┌─────────────────────────────────────────┐
│ User A enters referral code: REF_B      │
│ (Optional, but increases rewards)       │
└───────────────────┬─────────────────────┘
                    │
                    ▼
┌─────────────────────────────────────────┐
│ Validate referral code (Cloud Function) │
│ • Exists?                               │
│ • Not expired?                          │
│ • Not self-owned?                       │
│ • User B is active?                     │
└───────────────────┬─────────────────────┘
                    │
                    ▼
┌─────────────────────────────────────────┐
│ Create Razorpay order (server-side)    │
│ Return order_id to client               │
└───────────────────┬─────────────────────┘
                    │
                    ▼
┌─────────────────────────────────────────┐
│ User A completes payment via Razorpay   │
│ SDK (in-app)                            │
└───────────────────┬─────────────────────┘
                    │
                    ▼
```

### Step 2: Payment Verification & Booking Creation
```
┌─────────────────────────────────────────┐
│ Razorpay webhook → verifyPayment        │
│ Verify signature using key_secret       │
└───────────────────┬─────────────────────┘
                    │
                    ▼
┌─────────────────────────────────────────┐
│ Create booking document in Firestore    │
│ bookings/{bookingId}:                   │
│   userUid: "userA123"                   │
│   referralCodeUsed: "REF_B"             │
│   basePrice: 500                        │
│   serviceFee: 50                        │
│   paidAmount: 550                       │
│   status: "confirmed"                   │
└───────────────────┬─────────────────────┘
                    │
                    ▼
┌─────────────────────────────────────────┐
│ Trigger Cloud Function:                 │
│ onBookingConfirmed(bookingId)           │
└───────────────────┬─────────────────────┘
                    │
                    ▼
```

### Step 3: MLM Distribution (Server-Side Only)
```
┌─────────────────────────────────────────────────────────────┐
│ MLM Engine (Cloud Function)                                 │
├─────────────────────────────────────────────────────────────┤
│                                                             │
│ Input:                                                      │
│   basePrice = ₹500                                          │
│   serviceFee = ₹50 (10%)                                    │
│   referralCodeUsed = "REF_B"                                │
│                                                             │
│ Calculations:                                               │
│   companyShare = serviceFee × 50% = ₹25                     │
│   referralPool = serviceFee × 50% = ₹25                     │
│                                                             │
│ Distribution Percentages (10 levels):                       │
│   [25, 20, 15, 12, 10, 8, 5, 2, 2, 1] = 100%               │
│                                                             │
└────────────────────────┬────────────────────────────────────┘
                         │
                         ▼
┌─────────────────────────────────────────────────────────────┐
│ Step 3.1: Fetch referralCode document for "REF_B"          │
│   ownerUid: "userB123"                                      │
│   bookingId: "bookingB_456"                                 │
└────────────────────────┬────────────────────────────────────┘
                         │
                         ▼
┌─────────────────────────────────────────────────────────────┐
│ Step 3.2: Fetch user "userB123" document                   │
│   referredBy: "userC123" (User C referred User B)          │
└────────────────────────┬────────────────────────────────────┘
                         │
                         ▼
┌─────────────────────────────────────────────────────────────┐
│ Step 3.3: Build upline chain (max 10 levels)               │
│                                                             │
│ Level 1: User B (direct referrer)                          │
│   amount = ₹25 × 25% = ₹6.25                               │
│   Credit to wallets/userB123                               │
│                                                             │
│ Level 2: User C (referred User B)                          │
│   amount = ₹25 × 20% = ₹5.00                               │
│   Credit to wallets/userC123                               │
│                                                             │
│ Level 3: User D                                             │
│   amount = ₹25 × 15% = ₹3.75                               │
│                                                             │
│ ... continue up to Level 10 or until referredBy is null    │
│                                                             │
│ If upline chain ends at Level 7:                           │
│   Remaining pool goes to company reserve                    │
│                                                             │
└────────────────────────┬────────────────────────────────────┘
                         │
                         ▼
┌─────────────────────────────────────────────────────────────┐
│ Step 3.4: Atomic wallet updates (Firestore batch write)    │
│                                                             │
│ For each level:                                             │
│   1. Create wallet_transactions/{txnId}:                    │
│      {                                                      │
│        walletOwner: "userB123",                             │
│        amount: 6.25,                                        │
│        type: "credit",                                      │
│        source: "referral_level_1",                          │
│        bookingId: "bookingA_789",                           │
│        timestamp: serverTimestamp()                         │
│      }                                                      │
│                                                             │
│   2. Update wallets/{userB123}:                             │
│      balance = FieldValue.increment(6.25)                   │
│                                                             │
│   3. Create mlm_transactions/{mlmTxnId}:                    │
│      {                                                      │
│        bookingId: "bookingA_789",                           │
│        fromUser: "userA123",                                │
│        toUser: "userB123",                                  │
│        level: 1,                                            │
│        amount: 6.25,                                        │
│        percentage: 25,                                      │
│        timestamp: serverTimestamp()                         │
│      }                                                      │
│                                                             │
└────────────────────────┬────────────────────────────────────┘
                         │
                         ▼
┌─────────────────────────────────────────────────────────────┐
│ Step 3.5: Generate new referral code for User A            │
│                                                             │
│ Create referralCodes/{codeId}:                              │
│   {                                                         │
│     code: "REF_A_789",                                      │
│     ownerUid: "userA123",                                   │
│     bookingId: "bookingA_789",                              │
│     createdAt: serverTimestamp(),                           │
│     expiresAt: serverTimestamp() + 30 days,                 │
│     active: true                                            │
│   }                                                         │
│                                                             │
│ Update users/userA123:                                      │
│   referralCodes = arrayUnion("codeId")                      │
│                                                             │
└────────────────────────┬────────────────────────────────────┘
                         │
                         ▼
┌─────────────────────────────────────────────────────────────┐
│ Step 3.6: Send FCM notifications                           │
│                                                             │
│ • User A: "Booking confirmed! Your referral code: REF_A"   │
│ • User B: "You earned ₹6.25 from a referral!"              │
│ • User C: "You earned ₹5.00 from a Level 2 referral!"      │
│ • ... (all credited users)                                 │
│                                                             │
└─────────────────────────────────────────────────────────────┘
```

## Referral Tree Structure Example
```
User J (Level 10)
  └── User I (Level 9)
      └── User H (Level 8)
          └── User G (Level 7)
              └── User F (Level 6)
                  └── User E (Level 5)
                      └── User D (Level 4)
                          └── User C (Level 3)
                              └── User B (Level 2)
                                  └── User A (Level 1 - direct referrer)
                                      └── NEW USER (just booked)

When NEW USER books with User A's referral code:
• User A earns 25% of referral pool (Level 1)
• User B earns 20% (Level 2)
• User C earns 15% (Level 3)
• ...
• User J earns 1% (Level 10)
```

## Atomicity & Idempotency

### Preventing Duplicate Distributions
```javascript
// Check if already distributed
const existingDistribution = await db
  .collection('mlm_transactions')
  .where('bookingId', '==', bookingId)
  .limit(1)
  .get();

if (!existingDistribution.empty) {
  console.log('Distribution already processed for booking:', bookingId);
  return; // Exit early
}

// Proceed with distribution...
```

### Rollback Strategy
If any write fails during batch operation:
1. Cloud Functions automatically retry (up to 3 times)
2. If still fails, log to `failed_distributions/{bookingId}`
3. Admin reconciliation script manually retries
4. Compensation credits issued if needed