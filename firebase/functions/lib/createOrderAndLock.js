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
var __importDefault = (this && this.__importDefault) || function (mod) {
    return (mod && mod.__esModule) ? mod : { "default": mod };
};
Object.defineProperty(exports, "__esModule", { value: true });
exports.createOrderAndLock = void 0;
const functions = __importStar(require("firebase-functions"));
const admin = __importStar(require("firebase-admin"));
const razorpay_1 = __importDefault(require("razorpay"));
const firestore_1 = require("firebase-admin/firestore");
const utils_1 = require("./utils");
function getRazorpayClient() {
    const cfg = functions.config?.()?.razorpay;
    const key_id = cfg?.key_id || process.env.RAZORPAY_KEY_ID;
    const key_secret = cfg?.key_secret || process.env.RAZORPAY_KEY_SECRET;
    if (!key_id || !key_secret)
        throw new Error("Razorpay keys not configured");
    return new razorpay_1.default({ key_id, key_secret });
}
exports.createOrderAndLock = functions.https.onCall(async (data, context) => {
    if (!context?.auth)
        throw new functions.https.HttpsError("unauthenticated", "Login required");
    const uid = context.auth.uid;
    const { showId, seats, referralCode, useWallet } = data;
    if (!showId || !seats || !Array.isArray(seats)) {
        throw new functions.https.HttpsError("invalid-argument", "Missing showId or seats");
    }
    const db = admin.firestore();
    const settings = await (0, utils_1.fetchAdminSettings)();
    try {
        const result = await db.runTransaction(async (t) => {
            const showSnap = await t.get(db.collection("shows").doc(showId));
            const walletSnap = await t.get(db.collection("wallets").doc(uid));
            if (!showSnap.exists)
                throw new Error("Show not found");
            const show = showSnap.data();
            // Price logic
            const perSeatPrice = Number(show.basePrice || 0);
            const baseTotal = perSeatPrice * seats.length;
            const fee = (0, utils_1.roundToPaise)((baseTotal * settings.serviceFeePercent) / 100);
            const grandTotal = baseTotal + fee;
            let walletUsed = 0;
            if (useWallet && walletSnap.exists) {
                walletUsed = Math.min(walletSnap.data()?.balance || 0, grandTotal);
            }
            const finalPayable = grandTotal - walletUsed;
            // Lock seats
            const lockedUntil = firestore_1.Timestamp.fromMillis(Date.now() + (5 * 60 * 1000));
            const newLocks = (show.lockedSeats || []).filter((ls) => ls.lockedUntil.toMillis() > Date.now());
            seats.forEach(s => newLocks.push({ seatId: s, lockedBy: uid, lockedUntil }));
            const bookingRef = db.collection("bookings").doc();
            t.update(db.collection("shows").doc(showId), { lockedSeats: newLocks });
            t.set(bookingRef, {
                bookingId: bookingRef.id,
                userUid: uid,
                showId,
                movieTitle: show.movieTitle,
                seats: seats.map(s => ({ seatId: s, price: perSeatPrice })),
                totalAmount: grandTotal,
                walletUsed,
                finalPaid: finalPayable,
                status: "pending",
                createdAt: firestore_1.FieldValue.serverTimestamp()
            });
            return { finalPayable, bookingId: bookingRef.id };
        });
        const paise = Math.round(result.finalPayable * 100);
        const rp = getRazorpayClient();
        const order = await rp.orders.create({ amount: paise, currency: "INR", receipt: result.bookingId });
        await db.collection("bookings").doc(result.bookingId).update({ razorpayOrderId: order.id });
        return { success: true, orderId: order.id, bookingId: result.bookingId, amountPaise: paise };
    }
    catch (err) {
        throw new functions.https.HttpsError("internal", err.message);
    }
});
//# sourceMappingURL=createOrderAndLock.js.map