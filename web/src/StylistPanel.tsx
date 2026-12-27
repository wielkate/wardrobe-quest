import { useEffect, useState } from "react";
import { ApiError, getPlace, getWeather, savePlace } from "./api";
import { CityForm } from "./CityForm";
import { type Conditions, describeWeather, type Place } from "./weather";

function message(error: unknown): string {
  if (error instanceof ApiError && error.status === 404) return "No city with this name was found.";
  if (error instanceof ApiError && error.detail) return error.detail;
  return "Something went wrong. Try again.";
}

type Props = {
  messages: string[];
  busy: boolean;
  /** An outfit is on the doll, waiting for an answer. */
  open: boolean;
  onSuggest: () => void;
  onCityChange: () => void;
};

/** The chat with the stylist, under the user's city and today's weather there. */
export function StylistPanel({ messages, busy, open, onSuggest, onCityChange }: Props) {
  // undefined while loading, null when no city is saved.
  const [place, setPlace] = useState<Place | null>();
  const [weather, setWeather] = useState<Conditions>();
  const [changing, setChanging] = useState(false);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState("");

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
      <h2>Stylist</h2>
      {error && <p role="alert">{error}</p>}
      {place === null && <CityForm saving={saving} onSave={save} />}
      {place && changing && <CityForm saving={saving} onSave={save} onCancel={() => setChanging(false)} />}
      {place && !changing && (
        <p className="today">
          {place.city}, {place.country}
          {weather && ` · ${describeWeather(weather)}`} <button onClick={() => setChanging(true)}>Change</button>
        </p>
      )}
      <ul className="chat" aria-live="polite">
        {messages.map((text, index) => (
          <li key={index}>{text}</li>
        ))}
        {busy && <li>Thinking…</li>}
      </ul>
      {place && !changing && !open && (
        <button className="primary" disabled={busy} onClick={onSuggest}>
          Suggest an outfit
        </button>
      )}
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
