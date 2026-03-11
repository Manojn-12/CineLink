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
exports.reconcileWallets = void 0;
const functions = __importStar(require("firebase-functions"));
const admin = __importStar(require("firebase-admin"));
const firestore_1 = require("firebase-admin/firestore"); // <--- Key Fix
// Safe admin init
if (!admin.apps.length)
    admin.initializeApp();
/**
 * reconcileWallets - Callable Function (Admin Only)
 * Scans all wallets and verifies if (Balance == Sum of Transactions).
 * Returns a list of mismatched wallets.
 */
exports.reconcileWallets = functions.https.onCall(async (data, context) => {
    // 1. Auth Guard
    const callerUid = context.auth?.uid;
    if (!callerUid)
        throw new functions.https.HttpsError('unauthenticated', 'Must be authenticated');
    const db = admin.firestore();
    const callerDoc = await db.collection('users').doc(callerUid).get();
    if (!callerDoc.exists || callerDoc.data()?.role !== 'admin') {
        throw new functions.https.HttpsError('permission-denied', 'Only admins can run reconciliation');
    }
    // 2. Fetch all wallets
    const walletsSnap = await db.collection('wallets').get();
    const mismatches = [];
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
            }
            else if (t.type === 'debit') {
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
            createdAt: firestore_1.FieldValue.serverTimestamp() // <--- Fixed usage
        });
    }
    return {
        success: true,
        scanned: checkedCount,
        mismatchCount: mismatches.length,
        mismatches
    };
});
//# sourceMappingURL=reconciliation.js.map