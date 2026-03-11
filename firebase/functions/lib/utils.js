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
exports.roundToPaise = roundToPaise;
exports.generateReferralCode = generateReferralCode;
exports.hmacSha256 = hmacSha256;
exports.fetchAdminSettings = fetchAdminSettings;
const crypto = __importStar(require("crypto"));
const admin = __importStar(require("firebase-admin"));
/**
 * Round a number to 2 decimals (paise) and return number.
 * Uses rounding to nearest paise.
 */
function roundToPaise(value) {
    const scaled = value * 100;
    const fractional = scaled % 1;
    const rounded = fractional === 0.5 ? Math.floor(scaled) : Math.round(scaled);
    return rounded / 100;
}
/**
 * Generate a referral code string deterministically-ish using uid + bookingId + timestamp
 * Returns a short uppercase code (e.g., CL-A1B2C3)
 */
function generateReferralCode(ownerUid, bookingId) {
    const h = crypto.createHash('sha256');
    h.update(`${ownerUid}:${bookingId}:${Date.now()}`);
    const digest = h.digest('base64').replace(/[^A-Z0-9]/gi, '').substr(0, 8).toUpperCase();
    return `CL-${digest}`;
}
/**
 * Safe HMAC SHA256 for Razorpay signature verification
 */
function hmacSha256(secret, payload) {
    return crypto.createHmac('sha256', secret).update(payload).digest('hex');
}
/**
 * Add a small helper to get admin settings from Firestore.
 */
async function fetchAdminSettings() {
    const db = admin.firestore();
    const doc = await db.collection('admin_settings').doc('global').get();
    if (!doc.exists) {
        // fallback defaults aligned with project assumptions
        return {
            serviceFeePercent: 10,
            referralPoolPercent: 50,
            companySharePercent: 50,
            referralExpiryDays: 30,
            referralDistribution: [25, 20, 15, 12, 10, 8, 5, 2, 2, 1]
        };
    }
    const data = doc.data();
    return {
        serviceFeePercent: data.serviceFeePercent ?? 10,
        referralPoolPercent: data.referralPoolPercent ?? 50,
        companySharePercent: data.companySharePercent ?? 50,
        referralExpiryDays: data.referralExpiryDays ?? 30,
        referralDistribution: data.referralDistribution ?? [25, 20, 15, 12, 10, 8, 5, 2, 2, 1]
    };
}
//# sourceMappingURL=utils.js.map