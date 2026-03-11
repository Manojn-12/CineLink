"use strict";
Object.defineProperty(exports, "__esModule", { value: true });
const utils_1 = require("../src/utils");
describe('MLM utils', () => {
    test('roundToPaise should round properly', () => {
        expect((0, utils_1.roundToPaise)(6.259)).toBe(6.26);
        expect((0, utils_1.roundToPaise)(6.254)).toBe(6.25);
        expect((0, utils_1.roundToPaise)(0.125)).toBe(0.12);
        expect((0, utils_1.roundToPaise)(0.126)).toBe(0.13);
    });
});
//# sourceMappingURL=mlm.test.js.map