import { type FormEvent, useState } from "react";
import { ApiError, drawPhotoDoll } from "./api";

const CONSENTS = [
  "I am 18 or older.",
  "This is a photo of me, with nobody else in it.",
  "I agree that my photo is sent to Google through OpenRouter to draw my doll. Wardrobe Quest does not save the photo; the provider may keep it for a limited time for safety checks.",
];

function message(error: unknown): string {
  if (error instanceof ApiError) {
    if (error.status === 413) return "This photo is larger than 10 MB.";
    if (error.status === 415) return "Use a JPEG, PNG or WebP photo.";
    if (error.detail) return error.detail;
  }
  return "Something went wrong. Try again.";
}

export function PhotoDollForm({ onDrawn }: { onDrawn: () => void }) {
  const [checked, setChecked] = useState(CONSENTS.map(() => false));
  const [file, setFile] = useState<File>();
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);
  const agreed = checked.every(Boolean);

  async function submit(event: FormEvent) {
    event.preventDefault();
    if (!agreed || !file) return;
    setBusy(true);
    setError("");
    try {
      await drawPhotoDoll(file);
      onDrawn();
    } catch (failure) {
      setError(message(failure));
    } finally {
      setBusy(false);
    }
  }

  return (
    <form className="panel photo-form" onSubmit={submit}>
      <h2>Draw a doll from my photo</h2>
      {CONSENTS.map((consent, index) => (
        <label key={consent}>
          <input
            type="checkbox"
            checked={checked[index]}
            onChange={(event) => setChecked(checked.map((old, i) => (i === index ? event.target.checked : old)))}
          />
          {consent}
        </label>
      ))}
      <input
        type="file"
        aria-label="Photo"
        accept="image/jpeg,image/png,image/webp"
        disabled={!agreed}
        onChange={(event) => setFile(event.target.files?.[0])}
      />
      {error && <p role="alert">{error}</p>}
      {busy && <p>Drawing your doll. This can take a minute.</p>}
      <button disabled={busy || !agreed || !file}>Draw my doll</button>
    </form>
  );
}
