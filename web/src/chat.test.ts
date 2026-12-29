import { expect, test } from "vitest";
import { type ChatEvent, history, type Message, readEvents } from "./chat";

test("sends only the latest messages, shortened, without failures", () => {
  const messages: Message[] = Array.from({ length: 25 }, (_, index) => ({ from: "USER", text: `${index}` }));
  messages.push({ from: "STYLIST", text: "Something went wrong.", error: true });
  messages.push({ from: "STYLIST", text: "a".repeat(600) });

  const sent = history(messages);

  expect(sent).toHaveLength(20);
  expect(sent[0].text).toBe("6");
  expect(sent[19]).toEqual({ from: "STYLIST", text: "a".repeat(500) });
});

test("reads events whose lines and letters are cut between two chunks", async () => {
  const bytes = new TextEncoder().encode('{"type":"text","text":"Ciepło"}\n{"type":"done","outfit":null}\n');
  const cut = bytes.indexOf(0xc5) + 1; // inside the letter ł
  const body = new ReadableStream<Uint8Array>({
    start(controller) {
      controller.enqueue(bytes.slice(0, cut));
      controller.enqueue(bytes.slice(cut));
      controller.close();
    },
  });
  const events: ChatEvent[] = [];

  await readEvents(body, (event) => events.push(event));

  expect(events).toEqual([{ type: "text", text: "Ciepło" }, { type: "done", outfit: null }]);
});
