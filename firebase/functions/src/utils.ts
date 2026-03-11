import * as crypto from 'crypto';
import * as admin from 'firebase-admin';

/**
 * Round a number to 2 decimals (paise) and return number.
 * Uses rounding to nearest paise.
 */
export function roundToPaise(value: number): number {
  const scaled = value * 100;
  const fractional = scaled % 1;
  const rounded = fractional === 0.5 ? Math.floor(scaled) : Math.round(scaled);
  return rounded / 100;
}


/**
 * Generate a referral code string deterministically-ish using uid + bookingId + timestamp
 * Returns a short uppercase code (e.g., CL-A1B2C3)
 */
export function generateReferralCode(ownerUid: string, bookingId: string): string {
  const h = crypto.createHash('sha256');
  h.update(`${ownerUid}:${bookingId}:${Date.now()}`);
  const digest = h.digest('base64').replace(/[^A-Z0-9]/gi, '').substr(0, 8).toUpperCase();
  return `CL-${digest}`;
}

/**
 * Safe HMAC SHA256 for Razorpay signature verification
 */
export function hmacSha256(secret: string, payload: string): string {
  return crypto.createHmac('sha256', secret).update(payload).digest('hex');
}

/**
 * Add a small helper to get admin settings from Firestore.
 */
export async function fetchAdminSettings(): Promise<import('./types').AdminSettings> {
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
  const data = doc.data() as any;
  return {
    serviceFeePercent: data.serviceFeePercent ?? 10,
    referralPoolPercent: data.referralPoolPercent ?? 50,
    companySharePercent: data.companySharePercent ?? 50,
    referralExpiryDays: data.referralExpiryDays ?? 30,
    referralDistribution: (data.referralDistribution as number[]) ?? [25,20,15,12,10,8,5,2,2,1]
  };
}