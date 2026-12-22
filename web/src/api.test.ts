import { expect, test } from "vitest";
import { csrfToken } from "./api";

test("reads the CSRF token among other cookies", () => {
  expect(csrfToken("theme=light; XSRF-TOKEN=abc-123")).toBe("abc-123");
});

test("has no token without the cookie", () => {
  expect(csrfToken("theme=light")).toBeUndefined();
});
