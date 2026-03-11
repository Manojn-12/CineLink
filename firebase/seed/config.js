const admin = require('firebase-admin');

/**
 * 💡 USER IDENTIFICATION
 * Ensure this matches the UID shown on your App's Profile Screen.
 * If your profile says @user-main, keep this as "user-main".
 */
const MAIN_USER_UID = "user-main";

// Setting environment variables for the local Emulator Suite
process.env.FIRESTORE_EMULATOR_HOST = '127.0.0.1:8086';
process.env.FIREBASE_AUTH_EMULATOR_HOST = '127.0.0.1:9099';

// Initialize the Admin SDK once
if (!admin.apps.length) {
    admin.initializeApp({
        projectId: "cinelink-dev-2ef0d"
    });
}

const db = admin.firestore();
const auth = admin.auth();

module.exports = { admin, db, auth, MAIN_USER_UID };