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
exports.getReferralStats = void 0;
const functions = __importStar(require("firebase-functions"));
const admin = __importStar(require("firebase-admin"));
const firestore_1 = require("firebase-admin/firestore");
if (!admin.apps.length)
    admin.initializeApp();
/**
 * getReferralStats (callable) - admin only
 * Input: { sinceDays?: number }
 * Output: { data: [{ referrerUid, referralsCount, totalEarned }], count: number }
 */
exports.getReferralStats = functions.https.onCall(async (data, context) => {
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
    let q = db.collection('mlm_transactions');
    if (sinceDays && !isNaN(sinceDays) && sinceDays > 0) {
        const sinceTs = firestore_1.Timestamp.fromMillis(Date.now() - sinceDays * 24 * 60 * 60 * 1000);
        q = q.where('timestamp', '>=', sinceTs);
    }
    const snap = await q.get();
    const acc = new Map();
    snap.docs.forEach(doc => {
        const rec = doc.data();
        const toUser = rec.toUser;
        const amt = Number(rec.amount || 0);
        if (!acc.has(toUser))
            acc.set(toUser, { referralsCount: 0, totalEarned: 0 });
        const e = acc.get(toUser);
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
//# sourceMappingURL=getReferralStats.js.map