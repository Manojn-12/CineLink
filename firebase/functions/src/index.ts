import * as functions from 'firebase-functions';
import * as admin from 'firebase-admin';
// Direct import to ensure serverTimestamp is NEVER undefined
import { FieldValue } from 'firebase-admin/firestore';

if (!admin.apps.length) admin.initializeApp();

// Export Modular Functions
export { createOrderAndLock } from './createOrderAndLock';
export { confirmPayment } from './confirmPayment';
export { validateReferralCode } from './validateReferralCode';
export { redeemReferralCode } from './redeemReferralCode';
export { fraudDetector } from './fraudDetector';
export { reconcileWallets } from './reconcileWallets';
export { getReferralStats } from './getReferralStats';
export { verifyPayment } from './verifyPayment';
export { expireReferralCodes } from './expireReferralCodes';

/**
 * 🚀 MASTER TRIGGER: Seat Status Synchronization
 */
export const onBookingUpdateTrigger = functions.firestore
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
            const timestamp = FieldValue.serverTimestamp();

            seats.forEach((seat: any) => {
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