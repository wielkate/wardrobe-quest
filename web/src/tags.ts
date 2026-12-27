export type Tags = {
  type: string;
  colors: string[];
  material: string;
  pattern: string;
  seasons: string[];
  weather: string[];
  style: string;
  formality: string;
  description: string;
};

// The values the backend accepts.
export const COLORS = [
  "BLACK", "WHITE", "GREY", "BEIGE", "BROWN", "RED", "ORANGE", "YELLOW",
  "GREEN", "BLUE", "NAVY", "PURPLE", "PINK", "GOLD", "SILVER",
];
export const SEASONS = ["SPRING", "SUMMER", "AUTUMN", "WINTER"];
export const WEATHER = ["HOT", "WARM", "MILD", "COLD", "RAIN", "SNOW"];
export const FORMALITY = ["LOUNGE", "CASUAL", "SMART_CASUAL", "BUSINESS", "FORMAL"];

/** The starting point for an item that has no tags yet. */
export const EMPTY_TAGS: Tags = {
  type: "",
  colors: [],
  material: "",
  pattern: "",
  seasons: [],
  weather: [],
  style: "",
  formality: "CASUAL",
  description: "",
};

/** "SMART_CASUAL" reads as "Smart casual". */
export function tagLabel(value: string): string {
  return value.charAt(0) + value.slice(1).toLowerCase().replaceAll("_", " ");
}

/** Added values go last, so the first color stays the main one. */
export function toggleValue(values: string[], value: string): string[] {
  return values.includes(value) ? values.filter((other) => other !== value) : [...values, value];
}
