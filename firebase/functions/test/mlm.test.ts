import { roundToPaise } from '../src/utils';

describe('MLM utils', () => {
  test('roundToPaise should round properly', () => {
    expect(roundToPaise(6.259)).toBe(6.26);
    expect(roundToPaise(6.254)).toBe(6.25);
    expect(roundToPaise(0.125)).toBe(0.12);
    expect(roundToPaise(0.126)).toBe(0.13);
  });
});