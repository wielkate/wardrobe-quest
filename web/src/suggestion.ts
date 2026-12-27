import type { Item } from "./api";
import { CATEGORIES, type Category, toggle, type Worn } from "./clothing";
import type { Conditions } from "./weather";

export type Outfit = { items: Item[]; reason: string };

export type Suggestions = { weather: Conditions; outfits: Outfit[]; missing: Category[]; options: Item[] };

export function wear(items: Item[]): Worn {
  return items.reduce<Worn>((worn, item) => toggle(worn, item.category, item.id), {});
}

/** The same rule as on the server: a top and a bottom, or a dress, plus shoes. */
export function isComplete(worn: Worn): boolean {
  const body = worn.DRESS !== undefined || (worn.TOP !== undefined && worn.BOTTOM !== undefined);
  return body && worn.SHOES !== undefined;
}

/** The categories that get arrows by the doll. A dress takes the place of the top and bottom. */
export function arrowCategories(worn: Worn): Category[] {
  return worn.DRESS ? ["DRESS", "SHOES"] : ["TOP", "BOTTOM", "SHOES"];
}

/** Whether there is another item of the category to flip to. */
export function canFlip(worn: Worn, options: Item[], category: Category): boolean {
  return options.some((item) => item.category === category && item.id !== worn[category]);
}

/** Puts on the next item of the category, or the previous one with a step of -1. */
export function flip(worn: Worn, options: Item[], category: Category, step: 1 | -1): Worn {
  const ids = options.filter((item) => item.category === category).map((item) => item.id);
  if (ids.length === 0) return worn;
  const at = ids.indexOf(worn[category] ?? "");
  // From an item that is not an option, start at either end.
  const next = at < 0 ? (step === 1 ? 0 : ids.length - 1) : (at + step + ids.length) % ids.length;
  return { ...worn, [category]: ids[next] };
}

export function describeMissing(missing: Category[]): string {
  const names = CATEGORIES.filter(({ id }) => missing.includes(id)).map(({ label }) => label.toLowerCase());
  return `I found nothing to wear today for: ${names.join(", ")}. Add some and ask again.`;
}
