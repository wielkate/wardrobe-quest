import { renderToStaticMarkup } from "react-dom/server";
import { expect, test } from "vitest";
import type { Item } from "./api";
import { ItemGrid } from "./ItemGrid";

const items: Item[] = [
  { id: "top-1", category: "TOP" },
  { id: "shoes-1", category: "SHOES" },
];

const ignore = () => {};

test("shows only the items of the selected category", () => {
  const markup = renderToStaticMarkup(
    <ItemGrid items={items} category="TOP" worn={{}} generating={null} disabled={false} onWear={ignore} onDelete={ignore} />,
  );

  expect(markup).toContain("top-1");
  expect(markup).not.toContain("shoes-1");
});

test("shows the loading card only in the category being generated", () => {
  const render = (category: "TOP" | "SHOES") =>
    renderToStaticMarkup(
      <ItemGrid items={items} category={category} worn={{}} generating="TOP" disabled onWear={ignore} onDelete={ignore} />,
    );

  expect(render("TOP")).toContain("Drawing your item");
  expect(render("SHOES")).not.toContain("Drawing your item");
});
