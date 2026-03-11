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
exports.expireReferralCodes = void 0;
const functions = __importStar(require("firebase-functions"));
const admin = __importStar(require("firebase-admin"));
if (!admin.apps.length)
    admin.initializeApp();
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
const hasSchedule = !!(functions.pubsub && typeof functions.pubsub.schedule === 'function');
exports.expireReferralCodes = hasSchedule
    ? functions.pubsub.schedule('0 0 1 * *').onRun(async () => {
        await runExpireLogic();
        return null;
    })
    : functions.https.onRequest(async (req, res) => {
        try {
            const result = await runExpireLogic();
            res.status(200).json({ ok: true, ...result });
        }
        catch (err) {
            res.status(500).json({ ok: false, error: String(err) });
        }
    });
//# sourceMappingURL=expireReferralCodes.js.map