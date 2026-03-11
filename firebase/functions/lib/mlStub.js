"use strict";
/**
 * mlStub.ts
 * Simulates a Fraud Prediction Model.
 */
Object.defineProperty(exports, "__esModule", { value: true });
exports.predictFraudScore = predictFraudScore;
/**
 * Returns a risk score between 0.0 (Safe) and 1.0 (Critical Risk).
 */
function predictFraudScore(features) {
    let score = 0.0;
    // Feature 1: Device Collision (High Impact)
    // If > 2 users share a device, risk increases rapidly.
    if (features.deviceCollisionCount > 2)
        score += 0.4;
    if (features.deviceCollisionCount > 5)
        score += 0.3; // Cumulative 0.7
    // Feature 2: High Velocity (Spamming)
    if (features.walletTxnVelocity > 15)
        score += 0.2;
    // Feature 3: New Account + High Activity (Abuse pattern)
    if (features.accountAgeHours < 24 && features.referralCount > 3) {
        score += 0.3;
    }
    return Math.min(score, 1.0);
}
//# sourceMappingURL=mlStub.js.map