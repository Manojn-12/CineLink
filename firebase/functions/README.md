# CineLink Cloud Functions

This folder contains Firebase Cloud Functions (TypeScript) for CineLink.

## Setup

1. Install deps
```bash
cd firebase/functions
npm install
Configure environment
Set GOOGLE_APPLICATION_CREDENTIALS to your service account JSON (used by admin SDK)
bash
export GOOGLE_APPLICATION_CREDENTIALS="/path/to/serviceAccountKey.json"
Set Razorpay secret in environment or runtime config:
bash
export RAZORPAY_KEY_SECRET="rzp_secret_xxx"
export RAZORPAY_KEY_ID="rzp_id_xxx"
or use firebase functions config:

bash
firebase functions:config:set razorpay.key_id="rzp_id" razorpay.key_secret="rzp_secret"
Build
bash
npm run build
Run emulator (recommended)
bash
npm run serve
Run tests
bash
npm test
Deploy
bash
firebase deploy --only functions
Notes
No secrets are stored in code. Use environment variables or Firebase functions:config.
Use emulator for local testing with Firestore/Functions/Auth.
Code

---

C. COMMANDS TO RUN (step-by-step)

1. Navigate to functions directory and install dependencies
```bash
cd firebase/functions
npm install
Set environment variables locally for testing (example)
bash
# Linux/macOS
export GOOGLE_APPLICATION_CREDENTIALS="/absolute/path/to/firebase/serviceAccountKey.json"
export RAZORPAY_KEY_ID="rzp_test_xxx"
export RAZORPAY_KEY_SECRET="rzp_test_secret"
Build TypeScript
bash
npm run build
# output to lib/
Start Firebase Emulator (from project root or firebase directory)
bash
# If not started already
firebase emulators:start --only firestore,functions,auth --project=cinelink-test
# OR use npm script
npm run serve
Run unit tests
bash
npm test
Deploy to Firebase (production)
bash
# make sure you logged in and selected correct project in .firebaserc
npm run build
firebase deploy --only functions --project your-project-id
Note: For signature verification webhook in production, Razorpay webhooks should point to https://<region>-<project>.cloudfunctions.net/verifyPayment (or be routed via API Gateway). For local emulator, you can use firebase functions:shell or expose via ngrok to test real Razorpay webhooks (not covered here).