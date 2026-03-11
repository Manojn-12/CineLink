import * as functions from 'firebase-functions';
import * as admin from 'firebase-admin';
import { FieldValue } from 'firebase-admin/firestore';

if (!admin.apps.length) admin.initializeApp();

/**
 * Scans wallets and verifies balance vs transactions
 */
export const reconcileWallets = functions.https.onCall(async (data, context) => {
  if (!context?.auth) throw new functions.https.HttpsError('unauthenticated', 'Login required');

  const db = admin.firestore();
  const callerDoc = await db.collection('users').doc(context.auth.uid).get();

  if (callerDoc.data()?.role !== 'admin') {
    throw new functions.https.HttpsError('permission-denied', 'Admin access only');
  }

  const walletsSnap = await db.collection('wallets').get();
  const mismatches = [];

  for (const wDoc of walletsSnap.docs) {
    const wData = wDoc.data();
    const txnsSnap = await db.collection('wallet_transactions')
        .where('walletOwner', '==', wDoc.id)
        .get();

    let calc = 0;
    txnsSnap.forEach(t => {
      const d = t.data();
      calc += d.type === 'credit' ? d.amount : -d.amount;
    });

    if (Math.abs((wData.balance || 0) - calc) > 0.01) {
      mismatches.push({ walletId: wDoc.id, current: wData.balance, calculated: calc });
    }
  }

  if (mismatches.length > 0) {
    await db.collection('admin_alerts').add({
      type: 'reconciliation_mismatch',
      details: mismatches,
      createdAt: FieldValue.serverTimestamp()
    });
  }

  return { scanned: walletsSnap.size, mismatchCount: mismatches.length, mismatches };
});