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
exports.confirmPayment = void 0;
const functions = __importStar(require("firebase-functions"));
const admin = __importStar(require("firebase-admin"));
const firestore_1 = require("firebase-admin/firestore");
const utils_1 = require("./utils");
const onBookingConfirmed_1 = require("./onBookingConfirmed");
exports.confirmPayment = functions.https.onCall(async (data, context) => {
    if (!context?.auth)
        throw new functions.https.HttpsError('unauthenticated', 'Auth required');
    const { razorpay_order_id, razorpay_payment_id, razorpay_signature, bookingId } = data;
    const secret = functions.config?.()?.razorpay?.key_secret || process.env.RAZORPAY_KEY_SECRET;
    // Signature verification
    const expected = (0, utils_1.hmacSha256)(secret, `${razorpay_order_id}|${razorpay_payment_id}`);
    if (expected !== razorpay_signature)
        throw new functions.https.HttpsError('invalid-argument', 'Fraudulent payment');
    const db = admin.firestore();
    const bookingRef = db.collection('bookings').doc(bookingId);
    await bookingRef.update({
        status: 'confirmed',
        paymentId: razorpay_payment_id,
        confirmedAt: firestore_1.FieldValue.serverTimestamp()
    });
    // Run MLM rewards in background
    (0, onBookingConfirmed_1.onBookingConfirmed)(bookingId).catch(e => console.error("MLM Error:", e));
    return { success: true };
});
//# sourceMappingURL=confirmPayment.js.map