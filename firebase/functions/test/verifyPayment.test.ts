import * as admin from "firebase-admin";
import { assertSucceeds, initializeTestEnvironment } from "@firebase/rules-unit-testing";
import { hmacSha256 } from "../src/utils";
import * as crypto from "crypto";
import * as functions from "firebase-functions";

const PROJECT_ID = "cinelink-test";

describe("verifyPayment signature verification", () => {
  beforeAll(async () => {
    // No Firestore rule testing needed for this unit test
    // (initializeTestEnvironment kept for structure)
    await initializeTestEnvironment({
      projectId: PROJECT_ID,
    });
  });

  test("hmacSha256 computes expected signature", () => {
    const secret = "test_secret";
    const order = "order_ABC";
    const payment = "pay_123";
    const payload = `${order}|${payment}`;

    const sig = hmacSha256(secret, payload);
    const expected = crypto
      .createHmac("sha256", secret)
      .update(payload)
      .digest("hex");

    expect(typeof sig).toBe("string");
    expect(sig).toBe(expected);
  });
});
