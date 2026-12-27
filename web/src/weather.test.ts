import { expect, test } from "vitest";
import { describeWeather } from "./weather";

test("describes the temperature alone on a dry day", () => {
  expect(describeWeather({ season: "SUMMER", temperature: "HOT", rain: false, snow: false })).toBe("Hot");
});

test("adds rain and snow", () => {
  expect(describeWeather({ season: "WINTER", temperature: "COLD", rain: true, snow: true })).toBe("Cold, rain, snow");
});
