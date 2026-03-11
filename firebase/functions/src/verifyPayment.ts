import * as functions from 'firebase-functions';
import * as admin from 'firebase-admin';
import { hmacSha256 } from './utils';
import { onBookingConfirmed } from './onBookingConfirmed';

if (!admin.apps.length) admin.initializeApp();
const db = admin.firestore();


export const verifyPayment = functions.https.onRequest(async (req, res) => {
  try {
    const configSecret = (functions as any).config?.()?.razorpay?.key_secret;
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
    const expected = hmacSha256(keySecret, payload);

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

      // Lock seats in the show map
      await onBookingConfirmed(bookingId);
    }

    res.status(200).send('Success');
  } catch (err) {
    res.status(500).send('Internal error');
  }
});