# 🎬 CineLink — Cinema Booking with 10-Level MLM Referral System

## Overview
CineLink is an Android application built with **Kotlin + Jetpack Compose** that enables cinema ticket booking with an integrated **10-level MLM referral reward system**. The app connects to **Firebase Firestore** and **Firebase Cloud Functions** for secure server-side operations.

## Key Features
- 🎫 Cinema ticket booking with seat selection
- 💰 10-level MLM referral rewards
- 🔐 Role-based access (User, Theatre Owner, Admin)
- 💳 Razorpay payment integration
- 📊 Referral tree visualization
- 🏦 In-app wallet system
- 🛡️ Anti-fraud mechanisms

## Tech Stack
- **Frontend**: Kotlin, Jetpack Compose, Hilt, Coroutines, Flow
- **Backend**: Firebase Cloud Functions (TypeScript)
- **Database**: Firebase Firestore
- **Auth**: Firebase Authentication (Phone OTP)
- **Payments**: Razorpay
- **Testing**: JUnit, Espresso, Jest, Firebase Emulator

## Prerequisites
- Android Studio Hedgehog | 2023.1.1 or later
- JDK 17
- Firebase CLI
- Node.js 18+ (for Cloud Functions)
- Android SDK 34

## Quick Start

### 1. Clone the repository
```bash
git clone https://github.com/Manojn-12/CineLink.git
cd CineLink
```

### 2. Setup environment variables
```bash
cp env.example .env
# Edit .env with your Firebase and Razorpay credentials
```

### 3. Add Firebase Configuration
- Download `google-services.json` from Firebase Console
- Place it in `app/` directory

### 4. Build the project
```bash
./gradlew build
```

### 5. Run on emulator
```bash
./gradlew installDebug
```

## Project Structure
```
CineLink/
├── app/                    # Android application
├── firebase/               # Cloud Functions & Firestore rules
├── docs/                   # Documentation
└── README.md
```

## Development Phases
This project is built in 14 phases:
- **Phase 0**: Project setup (CURRENT)
- **Phase 1**: Architecture & data model
- **Phase 2**: Cloud Functions & MLM engine
- **Phase 3-13**: Feature implementation

## License
Proprietary - All rights reserved

## Contact
Developer: Manojn-12