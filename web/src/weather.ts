export type Place = { city: string; country: string };

export type Conditions = {
  season: "SPRING" | "SUMMER" | "AUTUMN" | "WINTER";
  temperature: "HOT" | "WARM" | "MILD" | "COLD";
  rain: boolean;
  snow: boolean;
};

/** Such as "Cold, rain, snow". */
export function describeWeather({ temperature, rain, snow }: Conditions): string {
  const words = [temperature.toLowerCase(), rain && "rain", snow && "snow"].filter(Boolean).join(", ");
  return words.charAt(0).toUpperCase() + words.slice(1);
}
