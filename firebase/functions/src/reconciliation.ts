import * as functions from 'firebase-functions';
import * as admin from 'firebase-admin';
import { FieldValue } from 'firebase-admin/firestore'; // <--- Key Fix

// Safe admin init
if (!admin.apps.length) admin.initializeApp();

interface Mismatch {
  walletId: string;
  currentBalance: number;
  calculatedBalance: number;
  diff: number;
}

/**
 * reconcileWallets - Callable Function (Admin Only)
 * Scans all wallets and verifies if (Balance == Sum of Transactions).
 * Returns a list of mismatched wallets.
 */
export const reconcileWallets = functions.https.onCall(async (data: any, context: any) => {
  // 1. Auth Guard
  const callerUid = context.auth?.uid;
  if (!callerUid) throw new functions.https.HttpsError('unauthenticated', 'Must be authenticated');

  const db = admin.firestore();
  const callerDoc = await db.collection('users').doc(callerUid).get();
  if (!callerDoc.exists || callerDoc.data()?.role !== 'admin') {
    throw new functions.https.HttpsError('permission-denied', 'Only admins can run reconciliation');
  }

  // 2. Fetch all wallets
  const walletsSnap = await db.collection('wallets').get();
  const mismatches: Mismatch[] = [];
  let checkedCount = 0;

  console.log(`Starting reconciliation for ${walletsSnap.size} wallets...`);

  // 3. Process each wallet
  for (const wDoc of walletsSnap.docs) {
    const wData = wDoc.data();
    const walletId = wData.walletId;
    const currentBalance = Number(wData.balance || 0);

    const txnsSnap = await db.collection('wallet_transactions')
        .where('walletOwner', '==', walletId)
        .get();

    let calculatedBalance = 0;
    txnsSnap.forEach(tDoc => {
        const t = tDoc.data();
        const amt = Number(t.amount || 0);
        if (t.type === 'credit') {
            calculatedBalance += amt;
        } else if (t.type === 'debit') {
            calculatedBalance -= amt;
        }
    });

    calculatedBalance = Math.round(calculatedBalance * 100) / 100;

    if (Math.abs(currentBalance - calculatedBalance) > 0.01) {
        console.warn(`Mismatch found for wallet ${walletId}: stored=${currentBalance}, calc=${calculatedBalance}`);
        mismatches.push({
            walletId,
            currentBalance,
            calculatedBalance,
            diff: Math.round((currentBalance - calculatedBalance) * 100) / 100
        });
    }
    checkedCount++;
  }

  // 4. Log Results
  if (mismatches.length > 0) {
      await db.collection('admin_alerts').add({
          type: 'reconciliation_mismatch',
          count: mismatches.length,
          details: mismatches,
          severity: 'critical',
          status: 'open',
          createdAt: FieldValue.serverTimestamp() // <--- Fixed usage
      });
  }

  return {
      success: true,
      scanned: checkedCount,
      mismatchCount: mismatches.length,
      mismatches
  };
});