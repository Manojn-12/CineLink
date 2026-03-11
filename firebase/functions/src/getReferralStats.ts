import * as functions from 'firebase-functions';
import * as admin from 'firebase-admin';
import { Timestamp } from 'firebase-admin/firestore';

if (!admin.apps.length) admin.initializeApp();

/**
 * getReferralStats (callable) - admin only
 * Input: { sinceDays?: number }
 * Output: { data: [{ referrerUid, referralsCount, totalEarned }], count: number }
 */
export const getReferralStats = functions.https.onCall(async (data: any, context: any) => {
  if (!context?.auth) {
    throw new functions.https.HttpsError('unauthenticated', 'Auth required');
  }

  const callerUid = context.auth.uid;
  const db = admin.firestore();

  // check admin
  const callerDoc = await db.collection('users').doc(callerUid).get();
  if (!callerDoc.exists || callerDoc.data()?.role !== 'admin') {
    throw new functions.https.HttpsError('permission-denied', 'Admins only');
  }

  const sinceDays = data?.sinceDays ? Number(data.sinceDays) : null;
  let q: FirebaseFirestore.Query = db.collection('mlm_transactions');

  if (sinceDays && !isNaN(sinceDays) && sinceDays > 0) {
    const sinceTs = Timestamp.fromMillis(Date.now() - sinceDays * 24 * 60 * 60 * 1000);
    q = q.where('timestamp', '>=', sinceTs);
  }

  const snap = await q.get();
  const acc = new Map<string, { referralsCount: number; totalEarned: number }>();

  snap.docs.forEach(doc => {
    const rec = doc.data() as any;
    const toUser = rec.toUser as string;
    const amt = Number(rec.amount || 0);
    if (!acc.has(toUser)) acc.set(toUser, { referralsCount: 0, totalEarned: 0 });
    const e = acc.get(toUser)!;
    e.totalEarned += amt;
    e.referralsCount += 1;
  });

  const dataOut = Array.from(acc.entries()).map(([uid, v]) => ({
    referrerUid: uid,
    referralsCount: v.referralsCount,
    totalEarned: v.totalEarned
  }));

  return { data: dataOut, count: dataOut.length };
});
