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
exports.verifyPayment = void 0;
const functions = __importStar(require("firebase-functions"));
const admin = __importStar(require("firebase-admin"));
const utils_1 = require("./utils");
const onBookingConfirmed_1 = require("./onBookingConfirmed");
if (!admin.apps.length)
    admin.initializeApp();
const db = admin.firestore();
// 🚀 BARE MINIMUM DEFINITION: No runWith, no CPU, no Memory
exports.verifyPayment = functions.https.onRequest(async (req, res) => {
    try {
        const configSecret = functions.config?.()?.razorpay?.key_secret;
        const keySecret = configSecret || 'cinelink_secret_123';
        const body = req.body || {};
        const razorpayOrderId = body.razorpay_order_id || body.payload?.payment?.entity?.order_id;
        const razorpayPaymentId = body.razorpay_payment_id || body.payload?.payment?.entity?.id;
        const signature = body.razorpay_signature || req.headers['x-razorpay-signature'];
        if (!razorpayOrderId || !razorpayPaymentId || !signature) {
            res.status(400).send('Missing fields');
            return;
        }
        const payload = `${razorpayOrderId}|${razorpayPaymentId}`;
        const expected = (0, utils_1.hmacSha256)(keySecret, payload);
        if (expected !== signature) {
            res.status(400).send('Invalid signature');
            return;
        }
        const metadata = body.metadata || (body.payload?.payment?.entity?.notes) || {};
        const bookingId = metadata.bookingId || metadata.booking_id || body.bookingId || null;
        if (bookingId) {
            const bookingRef = db.collection('bookings').doc(bookingId);
            // Physically confirm and trigger the seat lock
            await bookingRef.update({
                status: 'confirmed',
                confirmedAt: admin.firestore.FieldValue.serverTimestamp()
            });
            // 🔒 Lock seats in the show map
            await (0, onBookingConfirmed_1.onBookingConfirmed)(bookingId);
        }
        res.status(200).send('Success');
    }
    catch (err) {
        res.status(500).send('Internal error');
    }
});
//# sourceMappingURL=verifyPayment.js.map