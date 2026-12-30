export type Category = "TOP" | "BOTTOM" | "DRESS" | "OUTERWEAR" | "SHOES" | "ACCESSORY";

export const CATEGORIES: { id: Category; label: string }[] = [
  { id: "TOP", label: "Top" },
  { id: "BOTTOM", label: "Bottom" },
  { id: "DRESS", label: "Dress" },
  { id: "OUTERWEAR", label: "Outerwear" },
  { id: "SHOES", label: "Shoes" },
  { id: "ACCESSORY", label: "Accessory" },
];

/** What the doll has on: at most one item of each category. */
export type Worn = Partial<Record<Category, string>>;

// From the layer closest to the body to the outermost one.
const LAYER_ORDER: Category[] = ["SHOES", "BOTTOM", "DRESS", "TOP", "OUTERWEAR", "ACCESSORY"];

const REPLACES: Partial<Record<Category, Category[]>> = {
  DRESS: ["TOP", "BOTTOM"],
  TOP: ["DRESS"],
  BOTTOM: ["DRESS"],
};

/** Puts the item on, or takes it off when the doll already wears it. */
export function toggle(worn: Worn, category: Category, id: string): Worn {
  const next = { ...worn };
  if (next[category] === id) {
    delete next[category];
    return next;
  }
  for (const replaced of REPLACES[category] ?? []) {
    delete next[replaced];
  }
  next[category] = id;
  return next;
}

/** Like toggle, but an item the doll already wears stays on. */
export function putOn(worn: Worn, category: Category, id: string): Worn {
  return worn[category] === id ? worn : toggle(worn, category, id);
}

/** Marks what is dragged from the wardrobe, so the doll ignores files and text. */
export const DRAGGED_ITEM = "application/x-wardrobe-item";

export function takeOff(worn: Worn, id: string): Worn {
  return Object.fromEntries(Object.entries(worn).filter(([, wornId]) => wornId !== id));
}

export function layers(worn: Worn): string[] {
  return LAYER_ORDER.flatMap((category) => worn[category] ?? []);
}

/** The same for the same items, whatever the order. */
export function outfitKey(ids: string[]): string {
  return [...ids].sort().join(",");
}
