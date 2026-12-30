import { type FormEvent, useEffect, useRef, useState } from "react";
import { ApiError, getPlace, getWeather, savePlace } from "./api";
import { MAX_LENGTH, type Message, QUICK_REPLIES } from "./chat";
import { CityForm } from "./CityForm";
import { useRecorder } from "./useRecorder";
import { voiceError } from "./voice";
import { type Conditions, describeWeather, type Place } from "./weather";

function message(error: unknown): string {
  if (error instanceof ApiError && error.status === 404) return "No city with this name was found.";
  if (error instanceof ApiError && error.detail) return error.detail;
  return "Something went wrong. Try again.";
}

type Props = {
  messages: Message[];
  /** Today's style challenge, and the days in a row with a saved outfit. */
  challenge: string;
  streak: number;
  /** The reply being written. */
  typing: string;
  busy: boolean;
  /** An outfit is on the doll, waiting for an answer. */
  open: boolean;
  onSuggest: () => void;
  onSend: (text: string) => void;
  onCityChange: () => void;
  /** Whether replies stay silent until Listen is pressed. */
  muted: boolean;
  onToggleMute: () => void;
  onListen: (text: string) => void;
  /** Stops the reading, so the microphone does not hear it. */
  onQuiet: () => void;
  voiceProblem: string;
};

/** The chat with the stylist, under the user's city and today's weather there. */
export function StylistPanel({ messages, challenge, streak, typing, busy, open, onSuggest, onSend, onCityChange, muted, onToggleMute, onListen, onQuiet, voiceProblem }: Props) {
  // undefined while loading, null when no city is saved.
  const [place, setPlace] = useState<Place | null>();
  const [weather, setWeather] = useState<Conditions>();
  const [changing, setChanging] = useState(false);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState("");
  const [draft, setDraft] = useState("");
  const chat = useRef<HTMLUListElement>(null);
  const [micProblem, setMicProblem] = useState("");
  // What was heard goes into the box, where mistakes can be corrected before sending.
  const recorder = useRecorder(
    (text) => setDraft((typed) => `${typed} ${text}`.trim().slice(0, MAX_LENGTH)),
    (failure) => setMicProblem(voiceError(failure)),
  );
  const recording = recorder.state === "recording";

  function talk() {
    if (recording) return recorder.stop();
    setMicProblem("");
    onQuiet();
    void recorder.start();
  }

  // Keeps the newest message in view.
  useEffect(() => {
    chat.current?.scrollTo({ top: chat.current.scrollHeight });
  }, [messages, typing, busy]);

  function submit(event: FormEvent) {
    event.preventDefault();
    if (busy || !draft.trim()) return;
    onSend(draft.trim());
    setDraft("");
  }

  useEffect(() => {
    getPlace().then(setPlace, (failure) => setError(message(failure)));
  }, []);

  useEffect(() => {
    if (!place) return;
    // A slow answer for the previous city must not replace the new one.
    let current = true;
    setWeather(undefined);
    getWeather().then(
      (found) => current && setWeather(found),
      (failure) => current && setError(message(failure)),
    );
    return () => {
      current = false;
    };
  }, [place]);

  async function save(city: string) {
    setSaving(true);
    setError("");
    try {
      setPlace(await savePlace(city));
      setChanging(false);
      onCityChange();
    } catch (failure) {
      setError(message(failure));
    } finally {
      setSaving(false);
    }
  }

  return (
    <section className="panel">
      <div className="title">
        <h2>Stylist</h2>
        <button aria-pressed={!muted} onClick={onToggleMute}>
          {muted ? "🔇 Sound off" : "🔊 Sound on"}
        </button>
      </div>
      {error && <p role="alert">{error}</p>}
      {(micProblem || voiceProblem) && <p role="alert">{micProblem || voiceProblem}</p>}
      {place === null && <CityForm saving={saving} onSave={save} />}
      {place && changing && <CityForm saving={saving} onSave={save} onCancel={() => setChanging(false)} />}
      {place && !changing && (
        <p className="today">
          {place.city}, {place.country}
          {weather && ` · ${describeWeather(weather)}`} <button onClick={() => setChanging(true)}>Change</button>
        </p>
      )}
      <ul className="chat" aria-live="polite" ref={chat}>
        <li className="quest">
          <small>Today's challenge{streak > 0 && ` · ${streak}-day streak 🔥`}</small>
          {challenge}
          <button disabled={busy} onClick={() => onSend(`Today's challenge: ${challenge}`)}>
            I'm in
          </button>
        </li>
        {messages.map(({ from, text, error }, index) => (
          <li key={index} className={from === "USER" ? "mine" : undefined}>
            {text}
            {from === "STYLIST" && !error && (
              <button className="listen" onClick={() => onListen(text)}>
                🔊 Listen
              </button>
            )}
          </li>
        ))}
        {busy && <li>{typing || "Thinking…"}</li>}
      </ul>
      <div className="quick">
        {place && !changing && !open && (
          <button disabled={busy} onClick={onSuggest}>
            ✨ Suggest an outfit
          </button>
        )}
        {QUICK_REPLIES.map((text) => (
          <button key={text} disabled={busy} onClick={() => onSend(text)}>
            {text}
          </button>
        ))}
      </div>
      <form className="say" onSubmit={submit}>
        <input
          aria-label="Message to the stylist"
          placeholder="Ask your stylist…"
          value={draft}
          maxLength={MAX_LENGTH}
          onChange={(event) => setDraft(event.target.value)}
        />
        <button
          type="button"
          className={recording ? "mic recording" : "mic"}
          aria-label={recording ? "Stop recording" : "Speak to the stylist"}
          disabled={recorder.state === "starting" || recorder.state === "writing"}
          onClick={talk}
        >
          {recording ? "■" : recorder.state === "writing" ? "…" : "🎤"}
        </button>
        <button className="primary" disabled={busy || !draft.trim()}>
          Send
        </button>
      </form>
      {weather && (
        <p className="credit">
          <a href="https://open-meteo.com/" target="_blank" rel="noreferrer">
            Weather data by Open-Meteo.com
          </a>{" "}
          (CC BY 4.0)
        </p>
      )}
    </section>
  );
}
