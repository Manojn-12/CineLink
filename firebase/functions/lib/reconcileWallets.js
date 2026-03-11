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
const firestore_1 = require("firebase-admin/firestore");
if (!admin.apps.length)
    admin.initializeApp();
/**
 * Scans wallets and verifies balance vs transactions
 */
exports.reconcileWallets = functions.https.onCall(async (data, context) => {
    if (!context?.auth)
        throw new functions.https.HttpsError('unauthenticated', 'Login required');
    const db = admin.firestore();
    const callerDoc = await db.collection('users').doc(context.auth.uid).get();
    if (callerDoc.data()?.role !== 'admin') {
        throw new functions.https.HttpsError('permission-denied', 'Admin access only');
    }
    const walletsSnap = await db.collection('wallets').get();
    const mismatches = [];
    for (const wDoc of walletsSnap.docs) {
        const wData = wDoc.data();
        const txnsSnap = await db.collection('wallet_transactions')
            .where('walletOwner', '==', wDoc.id)
            .get();
        let calc = 0;
        txnsSnap.forEach(t => {
            const d = t.data();
            calc += d.type === 'credit' ? d.amount : -d.amount;
        });
        if (Math.abs((wData.balance || 0) - calc) > 0.01) {
            mismatches.push({ walletId: wDoc.id, current: wData.balance, calculated: calc });
        }
    }
    if (mismatches.length > 0) {
        await db.collection('admin_alerts').add({
            type: 'reconciliation_mismatch',
            details: mismatches,
            createdAt: firestore_1.FieldValue.serverTimestamp()
        });
    }
    return { scanned: walletsSnap.size, mismatchCount: mismatches.length, mismatches };
});
//# sourceMappingURL=reconcileWallets.js.map