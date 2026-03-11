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
exports.redeemReferralCode = void 0;
const functions = __importStar(require("firebase-functions"));
const admin = __importStar(require("firebase-admin"));
const firestore_1 = require("firebase-admin/firestore");
const utils_1 = require("./utils");
// Safe init
if (!admin.apps.length)
    admin.initializeApp();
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
exports.redeemReferralCode = functions.https.onCall(async (data, context) => {
    if (!context?.auth) {
        throw new functions.https.HttpsError('unauthenticated', 'Authentication required');
    }
    const callerUid = context.auth.uid;
    const rawCode = data?.code ?? '';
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
        const codeData = codeDoc.data();
        // 2) Validate active and expiry
        if (!codeData.active) {
            throw new functions.https.HttpsError('failed-precondition', 'Referral code is not active');
        }
        const expiresAt = codeData.expiresAt;
        if (expiresAt && expiresAt.toMillis() <= Date.now()) {
            throw new functions.https.HttpsError('failed-precondition', 'Referral code expired');
        }
        const referrerUid = codeData.ownerUid;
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
        const settings = await (0, utils_1.fetchAdminSettings)();
        const signUpBonus = Number(settings.referralSignupBonus ?? 0);
        // 5) Transaction: set user.referredBy, increment usage count, create referral, optional wallet credit
        await db.runTransaction(async (t) => {
            const userRef = db.collection('users').doc(callerUid);
            const userSnap = await t.get(userRef);
            if (!userSnap.exists) {
                throw new functions.https.HttpsError('not-found', 'User not found');
            }
            const userData = userSnap.data();
            if (userData.referredBy) {
                // already has a referrer; do nothing (idempotent)
                return;
            }
            // 5a) user.referredBy
            t.update(userRef, {
                referredBy: referrerUid,
                updatedAt: firestore_1.FieldValue.serverTimestamp()
            });
            // 5b) increment usageCount on code
            t.update(codeDoc.ref, {
                usageCount: firestore_1.FieldValue.increment(1)
            });
            // 5c) referrals/{id}
            const refDoc = db.collection('referrals').doc();
            t.set(refDoc, {
                referralId: refDoc.id,
                codeId: codeDoc.id,
                code,
                referrerUid,
                referredUid: callerUid,
                createdAt: firestore_1.FieldValue.serverTimestamp()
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
                        createdAt: firestore_1.FieldValue.serverTimestamp()
                    });
                }
                else {
                    t.update(walletRef, {
                        balance: firestore_1.FieldValue.increment(signUpBonus),
                        totalEarned: firestore_1.FieldValue.increment(signUpBonus),
                        updatedAt: firestore_1.FieldValue.serverTimestamp()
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
                    timestamp: firestore_1.FieldValue.serverTimestamp(),
                    metadata: { referredUid: callerUid, code }
                });
            }
        });
        return { success: true, message: 'Referral redeemed', referrerUid };
    }
    catch (err) {
        if (err instanceof functions.https.HttpsError)
            throw err;
        console.error('redeemReferralCode error', err);
        throw new functions.https.HttpsError('internal', 'Could not redeem referral: ' + (err?.message || String(err)));
    }
});
//# sourceMappingURL=redeemReferralCode.js.map