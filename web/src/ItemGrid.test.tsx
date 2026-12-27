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
    <ItemGrid items={items} category="TOP" worn={{}} uploads={[]} disabled={false} onWear={ignore} onDelete={ignore} onEdit={ignore} onCancel={ignore} />,
  );

  expect(markup).toContain("top-1");
  expect(markup).toContain("Edit tags");
  expect(markup).not.toContain("shoes-1");
});

test("shows a card for each queued photo of the selected category", () => {
  const uploads = [
    { key: 1, category: "TOP" as const, file: new File([], "first.jpg"), active: true },
    { key: 2, category: "TOP" as const, file: new File([], "second.jpg"), active: false },
  ];
  const render = (category: "TOP" | "SHOES") =>
    renderToStaticMarkup(
      <ItemGrid items={items} category={category} worn={{}} uploads={uploads} disabled={false} onWear={ignore} onDelete={ignore} onEdit={ignore} onCancel={ignore} />,
    );

  expect(render("TOP")).toContain("Drawing…");
  expect(render("TOP")).toContain("Cancel second.jpg");
  expect(render("TOP")).not.toContain("Cancel first.jpg");
  expect(render("SHOES")).not.toContain("first.jpg");
});
