import { expect, test } from "vitest";
import type { Item } from "./api";
import { arrowCategories, canFlip, describeMissing, flip, isComplete, wear } from "./suggestion";

const options: Item[] = [
  { id: "top-1", category: "TOP" },
  { id: "top-2", category: "TOP" },
  { id: "shoes-1", category: "SHOES" },
];

test("flips through a category and wraps around", () => {
  expect(flip({ TOP: "top-2" }, options, "TOP", 1)).toEqual({ TOP: "top-1" });
  expect(flip({ TOP: "top-1" }, options, "TOP", -1)).toEqual({ TOP: "top-2" });
});

test("starts at an end from an item that is not an option", () => {
  expect(flip({ TOP: "summer-top" }, options, "TOP", 1)).toEqual({ TOP: "top-1" });
  expect(flip({}, options, "TOP", -1)).toEqual({ TOP: "top-2" });
});

test("offers arrows only when there is something else to wear", () => {
  expect(canFlip({ SHOES: "shoes-1" }, options, "SHOES")).toBe(false);
  expect(canFlip({ TOP: "top-1" }, options, "TOP")).toBe(true);
});

test("swaps the top and bottom arrows for a dress", () => {
  expect(arrowCategories({ DRESS: "dress-1" })).toEqual(["DRESS", "SHOES"]);
});

test("needs shoes for a complete outfit", () => {
  expect(isComplete(wear([{ id: "d", category: "DRESS" }]))).toBe(false);
  expect(isComplete(wear([{ id: "d", category: "DRESS" }, options[2]]))).toBe(true);
});

test("names what is missing", () => {
  expect(describeMissing(["SHOES", "BOTTOM"])).toContain("bottom, shoes");
});
