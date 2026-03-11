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
exports.validateReferralCode = void 0;
const functions = __importStar(require("firebase-functions"));
const admin = __importStar(require("firebase-admin"));
exports.validateReferralCode = functions.https.onCall(async (data, context) => {
    if (!context.auth) {
        throw new functions.https.HttpsError("unauthenticated", "Auth required.");
    }
    const codeToValidate = data.code?.trim();
    const callerUid = context.auth.uid;
    const db = admin.firestore();
    // 1. Fetch Code Data
    const snap = await db.collection("referralCodes")
        .where("code", "==", codeToValidate)
        .limit(1)
        .get();
    if (snap.empty) {
        return { success: false, message: "Invalid referral code." };
    }
    const doc = snap.docs[0];
    const referralData = doc.data();
    const codeOwnerUid = referralData.ownerUid;
    // 2. Self-Referral Check
    if (codeOwnerUid === callerUid) {
        return { success: false, message: "You cannot use your own code." };
    }
    // 3. Anti-Circular/Downline Check (10 Levels)
    // Verifies that the code owner is NOT in the buyer's own downline chain
    let checkRef = codeOwnerUid;
    for (let i = 0; i < 10 && checkRef; i++) {
        const ownerUserDoc = await db.collection('users').doc(checkRef).get();
        const parentReferrer = ownerUserDoc.data()?.referredBy;
        if (parentReferrer === callerUid) {
            return {
                success: false,
                message: "Downline restriction: You cannot use a code from a user you referred."
            };
        }
        checkRef = parentReferrer;
    }
    // 4. Usage Limit Check (Max 2 users) [Preserved as requested]
    const usageCount = referralData.usageCount || 0;
    if (usageCount >= 2) {
        return { success: false, message: "This code has reached its maximum usage limit." };
    }
    // 5. Monthly Expiry Check
    const expiresAt = referralData.expiresAt.toDate();
    if (expiresAt < new Date()) {
        return { success: false, message: "This code expired at the end of its generated month." };
    }
    return { success: true, message: "Code applied successfully!" };
});
//# sourceMappingURL=validateReferralCode.js.map