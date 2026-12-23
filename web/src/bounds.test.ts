import { expect, test } from "vitest";
import { opaqueBounds } from "./bounds";

test("finds the box around the visible pixels", () => {
  const data = new Uint8ClampedArray(4 * 3 * 4);
  data[(1 * 4 + 1) * 4 + 3] = 255;
  data[(2 * 4 + 2) * 4 + 3] = 255;

  expect(opaqueBounds(data, 4, 3)).toEqual({ x: 1, y: 1, width: 2, height: 2 });
});

test("has no box for an empty image", () => {
  expect(opaqueBounds(new Uint8ClampedArray(16), 2, 2)).toBeUndefined();
});
