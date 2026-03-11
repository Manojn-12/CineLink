import * as functions from 'firebase-functions';
import * as admin from 'firebase-admin';
import { predictFraudScore, FraudFeatures } from './mlStub';

// Safe admin init
if (!admin.apps.length) admin.initializeApp();

/**
 * fraudDetector - Callable Function
 * Analyzes a user for suspicious activity using Heuristics + ML Stub.
 */
export const fraudDetector = functions.https.onCall(async (data: any, context: any) => {
  // 1. Auth Guard (Admins only)
  const callerUid = context.auth?.uid;
  if (!callerUid) throw new functions.https.HttpsError('unauthenticated', 'Must be authenticated');

  const db = admin.firestore();
  const callerDoc = await db.collection('users').doc(callerUid).get();
  if (!callerDoc.exists || callerDoc.data()?.role !== 'admin') {
    throw new functions.https.HttpsError('permission-denied', 'Only admins can run fraud detection');
  }

  const userId = data.userId as string;
  if (!userId) throw new functions.https.HttpsError('invalid-argument', 'userId required');

  // 2. Fetch User Data
  const userDoc = await db.collection('users').doc(userId).get();
  if (!userDoc.exists) throw new functions.https.HttpsError('not-found', 'User not found');

  const userData = userDoc.data() as any;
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

  const features: FraudFeatures = {
      accountAgeHours,
      referralCount,
      walletTxnVelocity,
      deviceCollisionCount
  };

  // 4. ML Prediction
  const score = predictFraudScore(features);

  // 5. Action Logic
  const flags: string[] = [];
  if (deviceCollisionCount > 2) flags.push(`Shared device with ${deviceCollisionCount} others`);
  if (walletTxnVelocity > 15) flags.push('High wallet velocity');
  if (score > 0.6) flags.push('High ML Risk Score');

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