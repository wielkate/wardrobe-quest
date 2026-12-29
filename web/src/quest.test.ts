import { expect, test } from "vitest";
import { challengeOf, streak } from "./quest";

const now = new Date(2026, 11, 29, 13);
const on = (day: number) => new Date(2026, 11, day, 9).toISOString();

test("the challenge stays all day and changes the next day", () => {
  expect(challengeOf(new Date(2026, 11, 29, 0, 1))).toBe(challengeOf(new Date(2026, 11, 29, 23, 59)));
  expect(challengeOf(new Date(2026, 11, 30))).not.toBe(challengeOf(now));
});

test("counts the days in a row with a saved outfit", () => {
  expect(streak([on(29), on(29), on(28), on(27), on(25)], now)).toBe(3);
  expect(streak([on(28), on(27)], now)).toBe(2);
  expect(streak([on(27)], now)).toBe(0);
});
