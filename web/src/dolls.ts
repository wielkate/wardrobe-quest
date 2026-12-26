export type DollModel = "BLONDE_WAVES" | "RED_WAVES" | "BLACK_STRAIGHT" | "DARK_BRAID" | "BRAIDS";

export const DOLLS: { id: DollModel; label: string; image: string }[] = [
  { id: "BLONDE_WAVES", label: "Katy", image: "/doll/base.png" },
  { id: "RED_WAVES", label: "Rosie", image: "/doll/models/red-waves.png" },
  { id: "BLACK_STRAIGHT", label: "Mei", image: "/doll/models/black-straight.png" },
  { id: "DARK_BRAID", label: "Priya", image: "/doll/models/dark-braid.png" },
  { id: "BRAIDS", label: "Amara", image: "/doll/models/braids.png" },
];

export function dollImage(model: DollModel): string {
  return DOLLS.find(({ id }) => id === model)!.image;
}
