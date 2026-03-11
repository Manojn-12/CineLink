import * as functions from 'firebase-functions';
import * as admin from 'firebase-admin';
import { FieldValue } from 'firebase-admin/firestore';
import { hmacSha256 } from './utils';
import { onBookingConfirmed } from './onBookingConfirmed';

export const confirmPayment = functions.https.onCall(async (data, context) => {
  if (!context?.auth) throw new functions.https.HttpsError('unauthenticated', 'Auth required');

  const { razorpay_order_id, razorpay_payment_id, razorpay_signature, bookingId } = data;
  const secret = (functions as any).config?.()?.razorpay?.key_secret || process.env.RAZORPAY_KEY_SECRET;

  // Signature verification
  const expected = hmacSha256(secret, `${razorpay_order_id}|${razorpay_payment_id}`);
  if (expected !== razorpay_signature) throw new functions.https.HttpsError('invalid-argument', 'Fraudulent payment');

  const db = admin.firestore();
  const bookingRef = db.collection('bookings').doc(bookingId);

  await bookingRef.update({
    status: 'confirmed',
    paymentId: razorpay_payment_id,
    confirmedAt: FieldValue.serverTimestamp()
  });

  // Run MLM rewards in background
  onBookingConfirmed(bookingId).catch(e => console.error("MLM Error:", e));

  return { success: true };
});