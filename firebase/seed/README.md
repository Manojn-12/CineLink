```markdown
# Seed scripts for CineLink (Firebase Emulator)

This directory contains seed/fixture scripts to populate the Firestore emulator with development data.

Why use these scripts?
- Rapidly spin up a dev environment with users, wallets, theatres, movies, shows and referral chains.
- Test Cloud Functions (MLM distribution, verification) locally with meaningful data.
- Provide reproducible data for QA and CI.

Files:
- fixture_data.json — sample documents to be created
- seed.js — Node script that writes fixtures into Firestore using Admin SDK
- verify_seed.js — small script that reads back counts and prints summary

Prerequisites:
- Node.js 18+
- Firebase CLI installed
- Firebase Emulator running (`firebase emulators:start`)
- `GOOGLE_APPLICATION_CREDENTIALS` for production seeding, but not required for emulator if you set `FIRESTORE_EMULATOR_HOST`.

Usage (emulator):
```bash
# Start emulator
firebase emulators:start --only firestore,auth --project=cinelink-test

# In a separate terminal
cd firebase/seed
# Use emulator host - ensures admin SDK connects to emulator
export FIRESTORE_EMULATOR_HOST="localhost:8080"
node seed.js
node verify_seed.js
```

Usage (production — caution):
```bash
# Only for production if you understand consequences
export GOOGLE_APPLICATION_CREDENTIALS="/path/to/serviceAccountKey.json"
node seed.js --prod
```

Notes:
- The script will create:
    - Admin user (uid: admin-user)
    - Theatre owner (uid: owner-1)
    - Regular users (user-a, user-b, user-c) with referral chain set (user-b referredBy user-c, etc.)
    - Wallets for each user with initial balances as specified
    - Movies, a theatre, and a show
    - Sample referral codes for user-b and user-c
    - A pending booking for user-a (bookingPending) to let you run the verifyPayment flow in emulator
```