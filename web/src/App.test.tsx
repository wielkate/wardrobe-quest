import { renderToStaticMarkup } from "react-dom/server";
import { expect, test } from "vitest";
import { App } from "./App";

test("shows the app name", () => {
  expect(renderToStaticMarkup(<App />)).toContain("Wardrobe Quest");
});
