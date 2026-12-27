import { expect, test } from "vitest";
import { tagLabel, toggleValue } from "./tags";

test("adds a value after the others and removes it again", () => {
  expect(toggleValue(["NAVY"], "WHITE")).toEqual(["NAVY", "WHITE"]);
  expect(toggleValue(["NAVY", "WHITE"], "NAVY")).toEqual(["WHITE"]);
});

test("makes a value readable", () => {
  expect(tagLabel("SMART_CASUAL")).toBe("Smart casual");
});
