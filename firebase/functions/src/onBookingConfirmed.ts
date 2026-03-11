import * as admin from 'firebase-admin';
import { FieldValue, Timestamp } from 'firebase-admin/firestore';
import { roundToPaise, generateReferralCode, fetchAdminSettings } from './utils';

export async function onBookingConfirmed(bookingId: string): Promise<void> {
  const db = admin.firestore();
  const bookingSnap = await db.collection('bookings').doc(bookingId).get();
  if (!bookingSnap.exists) return;

  const { userUid, serviceFee, referralCodeUsed, walletUsed } = bookingSnap.data() as any;
  const settings = await fetchAdminSettings();
  const pool = roundToPaise((serviceFee * settings.referralPoolPercent) / 100);

  // 1. Audit Wallet deduction if used
  if (walletUsed > 0) {
    await db.collection('wallet_transactions').add({
      walletOwner: userUid, amount: walletUsed, type: 'debit', source: 'booking_payment', timestamp: FieldValue.serverTimestamp()
    });
  }

  // 2. Multi-Level Marketing Distribution (Levels 1-10)
  if (referralCodeUsed) {
    const codeSnap = await db.collection('referralCodes').where('code', '==', referralCodeUsed).limit(1).get();
    if (!codeSnap.empty) {
      let currentRef = codeSnap.docs[0].data().ownerUid;
      for (let i = 0; i < 10 && currentRef; i++) {
        const reward = roundToPaise((pool * (settings.referralDistribution[i] || 0)) / 100);
        if (reward > 0) {
          await db.collection('wallets').doc(currentRef).set({
            balance: FieldValue.increment(reward), totalEarned: FieldValue.increment(reward)
          }, { merge: true });
        }
        const u = await db.collection('users').doc(currentRef).get();
        currentRef = u.data()?.referredBy || null;
      }
    }
  }

  // 3. New Referral Code Generation with End-of-Month Expiry
  const now = new Date();
  // Get the last day of the current month at 23:59:59
  const endOfMonth = new Date(now.getFullYear(), now.getMonth() + 1, 0, 23, 59, 59, 999);

  const newCode = generateReferralCode(userUid, bookingId);

  await db.collection('referralCodes').add({
      code: newCode,
      ownerUid: userUid,
      active: true,
      usageCount: 0,
      expiresAt: Timestamp.fromDate(endOfMonth), // Hard expiry at month-end
      createdAt: FieldValue.serverTimestamp()
  });
}