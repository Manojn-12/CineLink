"use strict";
Object.defineProperty(exports, "__esModule", { value: true });
const utils_1 = require("../utils");
describe('MLM Math Logic', () => {
    test('roundToPaise should handle floats correctly', () => {
        expect((0, utils_1.roundToPaise)(10.123)).toBe(10.12);
        expect((0, utils_1.roundToPaise)(10.126)).toBe(10.13);
        expect((0, utils_1.roundToPaise)(10.5)).toBe(10.50);
    });
    test('Distribution Calculation', () => {
        // Scenario: Service Fee = 50. Pool = 25 (50%).
        const serviceFee = 50;
        const pool = (0, utils_1.roundToPaise)(serviceFee * 0.5); // 25.00
        // Percentages: [25, 20, 15, 12, 10, 8, 5, 2, 2, 1]
        const percentages = [25, 20, 15, 12, 10, 8, 5, 2, 2, 1];
        let distributed = 0;
        const payouts = percentages.map(pct => {
            const amt = (0, utils_1.roundToPaise)((pool * pct) / 100);
            distributed += amt;
            return amt;
        });
        // Level 1: 25% of 25 = 6.25
        expect(payouts[0]).toBe(6.25);
        // Level 10: 1% of 25 = 0.25
        expect(payouts[9]).toBe(0.25);
        // Total distributed should equal pool (or leave tiny remainder)
        expect(distributed).toBeLessThanOrEqual(pool);
        // Remainder check
        const remainder = (0, utils_1.roundToPaise)(pool - distributed);
        expect(remainder).toBeGreaterThanOrEqual(0);
    });
});
//# sourceMappingURL=mlm.test.js.map