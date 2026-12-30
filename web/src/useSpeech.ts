import { useEffect, useRef, useState } from "react";
import { speak } from "./api";

const MUTED = "stylist-muted";
// The server's limit.
const MAX_SPOKEN = 1000;

function storedMute(): boolean {
  try {
    return localStorage.getItem(MUTED) === "yes";
  } catch {
    return false;
  }
}

/** Reads the stylist's words aloud, one at a time. Speech is paid for, so each text is fetched once. */
export function useSpeech(onError: (error: unknown) => void) {
  const [muted, setMuted] = useState(storedMute);
  // A reply can arrive after the switch was flipped, so it is read from here.
  const mutedNow = useRef(muted);
  const sounds = useRef(new Map<string, string>());
  const playing = useRef<HTMLAudioElement>(undefined);
  // Counts requests, so that a slow one does not talk over a newer one.
  const latest = useRef(0);

  function stop() {
    latest.current++;
    playing.current?.pause();
  }

  async function play(text: string, quiet = false) {
    stop();
    const turn = latest.current;
    try {
      let sound = sounds.current.get(text);
      if (!sound) {
        sound = URL.createObjectURL(await speak(text.slice(0, MAX_SPOKEN)));
        sounds.current.set(text, sound);
      }
      if (turn !== latest.current) return;
      playing.current = new Audio(sound);
      await playing.current.play();
    } catch (error) {
      if (turn === latest.current && !quiet) onError(error);
    }
  }

  useEffect(() => {
    const cached = sounds.current;
    return () => {
      stop();
      cached.forEach((sound) => URL.revokeObjectURL(sound));
      cached.clear();
    };
  }, []);

  return {
    muted,
    play,
    stop,
    /** For replies nobody asked to hear, so a failure stays quiet. */
    announce(text: string) {
      if (!mutedNow.current) void play(text, true);
    },
    toggleMute() {
      mutedNow.current = !mutedNow.current;
      setMuted(mutedNow.current);
      if (mutedNow.current) stop();
      try {
        localStorage.setItem(MUTED, mutedNow.current ? "yes" : "no");
      } catch {
        // The choice then lasts until the page is closed.
      }
    },
  };
}
