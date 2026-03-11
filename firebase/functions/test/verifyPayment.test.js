import { hmacSha256 } from "../src/utils";
import * as crypto from "crypto";

describe("verifyPayment signature verification", () => {
  test("hmacSha256 computes expected signature", () => {
    const secret = "test_secret";
    const order = "order_ABC";
    const payment = "pay_123";
    const payload = `${order}|${payment}`;

    const sig = hmacSha256(secret, payload);
    const expected = crypto.createHmac("sha256", secret).update(payload).digest("hex");

    expect(sig).toBe(expected);
  });
});
