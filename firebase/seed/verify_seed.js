/**
 * Simple verification script: prints count of documents for key collections
 * Usage:
 *  export FIRESTORE_EMULATOR_HOST=localhost:8080
 *  node verify_seed.js
 */
const admin = require('firebase-admin');

async function initAdmin() {
  if (process.env.GOOGLE_APPLICATION_CREDENTIALS) {
    admin.initializeApp({
      credential: admin.credential.applicationDefault()
    });
  } else {
    admin.initializeApp();
  }
}

async function verify() {
  await initAdmin();
  const db = admin.firestore();
  const collections = ['users','wallets','theatres','movies','shows','referralCodes','bookings','admin_settings'];
  for (const c of collections) {
    const snap = await db.collection(c).get();
    console.log(`${c}: ${snap.size}`);
  }
  process.exit(0);
}

verify().catch(err => { console.error(err); process.exit(1); });