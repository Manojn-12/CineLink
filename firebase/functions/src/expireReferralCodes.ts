import * as functions from 'firebase-functions';
import * as admin from 'firebase-admin';

if (!admin.apps.length) admin.initializeApp();

async function runExpireLogic() {
  const db = admin.firestore();
  const now = admin.firestore.Timestamp.now();

  // Find active codes where current time is past the expiry time
  const q = db.collection('referralCodes')
    .where('active', '==', true)
    .where('expiresAt', '<=', now)
    .limit(500);

  const snap = await q.get();
  if (snap.empty) {
    console.log('No expired codes found.');
    return { expired: 0 };
  }

  const batch = db.batch();
  snap.docs.forEach(doc => {
    batch.update(doc.ref, { active: false });
    const auditRef = db.collection('referral_code_audit').doc();
    batch.set(auditRef, {
      codeId: doc.id,
      action: 'expired',
      timestamp: admin.firestore.FieldValue.serverTimestamp(),
      data: doc.data()
    });
  });

  await batch.commit();
  console.log('Expired codes successfully processed:', snap.size);
  return { expired: snap.size };
}

// Fixed Export for Schedule
const hasSchedule = !!((functions as any).pubsub && typeof (functions as any).pubsub.schedule === 'function');

export const expireReferralCodes = hasSchedule
  ? functions.pubsub.schedule('0 0 1 * *').onRun(async () => { // Runs at midnight on 1st of every month
      await runExpireLogic();
      return null;
    })
  : functions.https.onRequest(async (req, res) => {
      try {
        const result = await runExpireLogic();
        res.status(200).json({ ok: true, ...result });
      } catch (err) {
        res.status(500).json({ ok: false, error: String(err) });
      }
    });