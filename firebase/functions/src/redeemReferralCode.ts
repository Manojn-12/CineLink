import * as functions from 'firebase-functions';
import * as admin from 'firebase-admin';
import { Timestamp, FieldValue } from 'firebase-admin/firestore';
import { fetchAdminSettings } from './utils';

// Safe init
if (!admin.apps.length) admin.initializeApp();

/**
 * redeemReferralCode (callable)
 * - Auth required
 * - Validates referral code exists, active, not expired
 * - Prevents self-referral
 * - Idempotent for (referrer, referred) pair
 * - Sets user.referredBy, increments usageCount
 * - Writes referrals/{id}
 * - Optional signup bonus (referralSignupBonus in admin_settings)
 *
 * Input: { code: string }
 * Return: { success: boolean, message: string, referrerUid?: string }
 */
export const redeemReferralCode = functions.https.onCall(async (data: any, context: any) => {
  if (!context?.auth) {
    throw new functions.https.HttpsError('unauthenticated', 'Authentication required');
  }

  const callerUid = context.auth.uid;
  const rawCode = (data?.code as string | undefined) ?? '';
  const code = rawCode.trim();

  if (!code) {
    throw new functions.https.HttpsError('invalid-argument', 'Referral code required');
  }

  const db = admin.firestore();

  try {
    // 1) Find code doc
    const q = await db.collection('referralCodes')
      .where('code', '==', code)
      .limit(1)
      .get();

    if (q.empty) {
      throw new functions.https.HttpsError('not-found', 'Referral code not found');
    }

    const codeDoc = q.docs[0];
    const codeData = codeDoc.data() as any;

    // 2) Validate active and expiry
    if (!codeData.active) {
      throw new functions.https.HttpsError('failed-precondition', 'Referral code is not active');
    }

    const expiresAt = codeData.expiresAt as Timestamp | undefined;
    if (expiresAt && expiresAt.toMillis() <= Date.now()) {
      throw new functions.https.HttpsError('failed-precondition', 'Referral code expired');
    }

    const referrerUid = codeData.ownerUid as string | undefined;
    if (!referrerUid) {
      throw new functions.https.HttpsError('failed-precondition', 'Referral code has no owner');
    }

    if (referrerUid === callerUid) {
      throw new functions.https.HttpsError('failed-precondition', 'Cannot redeem your own referral code');
    }

    // 3) Idempotency: already redeemed pair?
    const existingRef = await db.collection('referrals')
      .where('referrerUid', '==', referrerUid)
      .where('referredUid', '==', callerUid)
      .limit(1)
      .get();

    if (!existingRef.empty) {
      return { success: true, message: 'Already redeemed', referrerUid };
    }

    // 4) Optional signup bonus from admin_settings
    const settings = await fetchAdminSettings();
    const signUpBonus = Number((settings as any).referralSignupBonus ?? 0);

    // 5) Transaction: set user.referredBy, increment usage count, create referral, optional wallet credit
    await db.runTransaction(async t => {
      const userRef = db.collection('users').doc(callerUid);
      const userSnap = await t.get(userRef);
      if (!userSnap.exists) {
        throw new functions.https.HttpsError('not-found', 'User not found');
      }

      const userData = userSnap.data() as any;
      if (userData.referredBy) {
        // already has a referrer; do nothing (idempotent)
        return;
      }

      // 5a) user.referredBy
      t.update(userRef, {
        referredBy: referrerUid,
        updatedAt: FieldValue.serverTimestamp()
      });

      // 5b) increment usageCount on code
      t.update(codeDoc.ref, {
        usageCount: FieldValue.increment(1)
      });

      // 5c) referrals/{id}
      const refDoc = db.collection('referrals').doc();
      t.set(refDoc, {
        referralId: refDoc.id,
        codeId: codeDoc.id,
        code,
        referrerUid,
        referredUid: callerUid,
        createdAt: FieldValue.serverTimestamp()
      });

      // 5d) optional signup bonus for referrer
      if (signUpBonus > 0) {
        const walletRef = db.collection('wallets').doc(referrerUid);
        const walletSnap = await t.get(walletRef);

        if (!walletSnap.exists) {
          t.set(walletRef, {
            walletId: referrerUid,
            userId: referrerUid,
            balance: signUpBonus,
            totalEarned: signUpBonus,
            totalSpent: 0,
            currency: 'INR',
            createdAt: FieldValue.serverTimestamp()
          });
        } else {
          t.update(walletRef, {
            balance: FieldValue.increment(signUpBonus),
            totalEarned: FieldValue.increment(signUpBonus),
            updatedAt: FieldValue.serverTimestamp()
          });
        }

        const txnRef = db.collection('wallet_transactions').doc();
        t.set(txnRef, {
          txnId: txnRef.id,
          walletOwner: referrerUid,
          amount: signUpBonus,
          type: 'credit',
          source: 'referral_signup_bonus',
          description: `Signup bonus for referral ${callerUid}`,
          timestamp: FieldValue.serverTimestamp(),
          metadata: { referredUid: callerUid, code }
        });
      }
    });

    return { success: true, message: 'Referral redeemed', referrerUid };
  } catch (err: any) {
    if (err instanceof functions.https.HttpsError) throw err;
    console.error('redeemReferralCode error', err);
    throw new functions.https.HttpsError('internal', 'Could not redeem referral: ' + (err?.message || String(err)));
  }
});
