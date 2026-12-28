import { useState } from "react";
import { ApiError, type Item, saveOutfit, suggestOutfits } from "./api";
import type { Worn } from "./clothing";
import { describeMissing, type Suggestions, wear } from "./suggestion";

function message(error: unknown): string {
  if (error instanceof ApiError && error.status === 503) return "Suggestions need an OpenRouter key on the server.";
  if (error instanceof ApiError && error.detail) return error.detail;
  return "Something went wrong. Try again.";
}

/** Asks for outfits, puts them on the doll one at a time, and saves the approved one. */
export function useSuggestions(worn: Worn, setWorn: (worn: Worn) => void, onSaved: (worn: Worn) => void) {
  const [messages, setMessages] = useState<string[]>([]);
  const [suggestions, setSuggestions] = useState<Suggestions>();
  const [index, setIndex] = useState(0);
  const [busy, setBusy] = useState(false);

  const say = (text: string) => setMessages((said) => [...said, text]);

  function show(found: Suggestions, at: number) {
    setIndex(at);
    setWorn(wear(found.outfits[at].items));
    say(found.outfits[at].reason);
  }

  async function run(action: () => Promise<void>) {
    setBusy(true);
    try {
      await action();
    } catch (error) {
      say(message(error));
    } finally {
      setBusy(false);
    }
  }

  return {
    messages,
    busy,
    /** An outfit is on the doll, waiting for an answer. */
    open: suggestions !== undefined,
    options: suggestions?.options ?? ([] as Item[]),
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
