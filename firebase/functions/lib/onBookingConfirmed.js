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
exports.onBookingConfirmed = onBookingConfirmed;
const admin = __importStar(require("firebase-admin"));
const firestore_1 = require("firebase-admin/firestore");
const utils_1 = require("./utils");
async function onBookingConfirmed(bookingId) {
    const db = admin.firestore();
    const bookingSnap = await db.collection('bookings').doc(bookingId).get();
    if (!bookingSnap.exists)
        return;
    const { userUid, serviceFee, referralCodeUsed, walletUsed } = bookingSnap.data();
    const settings = await (0, utils_1.fetchAdminSettings)();
    const pool = (0, utils_1.roundToPaise)((serviceFee * settings.referralPoolPercent) / 100);
    // 1. Audit Wallet deduction if used
    if (walletUsed > 0) {
        await db.collection('wallet_transactions').add({
            walletOwner: userUid, amount: walletUsed, type: 'debit', source: 'booking_payment', timestamp: firestore_1.FieldValue.serverTimestamp()
        });
    }
    // 2. Multi-Level Marketing Distribution (Levels 1-10)
    if (referralCodeUsed) {
        const codeSnap = await db.collection('referralCodes').where('code', '==', referralCodeUsed).limit(1).get();
        if (!codeSnap.empty) {
            let currentRef = codeSnap.docs[0].data().ownerUid;
            for (let i = 0; i < 10 && currentRef; i++) {
                const reward = (0, utils_1.roundToPaise)((pool * (settings.referralDistribution[i] || 0)) / 100);
                if (reward > 0) {
                    await db.collection('wallets').doc(currentRef).set({
                        balance: firestore_1.FieldValue.increment(reward), totalEarned: firestore_1.FieldValue.increment(reward)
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
    const newCode = (0, utils_1.generateReferralCode)(userUid, bookingId);
    await db.collection('referralCodes').add({
        code: newCode,
        ownerUid: userUid,
        active: true,
        usageCount: 0,
        expiresAt: firestore_1.Timestamp.fromDate(endOfMonth), // Hard expiry at month-end
        createdAt: firestore_1.FieldValue.serverTimestamp()
    });
}
//# sourceMappingURL=onBookingConfirmed.js.map