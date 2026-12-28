import { renderToStaticMarkup } from "react-dom/server";
import { expect, test } from "vitest";
import { OutfitCard } from "./SavedOutfitsPage";

const ignore = () => {};

function card(available: boolean): string {
  const outfit = { id: "1", createdAt: "2026-12-28T12:00:00Z", items: [{ id: "shoes-1", category: "SHOES" as const }], available };
  return renderToStaticMarkup(
    <OutfitCard outfit={outfit} base="/doll/base.png" disabled={false} onWear={ignore} onDelete={ignore} />,
  );
}

test("an available outfit can be worn", () => {
  expect(card(true)).toContain("Mon 28 Dec");
  expect(card(true)).not.toContain("Unavailable");
  expect(card(true)).not.toContain("disabled");
});

test("an outfit with a deleted item is marked and cannot be worn", () => {
  expect(card(false)).toContain("Unavailable");
  expect(card(false)).toContain('class="primary" disabled=""');
});
