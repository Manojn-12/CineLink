"use strict";
var __createBinding = (this && this.__createBinding) || (Object.create ? (function(o, m, k, k2) {
    if (k2 === undefined) k2 = k;
    var desc = Object.getOwnPropertyDescriptor(m, k);
    if (!desc || ("get" in desc ? !m.__esModule : desc.writable || desc.configurable)) {
      desc = { enumerable: true, get: function() { return m[k]; } };
    }
    Object.defineProperty(o, k2, desc);
}) : (function(o, m, k, k2) {
    if (k2 === undefined) k2 = k;
    o[k2] = m[k];
}));
var __setModuleDefault = (this && this.__setModuleDefault) || (Object.create ? (function(o, v) {
    Object.defineProperty(o, "default", { enumerable: true, value: v });
}) : function(o, v) {
    o["default"] = v;
});
var __importStar = (this && this.__importStar) || (function () {
    var ownKeys = function(o) {
        ownKeys = Object.getOwnPropertyNames || function (o) {
            var ar = [];
            for (var k in o) if (Object.prototype.hasOwnProperty.call(o, k)) ar[ar.length] = k;
            return ar;
        };
        return ownKeys(o);
    };
    return function (mod) {
        if (mod && mod.__esModule) return mod;
        var result = {};
        if (mod != null) for (var k = ownKeys(mod), i = 0; i < k.length; i++) if (k[i] !== "default") __createBinding(result, mod, k[i]);
        __setModuleDefault(result, mod);
        return result;
    };
})();
Object.defineProperty(exports, "__esModule", { value: true });
exports.fraudDetector = void 0;
const functions = __importStar(require("firebase-functions"));
const admin = __importStar(require("firebase-admin"));
const mlStub_1 = require("./mlStub");
// Safe admin init
if (!admin.apps.length)
    admin.initializeApp();
/**
 * fraudDetector - Callable Function
 * Analyzes a user for suspicious activity using Heuristics + ML Stub.
 */
exports.fraudDetector = functions.https.onCall(async (data, context) => {
    // 1. Auth Guard (Admins only)
    const callerUid = context.auth?.uid;
    if (!callerUid)
        throw new functions.https.HttpsError('unauthenticated', 'Must be authenticated');
    const db = admin.firestore();
    const callerDoc = await db.collection('users').doc(callerUid).get();
    if (!callerDoc.exists || callerDoc.data()?.role !== 'admin') {
        throw new functions.https.HttpsError('permission-denied', 'Only admins can run fraud detection');
    }
    const userId = data.userId;
    if (!userId)
        throw new functions.https.HttpsError('invalid-argument', 'userId required');
    // 2. Fetch User Data
    const userDoc = await db.collection('users').doc(userId).get();
    if (!userDoc.exists)
        throw new functions.https.HttpsError('not-found', 'User not found');
    const userData = userDoc.data();
    const deviceHash = userData.deviceHash || null;
    const createdAt = userData.createdAt ? userData.createdAt.toDate() : new Date();
    // 3. Gather Features
    const now = Date.now();
    const accountAgeHours = (now - createdAt.getTime()) / (1000 * 60 * 60);
    // A. Check Wallet Velocity (Last 24h)
    const yesterday = admin.firestore.Timestamp.fromMillis(now - 24 * 60 * 60 * 1000);
    const walletSnap = await db.collection('wallet_transactions')
        .where('walletOwner', '==', userId)
        .where('timestamp', '>=', yesterday)
        .get();
    const walletTxnVelocity = walletSnap.size;
    // B. Check Referral Count
    const refSnap = await db.collection('referrals')
        .where('referrerUid', '==', userId)
        .get();
    const referralCount = refSnap.size;
    // C. Check Device Collisions (Expensive query, verify index exists)
    let deviceCollisionCount = 0;
    if (deviceHash) {
        const deviceSnap = await db.collection('users')
            .where('deviceHash', '==', deviceHash)
            .get();
        // Subtract 1 (self)
        deviceCollisionCount = Math.max(0, deviceSnap.size - 1);
    }
    const features = {
        accountAgeHours,
        referralCount,
        walletTxnVelocity,
        deviceCollisionCount
    };
    // 4. ML Prediction
    const score = (0, mlStub_1.predictFraudScore)(features);
    // 5. Action Logic
    const flags = [];
    if (deviceCollisionCount > 2)
        flags.push(`Shared device with ${deviceCollisionCount} others`);
    if (walletTxnVelocity > 15)
        flags.push('High wallet velocity');
    if (score > 0.6)
        flags.push('High ML Risk Score');
    const result = { userId, score, flags, features };
    // 6. Log if suspicious
    if (score >= 0.5) {
        await db.collection('fraud_logs').add({
            userId,
            reason: 'ml_score_threshold',
            severity: score >= 0.8 ? 'critical' : 'high',
            evidence: result,
            actionTaken: score >= 0.8 ? 'account_flagged' : 'warning_logged',
            createdAt: admin.firestore.FieldValue.serverTimestamp()
        });
    }
    console.log(`Fraud check for ${userId}: Score=${score.toFixed(2)}`, flags);
    return result;
});
//# sourceMappingURL=fraudDetector.js.map