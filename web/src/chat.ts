import type { Item } from "./api";

export type Message = { from: "USER" | "STYLIST"; text: string; error?: boolean };

export type ChatReply = { text: string; outfit: { items: Item[]; reason: string } | null };

/** The requests offered as buttons above the text box. */
export const QUICK_REPLIES = ["For the office", "Warmer", "Lighter", "Other shoes"];

// The server's limits.
export const MAX_LENGTH = 500;
const MAX_TURNS = 20;

/** The latest messages in the shape the server takes. Failures shown in the chat are not part of the talk. */
export function history(messages: Message[]): Message[] {
  return messages
    .filter((message) => !message.error)
    .slice(-MAX_TURNS)
    .map(({ from, text }) => ({ from, text: text.slice(0, MAX_LENGTH) }));
}
