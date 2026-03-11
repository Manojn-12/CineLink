# CineLink System Architecture

## Overview
CineLink follows a **client-server architecture** with Firebase as the backend service layer. The Android app acts as a thin client that communicates with Firestore for data persistence and Cloud Functions for business logic.

## Architecture Pattern: MVVM + Clean Architecture

```
┌─────────────────────────────────────────────────────────────┐
│                        PRESENTATION LAYER                    │
│  ┌──────────────┐  ┌──────────────┐  ┌──────────────┐      │
│  │   Compose    │  │  ViewModels  │  │  Navigation  │      │
│  │     UI       │◄─┤  (StateFlow) │◄─┤   Component  │      │
│  └──────────────┘  └──────────────┘  └──────────────┘      │
└─────────────────────────────────────────────────────────────┘
                              │
                              ▼
┌─────────────────────────────────────────────────────────────┐
│                         DOMAIN LAYER                         │
│  ┌──────────────┐  ┌──────────────┐  ┌──────────────┐      │
│  │  Use Cases   │  │   Business   │  │  Validators  │      │
│  │  (Interactors)│  │    Models    │  │              │      │
│  └──────────────┘  └──────────────┘  └──────────────┘      │
└─────────────────────────────────────────────────────────────┘
                              │
                              ▼
┌─────────────────────────────────────────────────────────────┐
│                          DATA LAYER                          │
│  ┌──────────────┐  ┌──────────────┐  ┌──────────────┐      │
│  │ Repositories │  │  Data Sources│  │   DTOs       │      │
│  │              │◄─┤  (Firebase)  │◄─┤  (Mappers)   │      │
│  └──────────────┘  └──────────────┘  └──────────────┘      │
└─────────────────────────────────────────────────────────────┘
                              │
                              ▼
┌─────────────────────────────────────────────────────────────┐
│                      FIREBASE BACKEND                        │
│  ┌──────────────┐  ┌──────────────┐  ┌──────────────┐      │
│  │  Firestore   │  │    Cloud     │  │   Firebase   │      │
│  │   Database   │  │  Functions   │  │     Auth     │      │
│  └──────────────┘  └──────────────┘  └──────────────┘      │
└─────────────────────────────────────────────────────────────┘
```

## System Components

### 1. Android Application (Client)
- **Technology:** Kotlin, Jetpack Compose
- **Responsibilities:**
    - User interface rendering
    - Input validation (basic)
    - Navigation management
    - State management (ViewModels + StateFlow)
    - Local caching (DataStore)
    - Offline-first data access

### 2. Firebase Authentication
- **Responsibilities:**
    - Phone OTP verification
    - Email/password authentication (fallback)
    - JWT token generation
    - Session management

### 3. Firestore Database
- **Type:** NoSQL document database
- **Responsibilities:**
    - User profiles and roles
    - Theatre and movie catalog
    - Bookings and transactions
    - Referral trees and wallet ledgers
    - Real-time sync

### 4. Cloud Functions (TypeScript)
- **Responsibilities:**
    - Payment verification (Razorpay)
    - MLM reward distribution
    - Referral code generation
    - Wallet transaction processing
    - Fraud detection
    - Scheduled tasks (code expiry, reconciliation)

### 5. Razorpay Payment Gateway
- **Responsibilities:**
    - Order creation
    - Payment processing
    - Webhook notifications

### 6. Firebase Cloud Messaging (FCM)
- **Responsibilities:**
    - Push notifications for bookings
    - Wallet credit alerts
    - Promotional messages

## Data Flow Patterns

### Read Path (User browsing movies)
```
User → Compose UI → ViewModel → Repository → Firestore → Cache → UI Update
```

### Write Path (Creating a booking)
```
User → UI → ViewModel → Repository → Firestore Write
  → Cloud Function Trigger → MLM Distribution → Wallet Updates → FCM
```

### Payment Flow
```
User → Razorpay SDK → Razorpay Server → Webhook → Cloud Function
  → Verify Signature → Update Firestore → Confirm Booking → Notify User
```

## Security Model

### Three-Tier Security
1. **Client-Side:** Basic validation only (UX improvement)
2. **Firestore Rules:** Enforce read/write permissions based on auth and roles
3. **Cloud Functions:** Final authority for money operations

### Role-Based Access Control (RBAC)
- **User:** Can book tickets, view own data, use referrals
- **Theatre Owner:** Can manage theatres, shows, view bookings
- **Admin:** Full access, can configure settings, review fraud

## Scalability Considerations

### Horizontal Scaling
- Firestore auto-scales reads/writes
- Cloud Functions scale to zero (pay per execution)
- Multiple regions support (Phase 12)

### Performance Optimizations
- Denormalized data (e.g., user name in bookings)
- Composite indexes for complex queries
- Pagination for large lists
- Caching with DataStore and Firestore persistence

### Cost Optimization
- Batched writes to reduce Firestore operations
- Efficient query design (avoid collection group queries)
- Cloud Function timeout limits
- CDN for movie posters (Phase 8)

## Disaster Recovery
- Firestore automatic backups (daily)
- Cloud Functions retry logic
- Manual reconciliation scripts
- Audit logs for all transactions

## Monitoring & Observability
- Firebase Crashlytics (crashes)
- Firebase Performance Monitoring (API latency)
- Cloud Functions logs (execution traces)
- Custom alerts (fraud spikes, payment failures)