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
exports.onBookingUpdateTrigger = exports.expireReferralCodes = exports.verifyPayment = exports.getReferralStats = exports.reconcileWallets = exports.fraudDetector = exports.redeemReferralCode = exports.validateReferralCode = exports.confirmPayment = exports.createOrderAndLock = void 0;
const functions = __importStar(require("firebase-functions"));
const admin = __importStar(require("firebase-admin"));
// Direct import to ensure serverTimestamp is NEVER undefined
const firestore_1 = require("firebase-admin/firestore");
if (!admin.apps.length)
    admin.initializeApp();
// Export Modular Functions
var createOrderAndLock_1 = require("./createOrderAndLock");
Object.defineProperty(exports, "createOrderAndLock", { enumerable: true, get: function () { return createOrderAndLock_1.createOrderAndLock; } });
var confirmPayment_1 = require("./confirmPayment");
Object.defineProperty(exports, "confirmPayment", { enumerable: true, get: function () { return confirmPayment_1.confirmPayment; } });
var validateReferralCode_1 = require("./validateReferralCode");
Object.defineProperty(exports, "validateReferralCode", { enumerable: true, get: function () { return validateReferralCode_1.validateReferralCode; } });
var redeemReferralCode_1 = require("./redeemReferralCode");
Object.defineProperty(exports, "redeemReferralCode", { enumerable: true, get: function () { return redeemReferralCode_1.redeemReferralCode; } });
var fraudDetector_1 = require("./fraudDetector");
Object.defineProperty(exports, "fraudDetector", { enumerable: true, get: function () { return fraudDetector_1.fraudDetector; } });
var reconcileWallets_1 = require("./reconcileWallets");
Object.defineProperty(exports, "reconcileWallets", { enumerable: true, get: function () { return reconcileWallets_1.reconcileWallets; } });
var getReferralStats_1 = require("./getReferralStats");
Object.defineProperty(exports, "getReferralStats", { enumerable: true, get: function () { return getReferralStats_1.getReferralStats; } });
var verifyPayment_1 = require("./verifyPayment");
Object.defineProperty(exports, "verifyPayment", { enumerable: true, get: function () { return verifyPayment_1.verifyPayment; } });
var expireReferralCodes_1 = require("./expireReferralCodes");
Object.defineProperty(exports, "expireReferralCodes", { enumerable: true, get: function () { return expireReferralCodes_1.expireReferralCodes; } });
/**
 * 🚀 MASTER TRIGGER: Seat Status Synchronization
 */
exports.onBookingUpdateTrigger = functions.firestore
    .document('bookings/{bookingId}')
    .onUpdate(async (change, context) => {
    const newData = change.after.data();
    const prevData = change.before.data();
    // Check for confirmed status transition
    if (prevData?.status !== 'confirmed' && newData?.status === 'confirmed') {
        const { showId, seats } = newData;
        if (!showId || !seats || !Array.isArray(seats)) {
            console.error("Trigger Error: Missing showId or seats array.");
            return null;
        }
        const batch = admin.firestore().batch();
        // Use the directly imported FieldValue
        const timestamp = firestore_1.FieldValue.serverTimestamp();
        seats.forEach((seat) => {
            // Support both seat object and raw string formats
            const id = typeof seat === 'string' ? seat : seat.seatId;
            if (id) {
                const seatRef = admin.firestore()
                    .collection('shows').doc(showId)
                    .collection('seats').doc(id);
                // Mark seat as sold permanently
                batch.set(seatRef, {
                    status: 'sold',
                    updatedAt: timestamp
                }, { merge: true });
            }
        });
        console.log(`Success: Sold ${seats.length} seats for show ${showId}`);
        return batch.commit();
    }
    return null;
});
//# sourceMappingURL=index.js.map