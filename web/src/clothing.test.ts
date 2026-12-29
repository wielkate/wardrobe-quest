import { expect, test } from "vitest";
import { layers, takeOff, toggle, putOn } from "./clothing";

test("puts an item on and takes it off again", () => {
  const worn = toggle({}, "TOP", "a");

  expect(worn).toEqual({ TOP: "a" });
  expect(toggle(worn, "TOP", "a")).toEqual({});
});

test("a dress replaces the top and bottom, and the other way round", () => {
  const dressed = toggle({ TOP: "t", BOTTOM: "b", SHOES: "s" }, "DRESS", "d");

  expect(dressed).toEqual({ DRESS: "d", SHOES: "s" });
  expect(toggle(dressed, "TOP", "t")).toEqual({ TOP: "t", SHOES: "s" });
});

test("orders layers from the body outwards", () => {
  expect(layers({ OUTERWEAR: "o", TOP: "t", ACCESSORY: "a", SHOES: "s", BOTTOM: "b" })).toEqual([
    "s",
    "b",
    "t",
    "o",
    "a",
  ]);
});

test("takes off a deleted item", () => {
  expect(takeOff({ TOP: "t", SHOES: "s" }, "t")).toEqual({ SHOES: "s" });
});

test("dropping a worn item keeps it on, and a dropped dress replaces the top", () => {
  const worn = { TOP: "top-1" };
  expect(putOn(worn, "TOP", "top-1")).toEqual(worn);
  expect(putOn(worn, "DRESS", "dress-1")).toEqual({ DRESS: "dress-1" });
});
