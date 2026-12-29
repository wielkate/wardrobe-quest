export const CHALLENGES = [
  "Wear something bright to lift the day.",
  "Keep to one colour family.",
  "Dress smart, even if you stay in.",
  "Pair two colours you don't usually mix.",
  "Make comfort look stylish.",
  "Add one accessory that stands out.",
  "Dress as if it were Friday evening.",
];

/** The same challenge all day, and the next one tomorrow. */
export function challengeOf(date: Date): string {
  const day = Date.UTC(date.getFullYear(), date.getMonth(), date.getDate()) / 86_400_000;
  return CHALLENGES[day % CHALLENGES.length];
}

/** Days in a row with a saved outfit, up to today. A day that is not over yet does not break the row. */
export function streak(savedAt: string[], now: Date): number {
  const saved = new Set(savedAt.map((time) => new Date(time).toDateString()));
  const day = new Date(now);
  if (!saved.has(day.toDateString())) day.setDate(day.getDate() - 1);
  let count = 0;
  while (saved.has(day.toDateString())) {
    count++;
    day.setDate(day.getDate() - 1);
  }
  return count;
}
