import { expect, test } from "vitest";
import { history, type Message } from "./chat";

test("sends only the latest messages, shortened, without failures", () => {
  const messages: Message[] = Array.from({ length: 25 }, (_, index) => ({ from: "USER", text: `${index}` }));
  messages.push({ from: "STYLIST", text: "Something went wrong.", error: true });
  messages.push({ from: "STYLIST", text: "a".repeat(600) });

  const sent = history(messages);

  expect(sent).toHaveLength(20);
  expect(sent[0].text).toBe("6");
  expect(sent[19]).toEqual({ from: "STYLIST", text: "a".repeat(500) });
});
