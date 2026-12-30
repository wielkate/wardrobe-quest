import { useState } from "react";
import { ApiError, type Item, saveOutfit, sendChat, suggestOutfits } from "./api";
import { history, type Message } from "./chat";
import type { Worn } from "./clothing";
import { describeMissing, type Suggestions, wear } from "./suggestion";

function message(error: unknown): string {
  if (error instanceof ApiError && error.status === 503) return "The stylist needs an OpenRouter key on the server.";
  if (error instanceof ApiError && error.detail) return error.detail;
  return "Something went wrong. Try again.";
}

/** The talk with the stylist: typed requests, and suggested outfits to approve or reject one at a time. */
export function useSuggestions(worn: Worn, setWorn: (worn: Worn) => void, onSaved: (worn: Worn) => void, onReply: (text: string) => void) {
  const [messages, setMessages] = useState<Message[]>([]);
  const [suggestions, setSuggestions] = useState<Suggestions>();
  const [index, setIndex] = useState(0);
  const [busy, setBusy] = useState(false);
  // The part of the reply that has arrived so far.
  const [typing, setTyping] = useState("");
  // Above zero while the sparkles of a new outfit play.
  const [sparkle, setSparkle] = useState(0);

  const add = (message: Message) => setMessages((said) => [...said, message]);
  function say(text: string) {
    add({ from: "STYLIST", text });
    onReply(text);
  }

  function dress(items: Item[]) {
    setWorn(wear(items));
    setSparkle((count) => count + 1);
  }

  function show(found: Suggestions, at: number) {
    setIndex(at);
    dress(found.outfits[at].items);
    say(found.outfits[at].reason);
  }

  async function run(action: () => Promise<void>) {
    setBusy(true);
    try {
      await action();
    } catch (error) {
      add({ from: "STYLIST", text: message(error), error: true });
    } finally {
      setTyping("");
      setBusy(false);
    }
  }

  return {
    messages,
    typing,
    busy,
    sparkle,
    sparkled: () => setSparkle(0),
    /** An outfit is on the doll, waiting for an answer. */
    open: suggestions !== undefined,
    options: suggestions?.options ?? ([] as Item[]),
    send(text: string) {
      const asked: Message = { from: "USER", text };
      add(asked);
      // A typed request leaves the suggested ideas behind; what the doll wears stays.
      setSuggestions(undefined);
      return run(async () => {
        let reply = "";
        const outfit = await sendChat(history([...messages, asked]), Object.values(worn), (piece) => {
          reply += piece;
          setTyping(reply);
        });
        if (outfit) dress(outfit.items);
        say(reply);
      });
    },
    suggest: () =>
      run(async () => {
        const found = await suggestOutfits();
        if (found.outfits.length === 0) {
          say(describeMissing(found.missing));
          return;
        }
        setSuggestions(found);
        show(found, 0);
      }),
    approve: () =>
      run(async () => {
        await saveOutfit(Object.values(worn));
        onSaved(worn);
        setSuggestions(undefined);
        say("Saved. Enjoy your outfit.");
      }),
    reject() {
      if (!suggestions) return;
      if (index + 1 < suggestions.outfits.length) {
        show(suggestions, index + 1);
        return;
      }
      setSuggestions(undefined);
      setWorn({});
      say("Those were all my ideas. Ask again for new ones.");
    },
    /** Another city means other weather, so the outfits no longer fit. */
    close: () => setSuggestions(undefined),
  };
}
