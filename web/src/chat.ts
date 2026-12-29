import type { Item } from "./api";

export type Message = { from: "USER" | "STYLIST"; text: string; error?: boolean };

export type ChatOutfit = { items: Item[]; reason: string } | null;

/** One line of the streamed reply. */
export type ChatEvent = { type: "text"; text: string } | { type: "done"; outfit: ChatOutfit } | { type: "error" };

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

/** Hands over each event of the stream as soon as its line is complete. */
export async function readEvents(body: ReadableStream<Uint8Array>, onEvent: (event: ChatEvent) => void) {
  const reader = body.getReader();
  const decoder = new TextDecoder();
  let rest = "";
  for (;;) {
    const { done, value } = await reader.read();
    if (done) return;
    const lines = (rest + decoder.decode(value, { stream: true })).split("\n");
    rest = lines.pop()!;
    for (const line of lines) {
      if (line) onEvent(JSON.parse(line));
    }
  }
}
