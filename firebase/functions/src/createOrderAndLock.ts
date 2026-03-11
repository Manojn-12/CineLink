import * as functions from "firebase-functions";
import * as admin from "firebase-admin";
import Razorpay from "razorpay";
import { Timestamp, FieldValue } from "firebase-admin/firestore";
import { fetchAdminSettings, roundToPaise } from "./utils";

function getRazorpayClient() {
  const cfg = (functions as any).config?.()?.razorpay;
  const key_id = cfg?.key_id || process.env.RAZORPAY_KEY_ID;
  const key_secret = cfg?.key_secret || process.env.RAZORPAY_KEY_SECRET;
  if (!key_id || !key_secret) throw new Error("Razorpay keys not configured");
  return new Razorpay({ key_id, key_secret });
}

export const createOrderAndLock = functions.https.onCall(async (data, context) => {
  if (!context?.auth) throw new functions.https.HttpsError("unauthenticated", "Login required");

  const uid = context.auth.uid;
  const { showId, seats, referralCode, useWallet } = data;

  if (!showId || !seats || !Array.isArray(seats)) {
    throw new functions.https.HttpsError("invalid-argument", "Missing showId or seats");
  }

  const db = admin.firestore();
  const settings = await fetchAdminSettings();

  try {
    const result = await db.runTransaction(async (t) => {
      const showSnap = await t.get(db.collection("shows").doc(showId));
      const walletSnap = await t.get(db.collection("wallets").doc(uid));

      if (!showSnap.exists) throw new Error("Show not found");
      const show = showSnap.data() as any;

      // Price logic
      const perSeatPrice = Number(show.basePrice || 0);
      const baseTotal = perSeatPrice * seats.length;
      const fee = roundToPaise((baseTotal * settings.serviceFeePercent) / 100);
      const grandTotal = baseTotal + fee;

      let walletUsed = 0;
      if (useWallet && walletSnap.exists) {
        walletUsed = Math.min(walletSnap.data()?.balance || 0, grandTotal);
      }
      const finalPayable = grandTotal - walletUsed;

      // Lock seats
      const lockedUntil = Timestamp.fromMillis(Date.now() + (5 * 60 * 1000));
      const newLocks = (show.lockedSeats || []).filter((ls: any) => ls.lockedUntil.toMillis() > Date.now());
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
        createdAt: FieldValue.serverTimestamp()
      });

      return { finalPayable, bookingId: bookingRef.id };
    });

    const paise = Math.round(result.finalPayable * 100);
    const rp = getRazorpayClient();
    const order = await rp.orders.create({ amount: paise, currency: "INR", receipt: result.bookingId });

    await db.collection("bookings").doc(result.bookingId).update({ razorpayOrderId: order.id });
    return { success: true, orderId: order.id, bookingId: result.bookingId, amountPaise: paise };

  } catch (err: any) {
    throw new functions.https.HttpsError("internal", err.message);
  }
});